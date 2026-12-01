# 03: Foreground Media3 playback service and ScoutX profiler player

**What to build:** `WatchDogsPlaybackService` (`MediaSessionService` + `ExoPlayer`) with notification/lockscreen controls, audio focus, noisy-intent handling, and corrupt-track skip recovery; `PlaybackController` exposing `StateFlow<PlaybackUiState>`; and `ProfilerPlayerScreen` with the 1:1 white-bordered ScoutX cover art frame, solid white title banner, interactive white transport scrubber, and reorderable `QueueDrawer`.

**Blocked by:** 02: MediaStore scanner, Room cache, and 2-column grid browser

**Status:** done

- [x] `WatchDogsPlaybackService` plays local audio in foreground with media notification controls
- [x] `PlaybackController` manages play/pause, seek, next/prev, shuffle, repeat, and queue reordering
- [x] `ProfilerPlayerScreen` renders the large 1:1 ScoutX cover art frame, rotated-diamond fallback art, white title block, 3-column bento triggers, and `QueueDrawer`
- [x] `onPlayerError` skips unplayable files and emits a non-blocking HUD error state
