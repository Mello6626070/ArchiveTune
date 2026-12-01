package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.Artist
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.pages.ChartsPage
import moe.rukamori.archivetune.ui.screens.ChartsScreenViewMode
import moe.rukamori.archivetune.ui.screens.buildChartMediaCards
import moe.rukamori.archivetune.ui.screens.resolveChartSongRankBadge
import moe.rukamori.archivetune.ui.screens.resolveChartsScreenViewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChartsScreenTest {
    @Test
    fun resolveChartsScreenViewMode_distinguishesLoadingErrorEmptyAndContent() {
        val populatedPage =
            ChartsPage(
                sections =
                    listOf(
                        ChartsPage.ChartSection(
                            title = "Trending",
                            items =
                                listOf(
                                    SongItem(
                                        id = "s1",
                                        title = "Song 1",
                                        artists = listOf(Artist("Artist", "UC1")),
                                        thumbnail = "https://img.example/s1.jpg",
                                    ),
                                ),
                            chartType = ChartsPage.ChartType.TRENDING,
                        ),
                    ),
                continuation = null,
            )
        val emptyPage = ChartsPage(sections = emptyList(), continuation = null)

        assertEquals(
            ChartsScreenViewMode.LOADING,
            resolveChartsScreenViewMode(chartsPage = null, isLoading = true, error = null),
        )
        assertEquals(
            ChartsScreenViewMode.LOADING,
            resolveChartsScreenViewMode(chartsPage = null, isLoading = false, error = null),
        )
        assertEquals(
            ChartsScreenViewMode.ERROR,
            resolveChartsScreenViewMode(chartsPage = null, isLoading = false, error = "Failed to load charts"),
        )
        assertEquals(
            ChartsScreenViewMode.EMPTY,
            resolveChartsScreenViewMode(chartsPage = emptyPage, isLoading = false, error = null),
        )
        assertEquals(
            ChartsScreenViewMode.CONTENT,
            resolveChartsScreenViewMode(chartsPage = populatedPage, isLoading = false, error = null),
        )
        assertEquals(
            ChartsScreenViewMode.CONTENT,
            resolveChartsScreenViewMode(chartsPage = populatedPage, isLoading = true, error = "Transient error"),
        )
    }

    @Test
    fun resolveChartSongRankBadge_prefersExplicitChartPositionAndZeroPads() {
        val ranked =
            SongItem(
                id = "s1",
                title = "Track 1",
                artists = emptyList(),
                chartPosition = 3,
                thumbnail = "https://img.example/1.jpg",
            )
        val unranked =
            SongItem(
                id = "s2",
                title = "Track 2",
                artists = emptyList(),
                chartPosition = null,
                thumbnail = "https://img.example/2.jpg",
            )

        assertEquals("#03", resolveChartSongRankBadge(ranked, index = 9))
        assertEquals("#01", resolveChartSongRankBadge(unranked, index = 0))
        assertEquals("#12", resolveChartSongRankBadge(unranked, index = 11))
    }

    @Test
    fun buildChartMediaCards_mapsPlaylistsAlbumsArtistsAndPodcastsWithDeduplication() {
        val playlist =
            PlaylistItem(
                id = "PL_1",
                title = "Trending 20",
                author = Artist("YouTube Charts", null),
                songCountText = "Chart • YouTube Charts",
                thumbnail = "https://img.example/pl1.jpg",
                playEndpoint = null,
                shuffleEndpoint = null,
                radioEndpoint = null,
            )
        val artist =
            ArtistItem(
                id = "UC_1",
                title = "Uncle Dags",
                thumbnail = "https://img.example/art1.jpg",
                shuffleEndpoint = null,
                radioEndpoint = null,
                subscriberCountText = "238K subscribers",
            )
        val album =
            AlbumItem(
                browseId = "MPREb_1",
                playlistId = "OLAK5_1",
                title = "OutRun",
                artists = listOf(Artist("Kavinsky", "UC_kav")),
                year = 2013,
                thumbnail = "https://img.example/alb1.jpg",
            )
        val podcast =
            PodcastItem(
                browseId = "MPSP_1",
                playlistId = "PL_pod",
                title = "Tech Cast",
                author = Artist("Host", null),
                thumbnail = "https://img.example/pod1.jpg",
            )

        val cards =
            buildChartMediaCards(
                items = listOf(playlist, playlist, artist, album, podcast),
                showRanks = true,
            )

        assertEquals(4, cards.size)

        assertEquals("PL_1", cards[0].id)
        assertEquals("CHART", cards[0].kindBadge)
        assertEquals("#01", cards[0].rankBadge)
        assertEquals("Chart • YouTube Charts", cards[0].subtitle)

        assertEquals("UC_1", cards[1].id)
        assertEquals("ARTIST", cards[1].kindBadge)
        assertEquals("#02", cards[1].rankBadge)
        assertEquals("238K subscribers", cards[1].subtitle)

        assertEquals("MPREb_1", cards[2].id)
        assertEquals("ALBUM", cards[2].kindBadge)
        assertEquals("Kavinsky", cards[2].subtitle)

        assertEquals("MPSP_1", cards[3].id)
        assertEquals("PODCAST", cards[3].kindBadge)
        assertEquals("Host", cards[3].subtitle)

        val unranked = buildChartMediaCards(listOf(playlist), showRanks = false)
        assertNull(unranked.single().rankBadge)
    }
}
