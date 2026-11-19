/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object WatchDogsTokens {
    val SlateCanvas = Color(0xFF1A1F2B)
    val GridLine = Color(0xFF232A38)
    val PanelFill = Color(0xFF121822)
    val PanelElevatedFill = Color(0xFF1E2533)
    val NavStripFill = Color(0xFF1B2230)
    val TelemetryFill = Color(0xFF141923)
    val BorderStroke = Color(0xFF2D3648)
    val BorderSubtle = Color(0xFF3D4657)

    val CtOsCyan = Color(0xFF25E2FF)
    val CtOsCyanDark = Color(0xFF1AC8E5)
    val CtOsCyanInk = Color(0xFF141923)

    val DedSecMint = Color(0xFF2CE5A7)
    val DedSecMintDarkText = Color(0xFF141923)

    val SignalOrange = Color(0xFFE8441A)

    val HudWhite = Color(0xFFFFFFFF)
    val HudLightGrey = Color(0xFFF4F6F9)
    val MutedSlateText = Color(0xFF475569)
    val MutedLightText = Color(0xFF475569)
    val OnSurfaceMuted = Color(0xFF9AB0C8)
    val MutedInactiveTab = Color(0xFFB8C4D8)
    val DarkInk = Color(0xFF141923)

    val PanelBorderWidth = 1.dp
    val ScoutXBorderWidth = 2.dp
    const val SkewAngleDegrees = -14f

    val DarkColorScheme: ColorScheme =
        darkColorScheme(
            primary = CtOsCyan,
            onPrimary = CtOsCyanInk,
            primaryContainer = CtOsCyan,
            onPrimaryContainer = CtOsCyanInk,
            inversePrimary = CtOsCyanDark,
            secondary = DedSecMint,
            onSecondary = DedSecMintDarkText,
            secondaryContainer = DedSecMint,
            onSecondaryContainer = DedSecMintDarkText,
            tertiary = SignalOrange,
            onTertiary = HudWhite,
            tertiaryContainer = SignalOrange,
            onTertiaryContainer = HudWhite,
            background = SlateCanvas,
            onBackground = HudWhite,
            surface = SlateCanvas,
            onSurface = HudWhite,
            surfaceVariant = PanelFill,
            onSurfaceVariant = OnSurfaceMuted,
            surfaceTint = CtOsCyan,
            inverseSurface = HudWhite,
            inverseOnSurface = DarkInk,
            error = SignalOrange,
            onError = HudWhite,
            errorContainer = SignalOrange,
            onErrorContainer = HudWhite,
            outline = BorderStroke,
            outlineVariant = BorderSubtle,
            scrim = TelemetryFill,
            surfaceBright = PanelElevatedFill,
            surfaceDim = TelemetryFill,
            surfaceContainer = PanelFill,
            surfaceContainerLow = NavStripFill,
            surfaceContainerLowest = TelemetryFill,
            surfaceContainerHigh = PanelElevatedFill,
            surfaceContainerHighest = PanelElevatedFill,
        )

    val Shapes: Shapes =
        Shapes(
            extraSmall = RoundedCornerShape(0.dp),
            small = RoundedCornerShape(0.dp),
            medium = RoundedCornerShape(2.dp),
            large = RoundedCornerShape(2.dp),
            extraLarge = RoundedCornerShape(2.dp),
        )
}
