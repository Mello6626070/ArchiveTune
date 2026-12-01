# 01: Project shell, Watch Dogs OS theme, and responsive scaffold

**What to build:** Compilable Kotlin + Jetpack Compose Android app (`minSdk = 24`, `targetSdk = 35`) with `WatchDogsTheme` color tokens (`#0A0D12` slate, `#1FB6F0` ctOS Cyan, `#2CE5A7` Mint, `#FFFFFF` strips), `Barlow Condensed` and `Inter` typography, isometric triangle-hex background canvas, `WatchDogsOsScaffold` (top status bar, telemetry strip, skewed `[LB] Hub | Browser | Player [RB]` tabs, persistent white transport scrubber, bottom footer), and `WindowSizeClass` responsive single-pane (`< 600dp`) vs two-pane (`>= 600dp`) switching.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] Gradle project compiles (`./gradlew assembleDebug`) with `minSdk = 24`, `targetSdk = 35`
- [x] `WatchDogsTheme` provides all color and typography tokens from the design spec
- [x] `WatchDogsOsScaffold` renders the shared top status strip, telemetry bar, skewed navigation tabs, white transport bar, and bottom footer
- [x] Responsive layout adapts between single-pane (`< 600dp`) and two-pane split deck (`>= 600dp`)
