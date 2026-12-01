/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import moe.rukamori.archivetune.aicontentfilter.FilterAiContentUseCase
import moe.rukamori.archivetune.aicontentfilter.LoadAiContentFilterPolicyUseCase
import moe.rukamori.archivetune.constants.HideExplicitKey
import moe.rukamori.archivetune.constants.HideVideoKey
import moe.rukamori.archivetune.db.MusicDatabase
import moe.rukamori.archivetune.extensions.filterBlockedArtists
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.innertube.pages.BrowseResult
import moe.rukamori.archivetune.utils.dataStore
import moe.rukamori.archivetune.utils.get
import moe.rukamori.archivetune.utils.reportException
import javax.inject.Inject

sealed interface YouTubeBrowseUiState {
    data object Loading : YouTubeBrowseUiState

    data class Content(
        val result: BrowseResult,
    ) : YouTubeBrowseUiState

    data class Empty(
        val title: String?,
    ) : YouTubeBrowseUiState

    data class Error(
        val message: String?,
    ) : YouTubeBrowseUiState
}

fun sanitizeBrowseParams(rawParams: String?): String? =
    rawParams
        ?.trim()
        ?.takeIf { it.isNotEmpty() && it != "null" }

fun resolveYouTubeBrowseUiState(
    result: BrowseResult?,
    isLoading: Boolean,
    errorMessage: String?,
): YouTubeBrowseUiState =
    when {
        isLoading && result == null -> YouTubeBrowseUiState.Loading
        errorMessage != null && result == null -> YouTubeBrowseUiState.Error(errorMessage)
        result != null && result.items.none { it.items.isNotEmpty() } -> YouTubeBrowseUiState.Empty(result.title)
        result != null -> YouTubeBrowseUiState.Content(result)
        else -> YouTubeBrowseUiState.Loading
    }

@HiltViewModel
class YouTubeBrowseViewModel
    @Inject
    constructor(
        @ApplicationContext val context: Context,
        private val database: MusicDatabase,
        savedStateHandle: SavedStateHandle,
        private val loadAiContentFilterPolicy: LoadAiContentFilterPolicyUseCase,
        private val filterAiContent: FilterAiContentUseCase,
    ) : ViewModel() {
        private val browseId = savedStateHandle.get<String>("browseId")!!
        private val params = sanitizeBrowseParams(savedStateHandle.get<String>("params"))

        val result = MutableStateFlow<BrowseResult?>(null)
        private val isLoading = MutableStateFlow(true)
        private val errorMessage = MutableStateFlow<String?>(null)

        val uiState: StateFlow<YouTubeBrowseUiState> =
            combine(result, isLoading, errorMessage) { browseResult, loading, error ->
                resolveYouTubeBrowseUiState(browseResult, loading, error)
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = YouTubeBrowseUiState.Loading,
            )

        init {
            loadBrowse()
        }

        fun retry() {
            loadBrowse()
        }

        private fun loadBrowse() {
            viewModelScope.launch {
                isLoading.value = true
                errorMessage.value = null
                YouTube
                    .browse(browseId, params)
                    .onSuccess {
                        val hideVideo = context.dataStore.get(HideVideoKey, false)
                        val aiContentFilterPolicy = loadAiContentFilterPolicy()
                        val contentFilteredResult =
                            it
                                .filterExplicit(context.dataStore.get(HideExplicitKey, false))
                                .filterVideo(hideVideo)
                                .filterBlockedArtists(database.getBlockedArtistIds().toSet())
                        result.value =
                            contentFilteredResult.copy(
                                items =
                                    contentFilteredResult.items.mapNotNull { section ->
                                        section
                                            .copy(items = filterAiContent(section.items, aiContentFilterPolicy))
                                            .takeIf { filteredSection -> filteredSection.items.isNotEmpty() }
                                    },
                            )
                        isLoading.value = false
                    }.onFailure {
                        reportException(it)
                        errorMessage.value = it.localizedMessage ?: it.message ?: "Failed to load browse data"
                        isLoading.value = false
                    }
            }
        }
    }
