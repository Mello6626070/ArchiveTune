package moe.rukamori.archivetune.watchdogs.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import moe.rukamori.archivetune.innertube.models.BrowseEndpoint
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.PodcastSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.WatchDogsSearchDiscoveryState
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.TrackCoverImage
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration
import moe.rukamori.archivetune.watchdogs.ui.components.resolveAlbumArtworkModel
import moe.rukamori.archivetune.watchdogs.ui.components.selectWatchDogsMoodAccent
import moe.rukamori.archivetune.watchdogs.ui.components.watchDogsSketchHatch
import java.net.URLEncoder

enum class SearchScope(val label: String) {
    ALL("ALL"),
    YOUTUBE("YT"),
    LOCAL("LOC"),
    ;

    fun next(): SearchScope =
        when (this) {
            ALL -> YOUTUBE
            YOUTUBE -> LOCAL
            LOCAL -> ALL
        }
}

enum class SearchResultCategory(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    VIDEOS("Videos"),
    PLAYLISTS("Playlists"),
    PODCASTS("Podcasts"),
}

enum class SearchIdleTab(val label: String) {
    SHORTCUTS("Shortcuts"),
    EXPLORE("Explore"),
    SUGGESTIONS("Suggestions"),
}

enum class SearchDiscoveryViewMode {
    LOADING,
    ERROR,
    EMPTY,
    CONTENT,
}

fun resolveSearchDiscoveryViewMode(
    tab: SearchIdleTab,
    discoveryState: WatchDogsSearchDiscoveryState,
): SearchDiscoveryViewMode {
    if (tab == SearchIdleTab.SHORTCUTS) return SearchDiscoveryViewMode.CONTENT
    val hasTabContent = when (tab) {
        SearchIdleTab.SHORTCUTS -> true
        SearchIdleTab.EXPLORE ->
            discoveryState.moodAndGenres.isNotEmpty() || discoveryState.trendingAlbums.isNotEmpty()
        SearchIdleTab.SUGGESTIONS ->
            discoveryState.suggestedSongs.isNotEmpty() ||
                discoveryState.suggestedArtists.isNotEmpty() ||
                discoveryState.trendingAlbums.isNotEmpty()
    }
    return when {
        hasTabContent -> SearchDiscoveryViewMode.CONTENT
        discoveryState.isLoading -> SearchDiscoveryViewMode.LOADING
        discoveryState.errorMessage != null -> SearchDiscoveryViewMode.ERROR
        else -> SearchDiscoveryViewMode.EMPTY
    }
}

fun buildMoodGenreBrowseRoute(endpoint: BrowseEndpoint): String {
    val encodedBrowseId = URLEncoder.encode(endpoint.browseId, "UTF-8").replace("+", "%20")
    val params = endpoint.params?.takeIf { it.isNotBlank() }
    return if (params == null) {
        "youtube_browse/$encodedBrowseId"
    } else {
        val encodedParams = URLEncoder.encode(params, "UTF-8").replace("+", "%20")
        "youtube_browse/$encodedBrowseId?params=$encodedParams"
    }
}

enum class SearchIdleModule(
    val tag: String,
    val subtitle: String,
    val spanColumns: Int,
) {
    HISTORY("History", "RECENT", 1),
    MOODS("Moods", "GENRES", 1),
    STATS("Stats", "PLAYS", 1),
    CHARTS("Charts", "TOP 100", 1),
    ONLINE_RADIO("Online Stream Radio", "Quick Mixes", 2),
    TOGETHER("Together", "Rooms", 1),
    MOST_PLAYED("Most Played", "Top 100", 1),
}

data class SearchBucketData(
    val songs: List<TrackEntity> = emptyList(),
    val videos: List<TrackEntity> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val podcasts: List<PodcastSummary> = emptyList(),
)

sealed interface SearchResultCardModel {
    val stableId: String

    data class Artist(
        val summary: ArtistSummary,
        val subtitle: String,
        val sourceBadge: String,
        override val stableId: String = "artist_${summary.archiveId}",
    ) : SearchResultCardModel

    data class Album(
        val summary: AlbumSummary,
        val subtitle: String,
        val yearOrTag: String,
        override val stableId: String = "album_${summary.archiveId}",
    ) : SearchResultCardModel

    data class Track(
        val track: TrackEntity,
        val isSelected: Boolean,
        val isVideo: Boolean,
        val durationBadge: String,
        val sourceLabel: String,
        override val stableId: String = "track_${if (isVideo) "vid" else "aud"}_${track.archiveId}",
    ) : SearchResultCardModel

    data class Playlist(
        val summary: PlaylistSummary,
        val metricBadge: String,
        val tagBadge: String,
        override val stableId: String = "playlist_${summary.archiveId}",
    ) : SearchResultCardModel

    data class Podcast(
        val summary: PodcastSummary,
        val metricBadge: String,
        val tagBadge: String,
        override val stableId: String = "podcast_${summary.browseId}",
    ) : SearchResultCardModel
}

enum class AudioRecognitionPhase {
    IDLE,
    LISTENING,
    PROCESSING,
    MATCHED,
    ERROR,
}

data class AudioRecognitionUiState(
    val phase: AudioRecognitionPhase = AudioRecognitionPhase.IDLE,
    val matchedTitle: String? = null,
    val matchedArtist: String? = null,
    val matchedArtworkUrl: String? = null,
    val searchQuery: String? = null,
    val statusMessage: String = "Matching live audio via ShazamKit + YouTube",
    val lastMatchedLabel: String? = null,
    val lastMatchedSearchQuery: String? = null,
)

fun buildSearchResultCards(
    query: String,
    scope: SearchScope,
    category: SearchResultCategory,
    localTracks: List<TrackEntity>,
    localAlbums: List<AlbumSummary>,
    localArtists: List<ArtistSummary>,
    localPlaylists: List<PlaylistSummary>,
    localPodcasts: List<PodcastSummary>,
    onlineBucket: SearchBucketData,
    activeTrackArchiveId: String?,
): List<SearchResultCardModel> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()

    val includeLocal = scope != SearchScope.YOUTUBE
    val includeOnline = scope != SearchScope.LOCAL

    val matchedLocalSongs = if (includeLocal) {
        localTracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    } else {
        emptyList()
    }

    val matchedLocalAlbums = if (includeLocal) {
        localAlbums.filter {
            it.album.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true)
        }
    } else {
        emptyList()
    }

    val matchedLocalArtists = if (includeLocal) {
        localArtists.filter { it.artist.contains(q, ignoreCase = true) }
    } else {
        emptyList()
    }

    val matchedLocalPlaylists = if (includeLocal) {
        localPlaylists.filter { it.name.contains(q, ignoreCase = true) }
    } else {
        emptyList()
    }

    val matchedLocalPodcasts = if (includeLocal) {
        localPodcasts.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.author.contains(q, ignoreCase = true)
        }
    } else {
        emptyList()
    }

    val combinedArtists = buildList {
        if (includeOnline) addAll(onlineBucket.artists)
        addAll(matchedLocalArtists)
    }.distinctBy { it.archiveId.lowercase() }

    val combinedAlbums = buildList {
        if (includeOnline) addAll(onlineBucket.albums)
        addAll(matchedLocalAlbums)
    }.distinctBy { it.archiveId }

    val combinedSongs = buildList {
        addAll(matchedLocalSongs)
        if (includeOnline) addAll(onlineBucket.songs)
    }.distinctBy { it.archiveId }

    val combinedVideos = if (includeOnline) onlineBucket.videos.distinctBy { it.archiveId } else emptyList()

    val combinedPlaylists = buildList {
        if (includeOnline) addAll(onlineBucket.playlists)
        addAll(matchedLocalPlaylists)
    }.distinctBy { it.archiveId }

    val combinedPodcasts = buildList {
        if (includeOnline) addAll(onlineBucket.podcasts)
        addAll(matchedLocalPodcasts)
    }.distinctBy { it.browseId }

    fun toArtistCard(artist: ArtistSummary): SearchResultCardModel.Artist {
        val badge = if (artist.sourceArtistItem != null) "YT" else "LOC"
        val sub = artist.subscriberCountText?.uppercase()
            ?: if (artist.trackCount > 0) "${artist.trackCount} TRACKS" else "ARTIST"
        return SearchResultCardModel.Artist(artist, sub, badge)
    }

    fun toAlbumCard(album: AlbumSummary): SearchResultCardModel.Album {
        val tag = album.year?.toString() ?: if (album.sourceAlbumItem != null) "YT" else "ALB"
        val sub = if (album.trackCount > 0) {
            "${album.trackCount} TRACKS"
        } else {
            album.artist.uppercase()
        }
        return SearchResultCardModel.Album(album, sub, tag)
    }

    fun toTrackCard(track: TrackEntity, isVideo: Boolean): SearchResultCardModel.Track {
        val isSelected = activeTrackArchiveId != null && track.archiveId == activeTrackArchiveId
        val duration = if (track.durationMs > 0L) formatDuration(track.durationMs) else if (isVideo) "VID" else "TRK"
        val src = when {
            isVideo -> "YT VIDEO"
            track.isLocal -> {
                val codec = track.mimeType.substringAfter('/').substringBefore(';').uppercase()
                if (codec.isNotBlank() && codec != "*") "LOCAL $codec" else "LOCAL"
            }
            else -> "YT STREAM"
        }
        return SearchResultCardModel.Track(track, isSelected, isVideo, duration, src)
    }

    fun toPlaylistCard(playlist: PlaylistSummary): SearchResultCardModel.Playlist {
        val metric = if (playlist.trackCount > 0) "${playlist.trackCount} trk" else "Playlist"
        val tag = if (playlist.isLocal) "LOC" else "MIX"
        return SearchResultCardModel.Playlist(playlist, metric, tag)
    }

    fun toPodcastCard(podcast: PodcastSummary): SearchResultCardModel.Podcast =
        SearchResultCardModel.Podcast(
            summary = podcast,
            metricBadge = podcast.author,
            tagBadge = "POD",
        )

    return when (category) {
        SearchResultCategory.ALL -> buildList {
            combinedArtists.take(2).forEach { add(toArtistCard(it)) }
            combinedAlbums.take(2).forEach { add(toAlbumCard(it)) }
            combinedSongs.take(8).forEach { add(toTrackCard(it, isVideo = false)) }
            combinedPlaylists.take(2).forEach { add(toPlaylistCard(it)) }
            combinedPodcasts.take(2).forEach { add(toPodcastCard(it)) }
            combinedVideos.take(4).forEach { add(toTrackCard(it, isVideo = true)) }
            combinedSongs.drop(8).forEach { add(toTrackCard(it, isVideo = false)) }
            combinedAlbums.drop(2).forEach { add(toAlbumCard(it)) }
            combinedArtists.drop(2).forEach { add(toArtistCard(it)) }
            combinedPlaylists.drop(2).forEach { add(toPlaylistCard(it)) }
            combinedPodcasts.drop(2).forEach { add(toPodcastCard(it)) }
            combinedVideos.drop(4).forEach { add(toTrackCard(it, isVideo = true)) }
        }
        SearchResultCategory.SONGS -> combinedSongs.map { toTrackCard(it, isVideo = false) }
        SearchResultCategory.ALBUMS -> combinedAlbums.map { toAlbumCard(it) }
        SearchResultCategory.ARTISTS -> combinedArtists.map { toArtistCard(it) }
        SearchResultCategory.VIDEOS -> combinedVideos.map { toTrackCard(it, isVideo = true) }
        SearchResultCategory.PLAYLISTS -> combinedPlaylists.map { toPlaylistCard(it) }
        SearchResultCategory.PODCASTS -> combinedPodcasts.map { toPodcastCard(it) }
    }
}

@Composable
fun SearchScreen(
    query: String,
    scope: SearchScope,
    selectedCategory: SearchResultCategory,
    isRecognitionMode: Boolean,
    isSearchingOnline: Boolean,
    onlineBucket: SearchBucketData,
    localTracks: List<TrackEntity>,
    localAlbums: List<AlbumSummary>,
    localArtists: List<ArtistSummary>,
    localPlaylists: List<PlaylistSummary>,
    localPodcasts: List<PodcastSummary>,
    recentQueries: List<String>,
    historyLogCount: Int,
    activeTrackArchiveId: String?,
    recognitionState: AudioRecognitionUiState,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onCycleScope: () -> Unit,
    onSelectCategory: (SearchResultCategory) -> Unit,
    onToggleRecognitionMode: (Boolean) -> Unit,
    onStartRecognition: () -> Unit,
    onCancelRecognition: () -> Unit,
    onPermissionDeniedRecognition: (Boolean) -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onOpenPodcast: (PodcastSummary) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMoods: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenCharts: () -> Unit,
    onPlayQuickMix: () -> Unit,
    onOpenTogether: () -> Unit,
    onPlayMostPlayed: () -> Unit,
    onClearRecentQueries: () -> Unit,
    modifier: Modifier = Modifier,
    discoveryState: WatchDogsSearchDiscoveryState = WatchDogsSearchDiscoveryState(),
    querySuggestions: List<String> = emptyList(),
    onOpenMoodGenre: (BrowseEndpoint) -> Unit = {},
    onOpenNewReleases: () -> Unit = {},
    onRetryDiscovery: () -> Unit = {},
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var selectedIdleTab by rememberSaveable { mutableStateOf(SearchIdleTab.SHORTCUTS) }

    if (isRecognitionMode) {
        AudioRecognitionPanel(
            state = recognitionState,
            onBack = {
                onCancelRecognition()
                onToggleRecognitionMode(false)
            },
            onStart = onStartRecognition,
            onCancel = onCancelRecognition,
            onPermissionDenied = onPermissionDeniedRecognition,
            onSearchMatch = { matchedQuery ->
                onToggleRecognitionMode(false)
                onQueryChange(matchedQuery)
                onSubmitQuery(matchedQuery)
            },
            modifier = modifier,
        )
        return
    }

    val resultCards = remember(
        query,
        scope,
        selectedCategory,
        localTracks,
        localAlbums,
        localArtists,
        localPlaylists,
        localPodcasts,
        onlineBucket,
        activeTrackArchiveId,
    ) {
        buildSearchResultCards(
            query = query,
            scope = scope,
            category = selectedCategory,
            localTracks = localTracks,
            localAlbums = localAlbums,
            localArtists = localArtists,
            localPlaylists = localPlaylists,
            localPodcasts = localPodcasts,
            onlineBucket = onlineBucket,
            activeTrackArchiveId = activeTrackArchiveId,
        )
    }

    val trackResultsQueue = remember(resultCards) {
        resultCards.filterIsInstance<SearchResultCardModel.Track>().map { it.track }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchQueryTopBar(
            query = query,
            scope = scope,
            isActiveQuery = query.isNotBlank(),
            onQueryChange = onQueryChange,
            onSubmitQuery = {
                keyboard?.hide()
                onSubmitQuery(query)
            },
            onCycleScope = onCycleScope,
            onOpenAudioId = {
                keyboard?.hide()
                onToggleRecognitionMode(true)
            },
        )

        if (query.isBlank()) {
            SearchIdleTabStrip(
                selectedTab = selectedIdleTab,
                onSelectTab = { selectedIdleTab = it },
            )

            when (selectedIdleTab) {
                SearchIdleTab.SHORTCUTS -> {
                    SearchIdleBentoContent(
                        historyLogCount = historyLogCount,
                        recentQueries = recentQueries,
                        onSelectQueryChip = { selected ->
                            keyboard?.hide()
                            onQueryChange(selected)
                            onSubmitQuery(selected)
                        },
                        onClearRecentQueries = onClearRecentQueries,
                        onOpenHistory = onOpenHistory,
                        onOpenMoods = onOpenMoods,
                        onOpenStats = onOpenStats,
                        onOpenCharts = onOpenCharts,
                        onPlayQuickMix = onPlayQuickMix,
                        onOpenTogether = onOpenTogether,
                        onPlayMostPlayed = onPlayMostPlayed,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                SearchIdleTab.EXPLORE -> {
                    SearchExploreContent(
                        discoveryState = discoveryState,
                        onOpenMoodGenre = onOpenMoodGenre,
                        onOpenMoodsAll = onOpenMoods,
                        onOpenCharts = onOpenCharts,
                        onOpenNewReleases = onOpenNewReleases,
                        onOpenAlbum = onOpenAlbum,
                        onRetry = onRetryDiscovery,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                SearchIdleTab.SUGGESTIONS -> {
                    SearchSuggestionsContent(
                        discoveryState = discoveryState,
                        activeTrackArchiveId = activeTrackArchiveId,
                        onPlayTracks = onPlayTracks,
                        onOpenTrackMenu = onOpenTrackMenu,
                        onOpenArtist = onOpenArtist,
                        onOpenAlbum = onOpenAlbum,
                        onRetry = onRetryDiscovery,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        } else {
            if (querySuggestions.isNotEmpty() && scope != SearchScope.LOCAL) {
                SearchQuerySuggestionStrip(
                    suggestions = querySuggestions,
                    onRunSuggestion = { suggestion ->
                        keyboard?.hide()
                        onQueryChange(suggestion)
                        onSubmitQuery(suggestion)
                    },
                    onFillSuggestion = onQueryChange,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("search_split_results"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SearchLeftFilterRail(
                    scope = scope,
                    selectedCategory = selectedCategory,
                    isSearching = isSearchingOnline,
                    onCycleScope = onCycleScope,
                    onSelectCategory = onSelectCategory,
                    modifier = Modifier
                        .width(82.dp)
                        .fillMaxHeight()
                        .testTag("search_left_rail"),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isSearchingOnline && resultCards.isEmpty()) "Searching" else "Query Matches",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.HudWhite,
                        )
                        Text(
                            text = if (isSearchingOnline) "SYNC..." else "${resultCards.size} HITS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }

                    if (resultCards.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(WatchDogsTokens.PanelFill)
                                .border(1.dp, WatchDogsTokens.BorderStroke),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isSearchingOnline) "SEARCHING ARCHIVE..." else "NO MATCHES FOUND",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = WatchDogsTokens.OnSurfaceMuted,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("search_results_grid"),
                        ) {
                            items(resultCards, key = { it.stableId }) { card ->
                                SearchResultGridCard(
                                    card = card,
                                    onClick = {
                                        when (card) {
                                            is SearchResultCardModel.Artist -> onOpenArtist(card.summary)
                                            is SearchResultCardModel.Album -> onOpenAlbum(card.summary)
                                            is SearchResultCardModel.Playlist -> onOpenPlaylist(card.summary)
                                            is SearchResultCardModel.Podcast -> onOpenPodcast(card.summary)
                                            is SearchResultCardModel.Track -> {
                                                val idx = trackResultsQueue.indexOfFirst { it.archiveId == card.track.archiveId }
                                                if (idx >= 0) {
                                                    onPlayTracks(trackResultsQueue, idx)
                                                } else {
                                                    onPlayTracks(listOf(card.track), 0)
                                                }
                                            }
                                        }
                                    },
                                    onLongClick = {
                                        if (card is SearchResultCardModel.Track) {
                                            onOpenTrackMenu(card.track)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchQueryTopBar(
    query: String,
    scope: SearchScope,
    isActiveQuery: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onCycleScope: () -> Unit,
    onOpenAudioId: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 44.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(
                    width = 2.dp,
                    color = if (isActiveQuery) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                )
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Type song, artist, album, or URL...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(WatchDogsTokens.CtOsCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitQuery() }),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.HudWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_query_input"),
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = WatchDogsTokens.OnSurfaceMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                    .clickable(onClick = onCycleScope)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                SearchScope.entries.forEachIndexed { idx, entry ->
                    if (idx > 0) {
                        Text(
                            text = "|",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = WatchDogsTokens.BorderStroke,
                        )
                    }
                    Text(
                        text = entry.label,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (entry == scope) FontWeight.ExtraBold else FontWeight.Normal,
                        fontSize = 10.sp,
                        color = if (entry == scope) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 68.dp, minHeight = 44.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.CtOsCyan)
                .testTag("search_audio_id_button")
                .clickable(onClick = onOpenAudioId)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "AUDIO ID",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
        }
    }
}

@Composable
private fun SearchLeftFilterRail(
    scope: SearchScope,
    selectedCategory: SearchResultCategory,
    isSearching: Boolean,
    onCycleScope: () -> Unit,
    onSelectCategory: (SearchResultCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .border(2.dp, WatchDogsTokens.CtOsCyan, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = if (isSearching) "Searching" else "Search",
                    tint = if (isSearching) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 32.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .clickable(onClick = onCycleScope)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "YT",
                fontFamily = FontFamily.Monospace,
                fontWeight = if (scope != SearchScope.LOCAL) FontWeight.Bold else FontWeight.Normal,
                fontSize = 8.sp,
                color = if (scope == SearchScope.YOUTUBE) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
            )
            Text(
                text = scope.label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 8.sp,
                color = WatchDogsTokens.DedSecMint,
            )
            Text(
                text = "LOC",
                fontFamily = FontFamily.Monospace,
                fontWeight = if (scope == SearchScope.LOCAL) FontWeight.Bold else FontWeight.Normal,
                fontSize = 8.sp,
                color = if (scope == SearchScope.LOCAL) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
            )
        }

        SearchResultCategory.entries.forEach { cat ->
            val isActive = cat == selectedCategory
            val dotColor = when {
                isActive -> WatchDogsTokens.HudWhite
                cat == SearchResultCategory.PODCASTS -> WatchDogsTokens.DedSecMint
                cat == SearchResultCategory.SONGS -> WatchDogsTokens.HudWhite
                else -> WatchDogsTokens.OnSurfaceMuted
            }
            val labelColor = when {
                isActive -> WatchDogsTokens.DarkInk
                cat == SearchResultCategory.PODCASTS -> WatchDogsTokens.DedSecMint
                cat == SearchResultCategory.SONGS -> WatchDogsTokens.HudWhite
                else -> WatchDogsTokens.OnSurfaceMuted
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .then(
                        if (isActive) {
                            Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(WatchDogsTokens.CtOsCyanDark, WatchDogsTokens.CtOsCyan, Color(0xFF7CEEFF)),
                                ),
                            )
                        } else {
                            Modifier
                                .background(WatchDogsTokens.PanelFill)
                                .border(1.dp, WatchDogsTokens.BorderStroke)
                        },
                    )
                    .testTag("search_rail_${cat.name}")
                    .clickable { onSelectCategory(cat) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(dotColor),
                )
                Text(
                    text = cat.label,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isActive) FontWeight.Black else FontWeight.Medium,
                    fontSize = 9.sp,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchIdleBentoContent(
    historyLogCount: Int,
    recentQueries: List<String>,
    onSelectQueryChip: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMoods: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenCharts: () -> Unit,
    onPlayQuickMix: () -> Unit,
    onOpenTogether: () -> Unit,
    onPlayMostPlayed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.testTag("search_idle_bento"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        item(key = "bento_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // History
                SearchShortcutSquareTile(
                    topLabel = "History",
                    bottomLabel = if (historyLogCount > 0) "$historyLogCount LOGS" else "LOGS",
                    borderColor = WatchDogsTokens.BorderStroke,
                    topLabelColor = WatchDogsTokens.OnSurfaceMuted,
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, WatchDogsTokens.SignalOrange, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "★",
                            fontSize = 12.sp,
                            color = WatchDogsTokens.SignalOrange,
                        )
                    }
                }

                // Moods
                SearchShortcutSquareTile(
                    topLabel = "Moods",
                    bottomLabel = "GENRES",
                    borderColor = WatchDogsTokens.BorderStroke,
                    topLabelColor = WatchDogsTokens.OnSurfaceMuted,
                    onClick = onOpenMoods,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, WatchDogsTokens.CtOsCyan, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "◈",
                            fontSize = 12.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }
                }

                // Stats
                SearchShortcutSquareTile(
                    topLabel = "Stats",
                    bottomLabel = "PLAYS",
                    borderColor = WatchDogsTokens.BorderStroke,
                    topLabelColor = WatchDogsTokens.OnSurfaceMuted,
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(24.dp),
                    ) {
                        Box(modifier = Modifier.width(4.dp).height(8.dp).background(WatchDogsTokens.HudWhite))
                        Box(modifier = Modifier.width(4.dp).height(16.dp).background(WatchDogsTokens.HudWhite))
                        Box(modifier = Modifier.width(4.dp).height(24.dp).background(WatchDogsTokens.DedSecMint))
                        Box(modifier = Modifier.width(4.dp).height(12.dp).background(WatchDogsTokens.HudWhite))
                    }
                }

                // Charts
                SearchShortcutSquareTile(
                    topLabel = "Charts",
                    bottomLabel = "TOP 100",
                    borderColor = WatchDogsTokens.CtOsCyan,
                    topLabelColor = WatchDogsTokens.CtOsCyan,
                    onClick = onOpenCharts,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "★",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }

        item(key = "bento_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Online Stream Radio (2 columns)
                Column(
                    modifier = Modifier
                        .weight(2f)
                        .height(80.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.DedSecMint.copy(alpha = 0.6f))
                        .clickable(onClick = onPlayQuickMix)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Online Stream Radio",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.CtOsCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Quick Mixes",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .background(WatchDogsTokens.DedSecMint)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "YT",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = WatchDogsTokens.DarkInk,
                            )
                        }
                    }
                }

                // Together
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(80.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .clickable(onClick = onOpenTogether)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Together",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                        maxLines = 1,
                    )
                    Text(
                        text = "Rooms",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                    )
                }

                // Most Played (white contrast tile)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(80.dp)
                        .background(WatchDogsTokens.HudWhite)
                        .clickable(onClick = onPlayMostPlayed)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Most Played",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.DarkInk,
                        maxLines = 1,
                    )
                    Text(
                        text = "Top 100",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.DarkInk,
                        maxLines = 1,
                    )
                }
            }
        }

        item(key = "recent_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "RECENT SEARCH QUERIES",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
                if (recentQueries.isNotEmpty()) {
                    Text(
                        text = "CLEAR",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                        modifier = Modifier
                            .clickable(onClick = onClearRecentQueries)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
        }

        if (recentQueries.isEmpty()) {
            item(key = "recent_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .padding(12.dp),
                ) {
                    Text(
                        text = "No recent searches stored yet. Enter a query above to search local & streaming audio.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                }
            }
        } else {
            items(recentQueries, key = { it }) { itemQuery ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .clickable { onSelectQueryChip(itemQuery) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "⌕  $itemQuery",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "RUN",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchIdleTabStrip(
    selectedTab: SearchIdleTab,
    onSelectTab: (SearchIdleTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_idle_tabs"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SearchIdleTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 36.dp)
                    .background(if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.PanelFill)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                    )
                    .testTag("search_idle_tab_${tab.name}")
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tab.label.uppercase(),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = if (isSelected) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchQuerySuggestionStrip(
    suggestions: List<String>,
    onRunSuggestion: (String) -> Unit,
    onFillSuggestion: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_query_suggestions_strip"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "SUGGESTIONS",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(suggestions, key = { it }) { suggestion ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 34.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = suggestion,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable { onRunSuggestion(suggestion) }
                            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 28.dp, minHeight = 34.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .clickable { onFillSuggestion(suggestion) }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "↖",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchExploreContent(
    discoveryState: WatchDogsSearchDiscoveryState,
    onOpenMoodGenre: (BrowseEndpoint) -> Unit,
    onOpenMoodsAll: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenNewReleases: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewMode = resolveSearchDiscoveryViewMode(SearchIdleTab.EXPLORE, discoveryState)
    when (viewMode) {
        SearchDiscoveryViewMode.LOADING -> {
            SearchDiscoveryStatusBox(
                title = "LOADING EXPLORE NODES...",
                subtitle = "Fetching moods, genres, and new releases",
                actionLabel = null,
                onAction = null,
                modifier = modifier,
            )
            return
        }
        SearchDiscoveryViewMode.ERROR -> {
            SearchDiscoveryStatusBox(
                title = discoveryState.errorMessage ?: "EXPLORE SYNC FAILED",
                subtitle = "Check network connectivity and retry",
                actionLabel = "RETRY",
                onAction = onRetry,
                modifier = modifier,
            )
            return
        }
        SearchDiscoveryViewMode.EMPTY -> {
            SearchDiscoveryStatusBox(
                title = "NO EXPLORE ITEMS AVAILABLE",
                subtitle = "Retry loading moods and releases",
                actionLabel = "RETRY",
                onAction = onRetry,
                modifier = modifier,
            )
            return
        }
        SearchDiscoveryViewMode.CONTENT -> Unit
    }

    val moodRows = remember(discoveryState.moodAndGenres) { discoveryState.moodAndGenres.chunked(2) }
    val albumRows = remember(discoveryState.trendingAlbums) { discoveryState.trendingAlbums.take(6).chunked(2) }

    LazyColumn(
        modifier = modifier.testTag("search_explore_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        item(key = "explore_quick_links") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.CtOsCyan)
                        .clickable(onClick = onOpenCharts)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "CHARTS // TOP 100",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.DedSecMint)
                        .clickable(onClick = onOpenNewReleases)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "NEW RELEASES",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.DedSecMint,
                    )
                }
            }
        }

        if (moodRows.isNotEmpty()) {
            item(key = "explore_moods_header") {
                SearchDiscoverySectionHeader(
                    title = "MOODS & GENRES",
                    trailingLabel = "ALL >",
                    onTrailingClick = onOpenMoodsAll,
                )
            }

            items(
                items = moodRows,
                key = { pair -> pair.joinToString("_") { "${it.title}:${it.endpoint.browseId}:${it.endpoint.params}" } },
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pair.forEach { item ->
                        SearchMoodGenreTile(
                            title = item.title,
                            accentColor = selectWatchDogsMoodAccent(item.stripeColor),
                            onClick = { onOpenMoodGenre(item.endpoint) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (albumRows.isNotEmpty()) {
            item(key = "explore_albums_header") {
                SearchDiscoverySectionHeader(
                    title = "NEW RELEASE ALBUMS",
                    trailingLabel = "VIEW ALL >",
                    onTrailingClick = onOpenNewReleases,
                )
            }

            items(
                items = albumRows,
                key = { pair -> "explore_alb_${pair.joinToString("_") { it.archiveId }}" },
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pair.forEach { album ->
                        Box(modifier = Modifier.weight(1f)) {
                            SearchPhotoBackedCard(
                                tagLabel = "Album",
                                tagColor = WatchDogsTokens.CtOsCyan,
                                rightBadge = album.year?.toString() ?: "NEW",
                                title = album.album,
                                subtitle = album.artist,
                                artworkModel = resolveAlbumArtworkModel(
                                    thumbnailUrl = album.thumbnailUrl,
                                    fallbackAlbumId = album.albumId,
                                    targetDimPx = 544,
                                ),
                                onClick = { onOpenAlbum(album) },
                                onLongClick = {},
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSuggestionsContent(
    discoveryState: WatchDogsSearchDiscoveryState,
    activeTrackArchiveId: String?,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewMode = resolveSearchDiscoveryViewMode(SearchIdleTab.SUGGESTIONS, discoveryState)
    when (viewMode) {
        SearchDiscoveryViewMode.LOADING -> {
            SearchDiscoveryStatusBox(
                title = "BUILDING PERSONALIZED SUGGESTIONS...",
                subtitle = "Analyzing listening history and related artists",
                actionLabel = null,
                onAction = null,
                modifier = modifier,
            )
            return
        }
        SearchDiscoveryViewMode.ERROR -> {
            SearchDiscoveryStatusBox(
                title = discoveryState.errorMessage ?: "SUGGESTIONS UNAVAILABLE",
                subtitle = "Check network connectivity and retry",
                actionLabel = "RETRY",
                onAction = onRetry,
                modifier = modifier,
            )
            return
        }
        SearchDiscoveryViewMode.EMPTY -> {
            SearchDiscoveryStatusBox(
                title = "NO SUGGESTIONS READY YET",
                subtitle = "Play a few tracks or retry discovery sync",
                actionLabel = "RETRY",
                onAction = onRetry,
                modifier = modifier,
            )
            return
        }
        SearchDiscoveryViewMode.CONTENT -> Unit
    }

    val songs = remember(discoveryState.suggestedSongs) { discoveryState.suggestedSongs.take(8) }
    val artistRows = remember(discoveryState.suggestedArtists) { discoveryState.suggestedArtists.take(6).chunked(2) }
    val albumRows = remember(discoveryState.trendingAlbums) { discoveryState.trendingAlbums.take(6).chunked(2) }

    LazyColumn(
        modifier = modifier.testTag("search_suggestions_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        if (songs.isNotEmpty()) {
            item(key = "suggestions_songs_header") {
                SearchDiscoverySectionHeader(
                    title = "SUGGESTED SONGS",
                    trailingLabel = "${songs.size} TRACKS",
                )
            }

            items(songs.size, key = { idx -> "sug_song_${songs[idx].archiveId}" }) { index ->
                val track = songs[index]
                val isSelected = activeTrackArchiveId != null && track.archiveId == activeTrackArchiveId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .background(if (isSelected) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill)
                        .border(1.dp, if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke)
                        .combinedClickable(
                            onClick = { onPlayTracks(songs, index) },
                            onLongClick = { onOpenTrackMenu(track) },
                        )
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(WatchDogsTokens.GridLine),
                    ) {
                        TrackCoverImage(
                            track = track,
                            contentDescription = track.title,
                            targetDimPx = 300,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = track.title,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = if (isSelected) WatchDogsTokens.MutedLightText else WatchDogsTokens.OnSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (track.durationMs > 0L) formatDuration(track.durationMs) else "PLAY",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }

        if (artistRows.isNotEmpty()) {
            item(key = "suggestions_artists_header") {
                SearchDiscoverySectionHeader(
                    title = "SUGGESTED ARTISTS",
                    trailingLabel = "${discoveryState.suggestedArtists.size} ARTISTS",
                )
            }

            items(
                items = artistRows,
                key = { pair -> "sug_art_${pair.joinToString("_") { it.archiveId }}" },
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pair.forEach { artist ->
                        Box(modifier = Modifier.weight(1f)) {
                            SearchPhotoBackedCard(
                                tagLabel = "Artist",
                                tagColor = WatchDogsTokens.DedSecMint,
                                rightBadge = "YT",
                                title = artist.artist,
                                subtitle = artist.subscriberCountText ?: "Artist",
                                artworkModel = resolveAlbumArtworkModel(
                                    thumbnailUrl = artist.thumbnailUrl,
                                    fallbackAlbumId = artist.fallbackAlbumId,
                                    targetDimPx = 544,
                                ),
                                onClick = { onOpenArtist(artist) },
                                onLongClick = {},
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (albumRows.isNotEmpty()) {
            item(key = "suggestions_albums_header") {
                SearchDiscoverySectionHeader(
                    title = "TRENDING & TOP ALBUMS",
                    trailingLabel = "${discoveryState.trendingAlbums.size} ALBUMS",
                )
            }

            items(
                items = albumRows,
                key = { pair -> "sug_alb_${pair.joinToString("_") { it.archiveId }}" },
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pair.forEach { album ->
                        Box(modifier = Modifier.weight(1f)) {
                            SearchPhotoBackedCard(
                                tagLabel = "Album",
                                tagColor = WatchDogsTokens.CtOsCyan,
                                rightBadge = album.year?.toString() ?: "TOP",
                                title = album.album,
                                subtitle = album.artist,
                                artworkModel = resolveAlbumArtworkModel(
                                    thumbnailUrl = album.thumbnailUrl,
                                    fallbackAlbumId = album.albumId,
                                    targetDimPx = 544,
                                ),
                                onClick = { onOpenAlbum(album) },
                                onLongClick = {},
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchDiscoverySectionHeader(
    title: String,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = if (onTrailingClick != null) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                modifier = if (onTrailingClick != null) {
                    Modifier
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun SearchMoodGenreTile(
    title: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor),
        )
        Text(
            text = title.uppercase(),
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            color = WatchDogsTokens.HudWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}

@Composable
private fun SearchDiscoveryStatusBox(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.HudWhite,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 72.dp, minHeight = 36.dp)
                        .background(WatchDogsTokens.CtOsCyan)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.DarkInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchShortcutSquareTile(
    topLabel: String,
    bottomLabel: String,
    borderColor: Color,
    topLabelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .height(80.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = topLabel,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            color = topLabelColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            centerContent()
        }
        Text(
            text = bottomLabel,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            color = WatchDogsTokens.HudWhite,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchResultGridCard(
    card: SearchResultCardModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    when (card) {
        is SearchResultCardModel.Track -> {
            if (card.isSelected) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .border(2.dp, WatchDogsTokens.CtOsCyan)
                        .background(WatchDogsTokens.PanelElevatedFill)
                        .combinedClickable(onClick = onClick, onLongClick = onLongClick),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        TrackCoverImage(
                            track = card.track,
                            contentDescription = card.track.title,
                            targetDimPx = 544,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.55f)),
                        )
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(WatchDogsTokens.HudWhite)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Selected Song",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.sp,
                                    color = WatchDogsTokens.DarkInk,
                                )
                                Box(
                                    modifier = Modifier
                                        .background(WatchDogsTokens.CtOsCyan)
                                        .padding(horizontal = 4.dp),
                                ) {
                                    Text(
                                        text = "▶",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        color = WatchDogsTokens.DarkInk,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .background(WatchDogsTokens.CtOsCyan)
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = card.track.title,
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    color = WatchDogsTokens.DarkInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(WatchDogsTokens.PanelFill.copy(alpha = 0.9f))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = card.sourceLabel,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    color = WatchDogsTokens.DedSecMint,
                                )
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(8.dp)
                                        .background(WatchDogsTokens.TelemetryFill)
                                        .watchDogsSketchHatch(WatchDogsTokens.CtOsCyan, spacing = 4.dp, strokeWidth = 1.5.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                SearchPhotoBackedCard(
                    tagLabel = if (card.isVideo) "Video" else "Track",
                    tagColor = if (card.isVideo) WatchDogsTokens.CtOsCyan else WatchDogsTokens.DedSecMint,
                    rightBadge = card.durationBadge,
                    title = card.track.title,
                    subtitle = "${card.track.artist} • ${card.sourceLabel}",
                    artworkModel = null,
                    trackEntity = card.track,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
            }
        }

        is SearchResultCardModel.Artist -> {
            SearchPhotoBackedCard(
                tagLabel = "Artist",
                tagColor = WatchDogsTokens.CtOsCyan,
                rightBadge = card.sourceBadge,
                title = card.summary.artist,
                subtitle = card.subtitle,
                artworkModel = resolveAlbumArtworkModel(
                    thumbnailUrl = card.summary.thumbnailUrl,
                    fallbackAlbumId = card.summary.fallbackAlbumId,
                    targetDimPx = 544,
                ),
                onClick = onClick,
                onLongClick = onLongClick,
            )
        }

        is SearchResultCardModel.Album -> {
            SearchPhotoBackedCard(
                tagLabel = "Album",
                tagColor = WatchDogsTokens.CtOsCyan,
                rightBadge = card.yearOrTag,
                title = card.summary.album,
                subtitle = card.subtitle,
                artworkModel = resolveAlbumArtworkModel(
                    thumbnailUrl = card.summary.thumbnailUrl,
                    fallbackAlbumId = card.summary.albumId,
                    targetDimPx = 544,
                ),
                onClick = onClick,
                onLongClick = onLongClick,
            )
        }

        is SearchResultCardModel.Playlist -> {
            SearchSplitBarMediaCard(
                artworkModel = card.summary.thumbnailUrl,
                leftMetric = card.metricBadge,
                rightTag = card.tagBadge,
                rightTagColor = WatchDogsTokens.CtOsCyan,
                title = card.summary.name,
                onClick = onClick,
            )
        }

        is SearchResultCardModel.Podcast -> {
            SearchSplitBarMediaCard(
                artworkModel = card.summary.thumbnailUrl,
                leftMetric = card.metricBadge,
                rightTag = card.tagBadge,
                rightTagColor = WatchDogsTokens.DedSecMint,
                title = card.summary.title,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun SearchPhotoBackedCard(
    tagLabel: String,
    tagColor: Color,
    rightBadge: String,
    title: String,
    subtitle: String,
    artworkModel: Any?,
    trackEntity: TrackEntity? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (trackEntity != null) {
            TrackCoverImage(
                track = trackEntity,
                contentDescription = title,
                targetDimPx = 544,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (artworkModel != null) {
            HighResArtworkImage(
                model = artworkModel,
                contentDescription = title,
                targetDimPx = 544,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            WatchDogsTokens.PanelFill.copy(alpha = 0.2f),
                            WatchDogsTokens.TelemetryFill.copy(alpha = 0.88f),
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.PanelFill.copy(alpha = 0.9f))
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tagLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = tagColor,
                )
                Box(
                    modifier = Modifier
                        .background(WatchDogsTokens.HudWhite)
                        .padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = rightBadge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.DarkInk,
                    )
                }
            }

            Column(modifier = Modifier.padding(6.dp)) {
                Text(
                    text = title,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    color = WatchDogsTokens.HudWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchSplitBarMediaCard(
    artworkModel: String?,
    leftMetric: String,
    rightTag: String,
    rightTagColor: Color,
    title: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(WatchDogsTokens.GridLine, WatchDogsTokens.PanelFill)),
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (!artworkModel.isNullOrBlank()) {
                HighResArtworkImage(
                    model = artworkModel,
                    contentDescription = title,
                    targetDimPx = 544,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(WatchDogsTokens.SignalOrange)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = leftMetric,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .background(rightTagColor)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = rightTag,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.DarkInk,
                    )
                }
            }
        }

        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = WatchDogsTokens.HudWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(6.dp),
        )
    }
}

@Composable
fun AudioRecognitionPanel(
    state: AudioRecognitionUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onPermissionDenied: (Boolean) -> Unit,
    onSearchMatch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingStartAfterGrant by rememberSaveable { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            if (pendingStartAfterGrant) {
                pendingStartAfterGrant = false
                onStart()
            }
        } else {
            pendingStartAfterGrant = false
            onPermissionDenied(false)
        }
    }

    val requestOrToggle = {
        if (state.phase == AudioRecognitionPhase.LISTENING || state.phase == AudioRecognitionPhase.PROCESSING) {
            onCancel()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onStart()
            } else {
                pendingStartAfterGrant = true
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val isScanning = state.phase == AudioRecognitionPhase.LISTENING || state.phase == AudioRecognitionPhase.PROCESSING
    val pulseTransition = rememberInfiniteTransition(label = "audio_id_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isScanning) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val phaseTag = when (state.phase) {
        AudioRecognitionPhase.IDLE -> "STANDBY"
        AudioRecognitionPhase.LISTENING -> "SCANNING"
        AudioRecognitionPhase.PROCESSING -> "MATCHING"
        AudioRecognitionPhase.MATCHED -> "IDENTIFIED"
        AudioRecognitionPhase.ERROR -> "NO MATCH"
    }
    val headline = when (state.phase) {
        AudioRecognitionPhase.IDLE -> "TAP TO LISTEN"
        AudioRecognitionPhase.LISTENING -> "LISTENING"
        AudioRecognitionPhase.PROCESSING -> "PROCESSING"
        AudioRecognitionPhase.MATCHED -> state.matchedTitle ?: "MATCH FOUND"
        AudioRecognitionPhase.ERROR -> "RETRY SCAN"
    }
    val ringColor = when (state.phase) {
        AudioRecognitionPhase.ERROR -> WatchDogsTokens.SignalOrange
        AudioRecognitionPhase.MATCHED -> WatchDogsTokens.DedSecMint
        else -> WatchDogsTokens.CtOsCyan
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill)
            .padding(12.dp)
            .testTag("audio_recognition_panel"),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "AUDIO RECOGNITION",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                    .background(WatchDogsTokens.PanelElevatedFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .testTag("audio_id_back_button")
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "BACK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.HudWhite,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .scale(pulseScale)
                    .rotate(45f)
                    .background(WatchDogsTokens.PanelFill)
                    .border(2.dp, ringColor)
                    .testTag("audio_id_scanner_diamond")
                    .clickable(onClick = requestOrToggle),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .border(
                            1.dp,
                            if (state.phase == AudioRecognitionPhase.ERROR) WatchDogsTokens.SignalOrange else WatchDogsTokens.DedSecMint,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .rotate(-45f)
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = phaseTag,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = if (state.phase == AudioRecognitionPhase.ERROR) WatchDogsTokens.SignalOrange else WatchDogsTokens.DedSecMint,
                        )
                        Text(
                            text = headline,
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = WatchDogsTokens.HudWhite,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Text(
                text = state.statusMessage,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                textAlign = TextAlign.Center,
            )
        }

        val footerQuery = state.searchQuery ?: state.lastMatchedSearchQuery
        val footerLabel = when {
            state.phase == AudioRecognitionPhase.MATCHED && state.matchedTitle != null ->
                "${state.matchedTitle} - ${state.matchedArtist.orEmpty()}".trim(' ', '-')
            !state.lastMatchedLabel.isNullOrBlank() -> "Last: ${state.lastMatchedLabel}"
            else -> "No recent acoustic matches"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = footerLabel,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = WatchDogsTokens.HudWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!footerQuery.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 36.dp)
                        .clickable { onSearchMatch(footerQuery) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "PLAY",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }
    }
}
