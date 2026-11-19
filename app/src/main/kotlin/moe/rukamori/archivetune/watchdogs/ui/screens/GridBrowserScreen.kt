package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.ContentUris
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.AlbumSummary
import moe.rukamori.archivetune.watchdogs.data.ArtistImageRepository
import moe.rukamori.archivetune.watchdogs.data.ArtistParser
import moe.rukamori.archivetune.watchdogs.data.ArtistSummary
import moe.rukamori.archivetune.watchdogs.data.FolderSummary
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.BrowserCategory
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.TrackCoverImage
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration

private val MutedSlateLabel = Color(0xFF9AB0C8)
private val TabInactiveFill = Color(0xFF1E2636)
private val ScrubberTrackGray = Color(0xFFD0D7E2)

/**
 * Represents a drill-down selection inside the 2-column browser.
 */
sealed interface BrowserFilter {
    data object None : BrowserFilter
    data class Album(val albumId: Long, val archiveId: String, val albumName: String) : BrowserFilter
    data class Artist(val artistName: String) : BrowserFilter
    data class Folder(val folderPath: String, val folderName: String) : BrowserFilter
}

@Composable
fun GridBrowserScreen(
    category: BrowserCategory,
    filter: BrowserFilter,
    searchQuery: String,
    isOnlineSearch: Boolean,
    isSearchingOnline: Boolean,
    tracks: List<TrackEntity>,
    downloadedTracks: List<TrackEntity>,
    ytFeedTracks: List<TrackEntity>,
    albums: List<AlbumSummary>,
    artists: List<ArtistSummary>,
    folders: List<FolderSummary>,
    activeTrackArchiveId: String?,
    isScanning: Boolean,
    onSelectCategory: (BrowserCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleOnlineSearch: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenFolder: (FolderSummary) -> Unit,
    onClearFilter: () -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onOpenTrackMenu: ((TrackEntity) -> Unit)? = null,
    onRescanLibrary: () -> Unit,
    playlistContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    bottomFirst: Boolean = false,
    isSearchExpanded: Boolean = false,
    onSearchExpandedChange: (Boolean) -> Unit = {},
    onShuffleTracks: (List<TrackEntity>) -> Unit = {},
    artistImageRepo: ArtistImageRepository? = null,
) {
    val context = LocalContext.current
    val resolvedArtistImageRepo = artistImageRepo ?: remember(context) { ArtistImageRepository(context) }

    val activeTrackList = when {
        searchQuery.isNotBlank() || filter != BrowserFilter.None -> tracks
        category == BrowserCategory.DOWNLOADS -> downloadedTracks
        category == BrowserCategory.YT_FEED -> ytFeedTracks
        else -> tracks
    }

    val contentBlock: @Composable () -> Unit = {
        if (searchQuery.isNotBlank()) {
            val emptyLabel = if (isOnlineSearch && isSearchingOnline) {
                "SCANNING YOUTUBE MUSIC..."
            } else if (isOnlineSearch) {
                "NO ONLINE MATCHES"
            } else {
                "NO MATCHING TRACKS"
            }
            TrackDenseList(
                tracks = tracks,
                activeTrackArchiveId = activeTrackArchiveId,
                emptyLabel = emptyLabel,
                bottomFirst = bottomFirst,
                onPlayTracks = onPlayTracks,
                onToggleFavorite = onToggleFavorite,
                onOpenTrackMenu = onOpenTrackMenu,
            )
        } else if (filter != BrowserFilter.None) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!bottomFirst) {
                    DrillDownHeader(filter = filter, onBack = onClearFilter)
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TrackDenseList(
                        tracks = tracks,
                        activeTrackArchiveId = activeTrackArchiveId,
                        emptyLabel = "EMPTY DIRECTORY",
                        bottomFirst = bottomFirst,
                        onPlayTracks = onPlayTracks,
                        onToggleFavorite = onToggleFavorite,
                        onOpenTrackMenu = onOpenTrackMenu,
                    )
                }
                if (bottomFirst) {
                    DrillDownHeader(filter = filter, onBack = onClearFilter)
                }
            }
        } else {
            when (category) {
                BrowserCategory.ALL_SONGS -> TrackDenseList(
                    tracks = tracks,
                    activeTrackArchiveId = activeTrackArchiveId,
                    emptyLabel = "NO INDEXED AUDIO FOUND",
                    bottomFirst = bottomFirst,
                    onPlayTracks = onPlayTracks,
                    onToggleFavorite = onToggleFavorite,
                    onOpenTrackMenu = onOpenTrackMenu,
                )

                BrowserCategory.DOWNLOADS -> TrackDenseList(
                    tracks = downloadedTracks,
                    activeTrackArchiveId = activeTrackArchiveId,
                    emptyLabel = "NO OFFLINE DOWNLOADS",
                    bottomFirst = bottomFirst,
                    onPlayTracks = onPlayTracks,
                    onToggleFavorite = onToggleFavorite,
                    onOpenTrackMenu = onOpenTrackMenu,
                )

                BrowserCategory.YT_FEED -> TrackDenseList(
                    tracks = ytFeedTracks,
                    activeTrackArchiveId = activeTrackArchiveId,
                    emptyLabel = "LOADING YOUTUBE MUSIC FEED...",
                    bottomFirst = bottomFirst,
                    onPlayTracks = onPlayTracks,
                    onToggleFavorite = onToggleFavorite,
                    onOpenTrackMenu = onOpenTrackMenu,
                )

                BrowserCategory.ALBUMS -> TwoColumnCardGrid(
                    items = albums,
                    key = { it.archiveId },
                    activeMatch = {
                        it.albumId == tracks.firstOrNull { t -> t.archiveId == activeTrackArchiveId }?.albumId
                    },
                    title = { it.album },
                    subtitle = { it.artist },
                    categoryTag = "ALBUM",
                    badge = { "+ ${it.trackCount} TRK" },
                    coverModel = { alb ->
                        alb.thumbnailUrl?.takeIf { it.isNotBlank() }
                            ?: ContentUris.withAppendedId(
                                Uri.parse("content://media/external/audio/albumart"),
                                alb.albumId,
                            )
                    },
                    icon = Icons.Default.Album,
                    bottomFirst = bottomFirst,
                    onClick = onOpenAlbum,
                )

                BrowserCategory.ARTISTS -> TwoColumnCardGrid(
                    items = artists,
                    key = { it.artist },
                    activeMatch = { item ->
                        val activeTrack = tracks.firstOrNull { t -> t.archiveId == activeTrackArchiveId }
                        activeTrack != null && ArtistParser.parse(activeTrack.artist)
                            .any { parsed -> parsed.equals(item.artist, ignoreCase = true) }
                    },
                    title = { it.artist },
                    subtitle = { "ARTIST NODE" },
                    categoryTag = "ARTIST",
                    badge = { "+ ${it.trackCount} TRK" },
                    coverModel = { artistSummary ->
                        val onlineUrl by produceState<String?>(
                            initialValue = artistSummary.thumbnailUrl?.takeIf { it.isNotBlank() }
                                ?: resolvedArtistImageRepo.getCachedArtistImageUrl(artistSummary.artist),
                            key1 = artistSummary.artist,
                            key2 = artistSummary.thumbnailUrl,
                        ) {
                            if (value.isNullOrBlank()) {
                                value = resolvedArtistImageRepo.getArtistImageUrl(artistSummary.artist)
                            }
                        }
                        onlineUrl ?: artistSummary.fallbackAlbumId?.let {
                            ContentUris.withAppendedId(
                                Uri.parse("content://media/external/audio/albumart"),
                                it,
                            )
                        }
                    },
                    icon = Icons.Default.Person,
                    bottomFirst = bottomFirst,
                    onClick = onOpenArtist,
                )

                BrowserCategory.FOLDERS -> TwoColumnCardGrid(
                    items = folders,
                    key = { it.folderPath },
                    activeMatch = {
                        it.folderPath == tracks.firstOrNull { t -> t.archiveId == activeTrackArchiveId }?.folderPath
                    },
                    title = { it.folderName },
                    subtitle = { it.folderPath },
                    categoryTag = "FOLDER",
                    badge = { "+ ${it.trackCount} TRK" },
                    coverModel = { null },
                    icon = Icons.Default.Folder,
                    bottomFirst = bottomFirst,
                    onClick = onOpenFolder,
                )

                BrowserCategory.PLAYLISTS -> playlistContent()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (bottomFirst) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                contentBlock()
            }
            if (isSearchExpanded || searchQuery.isNotBlank()) {
                BrowserSearchBar(
                    query = searchQuery,
                    isOnlineSearch = isOnlineSearch,
                    isScanning = isScanning,
                    showRescanButton = false,
                    canShuffle = activeTrackList.isNotEmpty(),
                    onQueryChange = onSearchQueryChange,
                    onToggleOnlineSearch = onToggleOnlineSearch,
                    onRescan = onRescanLibrary,
                    onShuffle = { onShuffleTracks(activeTrackList) },
                    onCloseSearch = {
                        if (searchQuery.isNotBlank()) {
                            onSearchQueryChange("")
                        } else {
                            onSearchExpandedChange(false)
                        }
                    },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.NavStripFill)
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BrowserCategoryStrip(
                    selected = category,
                    onSelectCategory = onSelectCategory,
                    modifier = Modifier.weight(1f),
                )
                ShuffleActionButton(
                    enabled = activeTrackList.isNotEmpty(),
                    onClick = { onShuffleTracks(activeTrackList) },
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .background(
                            if (isSearchExpanded || searchQuery.isNotBlank()) {
                                WatchDogsTokens.CtOsCyan
                            } else {
                                TabInactiveFill
                            },
                        )
                        .border(1.dp, WatchDogsTokens.CtOsCyan)
                        .clickable { onSearchExpandedChange(!isSearchExpanded) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = if (isSearchExpanded || searchQuery.isNotBlank()) {
                            WatchDogsTokens.DarkInk
                        } else {
                            WatchDogsTokens.CtOsCyan
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .background(if (isScanning) WatchDogsTokens.DedSecMint else TabInactiveFill)
                        .border(1.dp, WatchDogsTokens.BorderStroke)
                        .clickable(enabled = !isScanning, onClick = onRescanLibrary)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isScanning) "..." else "SCAN",
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = if (isScanning) WatchDogsTokens.DedSecMintDarkText else WatchDogsTokens.HudWhite,
                    )
                }
            }
        } else {
            BrowserSearchBar(
                query = searchQuery,
                isOnlineSearch = isOnlineSearch,
                isScanning = isScanning,
                showRescanButton = true,
                canShuffle = activeTrackList.isNotEmpty(),
                onQueryChange = onSearchQueryChange,
                onToggleOnlineSearch = onToggleOnlineSearch,
                onRescan = onRescanLibrary,
                onShuffle = { onShuffleTracks(activeTrackList) },
                onCloseSearch = null,
            )

            BrowserCategoryStrip(
                selected = category,
                onSelectCategory = onSelectCategory,
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                contentBlock()
            }
        }
    }
}

@Composable
private fun BrowserSearchBar(
    query: String,
    isOnlineSearch: Boolean,
    isScanning: Boolean,
    showRescanButton: Boolean,
    canShuffle: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleOnlineSearch: () -> Unit,
    onRescan: () -> Unit,
    onShuffle: () -> Unit,
    onCloseSearch: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .background(WatchDogsTokens.TelemetryFill)
            .border(width = 1.dp, color = WatchDogsTokens.BorderStroke)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .background(if (isOnlineSearch) WatchDogsTokens.CtOsCyan else TabInactiveFill)
                .border(1.dp, WatchDogsTokens.CtOsCyan)
                .clickable(onClick = onToggleOnlineSearch)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isOnlineSearch) "ONLINE" else "LOCAL",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = if (isOnlineSearch) WatchDogsTokens.DarkInk else WatchDogsTokens.CtOsCyan,
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = if (isOnlineSearch) {
                        "SEARCH YOUTUBE MUSIC..."
                    } else {
                        "FILTER TRACKS, ARTISTS, ALBUMS..."
                    },
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MutedSlateLabel,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = WatchDogsTokens.HudWhite,
                ),
                cursorBrush = SolidColor(WatchDogsTokens.DedSecMint),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (onCloseSearch != null) {
            IconButton(
                onClick = onCloseSearch,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Search",
                    tint = MutedSlateLabel,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (showRescanButton) {
            ShuffleActionButton(
                enabled = canShuffle,
                onClick = onShuffle,
            )
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .background(if (isScanning) WatchDogsTokens.DedSecMint else TabInactiveFill)
                    .border(1.dp, WatchDogsTokens.CtOsCyan)
                    .clickable(enabled = !isScanning, onClick = onRescan)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Scan",
                    tint = if (isScanning) WatchDogsTokens.DedSecMintDarkText else WatchDogsTokens.CtOsCyan,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (isScanning) "SCANNING" else "SCAN FS",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (isScanning) WatchDogsTokens.DedSecMintDarkText else WatchDogsTokens.HudWhite,
                )
            }
        }
    }
}

@Composable
private fun ShuffleActionButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .background(if (enabled) WatchDogsTokens.DedSecMint else TabInactiveFill)
            .border(1.dp, if (enabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Shuffle,
            contentDescription = null,
            tint = if (enabled) WatchDogsTokens.DedSecMintDarkText else MutedSlateLabel,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = "SHUFFLE",
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = if (enabled) WatchDogsTokens.DedSecMintDarkText else MutedSlateLabel,
        )
    }
}

@Composable
private fun BrowserCategoryStrip(
    selected: BrowserCategory,
    onSelectCategory: (BrowserCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(WatchDogsTokens.NavStripFill)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BrowserCategory.entries.forEach { cat ->
            val isActive = cat == selected
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill)
                    .border(
                        1.dp,
                        if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke,
                    )
                    .clickable { onSelectCategory(cat) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "+",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = if (isActive) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.DedSecMint,
                )
                Text(
                    text = cat.title.uppercase(),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp,
                    color = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite,
                )
            }
        }
    }
}

@Composable
private fun DrillDownHeader(
    filter: BrowserFilter,
    onBack: () -> Unit,
) {
    val label = when (filter) {
        is BrowserFilter.Album -> "ALBUM // ${filter.albumName}"
        is BrowserFilter.Artist -> "ARTIST // ${filter.artistName}"
        is BrowserFilter.Folder -> "FOLDER // ${filter.folderName}"
        BrowserFilter.None -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .background(WatchDogsTokens.CtOsCyan)
            .clickable(onClick = onBack)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = WatchDogsTokens.DarkInk,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label.uppercase(),
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            color = WatchDogsTokens.DarkInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun <T> TwoColumnCardGrid(
    items: List<T>,
    key: (T) -> Any,
    activeMatch: (T) -> Boolean,
    title: (T) -> String,
    subtitle: (T) -> String,
    categoryTag: String,
    badge: (T) -> String,
    coverModel: @Composable (T) -> Any?,
    icon: ImageVector,
    bottomFirst: Boolean = false,
    onClick: (T) -> Unit,
) {
    if (items.isEmpty()) {
        EmptyBrowserState("NO INDEXED RECORDS")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = if (bottomFirst) {
            Arrangement.spacedBy(6.dp, Alignment.Bottom)
        } else {
            Arrangement.spacedBy(6.dp)
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        items(items, key = key) { item ->
            val isActive = activeMatch(item)
            val cardBg = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
            val fgColor = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
            val subColor = if (isActive) WatchDogsTokens.MutedSlateText else MutedSlateLabel
            val model = coverModel(item)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .border(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                    )
                    .clickable { onClick(item) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(if (isActive) WatchDogsTokens.HudLightGrey else WatchDogsTokens.TelemetryFill),
                    contentAlignment = Alignment.Center,
                ) {
                    if (model != null) {
                        HighResArtworkImage(
                            model = model,
                            contentDescription = title(item),
                            targetDimPx = 544,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) WatchDogsTokens.CtOsCyan else TabInactiveFill,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.CtOsCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .background(WatchDogsTokens.SignalOrange)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (isActive) "ACTIVE" else categoryTag,
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp,
                                letterSpacing = 0.5.sp,
                                color = WatchDogsTokens.HudWhite,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badge(item),
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp,
                                color = WatchDogsTokens.DarkInk,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isActive) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.CtOsCyan,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = title(item),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = subtitle(item),
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun TrackDenseList(
    tracks: List<TrackEntity>,
    activeTrackArchiveId: String?,
    emptyLabel: String,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onOpenTrackMenu: ((TrackEntity) -> Unit)? = null,
    bottomFirst: Boolean = false,
) {
    if (tracks.isEmpty()) {
        EmptyBrowserState(emptyLabel)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = if (bottomFirst) {
            Arrangement.spacedBy(6.dp, Alignment.Bottom)
        } else {
            Arrangement.spacedBy(6.dp)
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(tracks, key = { index, track -> "${track.archiveId}_$index" }) { index, track ->
            val isActive = track.archiveId == activeTrackArchiveId
            val cardBg = if (isActive) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
            val fgColor = if (isActive) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
            val subColor = if (isActive) WatchDogsTokens.MutedSlateText else MutedSlateLabel
            val accentColor = if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(cardBg)
                    .border(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                    )
                    .clickable { onPlayTracks(tracks, index) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .background(WatchDogsTokens.TelemetryFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (track.isLocal) Icons.Default.MusicNote else Icons.Default.CloudDownload,
                        contentDescription = null,
                        tint = if (isActive) WatchDogsTokens.CtOsCyan else MutedSlateLabel,
                        modifier = Modifier.size(28.dp),
                    )
                    TrackCoverImage(
                        track = track,
                        contentDescription = track.album,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .background(
                                if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.TelemetryFill.copy(alpha = 0.88f),
                            )
                            .border(
                                1.dp,
                                if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (isActive) "PLAYING" else (index + 1).toString().padStart(2, '0'),
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            color = if (isActive) WatchDogsTokens.DedSecMintDarkText else WatchDogsTokens.CtOsCyan,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 7.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Default.PlayArrow else Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = if (isActive) WatchDogsTokens.CtOsCyanDark else WatchDogsTokens.CtOsCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = track.title,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onToggleFavorite(track) },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (track.isFavorite) {
                                    WatchDogsTokens.DedSecMint
                                } else if (isActive) {
                                    WatchDogsTokens.MutedSlateText
                                } else {
                                    MutedSlateLabel
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (onOpenTrackMenu != null) {
                            IconButton(
                                onClick = { onOpenTrackMenu(track) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Track Options",
                                    tint = if (isActive) WatchDogsTokens.DarkInk else MutedSlateLabel,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(end = 4.dp)) {
                        Text(
                            text = track.artist,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.album,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 10.sp,
                            color = subColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDuration(track.durationMs),
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isActive) WatchDogsTokens.CtOsCyanDark else MutedSlateLabel,
                            )
                            Text(
                                text = if (track.isLocal) "LOCAL" else "STREAM",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (isActive) WatchDogsTokens.MutedSlateText else WatchDogsTokens.CtOsCyan,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    if (isActive) ScrubberTrackGray else WatchDogsTokens.BorderStroke,
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (isActive) 1f else 0.35f)
                                    .fillMaxHeight()
                                    .background(accentColor),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBrowserState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                contentDescription = null,
                tint = WatchDogsTokens.CtOsCyan,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = message,
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = WatchDogsTokens.HudWhite,
            )
        }
    }
}
