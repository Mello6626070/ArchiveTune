package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.ContentUris
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.components.ContinuousCoverBackdrop
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.TrackCoverImage
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSeekBarRow
import moe.rukamori.archivetune.watchdogs.ui.components.resolveAlbumArtworkModel
import kotlin.math.roundToInt

internal const val HUB_NOW_PLAYING_MIN_HEIGHT_DP = 204

internal fun resolveHubNowPlayingStatus(
    hasTrack: Boolean,
    isPlaying: Boolean,
): String = when {
    !hasTrack -> "STANDBY"
    isPlaying -> "NOW PLAYING"
    else -> "PAUSED"
}

/**
 * Isometric triangle hub with barycentric touch routing.
 */
@Composable
fun TriangleHubScreen(
    selectedAction: HubNodeAction,
    albums: List<AlbumSummary>,
    trackCount: Int,
    playlistCount: Int,
    currentTrack: TrackEntity?,
    onNodeSelected: (HubNodeAction) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    shuffleEnabled: Boolean = false,
    repeatMode: Int = 0,
    isCurrentFavorite: Boolean = false,
    onPlayPause: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onSeekToFraction: (Float) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    bottomFirst: Boolean = false,
) {
    val nodes = remember { TriangleHitDetector.defaultMeshNodes() }

    Column(modifier = modifier.fillMaxSize()) {
        HubNowPlayingCard(
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
            isCurrentFavorite = isCurrentFavorite,
            trackCount = trackCount,
            playlistCount = playlistCount,
            onOpenNowPlaying = { onNodeSelected(HubNodeAction.NOW_PLAYING) },
            onPlayPause = onPlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onSeekToFraction = onSeekToFraction,
            onToggleFavorite = onToggleFavorite,
            albums = albums,
            modifier = Modifier.fillMaxWidth(),
        )
        HubTriangleMesh(
            nodes = nodes,
            selectedAction = selectedAction,
            albums = albums,
            onNodeSelected = onNodeSelected,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun HubNowPlayingCard(
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    isCurrentFavorite: Boolean,
    trackCount: Int,
    playlistCount: Int,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    albums: List<AlbumSummary> = emptyList(),
) {
    val fallbackAlbumUrl = albums.firstOrNull()?.let { alb ->
        alb.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), alb.albumId).toString()
    }
    val hasArtwork = currentTrack != null || fallbackAlbumUrl != null
    val hasTrack = currentTrack != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HUB_NOW_PLAYING_MIN_HEIGHT_DP.dp)
            .clipToBounds()
            .background(WatchDogsTokens.NavStripFill)
            .testTag("hub_telemetry_cover"),
    ) {
        if (hasArtwork) {
            ContinuousCoverBackdrop(
                currentTrack = currentTrack,
                fallbackAlbumUrl = fallbackAlbumUrl,
                topOffset = 50.dp,
                contentDescription = currentTrack?.album,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                WatchDogsTokens.PanelElevatedFill.copy(alpha = 0.78f),
                                WatchDogsTokens.SlateCanvas.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_now_playing_info")
                    .clickable(enabled = hasTrack, onClick = onOpenNowPlaying),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(WatchDogsTokens.DedSecMint),
                            )
                        }
                        Text(
                            text = resolveHubNowPlayingStatus(hasTrack = hasTrack, isPlaying = isPlaying),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$trackCount LOCAL + STREAM",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.DedSecMint,
                        )
                        Text(
                            text = "$playlistCount PLAYLISTS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.MutedInactiveTab,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(
                                width = 1.5.dp,
                                color = if (hasTrack) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderSubtle,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        WatchDogsDiamondFallback(
                            modifier = Modifier.fillMaxSize(),
                            diamondSize = 52.dp,
                            iconSize = 20.dp,
                        )
                        if (currentTrack != null) {
                            TrackCoverImage(
                                track = currentTrack,
                                contentDescription = currentTrack.album,
                                targetDimPx = 544,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (!fallbackAlbumUrl.isNullOrBlank()) {
                            HighResArtworkImage(
                                model = fallbackAlbumUrl,
                                contentDescription = null,
                                targetDimPx = 544,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = currentTrack?.title ?: "SELECT CATEGORY BELOW",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            letterSpacing = 0.4.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (currentTrack != null) {
                                currentTrack.artist
                            } else {
                                "Tap Play or select a category below"
                            },
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (currentTrack != null && currentTrack.album.isNotBlank()) {
                            Text(
                                text = currentTrack.album,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.MutedInactiveTab,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (currentTrack != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("hub_media_favorite"),
                        ) {
                            Icon(
                                imageVector = if (isCurrentFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isCurrentFavorite) "Unfavorite" else "Favorite",
                                tint = if (isCurrentFavorite) WatchDogsTokens.SignalOrange else WatchDogsTokens.OnSurfaceMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            WatchDogsSeekBarRow(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeekToFraction = onSeekToFraction,
                trackColor = WatchDogsTokens.BorderStroke,
                elapsedColor = WatchDogsTokens.CtOsCyan,
                durationColor = WatchDogsTokens.MutedInactiveTab,
                scrubberTestTag = "hub_media_scrubber",
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_media_controls"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("hub_media_shuffle"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    enabled = hasTrack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hub_media_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = if (hasTrack) WatchDogsTokens.HudWhite else WatchDogsTokens.MutedSlateText,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) WatchDogsTokens.CtOsCyan else WatchDogsTokens.PanelFill)
                        .border(2.dp, WatchDogsTokens.CtOsCyan, CircleShape)
                        .testTag("hub_media_play_pause")
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = if (isPlaying) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                        modifier = Modifier.size(32.dp),
                    )
                }

                IconButton(
                    onClick = onNext,
                    enabled = hasTrack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hub_media_next"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = if (hasTrack) WatchDogsTokens.HudWhite else WatchDogsTokens.MutedSlateText,
                        modifier = Modifier.size(28.dp),
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("hub_media_repeat"),
                ) {
                    Icon(
                        imageVector = if (repeatMode == 2) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode > 0) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.BottomCenter)
                .background(WatchDogsTokens.BorderStroke),
        )
    }
}

@Composable
private fun HubTriangleMesh(
    nodes: List<HubTriangleNode>,
    selectedAction: HubNodeAction,
    albums: List<AlbumSummary>,
    onNodeSelected: (HubNodeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grayscale = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

    BoxWithConstraints(
        modifier = modifier
            .background(WatchDogsTokens.SlateCanvas)
            .testTag("triangle_hub_mesh"),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(nodes, widthPx, heightPx) {
                    detectTapGestures { offset ->
                        TriangleHitDetector.findHitNode(
                            nodes = nodes,
                            px = offset.x,
                            py = offset.y,
                            width = widthPx,
                            height = heightPx,
                        )?.let { hit ->
                            onNodeSelected(hit.action)
                        }
                    }
                },
        ) {
            nodes.forEachIndexed { index, node ->
                val isSelected = node.action == selectedAction
                val album = albums.getOrNull(index % albums.size.coerceAtLeast(1))
                val triShape = remember(node) {
                    GenericShape { size, _ ->
                        val scaled = node.scaledTo(size.width, size.height)
                        moveTo(scaled.ax, scaled.ay)
                        lineTo(scaled.bx, scaled.by)
                        lineTo(scaled.cx, scaled.cy)
                        close()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(triShape)
                        .background(
                            if (isSelected) WatchDogsTokens.DedSecMint else WatchDogsTokens.PanelFill,
                        ),
                ) {
                    if (!isSelected && album != null) {
                        val artModel: Any? = resolveAlbumArtworkModel(
                            thumbnailUrl = album.thumbnailUrl,
                            fallbackAlbumId = album.albumId,
                            targetDimPx = 544,
                        )
                        HighResArtworkImage(
                            model = artModel,
                            contentDescription = node.label,
                            targetDimPx = 544,
                            colorFilter = grayscale,
                            alpha = 0.28f,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 1.5.dp.toPx()
                nodes.forEach { node ->
                    val scaled = node.scaledTo(size.width, size.height)
                    val isSelected = node.action == selectedAction
                    val path = Path().apply {
                        moveTo(scaled.ax, scaled.ay)
                        lineTo(scaled.bx, scaled.by)
                        lineTo(scaled.cx, scaled.cy)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = if (isSelected) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderSubtle,
                        style = Stroke(width = strokeWidth),
                    )
                }
            }

            val labelHalfWidthPx = with(density) { 54.dp.toPx() }
            val labelHalfHeightPx = with(density) { 20.dp.toPx() }
            val renderedActions = mutableSetOf<HubNodeAction>()
            nodes.forEach { node ->
                if (node.action in renderedActions) return@forEach
                renderedActions.add(node.action)
                val isSelected = node.action == selectedAction
                val scaled = node.scaledTo(widthPx, heightPx)
                val (displayCx, displayCy) = if (node.action == HubNodeAction.SHUFFLE) {
                    val other = nodes.firstOrNull { it !== node && it.action == HubNodeAction.SHUFFLE }
                    if (other != null) {
                        val otherScaled = other.scaledTo(widthPx, heightPx)
                        Pair((scaled.centroidX + otherScaled.centroidX) / 2f, (scaled.centroidY + otherScaled.centroidY) / 2f)
                    } else {
                        Pair(scaled.centroidX, scaled.centroidY)
                    }
                } else {
                    Pair(scaled.centroidX, scaled.centroidY)
                }
                val cx = displayCx.coerceIn(labelHalfWidthPx, (widthPx - labelHalfWidthPx).coerceAtLeast(labelHalfWidthPx))
                val cy = displayCy.coerceIn(labelHalfHeightPx, (heightPx - labelHalfHeightPx).coerceAtLeast(labelHalfHeightPx))

                Column(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (cx - labelHalfWidthPx).roundToInt(),
                                y = (cy - labelHalfHeightPx).roundToInt(),
                            )
                        }
                        .size(width = 108.dp, height = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (node.showPlusBadge) {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) WatchDogsTokens.DarkInk else WatchDogsTokens.SignalOrange,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp,
                                    color = WatchDogsTokens.HudWhite,
                                    lineHeight = 9.sp,
                                )
                            }
                        }
                        Text(
                            text = node.label,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = if (isSelected) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = node.subLabel,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = if (isSelected) WatchDogsTokens.DedSecMintDarkText else WatchDogsTokens.CtOsCyan,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
