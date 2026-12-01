/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.widget

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchDogsWidgetDesignTest {
    @Test
    fun watchDogsWidgetTokens_matchHudSpecification() {
        assertEquals(Color(0xFF1A1F2B), WatchDogsWidgetTokens.SlateCanvas)
        assertEquals(Color(0xFF121822), WatchDogsWidgetTokens.PanelFill)
        assertEquals(Color(0xFF1E2533), WatchDogsWidgetTokens.PanelElevatedFill)
        assertEquals(Color(0xFF141923), WatchDogsWidgetTokens.TelemetryFill)
        assertEquals(Color(0xFF2D3648), WatchDogsWidgetTokens.BorderStroke)
        assertEquals(Color(0xFF25E2FF), WatchDogsWidgetTokens.CtOsCyan)
        assertEquals(Color(0xFF2CE5A7), WatchDogsWidgetTokens.DedSecMint)
        assertEquals(Color(0xFFE8441A), WatchDogsWidgetTokens.SignalOrange)
        assertEquals(Color(0xFFFFFFFF), WatchDogsWidgetTokens.HudWhite)
        assertEquals(Color(0xFF141923), WatchDogsWidgetTokens.DarkInk)
        assertEquals(Color(0xFF475569), WatchDogsWidgetTokens.MutedSlateText)
        assertEquals(Color(0xFF9AB0C8), WatchDogsWidgetTokens.OnSurfaceMuted)
    }

    @Test
    fun frameStyle_definesScoutXSquareAndCtosRadarModes() {
        assertEquals(
            listOf(FrameStyle.NONE, FrameStyle.SCOUTX_SQUARE, FrameStyle.CTOS_RADAR),
            FrameStyle.entries,
        )
    }

    @Test
    fun createWatchDogsWidgetPalette_buildsDeterministicPalette() {
        val palette = createWatchDogsWidgetPalette()
        // Ensure palette instance builds cleanly without Android Context
        assertEquals(palette.primary, palette.progress)
        assertEquals(palette.primaryContainer, palette.progressTrack)
    }
}
