/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.tan

fun computeSkewedParallelogramVertices(
    size: Size,
    angleDegrees: Float = WatchDogsTokens.SkewAngleDegrees,
): List<Offset> {
    val rawOffset = size.height * tan(Math.toRadians(abs(angleDegrees).toDouble())).toFloat()
    val offset = rawOffset.coerceIn(0f, size.width * 0.45f)
    return if (angleDegrees <= 0f) {
        listOf(
            Offset(offset, 0f),
            Offset(size.width, 0f),
            Offset(size.width - offset, size.height),
            Offset(0f, size.height),
        )
    } else {
        listOf(
            Offset(0f, 0f),
            Offset(size.width - offset, 0f),
            Offset(size.width, size.height),
            Offset(offset, size.height),
        )
    }
}

class SkewedParallelogramShape(
    private val angleDegrees: Float = WatchDogsTokens.SkewAngleDegrees,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val vertices = computeSkewedParallelogramVertices(size = size, angleDegrees = angleDegrees)
        val path =
            Path().apply {
                moveTo(vertices[0].x, vertices[0].y)
                lineTo(vertices[1].x, vertices[1].y)
                lineTo(vertices[2].x, vertices[2].y)
                lineTo(vertices[3].x, vertices[3].y)
                close()
            }
        return Outline.Generic(path)
    }
}

fun Modifier.watchDogsPanelBorder(
    borderColor: Color = WatchDogsTokens.BorderStroke,
    width: Dp = WatchDogsTokens.PanelBorderWidth,
    shape: Shape = RectangleShape,
): Modifier = this.border(width = width, color = borderColor, shape = shape)

fun Modifier.watchDogsCornerPlusMarkers(
    markerColor: Color = WatchDogsTokens.CtOsCyan,
    markerSize: Dp = 6.dp,
    inset: Dp = 5.dp,
): Modifier =
    this.drawBehind {
        val arm = markerSize.toPx() * 0.5f
        val pad = inset.toPx() + arm
        val stroke = 1.2.dp.toPx()

        if (size.width > pad * 2 && size.height > pad * 2) {
            // Top-left +
            drawLine(
                color = markerColor,
                start = Offset(pad - arm, pad),
                end = Offset(pad + arm, pad),
                strokeWidth = stroke,
            )
            drawLine(
                color = markerColor,
                start = Offset(pad, pad - arm),
                end = Offset(pad, pad + arm),
                strokeWidth = stroke,
            )
            // Bottom-right +
            val brX = size.width - pad
            val brY = size.height - pad
            drawLine(
                color = markerColor,
                start = Offset(brX - arm, brY),
                end = Offset(brX + arm, brY),
                strokeWidth = stroke,
            )
            drawLine(
                color = markerColor,
                start = Offset(brX, brY - arm),
                end = Offset(brX, brY + arm),
                strokeWidth = stroke,
            )
        }
    }
