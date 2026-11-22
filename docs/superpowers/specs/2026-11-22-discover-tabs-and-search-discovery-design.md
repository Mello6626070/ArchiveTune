# Discover sub-tabs and Search Explore / Suggestions HUD design

## 1. Overview and goals

This specification fixes the non-functional `Quick Picks`, `For You`, and `Charts` tabs on `DiscoverScreen` and adds the missing `Explore` and `Suggestions` views plus live query autocomplete to `SearchScreen` in the Watch Dogs HUD.

Core goals:
* Make each `DiscoverSubTab` (`Quick Picks`, `For You`, `Charts`) swap the entire feed content below `DiscoverHeaderBlock` to a distinct view backed by real YouTube Music and local database sources.
* Wire the `CHARTS` and `NEW RELEASES` bento tiles in `DiscoverScreen` to open the full `charts_screen` and `new_release` routes.
* Add an idle tab switcher (`Shortcuts`, `Explore`, `Suggestions`) to `SearchScreen` powered by `LoadSearchDiscoveryUseCase` and `SearchDiscoveryRepository`.
* Add live query autocomplete (`YouTube.searchSuggestions(query)` plus matching local `SearchHistory`) to `SearchScreen` while the user types a non-blank query.
* Keep all Watch Dogs HUD screens stateless and driven by mapped state flows in `WatchDogsBridgeViewModel` (`TrackEntity`, `AlbumSummary`, `ArtistSummary`, `PlaylistSummary`, and `MoodAndGenres.Item` / HUD mood models), with clear loading, retry, and offline fallback states.

## 2. DiscoverScreen sub-tab switching and bento actions

File: `app/src/main/kotlin/moe/rukamori/archivetune/watchdogs/ui/screens/DiscoverScreen.kt`

### 1. Sub-tab layout separation

When the user taps `Quick Picks`, `For You`, or `Charts` in `DiscoverHeaderBlock`, the `LazyColumn` resets its scroll offset to index 0 and renders only the sections assigned to that tab:

* **Quick Picks (`DiscoverSubTab.QUICK_PICKS`)**:
  * Renders `DiscoverBentoLauncherSection` (`SPEED DIAL`, `CHARTS`, `MOODS`, `NEW RELEASES`, `TOGETHER`, `RECOGNIZE`).
  * Tapping `SPEED DIAL` plays `quickPickTracks` (falling back to `ytFeedTracks` or `allSongs`).
  * Tapping `CHARTS` invokes `onOpenCharts` to navigate to the full `"charts_screen"` route.
  * Tapping `MOODS` invokes `onOpenMoods` to navigate to `Screens.MoodAndGenres.route`.
  * Tapping `NEW RELEASES` invokes `onOpenNewReleases` to navigate to the full `"new_release"` route.
  * Tapping `TOGETHER` invokes `onOpenTogether` to open `WatchDogsOverlayMode.TOGETHER`.
  * Tapping `RECOGNIZE` invokes `onOpenRecognize` to open `SearchScreen` in Audio ID mode.
  * Below the bento grid, renders `QUICK PICKS RADIO FEED` populated by `quickPickTracks` (from `LoadPersonalizedQuickPicksUseCase` + `YouTube.home()` quick picks + local fallback).

* **For You (`DiscoverSubTab.FOR_YOU`)**:
  * Omits the Quick Access bento launcher so the screen shifts directly to personalized mixes and albums.
  * Section 1 (`KEEP LISTENING & MIXES`): 2-column grid of `DiscoverMediaCard` items built from `ytFeedPlaylists`, `ytFeedAlbums`, local `playlists`, and `albums`.
  * Section 2 (`FOR YOU MIXES & FAVORITES`): playable `DiscoverTrackFeedRow` list populated by `forYouTracks` (forgotten favorites, high-affinity/most-played tracks, and personalized `ytFeedTracks` / `allSongs` fallback).
  * Section 3 (`FRESH DROPS`): horizontal or 2-column `AlbumSummary` cards from `newReleaseAlbums` (`YouTube.explore()`), with a `VIEW ALL >` header action invoking `onOpenNewReleases`.

* **Charts (`DiscoverSubTab.CHARTS`)**:
  * Omits the Quick Access bento launcher.
  * Header action row shows `TOP CHARTS & TRENDING` with a `FULL CHARTS >` button invoking `onOpenCharts`.
  * Section 1 (`RANKED TRACKS`): `DiscoverTrackFeedRow` list populated by `chartTracks` (songs from `YouTube.getChartsPage()` sections excluding `"Top music videos"`, falling back to `mostPlayedSongs` / `allSongs` when offline), showing an explicit `#01`, `#02`, ... rank badge in `WatchDogsTokens.CtOsCyan`.
  * Section 2 (`TOP MUSIC VIDEOS`): playable `DiscoverTrackFeedRow` list populated by `chartVideoTracks` when present in `ChartsPage`.

### 2. Loading and retry states

* `DiscoverScreen` accepts `isDiscoverLoading: Boolean`, `discoverError: String?`, and `onRetryDiscover: () -> Unit`.
* When a tab's backing remote data is loading and no fallback items exist yet, render a HUD status card (`SYNCING CTOS AUDIO FEED...`).
* When a fetch fails and no items are available, render a HUD error card with a `RETRY` button wired to `onRetryDiscover`.

## 3. SearchScreen Explore, Suggestions, and live autocomplete

File: `app/src/main/kotlin/moe/rukamori/archivetune/watchdogs/ui/screens/SearchScreen.kt`

### 1. Idle discovery tabs (`SearchIdleTab`)

When `query.isBlank()`, `SearchScreen` renders a 3-button Watch Dogs HUD tab bar directly below `SearchQueryTopBar`:

* `SearchIdleTab.SHORTCUTS` (`"Shortcuts"`):
  * Renders `SearchIdleBentoContent` (the 7 shortcut bento tiles: `History`, `Moods`, `Stats`, `Charts`, `Online Stream Radio`, `Together`, `Most Played`, followed by `RECENT SEARCH QUERIES`).
* `SearchIdleTab.EXPLORE` (`"Explore"`):
  * Driven by `searchDiscoveryState` (`LoadSearchDiscoveryUseCase`).
  * Displays `MOODS & GENRES` as a 2-column grid of sharp `0.dp` HUD tiles with a `4.dp` left accent stripe derived from `selectWatchDogsMoodAccent(item.stripeColor)`. Tapping any tile invokes `onOpenMoodGenre(item.endpoint)`.
  * Displays `NEW RELEASE ALBUMS` as a 2-column grid of `AlbumSummary` cards from `trendingAlbums` / `newReleaseAlbums` (tapping opens `onOpenAlbum`), plus quick-link buttons for `Charts` and `New Releases`.
* `SearchIdleTab.SUGGESTIONS` (`"Suggestions"`):
  * Driven by `searchDiscoveryState` (`LoadSearchDiscoveryUseCase`).
  * Displays `SUGGESTED SONGS` (playable `TrackEntity` rows invoking `onPlayTracks`), `SUGGESTED ARTISTS` (2-column `ArtistSummary` cards invoking `onOpenArtist`), and `TRENDING & TOP ALBUMS` (2-column `AlbumSummary` cards invoking `onOpenAlbum`).
  * Shows a HUD loading banner while `searchDiscoveryState.isLoading` is true, and an inline `RETRY` card if loading fails with empty content.

### 2. Live query autocomplete while typing

When `query.isNotBlank()` and `scope != SearchScope.LOCAL`:

* `WatchDogsBridgeViewModel` debounces `query` (200 ms) and fetches `YouTube.searchSuggestions(query)`, combining query strings with matching entries from `searchHistory` (distinct, capped to 8 items) into `querySuggestions: StateFlow<List<String>>`.
* `SearchScreen` renders a compact `SUGGESTIONS` strip directly below `SearchQueryTopBar` containing horizontal pill/box chips for each suggested query:
  * Tapping a chip body runs the search (`onQueryChange(suggestion)` + `onSubmitQuery(suggestion)`).
  * Tapping the trailing `↖` action fills the text field without dismissing keyboard focus (`onQueryChange(suggestion)`).

## 4. WatchDogsBridgeViewModel data flows

File: `app/src/main/kotlin/moe/rukamori/archivetune/watchdogs/ui/WatchDogsBridgeViewModel.kt`

Inject `LoadPersonalizedQuickPicksUseCase` and `LoadSearchDiscoveryUseCase` into `WatchDogsBridgeViewModel` alongside existing dependencies.

New state flows and methods:
* `quickPickTracks: StateFlow<List<TrackEntity>>`: populated by `LoadPersonalizedQuickPicksUseCase(excludedSongIds)` on `Dispatchers.IO`, falling back to `ytFeedTracks` and `database.quickPicks()` / `allSongs`.
* `forYouTracks: StateFlow<List<TrackEntity>>`: populated by `database.forgottenFavorites()`, `ytFeedTracks`, and `mostPlayedSongs` ordered by favorite/affinity.
* `chartTracks: StateFlow<List<TrackEntity>>` and `chartVideoTracks: StateFlow<List<TrackEntity>>`: populated by `YouTube.getChartsPage()` (splitting `"Top music videos"` into `chartVideoTracks` and all other `SongItem` sections into `chartTracks`), with `mostPlayedSongs` offline fallback.
* `newReleaseAlbums: StateFlow<List<AlbumSummary>>`: populated by `YouTube.explore()` `newReleaseAlbums`.
* `isDiscoverLoading: StateFlow<Boolean>` and `discoverError: StateFlow<String?>`: tracks loading and failure state across `loadDiscoverFeeds(force: Boolean)`.
* `searchDiscoveryState: StateFlow<WatchDogsSearchDiscoveryState>`: wraps `isLoading`, `errorMessage`, `moodAndGenres: List<MoodAndGenres.Item>`, `suggestedSongs: List<TrackEntity>`, `suggestedArtists: List<ArtistSummary>`, and `trendingAlbums: List<AlbumSummary>`. Loaded via `loadSearchDiscovery(force: Boolean)` on first entry to `Search` (or when Explore/Suggestions tabs open) with a `retry` trigger.
* `querySuggestions: StateFlow<List<String>>`: updated via `updateQuerySuggestions(query: String, scope: SearchScope)` combining matching `searchHistory` entries with `YouTube.searchSuggestions(query)`.

## 5. Navigation and route wiring (`WatchDogsAppRoot.kt`)

File: `app/src/main/kotlin/moe/rukamori/archivetune/watchdogs/ui/WatchDogsAppRoot.kt`

* Trigger `bridgeViewModel.loadDiscoverFeeds()` when `destination == WatchDogsDestination.DISCOVER`, and `bridgeViewModel.loadSearchDiscovery()` when `destination == WatchDogsDestination.SEARCH`.
* Pass `quickPickTracks`, `forYouTracks`, `chartTracks`, `chartVideoTracks`, `newReleaseAlbums`, `isDiscoverLoading`, and `discoverError` into `DiscoverScreen`.
* Wire `DiscoverScreen` callbacks:
  * `onOpenCharts`: navigates `navController.navigate("charts_screen") { launchSingleTop = true }` and sets `showSystemOverlay = true`.
  * `onOpenNewReleases`: navigates `navController.navigate("new_release") { launchSingleTop = true }` and sets `showSystemOverlay = true`.
  * `onRetryDiscover`: calls `bridgeViewModel.loadDiscoverFeeds(force = true)`.
* Pass `searchDiscoveryState` and `querySuggestions` into `SearchScreen`, and wire:
  * `onOpenMoodGenre`: navigates `navController.navigate("youtube_browse/${endpoint.browseId}?params=${endpoint.params}") { launchSingleTop = true }` and sets `showSystemOverlay = true`.
  * `onRetryDiscovery`: calls `bridgeViewModel.loadSearchDiscovery(force = true)`.
  * Update `LaunchedEffect(searchQuery, searchScope)` to also refresh `bridgeViewModel.updateQuerySuggestions(searchQuery, searchScope)`.

## 6. Verification plan

1. Unit tests (`./gradlew testFossDebugUnitTest`):
   * Update `DiscoverScreenTest.kt` to test distinct feed selection for `DiscoverSubTab.QUICK_PICKS`, `DiscoverSubTab.FOR_YOU`, and `DiscoverSubTab.CHARTS` (including offline fallbacks and media card building).
   * Update `SearchScreenTest.kt` to test `SearchIdleTab` entries (`SHORTCUTS`, `EXPLORE`, `SUGGESTIONS`), live query suggestion merging/deduplication, and discovery card mapping.
   * Add Robolectric Compose UI tests verifying:
     * Tapping `Quick Picks`, `For You`, and `Charts` in `DiscoverScreen` switches visible section content (`QUICK ACCESS` vs `KEEP LISTENING & MIXES` vs `TOP CHARTS & TRENDING`).
     * Tapping `Explore` and `Suggestions` in `SearchScreen` switches between `MOODS & GENRES` and `SUGGESTED SONGS` / `SUGGESTED ARTISTS` / `TRENDING & TOP ALBUMS`, and typing a query renders live autocomplete suggestion chips.
2. Build verification:
   * Run `./gradlew assembleFossDebug` and verify zero compilation errors.
