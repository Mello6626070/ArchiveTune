package moe.rukamori.archivetune.watchdogs.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.AiApiKeyKey
import moe.rukamori.archivetune.constants.AiApiValidationStatus
import moe.rukamori.archivetune.constants.AiApiValidationStatusKey
import moe.rukamori.archivetune.constants.AiCustomEndpointKey
import moe.rukamori.archivetune.constants.AiProvider
import moe.rukamori.archivetune.constants.AiProviderKey
import moe.rukamori.archivetune.constants.ShowLyricsPlayerControlsKey
import moe.rukamori.archivetune.constants.ShowPlayerLyricsRibbonKey
import moe.rukamori.archivetune.constants.TranslateLyricsKey
import moe.rukamori.archivetune.constants.TranslatorTargetLangKey
import moe.rukamori.archivetune.db.entities.LyricsEntity
import moe.rukamori.archivetune.extensions.metadata
import moe.rukamori.archivetune.extensions.toMediaItem
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.lyrics.LyricsSyncType
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.models.toMediaMetadata
import moe.rukamori.archivetune.ui.player.AodPlayerScreen
import moe.rukamori.archivetune.playback.ExoDownloadService
import moe.rukamori.archivetune.playback.queues.ListQueue
import moe.rukamori.archivetune.playback.queues.YouTubeAlbumRadio
import moe.rukamori.archivetune.playback.queues.YouTubeQueue
import moe.rukamori.archivetune.ui.component.LocalMenuState
import moe.rukamori.archivetune.ui.component.rememberBottomSheetState
import moe.rukamori.archivetune.ui.menu.LyricsMenu
import moe.rukamori.archivetune.ui.menu.PlayerMenu
import moe.rukamori.archivetune.ui.menu.SongMenu
import moe.rukamori.archivetune.ui.menu.YouTubeSongMenu
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.utils.TranslatorLanguages
import moe.rukamori.archivetune.utils.rememberEnumPreference
import moe.rukamori.archivetune.utils.rememberPreference
import moe.rukamori.archivetune.utils.shareLocalAudio
import moe.rukamori.archivetune.viewmodels.LyricsMenuViewModel
import moe.rukamori.archivetune.viewmodels.LyricsRenderScreenState
import moe.rukamori.archivetune.viewmodels.LyricsRenderViewModel
import moe.rukamori.archivetune.viewmodels.LyricsTranslationError
import moe.rukamori.archivetune.viewmodels.LyricsTranslationScreenState
import moe.rukamori.archivetune.viewmodels.MusicTogetherScreenState
import moe.rukamori.archivetune.viewmodels.MusicTogetherViewModel
import moe.rukamori.archivetune.watchdogs.LiveSpectrumOverlay
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.ArchiveTuneTrackMapper
import moe.rukamori.archivetune.watchdogs.data.ArtistParser
import moe.rukamori.archivetune.watchdogs.data.LrcParser
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.dsp.SpectrumDisplayMode
import moe.rukamori.archivetune.watchdogs.dsp.VisualizerFrame
import moe.rukamori.archivetune.watchdogs.ui.components.OsTransportState
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsOsScaffold
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration
import moe.rukamori.archivetune.watchdogs.ui.screens.BrowserFilter
import moe.rukamori.archivetune.watchdogs.ui.screens.DetailScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.DetailTarget
import moe.rukamori.archivetune.watchdogs.ui.screens.DiscoverScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.EqualizerDrawer
import moe.rukamori.archivetune.watchdogs.ui.screens.GridBrowserScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.HubNodeAction
import moe.rukamori.archivetune.watchdogs.ui.screens.LibraryFilterChip
import moe.rukamori.archivetune.watchdogs.ui.screens.LibraryScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.LibraryVaultShortcut
import moe.rukamori.archivetune.watchdogs.ui.screens.LyricsDrawer
import moe.rukamori.archivetune.watchdogs.ui.screens.PlaybackUiState
import moe.rukamori.archivetune.watchdogs.ui.screens.PlayerActionMenuCard
import moe.rukamori.archivetune.watchdogs.ui.screens.PlaylistsPanel
import moe.rukamori.archivetune.watchdogs.ui.screens.ProfilerDrawerMode
import moe.rukamori.archivetune.watchdogs.ui.screens.ProfilerPlayerScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.SearchResultCategory
import moe.rukamori.archivetune.watchdogs.ui.screens.SearchScope
import moe.rukamori.archivetune.watchdogs.ui.screens.SearchScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.StoragePermissionCard
import moe.rukamori.archivetune.watchdogs.ui.screens.TriangleHubScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.WatchDogsMusicTogetherScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.WatchDogsSettingsScreen
import moe.rukamori.archivetune.watchdogs.ui.screens.buildMoodGenreBrowseRoute
import moe.rukamori.archivetune.watchdogs.ui.screens.buildPlayerActionMenuModels
import moe.rukamori.archivetune.watchdogs.ui.screens.cyclePitchSemitones
import moe.rukamori.archivetune.watchdogs.ui.screens.cycleSleepTimerMinutes
import moe.rukamori.archivetune.watchdogs.ui.screens.cycleTempoMultiplier
import moe.rukamori.archivetune.ui.screens.Screens
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Primary Watch Dogs HUD shell wired to ArchiveTune's playback, local library,
 * YouTube Music streaming, Equalizer DSP, Lyrics, and Settings NavHost.
 */
@Composable
fun WatchDogsAppRoot(
    navController: NavHostController,
    bridgeViewModel: WatchDogsBridgeViewModel = hiltViewModel(),
    togetherViewModel: MusicTogetherViewModel = hiltViewModel(),
    lyricsRenderViewModel: LyricsRenderViewModel = hiltViewModel(),
    lyricsMenuViewModel: LyricsMenuViewModel = hiltViewModel(),
    systemOverlayContent: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val menuState = LocalMenuState.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDualPane = maxWidth >= 600.dp && maxHeight >= 500.dp
        val compactBottomFirst = !isDualPane

        val navStateSaver = remember {
            listSaver<WatchDogsNavState, String>(
                save = { state -> listOf(state.destination.name) + state.backStack.map { it.name } },
                restore = { saved ->
                    val dest = saved.firstOrNull()
                        ?.let { runCatching { WatchDogsDestination.valueOf(it) }.getOrNull() }
                        ?: WatchDogsDestination.HUB
                    val stack = saved.drop(1).mapNotNull {
                        runCatching { WatchDogsDestination.valueOf(it) }.getOrNull()
                    }
                    WatchDogsNavState(destination = dest, backStack = stack)
                },
            )
        }
        var navState by rememberSaveable(stateSaver = navStateSaver) {
            mutableStateOf(WatchDogsNavState())
        }
        val destination = navState.destination
        var selectedHubAction by rememberSaveable { mutableStateOf(HubNodeAction.NOW_PLAYING) }
        var browserCategory by rememberSaveable { mutableStateOf(BrowserCategory.ALL_SONGS) }
        var browserFilter by remember { mutableStateOf<BrowserFilter>(BrowserFilter.None) }
        var selectedPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
        var pendingExportPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var isOnlineSearch by rememberSaveable { mutableStateOf(false) }
        var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
        var isCreatingPlaylist by rememberSaveable { mutableStateOf(false) }
        var searchScope by rememberSaveable { mutableStateOf(SearchScope.ALL) }
        var searchResultCategory by rememberSaveable { mutableStateOf(SearchResultCategory.ALL) }
        var isRecognitionMode by rememberSaveable { mutableStateOf(false) }
        var libraryFilterChip by rememberSaveable { mutableStateOf(LibraryFilterChip.MIX) }
        var libraryVaultShortcut by rememberSaveable { mutableStateOf<LibraryVaultShortcut?>(null) }
        var drawerMode by rememberSaveable { mutableStateOf(ProfilerDrawerMode.NONE) }
        var spectrumMode by rememberSaveable { mutableStateOf(SpectrumDisplayMode.WAVE) }
        var sleepTimerMinutes by rememberSaveable { mutableIntStateOf(0) }
        var showSystemOverlay by rememberSaveable { mutableStateOf(false) }
        var overlayMode by rememberSaveable { mutableStateOf(WatchDogsOverlayMode.NONE) }
        var returnToSettingsAfterTogether by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(playerConnection?.service) {
            togetherViewModel.attachService(playerConnection?.service)
        }
        val togetherScreenState by togetherViewModel.state.collectAsStateWithLifecycle()
        val togetherModel = (togetherScreenState as? MusicTogetherScreenState.Success)?.model
        val isTogetherActive = togetherModel?.status?.active == true
        val togetherPeerCount = togetherModel?.participants?.size ?: 0

        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        var hasAudioPermission by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED,
            )
        }

        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions(),
        ) { results ->
            hasAudioPermission = results[audioPermission] == true
        }

        val importM3uLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val raw = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                    if (!raw.isNullOrBlank()) {
                        bridgeViewModel.importPlaylistM3u("Imported M3U8", raw)
                    }
                }
            }
        }

        val exportM3uLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
        ) { uri ->
            val target = pendingExportPlaylist
            if (uri != null && target != null) {
                scope.launch {
                    val serialized = bridgeViewModel.exportPlaylistM3u(target.archiveId)
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(serialized)
                        }
                    }
                    pendingExportPlaylist = null
                }
            }
        }

        val requestPermissions = {
            val perms = buildList {
                add(audioPermission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        }

        LaunchedEffect(hasAudioPermission) {
            if (hasAudioPermission) {
                bridgeViewModel.rescanLocalLibrary()
            }
        }

        LaunchedEffect(destination, browserCategory) {
            if (destination == WatchDogsDestination.DISCOVER) {
                bridgeViewModel.loadDiscoverFeeds()
            } else if (browserCategory == BrowserCategory.YT_FEED) {
                bridgeViewModel.loadYtHomeFeed()
            }
            if (destination == WatchDogsDestination.SEARCH) {
                isSearchExpanded = true
                bridgeViewModel.loadSearchDiscovery()
            }
        }

        LaunchedEffect(searchQuery, searchScope) {
            bridgeViewModel.updateQuerySuggestions(searchQuery, searchScope)
        }

        LaunchedEffect(searchQuery, searchScope, searchResultCategory) {
            if (searchQuery.isNotBlank() && searchScope != SearchScope.LOCAL) {
                delay(300L)
                bridgeViewModel.searchOnline(searchQuery, searchResultCategory)
            }
        }

        val isPlaying by remember(playerConnection) {
            playerConnection?.isPlaying ?: MutableStateFlow(false)
        }.collectAsStateWithLifecycle()
        val mediaMetadata by remember(playerConnection) {
            playerConnection?.mediaMetadata ?: MutableStateFlow(null)
        }.collectAsStateWithLifecycle()
        val currentSong by remember(playerConnection) {
            playerConnection?.currentSong ?: MutableStateFlow(null)
        }.collectAsStateWithLifecycle(initialValue = null)
        val currentFormat by remember(playerConnection) {
            playerConnection?.currentFormat ?: MutableStateFlow(null)
        }.collectAsStateWithLifecycle(initialValue = null)
        val queueWindows by remember(playerConnection) {
            playerConnection?.queueWindows ?: MutableStateFlow(emptyList())
        }.collectAsStateWithLifecycle()
        val currentWindowIndex by remember(playerConnection) {
            playerConnection?.currentWindowIndex ?: MutableStateFlow(-1)
        }.collectAsStateWithLifecycle()
        val shuffleEnabled by remember(playerConnection) {
            playerConnection?.shuffleModeEnabled ?: MutableStateFlow(false)
        }.collectAsStateWithLifecycle()
        val repeatMode by remember(playerConnection) {
            playerConnection?.repeatMode ?: MutableStateFlow(Player.REPEAT_MODE_OFF)
        }.collectAsStateWithLifecycle()
        val playbackError by remember(playerConnection) {
            playerConnection?.error ?: MutableStateFlow(null)
        }.collectAsStateWithLifecycle()
        val playbackParameters by remember(playerConnection) {
            playerConnection?.playbackParameters ?: MutableStateFlow(PlaybackParameters.DEFAULT)
        }.collectAsStateWithLifecycle()
        val pitchSemitones = remember(playbackParameters.pitch) {
            if (playbackParameters.pitch > 0f) {
                (12.0 * ln(playbackParameters.pitch.toDouble()) / ln(2.0)).toFloat()
            } else {
                0f
            }
        }
        val visualizerFrameFlow = remember(playerConnection) {
            playerConnection?.visualizerFrame ?: MutableStateFlow(VisualizerFrame.Empty)
        }
        val aodModeEnabled by remember(playerConnection) {
            playerConnection?.aodModeEnabled ?: MutableStateFlow(false)
        }.collectAsStateWithLifecycle()
        val canSkipPrevious by remember(playerConnection) {
            playerConnection?.canSkipPrevious ?: MutableStateFlow(true)
        }.collectAsStateWithLifecycle()
        val canSkipNext by remember(playerConnection) {
            playerConnection?.canSkipNext ?: MutableStateFlow(true)
        }.collectAsStateWithLifecycle()

        var positionMs by remember { mutableLongStateOf(0L) }
        var durationMs by remember { mutableLongStateOf(0L) }

        LaunchedEffect(playerConnection, isPlaying, mediaMetadata?.id, destination, isDualPane) {
            val pc = playerConnection ?: return@LaunchedEffect
            while (true) {
                positionMs = pc.player.currentPosition.coerceAtLeast(0L)
                val rawDur = pc.player.duration
                durationMs = if (rawDur > 0L) rawDur else ((mediaMetadata?.duration ?: 0) * 1000L)
                delay(if (isPlaying && (destination == WatchDogsDestination.PLAYER || isDualPane)) 50L else 250L)
            }
        }

        val isPlayerActiveOnScreen =
            aodModeEnabled || (
                (destination == WatchDogsDestination.PLAYER || isDualPane) &&
                    !showSystemOverlay &&
                    drawerMode == ProfilerDrawerMode.NONE &&
                    spectrumMode != SpectrumDisplayMode.OFF
                )

        DisposableEffect(playerConnection, isPlayerActiveOnScreen) {
            playerConnection?.setVisualizerActive(isPlayerActiveOnScreen)
            onDispose {
                playerConnection?.setVisualizerActive(false)
            }
        }

        val allSongs by bridgeViewModel.allSongs.collectAsStateWithLifecycle()
        val likedSongs by bridgeViewModel.likedSongs.collectAsStateWithLifecycle()
        val downloadedSongs by bridgeViewModel.downloadedSongs.collectAsStateWithLifecycle()
        val playHistorySongs by bridgeViewModel.playHistorySongs.collectAsStateWithLifecycle()
        val mostPlayedSongs by bridgeViewModel.mostPlayedSongs.collectAsStateWithLifecycle()
        val ytFeedTracks by bridgeViewModel.ytFeedTracks.collectAsStateWithLifecycle()
        val ytFeedAlbums by bridgeViewModel.ytFeedAlbums.collectAsStateWithLifecycle()
        val ytFeedPlaylists by bridgeViewModel.ytFeedPlaylists.collectAsStateWithLifecycle()
        val quickPickTracks by bridgeViewModel.quickPickTracks.collectAsStateWithLifecycle()
        val forYouTracks by bridgeViewModel.forYouTracks.collectAsStateWithLifecycle()
        val chartTracks by bridgeViewModel.chartTracks.collectAsStateWithLifecycle()
        val chartVideoTracks by bridgeViewModel.chartVideoTracks.collectAsStateWithLifecycle()
        val newReleaseAlbums by bridgeViewModel.newReleaseAlbums.collectAsStateWithLifecycle()
        val isDiscoverLoading by bridgeViewModel.isDiscoverLoading.collectAsStateWithLifecycle()
        val discoverError by bridgeViewModel.discoverError.collectAsStateWithLifecycle()
        val searchDiscoveryState by bridgeViewModel.searchDiscoveryState.collectAsStateWithLifecycle()
        val querySuggestions by bridgeViewModel.querySuggestions.collectAsStateWithLifecycle()
        val onlineSearchBucket by bridgeViewModel.onlineSearchBucket.collectAsStateWithLifecycle()
        val isSearchingOnline by bridgeViewModel.isSearchingOnline.collectAsStateWithLifecycle()
        val searchHistoryQueries by bridgeViewModel.searchHistory.collectAsStateWithLifecycle()
        val recognitionUiState by bridgeViewModel.recognitionUiState.collectAsStateWithLifecycle()
        val detailState by bridgeViewModel.detailState.collectAsStateWithLifecycle()
        val albums by bridgeViewModel.albums.collectAsStateWithLifecycle()
        val artists by bridgeViewModel.artists.collectAsStateWithLifecycle()
        val folders by bridgeViewModel.folders.collectAsStateWithLifecycle()
        val playlists by bridgeViewModel.playlists.collectAsStateWithLifecycle()
        val podcasts by bridgeViewModel.podcasts.collectAsStateWithLifecycle()
        val isScanning by bridgeViewModel.isScanning.collectAsStateWithLifecycle()
        val eqState by bridgeViewModel.eqState.collectAsStateWithLifecycle()
        val downloadedArchiveIds = remember(downloadedSongs) {
            downloadedSongs.mapTo(hashSetOf()) { it.archiveId }
        }

        val (showPlayerLyrics, setShowPlayerLyrics) = rememberPreference(ShowPlayerLyricsRibbonKey, defaultValue = true)
        val (_, setShowTranslationsPref) = rememberPreference(TranslateLyricsKey, defaultValue = true)
        val showPlayerControlsState = rememberPreference(ShowLyricsPlayerControlsKey, defaultValue = true)
        var lyricsSyncOffset by rememberSaveable(mediaMetadata?.id) { mutableIntStateOf(0) }

        val currentLyricsEntity by remember(playerConnection) {
            playerConnection?.currentLyrics ?: MutableStateFlow(null)
        }.collectAsStateWithLifecycle(initialValue = null)

        val lyricsLinesFlow = remember(mediaMetadata?.id) {
            bridgeViewModel.observeLyricsLines(mediaMetadata?.id, mediaMetadata)
        }
        val fallbackLyricsLines by lyricsLinesFlow.collectAsState(initial = emptyList())

        LaunchedEffect(mediaMetadata?.id, durationMs) {
            val songId = mediaMetadata?.id ?: return@LaunchedEffect
            lyricsRenderViewModel.bind(songId, durationMs)
        }
        val lyricsRenderState by lyricsRenderViewModel.state.collectAsStateWithLifecycle()
        val preparedLyrics = (lyricsRenderState as? LyricsRenderScreenState.Success)?.lyrics
        val lyricsLines = remember(preparedLyrics, fallbackLyricsLines) {
            if (preparedLyrics != null && preparedLyrics.lines.isNotEmpty()) {
                preparedLyrics.toWatchDogsLyricLines()
            } else {
                fallbackLyricsLines
            }
        }
        val isSyncedLyrics = remember(lyricsLines) { lyricsLines.any { it.isSynced } }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(playerConnection, lyricsRenderViewModel) {
            val pc = playerConnection ?: return@DisposableEffect onDispose {}
            val listener = object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (
                        events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
                        events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
                        events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
                        events.contains(Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)
                    ) {
                        lyricsRenderViewModel.onPlaybackPositionChanged(pc.player.currentPosition)
                    }
                }
            }
            pc.player.addListener(listener)
            onDispose { pc.player.removeListener(listener) }
        }

        LaunchedEffect(playerConnection, lifecycleOwner, lyricsRenderViewModel, drawerMode, isSyncedLyrics) {
            val pc = playerConnection ?: return@LaunchedEffect
            if (drawerMode != ProfilerDrawerMode.LYRICS || !isSyncedLyrics) return@LaunchedEffect
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                lyricsRenderViewModel.onPlaybackPositionChanged(pc.player.currentPosition)
                while (isActive) {
                    withFrameNanos {
                        lyricsRenderViewModel.onPlaybackFrame(
                            positionMs = pc.player.currentPosition,
                            sampleTimeNanos = SystemClock.elapsedRealtimeNanos(),
                            playbackSpeed = pc.player.playbackParameters.speed,
                            isAdvancing = pc.player.isPlaying,
                            durationMs = pc.player.duration,
                        )
                    }
                }
            }
        }

        val configuration = LocalConfiguration.current
        val defaultLanguageCode = remember(configuration) {
            configuration.locales
                .get(0)
                .getDisplayLanguage(Locale.ENGLISH)
                .uppercase(Locale.US)
                .replace(' ', '_')
                .ifBlank { "ENGLISH" }
        }
        val (targetLanguage) = rememberPreference(TranslatorTargetLangKey, defaultLanguageCode)
        val (aiProvider) = rememberEnumPreference(AiProviderKey, AiProvider.NONE)
        val (aiApiKey) = rememberPreference(AiApiKeyKey, "")
        val (aiCustomEndpoint) = rememberPreference(AiCustomEndpointKey, "")
        val (aiValidationStatus) = rememberEnumPreference(AiApiValidationStatusKey, AiApiValidationStatus.UNKNOWN)
        val isAiTranslationEnabled =
            aiProvider != AiProvider.NONE &&
                aiApiKey.isNotBlank() &&
                (aiProvider != AiProvider.CUSTOM || aiCustomEndpoint.isNotBlank()) &&
                aiValidationStatus != AiApiValidationStatus.FAILED

        val lyricsTranslationState by lyricsMenuViewModel.lyricsTranslationState.collectAsStateWithLifecycle()
        val isAiTranslating by lyricsMenuViewModel.isAiTranslating.collectAsStateWithLifecycle()
        val isTranslatingLyrics = lyricsTranslationState is LyricsTranslationScreenState.Loading || isAiTranslating
        var translationErrorBanner by remember(mediaMetadata?.id) { mutableStateOf<String?>(null) }

        LaunchedEffect(lyricsTranslationState) {
            if (menuState.isVisible) return@LaunchedEffect
            when (val state = lyricsTranslationState) {
                LyricsTranslationScreenState.Success -> {
                    translationErrorBanner = null
                    lyricsMenuViewModel.clearLyricsTranslationResult()
                }
                is LyricsTranslationScreenState.Error -> {
                    val message = when (val error = state.error) {
                        LyricsTranslationError.Failed -> context.getString(R.string.translation_failed)
                        is LyricsTranslationError.UnsupportedLanguage ->
                            context.getString(R.string.unsupported_language, error.languageName)
                    }
                    translationErrorBanner = message
                    lyricsMenuViewModel.clearLyricsTranslationResult()
                }
                LyricsTranslationScreenState.Empty,
                LyricsTranslationScreenState.Loading,
                -> Unit
            }
        }

        LaunchedEffect(lyricsMenuViewModel) {
            lyricsMenuViewModel.aiTranslationEvents.collect { message ->
                if (!menuState.isVisible) {
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        val selectedPlaylistTracksFlow = remember(selectedPlaylist?.archiveId) {
            val pid = selectedPlaylist?.archiveId
            if (pid != null) bridgeViewModel.observePlaylistTracks(pid) else flowOf(emptyList())
        }
        val selectedPlaylistTracks by selectedPlaylistTracksFlow.collectAsState(initial = emptyList())

        val filteredTracksFlow = remember(browserFilter) {
            when (val f = browserFilter) {
                is BrowserFilter.Album -> bridgeViewModel.observeAlbumTracks(f.archiveId)
                is BrowserFilter.Artist -> bridgeViewModel.observeArtistTracks(f.artistName)
                is BrowserFilter.Folder -> bridgeViewModel.tracksForFolder(f.folderPath)
                BrowserFilter.None -> flowOf(emptyList())
            }
        }
        val filteredTracks by filteredTracksFlow.collectAsState(initial = emptyList())

        val localSearchMatches = remember(searchQuery, allSongs, downloadedSongs, browserCategory) {
            if (searchQuery.isBlank()) {
                emptyList()
            } else {
                val base = if (browserCategory == BrowserCategory.DOWNLOADS) downloadedSongs else allSongs
                base.filter { t ->
                    t.title.contains(searchQuery, ignoreCase = true) ||
                        t.artist.contains(searchQuery, ignoreCase = true) ||
                        t.album.contains(searchQuery, ignoreCase = true)
                }
            }
        }

        val displayedTracks = when {
            searchQuery.isNotBlank() && isOnlineSearch -> onlineSearchBucket.songs
            searchQuery.isNotBlank() -> localSearchMatches
            browserFilter != BrowserFilter.None -> filteredTracks
            else -> allSongs
        }

        val queueTracks = remember(queueWindows, allSongs, currentFormat) {
            queueWindows.map { window ->
                val meta = window.mediaItem.metadata
                if (meta != null) {
                    val matched = allSongs.firstOrNull { it.archiveId == meta.id }
                    matched ?: ArchiveTuneTrackMapper.fromMediaMetadata(meta)
                } else {
                    TrackEntity(
                        id = window.mediaItem.mediaId.hashCode().toLong(),
                        title = window.mediaItem.mediaMetadata.title?.toString() ?: "Unknown Track",
                        artist = window.mediaItem.mediaMetadata.artist?.toString() ?: "Unknown Artist",
                        album = window.mediaItem.mediaMetadata.albumTitle?.toString() ?: "",
                        albumId = 0L,
                        durationMs = 0L,
                        contentUri = "",
                        filePath = "",
                        folderPath = "/",
                        folderName = "Stream",
                        mimeType = currentFormat?.mimeType ?: "audio/*",
                        bitrateKbps = ((currentFormat?.bitrate ?: 0) / 1000).coerceAtLeast(0),
                        dateAddedSec = 0L,
                        archiveId = window.mediaItem.mediaId,
                        thumbnailUrl = window.mediaItem.mediaMetadata.artworkUri?.toString(),
                        isLocal = false,
                    )
                }
            }
        }

        val currentTrack = remember(currentSong, mediaMetadata, currentFormat, allSongs) {
            val s = currentSong
            val m = mediaMetadata
            when {
                s != null -> {
                    val matched = allSongs.firstOrNull { it.archiveId == s.id }
                    (matched ?: ArchiveTuneTrackMapper.fromSong(s)).copy(
                        isFavorite = s.song.liked,
                    )
                }

                m != null -> ArchiveTuneTrackMapper.fromMediaMetadata(
                    metadata = m,
                    isFavorite = m.liked,
                    mimeType = currentFormat?.mimeType ?: "audio/*",
                    bitrateKbps = ((currentFormat?.bitrate ?: 0) / 1000).coerceAtLeast(0),
                )

                else -> null
            }
        }

        val playbackState = PlaybackUiState(
            currentTrack = currentTrack,
            queue = queueTracks,
            currentIndex = currentWindowIndex.takeIf { it in queueTracks.indices } ?: -1,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
            errorBanner = playbackError?.localizedMessage ?: playbackError?.message,
        )

        val isCurrentFavorite = currentSong?.song?.liked == true || currentTrack?.isFavorite == true
        val lyricsLeadMs = if (lyricsLines.any { it.isTtml || it.words.isNotEmpty() }) 0L else 300L
        val activeLyricIndex = LrcParser.findActiveIndex(
            lyricsLines,
            (positionMs + lyricsSyncOffset.toLong()).coerceAtLeast(0L),
            leadMs = lyricsLeadMs,
        )
        val activeLyricEntry = lyricsLines.getOrNull(activeLyricIndex)
        val activeLyricText = when {
            activeLyricEntry != null && activeLyricEntry.isInstrumental -> "♪ INSTRUMENTAL ♪"
            activeLyricEntry != null && activeLyricEntry.text.isNotBlank() -> activeLyricEntry.text
            else -> lyricsLines.firstOrNull { !it.isInstrumental && it.text.isNotBlank() }?.text ?: "NO LYRICS STREAM"
        }

        val buildQueueItems: (List<TrackEntity>) -> List<androidx.media3.common.MediaItem> = { queue ->
            queue.mapNotNull { t ->
                when {
                    t.sourceSong != null -> t.sourceSong.toMediaItem()
                    t.sourceSongItem != null -> t.sourceSongItem.toMediaItem()
                    t.sourceEpisodeItem != null -> t.sourceEpisodeItem.toMediaItem()
                    else -> null
                }
            }
        }

        val playTrackList: (List<TrackEntity>, Int) -> Unit = { queue, index ->
            val pc = playerConnection
            if (pc != null && queue.isNotEmpty()) {
                val safeIdx = index.coerceIn(0, queue.lastIndex)
                val items = buildQueueItems(queue)
                if (items.isNotEmpty()) {
                    pc.playQueue(
                        ListQueue(
                            title = "Music On Demand",
                            items = items,
                            startIndex = safeIdx.coerceIn(0, items.lastIndex),
                        ),
                    )
                    if (!isDualPane) {
                        navState = navState.navigateTo(WatchDogsDestination.PLAYER, isDualPane)
                    }
                }
            }
        }

        val shuffleTrackList: (List<TrackEntity>) -> Unit = { queue ->
            val pc = playerConnection
            if (pc != null && queue.isNotEmpty()) {
                val shuffled = queue.shuffled()
                val items = buildQueueItems(shuffled)
                if (items.isNotEmpty()) {
                    pc.player.shuffleModeEnabled = true
                    pc.playQueue(
                        ListQueue(
                            title = "Shuffled Mix",
                            items = items,
                            startIndex = 0,
                        ),
                    )
                    if (!isDualPane) {
                        navState = navState.navigateTo(WatchDogsDestination.PLAYER, isDualPane)
                    }
                }
            }
        }

        val onPlayPause: () -> Unit = {
            val pc = playerConnection
            if (pc != null) {
                if (pc.player.isPlaying) {
                    pc.player.pause()
                } else if (pc.player.mediaItemCount > 0) {
                    if (pc.player.playbackState == Player.STATE_IDLE) {
                        pc.player.prepare()
                    }
                    pc.player.play()
                } else if (allSongs.isNotEmpty()) {
                    val items = buildQueueItems(allSongs)
                    if (items.isNotEmpty()) {
                        pc.playQueue(
                            ListQueue(
                                title = "Music On Demand",
                                items = items,
                                startIndex = 0,
                            ),
                        )
                    }
                }
            }
        }
        val onPrevious: () -> Unit = { playerConnection?.seekToPrevious() }
        val onNext: () -> Unit = { playerConnection?.seekToNext() }
        val onToggleShuffle: () -> Unit = {
            val pc = playerConnection
            if (pc != null) {
                if (queueTracks.isEmpty() && allSongs.isNotEmpty()) {
                    shuffleTrackList(allSongs)
                } else {
                    pc.player.shuffleModeEnabled = !pc.player.shuffleModeEnabled
                }
            }
        }
        val onCycleRepeat: () -> Unit = {
            val pc = playerConnection
            if (pc != null) {
                pc.player.repeatMode = when (pc.player.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }
        }
        val onSeekToFraction: (Float) -> Unit = { fraction ->
            val pc = playerConnection
            if (pc != null && durationMs > 0L) {
                pc.player.seekTo((durationMs * fraction.coerceIn(0f, 1f)).toLong())
            }
        }

        val openTrackMenu: (TrackEntity) -> Unit = { track ->
            when {
                track.sourceSong != null -> {
                    menuState.show {
                        SongMenu(
                            originalSong = track.sourceSong,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                        )
                    }
                }

                track.sourceSongItem != null -> {
                    menuState.show {
                        YouTubeSongMenu(
                            song = track.sourceSongItem,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                        )
                    }
                }
            }
        }

        val dummySheetState = rememberBottomSheetState(dismissedBound = 0.dp, expandedBound = 100.dp)
        val openPlayerMenu: () -> Unit = {
            val meta = mediaMetadata
            if (meta != null) {
                menuState.show {
                    PlayerMenu(
                        mediaMetadata = meta,
                        navController = navController,
                        playerBottomSheetState = dummySheetState,
                        onShowDetailsDialog = {},
                        onDismiss = menuState::dismiss,
                    )
                }
            }
        }

        val transportState = OsTransportState(
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
            trackTitle = currentTrack?.title ?: "NO STREAM ACTIVE",
            hasActiveTrack = currentTrack != null,
            codecLabel = currentFormat?.mimeType ?: "IDLE",
            trackCount = allSongs.size,
            eqEnabled = eqState.isEnabled && eqState.isSupported,
            currentTrack = currentTrack,
            fallbackAlbumUrl = albums.firstOrNull()?.thumbnailUrl,
        )

        val isCurrentCachedOrLocal = remember(currentTrack, downloadedSongs) {
            (currentTrack?.isLocal == true) ||
                downloadedSongs.any { it.archiveId == currentTrack?.archiveId }
        }
        val playerMenuCards = remember(
            currentTrack?.artist,
            playlists.size,
            isCurrentCachedOrLocal,
            sleepTimerMinutes,
            playbackParameters.speed,
            pitchSemitones,
        ) {
            buildPlayerActionMenuModels(
                artistName = currentTrack?.artist,
                playlistCount = playlists.size,
                isCachedOrLocal = isCurrentCachedOrLocal,
                sleepTimerMinutes = sleepTimerMinutes,
                speed = playbackParameters.speed,
                pitchSemitones = pitchSemitones,
            )
        }

        val playerPane: @Composable () -> Unit = {
            ProfilerPlayerScreen(
                playbackState = playbackState,
                isCurrentFavorite = isCurrentFavorite,
                spectrumLabel = spectrumMode.label,
                eqSummaryLabel = eqState.summaryLabel,
                activeLyricLine = activeLyricText,
                drawerMode = drawerMode,
                bottomFirst = compactBottomFirst,
                onToggleFavorite = {
                    playerConnection?.toggleLike()
                },
                onCycleSpectrumMode = {
                    spectrumMode = spectrumMode.next()
                },
                onOpenDrawer = { mode -> drawerMode = mode },
                onPreviousTrack = { playerConnection?.seekToPrevious() },
                onNextTrack = { playerConnection?.seekToNext() },
                showPlayerLyrics = showPlayerLyrics,
                onTogglePlayerLyrics = { setShowPlayerLyrics(!showPlayerLyrics) },
                onToggleShuffle = {
                    val pc = playerConnection
                    if (pc != null) {
                        if (queueTracks.isEmpty() && allSongs.isNotEmpty()) {
                            shuffleTrackList(allSongs)
                        } else {
                            pc.player.shuffleModeEnabled = !pc.player.shuffleModeEnabled
                        }
                    }
                },
                onDismissError = { playerConnection?.dismissPlaybackError() },
                onJumpToQueueIndex = { index ->
                    val window = queueWindows.getOrNull(index)
                    val pc = playerConnection
                    if (pc != null && window != null) {
                        pc.player.seekToDefaultPosition(window.firstPeriodIndex)
                        pc.player.play()
                    }
                },
                onMoveQueueItem = { from, to ->
                    val fromWin = queueWindows.getOrNull(from)
                    val toWin = queueWindows.getOrNull(to)
                    if (playerConnection != null && fromWin != null && toWin != null) {
                        playerConnection.player.moveMediaItem(fromWin.firstPeriodIndex, toWin.firstPeriodIndex)
                    }
                },
                onRemoveQueueItem = { index ->
                    val window = queueWindows.getOrNull(index)
                    if (playerConnection != null && window != null) {
                        playerConnection.removeQueueItems(listOf(window))
                    }
                },
                onSaveQueueAsPlaylist = {
                    if (queueTracks.isNotEmpty()) {
                        bridgeViewModel.createPlaylist("Queue Mix ${playlists.size + 1}", queueTracks)
                    }
                },
                onOpenPlayerMenu = openPlayerMenu,
                menuCards = playerMenuCards,
                onMenuAction = { action ->
                    val track = currentTrack
                    val meta = mediaMetadata
                    val pc = playerConnection
                    when (action) {
                        PlayerActionMenuCard.START_RADIO -> {
                            if (track != null && !track.isLocal) {
                                pc?.startRadioSeamlessly()
                            } else if (allSongs.isNotEmpty()) {
                                shuffleTrackList(allSongs)
                            }
                            drawerMode = ProfilerDrawerMode.NONE
                        }
                        PlayerActionMenuCard.PLAY_NEXT -> {
                            meta?.toMediaItem()?.let { pc?.playNext(it) }
                            drawerMode = ProfilerDrawerMode.QUEUE
                        }
                        PlayerActionMenuCard.ADD_TO_PLAYLIST -> {
                            drawerMode = ProfilerDrawerMode.NONE
                            openPlayerMenu()
                        }
                        PlayerActionMenuCard.DOWNLOAD -> {
                            if (meta != null && track != null && !track.isLocal) {
                                if (isCurrentCachedOrLocal) {
                                    DownloadService.sendRemoveDownload(
                                        context,
                                        ExoDownloadService::class.java,
                                        meta.id,
                                        false,
                                    )
                                } else {
                                    bridgeViewModel.ensureMetadataStored(meta)
                                    val downloadRequest =
                                        DownloadRequest
                                            .Builder(meta.id, meta.id.toUri())
                                            .setCustomCacheKey(meta.id)
                                            .setData(meta.title.toByteArray())
                                            .build()
                                    DownloadService.sendAddDownload(
                                        context,
                                        ExoDownloadService::class.java,
                                        downloadRequest,
                                        false,
                                    )
                                }
                            }
                            drawerMode = ProfilerDrawerMode.NONE
                        }
                        PlayerActionMenuCard.VIEW_ARTIST -> {
                            if (track != null) {
                                val primaryArtist = ArtistParser.parse(track.artist).firstOrNull() ?: track.artist
                                drawerMode = ProfilerDrawerMode.NONE
                                bridgeViewModel.openArtistByName(primaryArtist)
                                navState = navState.navigateTo(WatchDogsDestination.LIBRARY, isDualPane)
                            }
                        }
                        PlayerActionMenuCard.SLEEP_TIMER -> {
                            val nextMinutes = cycleSleepTimerMinutes(sleepTimerMinutes)
                            sleepTimerMinutes = nextMinutes
                            val timer = pc?.service?.sleepTimer
                            if (timer != null) {
                                if (nextMinutes == 0) {
                                    timer.clear()
                                } else {
                                    timer.start(nextMinutes)
                                }
                            }
                        }
                        PlayerActionMenuCard.SPEED_PITCH -> {
                            drawerMode = ProfilerDrawerMode.EQUALIZER
                        }
                        PlayerActionMenuCard.SHARE_DETAILS -> {
                            if (track != null) {
                                val sharedLocal =
                                    track.isLocal && shareLocalAudio(context, track.archiveId, track.mimeType)
                                if (!sharedLocal) {
                                    val shareText =
                                        if (track.isLocal) {
                                            "${track.title} - ${track.artist}"
                                        } else {
                                            "${track.title} - ${track.artist}\nhttps://music.youtube.com/watch?v=${track.archiveId}"
                                        }
                                    val sendIntent =
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                }
                            }
                            drawerMode = ProfilerDrawerMode.NONE
                        }
                    }
                },
                spectrumOverlay = {
                    LiveSpectrumOverlay(frameFlow = visualizerFrameFlow, mode = spectrumMode)
                },
                lyricsDrawerContent = {
                    val framePositionState = lyricsRenderViewModel.playbackPositionMs.collectAsStateWithLifecycle()
                    val drawerPositionProvider = remember(framePositionState, lyricsSyncOffset, lyricsLeadMs) {
                        { (framePositionState.value + lyricsSyncOffset.toLong() + lyricsLeadMs).coerceAtLeast(0L) }
                    }
                    val hasLineTranslations = remember(preparedLyrics, lyricsLines) {
                        preparedLyrics?.hasTranslations == true || lyricsLines.any { !it.translation.isNullOrBlank() }
                    }
                    val showLineTranslations = preparedLyrics?.preferences?.showTranslations ?: true
                    val drawerProviderLabel = remember(preparedLyrics, currentLyricsEntity?.source) {
                        val formatTag = preparedLyrics?.sourceFormat?.name ?: "LYRICS"
                        val syncTag = when (preparedLyrics?.syncType) {
                            LyricsSyncType.WORD -> "SYLLABLE"
                            LyricsSyncType.LINE -> "LINE SYNC"
                            LyricsSyncType.PLAIN -> "PLAIN"
                            null -> "LRCLIB + BETTERLYRICS"
                        }
                        if (preparedLyrics == null) {
                            syncTag
                        } else if (currentLyricsEntity?.hasTranslationSource() == true) {
                            "$formatTag // $syncTag // TRANSLATED"
                        } else {
                            "$formatTag // $syncTag"
                        }
                    }
                    val openLyricsOptions: () -> Unit = {
                        val meta = mediaMetadata
                        if (meta != null) {
                            menuState.show {
                                LyricsMenu(
                                    lyricsProvider = { currentLyricsEntity },
                                    mediaMetadataProvider = { meta },
                                    lyricsSyncOffset = lyricsSyncOffset,
                                    onLyricsSyncOffsetChange = { lyricsSyncOffset = it },
                                    showPlayerControlsState = showPlayerControlsState,
                                    onShowPlayerControlsChange = { showPlayerControlsState.value = it },
                                    onDismiss = menuState::dismiss,
                                    lyricsRenderViewModel = lyricsRenderViewModel,
                                    viewModel = lyricsMenuViewModel,
                                )
                            }
                        } else {
                            drawerMode = ProfilerDrawerMode.MENU
                        }
                    }
                    val drawerActiveIndex by remember(lyricsLines, framePositionState, lyricsSyncOffset, lyricsLeadMs) {
                        derivedStateOf {
                            LrcParser.findActiveIndex(
                                lyricsLines,
                                (framePositionState.value + lyricsSyncOffset.toLong()).coerceAtLeast(0L),
                                leadMs = lyricsLeadMs,
                            )
                        }
                    }
                    LyricsDrawer(
                        lines = lyricsLines,
                        activeIndex = drawerActiveIndex,
                        onSeekToTimestamp = { ts -> playerConnection?.player?.seekTo(ts) },
                        currentTrack = currentTrack,
                        providerLabel = drawerProviderLabel,
                        onClose = { drawerMode = ProfilerDrawerMode.NONE },
                        onOpenOptions = openLyricsOptions,
                        positionProvider = drawerPositionProvider,
                        hasTranslations = hasLineTranslations,
                        showTranslations = showLineTranslations,
                        isTranslating = isTranslatingLyrics,
                        translationError = translationErrorBanner,
                        onDismissTranslationError = { translationErrorBanner = null },
                        onTranslateClick = {
                            translationErrorBanner = null
                            if (hasLineTranslations) {
                                lyricsRenderViewModel.onShowTranslationsChanged(!showLineTranslations)
                            } else {
                                val meta = mediaMetadata
                                val rawLyrics = currentLyricsEntity?.lyrics.orEmpty()
                                if (meta != null && rawLyrics.isNotBlank() && rawLyrics != LyricsEntity.LYRICS_NOT_FOUND) {
                                    if (currentLyricsEntity?.hasTranslationSource() == true) {
                                        openLyricsOptions()
                                    } else {
                                        setShowTranslationsPref(true)
                                        val langCode = targetLanguage.ifBlank { defaultLanguageCode }
                                        if (isAiTranslationEnabled) {
                                            lyricsMenuViewModel.translateLyricsWithAi(
                                                mediaMetadata = meta,
                                                lyrics = rawLyrics,
                                                targetLanguage = langCode,
                                            )
                                        } else {
                                            scope.launch {
                                                val languages = withContext(Dispatchers.IO) {
                                                    TranslatorLanguages.load(context)
                                                }
                                                val langName = languages.firstOrNull { it.code == langCode }?.name ?: langCode
                                                lyricsMenuViewModel.translateLyrics(
                                                    mediaMetadata = meta,
                                                    lyrics = rawLyrics,
                                                    targetLanguage = langCode,
                                                    targetLanguageName = langName,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onTranslateLongClick = openLyricsOptions,
                        bounceFactor = preparedLyrics?.preferences?.v2BounceFactor ?: 1f,
                        glowFactor = preparedLyrics?.preferences?.v2GlowFactor ?: 1f,
                        fillTransitionWidthDp = preparedLyrics?.preferences?.v2FillTransitionWidthDp ?: 8f,
                        lineBlurEnabled = preparedLyrics?.preferences?.lineBlurEnabled ?: true,
                    )
                },
                equalizerDrawerContent = {
                    EqualizerDrawer(
                        state = eqState,
                        bottomFirst = compactBottomFirst,
                        playbackSpeed = playbackParameters.speed,
                        pitchSemitones = pitchSemitones,
                        onToggleEnabled = { bridgeViewModel.setEqEnabled(it) },
                        onSelectPreset = { bridgeViewModel.selectEqPreset(it) },
                        onBandLevelChange = { band, level -> bridgeViewModel.setEqBandLevel(band, level) },
                        onBassStrengthChange = { bridgeViewModel.setEqBassStrength(it) },
                        onCycleTempo = {
                            val pc = playerConnection ?: return@EqualizerDrawer
                            val nextSpeed = cycleTempoMultiplier(playbackParameters.speed)
                            pc.player.playbackParameters = PlaybackParameters(nextSpeed, playbackParameters.pitch)
                        },
                        onCyclePitch = {
                            val pc = playerConnection ?: return@EqualizerDrawer
                            val nextSemitones = cyclePitchSemitones(pitchSemitones.roundToInt())
                            val nextPitch = 2.0.pow(nextSemitones / 12.0).toFloat().coerceIn(0.25f, 2.0f)
                            pc.player.playbackParameters = PlaybackParameters(playbackParameters.speed, nextPitch)
                        },
                        onCyclePreset = { bridgeViewModel.cycleEqPreset() },
                        onResetFlat = {
                            bridgeViewModel.resetEqFlat()
                            playerConnection?.player?.playbackParameters = PlaybackParameters.DEFAULT
                        },
                        onClose = { drawerMode = ProfilerDrawerMode.NONE },
                    )
                },
            )
        }

        val searchPane: @Composable () -> Unit = {
            SearchScreen(
                query = searchQuery,
                scope = searchScope,
                selectedCategory = searchResultCategory,
                isRecognitionMode = isRecognitionMode,
                isSearchingOnline = isSearchingOnline,
                onlineBucket = onlineSearchBucket,
                localTracks = allSongs,
                localAlbums = albums,
                localArtists = artists,
                localPlaylists = playlists,
                localPodcasts = podcasts,
                recentQueries = searchHistoryQueries,
                historyLogCount = playHistorySongs.size,
                activeTrackArchiveId = currentTrack?.archiveId,
                recognitionState = recognitionUiState,
                onQueryChange = { searchQuery = it },
                onSubmitQuery = { submitted ->
                    bridgeViewModel.addSearchHistory(submitted)
                    if (searchScope != SearchScope.LOCAL) {
                        bridgeViewModel.searchOnline(submitted, searchResultCategory)
                    }
                },
                onCycleScope = { searchScope = searchScope.next() },
                onSelectCategory = { cat ->
                    searchResultCategory = cat
                    if (searchQuery.isNotBlank() && searchScope != SearchScope.LOCAL) {
                        bridgeViewModel.searchOnline(searchQuery, cat)
                    }
                },
                onToggleRecognitionMode = { active -> isRecognitionMode = active },
                onStartRecognition = { bridgeViewModel.startAudioRecognition() },
                onCancelRecognition = { bridgeViewModel.cancelAudioRecognition() },
                onPermissionDeniedRecognition = { permanent ->
                    bridgeViewModel.onAudioPermissionDenied(permanent)
                },
                onPlayTracks = playTrackList,
                onOpenAlbum = { alb ->
                    bridgeViewModel.openAlbumDetail(alb)
                },
                onOpenArtist = { art ->
                    bridgeViewModel.openArtistDetail(art)
                },
                onOpenPlaylist = { pl ->
                    bridgeViewModel.openPlaylistDetail(pl)
                },
                onOpenPodcast = { pod ->
                    bridgeViewModel.openPodcastDetail(pod)
                },
                onOpenTrackMenu = openTrackMenu,
                onOpenHistory = {
                    libraryVaultShortcut = LibraryVaultShortcut.PLAY_HISTORY
                    bridgeViewModel.closeDetail()
                    navState = navState.navigateTo(WatchDogsDestination.LIBRARY, isDualPane)
                },
                onOpenMoods = {
                    navController.navigate(Screens.MoodAndGenres.route) { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onOpenStats = {
                    navController.navigate("stats") { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onOpenCharts = {
                    navController.navigate("charts_screen") { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onPlayQuickMix = {
                    val pool = ytFeedTracks.ifEmpty { allSongs }
                    if (pool.isNotEmpty()) playTrackList(pool, 0)
                },
                onOpenTogether = {
                    returnToSettingsAfterTogether = false
                    overlayMode = WatchDogsOverlayMode.TOGETHER
                },
                onPlayMostPlayed = {
                    val pool = mostPlayedSongs.ifEmpty { allSongs }
                    if (pool.isNotEmpty()) playTrackList(pool, 0)
                },
                onClearRecentQueries = { bridgeViewModel.clearSearchHistory() },
                discoveryState = searchDiscoveryState,
                querySuggestions = querySuggestions,
                onOpenMoodGenre = { endpoint ->
                    navController.navigate(buildMoodGenreBrowseRoute(endpoint)) { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onOpenNewReleases = {
                    navController.navigate("new_release") { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onRetryDiscovery = { bridgeViewModel.loadSearchDiscovery(force = true) },
            )
        }

        val libraryPane: @Composable () -> Unit = {
            LibraryScreen(
                selectedFilter = libraryFilterChip,
                selectedVault = libraryVaultShortcut,
                allSongs = allSongs,
                likedSongs = likedSongs,
                downloadedSongs = downloadedSongs,
                playHistorySongs = playHistorySongs,
                albums = albums,
                artists = artists,
                folders = folders,
                playlists = playlists,
                podcasts = podcasts,
                activeTrackArchiveId = currentTrack?.archiveId,
                isScanning = isScanning,
                isCreatingPlaylist = isCreatingPlaylist,
                onSelectFilter = { chip -> libraryFilterChip = chip },
                onSelectVault = { vault -> libraryVaultShortcut = vault },
                onOpenAlbum = { alb -> bridgeViewModel.openAlbumDetail(alb) },
                onOpenArtist = { art -> bridgeViewModel.openArtistDetail(art) },
                onOpenPlaylist = { pl -> bridgeViewModel.openPlaylistDetail(pl) },
                onOpenFolder = { fld -> bridgeViewModel.openFolderDetail(fld) },
                onOpenPodcast = { pod -> bridgeViewModel.openPodcastDetail(pod) },
                onPlayTracks = playTrackList,
                onShuffleTracks = shuffleTrackList,
                onToggleFavorite = { bridgeViewModel.toggleFavorite(it) },
                onOpenTrackMenu = openTrackMenu,
                onCreatePlaylist = { name -> bridgeViewModel.createPlaylist(name) },
                onCreatingPlaylistChange = { isCreatingPlaylist = it },
                onImportM3u = {
                    importM3uLauncher.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "text/plain", "*/*"))
                },
                onRescanLibrary = { bridgeViewModel.rescanLocalLibrary() },
            )
        }

        val activateHubAction: (HubNodeAction) -> Unit = { action ->
            selectedHubAction = action
            bridgeViewModel.closeDetail()
            when (action) {
                HubNodeAction.NOW_PLAYING -> {
                    drawerMode = ProfilerDrawerMode.NONE
                    if (!isDualPane) {
                        navState = navState.navigateTo(WatchDogsDestination.PLAYER, isDualPane)
                    }
                }
                HubNodeAction.ALL_SONGS -> {
                    libraryFilterChip = LibraryFilterChip.SONGS
                    libraryVaultShortcut = null
                    isSearchExpanded = false
                    navState = navState.navigateTo(WatchDogsDestination.LIBRARY, isDualPane)
                }
                HubNodeAction.DISCOVER_FEED -> {
                    bridgeViewModel.loadDiscoverFeeds()
                    navState = navState.navigateTo(WatchDogsDestination.DISCOVER, isDualPane)
                }
                HubNodeAction.RECOGNIZE -> {
                    isRecognitionMode = true
                    navState = navState.navigateTo(WatchDogsDestination.SEARCH, isDualPane)
                }
                HubNodeAction.FOLDERS -> {
                    libraryFilterChip = LibraryFilterChip.LOCAL
                    libraryVaultShortcut = null
                    isSearchExpanded = false
                    navState = navState.navigateTo(WatchDogsDestination.LIBRARY, isDualPane)
                }
                HubNodeAction.PLAYLISTS -> {
                    libraryFilterChip = LibraryFilterChip.PLAYLISTS
                    libraryVaultShortcut = null
                    isSearchExpanded = false
                    navState = navState.navigateTo(WatchDogsDestination.LIBRARY, isDualPane)
                }
                HubNodeAction.SHUFFLE -> {
                    if (allSongs.isNotEmpty()) {
                        shuffleTrackList(allSongs)
                    }
                }
            }
        }

        val discoverPane: @Composable () -> Unit = {
            DiscoverScreen(
                ytFeedTracks = ytFeedTracks,
                ytFeedAlbums = ytFeedAlbums,
                ytFeedPlaylists = ytFeedPlaylists,
                allSongs = allSongs,
                albums = albums,
                playlists = playlists,
                activeTrackArchiveId = currentTrack?.archiveId,
                onPlayTracks = playTrackList,
                onOpenAlbum = { alb ->
                    bridgeViewModel.openAlbumDetail(alb)
                },
                onOpenPlaylist = { pl ->
                    bridgeViewModel.openPlaylistDetail(pl)
                },
                onOpenMoods = {
                    navController.navigate(Screens.MoodAndGenres.route) { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onOpenTogether = {
                    returnToSettingsAfterTogether = false
                    overlayMode = WatchDogsOverlayMode.TOGETHER
                },
                onOpenRecognize = {
                    isRecognitionMode = true
                    navState = navState.navigateTo(WatchDogsDestination.SEARCH, isDualPane)
                },
                quickPickTracks = quickPickTracks,
                forYouTracks = forYouTracks,
                chartTracks = chartTracks,
                chartVideoTracks = chartVideoTracks,
                newReleaseAlbums = newReleaseAlbums,
                isDiscoverLoading = isDiscoverLoading,
                discoverError = discoverError,
                onOpenCharts = {
                    navController.navigate("charts_screen") { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onOpenNewReleases = {
                    navController.navigate("new_release") { launchSingleTop = true }
                    showSystemOverlay = true
                },
                onRetryDiscover = { bridgeViewModel.loadDiscoverFeeds(force = true) },
            )
        }

        val hubPane: @Composable () -> Unit = {
            TriangleHubScreen(
                selectedAction = selectedHubAction,
                albums = albums,
                trackCount = allSongs.size,
                playlistCount = playlists.size,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                onPlayPause = onPlayPause,
                bottomFirst = compactBottomFirst,
                onNodeSelected = activateHubAction,
            )
        }

        val hasVisibleDrawer = drawerMode != ProfilerDrawerMode.NONE &&
            (destination == WatchDogsDestination.PLAYER || isDualPane)

        val performBack: () -> Unit = {
            when (
                resolveBackAction(
                    navState = navState,
                    isDualPane = isDualPane,
                    hasVisibleDrawer = hasVisibleDrawer,
                    hasSelectedPlaylist = selectedPlaylist != null,
                    hasBrowserFilter = browserFilter != BrowserFilter.None,
                    hasSearchQuery = searchQuery.isNotBlank(),
                    hasExpandedSearch = isSearchExpanded,
                    hasCreatingPlaylist = isCreatingPlaylist,
                    hasSystemRoute = showSystemOverlay,
                    hasDetailView = detailState.target != null,
                    hasRecognitionMode = isRecognitionMode,
                    overlayMode = overlayMode,
                )
            ) {
                WatchDogsBackAction.CLOSE_SYSTEM_ROUTE -> {
                    val popped = navController.popBackStack()
                    if (!popped || navController.currentBackStackEntry?.destination?.route == "watchdogs_idle") {
                        showSystemOverlay = false
                    }
                }
                WatchDogsBackAction.CLOSE_TOGETHER -> {
                    overlayMode = if (returnToSettingsAfterTogether) {
                        WatchDogsOverlayMode.SETTINGS
                    } else {
                        WatchDogsOverlayMode.NONE
                    }
                    returnToSettingsAfterTogether = false
                }
                WatchDogsBackAction.CLOSE_SETTINGS -> overlayMode = WatchDogsOverlayMode.NONE
                WatchDogsBackAction.CLOSE_DRAWER -> drawerMode = ProfilerDrawerMode.NONE
                WatchDogsBackAction.CLOSE_RECOGNITION -> isRecognitionMode = false
                WatchDogsBackAction.CLOSE_DETAIL -> bridgeViewModel.closeDetail()
                WatchDogsBackAction.CLOSE_PLAYLIST -> selectedPlaylist = null
                WatchDogsBackAction.COLLAPSE_PLAYLIST_CREATOR -> isCreatingPlaylist = false
                WatchDogsBackAction.CLEAR_BROWSER_FILTER -> browserFilter = BrowserFilter.None
                WatchDogsBackAction.CLEAR_SEARCH_QUERY -> searchQuery = ""
                WatchDogsBackAction.COLLAPSE_SEARCH -> isSearchExpanded = false
                WatchDogsBackAction.POP_DESTINATION -> navState = navState.popDestination() ?: navState
                WatchDogsBackAction.FALLBACK_TO_HUB -> navState = navState.resetToHome()
                null -> Unit
            }
        }

        val canGoBack = navState.canNavigateBack(
            isDualPane = isDualPane,
            hasVisibleDrawer = hasVisibleDrawer,
            hasSelectedPlaylist = selectedPlaylist != null,
            hasBrowserFilter = browserFilter != BrowserFilter.None,
            hasSearchQuery = searchQuery.isNotBlank(),
            hasExpandedSearch = isSearchExpanded,
            hasCreatingPlaylist = isCreatingPlaylist,
            hasSystemRoute = showSystemOverlay,
            hasDetailView = detailState.target != null,
            hasRecognitionMode = isRecognitionMode,
            overlayMode = overlayMode,
        )

        BackHandler(enabled = canGoBack, onBack = performBack)

        val currentBackStack by navController.currentBackStackEntryAsState()
        LaunchedEffect(currentBackStack?.destination?.route, currentBackStack?.id) {
            val route = currentBackStack?.destination?.route
            val args = currentBackStack?.arguments
            when (
                val resolution =
                    resolveInterceptedSystemRoute(
                        route = route,
                        albumId = args?.getString("albumId"),
                        artistId = args?.getString("artistId"),
                        playlistId = args?.getString("playlistId"),
                        browseId = args?.getString("browseId"),
                    )
            ) {
                InterceptedSystemRoute.Idle -> showSystemOverlay = false

                InterceptedSystemRoute.SystemOverlay -> showSystemOverlay = true

                else -> {
                    when (resolution) {
                        is InterceptedSystemRoute.Album -> bridgeViewModel.openAlbumById(resolution.albumId)
                        is InterceptedSystemRoute.Artist -> bridgeViewModel.openArtistById(resolution.artistId)
                        is InterceptedSystemRoute.Playlist ->
                            bridgeViewModel.openPlaylistById(resolution.playlistId, isLocal = resolution.isLocal)
                        is InterceptedSystemRoute.Podcast -> bridgeViewModel.openPodcastById(resolution.browseId)
                        InterceptedSystemRoute.MusicRecognition -> {
                            isRecognitionMode = true
                            navState = navState.navigateTo(WatchDogsDestination.SEARCH, isDualPane)
                        }
                        InterceptedSystemRoute.Dismiss,
                        InterceptedSystemRoute.Idle,
                        InterceptedSystemRoute.SystemOverlay,
                        -> Unit
                    }
                    overlayMode = WatchDogsOverlayMode.NONE
                    showSystemOverlay = false
                    navController.popBackStack("watchdogs_idle", inclusive = false)
                }
            }
        }

        WatchDogsOsScaffold(
            activeDestination = destination,
            transport = transportState,
            showNavigationTabs = !showSystemOverlay && overlayMode == WatchDogsOverlayMode.NONE && destination != WatchDogsDestination.PLAYER,
            showChromeBars = overlayMode == WatchDogsOverlayMode.NONE || showSystemOverlay,
            compactBottomFirst = compactBottomFirst,
            onOpenSettings = {
                if (showSystemOverlay) {
                    navController.popBackStack("watchdogs_idle", inclusive = false)
                    showSystemOverlay = false
                    overlayMode = WatchDogsOverlayMode.NONE
                } else if (overlayMode != WatchDogsOverlayMode.NONE) {
                    overlayMode = WatchDogsOverlayMode.NONE
                } else {
                    overlayMode = WatchDogsOverlayMode.SETTINGS
                }
            },
            onOpenPlayer = {
                drawerMode = ProfilerDrawerMode.NONE
                navState = navState.navigateTo(WatchDogsDestination.PLAYER, isDualPane)
            },
            onSelectDestination = { selected ->
                showSystemOverlay = false
                bridgeViewModel.closeDetail()
                if (selected != WatchDogsDestination.SEARCH) {
                    isRecognitionMode = false
                }
                when (selected) {
                    WatchDogsDestination.SEARCH -> isSearchExpanded = true
                    WatchDogsDestination.LIBRARY -> if (searchQuery.isBlank()) isSearchExpanded = false
                    else -> Unit
                }
                navState = navState.navigateTo(selected, isDualPane)
            },
            onPlayPause = onPlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onSeekToFraction = onSeekToFraction,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!hasAudioPermission && allSongs.isEmpty()) {
                    StoragePermissionCard(
                        onRequestPermission = requestPermissions,
                        bottomFirst = compactBottomFirst,
                    )
                } else if (isDualPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                        ) {
                            playerPane()
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight(),
                        ) {
                            when (destination) {
                                WatchDogsDestination.HUB -> hubPane()
                                WatchDogsDestination.DISCOVER -> discoverPane()
                                WatchDogsDestination.SEARCH -> searchPane()
                                WatchDogsDestination.LIBRARY,
                                WatchDogsDestination.PLAYER,
                                -> libraryPane()
                            }
                            if (detailState.target != null) {
                                DetailScreen(
                                    state = detailState,
                                    downloadedArchiveIds = downloadedArchiveIds,
                                    activeTrackArchiveId = currentTrack?.archiveId,
                                    breadcrumbBackLabel = "< BACK",
                                    onBack = { bridgeViewModel.closeDetail() },
                                    onPlayAll = { tracks -> playTrackList(tracks, 0) },
                                    onPlayTrackAt = playTrackList,
                                    onShuffleTracks = shuffleTrackList,
                                    onOpenArtistName = { artistName -> bridgeViewModel.openArtistByName(artistName) },
                                    onOpenAlbum = { album -> bridgeViewModel.openAlbumDetail(album) },
                                    onDownloadAll = { tracks -> bridgeViewModel.downloadTracks(tracks) },
                                    onRemoveDownloads = { tracks -> bridgeViewModel.removeTrackDownloads(tracks) },
                                    onExportPlaylistM3u = { target ->
                                        pendingExportPlaylist = target
                                        exportM3uLauncher.launch("${target.name}.m3u8")
                                    },
                                    onDeletePlaylist = { target ->
                                        bridgeViewModel.deletePlaylist(target)
                                        bridgeViewModel.closeDetail()
                                    },
                                    onRescanFolder = { bridgeViewModel.rescanLocalLibrary() },
                                    onToggleFavorite = { bridgeViewModel.toggleFavorite(it) },
                                    onOpenTrackMenu = openTrackMenu,
                                )
                            }
                        }
                    }
                } else if (destination == WatchDogsDestination.PLAYER) {
                    playerPane()
                } else {
                    val primaryTabs = WatchDogsDestination.primaryTabs
                    val pagerState = rememberPagerState(
                        initialPage = primaryTabs.indexOf(destination).coerceAtLeast(0),
                        pageCount = { primaryTabs.size },
                    )
                    val currentDestination by rememberUpdatedState(destination)
                    LaunchedEffect(destination) {
                        val targetPage = primaryTabs.indexOf(destination)
                        if (targetPage >= 0 && pagerState.currentPage != targetPage) {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    }
                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.settledPage }.collect { page ->
                            val settledDest = primaryTabs.getOrNull(page) ?: return@collect
                            if (settledDest != currentDestination && currentDestination != WatchDogsDestination.PLAYER) {
                                bridgeViewModel.closeDetail()
                                if (settledDest != WatchDogsDestination.SEARCH) {
                                    isRecognitionMode = false
                                }
                                if (settledDest == WatchDogsDestination.SEARCH) {
                                    isSearchExpanded = true
                                } else if (settledDest == WatchDogsDestination.LIBRARY && searchQuery.isBlank()) {
                                    isSearchExpanded = false
                                }
                                navState = navState.navigateTo(settledDest, isDualPane = false)
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !hasVisibleDrawer && !showSystemOverlay && detailState.target == null,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            when (primaryTabs[page]) {
                                WatchDogsDestination.HUB -> hubPane()
                                WatchDogsDestination.DISCOVER -> discoverPane()
                                WatchDogsDestination.SEARCH -> searchPane()
                                WatchDogsDestination.LIBRARY -> libraryPane()
                                WatchDogsDestination.PLAYER -> playerPane()
                            }
                        }

                        if (detailState.target != null) {
                            DetailScreen(
                                state = detailState,
                                downloadedArchiveIds = downloadedArchiveIds,
                                activeTrackArchiveId = currentTrack?.archiveId,
                                breadcrumbBackLabel = when (destination) {
                                    WatchDogsDestination.DISCOVER -> "< DISCOVER"
                                    WatchDogsDestination.SEARCH -> "< SEARCH"
                                    else -> "< LIBRARY"
                                },
                                onBack = { bridgeViewModel.closeDetail() },
                                onPlayAll = { tracks -> playTrackList(tracks, 0) },
                                onPlayTrackAt = playTrackList,
                                onShuffleTracks = shuffleTrackList,
                                onOpenArtistName = { artistName -> bridgeViewModel.openArtistByName(artistName) },
                                onOpenAlbum = { album -> bridgeViewModel.openAlbumDetail(album) },
                                onDownloadAll = { tracks -> bridgeViewModel.downloadTracks(tracks) },
                                onRemoveDownloads = { tracks -> bridgeViewModel.removeTrackDownloads(tracks) },
                                onExportPlaylistM3u = { target ->
                                    pendingExportPlaylist = target
                                    exportM3uLauncher.launch("${target.name}.m3u8")
                                },
                                onDeletePlaylist = { target ->
                                    bridgeViewModel.deletePlaylist(target)
                                    bridgeViewModel.closeDetail()
                                },
                                onRescanFolder = { bridgeViewModel.rescanLocalLibrary() },
                                onToggleFavorite = { bridgeViewModel.toggleFavorite(it) },
                                onOpenTrackMenu = openTrackMenu,
                            )
                        }
                    }
                }

                when (overlayMode) {
                    WatchDogsOverlayMode.SETTINGS -> {
                        WatchDogsSettingsScreen(
                            localTrackCount = allSongs.count { it.isLocal },
                            togetherActive = isTogetherActive,
                            togetherPeerCount = togetherPeerCount,
                            onBack = { overlayMode = WatchDogsOverlayMode.NONE },
                            onNavigateRoute = { route ->
                                if (route == "settings/music_together") {
                                    returnToSettingsAfterTogether = true
                                    overlayMode = WatchDogsOverlayMode.TOGETHER
                                } else {
                                    navController.navigate(route) { launchSingleTop = true }
                                    showSystemOverlay = true
                                }
                            },
                            onOpenTogether = {
                                returnToSettingsAfterTogether = true
                                overlayMode = WatchDogsOverlayMode.TOGETHER
                            },
                            onOpenLocalScan = {
                                overlayMode = WatchDogsOverlayMode.NONE
                                libraryFilterChip = LibraryFilterChip.LOCAL
                                libraryVaultShortcut = null
                                navState = navState.navigateTo(WatchDogsDestination.LIBRARY, isDualPane)
                            },
                        )
                    }

                    WatchDogsOverlayMode.TOGETHER -> {
                        val elapsedFmt = if (durationMs > 0L) {
                            "${formatDuration(positionMs)} / ${formatDuration(durationMs)}"
                        } else {
                            null
                        }
                        WatchDogsMusicTogetherScreen(
                            fallbackTrackTitle = currentTrack?.title,
                            fallbackTrackArtist = currentTrack?.artist,
                            elapsedLabel = elapsedFmt,
                            onBack = {
                                overlayMode = if (returnToSettingsAfterTogether) {
                                    WatchDogsOverlayMode.SETTINGS
                                } else {
                                    WatchDogsOverlayMode.NONE
                                }
                                returnToSettingsAfterTogether = false
                            },
                            onOpenQueue = {
                                overlayMode = WatchDogsOverlayMode.NONE
                                drawerMode = ProfilerDrawerMode.QUEUE
                                navState = navState.navigateTo(WatchDogsDestination.PLAYER, isDualPane)
                            },
                            viewModel = togetherViewModel,
                        )
                    }

                    WatchDogsOverlayMode.NONE -> Unit
                }

                // Always keep NavHost composed so ArchiveTune routes (Settings, Album, Artist, Recognition) resolve immediately;
                // only show the overlay chrome when a non-idle route is active.
                Column(
                    modifier = if (showSystemOverlay) {
                        Modifier
                            .fillMaxSize()
                            .background(WatchDogsTokens.SlateCanvas)
                    } else {
                        Modifier.size(0.dp)
                    },
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CompositionLocalProvider(
                            LocalPlayerAwareWindowInsets provides WindowInsets(top = 44.dp, bottom = 16.dp),
                        ) {
                            systemOverlayContent()
                        }
                    }
                }

                if (aodModeEnabled) {
                    val lockscreenVisualizerFrame by visualizerFrameFlow.collectAsStateWithLifecycle()
                    var lockscreenSliderPos by remember { mutableStateOf<Long?>(null) }
                    val lockscreenMetadata =
                        mediaMetadata ?: MediaMetadata(
                            id = "",
                            title = context.getString(R.string.no_track_playing),
                            artists = emptyList(),
                            duration = 0,
                        )
                    Box(modifier = Modifier.fillMaxSize().zIndex(100f)) {
                        AodPlayerScreen(
                            mediaMetadata = lockscreenMetadata,
                            isPlaying = isPlaying,
                            position = positionMs,
                            duration = durationMs,
                            sliderPosition = lockscreenSliderPos,
                            canSkipPrevious = canSkipPrevious,
                            canSkipNext = canSkipNext,
                            thumbnailCornerRadius = 0f,
                            onPlayPause = { playerConnection?.player?.togglePlayPause() },
                            onSkipPrevious = { playerConnection?.seekToPrevious() },
                            onSkipNext = { playerConnection?.seekToNext() },
                            onSeek = { lockscreenSliderPos = it },
                            onSeekFinished = {
                                lockscreenSliderPos?.let { pos ->
                                    playerConnection?.player?.seekTo(pos)
                                    positionMs = pos
                                    lockscreenSliderPos = null
                                }
                            },
                            onExit = {
                                playerConnection?.aodModeEnabled?.value = false
                            },
                            lyricsText = currentLyricsEntity?.lyrics,
                            visualizerFrame = lockscreenVisualizerFrame,
                            isLiked = currentSong?.song?.liked == true,
                            onToggleLike = { playerConnection?.toggleLike() },
                        )
                    }
                }
            }
        }
    }
}
