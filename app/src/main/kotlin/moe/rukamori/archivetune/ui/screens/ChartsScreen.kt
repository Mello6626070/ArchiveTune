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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import moe.rukamori.archivetune.extensions.toMediaItem
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.EpisodeItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.models.YTItem
import moe.rukamori.archivetune.innertube.pages.ChartsPage
import moe.rukamori.archivetune.playback.queues.ListQueue
import moe.rukamori.archivetune.ui.component.LocalMenuState
import moe.rukamori.archivetune.ui.component.shimmer.ShimmerHost
import moe.rukamori.archivetune.ui.menu.YouTubeAlbumMenu
import moe.rukamori.archivetune.ui.menu.YouTubeArtistMenu
import moe.rukamori.archivetune.ui.menu.YouTubePlaylistMenu
import moe.rukamori.archivetune.ui.menu.YouTubeSongMenu
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.viewmodels.ChartsViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSubScreenHeader
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration

enum class ChartsScreenViewMode {
    LOADING,
    ERROR,
    EMPTY,
    CONTENT,
}

data class ChartMediaCardModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val kindBadge: String,
    val rankBadge: String?,
    val thumbnailUrl: String?,
    val item: YTItem,
)

fun resolveChartsScreenViewMode(
    chartsPage: ChartsPage?,
    isLoading: Boolean,
    error: String?,
): ChartsScreenViewMode =
    when {
        chartsPage != null -> {
            val hasItems = chartsPage.sections.any { it.items.isNotEmpty() }
            if (hasItems) ChartsScreenViewMode.CONTENT else ChartsScreenViewMode.EMPTY
        }

        error != null && !isLoading -> ChartsScreenViewMode.ERROR
        else -> ChartsScreenViewMode.LOADING
    }

fun resolveChartSongRankBadge(
    song: SongItem,
    index: Int,
): String {
    val rank = (song.chartPosition ?: (index + 1)).coerceAtLeast(1)
    return "#${rank.toString().padStart(2, '0')}"
}

fun buildChartMediaCards(
    items: List<YTItem>,
    showRanks: Boolean = false,
): List<ChartMediaCardModel> =
    items
        .filter { it !is SongItem }
        .distinctBy { it.id }
        .mapIndexed { index, item ->
            val rankBadge = if (showRanks) "#${(index + 1).toString().padStart(2, '0')}" else null
            when (item) {
                is PlaylistItem ->
                    ChartMediaCardModel(
                        id = item.id,
                        title = item.title,
                        subtitle = item.songCountText?.takeIf { it.isNotBlank() } ?: item.author?.name ?: "YouTube Charts",
                        kindBadge = "CHART",
                        rankBadge = rankBadge,
                        thumbnailUrl = item.thumbnail,
                        item = item,
                    )

                is ArtistItem ->
                    ChartMediaCardModel(
                        id = item.id,
                        title = item.title,
                        subtitle = item.subscriberCountText?.takeIf { it.isNotBlank() }
                            ?: item.monthlyListenerCountText?.takeIf { it.isNotBlank() }
                            ?: "ARTIST",
                        kindBadge = "ARTIST",
                        rankBadge = rankBadge,
                        thumbnailUrl = item.thumbnail,
                        item = item,
                    )

                is AlbumItem ->
                    ChartMediaCardModel(
                        id = item.id,
                        title = item.title,
                        subtitle = item.artists
                            ?.joinToString(", ") { it.name }
                            ?.takeIf { it.isNotBlank() }
                            ?: item.year?.toString()
                            ?: "ALBUM",
                        kindBadge = "ALBUM",
                        rankBadge = rankBadge,
                        thumbnailUrl = item.thumbnail,
                        item = item,
                    )

                is PodcastItem ->
                    ChartMediaCardModel(
                        id = item.id,
                        title = item.title,
                        subtitle = item.author?.name?.takeIf { it.isNotBlank() } ?: "PODCAST",
                        kindBadge = "PODCAST",
                        rankBadge = rankBadge,
                        thumbnailUrl = item.thumbnail,
                        item = item,
                    )

                is EpisodeItem ->
                    ChartMediaCardModel(
                        id = item.id,
                        title = item.title,
                        subtitle = item.podcast?.name?.takeIf { it.isNotBlank() } ?: item.dateText ?: "EPISODE",
                        kindBadge = "EPISODE",
                        rankBadge = rankBadge,
                        thumbnailUrl = item.thumbnail,
                        item = item,
                    )

                is SongItem -> error("SongItem filtered above")
            }
        }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChartsScreen(
    navController: NavController,
    viewModel: ChartsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current
    val isPlaying by remember(playerConnection) {
        playerConnection?.isPlaying ?: flowOf(false)
    }.collectAsStateWithLifecycle(initialValue = false)
    val mediaMetadata by remember(playerConnection) {
        playerConnection?.mediaMetadata ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    val chartsPage by viewModel.chartsPage.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (chartsPage == null && !isLoading) {
            viewModel.loadCharts()
        }
    }

    val viewMode = remember(chartsPage, isLoading, error) {
        resolveChartsScreenViewMode(chartsPage = chartsPage, isLoading = isLoading, error = error)
    }

    val bottomPadding = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas)
            .testTag("charts_screen"),
    ) {
        WatchDogsSubScreenHeader(
            title = "CHARTS // TOP 100",
            tag = "RANKING",
            onBack = navController::navigateUp,
        )

        when (viewMode) {
            ChartsScreenViewMode.LOADING -> {
                ChartsLoadingView()
            }

            ChartsScreenViewMode.ERROR -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ChartsStatusCard(
                        title = "FAILED TO SYNC CHARTS",
                        subtitle = error ?: "Check network connection and retry",
                        actionLabel = stringResource(R.string.retry).uppercase(),
                        onAction = { viewModel.loadCharts() },
                    )
                }
            }

            ChartsScreenViewMode.EMPTY -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ChartsStatusCard(
                        title = "NO CHARTS DATA AVAILABLE",
                        subtitle = "YouTube Music returned no chart entries for this region",
                        actionLabel = stringResource(R.string.retry).uppercase(),
                        onAction = { viewModel.loadCharts() },
                    )
                }
            }

            ChartsScreenViewMode.CONTENT -> {
                val sections = chartsPage?.sections.orEmpty()
                val trendingLabel = stringResource(R.string.trending)
                val topVideosLabel = stringResource(R.string.top_music_videos)
                val chartsFallbackLabel = stringResource(R.string.charts)
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("charts_content_list"),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        top = 10.dp,
                        end = 10.dp,
                        bottom = bottomPadding + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sections.forEachIndexed { sectionIndex, section ->
                        val songs = section.items.filterIsInstance<SongItem>().distinctBy { it.id }
                        val mediaCards = buildChartMediaCards(
                            items = section.items,
                            showRanks = section.chartType == ChartsPage.ChartType.TOP ||
                                section.chartType == ChartsPage.ChartType.TRENDING,
                        )
                        val localizedTitle = when (section.title) {
                            "Trending" -> trendingLabel
                            "Top music videos" -> topVideosLabel
                            else -> section.title.ifBlank { chartsFallbackLabel }
                        }
                        val countTag = when {
                            songs.isNotEmpty() -> "${songs.size} TRACKS"
                            mediaCards.isNotEmpty() -> "${mediaCards.size} ITEMS"
                            else -> ""
                        }

                        if (songs.isNotEmpty() || mediaCards.isNotEmpty()) {
                            item(key = "chart_header_${sectionIndex}_${section.title}") {
                                ChartsSectionHeaderRow(
                                    title = localizedTitle.uppercase(),
                                    trailingTag = countTag,
                                )
                            }
                        }

                        if (songs.isNotEmpty()) {
                            itemsIndexed(
                                items = songs,
                                key = { idx, song -> "song_${sectionIndex}_${song.id}_$idx" },
                            ) { index, song ->
                                val isActive = song.id == mediaMetadata?.id
                                ChartRankedSongRow(
                                    song = song,
                                    rankBadge = resolveChartSongRankBadge(song, index),
                                    isActive = isActive,
                                    isPlaying = isPlaying,
                                    onClick = {
                                        val pc = playerConnection ?: return@ChartRankedSongRow
                                        if (isActive) {
                                            pc.player.togglePlayPause()
                                        } else {
                                            pc.playQueue(
                                                ListQueue(
                                                    title = localizedTitle,
                                                    items = songs.map { it.toMediaItem() },
                                                    startIndex = index,
                                                ),
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        menuState.show {
                                            YouTubeSongMenu(
                                                song = song,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                    onMenuClick = {
                                        menuState.show {
                                            YouTubeSongMenu(
                                                song = song,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                )
                            }
                        }

                        if (mediaCards.isNotEmpty()) {
                            val rows = mediaCards.chunked(2)
                            items(
                                items = rows,
                                key = { row ->
                                    "cards_${sectionIndex}_" + row.joinToString("_") { it.id }
                                },
                            ) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { card ->
                                        ChartMediaCard(
                                            card = card,
                                            onClick = {
                                                when (val target = card.item) {
                                                    is PlaylistItem -> navController.navigate("online_playlist/${target.id}")
                                                    is AlbumItem -> navController.navigateToAlbum(target.id)
                                                    is ArtistItem -> navController.navigateToArtist(target.id)
                                                    is PodcastItem -> navController.navigate("podcast/${Uri.encode(target.browseId)}")
                                                    is EpisodeItem, is SongItem -> Unit
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                when (val target = card.item) {
                                                    is PlaylistItem -> {
                                                        menuState.show {
                                                            YouTubePlaylistMenu(
                                                                playlist = target,
                                                                coroutineScope = coroutineScope,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    }

                                                    is AlbumItem -> {
                                                        menuState.show {
                                                            YouTubeAlbumMenu(
                                                                albumItem = target,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    }

                                                    is ArtistItem -> {
                                                        menuState.show {
                                                            YouTubeArtistMenu(
                                                                artist = target,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    }

                                                    is PodcastItem, is EpisodeItem, is SongItem -> Unit
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Box(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartsLoadingView() {
    ShimmerHost(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartsStatusCard(
                title = "SYNCING CHARTS FEED...",
                subtitle = "Fetching regional trending tracks, top videos, and artists",
                actionLabel = null,
                onAction = null,
            )
            repeat(6) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(WatchDogsTokens.PanelElevatedFill),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .height(12.dp)
                                .width(180.dp)
                                .background(WatchDogsTokens.PanelElevatedFill),
                        )
                        Box(
                            modifier = Modifier
                                .height(10.dp)
                                .width(110.dp)
                                .background(WatchDogsTokens.GridLine),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartsStatusCard(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.HudWhite,
            )
            Text(
                text = subtitle,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp, minHeight = 36.dp)
                    .background(WatchDogsTokens.CtOsCyan)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }
        }
    }
}

@Composable
private fun ChartsSectionHeaderRow(
    title: String,
    trailingTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(12.dp)
                    .background(WatchDogsTokens.CtOsCyan),
            )
            Text(
                text = title,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
        }
        if (trailingTag.isNotBlank()) {
            Text(
                text = trailingTag,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChartRankedSongRow(
    song: SongItem,
    rankBadge: String,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit,
) {
    val bgColor = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
    val borderColor = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke
    val titleColor = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
    val subtitleColor = if (isActive) WatchDogsTokens.MutedLightText else WatchDogsTokens.OnSurfaceMuted
    val artistsText = song.artists
        .joinToString(", ") { it.name }
        .ifBlank { "YouTube Music" }
    val durationLabel = song.duration?.let { formatDuration(it * 1000L) }
    val subtitleLine = listOfNotNull(artistsText, durationLabel).joinToString(" • ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .background(bgColor)
            .border(1.dp, borderColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(66.dp)
                .fillMaxHeight()
                .background(WatchDogsTokens.GridLine),
            contentAlignment = Alignment.Center,
        ) {
            HighResArtworkImage(
                model = song.thumbnail,
                contentDescription = song.title,
                targetDimPx = 544,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(WatchDogsTokens.DarkInk.copy(alpha = 0.88f))
                    .border(1.dp, WatchDogsTokens.CtOsCyan)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = rankBadge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = if (isActive && isPlaying) "▶ ${song.title}" else song.title,
                fontFamily = InterFontFamily,
                fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                fontSize = 12.sp,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleLine,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .clickable(onClick = onMenuClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = null,
                tint = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.OnSurfaceMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChartMediaCard(
    card: ChartMediaCardModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(
                    Brush.linearGradient(
                        listOf(WatchDogsTokens.BorderSubtle, WatchDogsTokens.PanelFill),
                    ),
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (!card.thumbnailUrl.isNullOrBlank()) {
                HighResArtworkImage(
                    model = card.thumbnailUrl,
                    contentDescription = card.title,
                    targetDimPx = 544,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!card.rankBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(WatchDogsTokens.DarkInk.copy(alpha = 0.88f))
                        .border(1.dp, WatchDogsTokens.CtOsCyan)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = card.rankBadge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(WatchDogsTokens.PanelElevatedFill.copy(alpha = 0.92f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = card.subtitle,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .background(
                            when (card.kindBadge) {
                                "CHART" -> WatchDogsTokens.CtOsCyan
                                "ARTIST" -> WatchDogsTokens.DedSecMint
                                else -> WatchDogsTokens.SignalOrange
                            },
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = card.kindBadge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = if (card.kindBadge == "PODCAST") WatchDogsTokens.HudWhite else WatchDogsTokens.DarkInk,
                        maxLines = 1,
                    )
                }
            }
        }

        Text(
            text = card.title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = WatchDogsTokens.HudWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(6.dp),
        )
    }
}
