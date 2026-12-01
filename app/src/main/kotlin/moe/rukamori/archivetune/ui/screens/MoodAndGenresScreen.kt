/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.screens

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.innertube.models.BrowseEndpoint
import moe.rukamori.archivetune.ui.component.shimmer.ShimmerHost
import moe.rukamori.archivetune.ui.component.shimmer.TextPlaceholder
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.viewmodels.MoodAndGenresViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.WatchDogsSubScreenHeader
import moe.rukamori.archivetune.watchdogs.ui.components.selectWatchDogsMoodAccent
import moe.rukamori.archivetune.watchdogs.ui.screens.buildMoodGenreBrowseRoute
import java.util.concurrent.ConcurrentHashMap

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MoodAndGenresScreen(
    navController: NavController,
    viewModel: MoodAndGenresViewModel = hiltViewModel(),
) {
    val moodAndGenres by viewModel.moodAndGenres.collectAsState()
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val bottomPadding = with(density) { windowInsets.getBottom(this).toDp() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            gridState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(WatchDogsTokens.SlateCanvas),
    ) {
        WatchDogsSubScreenHeader(
            title = stringResource(R.string.mood_and_genres),
            tag = "CATEGORIES",
            onBack = navController::navigateUp,
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding =
                PaddingValues(
                    start = 10.dp,
                    top = 10.dp,
                    end = 10.dp,
                    bottom = bottomPadding + 10.dp,
                ),
        ) {
            if (moodAndGenres == null) {
                items(
                    count = 12,
                    key = { index -> "mood_genres_shimmer_$index" },
                    contentType = { "mood_genres_shimmer" },
                ) {
                    ShimmerHost {
                        TextPlaceholder(
                            height = MoodAndGenresButtonHeight,
                            shape = MoodAndGenresButtonShape,
                        )
                    }
                }
            } else {
                items(
                    items = moodAndGenres.orEmpty(),
                    key = { item -> "${item.title}:${item.endpoint.browseId}:${item.endpoint.params}" },
                    contentType = { "mood_genres_item" },
                ) { item ->
                    MoodAndGenresButton(
                        title = item.title,
                        stripeColor = item.stripeColor,
                        endpoint = item.endpoint,
                        onClick = {
                            navController.navigate(buildMoodGenreBrowseRoute(item.endpoint))
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
fun MoodAndGenresButton(
    title: String,
    stripeColor: Long,
    endpoint: BrowseEndpoint? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = selectWatchDogsMoodAccent(stripeColor)
    val artworkUrl = rememberMoodAndGenresArtworkUrl(endpoint)
    val artworkModel = rememberMoodAndGenresArtworkModel(endpoint = endpoint, artworkUrl = artworkUrl)

    Row(
        modifier =
            modifier
                .height(MoodAndGenresButtonHeight)
                .clip(MoodAndGenresButtonShape)
                .background(WatchDogsTokens.PanelFill)
                .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke, MoodAndGenresButtonShape)
                .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor),
        )
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "CATEGORY",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                    maxLines = 1,
                )
                Text(
                    text = title.uppercase(),
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = WatchDogsTokens.HudWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier =
                    Modifier
                        .size(MoodAndGenresCoverSize)
                        .clip(MoodAndGenresCoverShape)
                        .background(WatchDogsTokens.PanelElevatedFill)
                        .border(WatchDogsTokens.PanelBorderWidth, WatchDogsTokens.BorderStroke, MoodAndGenresCoverShape),
                contentAlignment = Alignment.Center,
            ) {
                if (artworkModel != null) {
                    AsyncImage(
                        model = artworkModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = "//",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberMoodAndGenresArtworkUrl(endpoint: BrowseEndpoint?): String? {
    endpoint ?: return null
    val context = LocalContext.current

    val cacheKey = buildMoodAndGenresArtworkCacheKey(endpoint)
    val cachedEntry = moodAndGenresArtworkCache[cacheKey]
    val cachedArtwork =
        cachedEntry
            ?.takeIf { isMoodAndGenresArtworkFresh(it.cachedAt) }
            ?.url

    if (cachedEntry != null && cachedArtwork == null) {
        moodAndGenresArtworkCache.remove(cacheKey, cachedEntry)
    }

    val artworkUrl by
        produceState(
            initialValue = cachedArtwork,
            key1 = cacheKey,
            key2 = cachedArtwork,
        ) {
            if (cachedArtwork != null) {
                value = cachedArtwork
                return@produceState
            }

            // Clear a previously remembered value before resolving an expired entry.
            value = null

            val persistedEntry =
                withContext(Dispatchers.IO) {
                    val sharedPrefs =
                        context.getSharedPreferences(
                            MoodAndGenresArtworkPreferencesName,
                            Context.MODE_PRIVATE,
                        )
                    val encodedEntry = sharedPrefs.getString(cacheKey, null)
                    val entry = decodeMoodAndGenresArtworkCacheEntry(encodedEntry)
                    if (entry != null && isMoodAndGenresArtworkFresh(entry.cachedAt)) {
                        entry
                    } else {
                        if (encodedEntry != null) {
                            sharedPrefs.edit().remove(cacheKey).apply()
                        }
                        null
                    }
                }

            if (persistedEntry != null) {
                moodAndGenresArtworkCache[cacheKey] = persistedEntry
                value = persistedEntry.url
                return@produceState
            }

            val resolvedArtwork =
                withContext(Dispatchers.IO) {
                    YouTube.browse(endpoint.browseId, endpoint.params).getOrNull()?.thumbnail
                }

            if (!resolvedArtwork.isNullOrBlank()) {
                val resolvedEntry =
                    MoodAndGenresArtworkCacheEntry(
                        url = resolvedArtwork,
                        cachedAt = System.currentTimeMillis(),
                    )
                withContext(Dispatchers.IO) {
                    context
                        .getSharedPreferences(
                            MoodAndGenresArtworkPreferencesName,
                            Context.MODE_PRIVATE,
                        ).edit()
                        .putString(cacheKey, resolvedEntry.encode())
                        .apply()
                }
                moodAndGenresArtworkCache[cacheKey] = resolvedEntry
                value = resolvedEntry.url
            }
        }

    return artworkUrl
}

@Composable
private fun rememberMoodAndGenresArtworkModel(
    endpoint: BrowseEndpoint?,
    artworkUrl: String?,
): ImageRequest? {
    if (artworkUrl.isNullOrBlank()) return null

    val context = LocalContext.current
    val requestSizePx = with(LocalDensity.current) { MoodAndGenresArtworkRequestSize.roundToPx() }
    val imageCacheKey =
        remember(endpoint, artworkUrl) {
            val endpointKey = endpoint?.let(::buildMoodAndGenresArtworkCacheKey).orEmpty()
            "mood_and_genres:$endpointKey:$artworkUrl"
        }

    return remember(context, artworkUrl, imageCacheKey, requestSizePx) {
        ImageRequest
            .Builder(context)
            .data(artworkUrl)
            .memoryCacheKey(imageCacheKey)
            .diskCacheKey(imageCacheKey)
            .diskCachePolicy(CachePolicy.ENABLED)
            .size(requestSizePx)
            .build()
    }
}

private fun buildMoodAndGenresArtworkCacheKey(endpoint: BrowseEndpoint): String = "${endpoint.browseId}:${endpoint.params.orEmpty()}"

private data class MoodAndGenresArtworkCacheEntry(
    val url: String,
    val cachedAt: Long,
) {
    fun encode(): String = "$url|$cachedAt"
}

private fun decodeMoodAndGenresArtworkCacheEntry(encodedEntry: String?): MoodAndGenresArtworkCacheEntry? {
    if (encodedEntry == null) return null
    val separatorIndex = encodedEntry.lastIndexOf('|')
    if (separatorIndex <= 0 || separatorIndex == encodedEntry.lastIndex) return null

    val url = encodedEntry.substring(0, separatorIndex)
    val cachedAt = encodedEntry.substring(separatorIndex + 1).toLongOrNull() ?: return null
    return url
        .takeIf(String::isNotBlank)
        ?.let { MoodAndGenresArtworkCacheEntry(url = it, cachedAt = cachedAt) }
}

private fun isMoodAndGenresArtworkFresh(
    cachedAt: Long,
    now: Long = System.currentTimeMillis(),
): Boolean {
    val age = now - cachedAt
    return cachedAt > 0L && age in 0..MoodAndGenresArtworkTtlMs
}

private const val MoodAndGenresArtworkPreferencesName = "mood_genre_artwork_cache"
private const val MoodAndGenresArtworkTtlMs = 7L * 24 * 60 * 60 * 1000

private val moodAndGenresArtworkCache = ConcurrentHashMap<String, MoodAndGenresArtworkCacheEntry>()

private val MoodAndGenresButtonShape = RoundedCornerShape(0.dp)
private val MoodAndGenresCoverShape = RoundedCornerShape(0.dp)
private val MoodAndGenresCoverSize = 48.dp
private val MoodAndGenresArtworkRequestSize = 80.dp

val MoodAndGenresButtonHeight = 72.dp
