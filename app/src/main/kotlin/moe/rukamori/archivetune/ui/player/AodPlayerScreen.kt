/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rukamori.archivetune.ui.player

import android.app.Activity
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.C
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlinx.coroutines.delay
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.AodAutoDimTimeoutKey
import moe.rukamori.archivetune.constants.AodAutoDimmingKey
import moe.rukamori.archivetune.constants.AodAutoLockEnabledKey
import moe.rukamori.archivetune.constants.AodAutoLockTimeoutKey
import moe.rukamori.archivetune.constants.AodBackgroundStyle
import moe.rukamori.archivetune.constants.AodBackgroundStyleKey
import moe.rukamori.archivetune.constants.AodBrightnessKey
import moe.rukamori.archivetune.constants.AodClockStyle
import moe.rukamori.archivetune.constants.AodClockStyleKey
import moe.rukamori.archivetune.constants.AodGesturesEnabledKey
import moe.rukamori.archivetune.constants.AodMarqueeTitlesKey
import moe.rukamori.archivetune.constants.AodPixelShiftEnabledKey
import moe.rukamori.archivetune.constants.AodProximityBlackoutKey
import moe.rukamori.archivetune.constants.AodShowAlbumKey
import moe.rukamori.archivetune.constants.AodShowArtistKey
import moe.rukamori.archivetune.constants.AodShowBatteryKey
import moe.rukamori.archivetune.constants.AodShowClockKey
import moe.rukamori.archivetune.constants.AodShowControlsKey
import moe.rukamori.archivetune.constants.AodShowLyricTickerKey
import moe.rukamori.archivetune.constants.AodShowProgressKey
import moe.rukamori.archivetune.constants.AodShowThumbnailKey
import moe.rukamori.archivetune.constants.AodShowTimeLabelsKey
import moe.rukamori.archivetune.constants.AodTitleMaxLinesKey
import moe.rukamori.archivetune.constants.AodTouchLockEnabledKey
import moe.rukamori.archivetune.constants.AodTrueAmbientModeKey
import moe.rukamori.archivetune.constants.AodUnlockMethod
import moe.rukamori.archivetune.constants.AodUnlockMethodKey
import moe.rukamori.archivetune.db.entities.LyricsEntity
import moe.rukamori.archivetune.lyrics.LyricsEntry
import moe.rukamori.archivetune.lyrics.LyricsUtils
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.utils.makeTimeString
import moe.rukamori.archivetune.utils.reportException
import moe.rukamori.archivetune.utils.rememberEnumPreference
import moe.rukamori.archivetune.utils.rememberPreference
import moe.rukamori.archivetune.watchdogs.SpectrumOverlay
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.dsp.SpectrumDisplayMode
import moe.rukamori.archivetune.watchdogs.dsp.VisualizerFrame
import moe.rukamori.archivetune.watchdogs.watchDogsGridBackground

private val AodLyricsWhitespaceRegex = "\\s+".toRegex()

internal data class AodLyricsTickerData(
    val lines: List<LyricsEntry>,
    val isTtml: Boolean,
    val fallbackText: String?,
)

internal fun parseAodLyricsTickerData(lyrics: String?): AodLyricsTickerData {
    val normalizedLyrics = lyrics?.let(LyricsUtils::normalizeLyricsText).orEmpty()
    if (normalizedLyrics.isBlank() || normalizedLyrics == LyricsEntity.LYRICS_NOT_FOUND) {
        return AodLyricsTickerData(emptyList(), isTtml = false, fallbackText = null)
    }

    val isTtml = LyricsUtils.isTtml(normalizedLyrics)
    val isLineSynced = LyricsUtils.isLineSyncedLrc(normalizedLyrics)
    if (!isTtml && !isLineSynced) {
        return AodLyricsTickerData(
            lines = emptyList(),
            isTtml = false,
            fallbackText = normalizedLyrics,
        )
    }

    val lines =
        try {
            if (isTtml) {
                LyricsUtils.parseTtml(normalizedLyrics)
            } else {
                LyricsUtils.parseLyrics(normalizedLyrics)
            }
        } catch (exception: Exception) {
            reportException(exception)
            emptyList()
        }

    return AodLyricsTickerData(
        lines = lines,
        isTtml = isTtml,
        fallbackText = null,
    )
}

internal fun AodLyricsTickerData.textAt(position: Long): String? {
    if (lines.isEmpty()) return fallbackText?.takeIf { it.isNotBlank() }

    val currentLineIndex =
        LyricsUtils.findCurrentLineIndex(
            lines = lines,
            position = position,
            leadMs = if (isTtml) 0L else 300L,
        )
    return lines
        .getOrNull(currentLineIndex)
        ?.text
        ?.replace(AodLyricsWhitespaceRegex, " ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

internal fun shouldAutoActivateLockscreenHud(
    isAodEnabled: Boolean,
    shouldAutoStart: Boolean,
    requireAutoStart: Boolean,
    isKeyguardLocked: Boolean,
    hasRestorablePlayback: Boolean,
): Boolean {
    if (!isAodEnabled) return false
    if (requireAutoStart && !shouldAutoStart) return false
    if (!hasRestorablePlayback) return false
    return isKeyguardLocked || requireAutoStart
}

@Composable
fun AodPlayerScreen(
    mediaMetadata: MediaMetadata,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
    sliderPosition: Long?,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    @Suppress("UNUSED_PARAMETER") thumbnailCornerRadius: Float,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    lyricsText: String? = null,
    visualizerFrame: VisualizerFrame = VisualizerFrame.Empty,
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val view = LocalView.current

    val (showThumbnail) = rememberPreference(AodShowThumbnailKey, true)
    val (showArtist) = rememberPreference(AodShowArtistKey, true)
    val (showAlbum) = rememberPreference(AodShowAlbumKey, false)
    val (showProgress) = rememberPreference(AodShowProgressKey, true)
    val (showTimeLabels) = rememberPreference(AodShowTimeLabelsKey, true)
    val (showControls) = rememberPreference(AodShowControlsKey, true)
    val (showLyricTicker) = rememberPreference(AodShowLyricTickerKey, true)
    val (backgroundStyle) = rememberEnumPreference(AodBackgroundStyleKey, AodBackgroundStyle.PURE_BLACK)
    val (titleMaxLines) = rememberPreference(AodTitleMaxLinesKey, 1)

    val (touchLockEnabled) = rememberPreference(AodTouchLockEnabledKey, false)
    val (unlockMethod) = rememberEnumPreference(AodUnlockMethodKey, AodUnlockMethod.SLIDE)
    val (showClock) = rememberPreference(AodShowClockKey, true)
    val (clockStyle) = rememberEnumPreference(AodClockStyleKey, AodClockStyle.BOLD_DIGITAL)
    val (showBattery) = rememberPreference(AodShowBatteryKey, true)
    val (pixelShiftEnabled) = rememberPreference(AodPixelShiftEnabledKey, true)
    val (autoDimming) = rememberPreference(AodAutoDimmingKey, true)
    val (autoDimTimeout) = rememberPreference(AodAutoDimTimeoutKey, 5)
    val (gesturesEnabled) = rememberPreference(AodGesturesEnabledKey, true)
    val (autoLockEnabled) = rememberPreference(AodAutoLockEnabledKey, false)
    val (autoLockTimeout) = rememberPreference(AodAutoLockTimeoutKey, 10)
    val (marqueeTitles) = rememberPreference(AodMarqueeTitlesKey, false)
    val (trueAmbientModeEnabled) = rememberPreference(AodTrueAmbientModeKey, true)
    val (aodBrightness) = rememberPreference(AodBrightnessKey, 0.15f)
    val (proximityBlackoutEnabled) = rememberPreference(AodProximityBlackoutKey, false)

    val lyricsTickerData = remember(lyricsText) { parseAodLyricsTickerData(lyricsText) }
    val lyricsTickerText =
        remember(lyricsTickerData, position, sliderPosition) {
            lyricsTickerData.textAt(sliderPosition ?: position)
        }

    var isLocked by remember { mutableStateOf(touchLockEnabled) }
    var pixelShiftOffset by remember { mutableStateOf(IntOffset.Zero) }
    var isDimmed by remember { mutableStateOf(false) }
    var isCovered by remember { mutableStateOf(false) }
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val isAmbient = trueAmbientModeEnabled && isDimmed
    val contentAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.40f else 1.0f,
        animationSpec = tween(500),
        label = "dimAlpha",
    )

    fun resetInteraction() {
        lastInteractionTime = System.currentTimeMillis()
        if (isDimmed) isDimmed = false
    }

    LaunchedEffect(Unit) {
        resetInteraction()
    }

    LaunchedEffect(pixelShiftEnabled) {
        if (pixelShiftEnabled) {
            val shifts =
                listOf(
                    IntOffset(0, 0),
                    IntOffset(6, 4),
                    IntOffset(-6, -4),
                    IntOffset(4, -6),
                    IntOffset(-4, 6),
                )
            var index = 0
            while (true) {
                delay(60_000L)
                index = (index + 1) % shifts.size
                pixelShiftOffset = shifts[index]
            }
        } else {
            pixelShiftOffset = IntOffset.Zero
        }
    }

    LaunchedEffect(autoLockEnabled, autoLockTimeout, lastInteractionTime, isLocked) {
        if (!autoLockEnabled || isLocked) return@LaunchedEffect
        val timeoutMs = autoLockTimeout.coerceIn(3, 120) * 1000L
        delay(timeoutMs)
        isLocked = true
    }

    LaunchedEffect(autoDimming, autoDimTimeout, lastInteractionTime, isDimmed) {
        if (!autoDimming || isDimmed) return@LaunchedEffect
        val timeoutMs = autoDimTimeout.coerceIn(2, 60) * 1000L
        delay(timeoutMs)
        isDimmed = true
    }

    DisposableEffect(proximityBlackoutEnabled) {
        if (!proximityBlackoutEnabled) return@DisposableEffect onDispose {}
        val sensorManager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        val proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (proximitySensor == null) return@DisposableEffect onDispose {}

        val listener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val distance = event.values.getOrNull(0) ?: return
                    val maxRange = proximitySensor.maximumRange
                    isCovered = maxRange > 0f && distance <= (maxRange * 0.1f).coerceAtLeast(1.0f)
                }

                override fun onAccuracyChanged(
                    sensor: Sensor,
                    accuracy: Int,
                ) {}
            }
        sensorManager.registerListener(listener, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    DisposableEffect(view, aodBrightness) {
        val window = (view.context as? Activity)?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (window != null) {
            val lp = window.attributes
            lp.screenBrightness = aodBrightness.coerceIn(0.05f, 1.0f)
            window.attributes = lp
        }
        onDispose {
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = originalBrightness
                window.attributes = lp
            }
        }
    }

    BackHandler(enabled = !isLocked) {
        onExit()
    }

    val effectivePosition = sliderPosition ?: position
    val progressFraction =
        if (duration > 0L && duration != C.TIME_UNSET) {
            (effectivePosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val rootBgModifier =
        if (isAmbient) {
            Modifier.background(WatchDogsTokens.TelemetryFill)
        } else if (backgroundStyle == AodBackgroundStyle.PURE_BLACK) {
            Modifier.watchDogsGridBackground()
        } else {
            Modifier.watchDogsGridBackground()
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .then(rootBgModifier)
                .pointerInput(Unit) {
                    detectTapGestures {
                        resetInteraction()
                    }
                },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .offset { pixelShiftOffset }
                    .alpha(contentAlpha),
        ) {
            // Top ctOS Terminal Status Bar
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(WatchDogsTokens.HudWhite)
                        .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(8.dp)
                            .background(if (isPlaying) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AUDIO // LOCKED TERMINAL",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.DarkInk,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Text(
                    text = if (isPlaying) "STREAM // ACTIVE" else "STREAM // STANDBY",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.DarkInk,
                    maxLines = 1,
                )
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AodClockWidget(
                    showClock = showClock,
                    clockStyle = clockStyle,
                    showBattery = showBattery,
                    accentColor = WatchDogsTokens.CtOsCyan,
                )

                // Center ScoutX Cover Frame + Title Block
                BoxWithConstraints(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                    contentAlignment = Alignment.Center,
                ) {
                    val coverSize = minOf(maxWidth, maxHeight - 72.dp).coerceIn(136.dp, 264.dp)
                    var dragDistance by remember { mutableFloatStateOf(0f) }
                    val swipeThresholdPx = with(density) { 48.dp.toPx() }

                    Column(
                        modifier = Modifier.width(coverSize),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (showThumbnail) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(coverSize)
                                        .background(WatchDogsTokens.TelemetryFill)
                                        .border(2.dp, WatchDogsTokens.HudWhite)
                                        .pointerInput(gesturesEnabled, canSkipNext, canSkipPrevious) {
                                            if (!gesturesEnabled) return@pointerInput
                                            detectHorizontalDragGestures(
                                                onDragStart = { dragDistance = 0f },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    dragDistance += dragAmount
                                                },
                                                onDragEnd = {
                                                    resetInteraction()
                                                    when {
                                                        dragDistance <= -swipeThresholdPx && canSkipNext -> onSkipNext()
                                                        dragDistance >= swipeThresholdPx && canSkipPrevious -> onSkipPrevious()
                                                    }
                                                    dragDistance = 0f
                                                },
                                                onDragCancel = { dragDistance = 0f },
                                            )
                                        },
                            ) {
                                if (!mediaMetadata.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = mediaMetadata.thumbnailUrl,
                                        contentDescription = mediaMetadata.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    ScoutXDiamondFallback(modifier = Modifier.fillMaxSize())
                                }

                                // Signal Orange corner reticle ticks
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val tick = 10.dp.toPx()
                                    val stroke = 2.dp.toPx()
                                    drawLine(WatchDogsTokens.SignalOrange, Offset(0f, tick), Offset(tick, tick), stroke)
                                    drawLine(WatchDogsTokens.SignalOrange, Offset(tick, 0f), Offset(tick, tick), stroke)
                                    drawLine(
                                        WatchDogsTokens.SignalOrange,
                                        Offset(size.width - tick, size.height - tick),
                                        Offset(size.width, size.height - tick),
                                        stroke,
                                    )
                                    drawLine(
                                        WatchDogsTokens.SignalOrange,
                                        Offset(size.width - tick, size.height - tick),
                                        Offset(size.width - tick, size.height),
                                        stroke,
                                    )
                                }

                                Text(
                                    text = "[SCOUTX // AUDIO_FEED]",
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = WatchDogsTokens.CtOsCyan,
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.85f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                )

                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.45f)),
                                ) {
                                    SpectrumOverlay(
                                        frame = visualizerFrame,
                                        mode = SpectrumDisplayMode.BARS,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }

                        // Attached solid white ScoutX title block
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(WatchDogsTokens.HudWhite)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mediaMetadata.title.ifBlank { stringResource(R.string.no_track_playing) },
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = WatchDogsTokens.DarkInk,
                                    maxLines = titleMaxLines.coerceIn(1, 2),
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (marqueeTitles) Modifier.basicMarquee() else Modifier,
                                )
                                if (showArtist) {
                                    val artistText = mediaMetadata.artists.joinToString(", ") { it.name }
                                    val subtitle =
                                        buildString {
                                            if (artistText.isNotBlank()) append(artistText)
                                            val albumTitle = mediaMetadata.album?.title
                                            if (showAlbum && !albumTitle.isNullOrBlank()) {
                                                if (isNotEmpty()) append(" // ")
                                                append(albumTitle)
                                            }
                                        }.ifBlank { stringResource(R.string.unknown_artist) }
                                    Text(
                                        text = subtitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WatchDogsTokens.MutedSlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPlaying) "PLAYING" else "PAUSED",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.DarkInk,
                                modifier =
                                    Modifier
                                        .background(if (isPlaying) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                // Bottom-first Thumb Zone Deck
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showLyricTicker) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .background(WatchDogsTokens.CtOsCyan)
                                    .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val ribbonText =
                                lyricsTickerText?.let { "-> \"$it\"" }
                                    ?: "-> \"AUDIO // TELEMETRY READY\""
                            Text(
                                text = ribbonText,
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = WatchDogsTokens.CtOsCyanInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (showProgress) {
                        LockscreenTelemetryScrubber(
                            progressFraction = progressFraction,
                            positionMs = effectivePosition,
                            durationMs = duration,
                            showTimeLabels = showTimeLabels,
                            onSeekRatio = { ratio ->
                                resetInteraction()
                                if (duration > 0L && duration != C.TIME_UNSET) {
                                    onSeek((duration * ratio).toLong())
                                    onSeekFinished()
                                }
                            },
                        )
                    }

                    if (showControls) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TacticalControlCell(
                                label = "LOCK",
                                iconRes = R.drawable.lock,
                                contentDescription = stringResource(R.string.aod_slide_to_lock),
                                backgroundColor = WatchDogsTokens.PanelElevatedFill,
                                contentColor = WatchDogsTokens.HudWhite,
                                onClick = {
                                    resetInteraction()
                                    isLocked = true
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            TacticalControlCell(
                                label = "PREV",
                                iconRes = R.drawable.skip_previous,
                                contentDescription = stringResource(R.string.widget_previous),
                                backgroundColor = WatchDogsTokens.PanelElevatedFill,
                                contentColor = if (canSkipPrevious) WatchDogsTokens.HudWhite else WatchDogsTokens.OnSurfaceMuted.copy(alpha = 0.45f),
                                enabled = canSkipPrevious,
                                onClick = {
                                    resetInteraction()
                                    onSkipPrevious()
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            TacticalControlCell(
                                label = if (isPlaying) "PAUSE" else "PLAY",
                                iconRes = if (isPlaying) R.drawable.pause else R.drawable.play,
                                contentDescription = stringResource(if (isPlaying) R.string.widget_pause else R.string.play),
                                backgroundColor = WatchDogsTokens.CtOsCyan,
                                contentColor = WatchDogsTokens.CtOsCyanInk,
                                onClick = {
                                    resetInteraction()
                                    onPlayPause()
                                },
                                modifier = Modifier.weight(1.4f).fillMaxHeight(),
                            )
                            TacticalControlCell(
                                label = "NEXT",
                                iconRes = R.drawable.skip_next,
                                contentDescription = stringResource(R.string.next),
                                backgroundColor = WatchDogsTokens.PanelElevatedFill,
                                contentColor = if (canSkipNext) WatchDogsTokens.HudWhite else WatchDogsTokens.OnSurfaceMuted.copy(alpha = 0.45f),
                                enabled = canSkipNext,
                                onClick = {
                                    resetInteraction()
                                    onSkipNext()
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            TacticalControlCell(
                                label = "LIKE",
                                iconRes = if (isLiked) R.drawable.favorite else R.drawable.favorite_border,
                                contentDescription = stringResource(if (isLiked) R.string.action_remove_like else R.string.action_like),
                                backgroundColor = WatchDogsTokens.PanelElevatedFill,
                                contentColor = if (isLiked) WatchDogsTokens.DedSecMint else WatchDogsTokens.HudWhite,
                                onClick = {
                                    resetInteraction()
                                    onToggleLike()
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }

                    // Unlock Terminal Bar
                    var unlockDragPx by remember { mutableFloatStateOf(0f) }
                    val unlockThresholdPx = with(density) { 56.dp.toPx() }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .background(WatchDogsTokens.PanelFill)
                                .border(1.dp, WatchDogsTokens.CtOsCyan)
                                .clickable { onExit() }
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { unlockDragPx = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            unlockDragPx += dragAmount
                                        },
                                        onDragEnd = {
                                            if (abs(unlockDragPx) >= unlockThresholdPx) {
                                                onExit()
                                            }
                                            unlockDragPx = 0f
                                        },
                                        onDragCancel = { unlockDragPx = 0f },
                                    )
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "[ TAP OR SWIPE TO UNLOCK TERMINAL // RETURN ● ]",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp,
                            color = WatchDogsTokens.CtOsCyan,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (isCovered) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .zIndex(90f)
                        .background(Color.Black),
            )
        }

        if (isLocked) {
            AodTouchLockOverlay(
                isLocked = true,
                unlockMethod = unlockMethod,
                accentColor = WatchDogsTokens.CtOsCyan,
                onUnlock = {
                    resetInteraction()
                    isLocked = false
                },
                modifier = Modifier.zIndex(100f),
            )
        }
    }
}

@Composable
private fun ScoutXDiamondFallback(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(WatchDogsTokens.TelemetryFill)) {
        val cX = size.width / 2f
        val cY = size.height / 2f
        val radius = minOf(size.width, size.height) * 0.24f
        val path =
            Path().apply {
                moveTo(cX, cY - radius)
                lineTo(cX + radius, cY)
                lineTo(cX, cY + radius)
                lineTo(cX - radius, cY)
                close()
            }
        drawPath(
            path = path,
            color = WatchDogsTokens.CtOsCyan,
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun LockscreenTelemetryScrubber(
    progressFraction: Float,
    positionMs: Long,
    durationMs: Long,
    showTimeLabels: Boolean,
    onSeekRatio: (Float) -> Unit,
) {
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            onSeekRatio((offset.x / barWidthPx).coerceIn(0f, 1f))
                        }
                    },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(WatchDogsTokens.PanelElevatedFill),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(WatchDogsTokens.CtOsCyan),
                )
            }
        }
        if (showTimeLabels) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = makeTimeString(positionMs),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
                Text(
                    text = if (durationMs > 0L && durationMs != C.TIME_UNSET) makeTimeString(durationMs) else "--:--",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun TacticalControlCell(
    label: String,
    iconRes: Int,
    contentDescription: String,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier =
            modifier
                .background(backgroundColor)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = contentColor,
            maxLines = 1,
        )
    }
}
