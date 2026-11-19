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
