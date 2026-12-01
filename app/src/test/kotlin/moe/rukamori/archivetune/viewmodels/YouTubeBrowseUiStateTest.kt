package moe.rukamori.archivetune.viewmodels

import moe.rukamori.archivetune.innertube.models.BrowseEndpoint
import moe.rukamori.archivetune.innertube.pages.BrowseResult
import moe.rukamori.archivetune.watchdogs.ui.screens.buildMoodGenreBrowseRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeBrowseUiStateTest {
    @Test
    fun sanitizeBrowseParams_treatsNullStringAndBlankAsNull() {
        assertNull(sanitizeBrowseParams(null))
        assertNull(sanitizeBrowseParams(""))
        assertNull(sanitizeBrowseParams("   "))
        assertNull(sanitizeBrowseParams("null"))
        assertEquals("ggMPOg1uX1JOQWZFeD", sanitizeBrowseParams("ggMPOg1uX1JOQWZFeD"))
    }

    @Test
    fun resolveYouTubeBrowseUiState_mapsLoadingEmptyErrorAndContent() {
        assertEquals(
            YouTubeBrowseUiState.Loading,
            resolveYouTubeBrowseUiState(
                result = null,
                isLoading = true,
                errorMessage = null,
            ),
        )

        assertEquals(
            YouTubeBrowseUiState.Error("Network error"),
            resolveYouTubeBrowseUiState(
                result = null,
                isLoading = false,
                errorMessage = "Network error",
            ),
        )

        assertEquals(
            YouTubeBrowseUiState.Empty("Focus"),
            resolveYouTubeBrowseUiState(
                result = BrowseResult(title = "Focus", items = emptyList()),
                isLoading = false,
                errorMessage = null,
            ),
        )

        val contentResult =
            BrowseResult(
                title = "Focus",
                items =
                    listOf(
                        BrowseResult.Item(
                            title = "Playlists",
                            items = emptyList(),
                        ),
                    ),
            )
        // A BrowseResult whose sections all have empty items resolves to Empty.
        assertEquals(
            YouTubeBrowseUiState.Empty("Focus"),
            resolveYouTubeBrowseUiState(
                result = contentResult,
                isLoading = false,
                errorMessage = null,
            ),
        )
    }

    @Test
    fun buildMoodGenreBrowseRoute_omitsNullParamsAndEncodesSpecialChars() {
        assertEquals(
            "youtube_browse/FEmusic_moods_and_genres_category",
            buildMoodGenreBrowseRoute(BrowseEndpoint("FEmusic_moods_and_genres_category", null)),
        )
        assertEquals(
            "youtube_browse/FEmusic_moods_and_genres_category?params=ggMPOg1u%2B1%3D",
            buildMoodGenreBrowseRoute(BrowseEndpoint("FEmusic_moods_and_genres_category", "ggMPOg1u+1=")),
        )
        assertTrue(
            !buildMoodGenreBrowseRoute(BrowseEndpoint("FEmusic_moods_and_genres_category", "   "))
                .contains("params="),
        )
    }
}
