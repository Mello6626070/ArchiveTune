package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.watchdogs.data.EqualizerBandUi
import moe.rukamori.archivetune.watchdogs.data.EqualizerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilerPlayerTest {
    @Test
    fun playerCardIconActions_matchFiveInsideCardButtonsInOrder() {
        val actions = PlayerCardIconAction.entries
        assertEquals(
            listOf(
                PlayerCardIconAction.WAVE_TOGGLE,
                PlayerCardIconAction.EQUALIZER,
                PlayerCardIconAction.QUEUE,
                PlayerCardIconAction.FAVORITE,
                PlayerCardIconAction.MENU,
            ),
            actions,
        )
        assertEquals(
            listOf("Wave toggle", "Equalizer", "Queue", "Favorite", "Menu"),
            actions.map { it.label },
        )
    }

    @Test
    fun buildPlayerActionMenuModels_definesEightFunctionalCardsWithoutLoreOrSlashes() {
        val cards =
            buildPlayerActionMenuModels(
                artistName = "Esremborak",
                playlistCount = 12,
                isCachedOrLocal = true,
                sleepTimerMinutes = 0,
                speed = 1.0f,
                pitchSemitones = 0.0f,
            )

        assertEquals(8, cards.size)
        assertEquals(
            listOf(
                "Start Radio",
                "Play Next",
                "Add to Playlist",
                "Download",
                "View Artist",
                "Sleep Timer",
                "Speed & Pitch",
                "Share / Details",
            ),
            cards.map { it.title },
        )

        assertTrue(cards[0].isPrimaryHighlight)
        assertTrue(cards.drop(1).none { it.isPrimaryHighlight })

        assertEquals("12 LISTS", cards[2].subtitle)
        assertEquals("CACHED ✓", cards[3].subtitle)
        assertEquals("ESREMBORAK", cards[4].subtitle)
        assertEquals("OFF", cards[5].subtitle)
        assertEquals("1.00x / 0.0", cards[6].subtitle)

        val uncachedCards =
            buildPlayerActionMenuModels(
                artistName = null,
                playlistCount = 3,
                isCachedOrLocal = false,
                sleepTimerMinutes = 30,
                speed = 1.25f,
                pitchSemitones = 3.0f,
            )
        assertEquals("SAVE OFFLINE", uncachedCards[3].subtitle)
        assertEquals("ARTIST", uncachedCards[4].subtitle)
        assertEquals("30 MIN", uncachedCards[5].subtitle)
        assertEquals("1.25x / 3.0", uncachedCards[6].subtitle)

        cards.forEach { card ->
            assertFalse(card.title.contains("//"))
            assertFalse(card.subtitle.contains("//"))
            assertFalse(card.title.contains("DedSec", ignoreCase = true))
            assertFalse(card.title.contains("ctOS", ignoreCase = true))
            assertFalse(card.title.contains("Profiler", ignoreCase = true))
        }
    }

    @Test
    fun cycleSleepTimerMinutes_andFormatStatus_cycleThroughPresetsAndOff() {
        val sequence =
            listOf(
                cycleSleepTimerMinutes(0),
                cycleSleepTimerMinutes(15),
                cycleSleepTimerMinutes(30),
                cycleSleepTimerMinutes(60),
                cycleSleepTimerMinutes(-1),
            )
        assertEquals(listOf(15, 30, 60, -1, 0), sequence)

        assertEquals("OFF", formatSleepTimerStatus(0))
        assertEquals("15 MIN", formatSleepTimerStatus(15))
        assertEquals("30 MIN", formatSleepTimerStatus(30))
        assertEquals("60 MIN", formatSleepTimerStatus(60))
        assertEquals("END OF SONG", formatSleepTimerStatus(-1))
    }

    @Test
    fun buildEqualizerBandRows_mapsFiveFrequencyBandsAndChevronDbLabels() {
        val eqState =
            EqualizerUiState(
                isSupported = true,
                isEnabled = true,
                minBandLevelMb = -1500,
                maxBandLevelMb = 1500,
                bands =
                    listOf(
                        EqualizerBandUi(index = 0, centerFreqHz = 60, levelMb = 450),
                        EqualizerBandUi(index = 1, centerFreqHz = 230, levelMb = 0),
                        EqualizerBandUi(index = 2, centerFreqHz = 910, levelMb = -50),
                        EqualizerBandUi(index = 3, centerFreqHz = 3600, levelMb = 300),
                        EqualizerBandUi(index = 4, centerFreqHz = 14000, levelMb = 380),
                    ),
            )

        val rows = buildEqualizerBandRows(eqState)
        assertEquals(5, rows.size)
        assertEquals(
            listOf(
                "Sub Bass (60 Hz)",
                "Low Mid (230 Hz)",
                "Midrange (910 Hz)",
                "Presence (3.6 kHz)",
                "Treble (14 kHz)",
            ),
            rows.map { it.label },
        )
        assertEquals(
            listOf("+4.5 dB", "0.0 dB", "-0.5 dB", "+3.0 dB", "+3.8 dB"),
            rows.map { it.dbLabel },
        )
        assertEquals(0.65f, rows[0].fillFraction, 0.01f)
        assertEquals(0.50f, rows[1].fillFraction, 0.01f)
    }

    @Test
    fun tempoAndPitchFormatters_andCyclers_produceLockedChevronLabels() {
        assertEquals("1.00x", formatTempoLabel(1.0f))
        assertEquals("1.25x", formatTempoLabel(1.25f))
        assertEquals("0.0 st", formatPitchSemitonesLabel(0.0f))
        assertEquals("+3.0 st", formatPitchSemitonesLabel(3.0f))
        assertEquals("-3.0 st", formatPitchSemitonesLabel(-3.0f))

        assertEquals(1.25f, cycleTempoMultiplier(1.00f), 0.001f)
        assertEquals(1.50f, cycleTempoMultiplier(1.25f), 0.001f)
        assertEquals(2.00f, cycleTempoMultiplier(1.50f), 0.001f)
        assertEquals(0.50f, cycleTempoMultiplier(2.00f), 0.001f)
        assertEquals(0.75f, cycleTempoMultiplier(0.50f), 0.001f)
        assertEquals(1.00f, cycleTempoMultiplier(0.75f), 0.001f)

        assertEquals(1, cyclePitchSemitones(0))
        assertEquals(3, cyclePitchSemitones(1))
        assertEquals(6, cyclePitchSemitones(3))
        assertEquals(-6, cyclePitchSemitones(6))
        assertEquals(-3, cyclePitchSemitones(-6))
        assertEquals(-1, cyclePitchSemitones(-3))
        assertEquals(0, cyclePitchSemitones(-1))
    }

    @Test
    fun computeLyricBlurAndAlpha_blursPastAndFutureLinesAndSharpensActiveLine() {
        assertEquals(0f, computeLyricBlurRadiusDp(index = 2, activeIndex = 2), 0.001f)
        assertEquals(1f, computeLyricAlpha(index = 2, activeIndex = 2), 0.001f)

        assertEquals(4f, computeLyricBlurRadiusDp(index = 1, activeIndex = 2), 0.001f)
        assertEquals(4f, computeLyricBlurRadiusDp(index = 3, activeIndex = 2), 0.001f)
        assertEquals(0.35f, computeLyricAlpha(index = 1, activeIndex = 2), 0.001f)
        assertEquals(0.35f, computeLyricAlpha(index = 3, activeIndex = 2), 0.001f)

        assertEquals(6f, computeLyricBlurRadiusDp(index = 0, activeIndex = 2), 0.001f)
        assertEquals(6f, computeLyricBlurRadiusDp(index = 4, activeIndex = 2), 0.001f)
        assertEquals(0.22f, computeLyricAlpha(index = 0, activeIndex = 2), 0.001f)
        assertEquals(0.22f, computeLyricAlpha(index = 4, activeIndex = 2), 0.001f)
    }
}
