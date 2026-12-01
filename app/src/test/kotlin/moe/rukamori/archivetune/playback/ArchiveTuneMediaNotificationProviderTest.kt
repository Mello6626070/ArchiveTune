/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class ArchiveTuneMediaNotificationProviderTest {
    @Test
    fun buildWatchDogsNotificationState_formatsStreamingAndQueueTelemetry() {
        val state =
            buildWatchDogsNotificationState(
                title = "DedSec Anthem",
                artist = "Hudson Mohawke",
                isPlaying = true,
                isLiked = true,
                repeatMode = Player.REPEAT_MODE_ALL,
                currentIndex = 3,
                totalItems = 18,
                positionMs = 75_000L,
                durationMs = 222_000L,
            )

        assertEquals("DedSec Anthem", state.title)
        assertEquals("Hudson Mohawke", state.artist)
        assertEquals(true, state.isPlaying)
        assertEquals(true, state.isLiked)
        assertEquals(Player.REPEAT_MODE_ALL, state.repeatMode)
        assertEquals("AUDIO // STREAMING", state.telemetryTag)
        assertEquals("04 / 18", state.queueBadge)
        assertEquals(337, state.progressPermille)
        assertEquals("01:15 / 03:42 // STREAM READY", state.timecodeLabel)
    }

    @Test
    fun buildWatchDogsNotificationState_handlesIdleAndPausedFallback() {
        val state =
            buildWatchDogsNotificationState(
                title = "No track playing",
                artist = "Unknown artist",
                isPlaying = false,
                isLiked = false,
                repeatMode = Player.REPEAT_MODE_OFF,
                currentIndex = -1,
                totalItems = 0,
                positionMs = -500L,
                durationMs = 0L,
            )

        assertEquals("AUDIO // PAUSED", state.telemetryTag)
        assertEquals("IDLE", state.queueBadge)
        assertEquals(0, state.progressPermille)
        assertEquals("00:00 / 00:00 // STANDBY", state.timecodeLabel)
    }

    @Test
    fun musicServiceNotificationActions_haveDistinctIntentStrings() {
        val actions =
            setOf(
                MusicService.ACTION_NOTIFICATION_PLAY_PAUSE,
                MusicService.ACTION_NOTIFICATION_PREVIOUS,
                MusicService.ACTION_NOTIFICATION_NEXT,
                MusicService.ACTION_NOTIFICATION_TOGGLE_LIKE,
                MusicService.ACTION_NOTIFICATION_CYCLE_REPEAT,
            )
        assertEquals(5, actions.size)
    }
}
