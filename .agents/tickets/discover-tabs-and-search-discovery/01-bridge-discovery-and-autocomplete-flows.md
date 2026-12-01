# 01: WatchDogsBridgeViewModel discovery, charts, and autocomplete flows

**What to build:** Inject `LoadPersonalizedQuickPicksUseCase` and `LoadSearchDiscoveryUseCase` into `WatchDogsBridgeViewModel`, expose `quickPickTracks`, `forYouTracks`, `chartTracks`, `chartVideoTracks`, `newReleaseAlbums`, `isDiscoverLoading`, `discoverError`, `searchDiscoveryState`, and `querySuggestions` with pure mapping/merging helpers and offline fallbacks.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `WatchDogsBridgeViewModel` exposes `quickPickTracks`, `forYouTracks`, `chartTracks`, `chartVideoTracks`, `newReleaseAlbums`, `isDiscoverLoading`, `discoverError`, `searchDiscoveryState`, and `querySuggestions`
- [x] `loadDiscoverFeeds(force: Boolean)` loads personalized quick picks, `YouTube.getChartsPage()`, and `YouTube.explore()` with offline fallbacks and error reporting
- [x] `loadSearchDiscovery(force: Boolean)` loads `LoadSearchDiscoveryUseCase` into `WatchDogsSearchDiscoveryState` with loading/error states
- [x] `updateQuerySuggestions(query: String, scope: SearchScope)` merges matching `searchHistory` entries and `YouTube.searchSuggestions(query)`
- [x] Pure helper functions for merging query suggestions, splitting charts sections, and mapping `SearchDiscoveryUiModel` have passing unit tests
