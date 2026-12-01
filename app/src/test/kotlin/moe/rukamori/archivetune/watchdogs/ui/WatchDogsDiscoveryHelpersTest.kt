package moe.rukamori.archivetune.watchdogs.ui

import com.google.common.collect.ImmutableList
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.Artist
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.BrowseEndpoint
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.pages.ChartsPage
import moe.rukamori.archivetune.innertube.pages.MoodAndGenres
import moe.rukamori.archivetune.search.SearchDiscoveryUiModel
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsDiscoveryHelpersTest {
    @Test
    fun splitChartsPageTracks_separatesTopMusicVideosAndDeduplicates() {
        val songA = sampleSongItem(id = "s1", title = "Track Alpha")
        val songB = sampleSongItem(id = "s2", title = "Track Beta")
        val songADup = sampleSongItem(id = "s1", title = "Track Alpha Dup")
        val videoA = sampleSongItem(id = "v1", title = "Video One")
        val videoB = sampleSongItem(id = "v2", title = "Video Two")

        val page = ChartsPage(
            sections = listOf(
                ChartsPage.ChartSection(
                    title = "Trending",
                    items = listOf(songA, songB),
                    chartType = ChartsPage.ChartType.TRENDING,
                ),
                ChartsPage.ChartSection(
                    title = "Top songs",
                    items = listOf(songADup),
                    chartType = ChartsPage.ChartType.TOP,
                ),
                ChartsPage.ChartSection(
                    title = "Top music videos",
                    items = listOf(videoA, videoB, videoA),
                    chartType = ChartsPage.ChartType.TOP,
                ),
            ),
            continuation = null,
        )

        val (tracks, videos) = splitChartsPageTracks(page)
        assertEquals(listOf("s1", "s2"), tracks.map { it.archiveId })
        assertEquals(listOf("v1", "v2"), videos.map { it.archiveId })

        val (emptyTracks, emptyVideos) = splitChartsPageTracks(null)
        assertTrue(emptyTracks.isEmpty())
        assertTrue(emptyVideos.isEmpty())
    }

    @Test
    fun mergeQuerySuggestions_filtersHistoryDeduplicatesAndCapsToMaxCount() {
        val merged = mergeQuerySuggestions(
            query = "daft",
            historyQueries = listOf("Daft Punk", "Justice", "daft punk alive", "daft"),
            remoteSuggestions = listOf("daft punk", "daft punk instant crush", "   ", "daft punk discovery", "daft punk ram", "daft punk homework", "daft punk remix", "daft punk live"),
            maxCount = 6,
        )

        assertEquals(
            listOf(
                "Daft Punk",
                "daft punk alive",
                "daft punk instant crush",
                "daft punk discovery",
                "daft punk ram",
                "daft punk homework",
            ),
            merged,
        )
        assertFalse(merged.any { it.equals("daft", ignoreCase = true) })
        assertTrue(mergeQuerySuggestions("  ", listOf("Daft Punk"), listOf("daft punk")).isEmpty())
    }

    @Test
    fun mapSearchDiscoveryUiModel_mapsMoodsSongsArtistsAndAlbums() {
        val mood = MoodAndGenres.Item(
            title = "Synthwave",
            stripeColor = 0xFF25E2FFL,
            endpoint = BrowseEndpoint(browseId = "FEmusic_moods_and_genres_category", params = "synth"),
        )
        val uiModel = SearchDiscoveryUiModel(
            moodAndGenres = ImmutableList.of(mood),
            suggestedSongs = ImmutableList.of(sampleSongItem("sg1", "Nightcall")),
            trendingAlbums = ImmutableList.of(
                AlbumItem(
                    browseId = "MPREb_1",
                    playlistId = "OLAK5_1",
                    title = "OutRun",
                    artists = listOf(Artist("Kavinsky", "UC1")),
                    year = 2013,
                    thumbnail = "https://img.example/outrun.jpg",
                ),
            ),
            suggestedArtists = ImmutableList.of(
                ArtistItem(
                    id = "UC2",
                    title = "Carpenter Brut",
                    thumbnail = "https://img.example/cb.jpg",
                    shuffleEndpoint = null,
                    radioEndpoint = null,
                    monthlyListenerCountText = "1.1M monthly listeners",
                ),
            ),
        )

        val state = mapSearchDiscoveryUiModel(uiModel)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertTrue(state.hasContent)
        assertEquals(listOf("Synthwave"), state.moodAndGenres.map { it.title })
        assertEquals(listOf("sg1"), state.suggestedSongs.map { it.archiveId })
        assertEquals(listOf("UC2"), state.suggestedArtists.map { it.archiveId })
        assertEquals(listOf("MPREb_1"), state.trendingAlbums.map { it.archiveId })
        assertFalse(WatchDogsSearchDiscoveryState().hasContent)
    }

    @Test
    fun buildForYouFeedTracks_preservesPriorityOrderAndDeduplicates() {
        val forgotten = listOf(sampleTrack("a", "Forgotten 1"), sampleTrack("b", "Forgotten 2"))
        val ytFeed = listOf(sampleTrack("b", "YT Dup"), sampleTrack("c", "YT Mix"))
        val mostPlayed = listOf(sampleTrack("d", "Most Played"))
        val all = listOf(sampleTrack("a", "All Dup"), sampleTrack("e", "Local Song"))

        val result = buildForYouFeedTracks(
            forgottenFavorites = forgotten,
            ytFeedTracks = ytFeed,
            mostPlayedSongs = mostPlayed,
            allSongs = all,
        )

        assertEquals(listOf("a", "b", "c", "d", "e"), result.map { it.archiveId })
    }

    private fun sampleSongItem(id: String, title: String) = SongItem(
        id = id,
        title = title,
        artists = listOf(Artist("Artist", "UC_art")),
        thumbnail = "https://img.example/$id.jpg",
    )

    private fun sampleTrack(archiveId: String, title: String) = TrackEntity(
        id = archiveId.hashCode().toLong(),
        title = title,
        artist = "Artist",
        album = "Album",
        albumId = 1L,
        durationMs = 180_000L,
        contentUri = "",
        filePath = "",
        folderPath = "/",
        folderName = "Music",
        mimeType = "audio/flac",
        bitrateKbps = 900,
        dateAddedSec = 1L,
        archiveId = archiveId,
    )
}
