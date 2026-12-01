# 03: Bottom-docked Grid Browser and Playlists panel

**What to build:** Update `GridBrowserScreen` and `PlaylistsPanel` with `bottomFirst = !isDualPane` so track lists and 2-column grids bottom-align short results, row favorite buttons reach `44.dp`, `DrillDownHeader` (`44.dp`), collapsible `BrowserSearchBar` (`48.dp`), `BrowserCategoryStrip` + `SEARCH / SCAN` (`48.dp` row, `44.dp+` buttons), and `PlaylistsPanel` create/import/export/delete controls (`44.dp+` targets) dock at the bottom above `SkewedNavStrip`.

**Blocked by:** 01: Navigation actions, Compose test harness, and bottom-first OS scaffold

**Status:** done

- [x] `GridBrowserScreen(bottomFirst = true)` docks `DrillDownHeader`, collapsible `BrowserSearchBar`, and `BrowserCategoryStrip` + `SEARCH / SCAN` below the scrollable list/grid
- [x] `TrackDenseList` and `TwoColumnCardGrid` anchor short lists at the bottom edge while keeping top-to-bottom order, and favorite buttons meet `>= 44.dp`
- [x] `PlaylistsPanel(bottomFirst = true)` docks `+ NEW PLAYLIST` / `IMPORT M3U8`, inline playlist creator, and selected playlist Back / Export / Delete controls at the bottom with `>= 44.dp` targets
- [x] Robolectric Compose UI tests pass
