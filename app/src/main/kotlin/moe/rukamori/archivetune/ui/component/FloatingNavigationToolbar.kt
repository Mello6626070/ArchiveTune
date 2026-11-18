/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rukamori.archivetune.ui.component

import android.os.SystemClock
import android.view.ViewConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import moe.rukamori.archivetune.constants.NavigationBarBackgroundStyle
import moe.rukamori.archivetune.constants.NavigationBarHeight
import moe.rukamori.archivetune.constants.NavigationBarMaxWidth
import moe.rukamori.archivetune.constants.NavigationBarMode
import moe.rukamori.archivetune.ui.screens.Screens
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.watchdogs.SkewedParallelogramShape
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.cycleNavigationIndex
import java.util.Locale

@Composable
fun FloatingNavigationToolbar(
    items: List<Screens>,
    pureBlack: Boolean,
    backgroundStyle: NavigationBarBackgroundStyle,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    miniPlayerProximityProvider: () -> Float = { 0f },
    navigationBarMode: NavigationBarMode = NavigationBarMode.CONNECTED,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)? = null,
) {
    val selectedIndex = items.indexOfFirst(isSelected).coerceAtLeast(0)
    val skewedShape = remember { SkewedParallelogramShape(WatchDogsTokens.SkewAngleDegrees) }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier
                    .widthIn(max = NavigationBarMaxWidth)
                    .fillMaxWidth()
                    .height(NavigationBarHeight)
                    .border(
                        width = WatchDogsTokens.PanelBorderWidth,
                        color = WatchDogsTokens.BorderStroke,
                        shape = RectangleShape,
                    ),
            shape = RectangleShape,
            color = if (pureBlack) WatchDogsTokens.TelemetryFill else WatchDogsTokens.NavStripFill,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BumperCycleButton(
                    label = "LB",
                    enabled = items.isNotEmpty(),
                    onClick = {
                        val targetIndex = cycleNavigationIndex(selectedIndex, items.size, -1)
                        val target = items[targetIndex]
                        onItemClick(target, isSelected(target))
                    },
                )

                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items.forEach { screen ->
                        val selected = isSelected(screen)
                        val onClick =
                            rememberNavigationItemClick(
                                screen = screen,
                                selected = selected,
                                onItemClick = onItemClick,
                                onSearchItemDoubleClick = onSearchItemDoubleClick,
                            )
                        val containerColor =
                            if (selected) WatchDogsTokens.DedSecMint else WatchDogsTokens.PanelFill
                        val contentColor =
                            if (selected) WatchDogsTokens.DedSecMintDarkText else WatchDogsTokens.HudWhite
                        val borderColor =
                            if (selected) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke

                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                    .fillMaxHeight()
                                    .testTag("nav_tab_${screen.route}")
                                    .clip(skewedShape)
                                    .background(containerColor)
                                    .border(
                                        width = WatchDogsTokens.PanelBorderWidth,
                                        color = borderColor,
                                        shape = skewedShape,
                                    ).clickable(role = Role.Tab, onClick = onClick)
                                    .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    painter =
                                        painterResource(
                                            if (selected) screen.iconIdActive else screen.iconIdInactive,
                                        ),
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(screen.titleId).uppercase(Locale.US),
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.6.sp,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                BumperCycleButton(
                    label = "RB",
                    enabled = items.isNotEmpty(),
                    onClick = {
                        val targetIndex = cycleNavigationIndex(selectedIndex, items.size, 1)
                        val target = items[targetIndex]
                        onItemClick(target, isSelected(target))
                    },
                )
            }
        }
    }
}

@Composable
private fun BumperCycleButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .fillMaxHeight()
                .background(WatchDogsTokens.PanelFill)
                .border(
                    width = WatchDogsTokens.PanelBorderWidth,
                    color = WatchDogsTokens.BorderStroke,
                    shape = RectangleShape,
                ).clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
    }
}

@Composable
internal fun rememberNavigationItemClick(
    screen: Screens,
    selected: Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)?,
): () -> Unit {
    val lastClickTime = remember(screen) { mutableLongStateOf(0L) }
    val onDoubleClick = if (screen == Screens.Search) onSearchItemDoubleClick else null
    return remember(screen, selected, onItemClick, onDoubleClick) {
        {
            val currentTime = SystemClock.uptimeMillis()
            val isDoubleClick =
                onDoubleClick != null &&
                    lastClickTime.longValue != 0L &&
                    currentTime - lastClickTime.longValue <= ViewConfiguration.getDoubleTapTimeout()
            lastClickTime.longValue = if (isDoubleClick) 0L else currentTime
            if (isDoubleClick) {
                onDoubleClick?.invoke()
                Unit
            } else {
                onItemClick(screen, selected)
            }
        }
    }
}
