package moe.rukamori.archivetune.watchdogs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import java.util.Locale

@Composable
fun WatchDogsSubScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(horizontal = 10.dp)
            .testTag("subscreen_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                .testTag("subscreen_back_button")
                .clickable(onClick = onBack),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = "< BACK",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
        }
        Text(
            text = formatWatchDogsHeaderTitle(title),
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            letterSpacing = 1.2.sp,
            color = WatchDogsTokens.HudWhite,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        Row(
            modifier = Modifier.defaultMinSize(minWidth = 64.dp, minHeight = 44.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tag != null) {
                Text(
                    text = tag.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CompositionLocalProvider(LocalContentColor provides WatchDogsTokens.CtOsCyan) {
                actions()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchDogsTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = 44.dp,
    collapsedHeight: Dp = 44.dp,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    colors: TopAppBarColors? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    tag: String? = null,
    onBack: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(horizontal = 8.dp)
            .testTag("subscreen_header"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                    .testTag("subscreen_back_button")
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "< BACK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
        } else {
            CompositionLocalProvider(LocalContentColor provides WatchDogsTokens.CtOsCyan) {
                Row(
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    navigationIcon()
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides WatchDogsTokens.HudWhite) {
                ProvideTextStyle(
                    TextStyle(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 1.1.sp,
                        color = WatchDogsTokens.HudWhite,
                    ),
                ) {
                    title()
                }
            }
            if (subtitle != null) {
                CompositionLocalProvider(LocalContentColor provides WatchDogsTokens.OnSurfaceMuted) {
                    ProvideTextStyle(
                        TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                        ),
                    ) {
                        subtitle()
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tag != null) {
                Text(
                    text = formatWatchDogsHeaderTitle(tag),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.CtOsCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CompositionLocalProvider(LocalContentColor provides WatchDogsTokens.CtOsCyan) {
                actions()
            }
        }
    }
}

private val WatchDogsMoodAccents =
    listOf(
        WatchDogsTokens.CtOsCyan,
        WatchDogsTokens.DedSecMint,
        WatchDogsTokens.SignalOrange,
    )

fun formatWatchDogsHeaderTitle(title: String): String =
    title.trim().uppercase(Locale.ROOT)

fun formatWatchDogsSwitchLabel(checked: Boolean): String =
    if (checked) "ON" else "OFF"

fun selectWatchDogsMoodAccent(stripeColor: Long): Color {
    val index =
        if (stripeColor == Long.MIN_VALUE) {
            0
        } else {
            (kotlin.math.abs(stripeColor) % WatchDogsMoodAccents.size).toInt()
        }
    return WatchDogsMoodAccents[index]
}
