# 07: Watch Dogs modular HUD home screen widget

**What to build:** `WatchDogsAppWidgetProvider` (`AppWidgetProvider` + `RemoteViews` + `Canvas` HUD bitmap renderer) supporting Android 7.0 (API 24) through Android 15, rendering cover art, track/artist telemetry, `#1FB6F0` and `#2CE5A7` HUD ribbons, and `PendingIntent` Play/Pause, Previous, and Next controls wired to `WatchDogsPlaybackService`.

**Blocked by:** 03: Foreground Media3 playback service and ScoutX profiler player

**Status:** done

- [x] `WatchDogsAppWidgetProvider` renders a resizable `4x1` / `4x2` Watch Dogs HUD widget bitmap
- [x] `WatchDogsPlaybackService` pushes track, cover art, and play state updates to the widget
- [x] Widget transport buttons trigger Play/Pause, Previous, and Next actions via `PendingIntent`
