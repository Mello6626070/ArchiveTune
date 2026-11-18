/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens

/**
 * Player color extraction system locked to Watch Dogs ctOS HUD tones.
 */
object PlayerColorExtractor {
    suspend fun extractGradientColors(
        palette: Palette,
        fallbackColor: Int,
    ): List<Color> =
        withContext(Dispatchers.Default) {
            listOf(
                WatchDogsTokens.SlateCanvas,
                WatchDogsTokens.PanelFill,
                WatchDogsTokens.BorderStroke,
                WatchDogsTokens.CtOsCyan.copy(alpha = 0.25f),
                WatchDogsTokens.DedSecMint.copy(alpha = 0.20f),
                WatchDogsTokens.TelemetryFill,
            )
        }

    /**
     * Configuration constants for color extraction
     */
    object Config {
        const val MAX_COLOR_COUNT = 32
        const val BITMAP_AREA = 8000
        const val IMAGE_SIZE = 128
    }
}
