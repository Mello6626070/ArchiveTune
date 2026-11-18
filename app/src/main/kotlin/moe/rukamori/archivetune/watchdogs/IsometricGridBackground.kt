/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

fun Modifier.watchDogsGridBackground(
    canvasColor: Color = WatchDogsTokens.SlateCanvas,
    gridLineColor: Color = WatchDogsTokens.GridLine,
): Modifier =
    this
        .clipToBounds()
        .background(canvasColor)
        .drawWithCache {
            val cellWidth = 34.dp.toPx()
            val cellHeight = 58.dp.toPx()
            val stroke = 1.dp.toPx()
            val cols = (size.width / cellWidth).toInt() + 2
            val rows = (size.height / cellHeight).toInt() + 2

            onDrawBehind {
                for (r in -1..rows) {
                    val yTop = r * cellHeight
                    val yMid = yTop + cellHeight * 0.5f
                    val yBot = yTop + cellHeight
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, yTop),
                        end = Offset(size.width, yTop),
                        strokeWidth = stroke,
                    )
                    for (c in -1..cols) {
                        val xLeft = c * cellWidth
                        val xMid = xLeft + cellWidth * 0.5f
                        val xRight = xLeft + cellWidth
                        drawLine(
                            color = gridLineColor,
                            start = Offset(xLeft, yTop),
                            end = Offset(xRight, yBot),
                            strokeWidth = stroke,
                        )
                        drawLine(
                            color = gridLineColor,
                            start = Offset(xRight, yTop),
                            end = Offset(xLeft, yBot),
                            strokeWidth = stroke,
                        )
                        drawLine(
                            color = gridLineColor,
                            start = Offset(xMid, yMid),
                            end = Offset(xMid, yBot),
                            strokeWidth = stroke,
                        )
                    }
                }
            }
        }

@Composable
fun IsometricGridBackground(
    modifier: Modifier = Modifier,
    canvasColor: Color = WatchDogsTokens.SlateCanvas,
    gridLineColor: Color = WatchDogsTokens.GridLine,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.watchDogsGridBackground(canvasColor = canvasColor, gridLineColor = gridLineColor),
        content = content,
    )
}
