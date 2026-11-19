/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class WatchDogsTokensTest {
    @Test
    fun ctOsColorTokens_matchDesignSpecification() {
        assertEquals(Color(0xFF1A1F2B), WatchDogsTokens.SlateCanvas)
        assertEquals(Color(0xFF232A38), WatchDogsTokens.GridLine)
        assertEquals(Color(0xFF121822), WatchDogsTokens.PanelFill)
        assertEquals(Color(0xFF1E2533), WatchDogsTokens.PanelElevatedFill)
        assertEquals(Color(0xFF1B2230), WatchDogsTokens.NavStripFill)
        assertEquals(Color(0xFF141923), WatchDogsTokens.TelemetryFill)
        assertEquals(Color(0xFF2D3648), WatchDogsTokens.BorderStroke)
        assertEquals(Color(0xFF3D4657), WatchDogsTokens.BorderSubtle)
        assertEquals(Color(0xFF25E2FF), WatchDogsTokens.CtOsCyan)
        assertEquals(Color(0xFF1AC8E5), WatchDogsTokens.CtOsCyanDark)
        assertEquals(Color(0xFF141923), WatchDogsTokens.CtOsCyanInk)
        assertEquals(Color(0xFF2CE5A7), WatchDogsTokens.DedSecMint)
        assertEquals(Color(0xFF141923), WatchDogsTokens.DedSecMintDarkText)
        assertEquals(Color(0xFFE8441A), WatchDogsTokens.SignalOrange)
        assertEquals(Color(0xFFFFFFFF), WatchDogsTokens.HudWhite)
        assertEquals(Color(0xFFF4F6F9), WatchDogsTokens.HudLightGrey)
        assertEquals(Color(0xFF475569), WatchDogsTokens.MutedSlateText)
        assertEquals(Color(0xFF475569), WatchDogsTokens.MutedLightText)
        assertEquals(Color(0xFF9AB0C8), WatchDogsTokens.OnSurfaceMuted)
        assertEquals(Color(0xFFB8C4D8), WatchDogsTokens.MutedInactiveTab)
        assertEquals(Color(0xFF141923), WatchDogsTokens.DarkInk)
    }

    @Test
    fun darkColorScheme_hasAccessibleForegroundContrast() {
        val scheme = WatchDogsTokens.DarkColorScheme
        assertEquals(WatchDogsTokens.SlateCanvas, scheme.background)
        assertEquals(WatchDogsTokens.SlateCanvas, scheme.surface)
        assertEquals(WatchDogsTokens.PanelFill, scheme.surfaceContainer)
        assertEquals(WatchDogsTokens.CtOsCyan, scheme.primary)
        assertEquals(WatchDogsTokens.DedSecMint, scheme.secondary)
        assertEquals(WatchDogsTokens.SignalOrange, scheme.tertiary)
        assertEquals(WatchDogsTokens.BorderStroke, scheme.outline)

        assertTrue(contrastRatio(scheme.onBackground, scheme.background) >= 12.0)
        assertTrue(contrastRatio(scheme.onSurface, scheme.surfaceContainer) >= 12.0)
        assertTrue(contrastRatio(scheme.onPrimary, scheme.primary) >= 7.0)
        assertTrue(contrastRatio(scheme.onSecondary, scheme.secondary) >= 10.0)
        assertTrue(contrastRatio(WatchDogsTokens.DarkInk, WatchDogsTokens.HudLightGrey) >= 15.0)
    }

    @Test
    fun sharpShapes_enforceMaxTwoDpCornerRadii() {
        val shapes = WatchDogsTokens.Shapes
        val density = Density(1f)
        val size = Size(100f, 100f)

        assertMaxCornerDp(shapes.extraSmall.topStart, 0f, size, density)
        assertMaxCornerDp(shapes.small.topStart, 0f, size, density)
        assertMaxCornerDp(shapes.medium.topStart, 2f, size, density)
        assertMaxCornerDp(shapes.large.topStart, 2f, size, density)
        assertMaxCornerDp(shapes.extraLarge.topStart, 2f, size, density)
    }

    @Test
    fun skewedParallelogramVertices_matchFourteenDegreeSlantWithinBounds() {
        val vertices = computeSkewedParallelogramVertices(size = Size(160f, 44f), angleDegrees = -14f)
        assertEquals(4, vertices.size)
        val expectedOffset = 44f * kotlin.math.tan(Math.toRadians(14.0)).toFloat()
        assertEquals(expectedOffset, vertices[0].x, 0.01f)
        assertEquals(0f, vertices[0].y, 0.01f)
        assertEquals(160f, vertices[1].x, 0.01f)
        assertEquals(0f, vertices[1].y, 0.01f)
        assertEquals(160f - expectedOffset, vertices[2].x, 0.01f)
        assertEquals(44f, vertices[2].y, 0.01f)
        assertEquals(0f, vertices[3].x, 0.01f)
        assertEquals(44f, vertices[3].y, 0.01f)
    }

    private fun assertMaxCornerDp(
        corner: CornerSize,
        expectedPx: Float,
        size: Size,
        density: Density,
    ) {
        assertEquals(expectedPx, corner.toPx(size, density), 0.01f)
        assertTrue(corner.toPx(size, density) <= 2.dp.value)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        val lighter = max(l1, l2) + 0.05
        val darker = min(l1, l2) + 0.05
        return lighter / darker
    }
}
