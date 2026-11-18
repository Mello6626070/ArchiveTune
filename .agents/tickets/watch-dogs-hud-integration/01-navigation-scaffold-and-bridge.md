# 01: Navigation model, bottom-first WatchDogsOsScaffold, and WatchDogsBridgeViewModel

**What to build:** Add `WatchDogsNavigation.kt` (`WatchDogsDestination`, `ProfilerDrawerMode`, `BrowserCategory`, `WatchDogsBackAction`, `resolveBackAction`, `resolveFooterSelectAction`), `WatchDogsOsScaffold.kt` (supporting `compactBottomFirst` bottom-zone control ordering, `28.dp` scrubber hit target, `42.dp` `SkewedNavStrip`, `40.dp` `BottomOsFooterBar` with `48.dp+` buttons, IME-aware transport/footer hiding, and dual-pane split mode), `AudioEffectsController.kt`, `LrcParser.kt`, `M3uManager.kt`, and `WatchDogsBridgeViewModel.kt` connecting ArchiveTune's `MusicDatabase`, `PlayerConnection`, `DownloadUtil`, `YouTube` APIs, and `MediaStore` folders into `WatchDogsUiState`.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] `WatchDogsNavigation.kt` implements deterministic `resolveBackAction` and `resolveFooterSelectAction` across `HUB`, `BROWSER`, `PLAYER`, drawers, playlists, search, and system routes
- [ ] `WatchDogsOsScaffold.kt` places `SkewedNavStrip`, `WhiteTransportScrubberBar`, and `BottomOsFooterBar` in the lower thumb zone when `compactBottomFirst = true` and preserves top nav in dual-pane mode
- [ ] `WatchDogsBridgeViewModel`, `AudioEffectsController`, `LrcParser`, and `M3uManager` connect ArchiveTune local and YouTube Music state cleanly
- [ ] Unit tests (`WatchDogsNavigationTest`, `LrcParserTest`, `M3uManagerTest`) pass
