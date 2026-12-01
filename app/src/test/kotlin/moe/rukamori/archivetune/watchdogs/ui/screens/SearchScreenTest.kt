package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.innertube.models.BrowseEndpoint
import moe.rukamori.archivetune.innertube.pages.MoodAndGenres
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.PodcastSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.WatchDogsSearchDiscoveryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchScreenTest {
    @Test
    fun searchCategoriesAndScopes_matchLockedLayoutWithoutLoreOrSlashes() {
        assertEquals(
            listOf("All", "Songs", "Albums", "Artists", "Videos", "Playlists", "Podcasts"),
            SearchResultCategory.entries.map { it.label },
        )
        assertEquals(
            listOf("ALL", "YT", "LOC"),
            SearchScope.entries.map { it.label },
        )
        assertEquals(SearchScope.YOUTUBE, SearchScope.ALL.next())
        assertEquals(SearchScope.LOCAL, SearchScope.YOUTUBE.next())
        assertEquals(SearchScope.ALL, SearchScope.LOCAL.next())

        assertEquals(
            listOf("History", "Moods", "Stats", "Charts", "Online Stream Radio", "Together", "Most Played"),
            SearchIdleModule.entries.map { it.tag },
        )
        assertEquals(2, SearchIdleModule.ONLINE_RADIO.spanColumns)
    }

    @Test
    fun buildSearchResultCards_filtersByScopeAndCategoryAndHighlightsSelectedTrack() {
        val localSongs = listOf(
            sampleTrack(1L, "Veridis Quo", "Daft Punk", isLocal = true, mime = "audio/flac"),
            sampleTrack(2L, "Genesis", "Justice", isLocal = true, mime = "audio/mp3"),
        )
        val onlineSongs = listOf(
            sampleTrack(3L, "Instant Crush", "Daft Punk", isLocal = false, mime = "audio/opus"),
        )
        val onlineVideos = listOf(
            sampleTrack(4L, "Around The World (Official Video)", "Daft Punk", isLocal = false, mime = "video/mp4"),
        )
        val localAlbums = listOf(
            AlbumSummary(albumId = 10L, album = "Discovery", artist = "Daft Punk", trackCount = 14, archiveId = "alb_10", year = 2001),
        )
        val onlineArtists = listOf(
            ArtistSummary(artist = "Daft Punk", trackCount = 0, archiveId = "UC_daft", subscriberCountText = "14.2M LISTENERS"),
        )
        val onlinePlaylists = listOf(
            PlaylistSummary(id = 20L, name = "Alive 2007 Live", trackCount = 35, archiveId = "pl_20", isLocal = false),
        )
        val podcasts = listOf(
            PodcastSummary(id = 30L, browseId = "pod_30", title = "RAM Retrospective", author = "Synth Cast"),
        )

        val allCards = buildSearchResultCards(
            query = "daft",
            scope = SearchScope.ALL,
            category = SearchResultCategory.ALL,
            localTracks = localSongs,
            localAlbums = localAlbums,
            localArtists = emptyList(),
            localPlaylists = emptyList(),
            localPodcasts = emptyList(),
            onlineBucket = SearchBucketData(
                songs = onlineSongs,
                videos = onlineVideos,
                albums = emptyList(),
                artists = onlineArtists,
                playlists = onlinePlaylists,
                podcasts = podcasts,
            ),
            activeTrackArchiveId = "track_1",
        )

        assertTrue(allCards.any { it is SearchResultCardModel.Artist })
        assertTrue(allCards.any { it is SearchResultCardModel.Album })
        assertTrue(allCards.any { it is SearchResultCardModel.Playlist })
        val selectedTrackCard = allCards.filterIsInstance<SearchResultCardModel.Track>().first { it.track.archiveId == "track_1" }
        assertTrue(selectedTrackCard.isSelected)
        assertEquals("LOCAL FLAC", selectedTrackCard.sourceLabel)

        val localOnlySongs = buildSearchResultCards(
            query = "daft",
            scope = SearchScope.LOCAL,
            category = SearchResultCategory.SONGS,
            localTracks = localSongs,
            localAlbums = localAlbums,
            localArtists = emptyList(),
            localPlaylists = emptyList(),
            localPodcasts = emptyList(),
            onlineBucket = SearchBucketData(songs = onlineSongs),
            activeTrackArchiveId = null,
        )
        assertEquals(listOf("Veridis Quo"), localOnlySongs.filterIsInstance<SearchResultCardModel.Track>().map { it.track.title })

        val ytPodcasts = buildSearchResultCards(
            query = "ram",
            scope = SearchScope.YOUTUBE,
            category = SearchResultCategory.PODCASTS,
            localTracks = localSongs,
            localAlbums = emptyList(),
            localArtists = emptyList(),
            localPlaylists = emptyList(),
            localPodcasts = emptyList(),
            onlineBucket = SearchBucketData(podcasts = podcasts),
            activeTrackArchiveId = null,
        )
        assertEquals(1, ytPodcasts.size)
        val pod = ytPodcasts.first() as SearchResultCardModel.Podcast
        assertEquals("RAM Retrospective", pod.summary.title)
        assertEquals("POD", pod.tagBadge)

        allCards.filterIsInstance<SearchResultCardModel.Track>().forEach { card ->
            assertFalse(card.sourceLabel.contains("//"))
            assertFalse(card.sourceLabel.contains("DedSec", ignoreCase = true))
            assertFalse(card.sourceLabel.contains("ctOS", ignoreCase = true))
        }
    }

    @Test
    fun searchIdleTabsAndSectionPlan_exposeShortcutsExploreAndSuggestions() {
        assertEquals(
            listOf("Shortcuts", "Explore", "Suggestions"),
            SearchIdleTab.entries.map { it.label },
        )

        val emptyDiscovery = WatchDogsSearchDiscoveryState()
        val loadingDiscovery = WatchDogsSearchDiscoveryState(isLoading = true)
        val errorDiscovery = WatchDogsSearchDiscoveryState(errorMessage = "Network error")
        val populatedDiscovery = WatchDogsSearchDiscoveryState(
            moodAndGenres = listOf(
                MoodAndGenres.Item(
                    title = "Electronic",
                    stripeColor = 1L,
                    endpoint = BrowseEndpoint("FEmusic_moods", "elec"),
                ),
            ),
            suggestedSongs = listOf(sampleTrack(1L, "Veridis Quo", "Daft Punk", isLocal = false, mime = "audio/opus")),
            suggestedArtists = listOf(ArtistSummary("Daft Punk", 0, archiveId = "UC_daft")),
            trendingAlbums = listOf(AlbumSummary(10L, "Discovery", "Daft Punk", 14, archiveId = "MPREb_10")),
        )

        assertEquals(
            SearchDiscoveryViewMode.CONTENT,
            resolveSearchDiscoveryViewMode(SearchIdleTab.SHORTCUTS, emptyDiscovery),
        )
        assertEquals(
            SearchDiscoveryViewMode.LOADING,
            resolveSearchDiscoveryViewMode(SearchIdleTab.EXPLORE, loadingDiscovery),
        )
        assertEquals(
            SearchDiscoveryViewMode.ERROR,
            resolveSearchDiscoveryViewMode(SearchIdleTab.SUGGESTIONS, errorDiscovery),
        )
        assertEquals(
            SearchDiscoveryViewMode.EMPTY,
            resolveSearchDiscoveryViewMode(SearchIdleTab.EXPLORE, emptyDiscovery),
        )
        assertEquals(
            SearchDiscoveryViewMode.CONTENT,
            resolveSearchDiscoveryViewMode(SearchIdleTab.EXPLORE, populatedDiscovery),
        )
        assertEquals(
            SearchDiscoveryViewMode.CONTENT,
            resolveSearchDiscoveryViewMode(SearchIdleTab.SUGGESTIONS, populatedDiscovery),
        )
    }

    @Test
    fun buildMoodGenreBrowseRoute_encodesBrowseIdAndOptionalParams() {
        assertEquals(
            "youtube_browse/FEmusic_moods?params=abc%20123",
            buildMoodGenreBrowseRoute(BrowseEndpoint("FEmusic_moods", "abc 123")),
        )
        assertEquals(
            "youtube_browse/FEmusic_charts",
            buildMoodGenreBrowseRoute(BrowseEndpoint("FEmusic_charts", null)),
        )
    }

    private fun sampleTrack(
        id: Long,
        title: String,
        artist: String,
        isLocal: Boolean,
        mime: String,
    ): TrackEntity = TrackEntity(
        id = id,
        title = title,
        artist = artist,
        album = "Discovery",
        albumId = 10L,
        durationMs = 240_000L,
        contentUri = "",
        filePath = "",
        folderPath = "/",
        folderName = "Music",
        mimeType = mime,
        bitrateKbps = 900,
        dateAddedSec = id,
        archiveId = "track_$id",
        isLocal = isLocal,
    )
}
