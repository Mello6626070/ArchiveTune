package moe.rukamori.archivetune.watchdogs.ui.components

import android.content.ContentUris
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import moe.rukamori.archivetune.watchdogs.data.TrackArtworkLogic
import moe.rukamori.archivetune.watchdogs.data.TrackEntity

fun resolveTrackArtworkModel(
    track: TrackEntity,
    targetDimPx: Int = 1024,
): Any? {
    val thumb = TrackArtworkLogic.upgradeArtworkUrl(track.thumbnailUrl, targetDimPx)
    if (thumb != null) return thumb
    if (TrackArtworkLogic.shouldUseAlbumArtFallback(track.albumId, track.album)) {
        return ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            track.albumId,
        )
    }
    return track.contentUri.takeIf { it.isNotBlank() }
}

fun resolveAlbumArtworkModel(
    thumbnailUrl: String?,
    fallbackAlbumId: Long? = null,
    targetDimPx: Int = 544,
): Any? {
    val upgraded = TrackArtworkLogic.upgradeArtworkUrl(thumbnailUrl, targetDimPx)
    if (upgraded != null) return upgraded
    val albumId = fallbackAlbumId ?: 0L
    if (albumId > 0L) {
        return ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId,
        )
    }
    return null
}

/**
 * Renders crisp cover art from a URL or MediaStore URI with automatic resolution upgrade
 * and fallback across YouTube thumbnail sizes.
 */
@Composable
fun HighResArtworkImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    trackId: Long = 0L,
    targetDimPx: Int = 544,
    contentScale: ContentScale = ContentScale.Crop,
    colorFilter: ColorFilter? = null,
    alpha: Float = 1f,
) {
    val context = LocalContext.current
    val initialModel = remember(model, targetDimPx) {
        when (model) {
            is String -> TrackArtworkLogic.upgradeArtworkUrl(model, targetDimPx) ?: model
            else -> model
        }
    }
    var currentModel by remember(initialModel) { mutableStateOf(initialModel) }

    if (currentModel != null) {
        val cacheKey = TrackArtworkLogic.cacheKeyForModel(currentModel, trackId)
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(currentModel)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            colorFilter = colorFilter,
            alpha = alpha,
            onError = {
                val urlStr = currentModel as? String
                val fallback = TrackArtworkLogic.nextYtimgFallbackUrl(urlStr)
                if (fallback != null && fallback != urlStr) {
                    currentModel = fallback
                }
            },
            modifier = modifier,
        )
    }
}

/**
 * Renders per-track cover art keyed by archiveId so artwork matches the active song
 * across both local MediaStore tracks and YouTube Music streams.
 */
@Composable
fun TrackCoverImage(
    track: TrackEntity,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetDimPx: Int = 1024,
) {
    val model = resolveTrackArtworkModel(track, targetDimPx = targetDimPx)
    key(track.archiveId, model) {
        HighResArtworkImage(
            model = model,
            contentDescription = contentDescription,
            trackId = track.id,
            targetDimPx = targetDimPx,
            modifier = modifier,
        )
    }
}

/**
 * Renders a vertically aligned slice of a continuous cover backdrop so the tab strip
 * and the hub telemetry header share one unbroken image without duplication.
 */
@Composable
fun ContinuousCoverBackdrop(
    currentTrack: TrackEntity?,
    fallbackAlbumUrl: String?,
    topOffset: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    totalHeight: Dp = 280.dp,
) {
    val imageModifier = Modifier
        .fillMaxWidth()
        .height(totalHeight)
        .offset(y = -topOffset)
    Box(
        modifier = modifier.wrapContentHeight(align = Alignment.Top, unbounded = true),
    ) {
        if (currentTrack != null) {
            TrackCoverImage(
                track = currentTrack,
                contentDescription = contentDescription,
                targetDimPx = 1024,
                modifier = imageModifier,
            )
        } else if (!fallbackAlbumUrl.isNullOrBlank()) {
            HighResArtworkImage(
                model = fallbackAlbumUrl,
                contentDescription = contentDescription,
                targetDimPx = 1024,
                modifier = imageModifier,
            )
        }
    }
}
