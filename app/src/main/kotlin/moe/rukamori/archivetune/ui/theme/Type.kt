/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.R

val BarlowCondensedFontFamily =
    FontFamily(
        Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
        Font(R.font.barlow_condensed_bold, FontWeight.Bold),
        Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
    )

val InterFontFamily =
    FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
        Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    )

private fun buildTypography(
    headingFontFamily: FontFamily,
    bodyFontFamily: FontFamily = headingFontFamily,
) = Typography(
    displayLarge =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 57.sp,
            lineHeight = 64.sp,
            letterSpacing = 0.8.sp,
        ),
    displayMedium =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 45.sp,
            lineHeight = 52.sp,
            letterSpacing = 0.8.sp,
        ),
    displaySmall =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 44.sp,
            letterSpacing = 0.6.sp,
        ),
    headlineLarge =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = 0.8.sp,
        ),
    headlineMedium =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = 0.8.sp,
        ),
    headlineSmall =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.6.sp,
        ),
    titleLarge =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.6.sp,
        ),
    titleMedium =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.4.sp,
        ),
    titleSmall =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.4.sp,
        ),
    bodyLarge =
        TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.2.sp,
        ),
    bodyMedium =
        TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.15.sp,
        ),
    bodySmall =
        TextStyle(
            fontFamily = bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp,
        ),
    labelLarge =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.6.sp,
        ),
    labelMedium =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.8.sp,
        ),
    labelSmall =
        TextStyle(
            fontFamily = headingFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.6.sp,
        ),
)

val AppFontFamily = InterFontFamily
val LyricsFontFamily = BarlowCondensedFontFamily
val AppTypography = buildTypography(BarlowCondensedFontFamily, InterFontFamily)
val SystemTypography = buildTypography(FontFamily.Default)

fun typographyFor(fontFamily: FontFamily) = buildTypography(fontFamily)
