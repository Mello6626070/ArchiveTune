package moe.rukamori.archivetune.watchdogs.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.ArtistParser
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.FolderSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.PodcastSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration
import moe.rukamori.archivetune.watchdogs.ui.components.resolveAlbumArtworkModel
import java.util.Locale

sealed interface DetailTarget {
    data class Album(val summary: AlbumSummary) : DetailTarget
    data class Artist(val summary: ArtistSummary) : DetailTarget
    data class Playlist(val summary: PlaylistSummary) : DetailTarget
    data class Folder(val summary: FolderSummary) : DetailTarget
    data class Podcast(val summary: PodcastSummary) : DetailTarget
}

data class DetailScreenState(
    val target: DetailTarget? = null,
    val title: String = "",
    val subtitle: String = "",
    val kindLabel: String = "",
    val artworkUrl: String? = null,
    val fallbackAlbumId: Long? = null,
    val metaLeftLabel: String = "",
    val tracks: List<TrackEntity> = emptyList(),
    val artistAlbums: List<AlbumSummary> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class DetailBentoSummary(
    val countBadgeText: String,
    val bannerTitle: String,
    val bannerTypeLabel: String,
    val bannerMetaLine: String,
    val savedStatusLabel: String,
    val primaryBarLabel: String,
    val totalDurationLabel: String,
    val box1Label: String,
    val box1Value: String,
    val box2Label: String,
    val box2Value: String,
    val box3Label: String,
    val box3Value: String,
    val isAllOffline: Boolean,
)

fun buildDetailBentoSummary(
    state: DetailScreenState,
    downloadedArchiveIds: Set<String>,
): DetailBentoSummary {
    val trackCount = state.tracks.size
    val totalDurationMs = state.tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    val totalDurationLabel = if (totalDurationMs > 0L) formatDuration(totalDurationMs) else "--:--"
    val allOffline = state.tracks.isNotEmpty() && state.tracks.all {
        it.isLocal || it.archiveId in downloadedArchiveIds
    }
    val savedStatusLabel = when {
        allOffline -> "✓ SAVED"
        state.target is DetailTarget.Playlist && state.target.summary.isLocal -> "M3U8"
        else -> "STREAM"
    }

    val bannerTypeLabel = when (state.target) {
        is DetailTarget.Album -> "Album Details"
        is DetailTarget.Artist -> "Artist Overview"
        is DetailTarget.Playlist -> "Playlist Details"
        is DetailTarget.Folder -> "Local Folder"
        is DetailTarget.Podcast -> "Podcast Show"
        null -> "Details"
    }

    val primaryBarLabel = when (state.target) {
        is DetailTarget.Album -> "➜ Play All / Start Album Radio"
        is DetailTarget.Artist -> "➜ Play All / Artist Radio"
        is DetailTarget.Playlist -> "➜ Play All / Start Mix"
        is DetailTarget.Folder -> "➜ Play All / Folder Mix"
        is DetailTarget.Podcast -> "➜ Play All / Episodes"
        null -> "➜ Play All"
    }

    val (box1Label, box1Value) = when (val t = state.target) {
        is DetailTarget.Album -> "Artist" to t.summary.artist.ifBlank { "Artist" }
        is DetailTarget.Artist -> "Albums" to "${state.artistAlbums.size} Albums"
        is DetailTarget.Playlist -> if (t.summary.isLocal) "Export" to "M3U8" else "Creator" to "YouTube"
        is DetailTarget.Folder -> "Source" to "Rescan"
        is DetailTarget.Podcast -> "Host" to t.summary.author.ifBlank { "Podcast" }
        null -> "Artist" to "--"
    }

    val metaLeft = state.metaLeftLabel.ifBlank {
        when (val t = state.target) {
            is DetailTarget.Album -> t.summary.year?.toString() ?: "ALBUM"
            is DetailTarget.Artist -> t.summary.subscriberCountText ?: "ARTIST"
            is DetailTarget.Playlist -> if (t.summary.isLocal) "LOCAL" else "YT PLAYLIST"
            is DetailTarget.Folder -> "FILE SYSTEM"
            is DetailTarget.Podcast -> "PODCAST"
            null -> ""
        }
    }

    val bannerTitle = when (val t = state.target) {
        is DetailTarget.Album ->
            if (t.summary.artist.isNotBlank()) "${t.summary.album} • ${t.summary.artist}" else t.summary.album
        else -> state.title
    }

    return DetailBentoSummary(
        countBadgeText = "$trackCount TRK",
        bannerTitle = bannerTitle,
        bannerTypeLabel = bannerTypeLabel,
        bannerMetaLine = if (totalDurationMs > 0L) "$metaLeft • $totalDurationLabel" else metaLeft,
        savedStatusLabel = savedStatusLabel,
        primaryBarLabel = primaryBarLabel,
        totalDurationLabel = totalDurationLabel,
        box1Label = box1Label,
        box1Value = box1Value,
        box2Label = "Shuffle",
        box2Value = "Randomize",
        box3Label = "Download",
        box3Value = if (allOffline) "Offline ✓" else "Save Offline",
        isAllOffline = allOffline,
    )
}

@Composable
fun DetailScreen(
    state: DetailScreenState,
    downloadedArchiveIds: Set<String>,
    activeTrackArchiveId: String?,
    breadcrumbBackLabel: String = "< LIBRARY",
    onBack: () -> Unit,
    onPlayAll: (List<TrackEntity>) -> Unit,
    onPlayTrackAt: (List<TrackEntity>, Int) -> Unit,
    onShuffleTracks: (List<TrackEntity>) -> Unit,
    onOpenArtistName: (String) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onDownloadAll: (List<TrackEntity>) -> Unit,
    onRemoveDownloads: (List<TrackEntity>) -> Unit,
    onExportPlaylistM3u: ((PlaylistSummary) -> Unit)? = null,
    onDeletePlaylist: ((PlaylistSummary) -> Unit)? = null,
    onRescanFolder: (() -> Unit)? = null,
    onToggleFavorite: (TrackEntity) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = state.target ?: return
    val bento = remember(state, downloadedArchiveIds) {
        buildDetailBentoSummary(state, downloadedArchiveIds)
    }
    var showAlbumsSection by rememberSaveable(target) { mutableStateOf(false) }

    val viewBreadcrumbLabel = when (target) {
        is DetailTarget.Album -> "Album View"
        is DetailTarget.Artist -> "Artist View"
        is DetailTarget.Playlist -> "Playlist View"
        is DetailTarget.Folder -> "Folder View"
        is DetailTarget.Podcast -> "Podcast View"
    }

    val emblemIcon: ImageVector = when (target) {
        is DetailTarget.Album -> if (bento.isAllOffline) Icons.Default.Check else Icons.Default.Album
        is DetailTarget.Artist -> Icons.Default.Person
        is DetailTarget.Playlist -> Icons.Default.QueueMusic
        is DetailTarget.Folder -> Icons.Default.Folder
        is DetailTarget.Podcast -> Icons.Default.Podcasts
    }

    val artworkModel = resolveAlbumArtworkModel(
        thumbnailUrl = state.artworkUrl,
        fallbackAlbumId = state.fallbackAlbumId,
        targetDimPx = 1024,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("detail_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        // Breadcrumb top bar
        item(key = "detail_breadcrumb") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = 0.dp, color = Color.Transparent)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 72.dp, minHeight = 44.dp)
                        .testTag("detail_back_button")
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = breadcrumbBackLabel,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = viewBreadcrumbLabel,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                    Text(
                        text = if (showAlbumsSection && target is DetailTarget.Artist) "Albums" else "Tracks",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                    if (target is DetailTarget.Playlist && target.summary.isLocal && onDeletePlaylist != null) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                .clickable { onDeletePlaylist(target.summary) },
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete playlist",
                                tint = WatchDogsTokens.SignalOrange,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(WatchDogsTokens.BorderStroke),
            )
        }

        // Left 64.dp Emblem/Count Column + Wide Artwork Summary Banner
        item(key = "detail_hero") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .fillMaxHeight()
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .testTag("detail_count_column"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(WatchDogsTokens.TelemetryFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .border(2.dp, WatchDogsTokens.CtOsCyan, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = emblemIcon,
                                contentDescription = null,
                                tint = WatchDogsTokens.CtOsCyan,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(WatchDogsTokens.BorderStroke),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = bento.countBadgeText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .testTag("detail_banner"),
                ) {
                    if (artworkModel != null) {
                        HighResArtworkImage(
                            model = artworkModel,
                            contentDescription = bento.bannerTitle,
                            targetDimPx = 1024,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        WatchDogsTokens.SlateCanvas.copy(alpha = 0.90f),
                                        WatchDogsTokens.BorderStroke.copy(alpha = 0.72f),
                                        WatchDogsTokens.PanelFill.copy(alpha = 0.88f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = bento.bannerTypeLabel,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = WatchDogsTokens.OnSurfaceMuted,
                            )
                            Text(
                                text = bento.bannerTitle,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                lineHeight = 17.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = bento.bannerMetaLine,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = WatchDogsTokens.CtOsCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = bento.savedStatusLabel,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (bento.isAllOffline) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan,
                            )
                        }
                    }
                }
            }
        }

        // Glowing Cyan Full-Width Primary Bar
        item(key = "detail_play_all_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(WatchDogsTokens.CtOsCyanDark, WatchDogsTokens.CtOsCyan, Color(0xFF7CEEFF)),
                        ),
                    )
                    .border(1.dp, Color(0xFF7CEEFF))
                    .testTag("detail_play_all_bar")
                    .clickable(enabled = state.tracks.isNotEmpty()) { onPlayAll(state.tracks) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = bento.primaryBarLabel,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bento.totalDurationLabel,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.DarkInk,
                )
            }
        }

        // 3-Column Bento Action Boxes
        item(key = "detail_bento_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_bento_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DetailBentoBox(
                    topLabel = bento.box1Label,
                    valueLabel = bento.box1Value,
                    valueColor = WatchDogsTokens.CtOsCyan,
                    onClick = {
                        when (target) {
                            is DetailTarget.Album -> {
                                val primary = ArtistParser.parse(target.summary.artist).firstOrNull()
                                    ?: target.summary.artist
                                if (primary.isNotBlank()) onOpenArtistName(primary)
                            }
                            is DetailTarget.Artist -> {
                                if (state.artistAlbums.isNotEmpty()) {
                                    showAlbumsSection = !showAlbumsSection
                                }
                            }
                            is DetailTarget.Playlist -> {
                                if (target.summary.isLocal) {
                                    onExportPlaylistM3u?.invoke(target.summary)
                                }
                            }
                            is DetailTarget.Folder -> onRescanFolder?.invoke()
                            is DetailTarget.Podcast -> {
                                if (target.summary.author.isNotBlank()) onOpenArtistName(target.summary.author)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                DetailBentoBox(
                    topLabel = bento.box2Label,
                    valueLabel = bento.box2Value,
                    valueColor = WatchDogsTokens.HudWhite,
                    onClick = { if (state.tracks.isNotEmpty()) onShuffleTracks(state.tracks) },
                    modifier = Modifier.weight(1f),
                )
                DetailBentoBox(
                    topLabel = bento.box3Label,
                    valueLabel = bento.box3Value,
                    valueColor = if (bento.isAllOffline) WatchDogsTokens.DedSecMint else WatchDogsTokens.HudWhite,
                    onClick = {
                        if (state.tracks.isNotEmpty()) {
                            if (bento.isAllOffline) {
                                onRemoveDownloads(state.tracks)
                            } else {
                                onDownloadAll(state.tracks)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (state.isLoading && state.tracks.isEmpty()) {
            item(key = "detail_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "LOADING TRACKS...",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        } else if (state.errorMessage != null && state.tracks.isEmpty()) {
            item(key = "detail_error") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.SignalOrange)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.errorMessage,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.SignalOrange,
                    )
                }
            }
        } else if (showAlbumsSection && target is DetailTarget.Artist && state.artistAlbums.isNotEmpty()) {
            item(key = "artist_albums_header") {
                Text(
                    text = "DISCOGRAPHY • ${state.artistAlbums.size} ALBUMS",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.CtOsCyan,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            val rows = state.artistAlbums.chunked(2)
            itemsIndexed(rows, key = { idx, row -> "alb_row_${idx}_${row.firstOrNull()?.archiveId}" }) { _, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { album ->
                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(WatchDogsTokens.PanelFill)
                                    .border(1.dp, WatchDogsTokens.BorderStroke)
                                    .clickable { onOpenAlbum(album) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .background(WatchDogsTokens.GridLine),
                                ) {
                                    val albModel = resolveAlbumArtworkModel(album.thumbnailUrl, album.albumId, 544)
                                    if (albModel != null) {
                                        HighResArtworkImage(
                                            model = albModel,
                                            contentDescription = album.album,
                                            targetDimPx = 544,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                Text(
                                    text = album.album,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = WatchDogsTokens.HudWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(6.dp),
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else if (state.tracks.isEmpty()) {
            item(key = "detail_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "NO TRACKS AVAILABLE",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                }
            }
        } else {
            itemsIndexed(state.tracks, key = { idx, t -> "${idx}_${t.archiveId}" }) { index, track ->
                val isActive = activeTrackArchiveId != null && track.archiveId == activeTrackArchiveId
                val numText = String.format(Locale.US, "%02d", index + 1)
                val durText = if (track.durationMs > 0L) formatDuration(track.durationMs) else "--:--"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(
                            width = 1.dp,
                            color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                        )
                        .clickable { onPlayTrackAt(state.tracks, index) }
                        .padding(start = 10.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$numText ${track.title}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
                        color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = durText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.OnSurfaceMuted,
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onToggleFavorite(track) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (track.isFavorite) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onOpenTrackMenu(track) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Track options",
                            tint = WatchDogsTokens.OnSurfaceMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailBentoBox(
    topLabel: String,
    valueLabel: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(64.dp)
            .background(WatchDogsTokens.PanelFill.copy(alpha = 0.92f))
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = topLabel,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
            maxLines = 1,
        )
        Text(
            text = valueLabel,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
