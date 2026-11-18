# 01: Fork ArchiveTune, migrate workspace, and lock global ctOS theme and typography

**What to build:** Fork `rukamori/ArchiveTune` to `Mello6626070/ArchiveTune` via `gh`, replace the workspace codebase with the forked repository (initializing submodules and preserving `docs/superpowers/specs/`, `.agents/tickets/`, and the seven `Barlow Condensed` and `Inter` font files in `app/src/main/res/font/`). Create `WatchDogsTokens.kt`, `IsometricGridBackground.kt`, and `SkewedHudShapes.kt` under `moe.rukamori.archivetune.watchdogs`, and lock `Theme.kt`, `Type.kt`, `PlayerColorExtractor.kt`, and `PlayerSliderColors.kt` to the Watch Dogs ctOS dark HUD palette, sharp `0.dp`/`2.dp` shapes, and `Barlow Condensed` + `Inter` typography.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] Fork `rukamori/ArchiveTune` on GitHub (`origin` -> fork, `upstream` -> `rukamori/ArchiveTune`) and migrate workspace while keeping `docs/superpowers/specs/`, `.agents/tickets/`, and the 7 font files
- [x] Add `WatchDogsTokens.kt`, `IsometricGridBackground.kt`, and `SkewedHudShapes.kt` in `moe.rukamori.archivetune.watchdogs`
- [x] Lock `Theme.kt`, `Type.kt`, `PlayerColorExtractor.kt`, and `PlayerSliderColors.kt` to ctOS palette, sharp shapes, and `Barlow Condensed` + `Inter` fonts (defaulting dynamic theme off)
- [x] Add `WatchDogsTokensTest` verifying color contrast and shape radii, and confirm `./gradlew testFossMobileUniversalDebugUnitTest` (or matching Foss debug unit test task) compiles and passes
