# 06: Custom playlists with M3U8 import/export and synced lyrics

**What to build:** Room `PlaylistEntity` and `PlaylistTrackCrossRef` CRUD, `M3uManager` for UTF-8 `.m3u8` import/export via Storage Access Framework, `LyricsRepository` resolving sidecar `.lrc` files and embedded `SYLT`/`USLT`/`LYRICS` tags with binary-search active-line lookup, live cyan lyric ribbon on `ProfilerPlayerScreen`, and `LyricsDrawer` with auto-scroll and tap-to-seek.

**Blocked by:** 03: Foreground Media3 playback service and ScoutX profiler player

**Status:** done

- [x] `LrcParserTest` verifies `[mm:ss.xx]`, `[mm:ss.xxx]`, multi-timestamp parsing, and binary search lookup
- [x] `M3uManagerTest` verifies round-trip `.m3u8` serialization and path resolution
- [x] `LyricsRepository` loads sidecar `.lrc` and embedded audio lyrics, powering the cyan lyric ribbon and tap-to-seek `LyricsDrawer`
- [x] `GridBrowserScreen` and `QueueDrawer` support playlist creation, editing, deletion, and `.m3u8` import/export
