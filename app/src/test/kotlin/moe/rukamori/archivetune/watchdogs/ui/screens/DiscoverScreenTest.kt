package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverScreenTest {
    @Test
    fun discoverBentoModules_defineLockedLayoutOrderAndLabels() {
        val modules = DiscoverBentoModule.entries
        assertEquals(6, modules.size)

        assertEquals("SPEED DIAL", modules[0].tag)
        assertEquals("Pinned Mix", modules[0].title)
        assertEquals(2, modules[0].spanColumns)

        assertEquals("CHARTS", modules[1].tag)
        assertEquals("TOP 100", modules[1].title)
        assertEquals(1, modules[1].spanColumns)

        assertEquals("MOODS", modules[2].tag)
        assertEquals("GENRES", modules[2].title)
        assertEquals(1, modules[2].spanColumns)

        assertEquals("NEW RELEASES", modules[3].tag)
        assertEquals("Fresh Drops", modules[3].title)
        assertEquals(2, modules[3].spanColumns)

        assertEquals("TOGETHER", modules[4].tag)
        assertEquals("SYNC ROOM", modules[4].title)
        assertEquals(1, modules[4].spanColumns)

        assertEquals("RECOGNIZE", modules[5].tag)
        assertEquals("AUDIO ID", modules[5].title)
        assertEquals(1, modules[5].spanColumns)
    }

    @Test
    fun buildDiscoverMediaCards_mergesOnlineAndLocalWithoutLoreOrSlashes() {
        val ytPlaylists = listOf(
            PlaylistSummary(
                id = 1L,
                name = "Synthwave Supermix",
                trackCount = 24,
                archiveId = "yt_pl_1",
                isLocal = false,
            ),
        )
        val ytAlbums = listOf(
            AlbumSummary(
                albumId = 2L,
                album = "Late Night Drive",
                artist = "Kavinsky",
                trackCount = 16,
                archiveId = "yt_alb_2",
            ),
        )
        val localPlaylists = listOf(
            PlaylistSummary(
                id = 3L,
                name = "Forgotten Favorites",
                trackCount = 50,
                archiveId = "loc_pl_3",
                isLocal = true,
            ),
        )

        val cards = buildDiscoverMediaCards(
            ytPlaylists = ytPlaylists,
            ytAlbums = ytAlbums,
            localPlaylists = localPlaylists,
            localAlbums = emptyList(),
            activeId = "yt_pl_1",
        )

        assertEquals(3, cards.size)

        assertEquals("Synthwave Supermix", cards[0].title)
        assertEquals("24 tracks", cards[0].metricBadge)
        assertEquals("YT MIX", cards[0].kindBadge)
        assertTrue(cards[0].isHighlighted)

        assertEquals("Late Night Drive", cards[1].title)
        assertEquals("16 tracks", cards[1].metricBadge)
        assertEquals("ALBUM", cards[1].kindBadge)
        assertFalse(cards[1].isHighlighted)

        assertEquals("Forgotten Favorites", cards[2].title)
        assertEquals("50 tracks", cards[2].metricBadge)
        assertEquals("LOCAL", cards[2].kindBadge)

        cards.forEach { card ->
            assertFalse(card.title.contains("//"))
            assertFalse(card.title.contains("\uD83D\uDCCD"))
            assertFalse(card.title.contains("DedSec", ignoreCase = true))
            assertFalse(card.kindBadge.contains("SCOUT", ignoreCase = true))
        }
    }

    @Test
    fun selectDiscoverFeedTracks_filtersBySelectedSubTab() {
        val ytTracks = listOf(
            sampleTrack(id = 1L, title = "Resonance", isFavorite = false, playCount = 3),
            sampleTrack(id = 2L, title = "Nightcall", isFavorite = true, playCount = 12),
        )
        val localSongs = listOf(
            sampleTrack(id = 3L, title = "Genesis", isFavorite = true, playCount = 25),
            sampleTrack(id = 4L, title = "Voyager", isFavorite = false, playCount = 8),
        )

        val quickPicks = selectDiscoverFeedTracks(
            subTab = DiscoverSubTab.QUICK_PICKS,
            ytFeedTracks = ytTracks,
            allSongs = localSongs,
        )
        assertEquals(listOf("Resonance", "Nightcall"), quickPicks.map { it.title })

        val forYou = selectDiscoverFeedTracks(
            subTab = DiscoverSubTab.FOR_YOU,
            ytFeedTracks = ytTracks,
            allSongs = localSongs,
        )
        assertEquals(listOf("Genesis", "Nightcall"), forYou.take(2).map { it.title })

        val charts = selectDiscoverFeedTracks(
            subTab = DiscoverSubTab.CHARTS,
            ytFeedTracks = ytTracks,
            allSongs = localSongs,
        )
        assertEquals(listOf("Genesis", "Nightcall", "Voyager", "Resonance"), charts.map { it.title })
    }

    @Test
    fun buildDiscoverTabPlan_switchesLayoutAndFeedsPerSubTab() {
        val quickPicks = listOf(sampleTrack(id = 10L, title = "Quick Pick 1", isFavorite = false, playCount = 1))
        val forYou = listOf(sampleTrack(id = 20L, title = "For You 1", isFavorite = true, playCount = 5))
        val charts = listOf(sampleTrack(id = 30L, title = "Chart 1", isFavorite = false, playCount = 99))
        val chartVideos = listOf(sampleTrack(id = 40L, title = "Chart Video 1", isFavorite = false, playCount = 50))
        val ytFeed = listOf(sampleTrack(id = 50L, title = "YT Feed", isFavorite = false, playCount = 2))
        val localSongs = listOf(sampleTrack(id = 60L, title = "Local Fallback", isFavorite = false, playCount = 3))
        val newReleases = listOf(
            AlbumSummary(
                albumId = 70L,
                album = "Fresh Album",
                artist = "Synth Artist",
                trackCount = 10,
                archiveId = "MPREb_fresh",
                year = 2026,
            ),
        )

        val quickPicksPlan = buildDiscoverTabPlan(
            subTab = DiscoverSubTab.QUICK_PICKS,
            quickPickTracks = quickPicks,
            forYouTracks = forYou,
            chartTracks = charts,
            chartVideoTracks = chartVideos,
            ytFeedTracks = ytFeed,
            allSongs = localSongs,
            newReleaseAlbums = newReleases,
        )
        assertTrue(quickPicksPlan.showBentoLauncher)
        assertFalse(quickPicksPlan.showMixCards)
        assertFalse(quickPicksPlan.showFreshDrops)
        assertFalse(quickPicksPlan.showTopVideos)
        assertFalse(quickPicksPlan.showTrackRanks)
        assertEquals("QUICK PICKS RADIO FEED", quickPicksPlan.feedHeaderTitle)
        assertEquals(listOf("Quick Pick 1"), quickPicksPlan.primaryTracks.map { it.title })

        val forYouPlan = buildDiscoverTabPlan(
            subTab = DiscoverSubTab.FOR_YOU,
            quickPickTracks = quickPicks,
            forYouTracks = forYou,
            chartTracks = charts,
            chartVideoTracks = chartVideos,
            ytFeedTracks = ytFeed,
            allSongs = localSongs,
            newReleaseAlbums = newReleases,
        )
        assertFalse(forYouPlan.showBentoLauncher)
        assertTrue(forYouPlan.showMixCards)
        assertTrue(forYouPlan.showFreshDrops)
        assertFalse(forYouPlan.showTopVideos)
        assertFalse(forYouPlan.showTrackRanks)
        assertEquals("FOR YOU MIXES & FAVORITES", forYouPlan.feedHeaderTitle)
        assertEquals(listOf("For You 1"), forYouPlan.primaryTracks.map { it.title })

        val chartsPlan = buildDiscoverTabPlan(
            subTab = DiscoverSubTab.CHARTS,
            quickPickTracks = quickPicks,
            forYouTracks = forYou,
            chartTracks = charts,
            chartVideoTracks = chartVideos,
            ytFeedTracks = ytFeed,
            allSongs = localSongs,
            newReleaseAlbums = newReleases,
        )
        assertFalse(chartsPlan.showBentoLauncher)
        assertFalse(chartsPlan.showMixCards)
        assertFalse(chartsPlan.showFreshDrops)
        assertTrue(chartsPlan.showTopVideos)
        assertTrue(chartsPlan.showTrackRanks)
        assertEquals("TOP CHARTS & TRENDING", chartsPlan.feedHeaderTitle)
        assertEquals(listOf("Chart 1"), chartsPlan.primaryTracks.map { it.title })

        val offlineChartsPlan = buildDiscoverTabPlan(
            subTab = DiscoverSubTab.CHARTS,
            quickPickTracks = emptyList(),
            forYouTracks = emptyList(),
            chartTracks = emptyList(),
            chartVideoTracks = emptyList(),
            ytFeedTracks = ytFeed,
            allSongs = localSongs,
            newReleaseAlbums = emptyList(),
        )
        assertFalse(offlineChartsPlan.showTopVideos)
        assertEquals(listOf("Local Fallback", "YT Feed"), offlineChartsPlan.primaryTracks.map { it.title })
    }

    @Test
    fun formatChartRankBadge_formatsZeroPaddedRank() {
        assertEquals("#01", formatChartRankBadge(1))
        assertEquals("#09", formatChartRankBadge(9))
        assertEquals("#10", formatChartRankBadge(10))
        assertEquals("#100", formatChartRankBadge(100))
    }

    private fun sampleTrack(
        id: Long,
        title: String,
        isFavorite: Boolean,
        playCount: Int,
    ): TrackEntity = TrackEntity(
        id = id,
        title = title,
        artist = "Artist $id",
        album = "Album $id",
        albumId = id,
        durationMs = 200_000L,
        contentUri = "",
        filePath = "",
        folderPath = "/",
        folderName = "Music",
        mimeType = "audio/flac",
        bitrateKbps = 900,
        dateAddedSec = id,
        isFavorite = isFavorite,
        playCount = playCount,
        archiveId = "track_$id",
    )
}
