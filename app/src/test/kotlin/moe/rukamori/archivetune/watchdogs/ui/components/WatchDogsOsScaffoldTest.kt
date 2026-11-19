package moe.rukamori.archivetune.watchdogs.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchDogsOsScaffoldTest {
    @Test
    fun computeProgressFraction_clampsAndHandlesZeroDuration() {
        assertEquals(0f, computeProgressFraction(positionMs = 10_000L, durationMs = 0L), 0.0001f)
        assertEquals(0f, computeProgressFraction(positionMs = -500L, durationMs = 100_000L), 0.0001f)
        assertEquals(0.5f, computeProgressFraction(positionMs = 50_000L, durationMs = 100_000L), 0.0001f)
        assertEquals(1f, computeProgressFraction(positionMs = 150_000L, durationMs = 100_000L), 0.0001f)
    }

    @Test
    fun formatDuration_formatsMinutesAndZeroPaddedSeconds() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:00", formatDuration(-100L))
        assertEquals("0:05", formatDuration(5_000L))
        assertEquals("3:42", formatDuration(222_000L))
    }
}
