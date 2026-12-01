# 03: SearchScreen Explore, Suggestions, and live query autocomplete

**What to build:** Add the `SearchIdleTab` switcher (`Shortcuts`, `Explore`, `Suggestions`) and live query autocomplete strip to `SearchScreen`, wire mood/genre browse, album/artist/track opening, retry, and autocomplete callbacks in `WatchDogsAppRoot`, and verify the full build and test suite.

**Blocked by:** 01: WatchDogsBridgeViewModel discovery, charts, and autocomplete flows

**Status:** done

- [x] `SearchScreen` renders `SearchIdleTab` (`Shortcuts`, `Explore`, `Suggestions`) below `SearchQueryTopBar` when `query.isBlank()`
- [x] `SearchIdleTab.EXPLORE` renders the 2-column `MOODS & GENRES` HUD tiles (with `selectWatchDogsMoodAccent`) and `NEW RELEASE ALBUMS` cards
- [x] `SearchIdleTab.SUGGESTIONS` renders `SUGGESTED SONGS`, `SUGGESTED ARTISTS`, and `TRENDING & TOP ALBUMS` with loading and retry states
- [x] Non-blank queries render a live `SUGGESTIONS` chip strip supporting both direct search execution and `↖` query fill
- [x] `WatchDogsAppRoot` wires `searchDiscoveryState`, `querySuggestions`, `onOpenMoodGenre`, `onRetryDiscovery`, and `updateQuerySuggestions`
- [x] Unit tests in `SearchScreenTest.kt`, `./gradlew :app:testGmsMobileUniversalDebugUnitTest`, and `./gradlew :app:assembleGmsMobileUniversalDebug` pass
