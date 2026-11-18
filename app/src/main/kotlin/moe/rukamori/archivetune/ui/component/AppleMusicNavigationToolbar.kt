/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.HazeState
import moe.rukamori.archivetune.constants.NavigationBarBackgroundStyle
import moe.rukamori.archivetune.constants.NavigationBarMode
import moe.rukamori.archivetune.ui.screens.Screens

@Composable
internal fun AppleMusicNavigationToolbar(
    items: List<Screens>,
    pureBlack: Boolean,
    hazeState: HazeState,
    modifier: Modifier,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)?,
) {
    FloatingNavigationToolbar(
        items = items,
        pureBlack = pureBlack,
        backgroundStyle = NavigationBarBackgroundStyle.THEME,
        hazeState = hazeState,
        modifier = modifier,
        navigationBarMode = NavigationBarMode.CONNECTED,
        isSelected = isSelected,
        onItemClick = onItemClick,
        onSearchItemDoubleClick = onSearchItemDoubleClick,
    )
}
