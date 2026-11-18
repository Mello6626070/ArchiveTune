# 03: Bottom-first 2-column DedSec Grid Browser and Playlists panel

**What to build:** Build `GridBrowserScreen.kt` and `PlaylistsPanel.kt` (`bottomFirst = !isDualPane`) with `TwoColumnCardGrid` (`#FFFFFF` active tile inversion), `TrackDenseList` (wired to ArchiveTune playback, favorite toggles, and native `SongMenu`), bottom-docked `DrillDownHeader` (`44.dp`), collapsible `BrowserSearchBar` (`48.dp`) with `LOCAL / ONLINE` YouTube Music toggle, `BrowserCategoryStrip` (`SONGS`, `ALBUMS`, `ARTISTS`, `FOLDERS`, `PLAYLISTS`, `DOWNLOADS`, `YT FEED`), and `.m3u8` playlist create, import, export, and delete controls.

**Blocked by:** 01: Navigation model, bottom-first WatchDogsOsScaffold, and WatchDogsBridgeViewModel

**Status:** ready-for-agent

- [ ] `GridBrowserScreen(bottomFirst = true)` docks `DrillDownHeader`, collapsible `BrowserSearchBar` (with `LOCAL / ONLINE` toggle), and `BrowserCategoryStrip` + `SEARCH / SCAN` (`>= 44.dp` targets) at the bottom
- [ ] `TwoColumnCardGrid` and `TrackDenseList` bottom-align short results when `bottomFirst = true`, invert active tiles to `#FFFFFF`, and open ArchiveTune's `SongMenu` from row `...` buttons
- [ ] `PlaylistsPanel(bottomFirst = true)` docks `+ NEW PLAYLIST`, `IMPORT M3U8`, inline playlist creator, and selected playlist controls (`BACK`, `EXPORT M3U8`, `DELETE`) at the bottom with `>= 44.dp` targets
