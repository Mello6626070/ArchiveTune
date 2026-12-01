package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity

private val MutedSlateLabel = Color(0xFF9AB0C8)
private val TabInactiveFill = Color(0xFF1E2636)

@Composable
fun PlaylistsPanel(
    playlists: List<PlaylistSummary>,
    selectedPlaylist: PlaylistSummary?,
    selectedPlaylistTracks: List<TrackEntity>,
    activeTrackArchiveId: String?,
    onCreatePlaylist: (String) -> Unit,
    onImportM3u: () -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onClosePlaylist: () -> Unit,
    onExportM3u: (PlaylistSummary) -> Unit,
    onDeletePlaylist: (PlaylistSummary) -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onOpenTrackMenu: ((TrackEntity) -> Unit)? = null,
    bottomFirst: Boolean = false,
    isCreatingPlaylist: Boolean = false,
    onCreatingPlaylistChange: (Boolean) -> Unit = {},
    onShuffleTracks: (List<TrackEntity>) -> Unit = {},
) {
    var draftName by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectedPlaylist != null) {
            if (!bottomFirst) {
                SelectedPlaylistHeader(
                    playlist = selectedPlaylist,
                    canShuffle = selectedPlaylistTracks.isNotEmpty(),
                    onClosePlaylist = onClosePlaylist,
                    onShufflePlaylist = { onShuffleTracks(selectedPlaylistTracks) },
                    onExportM3u = { onExportM3u(selectedPlaylist) },
                    onDeletePlaylist = { onDeletePlaylist(selectedPlaylist) },
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                TrackDenseList(
                    tracks = selectedPlaylistTracks,
                    activeTrackArchiveId = activeTrackArchiveId,
                    emptyLabel = "PLAYLIST HAS NO TRACKS",
                    bottomFirst = bottomFirst,
                    onPlayTracks = onPlayTracks,
                    onToggleFavorite = onToggleFavorite,
                    onOpenTrackMenu = onOpenTrackMenu,
                )
            }
            if (bottomFirst) {
                SelectedPlaylistHeader(
                    playlist = selectedPlaylist,
                    canShuffle = selectedPlaylistTracks.isNotEmpty(),
                    onClosePlaylist = onClosePlaylist,
                    onShufflePlaylist = { onShuffleTracks(selectedPlaylistTracks) },
                    onExportM3u = { onExportM3u(selectedPlaylist) },
                    onDeletePlaylist = { onDeletePlaylist(selectedPlaylist) },
                )
            }
            return
        }

        if (!bottomFirst) {
            PlaylistCreateToolbar(
                draftName = draftName,
                onDraftNameChange = { draftName = it },
                onCreate = {
                    onCreatePlaylist(draftName.ifBlank { "Custom Mix ${playlists.size + 1}" })
                    draftName = ""
                },
                onImportM3u = onImportM3u,
                onCancel = null,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (playlists.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "NO PLAYLISTS // CREATE OR IMPORT M3U8",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MutedSlateLabel,
                    )
                }
            } else {
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isLandscape) 3 else 2),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = if (bottomFirst) {
                        Arrangement.spacedBy(6.dp, Alignment.Bottom)
                    } else {
                        Arrangement.spacedBy(6.dp)
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(playlists, key = { it.archiveId }) { playlist ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(WatchDogsTokens.PanelFill)
                                .border(1.dp, WatchDogsTokens.BorderStroke)
                                .clickable { onOpenPlaylist(playlist) }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "+ ${playlist.trackCount} TRK",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                color = WatchDogsTokens.DedSecMint,
                            )
                            Text(
                                text = playlist.name,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (playlist.isLocal) "M3U8 // LOCAL" else "YTM // SYNC",
                                fontFamily = BarlowCondensedFontFamily,
                                fontSize = 10.sp,
                                color = WatchDogsTokens.CtOsCyan,
                            )
                        }
                    }
                }
            }
        }

        if (bottomFirst) {
            if (isCreatingPlaylist) {
                PlaylistCreateToolbar(
                    draftName = draftName,
                    onDraftNameChange = { draftName = it },
                    onCreate = {
                        onCreatePlaylist(draftName.ifBlank { "Custom Mix ${playlists.size + 1}" })
                        draftName = ""
                        onCreatingPlaylistChange(false)
                    },
                    onImportM3u = null,
                    onCancel = {
                        draftName = ""
                        onCreatingPlaylistChange(false)
                    },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.TelemetryFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .background(WatchDogsTokens.DedSecMint)
                        .clickable { onCreatingPlaylistChange(!isCreatingPlaylist) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+ NEW PLAYLIST",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.DedSecMintDarkText,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .background(TabInactiveFill)
                        .border(1.dp, WatchDogsTokens.CtOsCyan)
                        .clickable(onClick = onImportM3u)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "IMPORT M3U8",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = WatchDogsTokens.HudWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedPlaylistHeader(
    playlist: PlaylistSummary,
    canShuffle: Boolean,
    onClosePlaylist: () -> Unit,
    onShufflePlaylist: () -> Unit,
    onExportM3u: () -> Unit,
    onDeletePlaylist: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .background(WatchDogsTokens.CtOsCyan)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 44.dp)
                .clickable(onClick = onClosePlaylist),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = WatchDogsTokens.DarkInk,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "PLAYLIST // ${playlist.name.uppercase()}",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = WatchDogsTokens.DarkInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = onShufflePlaylist,
                enabled = canShuffle,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle Playlist",
                    tint = if (canShuffle) WatchDogsTokens.DarkInk else WatchDogsTokens.MutedSlateText,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onExportM3u,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FileUpload,
                    contentDescription = "Export M3U8",
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onDeletePlaylist,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Playlist",
                    tint = WatchDogsTokens.SignalOrange,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun PlaylistCreateToolbar(
    draftName: String,
    onDraftNameChange: (String) -> Unit,
    onCreate: () -> Unit,
    onImportM3u: (() -> Unit)?,
    onCancel: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .background(WatchDogsTokens.TelemetryFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            if (draftName.isEmpty()) {
                Text(
                    text = "NEW PLAYLIST NAME...",
                    fontFamily = BarlowCondensedFontFamily,
                    fontSize = 12.sp,
                    color = MutedSlateLabel,
                )
            }
            BasicTextField(
                value = draftName,
                onValueChange = onDraftNameChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = WatchDogsTokens.HudWhite,
                ),
                cursorBrush = SolidColor(WatchDogsTokens.DedSecMint),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .background(WatchDogsTokens.DedSecMint)
                .clickable(onClick = onCreate)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Create",
                tint = WatchDogsTokens.DedSecMintDarkText,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (onCancel != null) "CREATE" else "NEW",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = WatchDogsTokens.DedSecMintDarkText,
            )
        }
        if (onImportM3u != null) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(TabInactiveFill)
                    .border(1.dp, WatchDogsTokens.CtOsCyan)
                    .clickable(onClick = onImportM3u)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = "Import M3U8",
                    tint = WatchDogsTokens.CtOsCyan,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "M3U8",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.HudWhite,
                )
            }
        }
        if (onCancel != null) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel",
                    tint = MutedSlateLabel,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
