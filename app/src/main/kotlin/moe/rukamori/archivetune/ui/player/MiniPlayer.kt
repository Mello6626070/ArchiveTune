/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.constants.MiniPlayerHeight
import moe.rukamori.archivetune.constants.NavigationBarMaxWidth
import moe.rukamori.archivetune.constants.NavigationBarMode
import moe.rukamori.archivetune.constants.SwipeSensitivityKey
import moe.rukamori.archivetune.constants.SwipeThumbnailKey
import moe.rukamori.archivetune.utils.rememberPreference
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import kotlin.math.roundToInt

@Composable
fun MiniPlayer(
    position: Long,
    duration: Long,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
    navigationProximityProvider: () -> Float = { 0f },
    navigationBarMode: NavigationBarMode = NavigationBarMode.CONNECTED,
) {
    WatchDogsMiniPlayer(
        position = position,
        duration = duration,
        modifier = modifier,
        pureBlack = pureBlack,
        navigationProximityProvider = navigationProximityProvider,
    )
}

@Composable
private fun WatchDogsMiniPlayer(
    position: Long,
    duration: Long,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
    navigationProximityProvider: () -> Float,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.73f)
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)

    val contentColors = rememberWatchDogsMiniPlayerContentColors()
    val constrainToNavigationWidth by remember {
        derivedStateOf { navigationProximityProvider() > 0f }
    }

    SwipeableMiniPlayerBox(
        modifier = modifier,
        contentMaxWidth = if (constrainToNavigationWidth) NavigationBarMaxWidth else null,
        swipeSensitivity = swipeSensitivity,
        swipeThumbnail = swipeThumbnail,
        playerConnection = playerConnection,
        layoutDirection = layoutDirection,
        coroutineScope = coroutineScope,
        pureBlack = pureBlack,
        useLegacyBackground = false,
    ) { offsetX ->
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(MiniPlayerHeight)
                    .offset { IntOffset(offsetX.roundToInt(), 0) }
                    .clip(RectangleShape)
                    .background(WatchDogsTokens.HudLightGrey)
                    .border(
                        width = WatchDogsTokens.PanelBorderWidth,
                        color = WatchDogsTokens.BorderStroke,
                        shape = RectangleShape,
                    ),
        ) {
            NewMiniPlayerContent(
                position = position,
                duration = duration,
                playerConnection = playerConnection,
                colors = contentColors,
            )
        }
    }
}

@Composable
private fun rememberWatchDogsMiniPlayerContentColors(): MiniPlayerContentColors =
    remember {
        MiniPlayerContentColors(
            title = WatchDogsTokens.DarkInk,
            secondary = WatchDogsTokens.MutedSlateText,
            progress = WatchDogsTokens.CtOsCyan,
            progressTrack = Color(0xFFD0D7E2),
            artworkContainer = WatchDogsTokens.SlateCanvas,
            artworkBorder = WatchDogsTokens.DarkInk,
            primaryButtonContainer = WatchDogsTokens.HudWhite,
            primaryButtonIcon = WatchDogsTokens.DarkInk,
            secondaryButtonContainer = Color.Transparent,
            buttonIcon = WatchDogsTokens.DarkInk,
            disabledButtonIcon = WatchDogsTokens.MutedSlateText.copy(alpha = 0.38f),
            togetherContainer = WatchDogsTokens.CtOsCyan,
            togetherContent = WatchDogsTokens.DarkInk,
        )
    }
