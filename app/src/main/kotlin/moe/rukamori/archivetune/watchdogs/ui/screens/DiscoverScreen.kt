package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.ContentUris
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.TrackCoverImage
import moe.rukamori.archivetune.watchdogs.ui.components.resolveAlbumArtworkModel

enum class DiscoverSubTab(val label: String) {
    QUICK_PICKS("Quick Picks"),
    FOR_YOU("For You"),
    CHARTS("Charts"),
}

enum class DiscoverBentoModule(
    val tag: String,
    val title: String,
    val spanColumns: Int,
) {
    SPEED_DIAL("SPEED DIAL", "Pinned Mix", 2),
    CHARTS("CHARTS", "TOP 100", 1),
    MOODS("MOODS", "GENRES", 1),
    NEW_RELEASES("NEW RELEASES", "Fresh Drops", 2),
    TOGETHER("TOGETHER", "SYNC ROOM", 1),
    RECOGNIZE("RECOGNIZE", "AUDIO ID", 1),
}

data class DiscoverMediaCardModel(
    val id: String,
    val title: String,
    val metricBadge: String,
    val kindBadge: String,
    val thumbnailUrl: String?,
    val fallbackAlbumId: Long? = null,
    val isHighlighted: Boolean = false,
    val sourcePlaylist: PlaylistSummary? = null,
    val sourceAlbum: AlbumSummary? = null,
)

fun buildDiscoverMediaCards(
    ytPlaylists: List<PlaylistSummary>,
    ytAlbums: List<AlbumSummary>,
    localPlaylists: List<PlaylistSummary>,
    localAlbums: List<AlbumSummary>,
    activeId: String? = null,
): List<DiscoverMediaCardModel> {
    val raw = buildList {
        ytPlaylists.forEach { playlist ->
            add(
                DiscoverMediaCardModel(
                    id = playlist.archiveId,
                    title = playlist.name,
                    metricBadge = if (playlist.trackCount > 0) "${playlist.trackCount} tracks" else "Playlist",
                    kindBadge = "YT MIX",
                    thumbnailUrl = playlist.thumbnailUrl,
                    sourcePlaylist = playlist,
                ),
            )
        }
        ytAlbums.forEach { album ->
            add(
                DiscoverMediaCardModel(
                    id = album.archiveId,
                    title = album.album,
                    metricBadge = if (album.trackCount > 0) "${album.trackCount} tracks" else "Album",
                    kindBadge = "ALBUM",
                    thumbnailUrl = album.thumbnailUrl,
                    fallbackAlbumId = album.albumId,
                    sourceAlbum = album,
                ),
            )
        }
        localPlaylists.forEach { playlist ->
            add(
                DiscoverMediaCardModel(
                    id = playlist.archiveId,
                    title = playlist.name,
                    metricBadge = if (playlist.trackCount > 0) "${playlist.trackCount} tracks" else "Playlist",
                    kindBadge = if (playlist.isLocal) "LOCAL" else "YT MIX",
                    thumbnailUrl = playlist.thumbnailUrl,
                    sourcePlaylist = playlist,
                ),
            )
        }
        localAlbums.forEach { album ->
            add(
                DiscoverMediaCardModel(
                    id = album.archiveId,
                    title = album.album,
                    metricBadge = if (album.trackCount > 0) "${album.trackCount} tracks" else "Album",
                    kindBadge = "ALBUM",
                    thumbnailUrl = album.thumbnailUrl,
                    fallbackAlbumId = album.albumId,
                    sourceAlbum = album,
                ),
            )
        }
    }.distinctBy { it.id }

    return raw.mapIndexed { index, model ->
        val highlighted = if (activeId != null) model.id == activeId else index == 0
        model.copy(isHighlighted = highlighted)
    }
}

fun selectDiscoverFeedTracks(
    subTab: DiscoverSubTab,
    ytFeedTracks: List<TrackEntity>,
    allSongs: List<TrackEntity>,
): List<TrackEntity> =
    when (subTab) {
        DiscoverSubTab.QUICK_PICKS -> ytFeedTracks.ifEmpty { allSongs }
        DiscoverSubTab.FOR_YOU ->
            (ytFeedTracks + allSongs)
                .distinctBy { it.archiveId }
                .sortedWith(compareByDescending<TrackEntity> { it.isFavorite }.thenByDescending { it.playCount })
        DiscoverSubTab.CHARTS ->
            (ytFeedTracks + allSongs)
                .distinctBy { it.archiveId }
                .sortedByDescending { it.playCount }
    }

data class DiscoverTabSectionPlan(
    val showBentoLauncher: Boolean,
    val showMixCards: Boolean,
    val showFreshDrops: Boolean,
    val showTopVideos: Boolean,
    val showTrackRanks: Boolean,
    val feedHeaderTitle: String,
    val primaryTracks: List<TrackEntity>,
)

fun buildDiscoverTabPlan(
    subTab: DiscoverSubTab,
    quickPickTracks: List<TrackEntity>,
    forYouTracks: List<TrackEntity>,
    chartTracks: List<TrackEntity>,
    chartVideoTracks: List<TrackEntity>,
    ytFeedTracks: List<TrackEntity>,
    allSongs: List<TrackEntity>,
    newReleaseAlbums: List<AlbumSummary>,
): DiscoverTabSectionPlan =
    when (subTab) {
        DiscoverSubTab.QUICK_PICKS -> DiscoverTabSectionPlan(
            showBentoLauncher = true,
            showMixCards = false,
            showFreshDrops = false,
            showTopVideos = false,
            showTrackRanks = false,
            feedHeaderTitle = "QUICK PICKS RADIO FEED",
            primaryTracks = quickPickTracks
                .ifEmpty { ytFeedTracks }
                .ifEmpty { allSongs },
        )

        DiscoverSubTab.FOR_YOU -> DiscoverTabSectionPlan(
            showBentoLauncher = false,
            showMixCards = true,
            showFreshDrops = newReleaseAlbums.isNotEmpty(),
            showTopVideos = false,
            showTrackRanks = false,
            feedHeaderTitle = "FOR YOU MIXES & FAVORITES",
            primaryTracks = forYouTracks
                .ifEmpty { selectDiscoverFeedTracks(DiscoverSubTab.FOR_YOU, ytFeedTracks, allSongs) },
        )

        DiscoverSubTab.CHARTS -> DiscoverTabSectionPlan(
            showBentoLauncher = false,
            showMixCards = false,
            showFreshDrops = false,
            showTopVideos = chartVideoTracks.isNotEmpty(),
            showTrackRanks = true,
            feedHeaderTitle = "TOP CHARTS & TRENDING",
            primaryTracks = chartTracks
                .ifEmpty { selectDiscoverFeedTracks(DiscoverSubTab.CHARTS, ytFeedTracks, allSongs) },
        )
    }

fun formatChartRankBadge(rank: Int): String =
    "#${rank.coerceAtLeast(1).toString().padStart(2, '0')}"

@Composable
fun DiscoverScreen(
    ytFeedTracks: List<TrackEntity>,
    ytFeedAlbums: List<AlbumSummary>,
    ytFeedPlaylists: List<PlaylistSummary>,
    allSongs: List<TrackEntity>,
    albums: List<AlbumSummary>,
    playlists: List<PlaylistSummary>,
    activeTrackArchiveId: String?,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onOpenMoods: () -> Unit,
    onOpenTogether: () -> Unit,
    onOpenRecognize: () -> Unit,
    modifier: Modifier = Modifier,
    quickPickTracks: List<TrackEntity> = emptyList(),
    forYouTracks: List<TrackEntity> = emptyList(),
    chartTracks: List<TrackEntity> = emptyList(),
    chartVideoTracks: List<TrackEntity> = emptyList(),
    newReleaseAlbums: List<AlbumSummary> = emptyList(),
    isDiscoverLoading: Boolean = false,
    discoverError: String? = null,
    onOpenCharts: () -> Unit = {},
    onOpenNewReleases: () -> Unit = {},
    onRetryDiscover: () -> Unit = {},
) {
    var selectedSubTab by rememberSaveable { mutableStateOf(DiscoverSubTab.QUICK_PICKS) }
    val listState = rememberLazyListState()

    LaunchedEffect(selectedSubTab) {
        listState.scrollToItem(0)
    }

    val playedCount = remember(allSongs) { allSongs.count { it.playCount > 0 } }
    val likedCount = remember(allSongs) { allSongs.count { it.isFavorite } }
    val totalFeedCount = remember(ytFeedTracks, allSongs, quickPickTracks) {
        (quickPickTracks.size + ytFeedTracks.size + allSongs.size).coerceAtLeast(1)
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val cardColumns = if (isLandscape) 3 else 2

    val mediaCards = remember(ytFeedPlaylists, ytFeedAlbums, playlists, albums) {
        buildDiscoverMediaCards(
            ytPlaylists = ytFeedPlaylists,
            ytAlbums = ytFeedAlbums,
            localPlaylists = playlists,
            localAlbums = albums,
            activeId = null,
        ).take(8)
    }
    val cardRows = remember(mediaCards, cardColumns) { mediaCards.chunked(cardColumns) }

    val freshDropCards = remember(newReleaseAlbums) {
        newReleaseAlbums.take(6).mapIndexed { idx, album ->
            DiscoverMediaCardModel(
                id = "fresh_${album.archiveId}",
                title = album.album,
                metricBadge = album.year?.toString() ?: album.artist.ifBlank { "Album" },
                kindBadge = "FRESH",
                thumbnailUrl = album.thumbnailUrl,
                fallbackAlbumId = album.albumId,
                isHighlighted = idx == 0,
                sourceAlbum = album,
            )
        }
    }
    val freshDropRows = remember(freshDropCards, cardColumns) { freshDropCards.chunked(cardColumns) }

    val tabPlan = remember(
        selectedSubTab,
        quickPickTracks,
        forYouTracks,
        chartTracks,
        chartVideoTracks,
        ytFeedTracks,
        allSongs,
        newReleaseAlbums,
    ) {
        buildDiscoverTabPlan(
            subTab = selectedSubTab,
            quickPickTracks = quickPickTracks,
            forYouTracks = forYouTracks,
            chartTracks = chartTracks,
            chartVideoTracks = chartVideoTracks,
            ytFeedTracks = ytFeedTracks,
            allSongs = allSongs,
            newReleaseAlbums = newReleaseAlbums,
        )
    }
    val feedTracks = remember(tabPlan) { tabPlan.primaryTracks.take(24) }
    val chartVideos = remember(chartVideoTracks) { chartVideoTracks.take(12) }

    val hasAnyContentForTab =
        tabPlan.showBentoLauncher ||
            feedTracks.isNotEmpty() ||
            (tabPlan.showMixCards && cardRows.isNotEmpty()) ||
            (tabPlan.showFreshDrops && freshDropRows.isNotEmpty()) ||
            (tabPlan.showTopVideos && chartVideos.isNotEmpty())

    Column(modifier = modifier.fillMaxSize()) {
        DiscoverHeaderBlock(
            selectedSubTab = selectedSubTab,
            playedCount = playedCount,
            totalCount = totalFeedCount,
            likedCount = likedCount,
            onSelectSubTab = { selectedSubTab = it },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("discover_feed_list"),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isDiscoverLoading && !hasAnyContentForTab) {
                item(key = "discover_loading") {
                    DiscoverStatusCard(
                        title = "SYNCING AUDIO FEED...",
                        subtitle = "Fetching recommendations, charts, and fresh drops",
                        actionLabel = null,
                        onAction = null,
                    )
                }
            } else if (discoverError != null && !hasAnyContentForTab) {
                item(key = "discover_error") {
                    DiscoverStatusCard(
                        title = discoverError,
                        subtitle = "Check network status or retry feed sync",
                        actionLabel = "RETRY",
                        onAction = onRetryDiscover,
                    )
                }
            }

            if (tabPlan.showBentoLauncher) {
                item(key = "quick_access_bento") {
                    DiscoverBentoLauncherSection(
                        onPlaySpeedDial = {
                            val pool = feedTracks.ifEmpty { allSongs }
                            if (pool.isNotEmpty()) onPlayTracks(pool, 0)
                        },
                        onOpenCharts = onOpenCharts,
                        onOpenMoods = onOpenMoods,
                        onOpenNewReleases = onOpenNewReleases,
                        onOpenTogether = onOpenTogether,
                        onOpenRecognize = onOpenRecognize,
                    )
                }
            }

            if (tabPlan.showMixCards && cardRows.isNotEmpty()) {
                item(key = "mixes_header") {
                    DiscoverSectionHeaderRow(
                        title = "KEEP LISTENING & MIXES",
                        trailingLabel = "MIXES & ALBUMS",
                    )
                }

                items(cardRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                    DiscoverMediaCardRow(
                        pair = pair,
                        columns = cardColumns,
                        onOpenAlbum = onOpenAlbum,
                        onOpenPlaylist = onOpenPlaylist,
                    )
                }
            }

            if (feedTracks.isNotEmpty()) {
                item(key = "track_feed_header_${selectedSubTab.name}") {
                    DiscoverSectionHeaderRow(
                        title = tabPlan.feedHeaderTitle,
                        trailingLabel = if (selectedSubTab == DiscoverSubTab.CHARTS) "FULL CHARTS >" else null,
                        onTrailingClick = if (selectedSubTab == DiscoverSubTab.CHARTS) onOpenCharts else null,
                    )
                }

                items(
                    count = feedTracks.size,
                    key = { idx -> "${selectedSubTab.name}_${feedTracks[idx].archiveId}" },
                ) { index ->
                    val track = feedTracks[index]
                    DiscoverTrackFeedRow(
                        track = track,
                        isActive = (activeTrackArchiveId != null && track.archiveId == activeTrackArchiveId) ||
                            (activeTrackArchiveId == null && index == 0),
                        popularityFraction = ((feedTracks.size - index).toFloat() / feedTracks.size.coerceAtLeast(1)).coerceIn(0.25f, 0.92f),
                        rankBadge = if (tabPlan.showTrackRanks) formatChartRankBadge(index + 1) else null,
                        onClick = { onPlayTracks(feedTracks, index) },
                    )
                }
            } else if (!tabPlan.showBentoLauncher && !isDiscoverLoading && discoverError == null) {
                item(key = "discover_empty_${selectedSubTab.name}") {
                    DiscoverStatusCard(
                        title = "NO ${selectedSubTab.label.uppercase()} ITEMS LOADED",
                        subtitle = "Retry sync or check local audio permissions",
                        actionLabel = "RETRY",
                        onAction = onRetryDiscover,
                    )
                }
            }

            if (tabPlan.showFreshDrops && freshDropRows.isNotEmpty()) {
                item(key = "fresh_drops_header") {
                    DiscoverSectionHeaderRow(
                        title = "FRESH DROPS",
                        trailingLabel = "VIEW ALL >",
                        onTrailingClick = onOpenNewReleases,
                    )
                }

                items(freshDropRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                    DiscoverMediaCardRow(
                        pair = pair,
                        columns = cardColumns,
                        onOpenAlbum = onOpenAlbum,
                        onOpenPlaylist = onOpenPlaylist,
                    )
                }
            }

            if (tabPlan.showTopVideos && chartVideos.isNotEmpty()) {
                item(key = "chart_videos_header") {
                    DiscoverSectionHeaderRow(
                        title = "TOP MUSIC VIDEOS",
                        trailingLabel = "${chartVideos.size} VIDEOS",
                    )
                }

                items(
                    count = chartVideos.size,
                    key = { idx -> "video_${chartVideos[idx].archiveId}" },
                ) { index ->
                    val video = chartVideos[index]
                    DiscoverTrackFeedRow(
                        track = video,
                        isActive = activeTrackArchiveId != null && video.archiveId == activeTrackArchiveId,
                        popularityFraction = ((chartVideos.size - index).toFloat() / chartVideos.size.coerceAtLeast(1)).coerceIn(0.25f, 0.92f),
                        rankBadge = "VID",
                        onClick = { onPlayTracks(chartVideos, index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverSectionHeaderRow(
    title: String,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (onTrailingClick != null) FontWeight.Bold else FontWeight.Normal,
                fontSize = 9.sp,
                color = if (onTrailingClick != null) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                modifier = if (onTrailingClick != null) {
                    Modifier
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun DiscoverMediaCardRow(
    pair: List<DiscoverMediaCardModel>,
    columns: Int = 2,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pair.forEach { card ->
            DiscoverMediaCard(
                card = card,
                onClick = {
                    when {
                        card.sourceAlbum != null -> onOpenAlbum(card.sourceAlbum)
                        card.sourcePlaylist != null -> onOpenPlaylist(card.sourcePlaylist)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
        repeat((columns - pair.size).coerceAtLeast(0)) {
            Box(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DiscoverStatusCard(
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
private fun DiscoverHeaderBlock(
    selectedSubTab: DiscoverSubTab,
    playedCount: Int,
    totalCount: Int,
    likedCount: Int,
    onSelectSubTab: (DiscoverSubTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.NavStripFill)
            .border(width = 1.dp, color = WatchDogsTokens.BorderStroke)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = WatchDogsTokens.HudWhite)) { append("DISC") }
                        withStyle(SpanStyle(color = WatchDogsTokens.CtOsCyan)) { append("◎") }
                        withStyle(SpanStyle(color = WatchDogsTokens.HudWhite)) { append("VER") }
                    },
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                )
                Text(
                    text = "AUDIO FEED",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DiscoverStatPill(text = "$playedCount/$totalCount")
                DiscoverStatPill(text = "★ $likedCount")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DiscoverSubTab.entries.forEach { tab ->
                val isSelected = tab == selectedSubTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 36.dp)
                        .background(if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.HudWhite)
                        .clickable { onSelectSubTab(tab) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.label.uppercase(),
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.DarkInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverStatPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.HudWhite.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = WatchDogsTokens.HudWhite,
        )
    }
}

@Composable
private fun DiscoverBentoLauncherSection(
    onPlaySpeedDial: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenMoods: () -> Unit,
    onOpenNewReleases: () -> Unit,
    onOpenTogether: () -> Unit,
    onOpenRecognize: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "QUICK ACCESS",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
        )

        // Row 1: Speed Dial (2 cols) + Charts (1 col) + Moods (1 col)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
                    .defaultMinSize(minHeight = 72.dp)
                    .background(WatchDogsTokens.PanelFill.copy(alpha = 0.95f))
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .clickable(onClick = onPlaySpeedDial)
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = DiscoverBentoModule.SPEED_DIAL.tag,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = DiscoverBentoModule.SPEED_DIAL.title,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.HudWhite,
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(WatchDogsTokens.CtOsCyan),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "▶",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = WatchDogsTokens.DarkInk,
                        )
                    }
                }
            }

            DiscoverSquareBentoTile(
                tag = DiscoverBentoModule.CHARTS.tag,
                title = DiscoverBentoModule.CHARTS.title,
                borderColor = WatchDogsTokens.CtOsCyan.copy(alpha = 0.6f),
                titleColor = WatchDogsTokens.HudWhite,
                onClick = onOpenCharts,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )

            DiscoverSquareBentoTile(
                tag = DiscoverBentoModule.MOODS.tag,
                title = DiscoverBentoModule.MOODS.title,
                borderColor = WatchDogsTokens.CtOsCyan.copy(alpha = 0.6f),
                titleColor = WatchDogsTokens.HudWhite,
                onClick = onOpenMoods,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Row 2: New Releases (2 cols) + Together (1 col) + Recognize (1 col)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
                    .defaultMinSize(minHeight = 56.dp)
                    .background(WatchDogsTokens.GridLine)
                    .border(1.dp, WatchDogsTokens.BorderSubtle)
                    .clickable(onClick = onOpenNewReleases)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = DiscoverBentoModule.NEW_RELEASES.tag,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                    Text(
                        text = DiscoverBentoModule.NEW_RELEASES.title,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.HudWhite,
                    )
                }
                Text(
                    text = "♫",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = WatchDogsTokens.HudWhite,
                )
            }

            DiscoverSquareBentoTile(
                tag = DiscoverBentoModule.TOGETHER.tag,
                title = DiscoverBentoModule.TOGETHER.title,
                borderColor = WatchDogsTokens.CtOsCyan.copy(alpha = 0.4f),
                titleColor = WatchDogsTokens.HudWhite,
                onClick = onOpenTogether,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )

            DiscoverSquareBentoTile(
                tag = DiscoverBentoModule.RECOGNIZE.tag,
                title = DiscoverBentoModule.RECOGNIZE.title,
                borderColor = WatchDogsTokens.CtOsCyan,
                titleColor = WatchDogsTokens.DedSecMint,
                backgroundColor = WatchDogsTokens.PanelFill,
                onClick = onOpenRecognize,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun DiscoverSquareBentoTile(
    tag: String,
    title: String,
    borderColor: androidx.compose.ui.graphics.Color,
    titleColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: androidx.compose.ui.graphics.Color = WatchDogsTokens.PanelElevatedFill,
) {
    Column(
        modifier = modifier
            .background(backgroundColor)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = tag,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            color = WatchDogsTokens.CtOsCyan,
            maxLines = 1,
        )
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            color = titleColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DiscoverMediaCard(
    card: DiscoverMediaCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (card.isHighlighted) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
    val borderColor = if (card.isHighlighted) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke
    val titleColor = if (card.isHighlighted) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite

    val artModel: Any? = resolveAlbumArtworkModel(
        thumbnailUrl = card.thumbnailUrl,
        fallbackAlbumId = card.fallbackAlbumId,
        targetDimPx = 544,
    )

    Column(
        modifier = modifier
            .background(containerColor)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick),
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
            if (artModel != null) {
                HighResArtworkImage(
                    model = artModel,
                    contentDescription = card.title,
                    targetDimPx = 544,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(WatchDogsTokens.SignalOrange)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = card.metricBadge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .background(
                            if (card.kindBadge == "PODCAST") WatchDogsTokens.CtOsCyan else WatchDogsTokens.DedSecMint,
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = card.kindBadge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.DarkInk,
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
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(6.dp),
        )
    }
}

@Composable
private fun DiscoverTrackFeedRow(
    track: TrackEntity,
    isActive: Boolean,
    popularityFraction: Float,
    onClick: () -> Unit,
    rankBadge: String? = null,
) {
    val bgColor = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
    val borderColor = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke
    val titleColor = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
    val subtitleColor = if (isActive) WatchDogsTokens.MutedLightText else WatchDogsTokens.OnSurfaceMuted
    val trackBg = if (isActive) androidx.compose.ui.graphics.Color(0xFFD0D7E2) else WatchDogsTokens.GridLine

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(bgColor)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .width(112.dp)
                .fillMaxHeight()
                .background(WatchDogsTokens.GridLine),
            contentAlignment = Alignment.Center,
        ) {
            TrackCoverImage(
                track = track,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
            )
            if (!rankBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(WatchDogsTokens.DarkInk.copy(alpha = 0.88f))
                        .border(1.dp, WatchDogsTokens.CtOsCyan)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = rankBadge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "★ ${track.title}",
                    fontFamily = InterFontFamily,
                    fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                    fontSize = 12.sp,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artist} • ${track.album}".trim(' ', '•'),
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(trackBg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(popularityFraction)
                        .fillMaxHeight()
                        .background(WatchDogsTokens.CtOsCyan),
                )
            }
        }
    }
}
