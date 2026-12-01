# 02: Standalone Watch Dogs HUD RemoteViews playback notification

**What to build:** Add `notification_watchdogs_collapsed.xml`, `notification_watchdogs_expanded.xml`, and HUD notification drawables, update `ArchiveTuneMediaNotificationProvider` to render the custom ctOS collapsed strip and ScoutX expanded profiler card with framed cover art (omitting `MediaStyle` so Android 11+ SystemUI does not override with the stock rounded carousel while keeping `MediaLibrarySession` active), wire `ACTION_NOTIFICATION_*` transport and tactical commands in `MusicService`, and verify with `ArchiveTuneMediaNotificationProviderTest`.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `notification_watchdogs_collapsed.xml`, `notification_watchdogs_expanded.xml`, and supporting drawables render the ctOS/ScoutX HUD notification
- [x] `ArchiveTuneMediaNotificationProvider` builds the custom `RemoteViews` notification without `MediaStyle` and frames cover art asynchronously via `mediaSession.bitmapLoader`
- [x] `MusicService` handles `ACTION_NOTIFICATION_PLAY_PAUSE`, `ACTION_NOTIFICATION_PREVIOUS`, `ACTION_NOTIFICATION_NEXT`, `ACTION_NOTIFICATION_TOGGLE_LIKE`, and `ACTION_NOTIFICATION_CYCLE_REPEAT`
- [x] `ArchiveTuneMediaNotificationProviderTest` passes
