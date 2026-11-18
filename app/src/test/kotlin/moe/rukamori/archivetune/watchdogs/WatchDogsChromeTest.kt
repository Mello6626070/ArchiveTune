/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchDogsChromeTest {
    @Test
    fun formatTelemetryLabel_formatsCodecBitrateAndSampleRate() {
        assertEquals(
            "FLAC // 48.0kHz",
            formatTelemetryLabel(
                mimeType = "audio/flac",
                bitrate = 980_000,
                sampleRate = 48_000,
                hasActiveTrack = true,
            ),
        )
        assertEquals(
            "OPUS // 128kbps",
            formatTelemetryLabel(
                mimeType = "audio/opus",
                bitrate = 128_000,
                sampleRate = null,
                hasActiveTrack = true,
            ),
        )
        assertEquals(
            "STREAM // ACTIVE",
            formatTelemetryLabel(
                mimeType = null,
                bitrate = null,
                sampleRate = null,
                hasActiveTrack = true,
            ),
        )
        assertEquals(
            "AUDIO ENGINE // IDLE",
            formatTelemetryLabel(
                mimeType = "audio/flac",
                bitrate = 980_000,
                sampleRate = 48_000,
                hasActiveTrack = false,
            ),
        )
    }

    @Test
    fun cycleNavigationIndex_wrapsForwardAndBackward() {
        assertEquals(1, cycleNavigationIndex(currentIndex = 0, itemCount = 3, delta = 1))
        assertEquals(0, cycleNavigationIndex(currentIndex = 2, itemCount = 3, delta = 1))
        assertEquals(2, cycleNavigationIndex(currentIndex = 0, itemCount = 3, delta = -1))
        assertEquals(0, cycleNavigationIndex(currentIndex = -1, itemCount = 3, delta = 1))
        assertEquals(0, cycleNavigationIndex(currentIndex = 0, itemCount = 0, delta = 1))
    }
}
