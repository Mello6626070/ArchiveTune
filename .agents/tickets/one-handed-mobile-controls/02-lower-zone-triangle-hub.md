# 02: Lower-zone Triangle Hub

**What to build:** Update `TriangleHubScreen` with `bottomFirst = !isDualPane` so the upper 35% to 40% renders passive `MUSIC ON DEMAND` telemetry, the Mint `Audio Stream READY!` bar, and a compact ScoutX active-track status card, while the lower 60% to 65% renders the 8-triangle isometric mesh and the `44.dp` `CATEGORIES / PLAYLISTS` strip directly above `SkewedNavStrip`.

**Blocked by:** 01: Navigation actions, Compose test harness, and bottom-first OS scaffold

**Status:** done

- [x] `TriangleHubScreen(bottomFirst = true)` places the 8-triangle mesh and `CATEGORIES / PLAYLISTS` strip in the lower thumb zone
- [x] Upper zone displays passive status and active track telemetry without required taps
- [x] All 8 triangle nodes remain tappable via barycentric hit testing in the lower mesh and `CATEGORIES / PLAYLISTS` buttons meet `>= 44.dp` height
- [x] Robolectric Compose UI tests pass
