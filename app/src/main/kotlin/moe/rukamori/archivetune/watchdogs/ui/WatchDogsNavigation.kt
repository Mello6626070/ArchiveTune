package moe.rukamori.archivetune.watchdogs.ui

/**
 * Top-level destinations in the functional music player navigation strip and Player route.
 */
enum class WatchDogsDestination(
    val label: String,
    val isPrimaryTab: Boolean,
) {
    HUB("Hub", true),
    DISCOVER("Discover", true),
    SEARCH("Search", true),
    LIBRARY("Library", true),
    PLAYER("Player", false),
    ;

    companion object {
        val primaryTabs: List<WatchDogsDestination> = entries.filter { it.isPrimaryTab }
    }
}

fun shouldShowMiniPlayer(
    destination: WatchDogsDestination,
    hasActiveTrack: Boolean,
): Boolean =
    hasActiveTrack &&
        destination != WatchDogsDestination.HUB &&
        destination != WatchDogsDestination.PLAYER

/**
 * Category modes rendered in Library and legacy browser views.
 */
enum class BrowserCategory(val title: String, val tag: String) {
    ALL_SONGS("All Songs", "INDEX"),
    ALBUMS("Albums", "DISC"),
    ARTISTS("Artists", "NODES"),
    FOLDERS("Folders", "FS"),
    PLAYLISTS("Playlists", "M3U8"),
    DOWNLOADS("Downloads", "OFFLINE"),
    YT_FEED("YT Feed", "STREAM"),
}

/**
 * Navigation state with an explicit back stack across app destinations.
 */
data class WatchDogsNavState(
    val destination: WatchDogsDestination = WatchDogsDestination.HUB,
    val backStack: List<WatchDogsDestination> = emptyList(),
) {
    fun navigateTo(
        target: WatchDogsDestination,
        isDualPane: Boolean = false,
    ): WatchDogsNavState {
        val resolved =
            if (isDualPane && target == WatchDogsDestination.PLAYER) {
                if (destination == WatchDogsDestination.HUB) {
                    WatchDogsDestination.DISCOVER
                } else {
                    destination
                }
            } else {
                target
            }
        if (resolved == destination) return this
        val nextStack = (backStack + destination).takeLast(16)
        return copy(destination = resolved, backStack = nextStack)
    }

    fun popDestination(): WatchDogsNavState? {
        val previous = backStack.lastOrNull() ?: return null
        return copy(destination = previous, backStack = backStack.dropLast(1))
    }

    fun resetToHome(): WatchDogsNavState = WatchDogsNavState()
}

/**
 * Discrete step taken when handling in-app back navigation.
 */
enum class WatchDogsBackAction {
    CLOSE_SYSTEM_ROUTE,
    CLOSE_TOGETHER,
    CLOSE_SETTINGS,
    CLOSE_DRAWER,
    CLOSE_RECOGNITION,
    CLOSE_DETAIL,
    CLOSE_PLAYLIST,
    COLLAPSE_PLAYLIST_CREATOR,
    CLEAR_BROWSER_FILTER,
    CLEAR_SEARCH_QUERY,
    COLLAPSE_SEARCH,
    POP_DESTINATION,
    FALLBACK_TO_HUB,
}

enum class WatchDogsOverlayMode {
    NONE,
    SETTINGS,
    TOGETHER,
}

enum class FooterSelectAction {
    ACTIVATE_HUB_NODE,
    TOGGLE_SEARCH,
    TOGGLE_PLAYLIST_CREATOR,
    TOGGLE_QUEUE_DRAWER,
}

fun resolveFooterSelectAction(
    destination: WatchDogsDestination,
    isPlaylistsRoot: Boolean = false,
): FooterSelectAction =
    when (destination) {
        WatchDogsDestination.HUB,
        WatchDogsDestination.DISCOVER,
        -> FooterSelectAction.ACTIVATE_HUB_NODE
        WatchDogsDestination.SEARCH -> FooterSelectAction.TOGGLE_SEARCH
        WatchDogsDestination.LIBRARY ->
            if (isPlaylistsRoot) FooterSelectAction.TOGGLE_PLAYLIST_CREATOR else FooterSelectAction.TOGGLE_SEARCH
        WatchDogsDestination.PLAYER -> FooterSelectAction.TOGGLE_QUEUE_DRAWER
    }

/**
 * Resolves the next back-navigation step, or null when already at the root Hub screen.
 */
fun resolveBackAction(
    navState: WatchDogsNavState,
    isDualPane: Boolean,
    hasVisibleDrawer: Boolean,
    hasSelectedPlaylist: Boolean,
    hasBrowserFilter: Boolean,
    hasSearchQuery: Boolean,
    hasExpandedSearch: Boolean = false,
    hasCreatingPlaylist: Boolean = false,
    hasSystemRoute: Boolean = false,
    hasDetailView: Boolean = false,
    hasRecognitionMode: Boolean = false,
    overlayMode: WatchDogsOverlayMode = WatchDogsOverlayMode.NONE,
): WatchDogsBackAction? {
    if (hasSystemRoute) return WatchDogsBackAction.CLOSE_SYSTEM_ROUTE
    if (overlayMode == WatchDogsOverlayMode.TOGETHER) return WatchDogsBackAction.CLOSE_TOGETHER
    if (overlayMode == WatchDogsOverlayMode.SETTINGS) return WatchDogsBackAction.CLOSE_SETTINGS
    if (hasVisibleDrawer) return WatchDogsBackAction.CLOSE_DRAWER
    if (hasRecognitionMode && navState.destination == WatchDogsDestination.SEARCH) {
        return WatchDogsBackAction.CLOSE_RECOGNITION
    }
    if (hasDetailView) return WatchDogsBackAction.CLOSE_DETAIL

    val isBrowserVisible =
        navState.destination == WatchDogsDestination.LIBRARY ||
            navState.destination == WatchDogsDestination.SEARCH ||
            (isDualPane && navState.destination != WatchDogsDestination.HUB && navState.destination != WatchDogsDestination.DISCOVER)
    if (isBrowserVisible) {
        if (hasSelectedPlaylist) return WatchDogsBackAction.CLOSE_PLAYLIST
        if (hasCreatingPlaylist) return WatchDogsBackAction.COLLAPSE_PLAYLIST_CREATOR
        if (hasBrowserFilter) return WatchDogsBackAction.CLEAR_BROWSER_FILTER
        if (hasSearchQuery) return WatchDogsBackAction.CLEAR_SEARCH_QUERY
        if (hasExpandedSearch) return WatchDogsBackAction.COLLAPSE_SEARCH
    }

    if (navState.backStack.isNotEmpty()) return WatchDogsBackAction.POP_DESTINATION
    if (navState.destination != WatchDogsDestination.HUB) return WatchDogsBackAction.FALLBACK_TO_HUB
    return null
}

fun WatchDogsNavState.canNavigateBack(
    isDualPane: Boolean,
    hasVisibleDrawer: Boolean,
    hasSelectedPlaylist: Boolean,
    hasBrowserFilter: Boolean,
    hasSearchQuery: Boolean,
    hasExpandedSearch: Boolean = false,
    hasCreatingPlaylist: Boolean = false,
    hasSystemRoute: Boolean = false,
    hasDetailView: Boolean = false,
    hasRecognitionMode: Boolean = false,
    overlayMode: WatchDogsOverlayMode = WatchDogsOverlayMode.NONE,
): Boolean =
    resolveBackAction(
        navState = this,
        isDualPane = isDualPane,
        hasVisibleDrawer = hasVisibleDrawer,
        hasSelectedPlaylist = hasSelectedPlaylist,
        hasBrowserFilter = hasBrowserFilter,
        hasSearchQuery = hasSearchQuery,
        hasExpandedSearch = hasExpandedSearch,
        hasCreatingPlaylist = hasCreatingPlaylist,
        hasSystemRoute = hasSystemRoute,
        hasDetailView = hasDetailView,
        hasRecognitionMode = hasRecognitionMode,
        overlayMode = overlayMode,
    ) != null

sealed interface InterceptedSystemRoute {
    data class Album(val albumId: String) : InterceptedSystemRoute
    data class Artist(val artistId: String) : InterceptedSystemRoute
    data class Playlist(val playlistId: String, val isLocal: Boolean) : InterceptedSystemRoute
    data class Podcast(val browseId: String) : InterceptedSystemRoute
    data object MusicRecognition : InterceptedSystemRoute
    data object Dismiss : InterceptedSystemRoute
    data object Idle : InterceptedSystemRoute
    data object SystemOverlay : InterceptedSystemRoute
}

fun resolveInterceptedSystemRoute(
    route: String?,
    albumId: String? = null,
    artistId: String? = null,
    playlistId: String? = null,
    browseId: String? = null,
): InterceptedSystemRoute =
    when (route) {
        "album/{albumId}" ->
            albumId?.takeIf { it.isNotBlank() }?.let(InterceptedSystemRoute::Album)
                ?: InterceptedSystemRoute.Dismiss

        "artist/{artistId}" ->
            artistId?.takeIf { it.isNotBlank() }?.let(InterceptedSystemRoute::Artist)
                ?: InterceptedSystemRoute.Dismiss

        "online_playlist/{playlistId}" ->
            playlistId?.takeIf { it.isNotBlank() }?.let { InterceptedSystemRoute.Playlist(it, isLocal = false) }
                ?: InterceptedSystemRoute.Dismiss

        "local_playlist/{playlistId}" ->
            playlistId?.takeIf { it.isNotBlank() }?.let { InterceptedSystemRoute.Playlist(it, isLocal = true) }
                ?: InterceptedSystemRoute.Dismiss

        moe.rukamori.archivetune.ui.screens.podcast.PodcastRoute ->
            browseId?.takeIf { it.isNotBlank() }?.let(InterceptedSystemRoute::Podcast)
                ?: InterceptedSystemRoute.Dismiss

        moe.rukamori.archivetune.musicrecognition.MusicRecognitionRoute ->
            InterceptedSystemRoute.MusicRecognition

        null,
        "watchdogs_idle",
        -> InterceptedSystemRoute.Idle

        else -> InterceptedSystemRoute.SystemOverlay
    }

