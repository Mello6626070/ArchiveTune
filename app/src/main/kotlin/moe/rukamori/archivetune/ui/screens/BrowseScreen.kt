/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.screens

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOf
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.extensions.toMediaItem
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.EpisodeItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.models.YTItem
import moe.rukamori.archivetune.playback.queues.ListQueue
import moe.rukamori.archivetune.ui.component.LocalMenuState
import moe.rukamori.archivetune.ui.component.shimmer.ShimmerHost
import moe.rukamori.archivetune.ui.menu.YouTubeAlbumMenu
import moe.rukamori.archivetune.ui.menu.YouTubeArtistMenu
import moe.rukamori.archivetune.ui.menu.YouTubePlaylistMenu
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.browse.BrowseAction
import moe.rukamori.archivetune.browse.BrowseEvent
import moe.rukamori.archivetune.browse.BrowseScreenState
import moe.rukamori.archivetune.browse.BrowseUiState
import moe.rukamori.archivetune.viewmodels.BrowseViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSubScreenHeader

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
    viewModel: BrowseViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current
    val menuState = LocalMenuState.current
    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val isPlaying by (playerConnection?.isPlaying ?: flowOf(false)).collectAsStateWithLifecycle(initialValue = false)
    val snackbarHostState = remember { SnackbarHostState() }
    val unknownErrorMessage = stringResource(R.string.error_unknown)
    val coroutineScope = rememberCoroutineScope()
    val onBack: () -> Unit = remember(navController) { { navController.navigateUp() } }
    val onRetry = remember(viewModel) { { viewModel.onAction(BrowseAction.Retry) } }
    val onLoadMore = remember(viewModel) { { viewModel.onAction(BrowseAction.LoadMore) } }
    val onItemClick =
        remember(viewModel) {
            { item: YTItem -> viewModel.onAction(BrowseAction.OpenItem(item.id)) }
        }
    val onItemLongClick =
        remember(viewModel) {
            { item: YTItem -> viewModel.onAction(BrowseAction.OpenItemMenu(item.id)) }
        }

    LaunchedEffect(
        viewModel,
        navController,
        playerConnection,
        menuState,
        coroutineScope,
        snackbarHostState,
        unknownErrorMessage,
    ) {
        viewModel.events.collect { event ->
            when (event) {
                is BrowseEvent.OpenAlbum -> navController.navigateToAlbum(event.browseId)
                is BrowseEvent.OpenPlaylist -> navController.navigate("online_playlist/${event.playlistId}")
                is BrowseEvent.OpenArtist -> navController.navigateToArtist(event.browseId)
                is BrowseEvent.OpenPodcast -> navController.navigate("podcast/${Uri.encode(event.browseId)}")
                is BrowseEvent.PlayEpisode -> {
                    playerConnection?.playQueue(
                        ListQueue(
                            title = event.episode.podcast?.name ?: event.episode.title,
                            items = listOf(event.episode.toMediaItem()),
                        ),
                    )
                }

                is BrowseEvent.ShowItemMenu -> {
                    menuState.show {
                        when (val item = event.item) {
                            is AlbumItem -> {
                                YouTubeAlbumMenu(
                                    albumItem = item,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }

                            is PlaylistItem -> {
                                YouTubePlaylistMenu(
                                    playlist = item,
                                    coroutineScope = coroutineScope,
                                    onDismiss = menuState::dismiss,
                                )
                            }

                            is ArtistItem -> {
                                YouTubeArtistMenu(
                                    artist = item,
                                    onDismiss = menuState::dismiss,
                                )
                            }

                            else -> Unit
                        }
                    }
                }

                is BrowseEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(unknownErrorMessage)
                }
            }
        }
    }

    BrowseScreenContent(
        state = state,
        isPlaying = isPlaying,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = onRetry,
        onLoadMore = onLoadMore,
        onItemClick = onItemClick,
        onItemLongClick = onItemLongClick,
    )
}

@Composable
private fun BrowseScreenContent(
    state: BrowseScreenState,
    isPlaying: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
) {
    val bottomPadding = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            WatchDogsSubScreenHeader(
                title = state.title().ifBlank { "BROWSE" },
                tag = "FEED",
                onBack = onBack,
            )

            when (state) {
                BrowseScreenState.Loading -> {
                    BrowseLoadingContent(
                        bottomPadding = bottomPadding,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                is BrowseScreenState.Empty -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        BrowseStatusCard(
                            title = stringResource(R.string.no_results_found).uppercase(),
                            subtitle = stringResource(R.string.browse_empty_description),
                            actionLabel = stringResource(R.string.retry).uppercase(),
                            onAction = onRetry,
                        )
                    }
                }

                is BrowseScreenState.Error -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        BrowseStatusCard(
                            title = stringResource(R.string.browse_load_failed).uppercase(),
                            subtitle = stringResource(state.messageResId),
                            actionLabel = stringResource(R.string.retry).uppercase(),
                            onAction = onRetry,
                        )
                    }
                }

                is BrowseScreenState.Success -> {
                    BrowseSuccessContent(
                        uiState = state.uiState,
                        isPlaying = isPlaying,
                        bottomPadding = bottomPadding,
                        onLoadMore = onLoadMore,
                        onItemClick = onItemClick,
                        onItemLongClick = onItemLongClick,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseSuccessContent(
    uiState: BrowseUiState,
    isPlaying: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onLoadMore: () -> Unit,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState, uiState.canLoadMore, uiState.isLoadingMore, uiState.items.size) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 && lastVisibleIndex >= layoutInfo.totalItemsCount - PaginationThreshold
        }.distinctUntilChanged()
            .filter { shouldLoad -> shouldLoad && uiState.canLoadMore && !uiState.isLoadingMore }
            .collect { onLoadMore() }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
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
        items(
            items = uiState.items,
            key = YTItem::id,
            contentType = { item -> item::class },
        ) { item ->
            val supportsLongClick = item is AlbumItem || item is PlaylistItem || item is ArtistItem
            BrowseGridCard(
                item = item,
                isPlaying = isPlaying,
                modifier = Modifier.combinedClickable(
                    onClick = { onItemClick(item) },
                    onLongClick = if (supportsLongClick) ({ onItemLongClick(item) }) else null,
                ),
            )
        }

        if (uiState.isLoadingMore) {
            item(
                key = "browse_loading_more",
                contentType = "browse_loading_more",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(20.dp),
                ) {
                    CircularProgressIndicator(color = WatchDogsTokens.CtOsCyan)
                }
            }
        }
    }
}

@Composable
private fun BrowseGridCard(
    item: YTItem,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val kindLabel = when (item) {
        is AlbumItem -> "ALBUM"
        is ArtistItem -> "ARTIST"
        is PlaylistItem -> "PLAYLIST"
        is PodcastItem -> "PODCAST"
        is EpisodeItem -> "EPISODE"
        is SongItem -> "TRACK"
    }
    val subtitle = when (item) {
        is AlbumItem -> item.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() } ?: item.year?.toString() ?: "ALBUM"
        is ArtistItem -> item.subscriberCountText?.takeIf { it.isNotBlank() } ?: item.monthlyListenerCountText?.takeIf { it.isNotBlank() } ?: "ARTIST"
        is PlaylistItem -> item.songCountText?.takeIf { it.isNotBlank() } ?: item.author?.name ?: "PLAYLIST"
        is PodcastItem -> item.author?.name ?: "PODCAST"
        is EpisodeItem -> item.podcast?.name ?: "EPISODE"
        is SongItem -> item.artists.joinToString(", ") { it.name }.ifBlank { "TRACK" }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(1.dp, WatchDogsTokens.BorderStroke),
        ) {
            HighResArtworkImage(
                model = item.thumbnail,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = if (isPlaying) kindLabel else kindLabel,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = WatchDogsTokens.CtOsCyan,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(WatchDogsTokens.PanelFill.copy(alpha = 0.88f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        Text(
            text = item.title,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = WatchDogsTokens.HudWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BrowseStatusCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.SignalOrange)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            letterSpacing = 1.sp,
            color = WatchDogsTokens.SignalOrange,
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
private fun BrowseLoadingContent(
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
            items(
                count = LoadingPlaceholderCount,
                key = { index -> "browse_placeholder_$index" },
                contentType = { "browse_placeholder" },
            ) {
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

@Composable
private fun BrowseScreenState.title(): String =
    when (this) {
        is BrowseScreenState.Success ->
            (
                uiState.title
                    ?: uiState.fallbackTitleResId?.let { titleResId -> stringResource(titleResId) }
            ).orEmpty()

        is BrowseScreenState.Empty ->
            (
                title
                    ?: fallbackTitleResId?.let { titleResId -> stringResource(titleResId) }
            ).orEmpty()

        BrowseScreenState.Loading,
        is BrowseScreenState.Error,
        -> ""
    }

private const val LoadingPlaceholderCount = 8
private const val PaginationThreshold = 4
