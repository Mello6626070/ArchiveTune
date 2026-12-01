# 02: DiscoverScreen sub-tab switching and bento route actions

**What to build:** Update `DiscoverScreen` so `Quick Picks`, `For You`, and `Charts` swap the main feed below `DiscoverHeaderBlock` to distinct views backed by real data with scroll reset and loading/retry states, and wire `CHARTS` and `NEW RELEASES` bento tiles in `WatchDogsAppRoot` to open `charts_screen` and `new_release`.

**Blocked by:** 01: WatchDogsBridgeViewModel discovery, charts, and autocomplete flows

**Status:** done

- [x] `DiscoverSubTab.QUICK_PICKS` displays the 6-tile Quick Access bento launcher and `QUICK PICKS RADIO FEED` from `quickPickTracks`
- [x] `DiscoverSubTab.FOR_YOU` displays `KEEP LISTENING & MIXES`, `FOR YOU MIXES & FAVORITES`, and `FRESH DROPS` without the Quick Access bento launcher
- [x] `DiscoverSubTab.CHARTS` displays ranked `TOP CHARTS & TRENDING` tracks (`#01`, `#02`, ...) and `TOP MUSIC VIDEOS` without the Quick Access bento launcher, plus a `FULL CHARTS >` trigger
- [x] Tapping `CHARTS` and `NEW RELEASES` bento tiles opens `charts_screen` and `new_release` in `WatchDogsAppRoot`
- [x] Unit tests in `DiscoverScreenTest.kt` verify distinct tab content and navigation callbacks
