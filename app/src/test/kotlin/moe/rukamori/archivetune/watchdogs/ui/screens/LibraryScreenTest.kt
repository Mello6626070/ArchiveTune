package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.FolderSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.PodcastSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryScreenTest {
    @Test
    fun filterChipsAndVaultShortcuts_matchLockedFunctionalOrder() {
        assertEquals(
            listOf("Mix", "Playlists", "Songs", "Albums", "Artists", "Podcasts", "Local"),
            LibraryFilterChip.entries.map { it.label },
        )
        assertEquals(
            listOf("Favorites", "Downloads", "Play History"),
            LibraryVaultShortcut.entries.map { it.title },
        )
        assertEquals(LibrarySortOrder.NAME, LibrarySortOrder.DATE_ADDED.next())
        assertEquals(LibrarySortOrder.TRACK_COUNT, LibrarySortOrder.NAME.next())
        assertEquals(LibrarySortOrder.DATE_ADDED, LibrarySortOrder.TRACK_COUNT.next())
    }

    @Test
    fun buildLibraryMixCards_mergesAlbumsPlaylistsFoldersPodcastsAndHighlightsActive() {
        val albums = listOf(
            AlbumSummary(albumId = 10L, album = "Discovery", artist = "Daft Punk", trackCount = 14, archiveId = "alb_10"),
        )
        val playlists = listOf(
            PlaylistSummary(id = 20L, name = "Roadtrip Mix", trackCount = 18, archiveId = "pl_20", isLocal = true),
            PlaylistSummary(id = 21L, name = "Liked Radio", trackCount = 30, archiveId = "pl_21", isLocal = false),
        )
        val folders = listOf(
            FolderSummary(folderPath = "/Music/FLAC", folderName = "FLAC", trackCount = 12),
        )
        val podcasts = listOf(
            PodcastSummary(id = 30L, browseId = "pod_30", title = "Darknet Diaries", author = "Jack Rhysider"),
        )

        val cards = buildLibraryMixCards(
            albums = albums,
            playlists = playlists,
            folders = folders,
            podcasts = podcasts,
            sortOrder = LibrarySortOrder.DATE_ADDED,
            activeAlbumId = 10L,
        )

        assertEquals(5, cards.size)
        assertEquals("Discovery", cards[0].title)
        assertEquals("14 tracks", cards[0].leftMetric)
        assertEquals("OPEN >", cards[0].rightTag)
        assertTrue(cards[0].isHighlighted)

        assertEquals("M3U8", cards[1].leftMetric)
        assertEquals("LOCAL", cards[1].rightTag)
        assertEquals("SYNCED", cards[2].rightTag)
        assertEquals("LOCAL", cards[3].rightTag)
        assertEquals("PODCAST", cards[4].rightTag)

        val sortedByName = buildLibraryMixCards(
            albums = albums,
            playlists = playlists,
            folders = folders,
            podcasts = podcasts,
            sortOrder = LibrarySortOrder.NAME,
        )
        assertEquals(
            listOf("Darknet Diaries", "Discovery", "FLAC", "Liked Radio", "Roadtrip Mix"),
            sortedByName.map { it.title },
        )

        cards.forEach { card ->
            assertFalse(card.title.contains("//"))
            assertFalse(card.leftMetric.contains("//"))
            assertFalse(card.rightTag.contains("DedSec", ignoreCase = true))
        }
    }

    @Test
    fun sortLibraryTracks_sortsByDateAddedNameAndPlayCount() {
        val tracks = listOf(
            sampleTrack(1L, "Zeta", dateAddedSec = 100L, playCount = 2),
            sampleTrack(2L, "Alpha", dateAddedSec = 300L, playCount = 10),
            sampleTrack(3L, "Beta", dateAddedSec = 200L, playCount = 25),
        )

        assertEquals(listOf("Alpha", "Beta", "Zeta"), sortLibraryTracks(tracks, LibrarySortOrder.DATE_ADDED).map { it.title })
        assertEquals(listOf("Alpha", "Beta", "Zeta"), sortLibraryTracks(tracks, LibrarySortOrder.NAME).map { it.title })
        assertEquals(listOf("Beta", "Alpha", "Zeta"), sortLibraryTracks(tracks, LibrarySortOrder.TRACK_COUNT).map { it.title })
    }

    private fun sampleTrack(
        id: Long,
        title: String,
        dateAddedSec: Long,
        playCount: Int,
    ): TrackEntity = TrackEntity(
        id = id,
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
        dateAddedSec = dateAddedSec,
        playCount = playCount,
        archiveId = "trk_$id",
    )
}
