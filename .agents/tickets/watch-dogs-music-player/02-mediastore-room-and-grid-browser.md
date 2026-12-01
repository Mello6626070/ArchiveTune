# 02: MediaStore scanner, Room cache, and 2-column grid browser

**What to build:** Runtime storage permission flow (API 24-32 `READ_EXTERNAL_STORAGE`, API 33+ `READ_MEDIA_AUDIO` and `POST_NOTIFICATIONS`), `MediaStoreScanner` indexing local audio tracks and folder paths into `AppDatabase` (`TrackEntity`), and `GridBrowserScreen` rendering the 2-column tile/card grid for `All Songs`, `Albums`, `Artists`, and `Folders` with `#FFFFFF` active tile inversion, search filtering, and dense track lists.

**Blocked by:** 01: Project shell, Watch Dogs OS theme, and responsive scaffold

**Status:** done

- [x] `MediaStoreScanner` queries local audio files and extracts parent folder hierarchy
- [x] Room `TrackDao` stores and queries tracks, favorites, albums, artists, folders, and search matches
- [x] `GridBrowserScreen` renders 2-column tiles, white active tile inversion, search bar, and track list drill-down
- [x] Unit/DAO tests verify folder grouping, search queries, and favorite toggles
