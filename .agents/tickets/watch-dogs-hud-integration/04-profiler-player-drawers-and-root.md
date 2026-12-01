# 04: Modular Profiler Player, bottom-anchored drawers, and MainActivity HUD root

**What to build:** Build `ProfilerPlayerScreen.kt` (`NOW PLAYING // PROFILER` header, 1 to 1 ScoutX white-bordered cover frame with 60fps `SpectrumOverlay` and horizontal skip swipes, white ScoutX title block with `44.dp` `FAVORITE`, `LRC`, and ArchiveTune `MENU` buttons, cyan Lyric Ribbon, and 3-column Bento Row `SPECTRUM | EQUALIZER | UP NEXT`), bottom-anchored `LyricsDrawer.kt`, `EqualizerDrawer.kt`, and `QueueDrawer.kt` with bottom-edge Close `X` headers and downward-swipe dismissal, and `WatchDogsAppRoot.kt` mounted in `MainActivity.kt` (supporting `HorizontalPager`, dual-pane mode, and embedded ArchiveTune Settings/Login/Account routes).

**Blocked by:** 02: Isometric Triangle Hub with barycentric hit testing; 03: Bottom-first 2-column DedSec Grid Browser and Playlists panel

**Status:** done

- [x] `ProfilerPlayerScreen(bottomFirst = true)` renders the ScoutX cover frame with 60fps `SpectrumOverlay`, white title block (`FAVORITE`, `LRC`, `MENU`), bottom-docked Lyric Ribbon, and 3-column Bento Row (`>= 44.dp` targets)
- [x] `LyricsDrawer`, `EqualizerDrawer`, and `QueueDrawer` place their header and `44.dp` Close `X` button along the bottom edge when `bottomFirst = true` and dismiss on downward swipe
- [x] `MainActivity.kt` mounts `WatchDogsAppRoot` as the primary UI while preserving ArchiveTune `SongMenu` sheets and embedded Settings/Account/Login routes
- [x] `./gradlew :app:testFossMobileUniversalDebugUnitTest` and `./gradlew :app:assembleFossMobileUniversalDebug` pass with zero errors
