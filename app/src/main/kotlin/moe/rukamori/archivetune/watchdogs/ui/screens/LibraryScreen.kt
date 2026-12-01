package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import moe.rukamori.archivetune.watchdogs.data.ArtistImageRepository
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.FolderSummary
import moe.rukamori.archivetune.watchdogs.data.PlaylistSummary
import moe.rukamori.archivetune.watchdogs.data.PodcastSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.resolveAlbumArtworkModel

enum class LibraryFilterChip(val label: String) {
    MIX("Mix"),
    PLAYLISTS("Playlists"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PODCASTS("Podcasts"),
    LOCAL("Local"),
}

enum class LibraryVaultShortcut(val tag: String, val title: String) {
    FAVORITES("LIKED", "Favorites"),
    DOWNLOADS("OFFLINE", "Downloads"),
    PLAY_HISTORY("STATS", "Play History"),
}

enum class LibrarySortOrder(val label: String) {
    DATE_ADDED("DATE ADDED"),
    NAME("NAME"),
    TRACK_COUNT("TRACK COUNT"),
    ;

    fun next(): LibrarySortOrder =
        when (this) {
            DATE_ADDED -> NAME
            NAME -> TRACK_COUNT
            TRACK_COUNT -> DATE_ADDED
        }
}

sealed interface LibraryMediaTarget {
    data class Album(val summary: AlbumSummary) : LibraryMediaTarget
    data class Playlist(val summary: PlaylistSummary) : LibraryMediaTarget
    data class Folder(val summary: FolderSummary) : LibraryMediaTarget
    data class Podcast(val summary: PodcastSummary) : LibraryMediaTarget
}

data class LibraryMediaCardModel(
    val id: String,
    val title: String,
    val leftMetric: String,
    val rightTag: String,
    val thumbnailUrl: String?,
    val fallbackAlbumId: Long? = null,
    val isHighlighted: Boolean = false,
    val rightTagIsCyan: Boolean = false,
    val icon: ImageVector = Icons.Default.Album,
    val target: LibraryMediaTarget,
)

fun buildLibraryMixCards(
    albums: List<AlbumSummary>,
    playlists: List<PlaylistSummary>,
    folders: List<FolderSummary>,
    podcasts: List<PodcastSummary>,
    sortOrder: LibrarySortOrder = LibrarySortOrder.DATE_ADDED,
    activeAlbumId: Long? = null,
): List<LibraryMediaCardModel> {
    val raw = buildList {
        albums.forEach { alb ->
            val metric = if (alb.trackCount > 0) "${alb.trackCount} tracks" else "Album"
            add(
                LibraryMediaCardModel(
                    id = "alb_${alb.archiveId}",
                    title = alb.album,
                    leftMetric = metric,
                    rightTag = "OPEN >",
                    thumbnailUrl = alb.thumbnailUrl,
                    fallbackAlbumId = alb.albumId,
                    rightTagIsCyan = true,
                    icon = Icons.Default.Album,
                    target = LibraryMediaTarget.Album(alb),
                ),
            )
        }
        playlists.forEach { pl ->
            val metric = if (pl.isLocal) "M3U8" else "${pl.trackCount.coerceAtLeast(1)} tracks"
            val tag = if (pl.isLocal) "LOCAL" else "SYNCED"
            add(
                LibraryMediaCardModel(
                    id = "pl_${pl.archiveId}",
                    title = pl.name,
                    leftMetric = metric,
                    rightTag = tag,
                    thumbnailUrl = pl.thumbnailUrl,
                    rightTagIsCyan = false,
                    icon = Icons.Default.MusicNote,
                    target = LibraryMediaTarget.Playlist(pl),
                ),
            )
        }
        folders.forEach { folder ->
            add(
                LibraryMediaCardModel(
                    id = "fld_${folder.folderPath}",
                    title = folder.folderName,
                    leftMetric = "${folder.trackCount} trk",
                    rightTag = "LOCAL",
                    thumbnailUrl = null,
                    rightTagIsCyan = false,
                    icon = Icons.Default.Folder,
                    target = LibraryMediaTarget.Folder(folder),
                ),
            )
        }
        podcasts.forEach { pod ->
            add(
                LibraryMediaCardModel(
                    id = "pod_${pod.browseId}",
                    title = pod.title,
                    leftMetric = pod.author,
                    rightTag = "PODCAST",
                    thumbnailUrl = pod.thumbnailUrl,
                    rightTagIsCyan = true,
                    icon = Icons.Default.Podcasts,
                    target = LibraryMediaTarget.Podcast(pod),
                ),
            )
        }
    }.distinctBy { it.id }

    val sorted = when (sortOrder) {
        LibrarySortOrder.DATE_ADDED -> raw
        LibrarySortOrder.NAME -> raw.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        LibrarySortOrder.TRACK_COUNT -> raw.sortedByDescending {
            when (val t = it.target) {
                is LibraryMediaTarget.Album -> t.summary.trackCount
                is LibraryMediaTarget.Playlist -> t.summary.trackCount
                is LibraryMediaTarget.Folder -> t.summary.trackCount
                is LibraryMediaTarget.Podcast -> 0
            }
        }
    }

    return sorted.mapIndexed { idx, card ->
        val highlighted = if (activeAlbumId != null && card.target is LibraryMediaTarget.Album) {
            card.target.summary.albumId == activeAlbumId
        } else {
            idx == 0
        }
        card.copy(isHighlighted = highlighted)
    }
}

fun sortLibraryTracks(
    tracks: List<TrackEntity>,
    sortOrder: LibrarySortOrder,
): List<TrackEntity> =
    when (sortOrder) {
        LibrarySortOrder.DATE_ADDED -> tracks.sortedByDescending { it.dateAddedSec }
        LibrarySortOrder.NAME -> tracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        LibrarySortOrder.TRACK_COUNT -> tracks.sortedByDescending { it.playCount }
    }

@Composable
fun LibraryScreen(
    selectedFilter: LibraryFilterChip,
    selectedVault: LibraryVaultShortcut?,
    allSongs: List<TrackEntity>,
    likedSongs: List<TrackEntity>,
    downloadedSongs: List<TrackEntity>,
    playHistorySongs: List<TrackEntity>,
    albums: List<AlbumSummary>,
    artists: List<ArtistSummary>,
    folders: List<FolderSummary>,
    playlists: List<PlaylistSummary>,
    podcasts: List<PodcastSummary>,
    activeTrackArchiveId: String?,
    isScanning: Boolean,
    isCreatingPlaylist: Boolean,
    onSelectFilter: (LibraryFilterChip) -> Unit,
    onSelectVault: (LibraryVaultShortcut?) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onOpenPodcast: (PodcastSummary) -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onShuffleTracks: (List<TrackEntity>) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onCreatingPlaylistChange: (Boolean) -> Unit,
    onImportM3u: () -> Unit,
    onRescanLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    artistImageRepo: ArtistImageRepository? = null,
) {
    val context = LocalContext.current
    val resolvedArtistImageRepo = artistImageRepo ?: remember(context) { ArtistImageRepository(context) }

    var sortOrder by rememberSaveable { mutableStateOf(LibrarySortOrder.DATE_ADDED) }
    var isGridMode by rememberSaveable { mutableStateOf(true) }
    var draftPlaylistName by rememberSaveable { mutableStateOf("") }

    val activeAlbumId = remember(activeTrackArchiveId, allSongs) {
        allSongs.firstOrNull { it.archiveId == activeTrackArchiveId }?.albumId
    }

    val sortedSongs = remember(allSongs, sortOrder) {
        sortLibraryTracks(allSongs, sortOrder)
    }

    val sortedMixCards = remember(albums, playlists, folders, podcasts, sortOrder, activeAlbumId) {
        buildLibraryMixCards(
            albums = albums,
            playlists = playlists,
            folders = folders,
            podcasts = podcasts,
            sortOrder = sortOrder,
            activeAlbumId = activeAlbumId,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Single-line horizontally scrollable filter chip row (no scrollbar track)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("library_filter_chips"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LibraryFilterChip.entries.forEach { chip ->
                val isSelected = selectedVault == null && chip == selectedFilter
                val bgColor = if (isSelected) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
                val borderColor = if (isSelected) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke
                val textColor = when {
                    isSelected -> WatchDogsTokens.DarkInk
                    chip == LibraryFilterChip.PODCASTS -> WatchDogsTokens.SignalOrange
                    chip == LibraryFilterChip.LOCAL -> WatchDogsTokens.DedSecMint
                    else -> WatchDogsTokens.HudWhite
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                        .background(bgColor)
                        .border(1.dp, borderColor)
                        .testTag("library_chip_${chip.name}")
                        .clickable {
                            onSelectVault(null)
                            onSelectFilter(chip)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = chip.label,
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                        fontSize = 11.sp,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }

        // 3-Column Vault Shortcuts row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_vault_shortcuts"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VaultShortcutTile(
                tag = LibraryVaultShortcut.FAVORITES.tag,
                title = LibraryVaultShortcut.FAVORITES.title,
                countText = "${likedSongs.size} SONGS",
                accentColor = WatchDogsTokens.CtOsCyan,
                isSelected = selectedVault == LibraryVaultShortcut.FAVORITES,
                onClick = {
                    val next = if (selectedVault == LibraryVaultShortcut.FAVORITES) null else LibraryVaultShortcut.FAVORITES
                    onSelectVault(next)
                },
                modifier = Modifier.weight(1f),
            )
            VaultShortcutTile(
                tag = LibraryVaultShortcut.DOWNLOADS.tag,
                title = LibraryVaultShortcut.DOWNLOADS.title,
                countText = "${downloadedSongs.size} SAVED",
                accentColor = WatchDogsTokens.DedSecMint,
                isSelected = selectedVault == LibraryVaultShortcut.DOWNLOADS,
                onClick = {
                    val next = if (selectedVault == LibraryVaultShortcut.DOWNLOADS) null else LibraryVaultShortcut.DOWNLOADS
                    onSelectVault(next)
                },
                modifier = Modifier.weight(1f),
            )
            VaultShortcutTile(
                tag = LibraryVaultShortcut.PLAY_HISTORY.tag,
                title = LibraryVaultShortcut.PLAY_HISTORY.title,
                countText = if (playHistorySongs.isNotEmpty()) "${playHistorySongs.size} RECENT" else "RECENT",
                accentColor = if (selectedVault == LibraryVaultShortcut.PLAY_HISTORY) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                tagColor = WatchDogsTokens.CtOsCyan,
                isSelected = selectedVault == LibraryVaultShortcut.PLAY_HISTORY,
                onClick = {
                    val next = if (selectedVault == LibraryVaultShortcut.PLAY_HISTORY) null else LibraryVaultShortcut.PLAY_HISTORY
                    onSelectVault(next)
                },
                modifier = Modifier.weight(1f),
            )
        }

        // Sort & Action Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 36.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SORT: ${sortOrder.label} v",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                modifier = Modifier
                    .clickable { sortOrder = sortOrder.next() }
                    .padding(vertical = 4.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isGridMode) "GRID" else "LIST",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.CtOsCyan,
                    modifier = Modifier
                        .clickable { isGridMode = !isGridMode }
                        .padding(vertical = 4.dp),
                )
                Text(
                    text = "|",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.BorderStroke,
                )
                Text(
                    text = "+ PLAYLIST",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.CtOsCyan,
                    modifier = Modifier
                        .clickable {
                            onSelectVault(null)
                            onSelectFilter(LibraryFilterChip.PLAYLISTS)
                            onCreatingPlaylistChange(true)
                        }
                        .padding(vertical = 4.dp),
                )
                Text(
                    text = "|",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.BorderStroke,
                )
                Text(
                    text = if (isScanning) "SCAN..." else "SCAN",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (isScanning) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan,
                    modifier = Modifier
                        .clickable(enabled = !isScanning, onClick = onRescanLibrary)
                        .padding(vertical = 4.dp),
                )
            }
        }

        if (isCreatingPlaylist) {
            PlaylistCreateToolbar(
                draftName = draftPlaylistName,
                onDraftNameChange = { draftPlaylistName = it },
                onCreate = {
                    onCreatePlaylist(draftPlaylistName.ifBlank { "Custom Mix ${playlists.size + 1}" })
                    draftPlaylistName = ""
                    onCreatingPlaylistChange(false)
                },
                onImportM3u = {
                    onImportM3u()
                    onCreatingPlaylistChange(false)
                },
                onCancel = { onCreatingPlaylistChange(false) },
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("library_content_area"),
        ) {
            if (selectedVault != null) {
                val vaultTracks = when (selectedVault) {
                    LibraryVaultShortcut.FAVORITES -> sortLibraryTracks(likedSongs, sortOrder)
                    LibraryVaultShortcut.DOWNLOADS -> sortLibraryTracks(downloadedSongs, sortOrder)
                    LibraryVaultShortcut.PLAY_HISTORY -> playHistorySongs
                }
                val emptyText = when (selectedVault) {
                    LibraryVaultShortcut.FAVORITES -> "NO FAVORITE TRACKS"
                    LibraryVaultShortcut.DOWNLOADS -> "NO OFFLINE DOWNLOADS"
                    LibraryVaultShortcut.PLAY_HISTORY -> "NO RECENT PLAYBACK"
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                            .background(WatchDogsTokens.CtOsCyan)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clickable { onSelectVault(null) },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = WatchDogsTokens.DarkInk,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${selectedVault.title.uppercase()} • ${vaultTracks.size}",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = WatchDogsTokens.DarkInk,
                            )
                        }
                        if (vaultTracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                    .clickable { onShuffleTracks(vaultTracks) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = WatchDogsTokens.DarkInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        TrackDenseList(
                            tracks = vaultTracks,
                            activeTrackArchiveId = activeTrackArchiveId,
                            emptyLabel = emptyText,
                            onPlayTracks = onPlayTracks,
                            onToggleFavorite = onToggleFavorite,
                            onOpenTrackMenu = onOpenTrackMenu,
                        )
                    }
                }
            } else {
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                val gridColumns = if (isLandscape) 3 else 2
                when (selectedFilter) {
                    LibraryFilterChip.MIX -> {
                        if (!isGridMode && sortedSongs.isNotEmpty()) {
                            TrackDenseList(
                                tracks = sortedSongs,
                                activeTrackArchiveId = activeTrackArchiveId,
                                emptyLabel = "NO INDEXED AUDIO",
                                onPlayTracks = onPlayTracks,
                                onToggleFavorite = onToggleFavorite,
                                onOpenTrackMenu = onOpenTrackMenu,
                            )
                        } else if (sortedMixCards.isEmpty()) {
                            EmptyLibraryBox("NO MIXES OR ALBUMS INDEXED")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(sortedMixCards, key = { it.id }) { card ->
                                    LibraryMediaCard(
                                        card = card,
                                        onClick = {
                                            when (val target = card.target) {
                                                is LibraryMediaTarget.Album -> onOpenAlbum(target.summary)
                                                is LibraryMediaTarget.Playlist -> onOpenPlaylist(target.summary)
                                                is LibraryMediaTarget.Folder -> onOpenFolder(target.summary)
                                                is LibraryMediaTarget.Podcast -> onOpenPodcast(target.summary)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilterChip.PLAYLISTS -> {
                        if (playlists.isEmpty()) {
                            EmptyLibraryBox("NO PLAYLISTS • TAP + PLAYLIST TO CREATE")
                        } else {
                            val playlistCards = playlists.mapIndexed { idx, pl ->
                                LibraryMediaCardModel(
                                    id = "pl_${pl.archiveId}",
                                    title = pl.name,
                                    leftMetric = if (pl.isLocal) "M3U8" else "${pl.trackCount} trk",
                                    rightTag = if (pl.isLocal) "LOCAL" else "SYNCED",
                                    thumbnailUrl = pl.thumbnailUrl,
                                    isHighlighted = idx == 0,
                                    rightTagIsCyan = false,
                                    icon = Icons.Default.MusicNote,
                                    target = LibraryMediaTarget.Playlist(pl),
                                )
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(playlistCards, key = { it.id }) { card ->
                                    LibraryMediaCard(
                                        card = card,
                                        onClick = {
                                            val target = card.target as LibraryMediaTarget.Playlist
                                            onOpenPlaylist(target.summary)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilterChip.SONGS -> {
                        TrackDenseList(
                            tracks = sortedSongs,
                            activeTrackArchiveId = activeTrackArchiveId,
                            emptyLabel = "NO INDEXED TRACKS",
                            onPlayTracks = onPlayTracks,
                            onToggleFavorite = onToggleFavorite,
                            onOpenTrackMenu = onOpenTrackMenu,
                        )
                    }

                    LibraryFilterChip.ALBUMS -> {
                        val sortedAlbums = when (sortOrder) {
                            LibrarySortOrder.DATE_ADDED -> albums
                            LibrarySortOrder.NAME -> albums.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.album })
                            LibrarySortOrder.TRACK_COUNT -> albums.sortedByDescending { it.trackCount }
                        }
                        if (sortedAlbums.isEmpty()) {
                            EmptyLibraryBox("NO ALBUMS INDEXED")
                        } else {
                            val cards = sortedAlbums.map { alb ->
                                LibraryMediaCardModel(
                                    id = "alb_${alb.archiveId}",
                                    title = alb.album,
                                    leftMetric = if (alb.trackCount > 0) "${alb.trackCount} tracks" else "Album",
                                    rightTag = "OPEN >",
                                    thumbnailUrl = alb.thumbnailUrl,
                                    fallbackAlbumId = alb.albumId,
                                    isHighlighted = activeAlbumId != null && alb.albumId == activeAlbumId,
                                    rightTagIsCyan = true,
                                    icon = Icons.Default.Album,
                                    target = LibraryMediaTarget.Album(alb),
                                )
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(cards, key = { it.id }) { card ->
                                    LibraryMediaCard(
                                        card = card,
                                        onClick = {
                                            val target = card.target as LibraryMediaTarget.Album
                                            onOpenAlbum(target.summary)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilterChip.ARTISTS -> {
                        val sortedArtists = when (sortOrder) {
                            LibrarySortOrder.DATE_ADDED -> artists
                            LibrarySortOrder.NAME -> artists.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
                            LibrarySortOrder.TRACK_COUNT -> artists.sortedByDescending { it.trackCount }
                        }
                        if (sortedArtists.isEmpty()) {
                            EmptyLibraryBox("NO ARTISTS INDEXED")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(sortedArtists, key = { it.archiveId }) { artistSummary ->
                                    val artistArt by produceState<String?>(
                                        initialValue = artistSummary.thumbnailUrl?.takeIf { it.isNotBlank() }
                                            ?: resolvedArtistImageRepo.getCachedArtistImageUrl(artistSummary.artist),
                                        key1 = artistSummary.artist,
                                    ) {
                                        if (value.isNullOrBlank()) {
                                            value = resolvedArtistImageRepo.getArtistImageUrl(artistSummary.artist)
                                        }
                                    }
                                    LibraryRawMediaCard(
                                        title = artistSummary.artist,
                                        leftMetric = "${artistSummary.trackCount} tracks",
                                        rightTag = "ARTIST",
                                        thumbnailUrl = artistArt,
                                        fallbackAlbumId = artistSummary.fallbackAlbumId,
                                        isHighlighted = false,
                                        rightTagIsCyan = true,
                                        onClick = { onOpenArtist(artistSummary) },
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilterChip.PODCASTS -> {
                        if (podcasts.isEmpty()) {
                            EmptyLibraryBox("NO SAVED PODCASTS")
                        } else {
                            val cards = podcasts.map { pod ->
                                LibraryMediaCardModel(
                                    id = "pod_${pod.browseId}",
                                    title = pod.title,
                                    leftMetric = pod.author,
                                    rightTag = "PODCAST",
                                    thumbnailUrl = pod.thumbnailUrl,
                                    isHighlighted = false,
                                    rightTagIsCyan = true,
                                    icon = Icons.Default.Podcasts,
                                    target = LibraryMediaTarget.Podcast(pod),
                                )
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(cards, key = { it.id }) { card ->
                                    LibraryMediaCard(
                                        card = card,
                                        onClick = {
                                            val target = card.target as LibraryMediaTarget.Podcast
                                            onOpenPodcast(target.summary)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LibraryFilterChip.LOCAL -> {
                        if (folders.isEmpty()) {
                            val localOnly = sortedSongs.filter { it.isLocal }
                            TrackDenseList(
                                tracks = localOnly,
                                activeTrackArchiveId = activeTrackArchiveId,
                                emptyLabel = "NO LOCAL FOLDERS • TAP SCAN",
                                onPlayTracks = onPlayTracks,
                                onToggleFavorite = onToggleFavorite,
                                onOpenTrackMenu = onOpenTrackMenu,
                            )
                        } else {
                            val cards = folders.map { folder ->
                                LibraryMediaCardModel(
                                    id = "fld_${folder.folderPath}",
                                    title = folder.folderName,
                                    leftMetric = "${folder.trackCount} tracks",
                                    rightTag = "LOCAL",
                                    thumbnailUrl = null,
                                    isHighlighted = false,
                                    rightTagIsCyan = false,
                                    icon = Icons.Default.Folder,
                                    target = LibraryMediaTarget.Folder(folder),
                                )
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(gridColumns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(cards, key = { it.id }) { card ->
                                    LibraryMediaCard(
                                        card = card,
                                        onClick = {
                                            val target = card.target as LibraryMediaTarget.Folder
                                            onOpenFolder(target.summary)
                                        },
                                    )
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
private fun VaultShortcutTile(
    tag: String,
    title: String,
    countText: String,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tagColor: Color = accentColor,
) {
    val bgColor = if (isSelected) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
    val borderColor = if (isSelected) WatchDogsTokens.HudWhite else accentColor
    val titleColor = if (isSelected) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
    val subColor = if (isSelected) WatchDogsTokens.MutedLightText else WatchDogsTokens.OnSurfaceMuted

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .background(bgColor)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = tag,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = if (isSelected) WatchDogsTokens.CtOsCyanDark else tagColor,
        )
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = countText,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = subColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun LibraryMediaCard(
    card: LibraryMediaCardModel,
    onClick: () -> Unit,
) {
    LibraryRawMediaCard(
        title = card.title,
        leftMetric = card.leftMetric,
        rightTag = card.rightTag,
        thumbnailUrl = card.thumbnailUrl,
        fallbackAlbumId = card.fallbackAlbumId,
        isHighlighted = card.isHighlighted,
        rightTagIsCyan = card.rightTagIsCyan,
        onClick = onClick,
    )
}

@Composable
private fun LibraryRawMediaCard(
    title: String,
    leftMetric: String,
    rightTag: String,
    thumbnailUrl: String?,
    fallbackAlbumId: Long?,
    isHighlighted: Boolean,
    rightTagIsCyan: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (isHighlighted) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
    val borderColor = if (isHighlighted) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke
    val titleColor = if (isHighlighted) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
    val artModel = resolveAlbumArtworkModel(
        thumbnailUrl = thumbnailUrl,
        fallbackAlbumId = fallbackAlbumId,
        targetDimPx = 544,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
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
                    contentDescription = title,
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
                        text = leftMetric,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .background(
                            if (rightTagIsCyan) WatchDogsTokens.CtOsCyan else WatchDogsTokens.DedSecMint,
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = rightTag,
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
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = if (isHighlighted) FontWeight.Black else FontWeight.Bold,
            fontSize = 11.sp,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(6.dp),
        )
    }
}

@Composable
private fun EmptyLibraryBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
        )
    }
}
