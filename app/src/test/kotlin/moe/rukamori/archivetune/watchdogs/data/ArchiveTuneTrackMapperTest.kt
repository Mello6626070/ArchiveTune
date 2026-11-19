package moe.rukamori.archivetune.watchdogs.data

import moe.rukamori.archivetune.db.entities.AlbumEntity
import moe.rukamori.archivetune.db.entities.ArtistEntity
import moe.rukamori.archivetune.db.entities.FormatEntity
import moe.rukamori.archivetune.db.entities.Song
import moe.rukamori.archivetune.db.entities.SongEntity
import moe.rukamori.archivetune.equalizer.EqualizerConfiguration
import moe.rukamori.archivetune.equalizer.EqualizerControlMode
import moe.rukamori.archivetune.innertube.models.Artist
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.playback.EqCapabilities
import moe.rukamori.archivetune.playback.EqSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveTuneTrackMapperTest {

    @Test
    fun fromSong_mapsLocalSongAndFormatMetadataCorrectly() {
        val song = Song(
            song = SongEntity(
                id = "content://media/external/audio/media/42",
                title = "Night Drive",
                duration = 215,
                thumbnailUrl = "file:///thumb.jpg",
                albumId = "alb_1",
                albumName = "DedSec OST",
                liked = true,
                isLocal = true,
            ),
            artists = listOf(ArtistEntity(id = "art_1", name = "Hudson Mohawke")),
            album = AlbumEntity(id = "alb_1", title = "DedSec OST", songCount = 12, duration = 2400),
            format = FormatEntity(
                id = "content://media/external/audio/media/42",
                itag = 0,
                mimeType = "audio/flac",
                codecs = "flac",
                bitrate = 960_000,
                sampleRate = 48_000,
                contentLength = 1024L,
                loudnessDb = null,
                playbackUrl = null,
            ),
        )

        val mapped = ArchiveTuneTrackMapper.fromSong(song, folderInfo = "/Music/OST" to "OST")
        assertEquals("Night Drive", mapped.title)
        assertEquals("Hudson Mohawke", mapped.artist)
        assertEquals("DedSec OST", mapped.album)
        assertEquals(215_000L, mapped.durationMs)
        assertEquals(960, mapped.bitrateKbps)
        assertEquals("/Music/OST", mapped.folderPath)
        assertEquals("OST", mapped.folderName)
        assertTrue(mapped.isFavorite)
        assertTrue(mapped.isLocal)
        assertEquals("content://media/external/audio/media/42", mapped.archiveId)
    }

    @Test
    fun fromSongItem_mapsOnlineTrackWithNonLocalFlag() {
        val item = SongItem(
            id = "dQw4w9WgXcQ",
            title = "Signal",
            artists = listOf(Artist(name = "Boys Noize", id = "UC123")),
            duration = 180,
            thumbnail = "https://lh3.googleusercontent.com/test",
        )

        val mapped = ArchiveTuneTrackMapper.fromSongItem(item)
        assertEquals("Signal", mapped.title)
        assertEquals("Boys Noize", mapped.artist)
        assertEquals(180_000L, mapped.durationMs)
        assertEquals("dQw4w9WgXcQ", mapped.archiveId)
        assertFalse(mapped.isLocal)
        assertEquals("https://lh3.googleusercontent.com/test", mapped.thumbnailUrl)
    }

    @Test
    fun toEqualizerUiState_mapsCapabilitiesAndPresets() {
        val config = EqualizerConfiguration(
            controlMode = EqualizerControlMode.BASIC,
            selectedProfileId = "system:1",
            settings = EqSettings(
                enabled = true,
                bandLevelsMb = listOf(100, -200, 300),
                outputGainEnabled = false,
                outputGainMb = 0,
                bassBoostEnabled = true,
                bassBoostStrength = 500,
                virtualizerEnabled = false,
                virtualizerStrength = 0,
                autoHeadroomEnabled = false,
            ),
            capabilities = EqCapabilities(
                bandCount = 3,
                minBandLevelMb = -1500,
                maxBandLevelMb = 1500,
                centerFreqHz = listOf(60, 1000, 14000),
                systemPresets = listOf("Flat", "Bass Boost"),
            ),
            profiles = emptyList(),
        )

        val ui = ArchiveTuneTrackMapper.toEqualizerUiState(config)
        assertTrue(ui.isSupported)
        assertTrue(ui.isEnabled)
        assertEquals(1, ui.selectedPresetIndex)
        assertEquals(3, ui.bands.size)
        assertEquals(60, ui.bands[0].centerFreqHz)
        assertEquals(100.toShort(), ui.bands[0].levelMb)
        assertEquals("BASS +5dB", ui.summaryLabel)
    }
}
