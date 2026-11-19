package moe.rukamori.archivetune.watchdogs.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.EqualizerBandUi
import moe.rukamori.archivetune.watchdogs.data.EqualizerUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class EqualizerBandRowModel(
    val bandNumber: Int,
    val bandIndex: Short,
    val label: String,
    val dbLabel: String,
    val fillFraction: Float,
)

private val CanonicalBandFreqsHz = listOf(60, 230, 910, 3600, 14000)
private val CanonicalBandRoles = listOf("Sub Bass", "Low Mid", "Midrange", "Presence", "Treble")
private val TempoPresets = listOf(1.00f, 1.25f, 1.50f, 2.00f, 0.50f, 0.75f)
private val PitchPresetsSemitones = listOf(0, 1, 3, 6, -6, -3, -1)

fun buildEqualizerBandRows(state: EqualizerUiState): List<EqualizerBandRowModel> {
    val sourceBands =
        if (state.bands.isNotEmpty()) {
            state.bands.take(5)
        } else {
            CanonicalBandFreqsHz.mapIndexed { idx, freqHz ->
                EqualizerBandUi(
                    index = idx.toShort(),
                    centerFreqHz = freqHz,
                    levelMb = 0,
                )
            }
        }
    val span = (state.maxBandLevelMb - state.minBandLevelMb).toFloat()
    return sourceBands.mapIndexed { idx, band ->
        val role = CanonicalBandRoles.getOrElse(idx) { "Band ${idx + 1}" }
        val freqText = formatEqFreqLabel(band.centerFreqHz)
        val fraction =
            if (span > 0f) {
                ((band.levelMb - state.minBandLevelMb).toFloat() / span).coerceIn(0f, 1f)
            } else {
                0.5f
            }
        val db = band.levelMb / 100f
        val dbLabel =
            if (abs(db) < 0.05f) {
                "0.0 dB"
            } else {
                String.format(Locale.US, "%+.1f dB", db)
            }
        EqualizerBandRowModel(
            bandNumber = idx + 1,
            bandIndex = band.index,
            label = "$role ($freqText)",
            dbLabel = dbLabel,
            fillFraction = fraction,
        )
    }
}

private fun formatEqFreqLabel(freqHz: Int): String =
    if (freqHz >= 1000) {
        if (freqHz % 1000 == 0) {
            "${freqHz / 1000} kHz"
        } else {
            String.format(Locale.US, "%.1f kHz", freqHz / 1000f)
        }
    } else {
        "$freqHz Hz"
    }

fun formatTempoLabel(speed: Float): String =
    String.format(Locale.US, "%.2fx", speed.coerceIn(0.25f, 2.0f))

fun formatPitchSemitonesLabel(semitones: Float): String {
    val clean = if (abs(semitones) < 0.05f) 0f else semitones
    val prefix = if (clean > 0.05f) "+" else ""
    return String.format(Locale.US, "%s%.1f st", prefix, clean)
}

fun cycleTempoMultiplier(current: Float): Float {
    val idx = TempoPresets.indexOfFirst { abs(it - current) < 0.05f }
    return if (idx >= 0) {
        TempoPresets[(idx + 1) % TempoPresets.size]
    } else {
        TempoPresets.first()
    }
}

fun cyclePitchSemitones(current: Int): Int {
    val idx = PitchPresetsSemitones.indexOf(current)
    return if (idx >= 0) {
        PitchPresetsSemitones[(idx + 1) % PitchPresetsSemitones.size]
    } else {
        PitchPresetsSemitones.first()
    }
}

class LeftPointingChevronShape(
    private val tipWidth: Dp = 10.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val tipPx = with(density) { tipWidth.toPx() }.coerceAtMost(size.width * 0.45f)
        val path = Path().apply {
            moveTo(tipPx, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(tipPx, size.height)
            lineTo(0f, size.height * 0.5f)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun EqualizerDrawer(
    state: EqualizerUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandLevelChange: (Short, Short) -> Unit,
    onBassStrengthChange: (Int) -> Unit,
    playbackSpeed: Float = 1.0f,
    pitchSemitones: Float = 0.0f,
    onCycleTempo: () -> Unit = {},
    onCyclePitch: () -> Unit = {},
    onCyclePreset: () -> Unit = {},
    onResetFlat: () -> Unit = {},
    onClose: () -> Unit = {},
    bottomFirst: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bandRows = buildEqualizerBandRows(state)
    val presetName =
        if (state.selectedPresetIndex in state.presets.indices) {
            state.presets[state.selectedPresetIndex].uppercase(Locale.US)
        } else if (state.bassStrength > 0) {
            "BASS BOOST"
        } else {
            "FLAT"
        }
    val chevronShape = LeftPointingChevronShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.96f))
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top Emblem Box + Header Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .background(WatchDogsTokens.PanelFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(WatchDogsTokens.CtOsCyan),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "≡",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = WatchDogsTokens.DarkInk,
                    )
                }
                Text(
                    text = "BASS",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.HudWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 54.dp)
                    .background(WatchDogsTokens.PanelFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Equalizer",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.HudWhite,
                    )
                    Text(
                        text = if (!state.isSupported) {
                            "HAL N/A"
                        } else if (state.isEnabled) {
                            "DSP ON"
                        } else {
                            "DSP OFF"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = if (state.isEnabled && state.isSupported) {
                            WatchDogsTokens.DedSecMint
                        } else {
                            WatchDogsTokens.OnSurfaceMuted
                        },
                        modifier = Modifier
                            .testTag("eq_master_toggle")
                            .clickable(enabled = state.isSupported) { onToggleEnabled(!state.isEnabled) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "PRESET: $presetName",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "DRAG BARS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }

        // Frequency Bands Section
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.PanelFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Frequency Bands",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
                Text(
                    text = "dB Gain",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
            }

            if (!state.isSupported) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "HARDWARE EQUALIZER UNAVAILABLE ON THIS DEVICE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.SignalOrange,
                    )
                }
            } else {
                bandRows.forEach { row ->
                    ChevronProgressBarRow(
                        leadingIndex = row.bandNumber.toString(),
                        label = row.label,
                        badgeText = row.dbLabel,
                        fillFraction = row.fillFraction,
                        badgeBackground = WatchDogsTokens.CtOsCyan,
                        chevronShape = chevronShape,
                        enabled = true,
                        onFractionChange = { fraction ->
                            val span = (state.maxBandLevelMb - state.minBandLevelMb).toFloat()
                            val targetMb = (state.minBandLevelMb + fraction * span)
                                .roundToInt()
                                .coerceIn(state.minBandLevelMb.toInt(), state.maxBandLevelMb.toInt())
                                .toShort()
                            onBandLevelChange(row.bandIndex, targetMb)
                        },
                    )
                }
            }
        }

        // Audio FX & Dynamics Section
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.PanelFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Audio FX & Dynamics",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
            }

            if (state.isSupported) {
                ChevronProgressBarRow(
                    leadingIndex = "FX",
                    label = "Bass Boost",
                    badgeText = "${state.bassStrength / 10}%",
                    fillFraction = (state.bassStrength / 1000f).coerceIn(0f, 1f),
                    badgeBackground = WatchDogsTokens.CtOsCyan,
                    chevronShape = chevronShape,
                    enabled = true,
                    onFractionChange = { fraction ->
                        onBassStrengthChange((fraction * 1000f).roundToInt().coerceIn(0, 1000))
                    },
                )
            }

            ChevronStaticRow(
                leadingIndex = "--",
                label = "Playback Tempo",
                badgeText = formatTempoLabel(playbackSpeed),
                chevronShape = chevronShape,
                onClick = onCycleTempo,
                modifier = Modifier.testTag("eq_tempo_row"),
            )

            ChevronStaticRow(
                leadingIndex = "--",
                label = "Pitch Shift",
                badgeText = formatPitchSemitonesLabel(pitchSemitones),
                chevronShape = chevronShape,
                onClick = onCyclePitch,
                modifier = Modifier.testTag("eq_pitch_row"),
            )
        }

        // Bottom 3-Column Keycap Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EqKeycapButton(
                label = "✕ BACK",
                textColor = WatchDogsTokens.HudWhite,
                onClick = onClose,
                modifier = Modifier
                    .weight(1f)
                    .testTag("eq_back_button"),
            )
            EqKeycapButton(
                label = "↺ PRESET",
                textColor = WatchDogsTokens.CtOsCyan,
                onClick = {
                    if (state.presets.isNotEmpty()) {
                        onCyclePreset()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("eq_preset_button"),
            )
            EqKeycapButton(
                label = "FLAT",
                textColor = WatchDogsTokens.HudWhite,
                onClick = onResetFlat,
                modifier = Modifier
                    .weight(1f)
                    .testTag("eq_flat_button"),
            )
        }
    }
}

@Composable
private fun ChevronProgressBarRow(
    leadingIndex: String,
    label: String,
    badgeText: String,
    fillFraction: Float,
    badgeBackground: Color,
    chevronShape: Shape,
    enabled: Boolean,
    onFractionChange: (Float) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                if (size.width > 0) {
                                    onFractionChange((offset.x / size.width).coerceIn(0f, 1f))
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                if (size.width > 0) {
                                    onFractionChange((change.position.x / size.width).coerceIn(0f, 1f))
                                }
                            }
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                .background(WatchDogsTokens.CtOsCyan.copy(alpha = 0.16f)),
        )
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = leadingIndex,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                    modifier = Modifier.width(16.dp),
                )
                Text(
                    text = label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.HudWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(chevronShape)
                    .background(badgeBackground)
                    .padding(start = 16.dp, end = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }
        }
    }
}

@Composable
private fun ChevronStaticRow(
    leadingIndex: String,
    label: String,
    badgeText: String,
    chevronShape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = leadingIndex,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                modifier = Modifier.width(16.dp),
            )
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.HudWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clip(chevronShape)
                .background(WatchDogsTokens.HudWhite)
                .padding(start = 16.dp, end = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badgeText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = WatchDogsTokens.DarkInk,
            )
        }
    }
}

@Composable
private fun EqKeycapButton(
    label: String,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 32.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = textColor,
        )
    }
}
