/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.theme

import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens

/**
 * Player slider color configuration locked to Watch Dogs ctOS HUD tokens.
 */
object PlayerSliderColors {
    @Composable
    fun getSliderColors(
        activeColor: Color,
        inactiveAlpha: Float = 0.25f,
    ): SliderColors =
        SliderDefaults.colors(
            activeTrackColor = WatchDogsTokens.CtOsCyan,
            activeTickColor = WatchDogsTokens.CtOsCyan,
            thumbColor = WatchDogsTokens.DedSecMint,
            inactiveTrackColor = WatchDogsTokens.BorderStroke,
        )

    @Composable
    fun standardSliderColors(buttonColor: Color): SliderColors =
        getSliderColors(
            activeColor = WatchDogsTokens.CtOsCyan,
            inactiveAlpha = Config.INACTIVE_TRACK_ALPHA,
        )

    @Composable
    fun wavySliderColors(buttonColor: Color): SliderColors =
        SliderDefaults.colors(
            activeTrackColor = WatchDogsTokens.CtOsCyan,
            activeTickColor = WatchDogsTokens.CtOsCyan,
            thumbColor = Color.Transparent,
            inactiveTrackColor = WatchDogsTokens.BorderStroke,
            inactiveTickColor = WatchDogsTokens.BorderStroke,
        )

    @Composable
    fun thickSliderColors(buttonColor: Color): SliderColors =
        getSliderColors(
            activeColor = WatchDogsTokens.CtOsCyan,
            inactiveAlpha = Config.THICK_INACTIVE_TRACK_ALPHA,
        )

    @Composable
    fun circularSliderColors(buttonColor: Color): SliderColors =
        SliderDefaults.colors(
            activeTrackColor = WatchDogsTokens.CtOsCyan,
            activeTickColor = WatchDogsTokens.CtOsCyan,
            thumbColor = WatchDogsTokens.DedSecMint,
            inactiveTrackColor = WatchDogsTokens.BorderStroke,
        )

    @Composable
    fun simpleSliderColors(buttonColor: Color): SliderColors =
        SliderDefaults.colors(
            activeTrackColor = WatchDogsTokens.CtOsCyan.copy(alpha = Config.SIMPLE_ACTIVE_TRACK_ALPHA),
            activeTickColor = WatchDogsTokens.CtOsCyan.copy(alpha = Config.SIMPLE_ACTIVE_TRACK_ALPHA),
            thumbColor = Color.Transparent,
            inactiveTrackColor = WatchDogsTokens.BorderStroke,
            inactiveTickColor = WatchDogsTokens.BorderStroke,
        )

    /**
     * Configuration constants for slider colors
     */
    object Config {
        /** Alpha transparency for inactive track - subtle appearance */
        const val INACTIVE_TRACK_ALPHA = 0.22f

        const val THICK_INACTIVE_TRACK_ALPHA = 0.28f

        const val SIMPLE_ACTIVE_TRACK_ALPHA = 0.85f

        const val SIMPLE_INACTIVE_TRACK_ALPHA = 0.15f

        /** Alpha transparency for inactive ticks */
        const val INACTIVE_TICK_ALPHA = 0.25f

        /** Default active color when no theme color is available */
        val DEFAULT_ACTIVE_COLOR = WatchDogsTokens.CtOsCyan

        /** Default inactive color when no theme color is available */
        val DEFAULT_INACTIVE_COLOR = WatchDogsTokens.BorderStroke
    }
}
