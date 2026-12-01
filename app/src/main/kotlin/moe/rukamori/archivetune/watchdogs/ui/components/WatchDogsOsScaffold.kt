package moe.rukamori.archivetune.watchdogs.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.WatchDogsDestination
import moe.rukamori.archivetune.watchdogs.ui.shouldShowMiniPlayer
import java.util.Locale
import kotlin.math.roundToInt

private val ScrubberTrackGray = Color(0xFFD0D7E2)
private val MutedSlateLabel = WatchDogsTokens.OnSurfaceMuted
private val TabInactiveFill = WatchDogsTokens.NavStripFill

/**
 * Draws diagonal sketch hatch lines across a surface to emulate Watch Dogs stencil textures.
 */
fun Modifier.watchDogsSketchHatch(
    lineColor: Color,
    spacing: Dp = 8.dp,
    strokeWidth: Dp = 1.2.dp,
): Modifier = this
    .clipToBounds()
    .drawBehind {
        val spacingPx = spacing.toPx()
        val strokePx = strokeWidth.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(
                color = lineColor,
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = strokePx,
            )
            x += spacingPx
        }
    }

/**
 * Draws a subtle 20.dp architectural grid across the dark canvas.
 */
fun Modifier.watchDogsGridBackground(): Modifier = this
    .clipToBounds()
    .background(WatchDogsTokens.SlateCanvas)
    .drawBehind {
        val spacingPx = 20.dp.toPx()
        val stroke = 1.dp.toPx()
        val lineColor = WatchDogsTokens.GridLine.copy(alpha = 0.85f)
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = stroke,
            )
            x += spacingPx
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = stroke,
            )
            y += spacingPx
        }
    }

data class OsTransportState(
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val trackTitle: String = "NO STREAM ACTIVE",
    val hasActiveTrack: Boolean = false,
    val codecLabel: String = "IDLE",
    val trackCount: Int = 0,
    val eqEnabled: Boolean = false,
    val currentTrack: TrackEntity? = null,
    val fallbackAlbumUrl: String? = null,
)

@Composable
fun WatchDogsOsScaffold(
    activeDestination: WatchDogsDestination,
    transport: OsTransportState,
    showNavigationTabs: Boolean,
    onSelectDestination: (WatchDogsDestination) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    compactBottomFirst: Boolean = false,
    showChromeBars: Boolean = true,
    onOpenSettings: (() -> Unit)? = null,
    onOpenPlayer: () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showTransport = showChromeBars && !(compactBottomFirst && isImeVisible)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas)
            .statusBarsPadding()
            .then(if (!showChromeBars) Modifier.navigationBarsPadding() else Modifier)
            .displayCutoutPadding()
            .imePadding(),
    ) {
        if (showChromeBars) {
            MusicOnDemandTopBar(
                activeDestination = activeDestination,
                currentTrackTitle = if (transport.hasActiveTrack) transport.trackTitle else null,
                trackCount = transport.trackCount,
                onOpenSettings = onOpenSettings,
            )
            if (showNavigationTabs) {
                WatchDogsNavTabStrip(
                    activeDestination = activeDestination,
                    onSelectDestination = onSelectDestination,
                    currentTrack = transport.currentTrack,
                    fallbackAlbumUrl = transport.fallbackAlbumUrl,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .watchDogsGridBackground(),
            content = content,
        )
        if (showTransport) {
            if (activeDestination == WatchDogsDestination.PLAYER || !compactBottomFirst) {
                WhiteTransportScrubberBar(
                    transport = transport,
                    onPlayPause = onPlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onSeekToFraction = onSeekToFraction,
                )
            } else if (shouldShowMiniPlayer(activeDestination, transport.hasActiveTrack)) {
                WatchDogsMiniPlayer(
                    transport = transport,
                    onOpenPlayer = onOpenPlayer,
                    onPlayPause = onPlayPause,
                )
            }
        }
    }
}

@Composable
private fun MusicOnDemandTopBar(
    activeDestination: WatchDogsDestination,
    currentTrackTitle: String?,
    trackCount: Int,
    onOpenSettings: (() -> Unit)?,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val readyText = when {
        currentTrackTitle != null -> "Audio Stream READY! • $currentTrackTitle"
        activeDestination == WatchDogsDestination.DISCOVER -> "Audio Engine READY! • YouTube Mixes Synced"
        else -> "Audio Engine READY! • $trackCount Local + YT Stream"
    }

    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(width = 1.dp, color = WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onOpenSettings != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .testTag("os_settings_button")
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MutedSlateLabel,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Text(
                text = "MUSIC ON DEMAND",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                letterSpacing = 1.0.sp,
                color = WatchDogsTokens.HudWhite,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp)
                    .background(WatchDogsTokens.DedSecMint)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = WatchDogsTokens.DedSecMintDarkText,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = readyText,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.DedSecMintDarkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(WatchDogsTokens.CtOsCyan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(width = 1.dp, color = WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (onOpenSettings != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("os_settings_button")
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MutedSlateLabel,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Text(
                    text = "? ?",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MutedSlateLabel,
                )
            }
            Text(
                text = "MUSIC ON DEMAND",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
                color = WatchDogsTokens.HudWhite,
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(WatchDogsTokens.CtOsCyan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(WatchDogsTokens.DedSecMint)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = WatchDogsTokens.DedSecMintDarkText,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = readyText,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.DedSecMintDarkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun WatchDogsNavTabStrip(
    activeDestination: WatchDogsDestination,
    onSelectDestination: (WatchDogsDestination) -> Unit,
    modifier: Modifier = Modifier,
    currentTrack: TrackEntity? = null,
    fallbackAlbumUrl: String? = null,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val stripHeight = if (isLandscape) 36.dp else 50.dp
    val tabTouchMinHeight = if (isLandscape) 32.dp else 40.dp
    val tabVisualHeight = if (isLandscape) 26.dp else 30.dp
    val hasArtwork = currentTrack != null || !fallbackAlbumUrl.isNullOrBlank()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stripHeight)
            .clipToBounds()
            .background(WatchDogsTokens.NavStripFill),
    ) {
        if (hasArtwork && activeDestination == WatchDogsDestination.HUB) {
            ContinuousCoverBackdrop(
                currentTrack = currentTrack,
                fallbackAlbumUrl = fallbackAlbumUrl,
                topOffset = 0.dp,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                WatchDogsTokens.NavStripFill.copy(alpha = 0.70f),
                                WatchDogsTokens.PanelElevatedFill.copy(alpha = 0.85f),
                            ),
                        ),
                    ),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WatchDogsDestination.primaryTabs.forEach { destination ->
                val isSelected = destination == activeDestination
                val tabBackground =
                    if (isSelected) WatchDogsTokens.CtOsCyan else TabInactiveFill.copy(alpha = 0.85f)
                val textColor =
                    if (isSelected) WatchDogsTokens.DarkInk else WatchDogsTokens.MutedInactiveTab

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = tabTouchMinHeight)
                        .testTag("nav_tab_${destination.name}")
                        .clickable { onSelectDestination(destination) }
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabVisualHeight)
                            .background(tabBackground)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.watchDogsSketchHatch(
                                        lineColor = WatchDogsTokens.DarkInk.copy(alpha = 0.25f),
                                        spacing = 5.dp,
                                        strokeWidth = 1.dp,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = destination.label.uppercase(Locale.US),
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = textColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WatchDogsMiniPlayer(
    transport: OsTransportState,
    onOpenPlayer: () -> Unit,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayTitle = transport.currentTrack
        ?.artist
        ?.takeIf { it.isNotBlank() }
        ?.let { artist -> "$artist • ${transport.trackTitle}" }
        ?: transport.trackTitle

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.HudWhite)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(WatchDogsTokens.CtOsCyan),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .testTag("watchdogs_mini_player")
                    .clickable(onClick = onOpenPlayer),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = displayTitle,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatDuration(transport.positionMs)} / ${formatDuration(transport.durationMs)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.MutedLightText,
                )
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                    .background(WatchDogsTokens.DarkInk)
                    .testTag("mini_player_play_pause")
                    .clickable(onClick = onPlayPause)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (transport.isPlaying) "||" else "▶",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.HudWhite,
                )
            }
        }
    }
}

@Composable
private fun WhiteTransportScrubberBar(
    transport: OsTransportState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.HudWhite)
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ScrubberTrackGray),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = WatchDogsTokens.DarkInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(WatchDogsTokens.HudWhite)
                        .border(2.dp, WatchDogsTokens.CtOsCyan, CircleShape)
                        .testTag("transport_play_pause")
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (transport.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (transport.isPlaying) "Pause" else "Play",
                        tint = WatchDogsTokens.DarkInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = WatchDogsTokens.DarkInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
                WatchDogsSeekBarRow(
                    positionMs = transport.positionMs,
                    durationMs = transport.durationMs,
                    onSeekToFraction = onSeekToFraction,
                    trackColor = ScrubberTrackGray,
                    elapsedColor = WatchDogsTokens.CtOsCyan,
                    durationColor = WatchDogsTokens.CtOsCyan,
                    scrubberTestTag = "transport_scrubber",
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (transport.shuffleEnabled) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.MutedSlateText,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (transport.repeatMode == 2) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (transport.repeatMode > 0) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.MutedSlateText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.HudWhite)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ScrubberTrackGray),
        )
        WatchDogsSeekBarRow(
            positionMs = transport.positionMs,
            durationMs = transport.durationMs,
            onSeekToFraction = onSeekToFraction,
            trackColor = ScrubberTrackGray,
            elapsedColor = WatchDogsTokens.CtOsCyan,
            durationColor = WatchDogsTokens.CtOsCyan,
            scrubberTestTag = "transport_scrubber",
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconButton(onClick = onCycleRepeat, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = if (transport.repeatMode == 2) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    contentDescription = "Repeat",
                    tint = if (transport.repeatMode > 0) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.MutedSlateText,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(26.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(WatchDogsTokens.HudWhite)
                    .border(2.dp, WatchDogsTokens.CtOsCyan, CircleShape)
                    .testTag("transport_play_pause")
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (transport.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (transport.isPlaying) "Pause" else "Play",
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(26.dp),
                )
            }
            IconButton(onClick = onToggleShuffle, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (transport.shuffleEnabled) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.MutedSlateText,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

internal fun computeProgressFraction(positionMs: Long, durationMs: Long): Float =
    if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

@Composable
internal fun WatchDogsSeekBarRow(
    positionMs: Long,
    durationMs: Long,
    onSeekToFraction: (Float) -> Unit,
    trackColor: Color,
    elapsedColor: Color,
    durationColor: Color,
    scrubberTestTag: String,
    modifier: Modifier = Modifier,
) {
    val progress = computeProgressFraction(positionMs, durationMs)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = formatDuration(positionMs),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = elapsedColor,
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag(scrubberTestTag)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            onSeekToFraction((offset.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            onSeekToFraction((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val trackWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val indicatorWidthPx = with(LocalDensity.current) { 6.dp.toPx() }
            val indicatorOffsetX = ((trackWidthPx - indicatorWidthPx) * progress).roundToInt().coerceAtLeast(0)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(trackColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(WatchDogsTokens.CtOsCyan),
                )
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetX, 0) }
                    .width(6.dp)
                    .height(12.dp)
                    .background(WatchDogsTokens.CtOsCyan),
            )
        }

        Text(
            text = formatDuration(durationMs),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = durationColor,
        )
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
