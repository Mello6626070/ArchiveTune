# 01: Navigation actions, Compose test harness, and bottom-first OS scaffold

**What to build:** Add `COLLAPSE_PLAYLIST_CREATOR`, `COLLAPSE_SEARCH`, and `resolveFooterSelectAction` in `WatchDogsNavigation.kt`, add `androidx-compose-ui-test-junit4` for Robolectric Compose UI tests in `app/build.gradle.kts`, set `android:windowSoftInputMode="adjustResize"` in `AndroidManifest.xml`, update `WatchDogsOsScaffold` (`compactBottomFirst`, `onFooterSelect`, IME-aware footer/transport hiding, `42.dp` `SkewedNavStrip`, `28.dp` scrubber hit target, `40.dp` clickable `BottomOsFooterBar` with `48.dp+` buttons), update `StoragePermissionCard` (`bottomFirst = !isDualPane`, `48.dp` buttons), and wire `HorizontalPager` sync in `WatchDogsAppRoot` for compact phones.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `resolveBackAction` handles `COLLAPSE_PLAYLIST_CREATOR` and `COLLAPSE_SEARCH` and `resolveFooterSelectAction` maps `HUB`, `BROWSER`, and `PLAYER`
- [x] `WatchDogsOsScaffold` places `SkewedNavStrip`, `WhiteTransportScrubberBar`, and `BottomOsFooterBar` below content on compact phones while keeping `TopOsStatusBar` and `TelemetryProgressStrip` at the top, and keeps `SkewedNavStrip` at the top on dual-pane layouts
- [x] `BottomOsFooterBar`, `SkewedNavStrip`, scrubber track, and `StoragePermissionCard` buttons meet `>= 44.dp` touch bounds (`28.dp` height on full-width scrubber) and hide transport/footer when IME is visible
- [x] `WatchDogsAppRoot` syncs `HorizontalPager` swipes with `WatchDogsNavState` and disables pager swiping while a Player drawer is open
- [x] Unit tests and Robolectric Compose UI tests pass
