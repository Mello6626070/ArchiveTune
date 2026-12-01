/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

fun formatTelemetryLabel(
    mimeType: String?,
    bitrate: Int?,
    sampleRate: Int?,
    hasActiveTrack: Boolean,
): String {
    if (!hasActiveTrack) return "AUDIO ENGINE // IDLE"

    val codec =
        mimeType
            ?.substringAfter('/')
            ?.substringBefore(';')
            ?.trim()
            ?.uppercase(Locale.US)
            ?.takeIf { it.isNotEmpty() }
            ?: "STREAM"

    val rateOrBitrate =
        when {
            sampleRate != null && sampleRate > 0 ->
                String.format(Locale.US, "%.1fkHz", sampleRate / 1000f)

            bitrate != null && bitrate > 0 ->
                "${bitrate / 1000}kbps"

            else -> "ACTIVE"
        }

    return "$codec // $rateOrBitrate"
}

fun cycleNavigationIndex(
    currentIndex: Int,
    itemCount: Int,
    delta: Int,
): Int {
    if (itemCount <= 0) return 0
    if (currentIndex !in 0 until itemCount) {
        return if (delta >= 0) 0 else itemCount - 1
    }
    return Math.floorMod(currentIndex + delta, itemCount)
}

@Composable
fun CtOsTopStatusStrip(
    isPlaying: Boolean,
    hasActiveTrack: Boolean,
    trackTitle: String?,
    modifier: Modifier = Modifier,
) {
    var clockText by remember { mutableStateOf(currentClockString()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentClockString()
            delay(30_000L)
        }
    }

    val statusText =
        when {
            isPlaying && !trackTitle.isNullOrBlank() -> "AUDIO // ${trackTitle.uppercase(Locale.US)}"
            hasActiveTrack && !trackTitle.isNullOrBlank() -> "PAUSED // ${trackTitle.uppercase(Locale.US)}"
            else -> "ARCHIVETUNE AUDIO // STANDBY"
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.TelemetryFill)
                .statusBarsPadding(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(WatchDogsTokens.HudWhite)
                    .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(WatchDogsTokens.CtOsCyan),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        lineHeight = 11.sp,
                        color = WatchDogsTokens.DarkInk,
                    )
                }
                Text(
                    text = statusText,
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    color = WatchDogsTokens.DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (isPlaying) "NET:LIVE" else "NET:OK",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    color = WatchDogsTokens.CtOsCyanDark,
                )
                Text(
                    text = clockText,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }
        }
    }
}

@Composable
fun TelemetryProgressStrip(
    telemetryLabel: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .background(WatchDogsTokens.TelemetryFill)
                    .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(28.dp)
                            .height(4.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors =
                                        if (isPlaying) {
                                            listOf(WatchDogsTokens.CtOsCyan, WatchDogsTokens.DedSecMint)
                                        } else {
                                            listOf(WatchDogsTokens.BorderStroke, WatchDogsTokens.CtOsCyanDark)
                                        },
                                ),
                            ),
                )
                Text(
                    text = telemetryLabel,
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp,
                    color = if (isPlaying) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier =
                    Modifier
                        .background(WatchDogsTokens.HudWhite)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isPlaying) "DSP // LIVE" else "DSP // READY",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = WatchDogsTokens.BorderStroke)
    }
}

@Composable
fun BottomOsFooterBar(
    onSelectClick: () -> Unit,
    onHomeClick: () -> Unit,
    onReturnClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectLabel: String = "Select",
    returnLabel: String = "Return",
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.TelemetryFill)
                .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = WatchDogsTokens.BorderStroke)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(WatchDogsTokens.HudWhite)
                    .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 64.dp)
                        .fillMaxHeight()
                        .testTag("os_footer_select")
                        .clickable(onClick = onSelectClick)
                        .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(WatchDogsTokens.CtOsCyan),
                )
                Text(
                    text = selectLabel.uppercase(Locale.US),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }

            Box(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 64.dp)
                        .fillMaxHeight()
                        .testTag("os_footer_home")
                        .clickable(onClick = onHomeClick)
                        .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                CtOsHexGlyph(modifier = Modifier.size(20.dp))
            }

            Row(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 64.dp)
                        .fillMaxHeight()
                        .testTag("os_footer_return")
                        .clickable(onClick = onReturnClick)
                        .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = returnLabel.uppercase(Locale.US),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp,
                    color = WatchDogsTokens.DarkInk,
                )
                Box(
                    modifier =
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(WatchDogsTokens.SignalOrange),
                )
            }
        }
    }
}

@Composable
private fun CtOsHexGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val radius = size.minDimension * 0.44f
        val hexPath = Path()
        for (i in 0 until 6) {
            val angleRad = Math.toRadians((60 * i - 30).toDouble())
            val x = cx + radius * cos(angleRad).toFloat()
            val y = cy + radius * sin(angleRad).toFloat()
            if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
        }
        hexPath.close()
        drawPath(
            path = hexPath,
            color = WatchDogsTokens.DarkInk,
            style = Stroke(width = 1.8.dp.toPx()),
        )
        drawCircle(
            color = WatchDogsTokens.CtOsCyan,
            radius = radius * 0.34f,
            center = Offset(cx, cy),
        )
    }
}

private fun currentClockString(): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.US)
    return formatter.format(Date())
}
