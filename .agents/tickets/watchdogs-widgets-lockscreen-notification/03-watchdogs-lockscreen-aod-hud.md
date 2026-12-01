# 03: Watch Dogs lockscreen and AOD HUD overlay with live FFT spectrum

**What to build:** Default `AodModeEnabledKey` to `true`, auto-activate the lockscreen HUD on screen-off or locked keyguard during playback in `MainActivity`, mount the full-screen lockscreen HUD overlay in `WatchDogsAppRoot` and `AodDreamService`, reskin `AodPlayerScreen`, `AodClockWidget`, and `AodTouchLockOverlay` with the ctOS clock/battery header, 1 to 1 ScoutX cover frame with `LiveSpectrumOverlay`, cyan lyric ribbon, tactical transport row, and `[ TAP OR SWIPE TO UNLOCK TERMINAL // RETURN ● ]` unlock bar, and verify with `WatchDogsLockscreenAodTest`, unit tests, and debug APK build.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `AodModeEnabledKey` defaults to `true` across `MainActivity`, `AodDreamService`, `AodCustomizedScreen`, and `PlayerMenu`
- [x] `MainActivity` auto-activates `aodModeEnabled` on locked keyguard or screen-off during playback and dismisses keyguard on unlock
- [x] `WatchDogsAppRoot` mounts `AodPlayerScreen` over `WatchDogsOsScaffold` when `aodModeEnabled` is `true`, passing `visualizerFrame` and playback callbacks
- [x] `AodPlayerScreen`, `AodClockWidget`, and `AodTouchLockOverlay` render the Watch Dogs ctOS and ScoutX lockscreen HUD
- [x] `WatchDogsLockscreenAodTest`, `./gradlew :app:testFossMobileUniversalDebugUnitTest`, and `./gradlew :app:assembleFossMobileUniversalDebug` pass
