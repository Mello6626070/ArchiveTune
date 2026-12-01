# 04: Bottom-first Profiler Player and modular drawers

**What to build:** Update `ProfilerPlayerScreen` and `EqualizerDrawer` with `bottomFirst = !isDualPane` to add horizontal cover-art skip swipes (`48.dp` threshold), move `MARK / FAVORITE` into the white ScoutX title block next to `LRC` (`44.dp+`), anchor error banners, Lyric Ribbon (`44.dp`), and Bento cards (`48.dp+`) at the bottom, move open drawer headers and `44.dp` Close `X` buttons to the bottom edge with downward-swipe dismissal (`56.dp` threshold), enlarge `QueueDrawer` action buttons to `44.dp`, and dock `SAVE QUEUE AS PLAYLIST` plus Equalizer `MASTER DSP` and preset chips at the bottom of their drawers.

**Blocked by:** 01: Navigation actions, Compose test harness, and bottom-first OS scaffold

**Status:** done

- [x] `ProfilerPlayerScreen(bottomFirst = true)` moves `FAVORITE` next to `LRC` (`>= 44.dp`), supports horizontal cover-art skip swipes, and docks error banner, Lyric Ribbon, and Bento row at the bottom
- [x] Open drawers (`LYRICS`, `EQUALIZER`, `QUEUE`) place their header and `44.dp` Close `X` button along the bottom edge and dismiss on downward swipe
- [x] `QueueDrawer` docks `SAVE QUEUE AS PLAYLIST` (`44.dp`) at the bottom and uses `44.dp` item move/remove targets; `EqualizerDrawer(bottomFirst = true)` docks `MASTER DSP` (`44.dp`) and preset chips at the bottom
- [x] Robolectric Compose UI tests pass
