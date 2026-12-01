package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.components.TrackCoverImage
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration
import moe.rukamori.archivetune.watchdogs.ui.components.watchDogsSketchHatch
import java.util.Locale

private val MutedSlateLabel = WatchDogsTokens.OnSurfaceMuted
private val TabInactiveFill = WatchDogsTokens.PanelElevatedFill

data class PlaybackUiState(
    val currentTrack: TrackEntity? = null,
    val queue: List<TrackEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val errorBanner: String? = null,
    val explicitNextIndex: Int? = Int.MIN_VALUE,
) {
    val nextTrack: TrackEntity?
        get() {
            val idx = if (explicitNextIndex != Int.MIN_VALUE) {
                explicitNextIndex
            } else {
                (currentIndex + 1).takeIf { currentIndex >= 0 }
            }
            return idx?.let { queue.getOrNull(it) }
        }
}

/**
 * Modular overlay views displayed inside ProfilerPlayerScreen.
 */
enum class ProfilerDrawerMode {
    NONE,
    LYRICS,
    EQUALIZER,
    QUEUE,
    MENU,
}

enum class PlayerCardIconAction(
    val label: String,
) {
    WAVE_TOGGLE("Wave toggle"),
    EQUALIZER("Equalizer"),
    QUEUE("Queue"),
    FAVORITE("Favorite"),
    MENU("Menu"),
}

enum class PlayerActionMenuCard(
    val tag: String,
    val title: String,
    val defaultSubtitle: String,
    val isPrimaryHighlight: Boolean = false,
) {
    START_RADIO("Radio", "Start Radio", "AUTO MIX", isPrimaryHighlight = true),
    PLAY_NEXT("Queue", "Play Next", "INSERT TOP"),
    ADD_TO_PLAYLIST("Library", "Add to Playlist", "12 LISTS"),
    DOWNLOAD("Offline", "Download", "CACHED ✓"),
    VIEW_ARTIST("Explore", "View Artist", "ARTIST"),
    SLEEP_TIMER("Timer", "Sleep Timer", "OFF"),
    SPEED_PITCH("Audio", "Speed & Pitch", "1.00x / 0.0"),
    SHARE_DETAILS("Social", "Share / Details", "SONG INFO"),
}

data class PlayerActionMenuCardModel(
    val action: PlayerActionMenuCard,
    val tag: String,
    val title: String,
    val subtitle: String,
    val isPrimaryHighlight: Boolean,
)

private val SleepTimerPresets = listOf(0, 15, 30, 60, -1)

fun cycleSleepTimerMinutes(currentMinutes: Int): Int {
    val idx = SleepTimerPresets.indexOf(currentMinutes)
    return if (idx >= 0) {
        SleepTimerPresets[(idx + 1) % SleepTimerPresets.size]
    } else {
        0
    }
}

fun formatSleepTimerStatus(minutes: Int): String =
    when {
        minutes == -1 -> "END OF SONG"
        minutes > 0 -> "$minutes MIN"
        else -> "OFF"
    }

fun buildPlayerActionMenuModels(
    artistName: String?,
    playlistCount: Int,
    isCachedOrLocal: Boolean,
    sleepTimerMinutes: Int,
    speed: Float,
    pitchSemitones: Float,
): List<PlayerActionMenuCardModel> =
    PlayerActionMenuCard.entries.map { card ->
        val subtitle =
            when (card) {
                PlayerActionMenuCard.START_RADIO -> card.defaultSubtitle
                PlayerActionMenuCard.PLAY_NEXT -> card.defaultSubtitle
                PlayerActionMenuCard.ADD_TO_PLAYLIST -> "$playlistCount LISTS"
                PlayerActionMenuCard.DOWNLOAD -> if (isCachedOrLocal) "CACHED ✓" else "SAVE OFFLINE"
                PlayerActionMenuCard.VIEW_ARTIST ->
                    artistName?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.US) ?: card.defaultSubtitle
                PlayerActionMenuCard.SLEEP_TIMER -> formatSleepTimerStatus(sleepTimerMinutes)
                PlayerActionMenuCard.SPEED_PITCH ->
                    String.format(Locale.US, "%.2fx / %.1f", speed, pitchSemitones)
                PlayerActionMenuCard.SHARE_DETAILS -> card.defaultSubtitle
            }
        PlayerActionMenuCardModel(
            action = card,
            tag = card.tag,
            title = card.title,
            subtitle = subtitle,
            isPrimaryHighlight = card.isPrimaryHighlight,
        )
    }

@Composable
fun ProfilerPlayerScreen(
    playbackState: PlaybackUiState,
    isCurrentFavorite: Boolean,
    spectrumLabel: String,
    eqSummaryLabel: String,
    activeLyricLine: String,
    drawerMode: ProfilerDrawerMode,
    onToggleFavorite: () -> Unit,
    onCycleSpectrumMode: () -> Unit,
    onOpenDrawer: (ProfilerDrawerMode) -> Unit,
    onDismissError: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onSaveQueueAsPlaylist: () -> Unit = {},
    onOpenPlayerMenu: (() -> Unit)? = null,
    menuCards: List<PlayerActionMenuCardModel> = emptyList(),
    onMenuAction: (PlayerActionMenuCard) -> Unit = {},
    spectrumOverlay: @Composable BoxScope.() -> Unit = {},
    lyricsDrawerContent: @Composable () -> Unit = {},
    equalizerDrawerContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    bottomFirst: Boolean = false,
    onPreviousTrack: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    showPlayerLyrics: Boolean = true,
    onTogglePlayerLyrics: () -> Unit = {},
) {
    val track = playbackState.currentTrack
    val queueCount = playbackState.queue.size
    val queuePos = if (playbackState.currentIndex >= 0) playbackState.currentIndex + 1 else 0
    val density = LocalDensity.current
    val swipeSkipThresholdPx = with(density) { 48.dp.toPx() }

    val resolvedMenuCards =
        if (menuCards.isNotEmpty()) {
            menuCards
        } else {
            buildPlayerActionMenuModels(
                artistName = track?.artist,
                playlistCount = 0,
                isCachedOrLocal = track?.isLocal == true,
                sleepTimerMinutes = 0,
                speed = 1.0f,
                pitchSemitones = 0.0f,
            )
        }

    val errorBannerBlock: @Composable () -> Unit = {
        if (playbackState.errorBanner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .background(WatchDogsTokens.SignalOrange)
                    .clickable(onClick = onDismissError)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = playbackState.errorBanner,
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.HudWhite,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "DISMISS",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.HudWhite,
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF11151E)),
    ) {
        when (drawerMode) {
            ProfilerDrawerMode.LYRICS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("profiler_drawer_container"),
                ) {
                    lyricsDrawerContent()
                }
            }

            ProfilerDrawerMode.EQUALIZER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("profiler_drawer_container"),
                ) {
                    equalizerDrawerContent()
                }
            }

            ProfilerDrawerMode.MENU -> {
                PlayerActionMenuDrawer(
                    cards = resolvedMenuCards,
                    onSelectCard = onMenuAction,
                    onClose = { onOpenDrawer(ProfilerDrawerMode.NONE) },
                    showPlayerLyrics = showPlayerLyrics,
                    onTogglePlayerLyrics = onTogglePlayerLyrics,
                    onOpenLyrics = { onOpenDrawer(ProfilerDrawerMode.LYRICS) },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("profiler_drawer_container"),
                )
            }

            ProfilerDrawerMode.QUEUE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("profiler_drawer_container")
                        .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.96f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 36.dp)
                            .background(WatchDogsTokens.CtOsCyan)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "PLAYBACK QUEUE • ${playbackState.queue.size} TRACKS",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.DarkInk,
                        )
                        Text(
                            text = "✕ BACK",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.DarkInk,
                            modifier = Modifier
                                .testTag("queue_back_button")
                                .clickable { onOpenDrawer(ProfilerDrawerMode.NONE) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        QueueDrawer(
                            queue = playbackState.queue,
                            currentIndex = playbackState.currentIndex,
                            shuffleEnabled = playbackState.shuffleEnabled,
                            bottomFirst = bottomFirst,
                            onJumpTo = onJumpToQueueIndex,
                            onMove = onMoveQueueItem,
                            onRemove = onRemoveQueueItem,
                            onToggleShuffle = onToggleShuffle,
                            onSaveAsPlaylist = onSaveQueueAsPlaylist,
                        )
                    }
                }
            }

            ProfilerDrawerMode.NONE -> {
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

                val visualizerPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                    Box(
                        modifier = panelModifier
                            .testTag("profiler_visualizer_panel")
                            .background(WatchDogsTokens.PanelFill.copy(alpha = 0.90f))
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable(onClick = onCycleSpectrumMode),
                    ) {
                        spectrumOverlay()
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 4.dp)
                                .background(WatchDogsTokens.PanelFill.copy(alpha = 0.90f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("visualizer_mode_badge"),
                        ) {
                            Text(
                                text = spectrumLabel,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = when (spectrumLabel) {
                                    "WAVE" -> WatchDogsTokens.DedSecMint
                                    "FFT" -> WatchDogsTokens.CtOsCyan
                                    else -> WatchDogsTokens.OnSurfaceMuted
                                },
                            )
                        }
                    }
                }

                val lyricsRibbon: @Composable () -> Unit = {
                    if (showPlayerLyrics) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 32.dp)
                                .testTag("player_lyrics_ribbon")
                                .background(WatchDogsTokens.CtOsCyan)
                                .clickable { onOpenDrawer(ProfilerDrawerMode.LYRICS) }
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "➜ $activeLyricLine",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.DarkInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "LYRICS",
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp,
                                    color = WatchDogsTokens.DarkInk,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("player_lyrics_hide_button")
                                        .background(WatchDogsTokens.DarkInk.copy(alpha = 0.12f))
                                        .clickable(onClick = onTogglePlayerLyrics),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = "Hide player lyrics",
                                        tint = WatchDogsTokens.DarkInk,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = if (isLandscape) 4.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!bottomFirst) {
                        errorBannerBlock()
                    }

                    // Cyan NOW PLAYING Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isLandscape) 20.dp else 24.dp)
                            .background(WatchDogsTokens.CtOsCyan)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "NOW PLAYING",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            letterSpacing = 0.8.sp,
                            color = WatchDogsTokens.DarkInk,
                        )
                        Text(
                            text = String.format(Locale.US, "%02d / %02d", queuePos, queueCount),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.DarkInk,
                        )
                    }

                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxHeight(),
                                contentAlignment = Alignment.Center,
                            ) {
                                val artSide = (maxHeight - 16.dp).coerceIn(96.dp, 220.dp)
                                Box(
                                    modifier = Modifier
                                        .testTag("profiler_music_card")
                                        .background(WatchDogsTokens.HudWhite)
                                        .padding(8.dp),
                                ) {
                                    ProfilerCoverArtBox(
                                        track = track,
                                        swipeSkipThresholdPx = swipeSkipThresholdPx,
                                        onPreviousTrack = onPreviousTrack,
                                        onNextTrack = onNextTrack,
                                        modifier = Modifier.size(artSide),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(WatchDogsTokens.HudWhite)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    ProfilerTrackMetadata(track = track)
                                    ProfilerActionIconsRow(
                                        track = track,
                                        spectrumLabel = spectrumLabel,
                                        eqSummaryLabel = eqSummaryLabel,
                                        shuffleEnabled = playbackState.shuffleEnabled,
                                        isCurrentFavorite = isCurrentFavorite,
                                        onCycleSpectrumMode = onCycleSpectrumMode,
                                        onOpenDrawer = onOpenDrawer,
                                        onToggleFavorite = onToggleFavorite,
                                    )
                                }

                                if (bottomFirst) {
                                    errorBannerBlock()
                                }

                                visualizerPanel(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(42.dp),
                                )

                                lyricsRibbon()
                            }
                        }
                    } else {
                        // 292.dp White Polaroid Card with Unobstructed 1:1 Cover Art
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val targetCardWidth = min(292.dp, maxWidth)
                            val titleAndActionsReserve = 128.dp
                            val maxArtSide = (maxHeight - titleAndActionsReserve).coerceAtLeast(96.dp)
                            val artSide = min(targetCardWidth - 20.dp, maxArtSide)
                            val cardWidth = min(292.dp, artSide + 20.dp)

                            Column(
                                modifier = Modifier
                                    .width(cardWidth)
                                    .testTag("profiler_music_card")
                                    .background(WatchDogsTokens.HudWhite)
                                    .padding(10.dp),
                            ) {
                                ProfilerCoverArtBox(
                                    track = track,
                                    swipeSkipThresholdPx = swipeSkipThresholdPx,
                                    onPreviousTrack = onPreviousTrack,
                                    onNextTrack = onNextTrack,
                                    modifier = Modifier.size(artSide),
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    ProfilerTrackMetadata(track = track)
                                }

                                ProfilerActionIconsRow(
                                    track = track,
                                    spectrumLabel = spectrumLabel,
                                    eqSummaryLabel = eqSummaryLabel,
                                    shuffleEnabled = playbackState.shuffleEnabled,
                                    isCurrentFavorite = isCurrentFavorite,
                                    onCycleSpectrumMode = onCycleSpectrumMode,
                                    onOpenDrawer = onOpenDrawer,
                                    onToggleFavorite = onToggleFavorite,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }

                        if (bottomFirst) {
                            errorBannerBlock()
                        }

                        visualizerPanel(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                        )

                        lyricsRibbon()
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilerCoverArtBox(
    track: TrackEntity?,
    swipeSkipThresholdPx: Float,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .testTag("profiler_cover_art")
            .pointerInput(onPreviousTrack, onNextTrack) {
                var totalDx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDx = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        totalDx += dragAmount
                        change.consume()
                    },
                    onDragEnd = {
                        if (totalDx <= -swipeSkipThresholdPx) {
                            onNextTrack()
                        } else if (totalDx >= swipeSkipThresholdPx) {
                            onPreviousTrack()
                        }
                        totalDx = 0f
                    },
                    onDragCancel = { totalDx = 0f },
                )
            }
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF52433A),
                        Color(0xFF2C2826),
                        WatchDogsTokens.SlateCanvas,
                    ),
                ),
            ),
    ) {
        WatchDogsDiamondFallback(modifier = Modifier.fillMaxSize())

        if (track != null) {
            TrackCoverImage(
                track = track,
                contentDescription = track.album,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ProfilerTrackMetadata(track: TrackEntity?) {
    Text(
        text = track?.title ?: "No Track Playing",
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = WatchDogsTokens.DarkInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        text = track?.artist ?: "Select a track from Hub or Discover",
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = WatchDogsTokens.MutedLightText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    if (track != null) {
        Text(
            text = track.album,
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            color = Color(0xFF64748B),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfilerActionIconsRow(
    track: TrackEntity?,
    spectrumLabel: String,
    eqSummaryLabel: String,
    shuffleEnabled: Boolean,
    isCurrentFavorite: Boolean,
    onCycleSpectrumMode: () -> Unit,
    onOpenDrawer: (ProfilerDrawerMode) -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 36.dp)
                .testTag("player_action_wave")
                .clickable(onClick = onCycleSpectrumMode),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = PlayerCardIconAction.WAVE_TOGGLE.label,
                tint = if (spectrumLabel != "OFF") {
                    WatchDogsTokens.CtOsCyan
                } else {
                    WatchDogsTokens.MutedLightText
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 36.dp)
                .testTag("player_action_eq")
                .clickable { onOpenDrawer(ProfilerDrawerMode.EQUALIZER) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = PlayerCardIconAction.EQUALIZER.label,
                tint = if (eqSummaryLabel != "DSP OFF") {
                    WatchDogsTokens.DedSecMintDarkText
                } else {
                    WatchDogsTokens.DarkInk
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 36.dp)
                .testTag("player_action_queue")
                .clickable { onOpenDrawer(ProfilerDrawerMode.QUEUE) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = PlayerCardIconAction.QUEUE.label,
                tint = if (shuffleEnabled) {
                    WatchDogsTokens.CtOsCyanDark
                } else {
                    WatchDogsTokens.DarkInk
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 36.dp)
                .testTag("player_action_favorite")
                .clickable(enabled = track != null, onClick = onToggleFavorite),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isCurrentFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = PlayerCardIconAction.FAVORITE.label,
                tint = if (isCurrentFavorite) WatchDogsTokens.SignalOrange else WatchDogsTokens.DarkInk,
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 36.dp)
                .testTag("player_action_menu")
                .clickable { onOpenDrawer(ProfilerDrawerMode.MENU) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = PlayerCardIconAction.MENU.label,
                tint = WatchDogsTokens.DarkInk,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun PlayerActionMenuDrawer(
    cards: List<PlayerActionMenuCardModel>,
    onSelectCard: (PlayerActionMenuCard) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showPlayerLyrics: Boolean = true,
    onTogglePlayerLyrics: () -> Unit = {},
    onOpenLyrics: () -> Unit = {},
) {
    val rows = cards.chunked(2)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.96f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { card ->
                        PlayerActionMenuCardItem(
                            card = card,
                            onClick = { onSelectCard(card.action) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("player_menu_card_${card.action.name}"),
                        )
                    }
                    if (pair.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Player Lyrics Visibility Toggle & Quick Open
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 44.dp)
                    .testTag("player_menu_toggle_lyrics_ribbon")
                    .background(WatchDogsTokens.PanelFill)
                    .border(
                        1.dp,
                        if (showPlayerLyrics) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                    )
                    .clickable(onClick = onTogglePlayerLyrics)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (showPlayerLyrics) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = if (showPlayerLyrics) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (showPlayerLyrics) "PLAYER LYRICS: VISIBLE" else "PLAYER LYRICS: HIDDEN",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (showPlayerLyrics) WatchDogsTokens.HudWhite else WatchDogsTokens.OnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .testTag("player_menu_open_lyrics")
                    .background(WatchDogsTokens.PanelFill)
                    .border(1.dp, WatchDogsTokens.CtOsCyan)
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "OPEN LYRICS",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
        }

        // Bottom Keycap Close Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SELECT ACTION",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
            Text(
                text = "✕ BACK",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.CtOsCyan,
                modifier = Modifier
                    .testTag("player_menu_back_button")
                    .clickable(onClick = onClose)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun PlayerActionMenuCardItem(
    card: PlayerActionMenuCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (card.isPrimaryHighlight) {
        Column(
            modifier = modifier
                .height(96.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF2B3A4A), Color(0xFF111827)),
                    ),
                )
                .border(2.dp, WatchDogsTokens.CtOsCyan)
                .clickable(onClick = onClick),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.HudWhite)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = card.tag,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.DarkInk,
                )
                Text(
                    text = "+",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .background(WatchDogsTokens.CtOsCyan)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    text = card.title,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = card.subtitle,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(6.dp)
                        .background(WatchDogsTokens.TelemetryFill)
                        .watchDogsSketchHatch(
                            lineColor = WatchDogsTokens.CtOsCyan,
                            spacing = 4.dp,
                            strokeWidth = 1.5.dp,
                        ),
                )
            }
        }
    } else {
        val tagColor =
            when (card.action) {
                PlayerActionMenuCard.DOWNLOAD -> WatchDogsTokens.DedSecMint
                PlayerActionMenuCard.PLAY_NEXT,
                PlayerActionMenuCard.ADD_TO_PLAYLIST,
                PlayerActionMenuCard.SLEEP_TIMER,
                -> WatchDogsTokens.CtOsCyan
                else -> WatchDogsTokens.OnSurfaceMuted
            }
        val subtitleColor =
            if (card.action == PlayerActionMenuCard.DOWNLOAD && card.subtitle.contains("✓")) {
                WatchDogsTokens.DedSecMint
            } else {
                WatchDogsTokens.OnSurfaceMuted
            }

        Column(
            modifier = modifier
                .height(96.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .clickable(onClick = onClick)
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = card.tag,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = tagColor,
            )
            Text(
                text = card.title,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                color = WatchDogsTokens.HudWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = card.subtitle,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WatchDogsDiamondFallback(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(110.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.42f
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(
                path = diamond,
                color = WatchDogsTokens.CtOsCyan,
                style = Stroke(width = 2.5.dp.toPx()),
            )
            val inner = Path().apply {
                moveTo(cx, cy - r * 0.72f)
                lineTo(cx + r * 0.72f, cy)
                lineTo(cx, cy + r * 0.72f)
                lineTo(cx - r * 0.72f, cy)
                close()
            }
            drawPath(
                path = inner,
                color = WatchDogsTokens.DedSecMint.copy(alpha = 0.55f),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawLine(
                color = WatchDogsTokens.GridLine,
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.dp.toPx(),
            )
        }
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = WatchDogsTokens.HudWhite,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
fun QueueDrawer(
    queue: List<TrackEntity>,
    currentIndex: Int,
    onJumpTo: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onSaveAsPlaylist: () -> Unit,
    shuffleEnabled: Boolean = false,
    onToggleShuffle: () -> Unit = {},
    bottomFirst: Boolean = false,
) {
    val savePlaylistBar: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.TelemetryFill)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(if (shuffleEnabled) WatchDogsTokens.CtOsCyan else TabInactiveFill)
                    .border(1.dp, WatchDogsTokens.CtOsCyan)
                    .clickable(enabled = queue.isNotEmpty(), onClick = onToggleShuffle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle Queue",
                    tint = if (shuffleEnabled) WatchDogsTokens.DarkInk else WatchDogsTokens.CtOsCyan,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (shuffleEnabled) "SHUFFLED" else "SHUFFLE",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = if (shuffleEnabled) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                )
            }
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(WatchDogsTokens.DedSecMint)
                    .clickable(enabled = queue.isNotEmpty(), onClick = onSaveAsPlaylist)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "Save Playlist",
                    tint = WatchDogsTokens.DedSecMintDarkText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "SAVE QUEUE AS PLAYLIST",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.DedSecMintDarkText,
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!bottomFirst) {
            savePlaylistBar()
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (queue.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "QUEUE IS EMPTY",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MutedSlateLabel,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(6.dp),
                    verticalArrangement = if (bottomFirst) {
                        Arrangement.spacedBy(4.dp, Alignment.Bottom)
                    } else {
                        Arrangement.spacedBy(4.dp)
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(queue) { index, item ->
                        val isCurrent = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) WatchDogsTokens.HudWhite else WatchDogsTokens.TelemetryFill)
                                .border(
                                    1.dp,
                                    if (isCurrent) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                                )
                                .clickable { onJumpTo(index) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", index + 1),
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = if (isCurrent) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.CtOsCyan,
                                modifier = Modifier.width(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isCurrent) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.artist} • ${formatDuration(item.durationMs)}",
                                    fontFamily = InterFontFamily,
                                    fontSize = 10.sp,
                                    color = if (isCurrent) WatchDogsTokens.MutedSlateText else MutedSlateLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { if (index > 0) onMove(index, index - 1) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "Move Up",
                                    tint = if (isCurrent) WatchDogsTokens.DarkInk else MutedSlateLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { if (index < queue.lastIndex) onMove(index, index + 1) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Move Down",
                                    tint = if (isCurrent) WatchDogsTokens.DarkInk else MutedSlateLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { onRemove(index) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = WatchDogsTokens.SignalOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (bottomFirst) {
            savePlaylistBar()
        }
    }
}
