/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.flow.flowOf
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.ui.component.LocalMenuState
import moe.rukamori.archivetune.ui.component.shimmer.ShimmerHost
import moe.rukamori.archivetune.ui.menu.YouTubeAlbumMenu
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.viewmodels.NewReleaseContent
import moe.rukamori.archivetune.viewmodels.NewReleaseUiState
import moe.rukamori.archivetune.viewmodels.NewReleaseViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSubScreenHeader

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NewReleaseScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
    viewModel: NewReleaseViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current
    val isPlaying by (playerConnection?.isPlaying ?: flowOf(false)).collectAsStateWithLifecycle(initialValue = false)
    val mediaMetadata by (playerConnection?.mediaMetadata ?: flowOf(null)).collectAsStateWithLifecycle(initialValue = null)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(NewReleaseTab.All) }

    val bottomPadding = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas),
    ) {
        WatchDogsSubScreenHeader(
            title = stringResource(R.string.new_releases),
            tag = "RELEASES",
            onBack = navController::navigateUp,
        )

        when (val state = uiState) {
            NewReleaseUiState.Loading -> {
                NewReleaseLoadingView(
                    bottomPadding = bottomPadding,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }

            is NewReleaseUiState.Success -> {
                NewReleaseGridContent(
                    content = state.content,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    bottomPadding = bottomPadding,
                    activeAlbumId = mediaMetadata?.album?.id,
                    isPlaying = isPlaying,
                    onReleaseClick = { album -> navController.navigateToAlbum(album.id) },
                    onReleaseLongClick = { album ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                            YouTubeAlbumMenu(
                                albumItem = album,
                                navController = navController,
                                onDismiss = menuState::dismiss,
                            )
                        }
                    },
                    onRefresh = viewModel::retry,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }

            NewReleaseUiState.Error -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NewReleaseStatusCard(
                        title = stringResource(R.string.network_unavailable).uppercase(),
                        subtitle = "Check network connection and retry",
                        actionLabel = stringResource(R.string.retry).uppercase(),
                        isError = true,
                        onAction = viewModel::retry,
                    )
                }
            }

            NewReleaseUiState.Empty -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NewReleaseStatusCard(
                        title = stringResource(R.string.no_results_found).uppercase(),
                        subtitle = "No new releases returned for this feed",
                        actionLabel = stringResource(R.string.refresh).uppercase(),
                        isError = false,
                        onAction = viewModel::retry,
                    )
                }
            }
        }
    }
}

@Immutable
private enum class NewReleaseTab(
    @StringRes val titleRes: Int,
    val badge: String,
    val contentType: String,
) {
    All(
        titleRes = R.string.filter_all,
        badge = "ALL",
        contentType = "new_release_all_grid_item",
    ),
    Albums(
        titleRes = R.string.albums,
        badge = "ALBUM",
        contentType = "new_release_album_grid_item",
    ),
    Singles(
        titleRes = R.string.singles,
        badge = "SINGLE",
        contentType = "new_release_single_grid_item",
    ),
    Ep(
        titleRes = R.string.ep,
        badge = "EP",
        contentType = "new_release_ep_grid_item",
    ),
}

@Immutable
private data class NewReleaseSection(
    val tab: NewReleaseTab,
    val releases: List<AlbumItem>,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewReleaseGridContent(
    content: NewReleaseContent,
    selectedTab: NewReleaseTab,
    onTabSelected: (NewReleaseTab) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    activeAlbumId: String?,
    isPlaying: Boolean,
    onReleaseClick: (AlbumItem) -> Unit,
    onReleaseLongClick: (AlbumItem) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSections = remember(content) { content.releaseSections() }
    val releases = remember(content, selectedTab) {
        if (selectedTab == NewReleaseTab.All) emptyList() else content.releasesFor(selectedTab)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(
            start = 10.dp,
            top = 10.dp,
            end = 10.dp,
            bottom = bottomPadding + 12.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        item(
            key = "new_release_summary",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "new_release_summary",
        ) {
            NewReleaseSummaryCard(
                content = content,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
            )
        }

        if (selectedTab == NewReleaseTab.All) {
            allSections.forEach { section ->
                item(
                    key = "new_release_section_header_${section.tab.name}",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "new_release_section_header",
                ) {
                    NewReleaseSectionHeader(
                        title = stringResource(section.tab.titleRes).uppercase(),
                        count = section.releases.size,
                    )
                }

                item(
                    key = "new_release_section_${section.tab.name}",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "new_release_horizontal_section",
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = section.releases,
                            key = { it.id },
                            contentType = { section.tab.contentType },
                        ) { album ->
                            NewReleaseCard(
                                album = album,
                                badge = section.tab.badge,
                                isActive = activeAlbumId == album.id,
                                isPlaying = isPlaying,
                                modifier = Modifier
                                    .width(152.dp)
                                    .animateItem()
                                    .combinedClickable(
                                        onClick = { onReleaseClick(album) },
                                        onLongClick = { onReleaseLongClick(album) },
                                    ),
                            )
                        }
                    }
                }
            }
        } else if (releases.isEmpty()) {
            item(
                key = "new_release_empty_${selectedTab.name}",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "new_release_empty",
            ) {
                NewReleaseStatusCard(
                    title = stringResource(R.string.no_releases_found).uppercase(),
                    subtitle = "No items in this category",
                    actionLabel = stringResource(R.string.refresh).uppercase(),
                    isError = false,
                    onAction = onRefresh,
                )
            }
        } else {
            items(
                items = releases,
                key = { it.id },
                contentType = { selectedTab.contentType },
            ) { album ->
                NewReleaseCard(
                    album = album,
                    badge = selectedTab.badge,
                    isActive = activeAlbumId == album.id,
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .combinedClickable(
                            onClick = { onReleaseClick(album) },
                            onLongClick = { onReleaseLongClick(album) },
                        ),
                )
            }
        }
    }
}

@Composable
private fun NewReleaseSectionHeader(
    title: String,
    count: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            letterSpacing = 1.sp,
            color = WatchDogsTokens.HudWhite,
        )
        Text(
            text = "$count ITEMS",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
    }
}

@Composable
private fun NewReleaseCard(
    album: AlbumItem,
    badge: String,
    isActive: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke
    val artistLine = album.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() }
        ?: album.year?.toString()
        ?: badge

    Column(
        modifier = modifier
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, borderColor)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(1.dp, borderColor),
        ) {
            HighResArtworkImage(
                model = album.thumbnail,
                contentDescription = album.title,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = if (isActive && isPlaying) "LIVE" else badge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = if (isActive) WatchDogsTokens.CtOsCyanInk else WatchDogsTokens.CtOsCyan,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.PanelFill.copy(alpha = 0.88f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        Text(
            text = album.title,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.HudWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = artistLine.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NewReleaseSummaryCard(
    content: NewReleaseContent,
    selectedTab: NewReleaseTab,
    onTabSelected: (NewReleaseTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.total_releases).uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
                Text(
                    text = content.totalReleases.toString(),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
            Text(
                text = "ALBUMS ${content.albums.size} // SINGLES ${content.singles.size} // EP ${content.eps.size}",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NewReleaseTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.PanelElevatedFill)
                        .border(
                            WatchDogsTokens.PanelBorderWidth,
                            if (selected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                        )
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(tab.titleRes).uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (selected) WatchDogsTokens.CtOsCyanInk else WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun NewReleaseStatusCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    isError: Boolean,
    onAction: () -> Unit,
) {
    val accent = if (isError) WatchDogsTokens.SignalOrange else WatchDogsTokens.CtOsCyan
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, accent)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            letterSpacing = 1.sp,
            color = accent,
        )
        Text(
            text = subtitle,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
        )
        Box(
            modifier = Modifier
                .background(WatchDogsTokens.CtOsCyan)
                .clickable(onClick = onAction)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = actionLabel,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.CtOsCyanInk,
            )
        }
    }
}

@Composable
private fun NewReleaseLoadingView(
    bottomPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    ShimmerHost {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = 10.dp,
                top = 10.dp,
                end = 10.dp,
                bottom = bottomPadding + 12.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = false,
            modifier = modifier,
        ) {
            items(8) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke),
                )
            }
        }
    }
}

private fun NewReleaseContent.releasesFor(tab: NewReleaseTab): List<AlbumItem> =
    when (tab) {
        NewReleaseTab.All -> emptyList()
        NewReleaseTab.Albums -> albums
        NewReleaseTab.Singles -> singles
        NewReleaseTab.Ep -> eps
    }

private fun NewReleaseContent.releaseSections(): List<NewReleaseSection> =
    buildList {
        if (albums.isNotEmpty()) {
            add(NewReleaseSection(NewReleaseTab.Albums, albums))
        }
        if (singles.isNotEmpty()) {
            add(NewReleaseSection(NewReleaseTab.Singles, singles))
        }
        if (eps.isNotEmpty()) {
            add(NewReleaseSection(NewReleaseTab.Ep, eps))
        }
    }
