package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.ContentUris
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
) {
    var selectedSubTab by rememberSaveable { mutableStateOf(DiscoverSubTab.QUICK_PICKS) }

    val playedCount = remember(allSongs) { allSongs.count { it.playCount > 0 } }
    val likedCount = remember(allSongs) { allSongs.count { it.isFavorite } }
    val totalFeedCount = remember(ytFeedTracks, allSongs) { (ytFeedTracks.size + allSongs.size).coerceAtLeast(1) }

    val mediaCards = remember(ytFeedPlaylists, ytFeedAlbums, playlists, albums, activeTrackArchiveId) {
        buildDiscoverMediaCards(
            ytPlaylists = ytFeedPlaylists,
            ytAlbums = ytFeedAlbums,
            localPlaylists = playlists,
            localAlbums = albums,
            activeId = null,
        ).take(8)
    }
    val cardRows = remember(mediaCards) { mediaCards.chunked(2) }
    val feedTracks = remember(selectedSubTab, ytFeedTracks, allSongs) {
        selectDiscoverFeedTracks(selectedSubTab, ytFeedTracks, allSongs).take(24)
    }

    Column(modifier = modifier.fillMaxSize()) {
        DiscoverHeaderBlock(
            selectedSubTab = selectedSubTab,
            playedCount = playedCount,
            totalCount = totalFeedCount,
            likedCount = likedCount,
            onSelectSubTab = { selectedSubTab = it },
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("discover_feed_list"),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "quick_access_bento") {
                DiscoverBentoLauncherSection(
                    onPlaySpeedDial = {
                        val pool = feedTracks.ifEmpty { allSongs }
                        if (pool.isNotEmpty()) onPlayTracks(pool, 0)
                    },
                    onOpenCharts = { selectedSubTab = DiscoverSubTab.CHARTS },
                    onOpenMoods = onOpenMoods,
                    onOpenNewReleases = { selectedSubTab = DiscoverSubTab.FOR_YOU },
                    onOpenTogether = onOpenTogether,
                    onOpenRecognize = onOpenRecognize,
                )
            }

            if (cardRows.isNotEmpty()) {
                item(key = "mixes_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "KEEP LISTENING & MIXES",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                        Text(
                            text = "MIXES & ALBUMS",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                        )
                    }
                }

                items(cardRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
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
                        if (pair.size == 1) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (feedTracks.isNotEmpty()) {
                item(key = "track_feed_header") {
                    Text(
                        text = when (selectedSubTab) {
                            DiscoverSubTab.QUICK_PICKS -> "QUICK PICKS RADIO FEED"
                            DiscoverSubTab.FOR_YOU -> "FOR YOU MIXES"
                            DiscoverSubTab.CHARTS -> "TOP CHARTS"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }

                items(feedTracks.size, key = { idx -> feedTracks[idx].archiveId }) { index ->
                    val track = feedTracks[index]
                    DiscoverTrackFeedRow(
                        track = track,
                        isActive = (activeTrackArchiveId != null && track.archiveId == activeTrackArchiveId) ||
                            (activeTrackArchiveId == null && index == 0),
                        popularityFraction = ((feedTracks.size - index).toFloat() / feedTracks.size.coerceAtLeast(1)).coerceIn(0.25f, 0.92f),
                        onClick = { onPlayTracks(feedTracks, index) },
                    )
                }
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
                .height(72.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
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
                .height(54.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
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
