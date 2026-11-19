# 02: Settings sub-screens and LoginScreen Watch Dogs HUD conversion

**What to build:** Replace stock Material 3 `TopAppBar`, `MediumFlexibleTopAppBar`, and `LargeFlexibleTopAppBar` across all 27 settings screens in `ui/screens/settings/*` and `LoginScreen.kt` with `WatchDogsTopAppBar` / `WatchDogsSubScreenHeader`, and convert remaining rounded cards, `SegmentedListItem` blocks, `CircularWavyProgressIndicator` widgets, storage telemetry bars, logcat console, and appearance previews to sharp `0.dp` Watch Dogs HUD panels.

**Blocked by:** 01: Shared HUD sub-screen header, route interception, and preference primitives

**Status:** done

- [x] All 27 settings screens under `ui/screens/settings/` and `LoginScreen.kt` use `WatchDogsTopAppBar` or `WatchDogsSubScreenHeader`
- [x] Rounded profile cards, preview cards, storage bars, logcat panels, module cards, backup cards, and appearance/palette/icon/AOD tiles use sharp `0.dp` Watch Dogs HUD containers
- [x] All existing DataStore keys and ViewModel bindings stay intact
