# 02: Isometric Triangle Hub with barycentric hit testing

**What to build:** Build `TriangleHitDetector.kt` and `TriangleHubScreen.kt` (`bottomFirst = !isDualPane`) with the upper passive telemetry and ScoutX summary readout and the lower 8-triangle isometric mesh (`NOW PLAYING`, `ALL SONGS`, `ALBUMS`, `ARTISTS`, `YT FEED`, `PLAYLISTS`, `EQUALIZER`, `LYRICS`) displaying clipped monochrome artwork, `#2CE5A7` Mint active triangle fill, `#E8441A` `+` vertex markers, and the `44.dp` quick-action strip (`CATEGORIES`, `ONLINE SEARCH`, `SETTINGS`).

**Blocked by:** 01: Navigation model, bottom-first WatchDogsOsScaffold, and WatchDogsBridgeViewModel

**Status:** ready-for-agent

- [ ] `TriangleHitDetector` evaluates barycentric coordinates across all 8 interlocking triangles without edge overlap
- [ ] `TriangleHubScreen(bottomFirst = true)` places the 8-triangle mesh and `44.dp` quick-action strip in the lower thumb zone below the passive upper readout
- [ ] `TriangleHitTest` unit tests pass
