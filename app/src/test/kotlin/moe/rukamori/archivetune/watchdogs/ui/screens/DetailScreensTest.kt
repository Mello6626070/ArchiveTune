package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailScreensTest {
    @Test
    fun buildDetailBentoSummary_computesAlbumCountsDurationAndOfflineStatus() {
        val album = AlbumSummary(
            albumId = 42L,
            album = "Discovery",
            artist = "Daft Punk",
            trackCount = 2,
            archiveId = "alb_42",
            year = 2001,
        )
        val tracks = listOf(
            TrackEntity(
                id = 1L,
                title = "One More Time",
                artist = "Daft Punk",
                album = "Discovery",
                albumId = 42L,
                durationMs = 320_000L,
                contentUri = "",
                filePath = "",
                folderPath = "/",
                folderName = "Stream",
                mimeType = "audio/opus",
                bitrateKbps = 160,
                dateAddedSec = 0L,
                archiveId = "yt_1",
                isLocal = false,
            ),
            TrackEntity(
                id = 2L,
                title = "Aerodynamic",
                artist = "Daft Punk",
                album = "Discovery",
                albumId = 42L,
                durationMs = 207_000L,
                contentUri = "",
                filePath = "",
                folderPath = "/",
                folderName = "Stream",
                mimeType = "audio/opus",
                bitrateKbps = 160,
                dateAddedSec = 0L,
                archiveId = "yt_2",
                isLocal = false,
            ),
        )

        val state = DetailScreenState(
            target = DetailTarget.Album(album),
            title = album.album,
            subtitle = album.artist,
            kindLabel = "Album",
            tracks = tracks,
        )

        val partialSummary = buildDetailBentoSummary(state, downloadedArchiveIds = setOf("yt_1"))
        assertEquals("2 TRK", partialSummary.countBadgeText)
        assertEquals("Discovery • Daft Punk", partialSummary.bannerTitle)
        assertEquals("Album Details", partialSummary.bannerTypeLabel)
        assertEquals("2001 • 8:47", partialSummary.bannerMetaLine)
        assertEquals("STREAM", partialSummary.savedStatusLabel)
        assertEquals("➜ Play All / Start Album Radio", partialSummary.primaryBarLabel)
        assertEquals("Artist", partialSummary.box1Label)
        assertEquals("Daft Punk", partialSummary.box1Value)
        assertEquals("Shuffle", partialSummary.box2Label)
        assertEquals("Save Offline", partialSummary.box3Value)
        assertFalse(partialSummary.isAllOffline)

        val savedSummary = buildDetailBentoSummary(state, downloadedArchiveIds = setOf("yt_1", "yt_2"))
        assertTrue(savedSummary.isAllOffline)
        assertEquals("✓ SAVED", savedSummary.savedStatusLabel)
        assertEquals("Offline ✓", savedSummary.box3Value)
    }

    @Test
    fun buildDetailBentoSummary_handlesArtistAndLocalPlaylistTargets() {
        val artist = ArtistSummary(
            artist = "Kavinsky",
            trackCount = 12,
            archiveId = "UC_kav",
            subscriberCountText = "1.4M LISTENERS",
        )
        val artistState = DetailScreenState(
            target = DetailTarget.Artist(artist),
            title = artist.artist,
            artistAlbums = listOf(
                AlbumSummary(albumId = 1L, album = "OutRun", artist = "Kavinsky", trackCount = 13),
            ),
        )
        val artistBento = buildDetailBentoSummary(artistState, downloadedArchiveIds = emptySet())
        assertEquals("Artist Overview", artistBento.bannerTypeLabel)
        assertEquals("Albums", artistBento.box1Label)
        assertEquals("1 Albums", artistBento.box1Value)
        assertEquals("➜ Play All / Artist Radio", artistBento.primaryBarLabel)

        val localPl = PlaylistSummary(
            id = 5L,
            name = "Night Drive",
            trackCount = 8,
            archiveId = "pl_5",
            isLocal = true,
        )
        val playlistState = DetailScreenState(
            target = DetailTarget.Playlist(localPl),
            title = localPl.name,
        )
        val plBento = buildDetailBentoSummary(playlistState, downloadedArchiveIds = emptySet())
        assertEquals("Playlist Details", plBento.bannerTypeLabel)
        assertEquals("Export", plBento.box1Label)
        assertEquals("M3U8", plBento.box1Value)
        assertEquals("M3U8", plBento.savedStatusLabel)
    }
}
