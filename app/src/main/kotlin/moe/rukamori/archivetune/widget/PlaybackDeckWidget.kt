/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import moe.rukamori.archivetune.R

class PlaybackDeckWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent {
            PlaybackDeckContent(context)
        }
    }
}

@Composable
private fun PlaybackDeckContent(context: Context) {
    val state = currentState<Preferences>().toWidgetPlaybackState(context)
    val size = LocalSize.current
    val textScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
    val wide = size.width >= 320.dp && size.height >= 128.dp + 48.dp * textScale
    val stacked = !wide && size.height >= 168.dp + 48.dp * textScale

    WidgetTheme(state.dominantColor) { palette ->
        Box(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(ImageProvider(R.drawable.widget_watchdogs_panel_bg))
                    .cornerRadius(2.dp)
                    .clickable(openArchiveTuneAction(context))
                    .padding(if (size.width < 200.dp) 8.dp else 10.dp),
        ) {
            when {
                wide -> {
                    val radarSize = minOf(size.height - 20.dp, size.width * 0.40f, size.width - 184.dp)
                    Row(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CtosRadarNode(state, palette, context, radarSize)
                        Spacer(GlanceModifier.width(12.dp))
                        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                            Text(
                                text = if (state.isPlaying) "SIGNAL // LOCKED" else "SIGNAL // STANDBY",
                                style =
                                    TextStyle(
                                        color = if (state.isPlaying) palette.secondary else palette.primary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.height(4.dp))
                            WidgetTrackInfo(
                                state = state,
                                palette = palette,
                                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                                titleSize = 18,
                                titleLines = if (size.height >= 176.dp + 56.dp * textScale) 2 else 1,
                            )
                            if (state.isAvailable) {
                                WidgetPlaybackProgress(state, palette)
                                Spacer(GlanceModifier.height(10.dp))
                                WidgetTransportControls(state, palette, context, GlanceModifier.fillMaxWidth())
                            }
                        }
                    }
                }
                stacked -> {
                    val radarSize = minOf(size.width - 24.dp, size.height - (112.dp + 48.dp * textScale))
                    Column(
                        modifier = GlanceModifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                            CtosRadarNode(state, palette, context, radarSize)
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        Text(
                            text = if (state.isPlaying) "SIGNAL // LOCKED" else "SIGNAL // STANDBY",
                            style =
                                TextStyle(
                                    color = if (state.isPlaying) palette.secondary else palette.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        WidgetTrackInfo(state, palette, GlanceModifier.fillMaxWidth())
                        if (state.isAvailable) {
                            Spacer(GlanceModifier.height(6.dp))
                            WidgetPlaybackProgress(state, palette)
                            Spacer(GlanceModifier.height(8.dp))
                            WidgetTransportControls(state, palette, context, GlanceModifier.fillMaxWidth())
                        }
                    }
                }
                else -> {
                    val radarSize =
                        minOf(76.dp, size.height - 20.dp, (size.width - 32.dp) * 0.45f)
                            .coerceAtLeast(48.dp)
                    Row(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = GlanceModifier.size(radarSize), contentAlignment = Alignment.Center) {
                            CtosRadarNode(state, palette, context, radarSize)
                            if (state.isAvailable) {
                                WidgetPlayPauseButton(state, palette, context, modifier = GlanceModifier.size(34.dp))
                            }
                        }
                        Spacer(GlanceModifier.width(10.dp))
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = if (state.isPlaying) "SIGNAL // LOCKED" else "SIGNAL // STANDBY",
                                style =
                                    TextStyle(
                                        color = if (state.isPlaying) palette.secondary else palette.primary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                maxLines = 1,
                            )
                            WidgetTrackInfo(
                                state = state,
                                palette = palette,
                                titleSize = 14,
                                showArtist = size.height - 24.dp >= 40.dp * textScale,
                            )
                            if (state.isAvailable && size.height >= 136.dp + 24.dp * textScale &&
                                size.width - radarSize - 32.dp >= 96.dp
                            ) {
                                Spacer(GlanceModifier.height(6.dp))
                                Row(modifier = GlanceModifier.fillMaxWidth()) {
                                    WidgetSkipButton(false, palette, context, GlanceModifier.defaultWeight().height(40.dp))
                                    Spacer(GlanceModifier.width(6.dp))
                                    WidgetSkipButton(true, palette, context, GlanceModifier.defaultWeight().height(40.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CtosRadarNode(
    state: WidgetPlaybackState,
    palette: WidgetPalette,
    context: Context,
    diameter: Dp,
) {
    WidgetArtwork(
        artPath = state.artPath,
        context = context,
        contentDescription = null,
        targetSize = diameter,
        cornerRadius = 0.dp,
        palette = palette,
        circular = true,
        frameStyle = FrameStyle.CTOS_RADAR,
        modifier = GlanceModifier.size(diameter),
    )
}
