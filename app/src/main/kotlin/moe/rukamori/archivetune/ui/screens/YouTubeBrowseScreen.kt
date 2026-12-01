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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import moe.rukamori.archivetune.models.toMediaMetadata
import moe.rukamori.archivetune.playback.queues.ListQueue
import moe.rukamori.archivetune.playback.queues.YouTubeQueue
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
import moe.rukamori.archivetune.viewmodels.YouTubeBrowseUiState
import moe.rukamori.archivetune.viewmodels.YouTubeBrowseViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSubScreenHeader
import moe.rukamori.archivetune.watchdogs.ui.components.formatDuration

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun YouTubeBrowseScreen(
    navController: NavController,
    viewModel: YouTubeBrowseViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current
    val isPlaying by (playerConnection?.isPlaying ?: flowOf(false)).collectAsStateWithLifecycle(initialValue = false)
    val mediaMetadata by (playerConnection?.mediaMetadata ?: flowOf(null)).collectAsStateWithLifecycle(initialValue = null)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    val bottomPadding = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    val headerTitle = when (val state = uiState) {
        is YouTubeBrowseUiState.Content -> state.result.title?.takeIf { it.isNotBlank() } ?: "BROWSE"
        is YouTubeBrowseUiState.Empty -> state.title?.takeIf { it.isNotBlank() } ?: "BROWSE"
        else -> "BROWSE"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas),
    ) {
        WatchDogsSubScreenHeader(
            title = headerTitle,
            tag = "NODE",
            onBack = navController::navigateUp,
        )

        when (val state = uiState) {
            YouTubeBrowseUiState.Loading -> {
                YouTubeBrowseLoadingView()
            }

            is YouTubeBrowseUiState.Error -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    YouTubeBrowseStatusCard(
                        title = "FAILED TO SYNC CATEGORY",
                        subtitle = state.message ?: "Check network connection and retry",
                        actionLabel = stringResource(R.string.retry).uppercase(),
                        onAction = viewModel::retry,
                    )
                }
            }

            is YouTubeBrowseUiState.Empty -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    YouTubeBrowseStatusCard(
                        title = "NO ENTRIES AVAILABLE",
                        subtitle = "YouTube Music returned no items for this category",
                        actionLabel = stringResource(R.string.retry).uppercase(),
                        onAction = viewModel::retry,
                    )
                }
            }

            is YouTubeBrowseUiState.Content -> {
                val sections = state.result.items.filter { it.items.isNotEmpty() }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        top = 10.dp,
                        end = 10.dp,
                        bottom = bottomPadding + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sections.forEachIndexed { sectionIndex, section ->
                        val sectionTitle = section.title?.takeIf { it.isNotBlank() }
                        val countTag = "${section.items.size} ITEMS"

                        if (sectionTitle != null) {
                            item(key = "yt_browse_header_${sectionIndex}_$sectionTitle") {
                                BrowseSectionHeaderRow(
                                    title = sectionTitle.uppercase(),
                                    trailingTag = countTag,
                                )
                            }
                        }

                        if (section.items.all { it is SongItem }) {
                            val songs = section.items.filterIsInstance<SongItem>()
                            itemsIndexed(
                                items = songs,
                                key = { idx, song -> "yt_browse_song_${sectionIndex}_${song.id}_$idx" },
                            ) { index, song ->
                                val isActive = song.id == mediaMetadata?.id
                                BrowseSongRow(
                                    song = song,
                                    indexBadge = "#${(index + 1).toString().padStart(2, '0')}",
                                    isActive = isActive,
                                    isPlaying = isPlaying,
                                    onClick = {
                                        val pc = playerConnection ?: return@BrowseSongRow
                                        if (isActive) {
                                            pc.player.togglePlayPause()
                                        } else {
                                            pc.playQueue(YouTubeQueue.radio(song.toMediaMetadata()))
                                        }
                                    },
                                    onMenuClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
                        } else {
                            item(key = "yt_browse_row_$sectionIndex") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    itemsIndexed(
                                        items = section.items,
                                        key = { idx, item -> "yt_browse_item_${sectionIndex}_${item.id}_$idx" },
                                    ) { _, item ->
                                        BrowseMediaCard(
                                            item = item,
                                            isActive = item is AlbumItem && mediaMetadata?.album?.id == item.id,
                                            isPlaying = isPlaying,
                                            onClick = {
                                                when (item) {
                                                    is SongItem -> {
                                                        val pc = playerConnection ?: return@BrowseMediaCard
                                                        if (item.id == mediaMetadata?.id) {
                                                            pc.player.togglePlayPause()
                                                        } else {
                                                            pc.playQueue(YouTubeQueue.radio(item.toMediaMetadata()))
                                                        }
                                                    }
                                                    is AlbumItem -> navController.navigateToAlbum(item.id)
                                                    is ArtistItem -> navController.navigateToArtist(item.id)
                                                    is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                    is PodcastItem -> navController.navigate("podcast/${Uri.encode(item.browseId)}")
                                                    is EpisodeItem -> {
                                                        playerConnection?.playQueue(
                                                            ListQueue(
                                                                title = item.podcast?.name ?: item.title,
                                                                items = listOf(item.toMediaItem()),
                                                            ),
                                                        )
                                                    }
                                                }
                                            },
                                            onLongClick = if (item is PodcastItem || item is EpisodeItem) {
                                                null
                                            } else {
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        when (item) {
                                                            is SongItem -> YouTubeSongMenu(
                                                                song = item,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                            is AlbumItem -> YouTubeAlbumMenu(
                                                                albumItem = item,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                            is ArtistItem -> YouTubeArtistMenu(
                                                                artist = item,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                            is PlaylistItem -> YouTubePlaylistMenu(
                                                                playlist = item,
                                                                coroutineScope = coroutineScope,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                            is PodcastItem, is EpisodeItem -> Unit
                                                        }
                                                    }
                                                }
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
}

@Composable
private fun BrowseSectionHeaderRow(
    title: String,
    trailingTag: String,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingTag.isNotEmpty()) {
            Text(
                text = trailingTag,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseSongRow(
    song: SongItem,
    indexBadge: String,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
) {
    val borderColor = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke
    val fillColor = if (isActive) WatchDogsTokens.PanelElevatedFill else WatchDogsTokens.PanelFill
    val artistLine = song.artists.joinToString(", ") { it.name }.ifBlank { "UNKNOWN ARTIST" }
    val durationLabel = song.duration?.takeIf { it > 0 }?.let { formatDuration(it * 1000L) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .background(fillColor)
            .border(WatchDogsTokens.PanelBorderWidth, borderColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMenuClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = indexBadge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
            modifier = Modifier.width(30.dp),
        )
        HighResArtworkImage(
            model = song.thumbnail,
            contentDescription = song.title,
            modifier = Modifier
                .size(44.dp)
                .border(1.dp, borderColor),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = song.title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.HudWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artistLine.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isActive && isPlaying) {
            Text(
                text = "LIVE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
        } else if (durationLabel != null) {
            Text(
                text = durationLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clickable(onClick = onMenuClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = null,
                tint = WatchDogsTokens.OnSurfaceMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseMediaCard(
    item: YTItem,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val borderColor = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke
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
        modifier = Modifier
            .width(152.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, borderColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .border(1.dp, borderColor),
        ) {
            HighResArtworkImage(
                model = item.thumbnail,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = if (isActive && isPlaying) "LIVE" else kindLabel,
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
            text = item.title,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.HudWhite,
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
private fun YouTubeBrowseStatusCard(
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
private fun YouTubeBrowseLoadingView() {
    ShimmerHost {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(20.dp)
                    .background(WatchDogsTokens.PanelElevatedFill),
            )
            repeat(6) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke),
                )
            }
        }
    }
}
