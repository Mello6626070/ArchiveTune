/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.util.LruCache
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import moe.rukamori.archivetune.R

@UnstableApi
class ArchiveTuneMediaNotificationProvider(
    private val context: Context,
    @DrawableRes private val smallIconResId: Int,
    private val isLikedProvider: () -> Boolean = { false },
) : MediaNotification.Provider {
    private val delegate =
        DefaultMediaNotificationProvider(
            context,
            { MusicService.NOTIFICATION_ID },
            MusicService.CHANNEL_ID,
            R.string.music_player,
        ).apply {
            setSmallIcon(smallIconResId)
        }

    private val artworkCache =
        object : LruCache<String, Bitmap>(ARTWORK_CACHE_MAX_BYTES) {
            override fun sizeOf(
                key: String,
                value: Bitmap,
            ): Int = value.byteCount
        }
    private val pendingArtworkLoads = ConcurrentHashMap.newKeySet<String>()
    private val fallbackArtworkBitmap: Bitmap by lazy {
        WatchDogsNotificationBitmapRenderer.createFallbackBitmap(ARTWORK_FRAME_SIZE_PX)
    }

    @Volatile
    var latestNotification: MediaNotification? = null
        private set

    fun clearLatestNotification() {
        latestNotification = null
    }

    override fun createNotification(
        mediaSession: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        val player = mediaSession.player
        val mediaItem = player.currentMediaItem
        val metadata = mediaItem?.mediaMetadata
        val state =
            buildWatchDogsNotificationState(
                title = metadata?.title?.toString()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.no_track_playing),
                artist = metadata?.artist?.toString()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.unknown_artist),
                isPlaying = player.isPlaying,
                isLiked = isLikedProvider(),
                repeatMode = player.repeatMode,
                currentIndex = player.currentMediaItemIndex,
                totalItems = player.mediaItemCount,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
            )

        val artworkUri = metadata?.artworkUri
        val artworkBitmap = resolveOrLoadArtwork(mediaSession, artworkUri, state, onNotificationChangedCallback)

        val notification = buildCustomNotification(mediaSession, state, artworkBitmap)
        val mediaNotification = MediaNotification(MusicService.NOTIFICATION_ID, notification)
        return decorate(mediaNotification)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle,
    ): Boolean = delegate.handleCustomCommand(session, action, extras)

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        delegate.notificationChannelInfo

    private fun resolveOrLoadArtwork(
        mediaSession: MediaSession,
        artworkUri: Uri?,
        state: WatchDogsNotificationState,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): Bitmap {
        val key = artworkUri?.toString() ?: return fallbackArtworkBitmap
        artworkCache.get(key)?.let { return it }

        if (pendingArtworkLoads.add(key)) {
            runCatching {
                val future = mediaSession.bitmapLoader.loadBitmap(artworkUri)
                future.addListener(
                    {
                        pendingArtworkLoads.remove(key)
                        val loaded = runCatching { future.get() }.getOrNull() ?: return@addListener
                        val framed = WatchDogsNotificationBitmapRenderer.frameArtwork(loaded, ARTWORK_FRAME_SIZE_PX)
                        artworkCache.put(key, framed)
                        val updated = buildCustomNotification(mediaSession, state, framed)
                        val mediaNotification = decorate(MediaNotification(MusicService.NOTIFICATION_ID, updated))
                        onNotificationChangedCallback.onNotificationChanged(mediaNotification)
                    },
                    ContextCompat.getMainExecutor(context),
                )
            }.onFailure {
                pendingArtworkLoads.remove(key)
            }
        }
        return fallbackArtworkBitmap
    }

    private fun buildCustomNotification(
        mediaSession: MediaSession,
        state: WatchDogsNotificationState,
        artworkBitmap: Bitmap,
    ): Notification {
        val collapsedViews = createCollapsedRemoteViews(state, artworkBitmap)
        val expandedViews = createExpandedRemoteViews(state, artworkBitmap)

        val builder =
            NotificationCompat
                .Builder(context, MusicService.CHANNEL_ID)
                .setSmallIcon(smallIconResId)
                .setContentTitle(state.title)
                .setContentText(state.artist)
                .setSubText(state.telemetryTag)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setOngoing(state.isPlaying)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setColor(COLOR_PANEL_FILL)
                .setCustomContentView(collapsedViews)
                .setCustomBigContentView(expandedViews)
                .setCustomHeadsUpContentView(collapsedViews)

        mediaSession.sessionActivity?.let { builder.setContentIntent(it) }
        return builder.build()
    }

    private fun createCollapsedRemoteViews(
        state: WatchDogsNotificationState,
        artworkBitmap: Bitmap,
    ): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_watchdogs_collapsed).apply {
            val statusColor = if (state.isPlaying) COLOR_DEDSEC_MINT else COLOR_CTOS_CYAN
            setInt(R.id.notif_status_bar, "setBackgroundColor", statusColor)
            setImageViewBitmap(R.id.notif_artwork, artworkBitmap)
            setTextViewText(R.id.notif_telemetry_tag, state.telemetryTag)
            setTextColor(R.id.notif_telemetry_tag, statusColor)
            setTextViewText(R.id.notif_title, state.title)
            setTextViewText(R.id.notif_artist, state.artist)

            setImageViewResource(
                R.id.notif_btn_play_pause,
                if (state.isPlaying) R.drawable.pause else R.drawable.play,
            )
            setOnClickPendingIntent(
                R.id.notif_btn_prev,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_PREVIOUS, 101),
            )
            setOnClickPendingIntent(
                R.id.notif_btn_play_pause,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_PLAY_PAUSE, 102),
            )
            setOnClickPendingIntent(
                R.id.notif_btn_next,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_NEXT, 103),
            )
        }

    private fun createExpandedRemoteViews(
        state: WatchDogsNotificationState,
        artworkBitmap: Bitmap,
    ): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_watchdogs_expanded).apply {
            val headerColor = if (state.isPlaying) COLOR_DEDSEC_MINT else COLOR_CTOS_CYAN
            setInt(R.id.notif_header_strip, "setBackgroundColor", headerColor)
            setTextViewText(R.id.notif_header_title, "NOW PLAYING // PROFILER")
            setTextViewText(R.id.notif_header_queue, state.queueBadge)
            setImageViewBitmap(R.id.notif_artwork, artworkBitmap)
            setTextViewText(R.id.notif_title, state.title)
            setTextViewText(R.id.notif_artist, state.artist)
            setProgressBar(R.id.notif_progress, 1000, state.progressPermille, false)
            setTextViewText(R.id.notif_timecode, state.timecodeLabel)

            setImageViewResource(
                R.id.notif_btn_like,
                if (state.isLiked) R.drawable.favorite else R.drawable.favorite_border,
            )
            setInt(
                R.id.notif_btn_like,
                "setColorFilter",
                if (state.isLiked) COLOR_DEDSEC_MINT else COLOR_HUD_WHITE,
            )
            setImageViewResource(
                R.id.notif_btn_play_pause,
                if (state.isPlaying) R.drawable.pause else R.drawable.play,
            )
            setImageViewResource(
                R.id.notif_btn_repeat,
                when (state.repeatMode) {
                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                    Player.REPEAT_MODE_ALL -> R.drawable.repeat_on
                    else -> R.drawable.repeat
                },
            )
            setInt(
                R.id.notif_btn_repeat,
                "setColorFilter",
                if (state.repeatMode != Player.REPEAT_MODE_OFF) COLOR_DEDSEC_MINT else COLOR_HUD_WHITE,
            )

            setOnClickPendingIntent(
                R.id.notif_btn_like,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_TOGGLE_LIKE, 201),
            )
            setOnClickPendingIntent(
                R.id.notif_btn_prev,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_PREVIOUS, 202),
            )
            setOnClickPendingIntent(
                R.id.notif_btn_play_pause,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_PLAY_PAUSE, 203),
            )
            setOnClickPendingIntent(
                R.id.notif_btn_next,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_NEXT, 204),
            )
            setOnClickPendingIntent(
                R.id.notif_btn_repeat,
                serviceActionPendingIntent(MusicService.ACTION_NOTIFICATION_CYCLE_REPEAT, 205),
            )
        }

    private fun serviceActionPendingIntent(
        action: String,
        requestCode: Int,
    ): PendingIntent =
        PendingIntent.getService(
            context,
            requestCode,
            Intent(context, MusicService::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun decorate(mediaNotification: MediaNotification): MediaNotification {
        val notification = mediaNotification.notification
        val originalDeleteIntent = notification.deleteIntent
        notification.deleteIntent =
            PendingIntent.getService(
                context,
                mediaNotification.notificationId,
                Intent(context, MusicService::class.java).apply {
                    action = MusicService.ACTION_MEDIA_NOTIFICATION_DISMISSED
                    originalDeleteIntent?.let {
                        putExtra(MusicService.EXTRA_MEDIA_NOTIFICATION_DELETE_INTENT, it)
                    }
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        latestNotification = mediaNotification
        return mediaNotification
    }

    private companion object {
        const val ARTWORK_CACHE_MAX_BYTES = 4 * 1024 * 1024
        const val ARTWORK_FRAME_SIZE_PX = 168
        const val COLOR_PANEL_FILL = 0xFF121822.toInt()
        const val COLOR_CTOS_CYAN = 0xFF25E2FF.toInt()
        const val COLOR_DEDSEC_MINT = 0xFF2CE5A7.toInt()
        const val COLOR_HUD_WHITE = 0xFFFFFFFF.toInt()
    }
}

internal data class WatchDogsNotificationState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val isLiked: Boolean,
    val repeatMode: Int,
    val telemetryTag: String,
    val queueBadge: String,
    val progressPermille: Int,
    val timecodeLabel: String,
)

internal fun buildWatchDogsNotificationState(
    title: String,
    artist: String,
    isPlaying: Boolean,
    isLiked: Boolean,
    repeatMode: Int,
    currentIndex: Int,
    totalItems: Int,
    positionMs: Long,
    durationMs: Long,
): WatchDogsNotificationState {
    val telemetryTag = if (isPlaying) "AUDIO // STREAMING" else "AUDIO // PAUSED"
    val queueBadge =
        if (totalItems > 0 && currentIndex in 0 until totalItems) {
            String.format(Locale.US, "%02d / %02d", currentIndex + 1, totalItems)
        } else {
            "IDLE"
        }
    val progressPermille =
        if (durationMs > 0L) {
            ((positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * 1000f).toInt()
        } else {
            0
        }
    val statusSuffix = if (isPlaying) "STREAM READY" else "STANDBY"
    val timecodeLabel =
        "${formatNotificationDuration(positionMs)} / ${formatNotificationDuration(durationMs)} // $statusSuffix"

    return WatchDogsNotificationState(
        title = title,
        artist = artist,
        isPlaying = isPlaying,
        isLiked = isLiked,
        repeatMode = repeatMode,
        telemetryTag = telemetryTag,
        queueBadge = queueBadge,
        progressPermille = progressPermille,
        timecodeLabel = timecodeLabel,
    )
}

internal fun formatNotificationDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

internal object WatchDogsNotificationBitmapRenderer {
    private const val COLOR_TELEMETRY_FILL = 0xFF141923.toInt()
    private const val COLOR_HUD_WHITE = 0xFFFFFFFF.toInt()
    private const val COLOR_CTOS_CYAN = 0xFF25E2FF.toInt()
    private const val COLOR_SIGNAL_ORANGE = 0xFFE8441A.toInt()

    fun frameArtwork(
        source: Bitmap,
        sizePx: Int,
    ): Bitmap {
        val safeSize = sizePx.coerceIn(48, 512)
        val result = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(COLOR_TELEMETRY_FILL)

        val scale = maxOf(safeSize.toFloat() / source.width, safeSize.toFloat() / source.height)
        val matrix =
            Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    (safeSize - source.width * scale) / 2f,
                    (safeSize - source.height * scale) / 2f,
                )
            }
        canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        drawScoutXBorder(canvas, safeSize)
        return result
    }

    fun createFallbackBitmap(sizePx: Int): Bitmap {
        val safeSize = sizePx.coerceIn(48, 512)
        val result = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(COLOR_TELEMETRY_FILL)

        val c = safeSize / 2f
        val r = safeSize * 0.24f
        val path =
            Path().apply {
                moveTo(c, c - r)
                lineTo(c + r, c)
                lineTo(c, c + r)
                lineTo(c - r, c)
                close()
            }
        val diamondPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, safeSize * 0.025f)
                color = COLOR_CTOS_CYAN
            }
        canvas.drawPath(path, diamondPaint)
        drawScoutXBorder(canvas, safeSize)
        return result
    }

    private fun drawScoutXBorder(
        canvas: Canvas,
        sizePx: Int,
    ) {
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, sizePx * 0.024f)
                color = COLOR_HUD_WHITE
            }
        val inset = borderPaint.strokeWidth / 2f
        canvas.drawRect(inset, inset, sizePx - inset, sizePx - inset, borderPaint)

        val tickLen = maxOf(6f, sizePx * 0.11f)
        val tickPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, sizePx * 0.024f)
                color = COLOR_SIGNAL_ORANGE
            }
        canvas.drawLine(0f, tickLen, tickLen, tickLen, tickPaint)
        canvas.drawLine(tickLen, 0f, tickLen, tickLen, tickPaint)
        canvas.drawLine(sizePx - tickLen, sizePx - tickLen, sizePx.toFloat(), sizePx - tickLen, tickPaint)
        canvas.drawLine(sizePx - tickLen, sizePx - tickLen, sizePx - tickLen, sizePx.toFloat(), tickPaint)
    }
}
