package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import moe.rukamori.archivetune.watchdogs.dsp.SpectrumDisplayMode
import moe.rukamori.archivetune.watchdogs.dsp.VisualizerFrame
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun LiveSpectrumOverlay(
    frameFlow: StateFlow<VisualizerFrame>,
    mode: SpectrumDisplayMode,
    modifier: Modifier = Modifier,
) {
    if (mode == SpectrumDisplayMode.OFF) return
    val frameState = frameFlow.collectAsStateWithLifecycle()
    SpectrumOverlayCanvas(
        frameProvider = { frameState.value },
        mode = mode,
        modifier = modifier,
    )
}

@Composable
fun SpectrumOverlay(
    frame: VisualizerFrame,
    mode: SpectrumDisplayMode,
    modifier: Modifier = Modifier,
) {
    if (mode == SpectrumDisplayMode.OFF) return
    SpectrumOverlayCanvas(
        frameProvider = { frame },
        mode = mode,
        modifier = modifier,
    )
}

@Composable
private fun SpectrumOverlayCanvas(
    frameProvider: () -> VisualizerFrame,
    mode: SpectrumDisplayMode,
    modifier: Modifier = Modifier,
) {
    val strokePath = remember { Path() }
    val fillPath = remember { Path() }
    val bgBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                WatchDogsTokens.TelemetryFill.copy(alpha = 0.72f),
            ),
        )
    }
    val waveFillBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                WatchDogsTokens.CtOsCyan.copy(alpha = 0.28f),
                WatchDogsTokens.DedSecMint.copy(alpha = 0.02f),
            ),
        )
    }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val frame = frameProvider()

        drawRect(
            brush = bgBrush,
            size = size,
        )

        drawLine(
            color = WatchDogsTokens.BorderStroke,
            start = Offset(0f, h * 0.5f),
            end = Offset(w, h * 0.5f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect,
        )
        drawLine(
            color = WatchDogsTokens.CtOsCyan.copy(alpha = 0.45f),
            start = Offset(0f, h - 1.dp.toPx()),
            end = Offset(w, h - 1.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
        )

        when (mode) {
            SpectrumDisplayMode.BARS -> {
                val bands = frame.bands
                val peaks = frame.peaks
                if (bands.isEmpty()) return@Canvas

                val count = bands.size
                val slotWidth = w / count
                val gap = 3.dp.toPx().coerceAtMost(slotWidth * 0.3f)
                val barWidth = (slotWidth - gap).coerceAtLeast(2f)
                val peakHeight = 2.dp.toPx()

                for (i in 0 until count) {
                    val left = i * slotWidth + gap * 0.5f
                    val level = bands[i].coerceIn(0f, 1f)
                    val barHeight = (level * (h - 4.dp.toPx())).coerceAtLeast(2.dp.toPx())
                    val top = h - barHeight

                    drawRect(
                        color = WatchDogsTokens.CtOsCyan.copy(alpha = 0.25f + level * 0.75f),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                    )

                    val peakLevel = peaks[i].coerceIn(0f, 1f)
                    if (peakLevel > 0.02f) {
                        val peakY = (h - peakLevel * (h - 4.dp.toPx()) - peakHeight).coerceAtLeast(0f)
                        drawRect(
                            color = WatchDogsTokens.DedSecMint,
                            topLeft = Offset(left, peakY),
                            size = Size(barWidth, peakHeight),
                        )
                    }
                }
            }

            SpectrumDisplayMode.WAVE -> {
                val wave = frame.waveform
                if (wave.size < 2) return@Canvas

                val midY = h * 0.50f
                val amp = h * 0.42f
                val stepX = w / (wave.size - 1)
                strokePath.reset()
                fillPath.reset()

                var prevX = 0f
                var prevY = midY
                strokePath.moveTo(prevX, prevY)
                fillPath.moveTo(prevX, h)
                fillPath.lineTo(prevX, prevY)

                val denom = (wave.size - 1).toDouble()
                for (i in 1 until wave.size) {
                    val x = i * stepX
                    val taper = sin(PI * i / denom).toFloat().pow(0.45f)
                    val sample = (wave[i].coerceIn(-1f, 1f) * taper)
                    val y = (midY - sample * amp).coerceIn(2f, (h - 2f).coerceAtLeast(2f))
                    val ctrlX = (prevX + x) * 0.5f
                    strokePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                    fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                    prevX = x
                    prevY = y
                }
                fillPath.lineTo(w, h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = waveFillBrush,
                )
                drawPath(
                    path = strokePath,
                    color = WatchDogsTokens.CtOsCyan.copy(alpha = 0.35f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = strokePath,
                    color = WatchDogsTokens.DedSecMint,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            SpectrumDisplayMode.OFF -> Unit
        }
    }
}
