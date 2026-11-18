# 02: Add ctOS shell chrome, skewed bottom navigation bar, and high-contrast white MiniPlayer

**What to build:** Add `WatchDogsOsChrome.kt` (`CtOsTopStatusStrip`, `TelemetryProgressStrip`, `BottomOsFooterBar`) and wire `IsometricGridBackground`, the top OS strips, restyled `TopAppBar`, and one-handed `BottomOsFooterBar` into `MainActivity.kt`. Restyle `FloatingNavigationToolbar.kt`, `AppleMusicNavigationToolbar.kt`, and `TvNavigationRail.kt` into a `#121722` bordered HUD strip with `[LB]`/`[RB]` cycling buttons and `-14deg` skewed `#2CE5A7` Mint active tabs (`44.dp` min touch targets). Restyle `MiniPlayer.kt` and `MiniPlayerComponents.kt` into the `#F4F6F9`/`#FFFFFF` transport scrubber bar with a `4.dp` `#1FB6F0` progress bar, `#159CD8` timecodes, `1.dp` `#0A0D12` artwork border, and `44.dp` controls while preserving swipe-to-skip and tap-to-expand.

**Blocked by:** 01: Fork ArchiveTune, migrate workspace, and lock global ctOS theme and typography

**Status:** ready-for-agent

- [ ] Add `WatchDogsOsChrome.kt` (`CtOsTopStatusStrip`, `TelemetryProgressStrip`, `BottomOsFooterBar`) and integrate into `MainActivity.kt` with `IsometricGridBackground`
- [ ] Restyle `FloatingNavigationToolbar.kt`, `AppleMusicNavigationToolbar.kt`, and `TvNavigationRail.kt` with `[LB]`/`[RB]` buttons and `-14deg` skewed parallelogram tabs (`44.dp` min touch box)
- [ ] Restyle `MiniPlayer.kt` and `MiniPlayerComponents.kt` into the white/light-grey Watch Dogs transport scrubber deck preserving all existing gestures and playback actions
- [ ] Debug unit tests and debug APK build pass
