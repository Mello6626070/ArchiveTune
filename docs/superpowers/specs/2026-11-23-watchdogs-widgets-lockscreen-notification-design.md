# Watch Dogs HUD design specification for widgets, lockscreen, and notification

## Overview and goals

This specification extends ArchiveTune's Watch Dogs ctOS, ScoutX, and DedSec visual system across all three external playback surfaces on Android:
* All 8 Jetpack Glance home screen widgets in `moe.rukamori.archivetune.widget`.
* The foreground playback notification in `ArchiveTuneMediaNotificationProvider` and `MusicService`.
* The full-screen Watch Dogs lockscreen and Always-On Display (AOD) HUD overlay in `AodPlayerScreen`, `AodTouchLockOverlay`, `AodClockWidget`, `WatchDogsAppRoot`, `MainActivity`, and `AodDreamService`.

Core requirements:
* Replace Material3 dynamic colors and rounded pill shapes across all 8 home screen widgets with the Watch Dogs palette (`#121822` panel fill, `#1A1F2B` slate canvas, `#1E2533` elevated bays, `#25E2FF` ctOS cyan, `#2CE5A7` DedSec mint, `#E8441A` signal orange, `#FFFFFF` ScoutX blocks) and sharp `2.dp` geometry, backed by Canvas bitmap framing for ScoutX cover borders, corner `+` reticles, and ctOS radar rings.
* Replace Android's stock rounded `MediaStyle` carousel notification with a standalone custom Watch Dogs HUD `RemoteViews` notification (`notification_watchdogs_collapsed.xml` and `notification_watchdogs_expanded.xml`) while keeping `MediaLibrarySession` active for Bluetooth, headset buttons, Android Auto, and external media controllers.
* Enable the Watch Dogs lockscreen HUD overlay by default (`AodModeEnabledKey = true`), automatically displaying it over the device lockscreen during playback and inside `AodDreamService`, featuring a ctOS clock and battery telemetry header, 1 to 1 ScoutX cover frame with 60fps `LiveSpectrumOverlay`, solid white ScoutX title block, synced cyan lyric ribbon, bottom-first transport scrubber deck, and a tap/swipe-to-unlock terminal bar.

## 1. Visual tokens and shared rendering primitives

All three external surfaces use the tokens defined in `WatchDogsTokens.kt`:
* `SlateCanvas = #1A1F2B`
* `PanelFill = #121822`
* `PanelElevatedFill = #1E2533`
* `TelemetryFill = #141923`
* `BorderStroke = #2D3648`
* `CtOsCyan = #25E2FF` (`CtOsCyanInk = #141923`)
* `DedSecMint = #2CE5A7` (`DedSecMintDarkText = #141923`)
* `SignalOrange = #E8441A`
* `HudWhite = #FFFFFF` (`DarkInk = #141923`, `MutedSlateText = #475569`)
* `OnSurfaceMuted = #9AB0C8`

## 2. Watch Dogs home screen widgets (`moe.rukamori.archivetune.widget`)

### 1. Shared Glance HUD palette and Canvas helpers (`WidgetDesign.kt`)

* `WidgetTheme` and `rememberWidgetPalette`:
  * Remove Material3 dynamic color blending (`GlanceTheme.colors` and `ArchiveTuneWidgetColors` red palette).
  * Return a deterministic `WidgetPalette` mapped to Watch Dogs tokens:
    * `primary = ColorProvider(Color(0xFF25E2FF))`
    * `onPrimary = ColorProvider(Color(0xFF141923))`
    * `secondary = ColorProvider(Color(0xFF2CE5A7))`
    * `onSecondary = ColorProvider(Color(0xFF141923))`
    * `tertiary = ColorProvider(Color(0xFFE8441A))`
    * `surface = ColorProvider(Color(0xFF121822))`
    * `onSurface = ColorProvider(Color(0xFFFFFFFF))`
    * `onSurfaceVariant = ColorProvider(Color(0xFF9AB0C8))`
    * `primaryContainer = ColorProvider(Color(0xFF1E2533))`
    * `secondaryContainer = ColorProvider(Color(0xFF1A1F2B))`
    * `scoutXSurface = ColorProvider(Color(0xFFFFFFFF))`
    * `onScoutXSurface = ColorProvider(Color(0xFF141923))`
    * `onScoutXVariant = ColorProvider(Color(0xFF475569))`
    * `progress = ColorProvider(Color(0xFF25E2FF))`
    * `progressTrack = ColorProvider(Color(0xFF1E2533))`
    * `artworkFallback = ColorProvider(Color(0xFF141923))`
* XML HUD container drawables (`app/src/main/res/drawable/`):
  * `widget_watchdogs_panel_bg.xml`: `#121822` solid fill with `1dp` `#2D3648` border and `2dp` corner radius.
  * `widget_watchdogs_elevated_bg.xml`: `#1E2533` solid fill with `1dp` `#2D3648` border and `2dp` corner radius.
  * `widget_watchdogs_mint_bg.xml`: `#121822` solid fill with `1dp` `#2CE5A7` border and `2dp` corner radius.
  * `widget_watchdogs_cyan_button_bg.xml`: `#25E2FF` solid fill with `2dp` corner radius.
* Canvas artwork framing in `WidgetArtworkCache`:
  * `FrameStyle.SCOUTX_SQUARE`: Draws the scaled cover art bitmap with a `2px` `#FFFFFF` outer border and `6px` `#E8441A` corner `+` ticks. When `artPath` is null, renders a `#141923` background with a `#25E2FF` rotated diamond reticle and border.
  * `FrameStyle.CTOS_RADAR`: Draws circular cover art surrounded by a `2px` `#25E2FF` radar ring, four `#2CE5A7` cardinal crosshair ticks, and a `14px` `#121822` center hub with a `1px` `#25E2FF` ring.
* Shared Glance controls in `WidgetDesign.kt`:
  * `WidgetPlayPauseButton`: Uses `2.dp` corner radius, `#25E2FF` background (`#2CE5A7` when playing on DedSec capsule), and `#141923` icon tint.
  * `WidgetSkipButton`: Uses `2.dp` corner radius, `#1E2533` background (`palette.primaryContainer`), and `#FFFFFF` icon tint.
  * `WidgetPlaybackProgress`: `4.dp` height `LinearProgressIndicator` with `0.dp` corner radius, `#25E2FF` color, and `#1E2533` track.
  * `WidgetHudHeaderStrip`: Reusable `20.dp` header row with `#25E2FF` or `#2CE5A7` background and `#141923` bold uppercase label on the left plus status tag (`[LIVE]` or `[IDLE]`) on the right.

### 2. Individual widget specifications

1. `MusicWidget.kt` (ctOS Telemetry Bar, `4x1` resizable):
   * Outer container uses `widget_watchdogs_panel_bg.xml` (`2.dp` corner radius).
   * Left edge renders a `4.dp` full-height status bar (`#2CE5A7` when playing, `#25E2FF` when paused).
   * Compact mode shows `[ctOS // AUDIO]` micro-tag (`10.sp` bold `#25E2FF`), bold white track title, `#9AB0C8` artist subtitle, and sharp square transport controls.
   * Expanded mode adds `WidgetHudHeaderStrip("PROFILER // AUDIO STREAM")`, track readout, `WidgetPlaybackProgress`, and full transport row.
2. `NowPlayingCardWidget.kt` (ScoutX Profiler Card, `4x2` resizable):
   * Outer container uses `widget_watchdogs_panel_bg.xml`.
   * Top edge renders `WidgetHudHeaderStrip("NOW PLAYING // PROFILER")`.
   * Split and stacked layouts pair a `FrameStyle.SCOUTX_SQUARE` cover art bay with a solid `#FFFFFF` ScoutX title block (`#141923` bold title, `#475569` artist) and a `#121822` lower deck containing `WidgetPlaybackProgress` and `WidgetTransportControls`.
3. `PlaybackDeckWidget.kt` (ctOS Radar Node Deck, `4x2` resizable):
   * Replaces `DeckRecord` vinyl disc with `FrameStyle.CTOS_RADAR` circular reticle artwork.
   * Right/bottom column displays a `#2CE5A7` `SIGNAL // LOCKED` (or `#25E2FF` `SIGNAL // STANDBY`) header tag, white track title, `#9AB0C8` artist, cyan progress bar, and sharp rectangular transport controls.
4. `AlbumArtWidget.kt` (ScoutX Cover Frame, `2x2` resizable):
   * Renders `FrameStyle.SCOUTX_SQUARE` cover art with a bottom-right `2.dp` `#25E2FF` square `Play/Pause` button.
   * When horizontal or tall caption space is available, attaches a solid `#FFFFFF` ScoutX metadata block (`#141923` title, `#475569` artist).
5. `PlaybackCapsuleWidget.kt` (DedSec Terminal Strip, `3x1` resizable):
   * Outer container uses `widget_watchdogs_mint_bg.xml` (`2.dp` corner radius instead of `size.height / 2` capsule pill).
   * Renders a square `FrameStyle.SCOUTX_SQUARE` thumbnail, `#2CE5A7` `DEDSEC //` micro-tag, white track title, `#9AB0C8` artist, and a `#2CE5A7` mint square `Play/Pause` button (plus cyan progress bar and transport row when resized tall).
6. `PlaybackSpotlightWidget.kt` (ctOS Surveillance Feed Card, `3x3` resizable):
   * Full-bleed `FrameStyle.SCOUTX_SQUARE` cover art with a top-left `#141923` `[CAM // AUDIO_FEED]` tag in `#25E2FF` text.
   * Bottom overlay panel uses `#121822` background with a `2.dp` `#25E2FF` top accent strip, bold white title, `#9AB0C8` artist, cyan progress bar, and sharp transport buttons.
7. `PlaybackCommandWidget.kt` (ctOS Tactical Command Pad, `3x2` resizable):
   * Outer container uses `widget_watchdogs_panel_bg.xml`.
   * Top `#141923` telemetry block displays `[CMD // TRANSPORT]`, track title, artist, and `WidgetPlaybackProgress`.
   * Lower tactical grid renders `#1E2533` bordered `Prev`/`Next` cells (`2.dp` corner radius) paired with a high-contrast `#25E2FF` cyan `Play/Pause` execution block.
8. `ListeningInsightsWidget.kt` (DedSec Telemetry Dossier, `4x3` resizable):
   * Outer container uses `widget_watchdogs_panel_bg.xml`.
   * Top bar renders `WidgetHudHeaderStrip("DEDSEC // LISTENING TELEMETRY")` plus an optional square `Play/Pause` button.
   * Metric cards display listening time in `#25E2FF` cyan and total plays in `#2CE5A7` mint inside `#1E2533` bays, followed by `#141923` dossier rows with `#25E2FF` section headers for top song summary, recent songs, genres, and recommendations.

## 3. Standalone Watch Dogs HUD playback notification (`moe.rukamori.archivetune.playback`)

### 1. Notification provider architecture (`ArchiveTuneMediaNotificationProvider.kt`)

* `ArchiveTuneMediaNotificationProvider` constructs a custom Watch Dogs HUD notification using `NotificationCompat.Builder(context, MusicService.CHANNEL_ID)`:
  * Calls `setCustomContentView(collapsedRemoteViews)`, `setCustomBigContentView(expandedRemoteViews)`, and `setCustomHeadsUpContentView(collapsedRemoteViews)`.
  * Does not apply `MediaStyle(mediaSession.token)` to the notification builder, preventing Android 11+ SystemUI from overriding the custom `RemoteViews` with the stock rounded media carousel template.
  * Sets `setSmallIcon(smallIconResId)`, `setVisibility(NotificationCompat.VISIBILITY_PUBLIC)`, `setCategory(NotificationCompat.CATEGORY_TRANSPORT)`, `setOngoing(player.isPlaying)`, `setOnlyAlertOnce(true)`, `setSilent(true)`, `setColor(0xFF121822.toInt())`, and `setContentIntent(mediaSession.sessionActivity)`.
  * Preserves the `ACTION_MEDIA_NOTIFICATION_DISMISSED` `deleteIntent` wrapper and ensures `getNotificationChannelInfo()` returns `MusicService.CHANNEL_ID` (`R.string.music_player`).
* Artwork loading and caching:
  * Checks an in-memory `LruCache<Uri, Bitmap>` for the current track's `artworkUri`.
  * On cache miss, requests the bitmap asynchronously via `mediaSession.bitmapLoader.loadBitmap(artworkUri)`, frames it with the `2px` `#FFFFFF` ScoutX border and `#E8441A` corner ticks (`WatchDogsNotificationBitmapRenderer.frameArtwork`), caches it, and invokes `onNotificationChangedCallback.onNotificationChanged(...)`.
  * When no artwork is available, renders a deterministic `128x128` Watch Dogs cyan diamond reticle fallback bitmap.

### 2. Collapsed and expanded RemoteViews XML layouts

1. `app/src/main/res/layout/notification_watchdogs_collapsed.xml` (`64dp` height):
   * Root `LinearLayout` (`horizontal`, `#121822` background with `1dp` `#2D3648` border via `notification_watchdogs_root_bg.xml`).
   * Left status bar (`ImageView` `@+id/notif_status_bar`, `4dp` width, `match_parent` height, `#2CE5A7` when playing, `#25E2FF` when paused).
   * Framed cover thumbnail (`ImageView` `@+id/notif_artwork`, `48dp x 48dp`, `8dp` start margin).
   * Center metadata `LinearLayout` (`0dp`, `weight=1`, `vertical`, `8dp` horizontal margin):
     * `@+id/notif_telemetry_tag`: `10sp` bold monospace/condensed uppercase text (`ctOS // STREAMING` in `#2CE5A7` when playing, `ctOS // PAUSED` in `#25E2FF` when paused).
     * `@+id/notif_title`: `14sp` bold `#FFFFFF` single-line ellipsized track title.
     * `@+id/notif_artist`: `12sp` `#9AB0C8` single-line ellipsized artist name.
   * Right transport row (`LinearLayout`, `horizontal`, centered vertically, `6dp` end margin):
     * `@+id/notif_btn_prev`: `36dp x 36dp` `ImageButton` (`#1E2533` background, `#FFFFFF` skip-previous icon).
     * `@+id/notif_btn_play_pause`: `36dp x 36dp` `ImageButton` (`#25E2FF` background, `#141923` play/pause icon, `4dp` horizontal margin).
     * `@+id/notif_btn_next`: `36dp x 36dp` `ImageButton` (`#1E2533` background, `#FFFFFF` skip-next icon).
2. `app/src/main/res/layout/notification_watchdogs_expanded.xml`:
   * Root `LinearLayout` (`vertical`, `notification_watchdogs_root_bg.xml`).
   * Top header strip (`LinearLayout` `@+id/notif_header_strip`, `22dp` height, `#25E2FF` background, `8dp` horizontal padding):
     * `@+id/notif_header_title`: `11sp` bold `#141923` `NOW PLAYING // PROFILER` (`0dp`, `weight=1`).
     * `@+id/notif_header_queue`: `11sp` bold `#141923` queue index (`01 / 12` or `IDLE`).
   * Main profiler row (`LinearLayout`, `horizontal`, `8dp` padding, `#121822` background):
     * `@+id/notif_artwork`: `72dp x 72dp` framed ScoutX cover art `ImageView`.
     * Right column (`LinearLayout`, `0dp`, `weight=1`, `vertical`, `8dp` start margin):
       * ScoutX white title block (`LinearLayout`, `vertical`, `#FFFFFF` background, `6dp` horizontal and `4dp` vertical padding):
         * `@+id/notif_title`: `14sp` bold `#141923` single-line track title.
         * `@+id/notif_artist`: `12sp` `#475569` single-line artist and album subtitle.
       * Telemetry progress row (`LinearLayout`, `vertical`, `#141923` background, `6dp` horizontal and `4dp` vertical padding, `4dp` top margin):
         * `@+id/notif_progress`: Horizontal `ProgressBar` (`max=1000`, `4dp` height, `#25E2FF` progress drawable on `#1E2533` track via `notification_watchdogs_progress.xml`).
         * `@+id/notif_timecode`: `10sp` bold `#25E2FF` timecode and state readout (`01:15 / 03:42 // STREAM READY`).
   * Bottom tactical action deck (`LinearLayout`, `horizontal`, `44dp` height, `#1A1F2B` background, `4dp` padding):
     * Five equal-weight sharp rectangular `ImageButton` controls (`36dp` height, `2dp` horizontal margins):
       * `@+id/notif_btn_like`: `#1E2533` background, `favorite` (`#2CE5A7` tint) or `favorite_border` (`#FFFFFF` tint).
       * `@+id/notif_btn_prev`: `#1E2533` background, `#FFFFFF` `skip_previous` icon.
       * `@+id/notif_btn_play_pause`: `#25E2FF` cyan background, `#141923` `pause` or `play` icon.
       * `@+id/notif_btn_next`: `#1E2533` background, `#FFFFFF` `skip_next` icon.
       * `@+id/notif_btn_repeat`: `#1E2533` background, `repeat` / `repeat_one_on` / `repeat_on` icon (`#2CE5A7` tint when repeat is active, `#FFFFFF` when off).

### 3. Service action handling (`MusicService.kt`)

* Add notification action constants in `MusicService.companion`:
  * `ACTION_NOTIFICATION_PLAY_PAUSE = "moe.rukamori.archivetune.action.NOTIFICATION_PLAY_PAUSE"`
  * `ACTION_NOTIFICATION_PREVIOUS = "moe.rukamori.archivetune.action.NOTIFICATION_PREVIOUS"`
  * `ACTION_NOTIFICATION_NEXT = "moe.rukamori.archivetune.action.NOTIFICATION_NEXT"`
  * `ACTION_NOTIFICATION_TOGGLE_LIKE = "moe.rukamori.archivetune.action.NOTIFICATION_TOGGLE_LIKE"`
  * `ACTION_NOTIFICATION_CYCLE_REPEAT = "moe.rukamori.archivetune.action.NOTIFICATION_CYCLE_REPEAT"`
* Handle these actions in `MusicService.onStartCommand(...)`:
  * `ACTION_NOTIFICATION_PLAY_PAUSE`: Toggles `player.pause()` / `player.play()`.
  * `ACTION_NOTIFICATION_PREVIOUS`: Calls `player.seekToPreviousMediaItem()` (or `seekToPrevious()`), prepares, and plays.
  * `ACTION_NOTIFICATION_NEXT`: Calls `player.seekToNextMediaItem()` (or `seekToNext()`), prepares, and plays.
  * `ACTION_NOTIFICATION_TOGGLE_LIKE`: Calls `toggleLike()`.
  * `ACTION_NOTIFICATION_CYCLE_REPEAT`: Cycles `player.repeatMode` (`REPEAT_MODE_OFF -> REPEAT_MODE_ALL -> REPEAT_MODE_ONE -> REPEAT_MODE_OFF`) and calls `updateNotification()`.
* Refresh the custom notification when `currentSong` liked status, repeat mode, playback state, or media metadata changes.

## 4. Watch Dogs lockscreen and AOD HUD overlay (`moe.rukamori.archivetune.ui.player`, `aod`, `watchdogs.ui`)

### 1. Default activation and lockscreen mounting (`MainActivity.kt`, `WatchDogsAppRoot.kt`, `AodDreamService.kt`)

* Change the default value of `AodModeEnabledKey` from `false` to `true` in:
  * `MainActivity.kt` (`requestAodMode` and screen-on/keyguard check)
  * `AodDreamService.kt`
  * `AodCustomizedScreen.kt`
  * `PlayerMenu.kt`
* Automatic lockscreen trigger in `MainActivity.kt`:
  * When `Intent.ACTION_SCREEN_OFF` is received while playback is active (or resumable), `requestAodMode(requireAutoStart = true)` activates `playerConnection.aodModeEnabled.value = true`.
  * When `MainActivity.onStart()` or `onResume()` runs while the device keyguard is locked (`getSystemService<KeyguardManager>()?.isKeyguardLocked == true`) and `hasRestorablePlayback(connection)` is `true` and `AodModeEnabledKey` is enabled, `MainActivity` sets `connection.aodModeEnabled.value = true` so waking the phone onto the lockscreen immediately presents the Watch Dogs lockscreen HUD.
  * When the user exits/unlocks the lockscreen HUD (`onExitAod`), `connection.aodModeEnabled.value` is set to `false` and, if `KeyguardManager.isKeyguardLocked` is `true` on API 26+, `KeyguardManager.requestDismissKeyguard(this, null)` prompts the system unlock into the main player.
* Lockscreen overlay mounting in `WatchDogsAppRoot.kt`:
  * Observe `val aodModeEnabled by (playerConnection?.aodModeEnabled ?: MutableStateFlow(false)).collectAsStateWithLifecycle()`.
  * Obtain `val visualizerFrame by bridgeViewModel.visualizerFrame.collectAsStateWithLifecycle()`.
  * When `aodModeEnabled` is `true`, render `AodPlayerScreen(...)` in a full-screen top-level `Box(modifier = Modifier.fillMaxSize().zIndex(100f))` above `WatchDogsOsScaffold`, passing `mediaMetadata`, `isPlaying`, `positionMs`, `durationMs`, `sliderPosition`, `canSkipPrevious`, `canSkipNext`, `isLiked`, `visualizerFrame`, `lyricsText`, and callbacks (`onPlayPause`, `onSkipPrevious`, `onSkipNext`, `onToggleLike`, `onSeek`, `onSeekFinished`, `onExit`).

### 2. Watch Dogs Lockscreen HUD layout (`AodPlayerScreen.kt`, `AodClockWidget.kt`, `AodTouchLockOverlay.kt`)

Reskin `AodPlayerScreen` into the Watch Dogs ScoutX and ctOS lockscreen terminal while preserving burn-in pixel shift (`AodPixelShiftEnabledKey`), auto-dimming (`AodAutoDimmingKey`), proximity blackout (`AodProximityBlackoutKey`), and touch-lock state (`AodTouchLockEnabledKey`):

1. **Background canvas**:
   * Uses `Modifier.watchDogsGridBackground()` (`#1A1F2B` slate canvas with isometric grid lines) in active mode, switching to `#05070A` (`TelemetryFill` / pure dark) when `isAmbient` or `backgroundStyle == AodBackgroundStyle.PURE_BLACK` with dimmed alpha.
2. **Top ctOS terminal status and clock block (`AodClockWidget.kt`)**:
   * Top status strip (`24.dp` height, `#FFFFFF` background, `#141923` bold `Barlow Condensed` text):
     * Left: `ctOS // LOCKED TERMINAL` with a `#25E2FF` cyan square indicator.
     * Right: Live battery readout (`BAT // 85%` or `CHG // 85%`) and stream badge (`AUDIO // LIVE` or `STANDBY`).
   * Digital clock block (`AodClockWidget`):
     * Renders tabular hours and minutes in `BarlowCondensedFontFamily` (`56.sp` bold `#FFFFFF` with `#25E2FF` cyan colon/accent) and an uppercase telemetry date bar (`[ MON // NOV 23 // SECTOR 01 ]` in `12.sp` bold `#25E2FF` and `#9AB0C8`).
3. **Center ScoutX cover frame and live FFT spectrum**:
   * 1 to 1 square ScoutX cover art box (`220.dp` to `260.dp` adaptive size) framed by a `2.dp` `#FFFFFF` border (`0.dp` corner radius) and `#E8441A` corner `+` ticks:
     * Renders cover art via `AsyncImage` or a `#141923` dark card with a rotated `#25E2FF` diamond glyph when no thumbnail is present.
     * Top-left corner displays a `#141923` HUD badge (`[SCOUTX // AUDIO_FEED]`).
     * Horizontal drag gestures exceeding `48.dp` trigger `onSkipPrevious()` or `onSkipNext()`.
     * Bottom inside edge of the cover frame renders `LiveSpectrumOverlay(frame = visualizerFrame, displayMode = SpectrumDisplayMode.FFT_BARS)` (`48.dp` height).
   * Attached solid `#FFFFFF` ScoutX title block (`fillMaxWidth()`, `10.dp` padding):
     * Displays bold uppercase track title (`16.sp` `#141923`), artist and album subtitle (`12.sp` `#475569`), and a sharp status tag (`#2CE5A7` `PLAYING` or `#25E2FF` `PAUSED`).
4. **Bottom-first thumb zone deck**:
   * **Synced Lyric Ribbon** (`40.dp` height, `#25E2FF` cyan background, `#141923` bold text):
     * Displays `-> "<ACTIVE LYRIC LINE>"` from `AodLyricsTickerData.textAt(...)`, or `-> "ctOS // AUDIO TELEMETRY READY"` when no synced lyric line is active.
   * **Telemetry Scrubber Deck** (`#121822` fill, `1.dp` `#2D3648` border, `8.dp` padding):
     * Custom sharp progress bar (`6.dp` height, `#25E2FF` active fill on `#1E2533` track) with drag/tap seeking and tabular `#25E2FF` current and total timecodes (`01:24` / `03:45`).
   * **Tactical Transport Row** (`48.dp` height, `4.dp` horizontal gaps):
     * Five sharp rectangular buttons (`>= 48.dp` touch target, `1.dp` `#2D3648` border):
       1. `LOCK` (`#1E2533` fill, locks touch input via `isLocked = true`).
       2. `PREV` (`#1E2533` fill, `onSkipPrevious`).
       3. `PLAY / PAUSE` (`#25E2FF` cyan fill, `#141923` icon and label, `onPlayPause`).
       4. `NEXT` (`#1E2533` fill, `onSkipNext`).
       5. `LIKE` (`#1E2533` fill, `#2CE5A7` mint icon when liked, `onToggleLike`).
   * **Unlock Terminal Bar** (`44.dp` height, `#121822` fill, `1.dp` `#25E2FF` cyan border):
     * Displays `[ TAP OR SWIPE TO UNLOCK TERMINAL // RETURN ● ]` in bold `#25E2FF` `Barlow Condensed` text.
     * Supports both tap and horizontal slide gesture to invoke `onExit()`.
5. **ctOS Touch Lock Overlay (`AodTouchLockOverlay.kt`)**:
   * Replaces rounded `28.dp` pills with sharp rectangular ctOS security panels (`#121822` fill, `1.dp` `#25E2FF` border, `#E8441A` `[TERMINAL INPUT LOCKED]` warning tag, and a rectangular `#25E2FF` cyan slide-to-unlock or hold-to-override progress bar).

## 5. Testing and verification

1. **Widget unit tests (`app/src/test/kotlin/moe/rukamori/archivetune/widget/WatchDogsWidgetDesignTest.kt`)**:
   * Verify `WidgetPalette` uses deterministic Watch Dogs colors (`#25E2FF`, `#2CE5A7`, `#121822`, `#FFFFFF`).
   * Verify `WidgetArtworkCache` ScoutX square and ctOS radar bitmap framing produces non-null bitmaps with expected dimensions and border pixels.
2. **Notification Robolectric tests (`app/src/test/kotlin/moe/rukamori/archivetune/playback/ArchiveTuneMediaNotificationProviderTest.kt`)**:
   * Verify `createNotification` produces a notification with non-null `contentView` (`notification_watchdogs_collapsed`) and `bigContentView` (`notification_watchdogs_expanded`).
   * Verify track title, artist, telemetry tag, queue counter, and transport `PendingIntent` actions (`ACTION_NOTIFICATION_PLAY_PAUSE`, `ACTION_NOTIFICATION_PREVIOUS`, `ACTION_NOTIFICATION_NEXT`, `ACTION_NOTIFICATION_TOGGLE_LIKE`, `ACTION_NOTIFICATION_CYCLE_REPEAT`) are bound.
3. **Lockscreen and AOD Robolectric Compose UI tests (`app/src/test/kotlin/moe/rukamori/archivetune/watchdogs/ui/WatchDogsLockscreenAodTest.kt`)**:
   * Verify `AodPlayerScreen` renders the `ctOS // LOCKED TERMINAL` status header, clock readout, ScoutX title block, lyric ribbon, transport controls (`PLAY / PAUSE`, `PREV`, `NEXT`, `LIKE`, `LOCK`), and `[ TAP OR SWIPE TO UNLOCK TERMINAL // RETURN ● ]` unlock bar.
   * Verify tapping the transport and unlock controls invokes `onPlayPause`, `onSkipPrevious`, `onSkipNext`, `onToggleLike`, and `onExit`.
4. **Full test suite and build verification**:
   * Run `./gradlew testFossDebugUnitTest` and `./gradlew assembleFossDebug` with zero compilation or test failures.
