/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.StatPeriod
import moe.rukamori.archivetune.db.entities.Artist
import moe.rukamori.archivetune.db.entities.ListeningBySlot
import moe.rukamori.archivetune.db.entities.ListeningSummary
import moe.rukamori.archivetune.db.entities.Song
import moe.rukamori.archivetune.db.entities.SongWithStats
import moe.rukamori.archivetune.extensions.toMediaItem
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.innertube.models.WatchEndpoint
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.models.toMediaMetadata
import moe.rukamori.archivetune.playback.queues.ListQueue
import moe.rukamori.archivetune.playback.queues.YouTubeQueue
import moe.rukamori.archivetune.ui.component.ChoiceChipsRow
import moe.rukamori.archivetune.ui.component.LocalMenuState
import moe.rukamori.archivetune.ui.menu.AlbumMenu
import moe.rukamori.archivetune.ui.menu.ArtistMenu
import moe.rukamori.archivetune.ui.menu.SongMenu
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.joinByBullet
import moe.rukamori.archivetune.utils.makeTimeString
import moe.rukamori.archivetune.viewmodels.StatsScreenState
import moe.rukamori.archivetune.viewmodels.StatsViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.HighResArtworkImage
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSubScreenHeader
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import android.graphics.Color as AndroidColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatsScreen(
    navController: NavController,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current
    val isPlayingFlow: Flow<Boolean> =
        remember(playerConnection) { playerConnection?.isPlaying ?: flowOf(false) }
    val mediaMetadataFlow: Flow<MediaMetadata?> =
        remember(playerConnection) { playerConnection?.mediaMetadata ?: flowOf(null) }
    val isPlaying by isPlayingFlow.collectAsStateWithLifecycle(initialValue = false)
    val mediaMetadata by mediaMetadataFlow.collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current

    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val isYearPickerOpen by viewModel.yearPickerOpen.collectAsStateWithLifecycle()

    val data =
        when (val state = screenState) {
            StatsScreenState.Loading -> {
                StatsStatusScreen(
                    navController = navController,
                    loading = true,
                )
                return
            }

            StatsScreenState.Empty -> {
                StatsStatusScreen(navController = navController)
                return
            }

            is StatsScreenState.Error -> {
                StatsStatusScreen(
                    navController = navController,
                    errorMessage = stringResource(state.messageResId),
                    onRetry = viewModel::retry,
                )
                return
            }

            is StatsScreenState.Success -> {
                state.data
            }
        }

    val indexChips = data.selectedPeriodIndex
    val mostPlayedSongs = data.mostPlayedSongs
    val mostPlayedSongsStats = data.visibleRankedSongs
    val mostPlayedArtists = data.mostPlayedArtists
    val mostPlayedAlbums = data.mostPlayedAlbums
    val firstEvent = data.firstEvent
    val selectedOption = data.selectedOption
    val listeningByHour = data.listeningByHour
    val listeningByDayOfWeek = data.listeningByDayOfWeek
    val listeningSummary = data.listeningSummary
    val songsById = remember(mostPlayedSongs) { mostPlayedSongs.associateBy { it.id } }

    val coroutineScope = rememberCoroutineScope()
    val currentDate = remember { LocalDateTime.now() }

    val availableYears =
        remember(currentDate, firstEvent) {
            val startYear = firstEvent?.event?.timestamp?.year ?: currentDate.year
            (currentDate.year downTo startYear).toList()
        }

    val weeklyDates =
        remember(currentDate, firstEvent) {
            val first = firstEvent ?: return@remember emptyList<Pair<Int, String>>()
            generateSequence(currentDate) { it.minusWeeks(1) }
                .takeWhile { it.isAfter(first.event.timestamp.minusWeeks(1)) }
                .mapIndexed { index, date ->
                    val endDate = date.plusWeeks(1).minusDays(1).coerceAtMost(currentDate)
                    val formatter = DateTimeFormatter.ofPattern("dd MMM")
                    val startDateFormatted = formatter.format(date)
                    val endDateFormatted = formatter.format(endDate)
                    val text =
                        when {
                            date.year != currentDate.year -> "$startDateFormatted, ${date.year} - $endDateFormatted, ${endDate.year}"
                            date.month != endDate.month -> "$startDateFormatted - $endDateFormatted"
                            else -> "${date.dayOfMonth} - $endDateFormatted"
                        }
                    Pair(index, text)
                }.toList()
        }

    val monthlyDates =
        remember(currentDate, firstEvent) {
            val first = firstEvent ?: return@remember emptyList<Pair<Int, String>>()
            generateSequence(currentDate.plusMonths(1).withDayOfMonth(1).minusDays(1)) { it.minusMonths(1) }
                .takeWhile { it.isAfter(first.event.timestamp.withDayOfMonth(1)) }
                .mapIndexed { index, date ->
                    val formatter = DateTimeFormatter.ofPattern("MMM")
                    val text = if (date.year != currentDate.year) "${formatter.format(date)} ${date.year}" else formatter.format(date)
                    Pair(index, text)
                }.toList()
        }

    val yearlyDates =
        remember(currentDate, firstEvent) {
            val first = firstEvent ?: return@remember emptyList<Pair<Int, String>>()
            generateSequence(currentDate.plusYears(1).withDayOfYear(1).minusDays(1)) { it.minusYears(1) }
                .takeWhile { it.isAfter(first.event.timestamp) }
                .mapIndexed { index, date -> Pair(index, "${date.year}") }
                .toList()
        }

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
                title = stringResource(R.string.stats),
                tag = "LOGS",
                onBack = navController::navigateUp,
                actions = {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.CtOsCyan)
                            .clickable(onClick = viewModel::showYearPicker)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.auto_awesome),
                                contentDescription = stringResource(R.string.year_in_music),
                                tint = WatchDogsTokens.CtOsCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "RECAP",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = WatchDogsTokens.CtOsCyan,
                            )
                        }
                    }
                },
            )

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 10.dp,
                    top = 10.dp,
                    end = 10.dp,
                    bottom = bottomPadding + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                item(key = "rangeControls", contentType = "controls") {
                    StatsFilterPanel(modifier = Modifier.animateItem()) {
                        ChoiceChipsRow(
                            chips =
                                when (selectedOption) {
                                    OptionStats.WEEKS -> weeklyDates
                                    OptionStats.MONTHS -> monthlyDates
                                    OptionStats.YEARS -> yearlyDates
                                    OptionStats.CONTINUOUS -> {
                                        listOf(
                                            StatPeriod.WEEK_1.ordinal to pluralStringResource(R.plurals.n_week, 1, 1),
                                            StatPeriod.MONTH_1.ordinal to pluralStringResource(R.plurals.n_month, 1, 1),
                                            StatPeriod.MONTH_3.ordinal to pluralStringResource(R.plurals.n_month, 3, 3),
                                            StatPeriod.MONTH_6.ordinal to pluralStringResource(R.plurals.n_month, 6, 6),
                                            StatPeriod.YEAR_1.ordinal to pluralStringResource(R.plurals.n_year, 1, 1),
                                            StatPeriod.ALL.ordinal to stringResource(R.string.filter_all),
                                        )
                                    }
                                },
                            options =
                                listOf(
                                    OptionStats.CONTINUOUS to stringResource(R.string.continuous),
                                    OptionStats.WEEKS to stringResource(R.string.weeks),
                                    OptionStats.MONTHS to stringResource(R.string.months),
                                    OptionStats.YEARS to stringResource(R.string.years),
                                ),
                            selectedOption = selectedOption,
                            onSelectionChange = viewModel::onOptionSelected,
                            currentValue = indexChips,
                            onValueUpdate = viewModel::onChipIndexChanged,
                        )
                    }
                }

                item(key = "overview", contentType = "overview") {
                    StatsSummarySection(
                        summary = listeningSummary,
                        modifier = Modifier.animateItem(),
                    )
                }

                item(key = "artistDistribution", contentType = "insights") {
                    if (mostPlayedArtists.isNotEmpty()) {
                        Column(
                            modifier = Modifier.animateItem(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StatsSectionHeader(
                                title = stringResource(R.string.stats_artist_breakdown),
                                supportingText = "${mostPlayedArtists.take(5).size} ARTISTS",
                            )
                            SegmentedArtistChart(
                                artists = mostPlayedArtists.take(5),
                                totalTimeListened = listeningSummary.totalTimeListened,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                item(key = "spotlights", contentType = "spotlights") {
                    val topSong = mostPlayedSongsStats.firstOrNull()
                    StatsHighlightsSection(
                        topArtist = mostPlayedArtists.firstOrNull(),
                        topSong = topSong,
                        topSongEntity =
                            topSong?.let { rankedSong ->
                                mostPlayedSongs.firstOrNull { it.id == rankedSong.id }
                            },
                        navController = navController,
                        modifier = Modifier.animateItem(),
                    )
                }

                item(key = "listeningPatterns", contentType = "insights") {
                    StatsListeningPatterns(
                        daySlots = listeningByDayOfWeek,
                        hourSlots = listeningByHour,
                        currentDayOfWeek = remember { LocalDateTime.now().dayOfWeek.value % 7 },
                        modifier = Modifier.animateItem(),
                    )
                }

                item(key = "mostPlayedSongsHeader", contentType = "sectionHeader") {
                    StatsSongsHeader(
                        title = stringResource(R.string.stats_top_songs),
                        count = data.rankedSongCount,
                        shuffleEnabled = playerConnection != null && mostPlayedSongs.isNotEmpty(),
                        onShuffle = {
                            playerConnection?.playQueue(
                                ListQueue(
                                    title = context.getString(R.string.most_played_songs),
                                    items = mostPlayedSongs.map { it.toMediaMetadata().toMediaItem() }.shuffled(),
                                ),
                            )
                        },
                        modifier = Modifier.animateItem(),
                    )
                }

                val visibleRankedSongs = mostPlayedSongsStats

                itemsIndexed(
                    items = visibleRankedSongs,
                    key = { _, song -> song.id },
                    contentType = { _, _ -> "ranked_song" },
                ) { index, song ->
                    val songEntity = songsById[song.id] ?: return@itemsIndexed
                    RankedSongItem(
                        song = song,
                        rank = index + 1,
                        isActive = song.id == mediaMetadata?.id,
                        isPlaying = isPlaying,
                        onClick = {
                            if (song.id == mediaMetadata?.id) {
                                playerConnection?.player?.togglePlayPause()
                            } else {
                                playerConnection?.playQueue(
                                    YouTubeQueue(
                                        endpoint = WatchEndpoint(song.id),
                                        preloadItem = songEntity.toMediaMetadata(),
                                    ),
                                )
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                SongMenu(
                                    originalSong = songEntity,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                        modifier = Modifier.animateItem(),
                    )
                }

                if (data.canExpandSongList) {
                    item(key = "songListExpansion", contentType = "sectionAction") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(WatchDogsTokens.PanelFill)
                                .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
                                .clickable(onClick = viewModel::toggleSongListExpanded)
                                .padding(vertical = 10.dp)
                                .animateItem(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text =
                                    if (data.isSongListExpanded) {
                                        stringResource(R.string.stats_show_top_songs).uppercase()
                                    } else {
                                        stringResource(R.string.stats_show_all_songs, data.rankedSongCount).uppercase()
                                    },
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.CtOsCyan,
                            )
                        }
                    }
                }

                item(key = "mostPlayedArtists", contentType = "sectionHeader") {
                    StatsSectionHeader(
                        title = stringResource(R.string.artists),
                        supportingText = "${mostPlayedArtists.size} ARTISTS",
                        modifier = Modifier.animateItem(),
                    )
                }

                item(key = "artistsShelf", contentType = "artists_shelf") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = mostPlayedArtists,
                            key = { artist -> artist.id },
                            contentType = { "artist" },
                        ) { artist ->
                            StatsMediaCard(
                                title = artist.artist.name,
                                subtitle = joinByBullet(
                                    pluralStringResource(R.plurals.n_time, artist.songCount, artist.songCount),
                                    makeTimeString(artist.timeListened?.toLong()),
                                ),
                                badge = "ARTIST",
                                thumbnailUrl = artist.artist.thumbnailUrl,
                                isActive = false,
                                modifier = Modifier
                                    .width(152.dp)
                                    .combinedClickable(
                                        onClick = { navController.navigateToArtist(artist.id) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                ArtistMenu(
                                                    originalArtist = artist,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ),
                            )
                        }
                    }
                }

                item(key = "mostPlayedAlbumsHeader", contentType = "sectionHeader") {
                    StatsSectionHeader(
                        title = stringResource(R.string.albums),
                        supportingText = "${mostPlayedAlbums.size} ALBUMS",
                        modifier = Modifier.animateItem(),
                    )
                }

                item(key = "albumsRow", contentType = "albums_row") {
                    if (mostPlayedAlbums.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(
                                items = mostPlayedAlbums,
                                key = { _, album -> album.id },
                                contentType = { _, _ -> "album_grid" },
                            ) { index, album ->
                                val playCount = album.songCountListened ?: 0
                                StatsMediaCard(
                                    title = "${index + 1}. ${album.album.title}",
                                    subtitle = joinByBullet(
                                        pluralStringResource(R.plurals.n_time, playCount, playCount),
                                        makeTimeString(album.timeListened?.toLong()),
                                    ),
                                    badge = "#${(index + 1).toString().padStart(2, '0')}",
                                    thumbnailUrl = album.album.thumbnailUrl,
                                    isActive = album.id == mediaMetadata?.album?.id,
                                    modifier = Modifier
                                        .width(152.dp)
                                        .combinedClickable(
                                            onClick = { navController.navigateToAlbum(album.id) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    AlbumMenu(
                                                        originalAlbum = album,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isYearPickerOpen) {
            StatsYearPickerDialog(
                availableYears = availableYears,
                selectedYear = currentDate.year,
                onSelectYear = { year ->
                    viewModel.dismissYearPicker()
                    navController.navigate("year_in_music?year=$year")
                },
                onDismiss = viewModel::dismissYearPicker,
            )
        }
    }
}

@Composable
private fun StatsStatusScreen(
    navController: NavController,
    loading: Boolean = false,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas),
    ) {
        WatchDogsSubScreenHeader(
            title = stringResource(R.string.stats),
            tag = "LOGS",
            onBack = navController::navigateUp,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(color = WatchDogsTokens.CtOsCyan)
            } else {
                val accent = if (errorMessage != null) WatchDogsTokens.SignalOrange else WatchDogsTokens.CtOsCyan
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .background(WatchDogsTokens.PanelFill)
                        .border(WatchDogsTokens.PanelBorderWidth, accent)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = (errorMessage ?: stringResource(R.string.stats_empty_title)).uppercase(),
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                        color = accent,
                    )
                    if (errorMessage == null) {
                        Text(
                            text = stringResource(R.string.stats_empty_message),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                        )
                    }
                    if (onRetry != null) {
                        Box(
                            modifier = Modifier
                                .background(WatchDogsTokens.CtOsCyan)
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.retry).uppercase(),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.CtOsCyanInk,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsFilterPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.stats_time_range).uppercase(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = WatchDogsTokens.CtOsCyan,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        content()
    }
}

@Composable
private fun StatsSongsHeader(
    title: String,
    count: Int,
    shuffleEnabled: Boolean,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                letterSpacing = 1.sp,
                color = WatchDogsTokens.HudWhite,
            )
            Text(
                text = "$count TRACKS",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }
        Box(
            modifier = Modifier
                .background(if (shuffleEnabled) WatchDogsTokens.CtOsCyan else WatchDogsTokens.PanelElevatedFill)
                .border(
                    WatchDogsTokens.PanelBorderWidth,
                    if (shuffleEnabled) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                )
                .clickable(enabled = shuffleEnabled, onClick = onShuffle)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.shuffle),
                    contentDescription = null,
                    tint = if (shuffleEnabled) WatchDogsTokens.CtOsCyanInk else WatchDogsTokens.OnSurfaceMuted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.shuffle).uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (shuffleEnabled) WatchDogsTokens.CtOsCyanInk else WatchDogsTokens.OnSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun StatsListeningPatterns(
    daySlots: List<ListeningBySlot>,
    hourSlots: List<ListeningBySlot>,
    currentDayOfWeek: Int,
    modifier: Modifier = Modifier,
) {
    if (daySlots.isEmpty() && hourSlots.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatsSectionHeader(
            title = stringResource(R.string.stats_listening_patterns),
            supportingText = "TELEMETRY",
        )
        BoxWithConstraints {
            if (maxWidth >= 720.dp && daySlots.isNotEmpty() && hourSlots.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ListeningByDayChart(
                        slots = daySlots,
                        currentDayOfWeek = currentDayOfWeek,
                        modifier = Modifier.weight(1f),
                    )
                    ListeningByHourChart(
                        slots = hourSlots,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (daySlots.isNotEmpty()) {
                        ListeningByDayChart(
                            slots = daySlots,
                            currentDayOfWeek = currentDayOfWeek,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (hourSlots.isNotEmpty()) {
                        ListeningByHourChart(
                            slots = hourSlots,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSectionHeader(
    title: String,
    supportingText: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            letterSpacing = 1.sp,
            color = WatchDogsTokens.HudWhite,
        )
        Text(
            text = supportingText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RankedSongItem(
    song: SongWithStats,
    rank: Int,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke
    val fillColor = if (isActive) WatchDogsTokens.PanelElevatedFill else WatchDogsTokens.PanelFill

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .background(fillColor)
            .border(WatchDogsTokens.PanelBorderWidth, borderColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "#${rank.toString().padStart(2, '0')}",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (rank <= 3 || isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
            modifier = Modifier.width(30.dp),
        )
        HighResArtworkImage(
            model = song.thumbnailUrl,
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
                text = joinByBullet(
                    pluralStringResource(R.plurals.n_time, song.songCountListened, song.songCountListened),
                    makeTimeString(song.timeListened),
                ).uppercase(),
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
        }
    }
}

@Composable
private fun StatsMediaCard(
    title: String,
    subtitle: String,
    badge: String,
    thumbnailUrl: String?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke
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
                .height(136.dp)
                .border(1.dp, borderColor),
        ) {
            HighResArtworkImage(
                model = thumbnailUrl,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = badge,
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
            text = title,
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
private fun StatsYearPickerDialog(
    availableYears: List<Int>,
    selectedYear: Int,
    onSelectYear: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.PanelFill)
                .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.CtOsCyan)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.year_in_music).uppercase(),
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                letterSpacing = 1.sp,
                color = WatchDogsTokens.HudWhite,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    items = availableYears,
                    key = { year -> year },
                    contentType = { "year_chip" },
                ) { year ->
                    val isSelected = year == selectedYear
                    Box(
                        modifier = Modifier
                            .background(if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.PanelElevatedFill)
                            .border(
                                WatchDogsTokens.PanelBorderWidth,
                                if (isSelected) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderStroke,
                            )
                            .clickable { onSelectYear(year) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = year.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) WatchDogsTokens.CtOsCyanInk else WatchDogsTokens.HudWhite,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Box(
                    modifier = Modifier
                        .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dismiss).uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsSummarySection(
    summary: ListeningSummary,
    modifier: Modifier = Modifier,
) {
    if (summary.totalPlayCount == 0) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(12.dp),
    ) {
        val expanded = maxWidth >= 680.dp
        if (expanded) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatsListeningTimeHero(
                    summary = summary,
                    modifier = Modifier.weight(1.2f),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMetricCard(
                        label = stringResource(R.string.stats_total_plays),
                        value = summary.totalPlayCount.toString(),
                    )
                    StatMetricCard(
                        label = stringResource(R.string.stats_unique_songs),
                        value = summary.uniqueSongsCount.toString(),
                    )
                    StatMetricCard(
                        label = stringResource(R.string.stats_unique_artists),
                        value = summary.uniqueArtistsCount.toString(),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatsListeningTimeHero(summary = summary)
                HorizontalDivider(color = WatchDogsTokens.BorderStroke)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricCard(
                        label = stringResource(R.string.stats_total_plays),
                        value = summary.totalPlayCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        label = stringResource(R.string.stats_unique_songs),
                        value = summary.uniqueSongsCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        label = stringResource(R.string.stats_unique_artists),
                        value = summary.uniqueArtistsCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsListeningTimeHero(
    summary: ListeningSummary,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelElevatedFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.CtOsCyan)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.stats_total_time_listened).uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = WatchDogsTokens.CtOsCyan,
        )
        Text(
            text = makeTimeString(summary.totalTimeListened) ?: "-",
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            color = WatchDogsTokens.HudWhite,
        )
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            color = WatchDogsTokens.CtOsCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatsHighlightsSection(
    topArtist: Artist?,
    topSong: SongWithStats?,
    topSongEntity: Song?,
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    if (topArtist == null && topSong == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (topArtist != null) {
            StatsHighlightCard(
                title = stringResource(R.string.stats_favourite_artist),
                mainText = topArtist.artist.name,
                subText = "${topArtist.songCount} ${stringResource(R.string.songs).lowercase()} • ${makeTimeString(topArtist.timeListened?.toLong())}",
                imageUrl = topArtist.artist.thumbnailUrl,
                onClick = { navController.navigateToArtist(topArtist.id) },
            )
        }
        if (topSong != null && topSongEntity != null) {
            StatsHighlightCard(
                title = stringResource(R.string.stats_favourite_song),
                mainText = topSong.title,
                subText = "${pluralStringResource(R.plurals.n_time, topSong.songCountListened, topSong.songCountListened)} • ${makeTimeString(topSong.timeListened)}",
                imageUrl = topSong.thumbnailUrl,
                onClick = {},
            )
        }
    }
}

@Composable
private fun StatsHighlightCard(
    title: String,
    mainText: String,
    subText: String,
    imageUrl: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HighResArtworkImage(
            model = imageUrl,
            contentDescription = mainText,
            modifier = Modifier
                .size(64.dp)
                .border(1.dp, WatchDogsTokens.CtOsCyan),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
            Text(
                text = mainText,
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WatchDogsTokens.HudWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subText.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SegmentedArtistChart(
    artists: List<Artist>,
    totalTimeListened: Long,
    modifier: Modifier = Modifier,
) {
    val visibleArtistTime = remember(artists) { artists.sumOf { it.timeListened?.toLong() ?: 0L } }
    val displayTotalTime = remember(totalTimeListened, visibleArtistTime) {
        totalTimeListened.takeIf { it > 0L } ?: visibleArtistTime
    }
    if (visibleArtistTime == 0L) return

    val segmentData =
        remember(artists, visibleArtistTime) {
            val rawSegments =
                artists.mapNotNull { artist ->
                    val time = artist.timeListened?.toLong() ?: 0L
                    if (time <= 0L) return@mapNotNull null
                    artist to (time.toFloat() / visibleArtistTime) * 360f
                }

            if (rawSegments.isEmpty()) {
                emptyList()
            } else {
                val topArtistId = rawSegments.maxByOrNull { it.second }?.first?.id
                val retainedSegments =
                    rawSegments
                        .filter { (_, sweep) -> sweep >= 1f }
                        .ifEmpty { listOf(rawSegments.maxBy { it.second }) }
                val retainedSweep = retainedSegments.sumOf { it.second.toDouble() }.toFloat()
                val remainderSweep = (360f - retainedSweep).coerceAtLeast(0f)
                val completedSegments =
                    retainedSegments.map { (artist, sweep) ->
                        artist to if (artist.id == topArtistId) sweep + remainderSweep else sweep
                    }

                var startAngle = -90f
                completedSegments.map { (artist, sweep) ->
                    Triple(artist, startAngle, sweep).also { startAngle += sweep }
                }
            }
        }

    val segmentColors =
        remember(segmentData.size) {
            createDistinctArtistColors(
                seedColor = WatchDogsTokens.CtOsCyan,
                count = segmentData.size,
            )
        }

    Row(
        modifier = modifier
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(120.dp)
                    .drawWithCache {
                        val strokeWidth = size.width * 0.18f
                        val inset = strokeWidth / 2f
                        val arcRect =
                            Rect(
                                left = inset,
                                top = inset,
                                right = size.width - inset,
                                bottom = size.height - inset,
                            )
                        onDrawBehind {
                            segmentData.forEachIndexed { i, (_, startAngle, sweep) ->
                                val gapDeg = if (segmentData.size > 1) 2f else 0f
                                drawArc(
                                    color = segmentColors[i % segmentColors.size],
                                    startAngle = startAngle + gapDeg / 2f,
                                    sweepAngle = (sweep - gapDeg).coerceAtLeast(0f),
                                    useCenter = false,
                                    topLeft = arcRect.topLeft,
                                    size = Size(arcRect.width, arcRect.height),
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                                )
                            }
                        }
                    },
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f),
        ) {
            segmentData.forEachIndexed { i, (artist, _, sweep) ->
                val percentage = (sweep / 360f * 100).toInt()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(segmentColors[i % segmentColors.size]),
                    )
                    Text(
                        text = artist.artist.name,
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        color = WatchDogsTokens.HudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "$percentage%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = makeTimeString(displayTotalTime) ?: "-",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
            Text(
                text = stringResource(R.string.stats_total_time_listened).uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }
    }
}

private fun createDistinctArtistColors(
    seedColor: Color,
    count: Int,
): List<Color> {
    if (count <= 0) return emptyList()

    val seedHsv = FloatArray(3)
    AndroidColor.colorToHSV(seedColor.toArgb(), seedHsv)
    val saturation = seedHsv[1].coerceAtLeast(0.62f)
    val brightness = seedHsv[2].coerceIn(0.68f, 0.88f)
    val hueStep = 360f / count

    return List(count) { index ->
        Color.hsv(
            hue = (seedHsv[0] + hueStep * index) % 360f,
            saturation = saturation,
            value = brightness,
        )
    }
}

@Composable
private fun ListeningByDayChart(
    slots: List<ListeningBySlot>,
    currentDayOfWeek: Int,
    modifier: Modifier = Modifier,
) {
    val dayLabels =
        listOf(
            R.string.day_sun,
            R.string.day_mon,
            R.string.day_tue,
            R.string.day_wed,
            R.string.day_thu,
            R.string.day_fri,
            R.string.day_sat,
        )
    val slotMap = remember(slots) { slots.associateBy { it.slot } }
    val maxTime = remember(slots) { slots.maxOfOrNull { it.timeListened } ?: 1L }

    Column(
        modifier = modifier
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(12.dp),
    ) {
        Text(
            text = stringResource(R.string.stats_listening_by_day).uppercase(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = WatchDogsTokens.DedSecMint,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            for (day in 0..6) {
                val time = slotMap[day]?.timeListened ?: 0L
                val fraction = time.toFloat() / maxTime
                val barColor = if (day == currentDayOfWeek) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderSubtle
                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = tween(400),
                    label = "bar_$day",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(72.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height((72 * animatedFraction).dp.coerceAtLeast(2.dp))
                                .background(barColor),
                        )
                    }
                    Text(
                        text = stringResource(dayLabels[day]).uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = if (day == currentDayOfWeek) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                        fontWeight = if (day == currentDayOfWeek) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningByHourChart(
    slots: List<ListeningBySlot>,
    modifier: Modifier = Modifier,
) {
    val slotMap = remember(slots) { slots.associateBy { it.slot } }
    val maxTime = remember(slots) { slots.maxOfOrNull { it.timeListened } ?: 1L }
    val peakSlot = remember(slots) { slots.maxByOrNull { it.timeListened }?.slot }

    val peakLabel =
        remember(peakSlot) {
            val formatter = DateTimeFormatter.ofPattern("ha")
            peakSlot?.let { LocalTime.of(it, 0).format(formatter) }
        }
    val timeLabels =
        remember {
            val formatter = DateTimeFormatter.ofPattern("ha")
            listOf(0, 6, 12, 18, 0).map { hour ->
                LocalTime.of(hour, 0).format(formatter)
            }
        }

    Column(
        modifier = modifier
            .background(WatchDogsTokens.PanelFill)
            .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.stats_listening_by_hour).uppercase(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.DedSecMint,
            )
            if (peakLabel != null) {
                Text(
                    text = stringResource(R.string.stats_peak_hour, peakLabel).uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            for (hour in 0..23) {
                val time = slotMap[hour]?.timeListened ?: 0L
                val fraction = time.toFloat() / maxTime
                val isPeak = hour == peakSlot
                val barColor = if (isPeak) WatchDogsTokens.CtOsCyan else WatchDogsTokens.BorderSubtle.copy(alpha = 0.5f + fraction * 0.5f)
                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = tween(400),
                    label = "hour_$hour",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((48 * animatedFraction).dp.coerceAtLeast(2.dp))
                            .background(barColor),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            timeLabels.forEach { label ->
                Text(
                    text = label.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
            }
        }
    }
}

enum class OptionStats { WEEKS, MONTHS, YEARS, CONTINUOUS }
