package moe.rukamori.archivetune.watchdogs.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsNavigationTest {

    @Test
    fun primaryTabs_matchFourFunctionalDestinationsAndMiniPlayerVisibility() {
        assertEquals(
            listOf(
                WatchDogsDestination.HUB,
                WatchDogsDestination.DISCOVER,
                WatchDogsDestination.SEARCH,
                WatchDogsDestination.LIBRARY,
            ),
            WatchDogsDestination.primaryTabs,
        )

        assertFalse(shouldShowMiniPlayer(WatchDogsDestination.HUB, hasActiveTrack = true))
        assertFalse(shouldShowMiniPlayer(WatchDogsDestination.PLAYER, hasActiveTrack = true))
        assertTrue(shouldShowMiniPlayer(WatchDogsDestination.DISCOVER, hasActiveTrack = true))
        assertTrue(shouldShowMiniPlayer(WatchDogsDestination.SEARCH, hasActiveTrack = true))
        assertTrue(shouldShowMiniPlayer(WatchDogsDestination.LIBRARY, hasActiveTrack = true))

        assertFalse(shouldShowMiniPlayer(WatchDogsDestination.DISCOVER, hasActiveTrack = false))
        assertFalse(shouldShowMiniPlayer(WatchDogsDestination.SEARCH, hasActiveTrack = false))
        assertFalse(shouldShowMiniPlayer(WatchDogsDestination.LIBRARY, hasActiveTrack = false))
    }

    @Test
    fun navigateTo_pushesPreviousDestinationAndIgnoresSameDestination() {
        val root = WatchDogsNavState()
        val atDiscover = root.navigateTo(WatchDogsDestination.DISCOVER)
        assertEquals(WatchDogsDestination.DISCOVER, atDiscover.destination)
        assertEquals(listOf(WatchDogsDestination.HUB), atDiscover.backStack)

        val stillAtDiscover = atDiscover.navigateTo(WatchDogsDestination.DISCOVER)
        assertEquals(atDiscover, stillAtDiscover)

        val atLibrary = atDiscover.navigateTo(WatchDogsDestination.LIBRARY)
        assertEquals(WatchDogsDestination.LIBRARY, atLibrary.destination)
        assertEquals(listOf(WatchDogsDestination.HUB, WatchDogsDestination.DISCOVER), atLibrary.backStack)

        val atPlayer = atLibrary.navigateTo(WatchDogsDestination.PLAYER)
        assertEquals(WatchDogsDestination.PLAYER, atPlayer.destination)
        assertEquals(
            listOf(WatchDogsDestination.HUB, WatchDogsDestination.DISCOVER, WatchDogsDestination.LIBRARY),
            atPlayer.backStack,
        )
    }

    @Test
    fun navigateTo_inDualPaneMapsPlayerToDiscoverAtHubAndPreservesActiveTab() {
        val root = WatchDogsNavState()
        val fromHub = root.navigateTo(WatchDogsDestination.PLAYER, isDualPane = true)
        assertEquals(WatchDogsDestination.DISCOVER, fromHub.destination)
        assertEquals(listOf(WatchDogsDestination.HUB), fromHub.backStack)

        val fromSearch = WatchDogsNavState(destination = WatchDogsDestination.SEARCH)
        val preservedSearch = fromSearch.navigateTo(WatchDogsDestination.PLAYER, isDualPane = true)
        assertEquals(WatchDogsDestination.SEARCH, preservedSearch.destination)
    }

    @Test
    fun resolveBackAction_prioritizesVisibleOverlayThenSubViewThenHistory() {
        val nav = WatchDogsNavState()
            .navigateTo(WatchDogsDestination.LIBRARY)
            .navigateTo(WatchDogsDestination.PLAYER)

        // 1. System overlay first
        assertEquals(
            WatchDogsBackAction.CLOSE_SYSTEM_ROUTE,
            resolveBackAction(
                navState = nav,
                isDualPane = false,
                hasVisibleDrawer = true,
                hasSelectedPlaylist = true,
                hasBrowserFilter = true,
                hasSearchQuery = true,
                hasSystemRoute = true,
            ),
        )

        // 2. Drawer visible on Player -> close drawer
        assertEquals(
            WatchDogsBackAction.CLOSE_DRAWER,
            resolveBackAction(
                navState = nav,
                isDualPane = false,
                hasVisibleDrawer = true,
                hasSelectedPlaylist = true,
                hasBrowserFilter = true,
                hasSearchQuery = true,
            ),
        )

        // 3. Pop Player -> Library (even though playlist/filter exist underneath)
        assertEquals(
            WatchDogsBackAction.POP_DESTINATION,
            resolveBackAction(
                navState = nav,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = true,
                hasBrowserFilter = true,
                hasSearchQuery = true,
            ),
        )

        val backAtLibrary = nav.popDestination()!!
        assertEquals(WatchDogsDestination.LIBRARY, backAtLibrary.destination)

        // 4. On Library -> close playlist, then filter, then search, then pop to Hub
        assertEquals(
            WatchDogsBackAction.CLOSE_PLAYLIST,
            resolveBackAction(
                navState = backAtLibrary,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = true,
                hasBrowserFilter = true,
                hasSearchQuery = true,
            ),
        )
        assertEquals(
            WatchDogsBackAction.CLEAR_BROWSER_FILTER,
            resolveBackAction(
                navState = backAtLibrary,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = true,
                hasSearchQuery = true,
            ),
        )
        assertEquals(
            WatchDogsBackAction.CLEAR_SEARCH_QUERY,
            resolveBackAction(
                navState = backAtLibrary,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = true,
            ),
        )
        assertEquals(
            WatchDogsBackAction.POP_DESTINATION,
            resolveBackAction(
                navState = backAtLibrary,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = false,
            ),
        )

        // 5. On Search -> clear query and collapse search before popping
        val atSearch = WatchDogsNavState().navigateTo(WatchDogsDestination.SEARCH)
        assertEquals(
            WatchDogsBackAction.CLEAR_SEARCH_QUERY,
            resolveBackAction(
                navState = atSearch,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = true,
                hasExpandedSearch = true,
            ),
        )
        assertEquals(
            WatchDogsBackAction.COLLAPSE_SEARCH,
            resolveBackAction(
                navState = atSearch,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = false,
                hasExpandedSearch = true,
            ),
        )

        val backAtHub = backAtLibrary.popDestination()!!
        assertEquals(WatchDogsDestination.HUB, backAtHub.destination)
        assertNull(
            resolveBackAction(
                navState = backAtHub,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = false,
            ),
        )
    }

    @Test
    fun resolveBackAction_whenNonHubWithoutHistory_returnsToHub() {
        val orphanPlayer = WatchDogsNavState(
            destination = WatchDogsDestination.PLAYER,
            backStack = emptyList(),
        )
        assertEquals(
            WatchDogsBackAction.FALLBACK_TO_HUB,
            resolveBackAction(
                navState = orphanPlayer,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = false,
            ),
        )
        assertTrue(orphanPlayer.canNavigateBack(isDualPane = false, hasVisibleDrawer = false, hasSelectedPlaylist = false, hasBrowserFilter = false, hasSearchQuery = false))
        assertFalse(WatchDogsNavState().canNavigateBack(isDualPane = false, hasVisibleDrawer = false, hasSelectedPlaylist = false, hasBrowserFilter = false, hasSearchQuery = false))
    }

    @Test
    fun resolveBackAction_collapsesPlaylistCreatorAndExpandedSearchBeforePopping() {
        val atLibrary = WatchDogsNavState().navigateTo(WatchDogsDestination.LIBRARY)

        assertEquals(
            WatchDogsBackAction.COLLAPSE_PLAYLIST_CREATOR,
            resolveBackAction(
                navState = atLibrary,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = false,
                hasExpandedSearch = true,
                hasCreatingPlaylist = true,
            ),
        )

        assertEquals(
            WatchDogsBackAction.COLLAPSE_SEARCH,
            resolveBackAction(
                navState = atLibrary,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = false,
                hasExpandedSearch = true,
                hasCreatingPlaylist = false,
            ),
        )
    }

    @Test
    fun resolveBackAction_prioritizesRecognitionModeAndDetailView() {
        val atSearch = WatchDogsNavState().navigateTo(WatchDogsDestination.SEARCH)
        assertEquals(
            WatchDogsBackAction.CLOSE_RECOGNITION,
            resolveBackAction(
                navState = atSearch,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = true,
                hasDetailView = true,
                hasRecognitionMode = true,
            ),
        )
        assertEquals(
            WatchDogsBackAction.CLOSE_DETAIL,
            resolveBackAction(
                navState = atSearch,
                isDualPane = false,
                hasVisibleDrawer = false,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = true,
                hasDetailView = true,
                hasRecognitionMode = false,
            ),
        )
        assertEquals(
            WatchDogsBackAction.CLOSE_TOGETHER,
            resolveBackAction(
                navState = atSearch,
                isDualPane = false,
                hasVisibleDrawer = true,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = true,
                hasDetailView = true,
                hasRecognitionMode = true,
                overlayMode = WatchDogsOverlayMode.TOGETHER,
            ),
        )
        assertEquals(
            WatchDogsBackAction.CLOSE_SETTINGS,
            resolveBackAction(
                navState = atSearch,
                isDualPane = false,
                hasVisibleDrawer = true,
                hasSelectedPlaylist = false,
                hasBrowserFilter = false,
                hasSearchQuery = true,
                hasDetailView = true,
                hasRecognitionMode = true,
                overlayMode = WatchDogsOverlayMode.SETTINGS,
            ),
        )
    }
}
