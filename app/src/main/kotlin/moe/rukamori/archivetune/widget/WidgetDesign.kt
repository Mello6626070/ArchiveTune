/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.MainActivity
import moe.rukamori.archivetune.R

@Immutable
internal data class WidgetPlaybackState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artPath: String?,
    val isAvailable: Boolean,
    val dominantColor: Int?,
    val playbackPosition: Float,
)

@Immutable
internal data class WidgetPalette(
    val primary: ColorProvider,
    val onPrimary: ColorProvider,
    val secondary: ColorProvider,
    val onSecondary: ColorProvider,
    val tertiary: ColorProvider,
    val surface: ColorProvider,
    val onSurface: ColorProvider,
    val onSurfaceVariant: ColorProvider,
    val primaryContainer: ColorProvider,
    val secondaryContainer: ColorProvider,
    val scoutXSurface: ColorProvider,
    val onScoutXSurface: ColorProvider,
    val onScoutXVariant: ColorProvider,
    val progress: ColorProvider,
    val progressTrack: ColorProvider,
    val artworkFallback: ColorProvider,
    val border: ColorProvider,
)

internal enum class FrameStyle {
    NONE,
    SCOUTX_SQUARE,
    CTOS_RADAR,
}

internal fun Preferences.toWidgetPlaybackState(context: Context): WidgetPlaybackState {
    val isAvailable = this[MusicWidgetKeys.IS_AVAILABLE] ?: false
    val rawTitle = this[MusicWidgetKeys.TRACK_TITLE].orEmpty()
    val rawArtist = this[MusicWidgetKeys.TRACK_ARTIST].orEmpty()

    return WidgetPlaybackState(
        title =
            rawTitle.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.no_track_playing),
        artist =
            when {
                !isAvailable -> context.getString(R.string.widget_tap_to_open)
                rawArtist.isNotBlank() -> rawArtist
                else -> context.getString(R.string.unknown_artist)
            },
        isPlaying = this[MusicWidgetKeys.IS_PLAYING] ?: false,
        artPath = this[MusicWidgetKeys.ART_PATH],
        isAvailable = isAvailable,
        dominantColor = this[MusicWidgetKeys.DOMINANT_COLOR],
        playbackPosition = (this[MusicWidgetKeys.PLAYBACK_POSITION] ?: 0f).coerceIn(0f, 1f),
    )
}

@Composable
internal fun WidgetTheme(
    @Suppress("UNUSED_PARAMETER") dominantColor: Int?,
    content: @Composable (WidgetPalette) -> Unit,
) {
    GlanceTheme(colors = ArchiveTuneWidgetColors.providers) {
        content(rememberWatchDogsWidgetPalette())
    }
}

internal fun createWatchDogsWidgetPalette(): WidgetPalette =
    WidgetPalette(
        primary = fixedColor(WatchDogsWidgetTokens.CtOsCyan),
        onPrimary = fixedColor(WatchDogsWidgetTokens.DarkInk),
        secondary = fixedColor(WatchDogsWidgetTokens.DedSecMint),
        onSecondary = fixedColor(WatchDogsWidgetTokens.DarkInk),
        tertiary = fixedColor(WatchDogsWidgetTokens.SignalOrange),
        surface = fixedColor(WatchDogsWidgetTokens.PanelFill),
        onSurface = fixedColor(WatchDogsWidgetTokens.HudWhite),
        onSurfaceVariant = fixedColor(WatchDogsWidgetTokens.OnSurfaceMuted),
        primaryContainer = fixedColor(WatchDogsWidgetTokens.PanelElevatedFill),
        secondaryContainer = fixedColor(WatchDogsWidgetTokens.SlateCanvas),
        scoutXSurface = fixedColor(WatchDogsWidgetTokens.HudWhite),
        onScoutXSurface = fixedColor(WatchDogsWidgetTokens.DarkInk),
        onScoutXVariant = fixedColor(WatchDogsWidgetTokens.MutedSlateText),
        progress = fixedColor(WatchDogsWidgetTokens.CtOsCyan),
        progressTrack = fixedColor(WatchDogsWidgetTokens.PanelElevatedFill),
        artworkFallback = fixedColor(WatchDogsWidgetTokens.TelemetryFill),
        border = fixedColor(WatchDogsWidgetTokens.BorderStroke),
    )

@Composable
private fun rememberWatchDogsWidgetPalette(): WidgetPalette =
    remember { createWatchDogsWidgetPalette() }

internal object WatchDogsWidgetTokens {
    val SlateCanvas = Color(0xFF1A1F2B)
    val PanelFill = Color(0xFF121822)
    val PanelElevatedFill = Color(0xFF1E2533)
    val TelemetryFill = Color(0xFF141923)
    val BorderStroke = Color(0xFF2D3648)
    val CtOsCyan = Color(0xFF25E2FF)
    val DedSecMint = Color(0xFF2CE5A7)
    val SignalOrange = Color(0xFFE8441A)
    val HudWhite = Color(0xFFFFFFFF)
    val DarkInk = Color(0xFF141923)
    val MutedSlateText = Color(0xFF475569)
    val OnSurfaceMuted = Color(0xFF9AB0C8)
}

private fun fixedColor(color: Color): ColorProvider = ColorProvider(day = color, night = color)

@Composable
internal fun WidgetHudHeaderStrip(
    label: String,
    statusTag: String,
    palette: WidgetPalette,
    accentMint: Boolean = false,
    modifier: GlanceModifier = GlanceModifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(if (accentMint) palette.secondary else palette.primary)
                .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = GlanceModifier.defaultWeight(),
            style =
                TextStyle(
                    color = palette.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
            maxLines = 1,
        )
        Text(
            text = statusTag,
            style =
                TextStyle(
                    color = palette.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
            maxLines = 1,
        )
    }
}

@Composable
internal fun WidgetArtwork(
    artPath: String?,
    context: Context,
    contentDescription: String?,
    targetSize: Dp,
    cornerRadius: Dp,
    palette: WidgetPalette,
    modifier: GlanceModifier = GlanceModifier,
    fallbackIconSize: Dp = targetSize * 0.54f,
    circular: Boolean = false,
    frameStyle: FrameStyle = if (circular) FrameStyle.CTOS_RADAR else FrameStyle.SCOUTX_SQUARE,
) {
    val targetPx =
        (targetSize.value * context.resources.displayMetrics.density)
            .toInt()
            .coerceIn(64, 768)
    val bitmap =
        key(artPath, targetPx, frameStyle) {
            produceState<Bitmap?>(initialValue = null) {
                value =
                    withContext(Dispatchers.IO) {
                        WidgetArtworkCache.decodeOrFallback(artPath, targetPx, frameStyle)
                    }
            }
        }.value

    Box(modifier = modifier) {
        if (bitmap != null) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(cornerRadius),
            )
        } else {
            Box(
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(cornerRadius)
                        .background(palette.artworkFallback),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.music_note),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(palette.primary),
                    modifier = GlanceModifier.size(fallbackIconSize),
                )
            }
        }
    }
}

@Composable
internal fun WidgetControlButton(
    modifier: GlanceModifier,
    action: Action,
    @DrawableRes icon: Int,
    contentDescription: String,
    backgroundColor: ColorProvider,
    contentColor: ColorProvider,
    cornerRadius: Dp = 2.dp,
    iconSize: Dp = 20.dp,
) {
    Box(
        modifier =
            modifier
                .background(backgroundColor)
                .cornerRadius(cornerRadius)
                .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(contentColor),
            modifier = GlanceModifier.size(iconSize),
        )
    }
}

internal fun openArchiveTuneAction(context: Context): Action =
    actionStartActivity(
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
    )

internal fun playPauseAction(): Action = actionRunCallback<PlayPauseAction>()

internal fun skipNextAction(): Action = actionRunCallback<SkipNextAction>()

internal fun skipPreviousAction(): Action = actionRunCallback<SkipPrevAction>()

internal object ArchiveTuneWidgetColors {
    private val darkWatchDogs =
        darkColorScheme(
            primary = WatchDogsWidgetTokens.CtOsCyan,
            onPrimary = WatchDogsWidgetTokens.DarkInk,
            primaryContainer = WatchDogsWidgetTokens.PanelElevatedFill,
            onPrimaryContainer = WatchDogsWidgetTokens.HudWhite,
            secondary = WatchDogsWidgetTokens.DedSecMint,
            onSecondary = WatchDogsWidgetTokens.DarkInk,
            secondaryContainer = WatchDogsWidgetTokens.SlateCanvas,
            onSecondaryContainer = WatchDogsWidgetTokens.HudWhite,
            tertiary = WatchDogsWidgetTokens.SignalOrange,
            onTertiary = WatchDogsWidgetTokens.HudWhite,
            surface = WatchDogsWidgetTokens.PanelFill,
            onSurface = WatchDogsWidgetTokens.HudWhite,
            onSurfaceVariant = WatchDogsWidgetTokens.OnSurfaceMuted,
            surfaceVariant = WatchDogsWidgetTokens.PanelElevatedFill,
        )

    val providers =
        ColorProviders(
            light =
                lightColorScheme(
                    primary = WatchDogsWidgetTokens.CtOsCyan,
                    onPrimary = WatchDogsWidgetTokens.DarkInk,
                    primaryContainer = WatchDogsWidgetTokens.PanelElevatedFill,
                    onPrimaryContainer = WatchDogsWidgetTokens.HudWhite,
                    secondary = WatchDogsWidgetTokens.DedSecMint,
                    onSecondary = WatchDogsWidgetTokens.DarkInk,
                    secondaryContainer = WatchDogsWidgetTokens.SlateCanvas,
                    onSecondaryContainer = WatchDogsWidgetTokens.HudWhite,
                    tertiary = WatchDogsWidgetTokens.SignalOrange,
                    onTertiary = WatchDogsWidgetTokens.HudWhite,
                    surface = WatchDogsWidgetTokens.PanelFill,
                    onSurface = WatchDogsWidgetTokens.HudWhite,
                    onSurfaceVariant = WatchDogsWidgetTokens.OnSurfaceMuted,
                    surfaceVariant = WatchDogsWidgetTokens.PanelElevatedFill,
                ),
            dark = darkWatchDogs,
        )
}

@Composable
internal fun WidgetTrackInfo(
    state: WidgetPlaybackState,
    palette: WidgetPalette,
    modifier: GlanceModifier = GlanceModifier,
    titleSize: Int = 15,
    titleLines: Int = 1,
    showArtist: Boolean = true,
    onLightScoutXSurface: Boolean = false,
) {
    val titleColor = if (onLightScoutXSurface) palette.onScoutXSurface else palette.onSurface
    val artistColor = if (onLightScoutXSurface) palette.onScoutXVariant else palette.onSurfaceVariant
    Column(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = state.title,
            style = TextStyle(color = titleColor, fontSize = titleSize.sp, fontWeight = FontWeight.Bold),
            maxLines = titleLines,
        )
        if (showArtist) {
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = state.artist,
                style = TextStyle(color = artistColor, fontSize = 11.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun WidgetPlayPauseButton(
    state: WidgetPlaybackState,
    palette: WidgetPalette,
    context: Context,
    modifier: GlanceModifier = GlanceModifier.size(40.dp),
    cornerRadius: Dp = 2.dp,
    useMintAccent: Boolean = false,
) {
    val bgColor = if (useMintAccent) palette.secondary else palette.primary
    val fgColor = if (useMintAccent) palette.onSecondary else palette.onPrimary
    WidgetControlButton(
        modifier = modifier,
        action = playPauseAction(),
        icon = if (state.isPlaying) R.drawable.pause else R.drawable.play,
        contentDescription = context.getString(if (state.isPlaying) R.string.widget_pause else R.string.play),
        backgroundColor = bgColor,
        contentColor = fgColor,
        cornerRadius = cornerRadius,
        iconSize = 24.dp,
    )
}

@Composable
internal fun WidgetSkipButton(
    forward: Boolean,
    palette: WidgetPalette,
    context: Context,
    modifier: GlanceModifier = GlanceModifier.size(40.dp),
    backgroundColor: ColorProvider = palette.primaryContainer,
) {
    WidgetControlButton(
        modifier = modifier,
        action = if (forward) skipNextAction() else skipPreviousAction(),
        icon = if (forward) R.drawable.skip_next else R.drawable.skip_previous,
        contentDescription = context.getString(if (forward) R.string.next else R.string.widget_previous),
        backgroundColor = backgroundColor,
        contentColor = palette.onSurface,
        cornerRadius = 2.dp,
        iconSize = 20.dp,
    )
}

@Composable
internal fun WidgetTransportControls(
    state: WidgetPlaybackState,
    palette: WidgetPalette,
    context: Context,
    modifier: GlanceModifier = GlanceModifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WidgetSkipButton(forward = false, palette = palette, context = context)
        Spacer(GlanceModifier.width(6.dp))
        WidgetPlayPauseButton(state = state, palette = palette, context = context)
        Spacer(GlanceModifier.width(6.dp))
        WidgetSkipButton(forward = true, palette = palette, context = context)
    }
}

@Composable
internal fun WidgetPlaybackProgress(
    state: WidgetPlaybackState,
    palette: WidgetPalette,
    modifier: GlanceModifier = GlanceModifier,
) {
    LinearProgressIndicator(
        progress = state.playbackPosition,
        color = palette.progress,
        backgroundColor = palette.progressTrack,
        modifier = modifier.fillMaxWidth().height(4.dp).cornerRadius(0.dp),
    )
}

internal object WidgetArtworkCache {
    private const val CacheSizeBytes = 4 * 1024 * 1024
    private const val COLOR_TELEMETRY_FILL = 0xFF141923.toInt()
    private const val COLOR_PANEL_FILL = 0xFF121822.toInt()
    private const val COLOR_HUD_WHITE = 0xFFFFFFFF.toInt()
    private const val COLOR_CTOS_CYAN = 0xFF25E2FF.toInt()
    private const val COLOR_DEDSEC_MINT = 0xFF2CE5A7.toInt()
    private const val COLOR_SIGNAL_ORANGE = 0xFFE8441A.toInt()

    private val cache =
        object : LruCache<String, Bitmap>(CacheSizeBytes) {
            override fun sizeOf(
                key: String,
                value: Bitmap,
            ): Int = value.byteCount
        }

    fun decodeOrFallback(
        path: String?,
        targetPx: Int,
        frameStyle: FrameStyle,
    ): Bitmap {
        val safePx = targetPx.coerceIn(48, 768)
        if (path != null) {
            val file = File(path)
            if (file.exists() && file.length() > 0L) {
                val cacheKey = "${file.absolutePath}:${file.lastModified()}:$safePx:$frameStyle"
                cache.get(cacheKey)?.let { return it }

                val decoded = decodeScaledFile(file, safePx)
                val framed = frameBitmap(decoded, safePx, frameStyle)
                if (decoded != null && decoded !== framed) {
                    decoded.recycle()
                }
                cache.put(cacheKey, framed)
                return framed
            }
        }
        val fallbackKey = "fallback:$safePx:$frameStyle"
        cache.get(fallbackKey)?.let { return it }
        val fallback = frameBitmap(null, safePx, frameStyle)
        cache.put(fallbackKey, fallback)
        return fallback
    }

    fun frameBitmap(
        source: Bitmap?,
        targetPx: Int,
        frameStyle: FrameStyle,
    ): Bitmap {
        val safePx = targetPx.coerceIn(48, 768)
        return when (frameStyle) {
            FrameStyle.NONE -> source ?: createDiamondFallback(safePx)
            FrameStyle.SCOUTX_SQUARE -> renderScoutXSquare(source, safePx)
            FrameStyle.CTOS_RADAR -> renderCtosRadar(source, safePx)
        }
    }

    private fun decodeScaledFile(
        file: File,
        targetPx: Int,
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options =
            BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds, targetPx, targetPx)
            }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val scale = targetPx.toFloat() / maxOf(decoded.width, decoded.height)
        return if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            ).also { if (it !== decoded) decoded.recycle() }
        } else {
            decoded
        }
    }

    private fun renderScoutXSquare(
        source: Bitmap?,
        size: Int,
    ): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(COLOR_TELEMETRY_FILL)

        if (source != null) {
            drawCenterCropped(canvas, source, size.toFloat(), size.toFloat())
        } else {
            drawDiamondReticle(canvas, size)
        }

        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, size * 0.02f)
                color = COLOR_HUD_WHITE
            }
        val inset = borderPaint.strokeWidth / 2f
        canvas.drawRect(inset, inset, size - inset, size - inset, borderPaint)

        val tickLen = maxOf(6f, size * 0.1f)
        val tickPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, size * 0.022f)
                color = COLOR_SIGNAL_ORANGE
            }
        // Top-left and bottom-right Signal Orange corner reticles
        canvas.drawLine(0f, tickLen, tickLen, tickLen, tickPaint)
        canvas.drawLine(tickLen, 0f, tickLen, tickLen, tickPaint)
        canvas.drawLine(size - tickLen, size - tickLen, size.toFloat(), size - tickLen, tickPaint)
        canvas.drawLine(size - tickLen, size - tickLen, size - tickLen, size.toFloat(), tickPaint)

        return result
    }

    private fun renderCtosRadar(
        source: Bitmap?,
        size: Int,
    ): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val center = size / 2f
        val outerRadius = center - 2f
        val artRadius = (outerRadius - maxOf(4f, size * 0.06f)).coerceAtLeast(8f)

        if (source != null) {
            val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val scale = maxOf(artRadius * 2f / source.width, artRadius * 2f / source.height)
            val matrix =
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(
                        center - source.width * scale / 2f,
                        center - source.height * scale / 2f,
                    )
                }
            shader.setLocalMatrix(matrix)
            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
            canvas.drawCircle(center, center, artRadius, artPaint)
        } else {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TELEMETRY_FILL }
            canvas.drawCircle(center, center, artRadius, fillPaint)
            drawDiamondReticle(canvas, size)
        }

        val ringPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, size * 0.02f)
                color = COLOR_CTOS_CYAN
            }
        canvas.drawCircle(center, center, outerRadius, ringPaint)

        val tickPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, size * 0.022f)
                color = COLOR_DEDSEC_MINT
            }
        val tickSpan = maxOf(4f, size * 0.08f)
        canvas.drawLine(center, 1f, center, tickSpan, tickPaint)
        canvas.drawLine(center, size - tickSpan, center, size - 1f, tickPaint)
        canvas.drawLine(1f, center, tickSpan, center, tickPaint)
        canvas.drawLine(size - tickSpan, center, size - 1f, center, tickPaint)

        val hubRadius = maxOf(6f, size * 0.1f)
        val hubFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PANEL_FILL }
        val hubStroke =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(1.5f, size * 0.014f)
                color = COLOR_CTOS_CYAN
            }
        canvas.drawCircle(center, center, hubRadius, hubFill)
        canvas.drawCircle(center, center, hubRadius, hubStroke)

        return result
    }

    private fun createDiamondFallback(size: Int): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(COLOR_TELEMETRY_FILL)
        drawDiamondReticle(canvas, size)
        return result
    }

    private fun drawCenterCropped(
        canvas: Canvas,
        source: Bitmap,
        targetW: Float,
        targetH: Float,
    ) {
        val scale = maxOf(targetW / source.width, targetH / source.height)
        val dx = (targetW - source.width * scale) / 2f
        val dy = (targetH - source.height * scale) / 2f
        val matrix =
            Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            }
        canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawDiamondReticle(
        canvas: Canvas,
        size: Int,
    ) {
        val c = size / 2f
        val r = size * 0.24f
        val path =
            Path().apply {
                moveTo(c, c - r)
                lineTo(c + r, c)
                lineTo(c, c + r)
                lineTo(c - r, c)
                close()
            }
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(2f, size * 0.025f)
                color = COLOR_CTOS_CYAN
            }
        canvas.drawPath(path, paint)
    }
}

private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    requestedWidth: Int,
    requestedHeight: Int,
): Int {
    var sampleSize = 1
    val width = options.outWidth
    val height = options.outHeight

    if (height > requestedHeight || width > requestedWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / sampleSize >= requestedHeight || halfWidth / sampleSize >= requestedWidth) {
            sampleSize *= 2
        }
    }

    return sampleSize.coerceAtLeast(1)
}
