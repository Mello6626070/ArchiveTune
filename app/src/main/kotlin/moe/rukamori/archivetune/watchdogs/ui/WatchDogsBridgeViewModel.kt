package moe.rukamori.archivetune.watchdogs.ui

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.constants.AlbumSortType
import moe.rukamori.archivetune.constants.PlaylistSortType
import moe.rukamori.archivetune.constants.SongSortType
import moe.rukamori.archivetune.db.MusicDatabase
import moe.rukamori.archivetune.db.entities.LyricsEntity
import moe.rukamori.archivetune.db.entities.PlaylistEntity
import moe.rukamori.archivetune.db.entities.PlaylistSongMap
import moe.rukamori.archivetune.db.entities.SearchHistory
import moe.rukamori.archivetune.equalizer.ApplyEqualizerPresetUseCase
import moe.rukamori.archivetune.equalizer.EqualizerConfiguration
import moe.rukamori.archivetune.equalizer.ObserveEqualizerUseCase
import moe.rukamori.archivetune.equalizer.UpdateEqualizerUseCase
import moe.rukamori.archivetune.home.LoadPersonalizedQuickPicksUseCase
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_PODCAST
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import moe.rukamori.archivetune.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.pages.ChartsPage
import moe.rukamori.archivetune.innertube.pages.MoodAndGenres
import moe.rukamori.archivetune.localmedia.LocalSongScanConfig
import moe.rukamori.archivetune.localmedia.ScanLocalMusicUseCase
import moe.rukamori.archivetune.lyrics.LyricsEntry
import moe.rukamori.archivetune.lyrics.LyricsHelper
import moe.rukamori.archivetune.lyrics.LyricsLineAlignment
import moe.rukamori.archivetune.lyrics.LyricsSourceFormat
import moe.rukamori.archivetune.lyrics.LyricsSyncType
import moe.rukamori.archivetune.lyrics.LyricsUtils
import moe.rukamori.archivetune.lyrics.PreparedLyrics
import moe.rukamori.archivetune.lyrics.WordTimestamp
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.models.toMediaMetadata
import moe.rukamori.archivetune.musicrecognition.MusicRecognitionException
import moe.rukamori.archivetune.musicrecognition.MusicRecognitionFailure
import moe.rukamori.archivetune.musicrecognition.ObserveRecognitionHistoryUseCase
import moe.rukamori.archivetune.musicrecognition.RecognitionPhase
import moe.rukamori.archivetune.musicrecognition.RecognizeMusicUseCase
import moe.rukamori.archivetune.playback.DownloadUtil
import moe.rukamori.archivetune.playback.ExoDownloadService
import moe.rukamori.archivetune.search.LoadSearchDiscoveryUseCase
import moe.rukamori.archivetune.search.SearchDiscoveryUiModel
import moe.rukamori.archivetune.utils.reportException
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.ArchiveTuneTrackMapper
import moe.rukamori.archivetune.watchdogs.data.ArtistParser
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.EqualizerUiState
import moe.rukamori.archivetune.watchdogs.data.FolderSummary
import moe.rukamori.archivetune.watchdogs.data.LrcParser
import moe.rukamori.archivetune.watchdogs.data.LyricLine
import moe.rukamori.archivetune.watchdogs.data.LyricWord
import moe.rukamori.archivetune.watchdogs.data.M3uManager
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.PodcastSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.screens.AudioRecognitionPhase
import moe.rukamori.archivetune.watchdogs.ui.screens.AudioRecognitionUiState
import moe.rukamori.archivetune.watchdogs.ui.screens.DetailScreenState
import moe.rukamori.archivetune.watchdogs.ui.screens.DetailTarget
import moe.rukamori.archivetune.watchdogs.ui.screens.SearchBucketData
import moe.rukamori.archivetune.watchdogs.ui.screens.SearchResultCategory
import moe.rukamori.archivetune.watchdogs.ui.screens.SearchScope
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject

data class WatchDogsSearchDiscoveryState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val moodAndGenres: List<MoodAndGenres.Item> = emptyList(),
    val suggestedSongs: List<TrackEntity> = emptyList(),
    val suggestedArtists: List<ArtistSummary> = emptyList(),
    val trendingAlbums: List<AlbumSummary> = emptyList(),
) {
    val hasContent: Boolean
        get() = moodAndGenres.isNotEmpty() ||
            suggestedSongs.isNotEmpty() ||
            suggestedArtists.isNotEmpty() ||
            trendingAlbums.isNotEmpty()
}

fun splitChartsPageTracks(page: ChartsPage?): Pair<List<TrackEntity>, List<TrackEntity>> {
    if (page == null) return emptyList<TrackEntity>() to emptyList()
    val chartTracks = mutableListOf<TrackEntity>()
    val chartVideos = mutableListOf<TrackEntity>()
    page.sections.forEach { section ->
        val mapped = section.items.filterIsInstance<SongItem>().map(ArchiveTuneTrackMapper::fromSongItem)
        if (section.title == "Top music videos") {
            chartVideos += mapped
        } else {
            chartTracks += mapped
        }
    }
    return chartTracks.distinctBy { it.archiveId } to chartVideos.distinctBy { it.archiveId }
}

fun mergeQuerySuggestions(
    query: String,
    historyQueries: List<String>,
    remoteSuggestions: List<String>,
    maxCount: Int = 8,
): List<String> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isBlank() || maxCount <= 0) return emptyList()

    val seen = hashSetOf<String>()
    val merged = mutableListOf<String>()

    fun addCandidate(candidate: String) {
        val clean = candidate.trim()
        if (clean.isEmpty() || clean.equals(trimmedQuery, ignoreCase = true)) return
        if (seen.add(clean.lowercase())) {
            merged += clean
        }
    }

    historyQueries
        .filter { it.contains(trimmedQuery, ignoreCase = true) }
        .forEach(::addCandidate)
    remoteSuggestions.forEach(::addCandidate)

    return merged.take(maxCount)
}

fun mapSearchDiscoveryUiModel(model: SearchDiscoveryUiModel): WatchDogsSearchDiscoveryState =
    WatchDogsSearchDiscoveryState(
        isLoading = false,
        errorMessage = null,
        moodAndGenres = model.moodAndGenres,
        suggestedSongs = model.suggestedSongs.map(ArchiveTuneTrackMapper::fromSongItem),
        suggestedArtists = model.suggestedArtists.map(ArchiveTuneTrackMapper::fromArtistItem),
        trendingAlbums = model.trendingAlbums.map(ArchiveTuneTrackMapper::fromAlbumItem),
    )

fun buildForYouFeedTracks(
    forgottenFavorites: List<TrackEntity>,
    ytFeedTracks: List<TrackEntity>,
    mostPlayedSongs: List<TrackEntity>,
    allSongs: List<TrackEntity>,
): List<TrackEntity> =
    (forgottenFavorites + ytFeedTracks + mostPlayedSongs + allSongs)
        .distinctBy { it.archiveId }

@HiltViewModel
class WatchDogsBridgeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val downloadUtil: DownloadUtil,
    private val scanLocalMusic: ScanLocalMusicUseCase,
    observeEqualizer: ObserveEqualizerUseCase,
    private val updateEqualizer: UpdateEqualizerUseCase,
    private val applyPreset: ApplyEqualizerPresetUseCase,
    private val lyricsHelper: LyricsHelper,
    private val recognizeMusic: RecognizeMusicUseCase,
    observeRecognitionHistory: ObserveRecognitionHistoryUseCase,
    private val loadPersonalizedQuickPicks: LoadPersonalizedQuickPicksUseCase,
    private val loadSearchDiscoveryUseCase: LoadSearchDiscoveryUseCase,
) : ViewModel() {

    private val folderLookup = MutableStateFlow<Map<String, Pair<String, String>>>(emptyMap())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _ytFeedTracks = MutableStateFlow<List<TrackEntity>>(emptyList())
    val ytFeedTracks: StateFlow<List<TrackEntity>> = _ytFeedTracks.asStateFlow()

    private val _ytFeedAlbums = MutableStateFlow<List<AlbumSummary>>(emptyList())
    val ytFeedAlbums: StateFlow<List<AlbumSummary>> = _ytFeedAlbums.asStateFlow()

    private val _ytFeedPlaylists = MutableStateFlow<List<PlaylistSummary>>(emptyList())
    val ytFeedPlaylists: StateFlow<List<PlaylistSummary>> = _ytFeedPlaylists.asStateFlow()

    private val _quickPickTracks = MutableStateFlow<List<TrackEntity>>(emptyList())
    val quickPickTracks: StateFlow<List<TrackEntity>> = _quickPickTracks.asStateFlow()

    private val _chartTracks = MutableStateFlow<List<TrackEntity>>(emptyList())
    val chartTracks: StateFlow<List<TrackEntity>> = _chartTracks.asStateFlow()

    private val _chartVideoTracks = MutableStateFlow<List<TrackEntity>>(emptyList())
    val chartVideoTracks: StateFlow<List<TrackEntity>> = _chartVideoTracks.asStateFlow()

    private val _newReleaseAlbums = MutableStateFlow<List<AlbumSummary>>(emptyList())
    val newReleaseAlbums: StateFlow<List<AlbumSummary>> = _newReleaseAlbums.asStateFlow()

    private val _isDiscoverLoading = MutableStateFlow(false)
    val isDiscoverLoading: StateFlow<Boolean> = _isDiscoverLoading.asStateFlow()

    private val _discoverError = MutableStateFlow<String?>(null)
    val discoverError: StateFlow<String?> = _discoverError.asStateFlow()

    private val _searchDiscoveryState = MutableStateFlow(WatchDogsSearchDiscoveryState())
    val searchDiscoveryState: StateFlow<WatchDogsSearchDiscoveryState> = _searchDiscoveryState.asStateFlow()

    private val _querySuggestions = MutableStateFlow<List<String>>(emptyList())
    val querySuggestions: StateFlow<List<String>> = _querySuggestions.asStateFlow()

    private val _onlineSearchBucket = MutableStateFlow(SearchBucketData())
    val onlineSearchBucket: StateFlow<SearchBucketData> = _onlineSearchBucket.asStateFlow()

    val onlineSearchTracks: StateFlow<List<TrackEntity>> = _onlineSearchBucket
        .map { it.songs }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _recognitionPhase = MutableStateFlow(AudioRecognitionPhase.IDLE)
    private val _recognitionStatus = MutableStateFlow("Matching live audio via ShazamKit + YouTube")
    private val _recognitionMatch = MutableStateFlow<Triple<String, String, String?>?>(null)
    private val _recognitionQuery = MutableStateFlow<String?>(null)
    private val recognitionHistory = observeRecognitionHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recognitionUiState: StateFlow<AudioRecognitionUiState> = combine(
        _recognitionPhase,
        _recognitionStatus,
        _recognitionMatch,
        _recognitionQuery,
        recognitionHistory,
    ) { phase, status, match, recQuery, history ->
        val latest = history.firstOrNull()
        AudioRecognitionUiState(
            phase = phase,
            matchedTitle = match?.first,
            matchedArtist = match?.second,
            matchedArtworkUrl = match?.third,
            searchQuery = recQuery,
            statusMessage = status,
            lastMatchedLabel = latest?.let { "${it.title} - ${it.artist}" },
            lastMatchedSearchQuery = latest?.searchQuery,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudioRecognitionUiState())

    private val _detailState = MutableStateFlow(DetailScreenState())
    val detailState: StateFlow<DetailScreenState> = _detailState.asStateFlow()

    val searchHistory: StateFlow<List<String>> = database.searchHistory("")
        .map { list -> list.map { it.query }.distinct().take(15) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val eqConfig = observeEqualizer()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val eqState: StateFlow<EqualizerUiState> = eqConfig
        .map { config ->
            if (config == null) EqualizerUiState(isSupported = false)
            else ArchiveTuneTrackMapper.toEqualizerUiState(config)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EqualizerUiState())

    val allSongs: StateFlow<List<TrackEntity>> = combine(
        database.songs(SongSortType.NAME, descending = false),
        database.localSongs(),
        folderLookup,
    ) { librarySongs, localSongs, foldersByUri ->
        val merged = linkedMapOf<String, TrackEntity>()
        (localSongs + librarySongs).forEach { song ->
            merged.putIfAbsent(
                song.id,
                ArchiveTuneTrackMapper.fromSong(song, foldersByUri[song.id]),
            )
        }
        merged.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedSongs: StateFlow<List<TrackEntity>> = combine(
        database.likedSongs(SongSortType.CREATE_DATE, descending = true),
        folderLookup,
    ) { songs, foldersByUri ->
        songs.map { ArchiveTuneTrackMapper.fromSong(it, foldersByUri[it.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playHistorySongs: StateFlow<List<TrackEntity>> = combine(
        database.recentSongs(limit = 100),
        folderLookup,
    ) { songs, foldersByUri ->
        songs.map { ArchiveTuneTrackMapper.fromSong(it, foldersByUri[it.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mostPlayedSongs: StateFlow<List<TrackEntity>> = combine(
        database.mostPlayedSongs(fromTimeStamp = 0L, limit = 100),
        folderLookup,
    ) { songs, foldersByUri ->
        songs.map { ArchiveTuneTrackMapper.fromSong(it, foldersByUri[it.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val podcasts: StateFlow<List<PodcastSummary>> = database.podcasts()
        .map { list -> list.map(ArchiveTuneTrackMapper::fromPodcast) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val downloadedSongs: StateFlow<List<TrackEntity>> = combine(
        database.allSongs(),
        downloadUtil.downloads,
        folderLookup,
    ) { songs, downloadsMap, foldersByUri ->
        songs.filter { song ->
            val dl = downloadsMap[song.id]
            dl?.state == Download.STATE_COMPLETED
        }.map { song ->
            ArchiveTuneTrackMapper.fromSong(song, foldersByUri[song.id])
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = database.albums(AlbumSortType.NAME, descending = false)
        .map { list -> list.map(ArchiveTuneTrackMapper::fromAlbum) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<ArtistSummary>> = allSongs.map { tracks ->
        val counts = mutableMapOf<String, Int>()
        val thumbByArtist = mutableMapOf<String, String?>()
        val albumIdByArtist = mutableMapOf<String, Long?>()
        val artistIdByName = mutableMapOf<String, String>()
        for (track in tracks) {
            track.sourceSong?.artists?.forEach { dbArtist ->
                artistIdByName.putIfAbsent(dbArtist.name.lowercase(), dbArtist.id)
                if (!dbArtist.thumbnailUrl.isNullOrBlank()) {
                    thumbByArtist.putIfAbsent(dbArtist.name, dbArtist.thumbnailUrl)
                }
            }
            for (artist in ArtistParser.parse(track.artist)) {
                counts[artist] = (counts[artist] ?: 0) + 1
                if (!thumbByArtist.containsKey(artist) && !track.thumbnailUrl.isNullOrBlank()) {
                    thumbByArtist[artist] = track.thumbnailUrl
                }
                if (!albumIdByArtist.containsKey(artist) && track.albumId != 0L) {
                    albumIdByArtist[artist] = track.albumId
                }
            }
        }
        counts.entries
            .map { (name, count) ->
                ArtistSummary(
                    artist = name,
                    trackCount = count,
                    fallbackAlbumId = albumIdByArtist[name],
                    archiveId = artistIdByName[name.lowercase()] ?: name,
                    thumbnailUrl = thumbByArtist[name],
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<FolderSummary>> = allSongs.map { tracks ->
        tracks.filter { it.isLocal }
            .groupBy { it.folderPath to it.folderName }
            .map { (key, list) ->
                FolderSummary(
                    folderPath = key.first,
                    folderName = key.second,
                    trackCount = list.size,
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.folderName })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = database.playlists(PlaylistSortType.CREATE_DATE, descending = true)
        .map { list -> list.map(ArchiveTuneTrackMapper::fromPlaylist) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val forgottenFavoritesTracks: Flow<List<TrackEntity>> = combine(
        database.forgottenFavorites(),
        folderLookup,
    ) { songs, foldersByUri ->
        songs.map { ArchiveTuneTrackMapper.fromSong(it, foldersByUri[it.id]) }
    }

    val forYouTracks: StateFlow<List<TrackEntity>> = combine(
        forgottenFavoritesTracks,
        ytFeedTracks,
        mostPlayedSongs,
        allSongs,
    ) { forgotten, ytFeed, mostPlayed, localAll ->
        buildForYouFeedTracks(
            forgottenFavorites = forgotten,
            ytFeedTracks = ytFeed,
            mostPlayedSongs = mostPlayed,
            allSongs = localAll,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var scanJob: Job? = null
    private var searchJob: Job? = null
    private var suggestionJob: Job? = null
    private var discoverJob: Job? = null
    private var searchDiscoveryJob: Job? = null
    private var recognitionJob: Job? = null
    private var detailJob: Job? = null
    private var feedLoaded = false
    private var discoverLoaded = false
    private var searchDiscoveryLoaded = false

    init {
        refreshFolderIndex()
    }

    fun rescanLocalLibrary() {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _isScanning.value = true
            try {
                scanLocalMusic(LocalSongScanConfig())
                refreshFolderIndex()
            } catch (e: Exception) {
                reportException(e)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun loadYtHomeFeed(force: Boolean = false) {
        if (feedLoaded && !force) return
        feedLoaded = true
        viewModelScope.launch(Dispatchers.IO) {
            fetchYtHomeFeed()
        }
    }

    fun loadDiscoverFeeds(force: Boolean = false) {
        if (discoverJob?.isActive == true && !force) return
        if (discoverLoaded && !force) return
        discoverJob?.cancel()
        discoverLoaded = true
        discoverJob = viewModelScope.launch(Dispatchers.IO) {
            _isDiscoverLoading.value = true
            _discoverError.value = null
            try {
                var anyRemoteSuccess = false
                supervisorScope {
                    val homeDeferred = async { fetchYtHomeFeed() }
                    val quickPicksDeferred = async {
                        val excluded = _quickPickTracks.value.mapTo(mutableSetOf(), TrackEntity::archiveId)
                        loadPersonalizedQuickPicks(excluded)
                    }
                    val chartsDeferred = async { YouTube.getChartsPage() }
                    val exploreDeferred = async { YouTube.explore() }

                    val homeSuccess = homeDeferred.await()
                    if (homeSuccess) anyRemoteSuccess = true

                    val picksResult = quickPicksDeferred.await()
                    val personalizedTracks = picksResult.getOrNull()
                        .orEmpty()
                        .map(ArchiveTuneTrackMapper::fromSongItem)
                    if (picksResult.isSuccess && personalizedTracks.isNotEmpty()) {
                        anyRemoteSuccess = true
                        _quickPickTracks.value = personalizedTracks
                    } else if (_ytFeedTracks.value.isNotEmpty()) {
                        _quickPickTracks.value = _ytFeedTracks.value
                    } else {
                        val dbQuickPicks = runCatching {
                            val foldersByUri = folderLookup.value
                            database.quickPicks().first().map { song ->
                                ArchiveTuneTrackMapper.fromSong(song, foldersByUri[song.id])
                            }
                        }.getOrDefault(emptyList())
                        _quickPickTracks.value = dbQuickPicks.ifEmpty { allSongs.value }
                    }

                    chartsDeferred.await().onSuccess { page ->
                        anyRemoteSuccess = true
                        val (tracks, videos) = splitChartsPageTracks(page)
                        _chartTracks.value = tracks.ifEmpty { mostPlayedSongs.value }
                        _chartVideoTracks.value = videos
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        reportException(err)
                        if (_chartTracks.value.isEmpty()) {
                            _chartTracks.value = mostPlayedSongs.value
                        }
                    }

                    exploreDeferred.await().onSuccess { page ->
                        anyRemoteSuccess = true
                        _newReleaseAlbums.value = page.newReleaseAlbums
                            .distinctBy { it.id }
                            .map(ArchiveTuneTrackMapper::fromAlbumItem)
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        reportException(err)
                    }
                }

                if (!anyRemoteSuccess &&
                    _quickPickTracks.value.isEmpty() &&
                    _chartTracks.value.isEmpty() &&
                    _newReleaseAlbums.value.isEmpty()
                ) {
                    discoverLoaded = false
                    _discoverError.value = "Unable to sync audio feeds"
                }
            } catch (e: CancellationException) {
                discoverLoaded = false
                throw e
            } catch (e: Exception) {
                discoverLoaded = false
                reportException(e)
                _discoverError.value = "Unable to sync audio feeds"
            } finally {
                _isDiscoverLoading.value = false
            }
        }
    }

    fun loadSearchDiscovery(force: Boolean = false) {
        if (searchDiscoveryJob?.isActive == true && !force) return
        if (searchDiscoveryLoaded && !force && _searchDiscoveryState.value.hasContent) return
        searchDiscoveryJob?.cancel()
        searchDiscoveryLoaded = true
        searchDiscoveryJob = viewModelScope.launch(Dispatchers.IO) {
            _searchDiscoveryState.value = _searchDiscoveryState.value.copy(
                isLoading = true,
                errorMessage = null,
            )
            try {
                loadSearchDiscoveryUseCase().onSuccess { model ->
                    val mapped = mapSearchDiscoveryUiModel(model)
                    _searchDiscoveryState.value = mapped
                    if (!mapped.hasContent) {
                        searchDiscoveryLoaded = false
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    searchDiscoveryLoaded = false
                    reportException(err)
                    _searchDiscoveryState.value = _searchDiscoveryState.value.copy(
                        isLoading = false,
                        errorMessage = "Unable to load Explore & Suggestions",
                    )
                }
            } catch (e: CancellationException) {
                searchDiscoveryLoaded = false
                throw e
            } catch (e: Exception) {
                searchDiscoveryLoaded = false
                reportException(e)
                _searchDiscoveryState.value = _searchDiscoveryState.value.copy(
                    isLoading = false,
                    errorMessage = "Unable to load Explore & Suggestions",
                )
            }
        }
    }

    fun updateQuerySuggestions(
        query: String,
        scope: SearchScope,
    ) {
        suggestionJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _querySuggestions.value = emptyList()
            return
        }

        val localHistory = if (scope == SearchScope.YOUTUBE) emptyList() else searchHistory.value
        _querySuggestions.value = mergeQuerySuggestions(
            query = trimmed,
            historyQueries = localHistory,
            remoteSuggestions = emptyList(),
        )

        if (scope == SearchScope.LOCAL) return

        suggestionJob = viewModelScope.launch(Dispatchers.IO) {
            delay(200L)
            YouTube.searchSuggestions(trimmed).onSuccess { result ->
                _querySuggestions.value = mergeQuerySuggestions(
                    query = trimmed,
                    historyQueries = localHistory,
                    remoteSuggestions = result.queries,
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }
        }
    }

    private suspend fun fetchYtHomeFeed(): Boolean =
        YouTube.home().fold(
            onSuccess = { page ->
                val tracks = mutableListOf<TrackEntity>()
                val albumSummaries = mutableListOf<AlbumSummary>()
                val playlistSummaries = mutableListOf<PlaylistSummary>()
                page.sections.forEach { section ->
                    section.items.forEach { item ->
                        when (item) {
                            is SongItem -> tracks += ArchiveTuneTrackMapper.fromSongItem(item)
                            is AlbumItem -> albumSummaries += ArchiveTuneTrackMapper.fromAlbumItem(item)
                            is PlaylistItem -> playlistSummaries += ArchiveTuneTrackMapper.fromPlaylistItem(item)
                            else -> Unit
                        }
                    }
                }
                _ytFeedTracks.value = tracks.distinctBy { it.archiveId }
                _ytFeedAlbums.value = albumSummaries.distinctBy { it.archiveId }
                _ytFeedPlaylists.value = playlistSummaries.distinctBy { it.archiveId }
                true
            },
            onFailure = { err ->
                if (err is CancellationException) throw err
                reportException(err)
                false
            },
        )

    fun searchOnline(
        query: String,
        category: SearchResultCategory = SearchResultCategory.ALL,
    ) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (trimmed.isBlank()) {
            _onlineSearchBucket.value = SearchBucketData()
            _isSearchingOnline.value = false
            return
        }
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            _isSearchingOnline.value = true
            try {
                when (category) {
                    SearchResultCategory.ALL -> {
                        val summaryDeferred = async { YouTube.searchSummary(trimmed) }
                        val songDeferred = async { YouTube.search(trimmed, FILTER_SONG) }
                        val albumDeferred = async { YouTube.search(trimmed, FILTER_ALBUM) }
                        val artistDeferred = async { YouTube.search(trimmed, FILTER_ARTIST) }

                        val songs = mutableListOf<TrackEntity>()
                        val videos = mutableListOf<TrackEntity>()
                        val albums = mutableListOf<AlbumSummary>()
                        val artists = mutableListOf<ArtistSummary>()
                        val playlists = mutableListOf<PlaylistSummary>()
                        val podcasts = mutableListOf<PodcastSummary>()

                        summaryDeferred.await().onSuccess { page ->
                            page.summaries.forEach { summary ->
                                summary.items.forEach { item ->
                                    when (item) {
                                        is SongItem -> songs += ArchiveTuneTrackMapper.fromSongItem(item)
                                        is AlbumItem -> albums += ArchiveTuneTrackMapper.fromAlbumItem(item)
                                        is ArtistItem -> artists += ArchiveTuneTrackMapper.fromArtistItem(item)
                                        is PlaylistItem -> playlists += ArchiveTuneTrackMapper.fromPlaylistItem(item)
                                        is PodcastItem -> podcasts += ArchiveTuneTrackMapper.fromPodcastItem(item)
                                        else -> Unit
                                    }
                                }
                            }
                        }

                        songDeferred.await().onSuccess { res ->
                            res.items.filterIsInstance<SongItem>().forEach { songs += ArchiveTuneTrackMapper.fromSongItem(it) }
                        }
                        albumDeferred.await().onSuccess { res ->
                            res.items.filterIsInstance<AlbumItem>().forEach { albums += ArchiveTuneTrackMapper.fromAlbumItem(it) }
                        }
                        artistDeferred.await().onSuccess { res ->
                            res.items.filterIsInstance<ArtistItem>().forEach { artists += ArchiveTuneTrackMapper.fromArtistItem(it) }
                        }

                        _onlineSearchBucket.value = SearchBucketData(
                            songs = songs.distinctBy { it.archiveId },
                            videos = videos.distinctBy { it.archiveId },
                            albums = albums.distinctBy { it.archiveId },
                            artists = artists.distinctBy { it.archiveId },
                            playlists = playlists.distinctBy { it.archiveId },
                            podcasts = podcasts.distinctBy { it.browseId },
                        )
                    }

                    SearchResultCategory.SONGS -> {
                        YouTube.search(trimmed, FILTER_SONG).onSuccess { res ->
                            _onlineSearchBucket.value = _onlineSearchBucket.value.copy(
                                songs = res.items.filterIsInstance<SongItem>()
                                    .distinctBy { it.id }
                                    .map(ArchiveTuneTrackMapper::fromSongItem),
                            )
                        }.onFailure { reportException(it) }
                    }

                    SearchResultCategory.ALBUMS -> {
                        YouTube.search(trimmed, FILTER_ALBUM).onSuccess { res ->
                            _onlineSearchBucket.value = _onlineSearchBucket.value.copy(
                                albums = res.items.filterIsInstance<AlbumItem>()
                                    .distinctBy { it.id }
                                    .map(ArchiveTuneTrackMapper::fromAlbumItem),
                            )
                        }.onFailure { reportException(it) }
                    }

                    SearchResultCategory.ARTISTS -> {
                        YouTube.search(trimmed, FILTER_ARTIST).onSuccess { res ->
                            _onlineSearchBucket.value = _onlineSearchBucket.value.copy(
                                artists = res.items.filterIsInstance<ArtistItem>()
                                    .distinctBy { it.id }
                                    .map(ArchiveTuneTrackMapper::fromArtistItem),
                            )
                        }.onFailure { reportException(it) }
                    }

                    SearchResultCategory.VIDEOS -> {
                        YouTube.search(trimmed, FILTER_VIDEO).onSuccess { res ->
                            _onlineSearchBucket.value = _onlineSearchBucket.value.copy(
                                videos = res.items.filterIsInstance<SongItem>()
                                    .distinctBy { it.id }
                                    .map(ArchiveTuneTrackMapper::fromSongItem),
                            )
                        }.onFailure { reportException(it) }
                    }

                    SearchResultCategory.PLAYLISTS -> {
                        val community = async { YouTube.search(trimmed, FILTER_COMMUNITY_PLAYLIST) }
                        val featured = async { YouTube.search(trimmed, FILTER_FEATURED_PLAYLIST) }
                        val merged = buildList {
                            community.await().onSuccess { addAll(it.items.filterIsInstance<PlaylistItem>()) }
                            featured.await().onSuccess { addAll(it.items.filterIsInstance<PlaylistItem>()) }
                        }.distinctBy { it.id }.map(ArchiveTuneTrackMapper::fromPlaylistItem)
                        _onlineSearchBucket.value = _onlineSearchBucket.value.copy(playlists = merged)
                    }

                    SearchResultCategory.PODCASTS -> {
                        YouTube.search(trimmed, FILTER_PODCAST).onSuccess { res ->
                            _onlineSearchBucket.value = _onlineSearchBucket.value.copy(
                                podcasts = res.items.filterIsInstance<PodcastItem>()
                                    .distinctBy { it.browseId }
                                    .map(ArchiveTuneTrackMapper::fromPodcastItem),
                            )
                        }.onFailure { reportException(it) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
            } finally {
                _isSearchingOnline.value = false
            }
        }
    }

    fun addSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                database.query {
                    insert(SearchHistory(query = clean))
                }
            }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                database.query {
                    clearSearchHistory()
                }
            }
        }
    }

    fun startAudioRecognition() {
        if (recognitionJob?.isActive == true) return
        recognitionJob = viewModelScope.launch {
            _recognitionMatch.value = null
            _recognitionQuery.value = null
            _recognitionPhase.value = AudioRecognitionPhase.LISTENING
            _recognitionStatus.value = "Listening to ambient or playing audio..."
            val result = recognizeMusic { phase ->
                when (phase) {
                    RecognitionPhase.Listening -> {
                        _recognitionPhase.value = AudioRecognitionPhase.LISTENING
                        _recognitionStatus.value = "Capturing acoustic fingerprint..."
                    }
                    RecognitionPhase.Processing -> {
                        _recognitionPhase.value = AudioRecognitionPhase.PROCESSING
                        _recognitionStatus.value = "Matching live audio via ShazamKit + YouTube"
                    }
                }
            }
            result.onSuccess { track ->
                _recognitionPhase.value = AudioRecognitionPhase.MATCHED
                _recognitionMatch.value = Triple(track.title, track.artist, track.coverArtHqUrl ?: track.coverArtUrl)
                _recognitionQuery.value = track.searchQuery
                _recognitionStatus.value = "Matched: ${track.title} by ${track.artist}"
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _recognitionPhase.value = AudioRecognitionPhase.ERROR
                val failure = (err as? MusicRecognitionException)?.failure
                _recognitionStatus.value = when (failure) {
                    MusicRecognitionFailure.NoMatch -> "No track match found nearby. Tap diamond to retry."
                    MusicRecognitionFailure.RecordingFailed -> "Microphone capture failed. Check audio permissions."
                    MusicRecognitionFailure.SignatureFailed -> "Unable to build acoustic signature."
                    else -> "Recognition request failed. Check network and retry."
                }
            }
        }
    }

    fun cancelAudioRecognition() {
        recognitionJob?.cancel()
        recognitionJob = null
        _recognitionPhase.value = AudioRecognitionPhase.IDLE
        _recognitionStatus.value = "Matching live audio via ShazamKit + YouTube"
    }

    fun onAudioPermissionDenied(permanentlyDenied: Boolean) {
        _recognitionPhase.value = AudioRecognitionPhase.ERROR
        _recognitionStatus.value = if (permanentlyDenied) {
            "Microphone permission denied in settings."
        } else {
            "Microphone permission required for Audio ID."
        }
    }

    fun openAlbumById(albumId: String) {
        val matched = (albums.value + _ytFeedAlbums.value).firstOrNull { it.archiveId == albumId }
        val summary = matched ?: AlbumSummary(
            albumId = ArchiveTuneTrackMapper.stableLongId(albumId),
            album = "Album",
            artist = "",
            trackCount = 0,
            archiveId = albumId,
        )
        openAlbumDetail(summary)
    }

    fun openAlbumDetail(album: AlbumSummary) {
        detailJob?.cancel()
        _detailState.value = DetailScreenState(
            target = DetailTarget.Album(album),
            title = album.album,
            subtitle = album.artist,
            kindLabel = "Album",
            artworkUrl = album.thumbnailUrl,
            fallbackAlbumId = album.albumId,
            metaLeftLabel = album.year?.toString() ?: "ALBUM",
            isLoading = true,
        )
        detailJob = viewModelScope.launch(Dispatchers.IO) {
            val dbAlbum = album.sourceAlbum ?: runCatching { database.album(album.archiveId).first() }.getOrNull()
            val baseAlbum = if (dbAlbum != null && album.sourceAlbum == null) {
                ArchiveTuneTrackMapper.fromAlbum(dbAlbum).also { mapped ->
                    _detailState.value = _detailState.value.copy(
                        target = DetailTarget.Album(mapped),
                        title = mapped.album,
                        subtitle = mapped.artist,
                        artworkUrl = _detailState.value.artworkUrl ?: mapped.thumbnailUrl,
                        metaLeftLabel = mapped.year?.toString() ?: _detailState.value.metaLeftLabel,
                    )
                }
            } else {
                album
            }

            val foldersByUri = folderLookup.value
            val localTracks = runCatching {
                database.albumSongs(baseAlbum.archiveId).first().map {
                    ArchiveTuneTrackMapper.fromSong(it, foldersByUri[it.id])
                }
            }.getOrDefault(emptyList())

            val isLocalAlbum = baseAlbum.sourceAlbum?.album?.isLocal == true || baseAlbum.archiveId.startsWith("LA")
            if (localTracks.isNotEmpty()) {
                val firstTrackThumb = localTracks.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
                _detailState.value = _detailState.value.copy(
                    tracks = localTracks,
                    artworkUrl = _detailState.value.artworkUrl ?: firstTrackThumb,
                    isLoading = !isLocalAlbum,
                )
            }

            if (isLocalAlbum) {
                _detailState.value = _detailState.value.copy(isLoading = false)
                return@launch
            }

            val browseId = baseAlbum.sourceAlbumItem?.browseId ?: baseAlbum.archiveId
            if (browseId.isNotBlank()) {
                YouTube.album(browseId).onSuccess { page ->
                    val fetched = page.songs.map { ArchiveTuneTrackMapper.fromSongItem(it) }
                    val resolvedTracks = fetched.ifEmpty { localTracks }
                    val resolvedTitle = page.album.title.ifBlank { baseAlbum.album }
                    val resolvedArtist = page.album.artists
                        ?.joinToString(", ") { it.name }
                        ?.ifBlank { baseAlbum.artist }
                        ?: baseAlbum.artist
                    val updatedAlbum = baseAlbum.copy(
                        album = resolvedTitle,
                        artist = resolvedArtist,
                        year = page.album.year ?: baseAlbum.year,
                        thumbnailUrl = page.album.thumbnail.ifBlank { baseAlbum.thumbnailUrl },
                        trackCount = resolvedTracks.size,
                    )
                    _detailState.value = _detailState.value.copy(
                        target = DetailTarget.Album(updatedAlbum),
                        title = resolvedTitle,
                        subtitle = resolvedArtist,
                        artworkUrl = updatedAlbum.thumbnailUrl,
                        metaLeftLabel = updatedAlbum.year?.toString() ?: "ALBUM",
                        tracks = resolvedTracks,
                        isLoading = false,
                        errorMessage = null,
                    )
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _detailState.value = _detailState.value.copy(
                        isLoading = false,
                        errorMessage = if (localTracks.isEmpty()) "Unable to load album details" else null,
                    )
                }
            } else {
                _detailState.value = _detailState.value.copy(isLoading = false)
            }
        }
    }

    fun openArtistById(artistId: String) {
        val matched = artists.value.firstOrNull {
            it.archiveId.equals(artistId, ignoreCase = true) || it.artist.equals(artistId, ignoreCase = true)
        }
        val summary = matched ?: ArtistSummary(
            artist = artistId,
            trackCount = 0,
            archiveId = artistId,
        )
        openArtistDetail(summary)
    }

    fun openArtistByName(name: String) {
        val clean = name.trim()
        val matched = artists.value.firstOrNull { it.artist.equals(clean, ignoreCase = true) }
            ?: ArtistSummary(artist = clean, trackCount = 0, archiveId = clean)
        openArtistDetail(matched)
    }

    fun openArtistDetail(artist: ArtistSummary) {
        detailJob?.cancel()
        _detailState.value = DetailScreenState(
            target = DetailTarget.Artist(artist),
            title = artist.artist,
            subtitle = artist.subscriberCountText ?: "Artist",
            kindLabel = "Artist",
            artworkUrl = artist.thumbnailUrl,
            fallbackAlbumId = artist.fallbackAlbumId,
            metaLeftLabel = artist.subscriberCountText ?: "ARTIST",
            isLoading = true,
        )
        detailJob = viewModelScope.launch(Dispatchers.IO) {
            val dbArtist = artist.sourceArtist ?: runCatching { database.artist(artist.archiveId).first() }.getOrNull()
            val resolvedName = dbArtist?.title?.takeIf { it.isNotBlank() } ?: artist.artist
            if (dbArtist != null) {
                _detailState.value = _detailState.value.copy(
                    title = resolvedName,
                    artworkUrl = _detailState.value.artworkUrl ?: dbArtist.thumbnailUrl,
                )
            }
            val localMatches = allSongs.value.filter { track ->
                ArtistParser.parse(track.artist).any { it.equals(resolvedName, ignoreCase = true) }
            }
            val localArtistAlbums = albums.value.filter { alb ->
                ArtistParser.parse(alb.artist).any { it.equals(resolvedName, ignoreCase = true) }
            }
            if (localMatches.isNotEmpty() || localArtistAlbums.isNotEmpty()) {
                _detailState.value = _detailState.value.copy(
                    tracks = localMatches,
                    artistAlbums = localArtistAlbums,
                )
            }

            val browseId = artist.sourceArtistItem?.id
                ?: dbArtist?.id?.takeIf { it.startsWith("UC") || it.startsWith("FEmusic") }
                ?: artist.archiveId.takeIf { it.startsWith("UC") || it.startsWith("FEmusic") }

            if (browseId != null) {
                YouTube.artist(browseId).onSuccess { page ->
                    val songs = mutableListOf<TrackEntity>()
                    val fetchedAlbums = mutableListOf<AlbumSummary>()
                    page.sections.forEach { section ->
                        section.items.forEach { item ->
                            when (item) {
                                is SongItem -> songs += ArchiveTuneTrackMapper.fromSongItem(item)
                                is AlbumItem -> fetchedAlbums += ArchiveTuneTrackMapper.fromAlbumItem(item)
                                else -> Unit
                            }
                        }
                    }
                    val mergedTracks = (songs + localMatches).distinctBy { it.archiveId }
                    val mergedAlbums = (fetchedAlbums + localArtistAlbums).distinctBy { it.archiveId }
                    val pageTitle = page.artist.title.ifBlank { resolvedName }
                    val pageMeta = page.artist.monthlyListenerCountText
                        ?: page.artist.subscriberCountText
                        ?: "ARTIST"
                    _detailState.value = _detailState.value.copy(
                        title = pageTitle,
                        subtitle = page.artist.subscriberCountText ?: _detailState.value.subtitle,
                        artworkUrl = page.artist.thumbnail ?: _detailState.value.artworkUrl,
                        metaLeftLabel = pageMeta,
                        tracks = mergedTracks,
                        artistAlbums = mergedAlbums,
                        isLoading = false,
                        errorMessage = null,
                    )
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _detailState.value = _detailState.value.copy(isLoading = false)
                }
            } else {
                _detailState.value = _detailState.value.copy(isLoading = false)
            }
        }
    }

    fun openPlaylistById(playlistId: String, isLocal: Boolean = false) {
        val normalized = playlistId.removePrefix("VL")
        val matched = (playlists.value + _ytFeedPlaylists.value).firstOrNull {
            it.archiveId == playlistId ||
                it.browseId == playlistId ||
                it.archiveId == normalized ||
                it.browseId == normalized
        }
        val summary = matched ?: PlaylistSummary(
            id = ArchiveTuneTrackMapper.stableLongId(playlistId),
            name = "Playlist",
            trackCount = 0,
            archiveId = playlistId,
            browseId = if (isLocal) null else normalized,
            isLocal = isLocal,
        )
        openPlaylistDetail(summary)
    }

    fun openPlaylistDetail(playlist: PlaylistSummary) {
        detailJob?.cancel()
        _detailState.value = DetailScreenState(
            target = DetailTarget.Playlist(playlist),
            title = playlist.name,
            subtitle = if (playlist.isLocal) "Local Playlist" else "YouTube Playlist",
            kindLabel = "Playlist",
            artworkUrl = playlist.thumbnailUrl,
            metaLeftLabel = if (playlist.isLocal) "M3U8" else "YT PLAYLIST",
            isLoading = true,
        )
        detailJob = viewModelScope.launch(Dispatchers.IO) {
            val dbPlaylist = playlist.sourcePlaylist
                ?: runCatching { database.playlist(playlist.archiveId).first() }.getOrNull()
            val basePlaylist = if (dbPlaylist != null && playlist.sourcePlaylist == null) {
                ArchiveTuneTrackMapper.fromPlaylist(dbPlaylist).also { mapped ->
                    _detailState.value = _detailState.value.copy(
                        target = DetailTarget.Playlist(mapped),
                        title = mapped.name,
                        subtitle = if (mapped.isLocal) "Local Playlist" else "YouTube Playlist",
                        artworkUrl = _detailState.value.artworkUrl ?: mapped.thumbnailUrl,
                        metaLeftLabel = if (mapped.isLocal) "M3U8" else "YT PLAYLIST",
                    )
                }
            } else {
                playlist
            }

            val foldersByUri = folderLookup.value
            val localTracks = runCatching {
                database.playlistSongs(basePlaylist.archiveId).first().map { ps ->
                    ArchiveTuneTrackMapper.fromSong(ps.song, foldersByUri[ps.song.id])
                }
            }.getOrDefault(emptyList())

            if (localTracks.isNotEmpty()) {
                val artFallback = localTracks.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
                _detailState.value = _detailState.value.copy(
                    tracks = localTracks,
                    artworkUrl = _detailState.value.artworkUrl ?: artFallback,
                    isLoading = !basePlaylist.isLocal && !basePlaylist.browseId.isNullOrBlank(),
                )
            }

            val remoteId = basePlaylist.sourcePlaylistItem?.id
                ?: basePlaylist.browseId?.takeIf { !basePlaylist.isLocal }
            if (!remoteId.isNullOrBlank()) {
                YouTube.playlist(remoteId).onSuccess { page ->
                    val fetched = page.songs.map { ArchiveTuneTrackMapper.fromSongItem(it) }
                    val resolvedTracks = fetched.ifEmpty { localTracks }
                    _detailState.value = _detailState.value.copy(
                        title = page.playlist.title.ifBlank { _detailState.value.title },
                        subtitle = page.playlist.author?.name?.takeIf { it.isNotBlank() } ?: _detailState.value.subtitle,
                        artworkUrl = page.playlist.thumbnail ?: _detailState.value.artworkUrl,
                        tracks = resolvedTracks,
                        isLoading = false,
                        errorMessage = null,
                    )
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _detailState.value = _detailState.value.copy(
                        isLoading = false,
                        errorMessage = if (localTracks.isEmpty()) "Unable to load playlist" else null,
                    )
                }
            } else {
                _detailState.value = _detailState.value.copy(isLoading = false)
            }
        }
    }

    fun openFolderDetail(folder: FolderSummary) {
        detailJob?.cancel()
        val folderTracks = allSongs.value.filter { it.isLocal && it.folderPath == folder.folderPath }
        val firstThumb = folderTracks.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
        _detailState.value = DetailScreenState(
            target = DetailTarget.Folder(folder),
            title = folder.folderName,
            subtitle = folder.folderPath,
            kindLabel = "Folder",
            artworkUrl = firstThumb,
            metaLeftLabel = "LOCAL FOLDER",
            tracks = folderTracks,
            isLoading = false,
        )
    }

    fun openPodcastById(browseId: String) {
        val matched = podcasts.value.firstOrNull { it.browseId == browseId }
        val summary = matched ?: PodcastSummary(
            id = ArchiveTuneTrackMapper.stableLongId(browseId),
            browseId = browseId,
            title = "Podcast",
            author = "",
        )
        openPodcastDetail(summary)
    }

    fun openPodcastDetail(podcast: PodcastSummary) {
        detailJob?.cancel()
        _detailState.value = DetailScreenState(
            target = DetailTarget.Podcast(podcast),
            title = podcast.title,
            subtitle = podcast.author,
            kindLabel = "Podcast",
            artworkUrl = podcast.thumbnailUrl,
            metaLeftLabel = podcast.author,
            isLoading = true,
        )
        detailJob = viewModelScope.launch(Dispatchers.IO) {
            val dbPodcast = podcast.sourcePodcast ?: runCatching { database.podcast(podcast.browseId).first() }.getOrNull()
            if (dbPodcast != null && podcast.sourcePodcast == null) {
                val mapped = ArchiveTuneTrackMapper.fromPodcast(dbPodcast)
                _detailState.value = _detailState.value.copy(
                    target = DetailTarget.Podcast(mapped),
                    title = mapped.title,
                    subtitle = mapped.author,
                    artworkUrl = _detailState.value.artworkUrl ?: mapped.thumbnailUrl,
                    metaLeftLabel = mapped.author,
                )
            }
            YouTube.podcast(podcast.browseId).onSuccess { page ->
                val episodes = page.episodes.map { ArchiveTuneTrackMapper.fromEpisodeItem(it) }
                val authorName = page.podcast.author?.name?.takeIf { it.isNotBlank() } ?: _detailState.value.subtitle
                _detailState.value = _detailState.value.copy(
                    title = page.podcast.title.ifBlank { _detailState.value.title },
                    subtitle = authorName,
                    metaLeftLabel = authorName.ifBlank { "PODCAST" },
                    artworkUrl = page.podcast.thumbnail ?: _detailState.value.artworkUrl,
                    tracks = episodes,
                    isLoading = false,
                    errorMessage = null,
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _detailState.value = _detailState.value.copy(
                    isLoading = false,
                    errorMessage = "Unable to load podcast episodes",
                )
            }
        }
    }

    fun closeDetail() {
        detailJob?.cancel()
        detailJob = null
        _detailState.value = DetailScreenState()
    }

    fun downloadTracks(tracks: List<TrackEntity>) {
        val remoteTracks = tracks.filter { !it.isLocal }
        if (remoteTracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            remoteTracks.forEach { track ->
                val meta = track.sourceSong?.toMediaMetadata()
                    ?: track.sourceSongItem?.toMediaMetadata()
                    ?: track.sourceEpisodeItem?.toMediaMetadata()
                if (meta != null) {
                    runCatching {
                        database.withTransaction {
                            insert(meta)
                        }
                    }
                }
                val downloadRequest = DownloadRequest
                    .Builder(track.archiveId, track.archiveId.toUri())
                    .setCustomCacheKey(track.archiveId)
                    .setData(track.title.toByteArray())
                    .build()
                DownloadService.sendAddDownload(
                    context,
                    ExoDownloadService::class.java,
                    downloadRequest,
                    false,
                )
            }
        }
    }

    fun removeTrackDownloads(tracks: List<TrackEntity>) {
        tracks.filter { !it.isLocal }.forEach { track ->
            DownloadService.sendRemoveDownload(
                context,
                ExoDownloadService::class.java,
                track.archiveId,
                false,
            )
        }
    }

    fun observePlaylistTracks(playlistId: String): Flow<List<TrackEntity>> =
        combine(database.playlistSongs(playlistId), folderLookup) { entries, foldersByUri ->
            entries.map { ps ->
                ArchiveTuneTrackMapper.fromSong(ps.song, foldersByUri[ps.song.id])
            }
        }

    fun observeAlbumTracks(albumId: String): Flow<List<TrackEntity>> =
        combine(database.albumSongs(albumId), folderLookup) { songs, foldersByUri ->
            songs.map { song ->
                ArchiveTuneTrackMapper.fromSong(song, foldersByUri[song.id])
            }
        }

    fun observeArtistTracks(artistName: String): Flow<List<TrackEntity>> =
        allSongs.map { tracks ->
            tracks.filter { track ->
                ArtistParser.parse(track.artist).any { it.equals(artistName, ignoreCase = true) }
            }
        }

    fun tracksForFolder(folderPath: String): Flow<List<TrackEntity>> =
        allSongs.map { tracks -> tracks.filter { it.isLocal && it.folderPath == folderPath } }

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = database.getSongById(track.archiveId)
            if (existing != null) {
                database.query {
                    update(existing.song.toggleLike())
                }
            } else if (track.sourceSongItem != null) {
                val meta = track.sourceSongItem.toMediaMetadata()
                database.query {
                    insert(meta)
                }
                database.getSongById(meta.id)?.let { inserted ->
                    database.query {
                        update(inserted.song.toggleLike())
                    }
                }
            }
        }
    }

    fun createPlaylist(name: String, tracks: List<TrackEntity> = emptyList()) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanName = name.trim().ifEmpty { "Custom Mix" }
            val entity = PlaylistEntity(
                name = cleanName,
                bookmarkedAt = LocalDateTime.now(),
                isLocal = true,
            )
            database.withTransaction {
                insert(entity)
                tracks.forEachIndexed { index, track ->
                    if (getSongById(track.archiveId) == null && track.sourceSongItem != null) {
                        insert(track.sourceSongItem.toMediaMetadata())
                    }
                    insert(
                        PlaylistSongMap(
                            songId = track.archiveId,
                            playlistId = entity.id,
                            position = index,
                        ),
                    )
                }
            }
        }
    }

    fun deletePlaylist(playlist: PlaylistSummary) {
        val entity = playlist.sourcePlaylist?.playlist ?: return
        viewModelScope.launch(Dispatchers.IO) {
            database.query {
                delete(entity)
            }
        }
    }

    suspend fun exportPlaylistM3u(playlistId: String): String = withContext(Dispatchers.IO) {
        val foldersByUri = folderLookup.value
        val tracks = database.getPlaylistSongs(playlistId).map {
            ArchiveTuneTrackMapper.fromSong(it.song, foldersByUri[it.song.id])
        }
        M3uManager.serialize(tracks)
    }

    suspend fun importPlaylistM3u(name: String, rawM3u: String): Int = withContext(Dispatchers.IO) {
        val entries = M3uManager.parseEntries(rawM3u)
        val library = allSongs.value
        val matched = M3uManager.matchTracks(entries, library)
        createPlaylist(name, matched)
        matched.size
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { updateEqualizer.setEnabled(enabled) }
    }

    fun selectEqPreset(presetIndex: Int) {
        if (presetIndex >= 0) {
            applyPreset("system:$presetIndex")
        }
    }

    fun cycleEqPreset() {
        val state = eqState.value
        val presets = state.presets
        if (presets.isEmpty()) return
        val nextIndex = (state.selectedPresetIndex + 1) % presets.size
        viewModelScope.launch {
            if (!state.isEnabled) {
                updateEqualizer.setEnabled(true)
            }
            applyPreset("system:$nextIndex")
        }
    }

    fun resetEqFlat() {
        val config = eqConfig.value ?: return
        viewModelScope.launch {
            applyPreset("flat")
            updateEqualizer.resetBands(config)
            updateEqualizer.setBassBoostEnabled(false)
            updateEqualizer.setBassBoostStrength(0)
        }
    }

    fun setEqBandLevel(bandIndex: Short, levelMb: Short) {
        val config = eqConfig.value ?: return
        viewModelScope.launch {
            if (!config.settings.enabled) {
                updateEqualizer.setEnabled(true)
            }
            updateEqualizer.updateBand(bandIndex.toInt(), levelMb.toInt(), config)
        }
    }

    fun setEqBassStrength(strength: Int) {
        viewModelScope.launch {
            updateEqualizer.setBassBoostEnabled(strength > 0)
            updateEqualizer.setBassBoostStrength(strength)
        }
    }

    fun ensureMetadataStored(metadata: MediaMetadata) {
        viewModelScope.launch(Dispatchers.IO) {
            database.withTransaction {
                insert(metadata)
            }
        }
    }

    fun observeLyricsLines(songId: String?, metadata: MediaMetadata?): Flow<List<LyricLine>> {
        if (songId.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return database.lyrics(songId).flatMapLatest { entity ->
            flow {
                val raw = entity?.lyrics
                if (!raw.isNullOrBlank() && raw != LyricsEntity.LYRICS_NOT_FOUND) {
                    emit(parseLyricsLines(raw))
                } else if (metadata != null) {
                    val fetched = runCatching { lyricsHelper.getLyrics(metadata) }.getOrNull()
                    if (!fetched.isNullOrBlank() && fetched != LyricsEntity.LYRICS_NOT_FOUND) {
                        withContext(Dispatchers.IO) {
                            database.upsert(
                                LyricsEntity(
                                    id = songId,
                                    lyrics = fetched,
                                    source = LyricsEntity.Source.REMOTE.value,
                                ),
                            )
                        }
                        emit(parseLyricsLines(fetched))
                    } else {
                        emit(emptyList())
                    }
                } else {
                    emit(emptyList())
                }
            }
        }.flowOn(Dispatchers.IO)
    }

    private fun parseLyricsLines(raw: String): List<LyricLine> = parseWatchDogsLyricsLines(raw)

    private fun refreshFolderIndex() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val map = mutableMapOf<String, Pair<String, String>>()
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
                val projection = buildList {
                    add(MediaStore.Audio.Media._ID)
                    add(MediaStore.Audio.Media.DATA)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(MediaStore.Audio.Media.RELATIVE_PATH)
                    }
                }.toTypedArray()
                context.contentResolver.query(
                    collection,
                    projection,
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                    null,
                    null,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else {
                        -1
                    }
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val uri = android.content.ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ).toString()
                        val data = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                        val rel = if (relCol >= 0) cursor.getString(relCol) else null
                        val info = deriveFolderInfo(data, rel)
                        map[uri] = info
                    }
                }
                folderLookup.value = map
            }
        }
    }

    private fun deriveFolderInfo(filePath: String, relativePath: String?): Pair<String, String> {
        val cleanFile = filePath.trim()
        if (cleanFile.isNotEmpty()) {
            val parent = File(cleanFile).parent?.trimEnd('/') ?: "/"
            val name = parent.substringAfterLast('/').ifEmpty { "Internal Storage" }
            return parent to name
        }
        val cleanRel = relativePath.orEmpty().trim().trimEnd('/')
        if (cleanRel.isNotEmpty()) {
            val name = cleanRel.substringAfterLast('/').ifEmpty { cleanRel }
            return cleanRel to name
        }
        return "/" to "Root"
    }
}

internal fun PreparedLyrics.toWatchDogsLyricLines(): List<LyricLine> {
    val isSynced = syncType != LyricsSyncType.PLAIN
    val isTtml = sourceFormat == LyricsSourceFormat.TTML
    val showTranslations = preferences.showTranslations
    return lines.map { line ->
        val mainWords = line.main.words.map { w ->
            LyricWord(
                text = w.text,
                startMs = w.startMs,
                endMs = w.endMs,
                isBackground = false,
            )
        }
        val bgWords = line.backgrounds.flatMap { track ->
            track.words.map { w ->
                LyricWord(
                    text = w.text,
                    startMs = w.startMs,
                    endMs = w.endMs,
                    isBackground = true,
                )
            }
        }
        val agent = when (line.alignment) {
            LyricsLineAlignment.START -> "v1"
            LyricsLineAlignment.END -> "v2"
            LyricsLineAlignment.CENTER -> "v0"
        }
        LyricLine(
            timestampMs = line.startMs,
            text = line.text,
            isSynced = isSynced,
            isTtml = isTtml,
            endTimestampMs = line.endMs,
            words = mainWords + bgWords,
            translation = if (showTranslations) line.translation else null,
            romanization = line.romanizedText,
            isInstrumental = line.isInstrumental,
            agent = agent,
        )
    }
}

private fun LyricsEntry.toWatchDogsLyricLine(isTtml: Boolean): LyricLine? {
    val clean = LrcParser.stripFormatting(text)
    if (clean.isEmpty() && !isInstrumental) return null
    val mappedWords = words.orEmpty().mapNotNull { w: WordTimestamp ->
        if (w.text.isEmpty()) return@mapNotNull null
        val startMs = kotlin.math.round(w.startTime * 1000.0).toLong().coerceAtLeast(0L)
        val endMs = kotlin.math.round(w.endTime * 1000.0).toLong().coerceAtLeast(startMs + 1L)
        LyricWord(
            text = w.text,
            startMs = startMs,
            endMs = endMs,
            isBackground = w.isBackground,
        )
    }
    val endTimestampMs = when {
        durationMs > 0L -> time + durationMs
        mappedWords.isNotEmpty() -> mappedWords.maxOf { it.endMs }
        else -> -1L
    }
    return LyricLine(
        timestampMs = time,
        text = clean,
        isSynced = true,
        isTtml = isTtml,
        endTimestampMs = endTimestampMs,
        words = mappedWords,
        translation = LyricsUtils.providedTranslationTextForEntry(this),
        romanization = providerRomanizedText,
        isInstrumental = isInstrumental,
        agent = agent,
    )
}

internal fun parseWatchDogsLyricsLines(raw: String): List<LyricLine> {
    val normalized = LyricsUtils.normalizeLyricsText(raw)
    if (normalized.isBlank() || normalized == LyricsEntity.LYRICS_NOT_FOUND) {
        return emptyList()
    }

    if (LyricsUtils.isTtml(normalized)) {
        val ttmlEntries = runCatching { LyricsUtils.parseTtml(normalized) }.getOrDefault(emptyList())
        if (ttmlEntries.isNotEmpty()) {
            return ttmlEntries.mapNotNull { entry -> entry.toWatchDogsLyricLine(isTtml = true) }
        }
    }

    if (LyricsUtils.isLineSyncedLrc(normalized)) {
        val syncedEntries = runCatching { LyricsUtils.parseLyrics(normalized) }.getOrDefault(emptyList())
        if (syncedEntries.isNotEmpty()) {
            return syncedEntries.mapNotNull { entry -> entry.toWatchDogsLyricLine(isTtml = false) }
        }
    }

    val lrcFallback = LrcParser.parse(normalized)
    if (lrcFallback.isNotEmpty()) return lrcFallback

    val displayText = LyricsUtils.displayLyricsText(normalized).ifBlank { normalized }
    return displayText.lineSequence()
        .map { LrcParser.stripFormatting(it) }
        .filter { it.isNotEmpty() }
        .map { clean -> LyricLine(timestampMs = -1L, text = clean, isSynced = false) }
        .toList()
}
