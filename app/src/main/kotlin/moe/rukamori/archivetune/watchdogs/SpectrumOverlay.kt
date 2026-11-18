package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import moe.rukamori.archivetune.watchdogs.dsp.SpectrumDisplayMode
import moe.rukamori.archivetune.watchdogs.dsp.VisualizerFrame

@Composable
fun SpectrumOverlay(
    frame: VisualizerFrame,
    mode: SpectrumDisplayMode,
    modifier: Modifier = Modifier,
) {
    if (mode == SpectrumDisplayMode.OFF) return

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(48.dp),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(
            brush =
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color.Transparent,
                            WatchDogsTokens.TelemetryFill.copy(alpha = 0.72f),
                        ),
                ),
            size = size,
        )

        val gridStroke = WatchDogsTokens.BorderStroke.copy(alpha = 0.45f)
        drawLine(
            color = gridStroke,
            start = Offset(0f, h * 0.5f),
            end = Offset(w, h * 0.5f),
            strokeWidth = 1.dp.toPx(),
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

                val midY = h * 0.54f
                val amp = h * 0.40f
                val stepX = w / (wave.size - 1)
                val path = Path()
                for (i in wave.indices) {
                    val x = i * stepX
                    val y = (midY - wave[i].coerceIn(-1f, 1f) * amp).coerceIn(2f, h - 2f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                drawPath(
                    path = path,
                    color = WatchDogsTokens.CtOsCyan.copy(alpha = 0.35f),
                    style = Stroke(width = 4.dp.toPx()),
                )
                drawPath(
                    path = path,
                    color = WatchDogsTokens.DedSecMint,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }

            SpectrumDisplayMode.OFF -> Unit
        }
    }
}
