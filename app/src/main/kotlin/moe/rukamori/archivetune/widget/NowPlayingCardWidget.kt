/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import moe.rukamori.archivetune.R

class NowPlayingCardWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent {
            NowPlayingCardContent(context)
        }
    }
}

@Composable
private fun NowPlayingCardContent(context: Context) {
    val state = currentState<Preferences>().toWidgetPlaybackState(context)
    val size = LocalSize.current
    val textScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
    val split = size.width >= 300.dp && size.height >= 96.dp + 40.dp * textScale
    val stacked = !split && size.height >= 200.dp + 56.dp * textScale
    val compactTransport = state.isAvailable && size.height >= 92.dp + 44.dp * textScale
    val compactProgress = state.isAvailable && size.height >= 100.dp
    val compactTextHeight =
        size.height - 36.dp -
            (if (compactTransport) 52.dp else 0.dp) - (if (compactProgress) 12.dp else 0.dp)

    WidgetTheme(state.dominantColor) { palette ->
        Column(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(ImageProvider(R.drawable.widget_watchdogs_panel_bg))
                    .cornerRadius(2.dp)
                    .clickable(openArchiveTuneAction(context)),
        ) {
            WidgetHudHeaderStrip(
                label = "NOW PLAYING // PROFILER",
                statusTag = if (state.isPlaying) "[LIVE]" else "[IDLE]",
                palette = palette,
                accentMint = state.isPlaying,
            )
            when {
                split -> {
                    val artworkWidth = minOf(size.height - 20.dp, size.width * 0.38f, size.width - 180.dp)
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WidgetArtwork(
                            artPath = state.artPath,
                            context = context,
                            contentDescription = null,
                            targetSize = maxOf(artworkWidth, 64.dp),
                            cornerRadius = 0.dp,
                            palette = palette,
                            frameStyle = FrameStyle.SCOUTX_SQUARE,
                            modifier = GlanceModifier.width(artworkWidth).fillMaxHeight(),
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        Column(
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                        ) {
                            Box(
                                modifier =
                                    GlanceModifier
                                        .fillMaxWidth()
                                        .defaultWeight()
                                        .background(palette.scoutXSurface)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                WidgetTrackInfo(
                                    state = state,
                                    palette = palette,
                                    modifier = GlanceModifier.fillMaxWidth(),
                                    titleSize = 14,
                                    titleLines = if (size.height >= 144.dp + 56.dp * textScale) 2 else 1,
                                    onLightScoutXSurface = true,
                                )
                            }
                            if (state.isAvailable) {
                                Spacer(GlanceModifier.height(6.dp))
                                WidgetPlaybackProgress(state, palette)
                                Spacer(GlanceModifier.height(6.dp))
                                WidgetTransportControls(state, palette, context, GlanceModifier.fillMaxWidth())
                            }
                        }
                    }
                }
                stacked -> {
                    val artworkHeight = (size.height - (124.dp + 56.dp * textScale)).coerceAtLeast(64.dp)
                    Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight().padding(8.dp)) {
                        WidgetArtwork(
                            artPath = state.artPath,
                            context = context,
                            contentDescription = null,
                            targetSize = maxOf(size.width, artworkHeight),
                            cornerRadius = 0.dp,
                            palette = palette,
                            frameStyle = FrameStyle.SCOUTX_SQUARE,
                            modifier = GlanceModifier.fillMaxWidth().height(artworkHeight),
                        )
                        Spacer(GlanceModifier.height(6.dp))
                        Box(
                            modifier =
                                GlanceModifier
                                    .fillMaxWidth()
                                    .defaultWeight()
                                    .background(palette.scoutXSurface)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            WidgetTrackInfo(
                                state = state,
                                palette = palette,
                                modifier = GlanceModifier.fillMaxWidth(),
                                onLightScoutXSurface = true,
                            )
                        }
                        if (state.isAvailable) {
                            Spacer(GlanceModifier.height(6.dp))
                            WidgetPlaybackProgress(state, palette)
                            Spacer(GlanceModifier.height(6.dp))
                            WidgetTransportControls(state, palette, context, GlanceModifier.fillMaxWidth())
                        }
                    }
                }
                else -> {
                    Column(
                        modifier =
                            GlanceModifier
                                .fillMaxWidth()
                                .defaultWeight()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (size.width >= 240.dp) {
                                WidgetArtwork(
                                    artPath = state.artPath,
                                    context = context,
                                    contentDescription = null,
                                    targetSize = 44.dp,
                                    cornerRadius = 0.dp,
                                    palette = palette,
                                    frameStyle = FrameStyle.SCOUTX_SQUARE,
                                    modifier = GlanceModifier.size(44.dp),
                                )
                                Spacer(GlanceModifier.width(8.dp))
                            }
                            Box(
                                modifier =
                                    GlanceModifier
                                        .defaultWeight()
                                        .background(palette.scoutXSurface)
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                WidgetTrackInfo(
                                    state = state,
                                    palette = palette,
                                    titleSize = 13,
                                    showArtist = compactTextHeight >= 36.dp * textScale,
                                    onLightScoutXSurface = true,
                                )
                            }
                            if (state.isAvailable && !compactTransport) {
                                Spacer(GlanceModifier.width(8.dp))
                                WidgetPlayPauseButton(state, palette, context)
                            }
                        }
                        if (compactTransport) {
                            Spacer(GlanceModifier.height(6.dp))
                            WidgetTransportControls(state, palette, context, GlanceModifier.fillMaxWidth())
                        }
                        if (compactProgress) {
                            Spacer(GlanceModifier.height(6.dp))
                            WidgetPlaybackProgress(state, palette)
                        }
                    }
                }
            }
        }
    }
}
