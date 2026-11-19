package moe.rukamori.archivetune.watchdogs.data

import org.junit.Assert.assertEquals
import org.junit.Test

class M3uManagerTest {
    @Test
    fun serializeAndParse_roundTripsTracksAndResolvesRelativePaths() {
        val t1 = sampleTrack(1L, "Play N Go", "Hudson Mohawke", 210_000L, "/storage/emulated/0/Music/Electronic/play_n_go.flac")
        val t2 = sampleTrack(2L, "Dark Steering", "HEALTH", 260_000L, "/storage/emulated/0/Music/Soundtracks/dark_steering.mp3")

        val m3u = M3uManager.serialize(listOf(t1, t2))
        val parsedPaths = M3uManager.parseEntries(m3u)
        assertEquals(2, parsedPaths.size)
        assertEquals(t1.filePath, parsedPaths[0])
        assertEquals(t2.filePath, parsedPaths[1])

        // Also test resolving relative paths & comments
        val externalM3u = """
            #EXTM3U
            #EXTINF:210,Hudson Mohawke - Play N Go
            Electronic/play_n_go.flac
            /storage/emulated/0/Music/Soundtracks/dark_steering.mp3
        """.trimIndent()
        val resolved = M3uManager.matchTracks(
            entries = M3uManager.parseEntries(externalM3u),
            libraryTracks = listOf(t1, t2)
        )
        assertEquals(listOf(t1, t2), resolved)
    }

    private fun sampleTrack(
        id: Long,
        title: String,
        artist: String,
        durationMs: Long,
        filePath: String
    ) = TrackEntity(
        id = id,
        title = title,
        artist = artist,
        album = "OST",
        albumId = id,
        durationMs = durationMs,
        contentUri = "content://media/external/audio/media/$id",
        filePath = filePath,
        folderPath = filePath.substringBeforeLast('/'),
        folderName = "Music",
        mimeType = "audio/flac",
        bitrateKbps = 1411,
        dateAddedSec = 0L
    )
}
