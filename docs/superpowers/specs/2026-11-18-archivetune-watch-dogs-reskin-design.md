# ArchiveTune Watch Dogs HUD and backend integration design specification

## Overview and goals

This specification replaces ArchiveTune's stock Material3 and YouTube Music screens with the custom Watch Dogs 1 and Watch Dogs 2 HUD screen system (`WatchDogsOsScaffold`, `TriangleHubScreen`, `GridBrowserScreen`, `PlaylistsPanel`, `ProfilerPlayerScreen`, and bottom-anchored modular drawers `LyricsDrawer`, `EqualizerDrawer`, and `QueueDrawer`) while wiring those screens directly to ArchiveTune's playback, local database, and online YouTube Music streaming backend.

Core requirements:
* Mount `WatchDogsAppRoot` and `WatchDogsOsScaffold` as the primary UI in `MainActivity`, replacing ArchiveTune's stock `Scaffold`, `TopAppBar`, `MiniPlayer`, and `BottomSheetPlayer`.
* Bring back the 8-node isometric `TriangleHubScreen` with exact barycentric hit testing (`TriangleHitDetector`), the 2-column DedSec `GridBrowserScreen` with inverted `#FFFFFF` active tiles and dense track lists, and the `ProfilerPlayerScreen` with the 1 to 1 ScoutX cover frame, 60fps FFT spectrum overlay, solid white title block, cyan lyric ribbon, 3-column Watch Dogs 1 Bento row (`SPECTRUM`, `EQUALIZER`, `UP NEXT`), and bottom-anchored slide-up drawers (`LyricsDrawer`, `EqualizerDrawer`, `QueueDrawer`).
* Enforce the one-handed mobile control layout (`bottomFirst = !isDualPane`) on compact phones (`width < 600dp`), keeping the upper viewport passive and placing all interactive controls (`>= 44.dp` touch targets) in the lower thumb zone while preserving the two-pane split deck on wide screens (`width >= 600dp`).
* Connect every screen through `WatchDogsBridgeViewModel` to ArchiveTune's `MusicDatabase`, `PlayerConnection`, `MusicService`, `DownloadUtil`, `YouTube` online search and feed APIs, `LyricsHelper`, `MediaStore` scanner, `.m3u8` playlist import/export, and hardware `Equalizer`/`BassBoost` DSP.
* Retain access to ArchiveTune's native track action menus (`SongMenu`, Download, Start Radio, Play Next, Add to Playlist, Together, Sleep Timer, Playback Speed, Audio Output) and system screens (`SettingsScreen`, `LoginScreen`, `AccountScreen`, `MusicRecognitionScreen`) inside the Watch Dogs HUD frame.

## 1. Visual design system and color tokens

All screens share the deterministic Watch Dogs ctOS and DedSec palette and typography defined in `moe.rukamori.archivetune.watchdogs`:

* Color tokens (`WatchDogsTokens.kt`):
  * `SlateCanvas = Color(0xFF0A0D12)` (primary background canvas)
  * `GridLine = Color(0xFF131924)` (`1.dp` isometric 30/60/150-degree triangle and hexagon mesh lines)
  * `PanelFill = Color(0xFF141923)` (elevated panel, card, and row fill)
  * `NavStripFill = Color(0xFF121722)` (skewed navigation strip fill)
  * `TelemetryFill = Color(0xFF05070A)` (telemetry bar fill)
  * `BorderStroke = Color(0xFF263142)` (`1.dp` structural borders)
  * `CtOsCyan = Color(0xFF1FB6F0)` (primary interactive accent)
  * `CtOsCyanDark = Color(0xFF159CD8)` (timecode and secondary cyan text on light backgrounds)
  * `DedSecMint = Color(0xFF2CE5A7)` (active tab, active triangle, playing indicator, and active lyric accent)
  * `DedSecMintDarkText = Color(0xFF052017)` (dark text over Mint fills)
  * `SignalOrange = Color(0xFFE8441A)` (alert banner and triangle vertex `+` badge accent)
  * `HudWhite = Color(0xFFFFFFFF)` (high-contrast OS strips, ScoutX frame, title block, and inverted active tiles)
  * `HudLightGrey = Color(0xFFF4F6F9)` (persistent transport scrubber deck fill)
  * `MutedSlateText = Color(0xFF4A5568)` (subtitle text on light HUD blocks)
* Typography (`Type.kt`):
  * Headings, HUD badges, skewed tab labels, and uppercase banners use `Barlow Condensed` (weights 600, 700, 800).
  * Track titles, artist subtitles, tabular timecodes, and list rows use `Inter` (weights 400, 600, 700, 800).

## 2. Shared OS shell and responsive navigation (`WatchDogsOsScaffold` and `WatchDogsAppRoot`)

### 1. Compact bottom-first layout (`width < 600dp`, `compactBottomFirst = true`)

On compact phones, `WatchDogsOsScaffold` stacks bars from top to bottom so passive telemetry stays at the top and all interactive bars dock in the lower thumb zone:
1. `TopOsStatusBar` (`24.dp` height, `#FFFFFF` background, `#0A0D12` text) displaying a cyan circle `+` badge, current scanner/network/playback status readout on the left, and live system clock on the right.
2. `TelemetryProgressStrip` (`22.dp` height, `#05070A` background) displaying a `#1FB6F0` to `#2CE5A7` gradient indicator bar, active audio codec and bitrate (`FLAC`, `OPUS`, `AAC`, kHz/kbps from `PlayerConnection.currentFormat`) plus indexed track count on the left, and a `#FFFFFF` `DSP // READY` or `EQ ON` pill badge on the right.
3. Screen content (`Modifier.weight(1f)`):
   * Driven by a `HorizontalPager` across `WatchDogsDestination.entries` (`HUB`, `BROWSER`, `PLAYER`).
   * `userScrollEnabled` is set to `!hasVisibleDrawer && activeSystemRoute == null` so Equalizer sliders and secondary system screens never conflict with horizontal page swipes.
   * When an ArchiveTune system route (`settings`, `login`, `account`, `music_recognition`) is opened, it renders in an embedded overlay container inside the content slot and closes back to the active HUD destination on `Return ●` or `Hex Home`.
4. `SkewedNavStrip` (`42.dp` height, `#121722` background, `1.dp` `#263142` border) containing `44.dp+` `[LB]` and `[RB]` cycle buttons flanking three `-14deg` skewed parallelogram tabs (`HUB`, `BROWSER`, `PLAYER`, `minHeight = 44.dp`) and a `44.dp` `SYS` button that opens ArchiveTune Settings. Active tabs fill with `#2CE5A7` Mint and `#052017` text.
5. `WhiteTransportScrubberBar` (`52.dp` height, `#F4F6F9` background) docked above the footer (hidden automatically when `WindowInsets.isImeVisible` is `true`):
   * Interactive `28.dp` touch box along the top edge centering a `4.dp` `#1FB6F0` progress bar with tabular `#159CD8` current and total timecodes on the left and right.
   * Centered `44.dp` to `48.dp` transport controls (`Repeat`, `Previous`, `Play/Pause`, `Next`, `Shuffle`) plus a clickable track summary that navigates to `PLAYER`.
6. `BottomOsFooterBar` (`40.dp` height, `#FFFFFF` background, hidden when `WindowInsets.isImeVisible` is `true`) providing three `48.dp+` full-height thumb buttons:
   * Left (`● Select`) invokes `resolveFooterSelectAction(destination, isSearchExpanded, drawerMode)`.
   * Center (ctOS Hex icon) closes any open system route or drawer and navigates to `HUB`.
   * Right (`Return ●`) invokes `resolveBackAction(...)`.

### 2. Wide dual-pane split layout (`width >= 600dp`, `isDualPane = true`)

On medium and expanded screens (`compactBottomFirst = false`), `SkewedNavStrip` docks at the top below `TelemetryProgressStrip`, and the content area renders a two-pane split layout with an `8.dp` gap:
* Left pane (`45%` width) permanently locks `ProfilerPlayerScreen`.
* Right pane (`55%` width) renders `TriangleHubScreen` or `GridBrowserScreen`.

### 3. Deterministic back and select routing (`WatchDogsNavigation.kt`)

* `resolveFooterSelectAction(destination, isSearchExpanded, drawerMode)`:
  * On `HUB`, triggers the currently highlighted `selectedHubAction`.
  * On `BROWSER`, toggles `isSearchExpanded` (or opens the inline playlist creator when `browserCategory == PLAYLISTS` and no playlist is open).
  * On `PLAYER`, toggles `ProfilerDrawerMode.QUEUE` between open and `NONE`.
* `resolveBackAction(...)` resolves in priority order:
  1. `CLOSE_SYSTEM_ROUTE` (when ArchiveTune Settings/Login/Account is open).
  2. `CLOSE_DRAWER` (when `LyricsDrawer`, `EqualizerDrawer`, or `QueueDrawer` is open).
  3. `CLOSE_PLAYLIST` (when inside a selected playlist).
  4. `COLLAPSE_PLAYLIST_CREATOR` (when inline playlist creation is expanded).
  5. `CLEAR_BROWSER_FILTER` (when drilled into an Album, Artist, Folder, or Feed section).
  6. `CLEAR_SEARCH_QUERY` (when `searchQuery.isNotBlank()`).
  7. `COLLAPSE_SEARCH` (when `isSearchExpanded` is `true`).
  8. `POP_DESTINATION` or `FALLBACK_TO_HUB`.

## 3. Screen geometries and bottom-first layouts

### 1. Isometric Triangle Hub (`TriangleHubScreen.kt` and `TriangleHitDetector.kt`)

When `bottomFirst = true`, `TriangleHubScreen` splits vertically into an upper passive readout and a lower interactive mesh:
* Upper passive zone (`35%` to `40%` height):
  * Displays the `MUSIC ON DEMAND` header ribbon and the `#2CE5A7` Mint `Audio Stream READY!` telemetry bar.
  * Renders a passive ScoutX summary card showing the active track's cover art (or cyan diamond glyph), track title, artist name, and indexed local + downloaded track count.
* Lower thumb zone (`60%` to `65%` height):
  * Renders the 8 interlocking isometric triangles inside a `BoxWithConstraints` using `GenericShape` clipping and `Canvas` strokes (`1.dp` `#263142`), hit-tested by `TriangleHitDetector` using barycentric coordinates `(u, v, w)` across vertices `(A, B, C)` so diagonal edges register taps with zero overlap:
    1. `NOW PLAYING` (navigates to `PLAYER`)
    2. `ALL SONGS` (navigates to `BROWSER` with category `SONGS`)
    3. `ALBUMS` (navigates to `BROWSER` with category `ALBUMS`)
    4. `ARTISTS` (navigates to `BROWSER` with category `ARTISTS`)
    5. `YT FEED` (navigates to `BROWSER` with category `YT_FEED`)
    6. `PLAYLISTS` (navigates to `BROWSER` with category `PLAYLISTS`)
    7. `EQUALIZER` (navigates to `PLAYER` and opens `EqualizerDrawer`)
    8. `LYRICS` (navigates to `PLAYER` and opens `LyricsDrawer`)
  * Inactive triangles render monochrome/duotone cover art collages with `#141923` dark overlays, white `Barlow Condensed` labels, and `#E8441A` `+` vertex markers. The selected or active triangle fills with solid `#2CE5A7` Mint and `#052017` text.
  * Directly below the triangle mesh sits a `44.dp` quick-action strip (`CATEGORIES`, `ONLINE SEARCH`, `SETTINGS`).

### 2. Two-column DedSec Grid Browser (`GridBrowserScreen.kt` and `PlaylistsPanel.kt`)

`GridBrowserScreen` renders both local library records (`MusicDatabase` + `MediaStoreScanner`) and online YouTube Music feeds/search results in the Watch Dogs 2 Media App and DedSec Operations style:
* Upper content zone (`Modifier.weight(1f)`):
  * `TwoColumnCardGrid` displays a 2-column grid of sharp rectangular HUD tiles (`#141923` fill, `1.dp` `#263142` border, `#1FB6F0` `+` markers, monochrome/duotone artwork headers, and track count badges) for `ALBUMS`, `ARTISTS`, `FOLDERS`, `PLAYLISTS`, and `YT_FEED` sections. Selected or currently playing tiles invert to solid `#FFFFFF` with `#0A0D12` text.
  * `TrackDenseList` renders dense track rows for `SONGS`, `DOWNLOADS`, online song results, and drilled-down Albums/Artists/Folders/Playlists. Each row includes tabular index numbering, track title, artist/album subtitle, a `44.dp` favorite toggle button, and a `44.dp` `...` menu button that invokes ArchiveTune's native `SongMenu` inside `LocalMenuState`. The active playing track highlights with a `3.dp` `#1FB6F0` left border and `#2CE5A7` mini-spectrum indicator.
  * When `bottomFirst = true`, both `TwoColumnCardGrid` and `TrackDenseList` use `Arrangement.spacedBy(..., Alignment.Bottom)` so short lists anchor at the bottom edge right above the thumb deck while keeping top-to-bottom `1..N` ordering.
* Bottom Browser deck (stacked above `SkewedNavStrip` when `bottomFirst = true`):
  1. Optional `DrillDownHeader` (`44.dp` height) when drilled into an Album, Artist, Folder, or Feed section, providing a `44.dp` Back button and `PLAY ALL` / `SHUFFLE` buttons.
  2. Collapsible `BrowserSearchBar` (`48.dp` height), visible when `isSearchExpanded` is `true` or `searchQuery.isNotBlank()`, containing the search text field, a `44.dp` `LOCAL / ONLINE` source toggle pill (switching between local library filtering and live YouTube Music search), a `44.dp` Clear/Collapse `X` button, and a `44.dp` `SCAN` action.
  3. Unified category and action row (`48.dp` height) containing horizontally scrollable `44.dp` HUD category pills (`SONGS`, `ALBUMS`, `ARTISTS`, `FOLDERS`, `PLAYLISTS`, `DOWNLOADS`, `YT FEED`) on the left and pinned `44.dp` `SEARCH` and `SCAN` buttons on the right.
* `PlaylistsPanel`:
  * Displays the 2-column playlist grid above a bottom `44.dp` action bar with `+ NEW PLAYLIST` and `IMPORT M3U8`. Tapping `+ NEW PLAYLIST` opens an inline playlist name input with `44.dp` `CREATE` and `CANCEL` buttons directly above that bar.
  * Selecting a playlist displays its reorderable track list above a bottom-docked `#1FB6F0` `PLAYLIST // <NAME>` bar with `44.dp` `BACK`, `EXPORT M3U8`, and `DELETE` buttons.

### 3. Big-cover modular Profiler Player (`ProfilerPlayerScreen.kt` and drawers)

`ProfilerPlayerScreen` implements the Watch Dogs 2 ScoutX hero card and Watch Dogs 1 Profiler Bento layout:
* Top header ribbon (`24.dp` height, `#1FB6F0` fill, `#041218` bold `Barlow Condensed` text) displays `NOW PLAYING // PROFILER` on the left and the queue index (`04 / 18`) on the right.
* Large 1 to 1 square ScoutX cover art card framed by a `2.dp` `#FFFFFF` border (`0.dp` corner radius):
  * Renders high-resolution local or YouTube Music cover art, falling back to a rotated `#1FB6F0` diamond note graphic over a dark gradient.
  * Top-left corner holds a passive codec/bitrate HUD badge (`48kHz FLAC` or `OPUS 160kbps`).
  * Horizontal drag gestures across the cover art box exceeding `48.dp` trigger `seekToPrevious()` or `seekToNext()`.
  * Along the bottom inside edge of the cover frame, `SpectrumOverlay` renders 16 logarithmic FFT spectrum bars alternating `#1FB6F0` and `#2CE5A7` (or `#2CE5A7` oscilloscope waveform) at 60fps.
* Solid `#FFFFFF` ScoutX title block attached directly below the cover frame:
  * Displays track title (`15.sp` bold `#0A0D12`), artist and album subtitle (`11.sp` `#4A5568`), and three `44.dp` HUD action buttons:
    * `FAVORITE` (toggles liked status in `MusicDatabase` and highlights in `#2CE5A7` Mint when active).
    * `LRC` (toggles `LyricsDrawer`).
    * `MENU (...)` (opens ArchiveTune's native `SongMenu` / player actions sheet for Download, Start Radio, Sleep Timer, Playback Speed/Pitch, Audio Output, and Together).
* Bottom player controls (docked above `SkewedNavStrip` when `bottomFirst = true`):
  * Dismissible `#E8441A` HUD error banner (`44.dp` height, `STREAM READ ERROR // ...`) when playback fails.
  * Full-width `#1FB6F0` Lyric Ribbon (`44.dp` height) displaying the active synchronized lyric line (`-> "LYRIC TEXT"`). Tapping opens `LyricsDrawer`.
  * 3-column Watch Dogs 1 Bento row (`4.dp` gaps, `48.dp` min height):
    * Column 1 (`SPECTRUM`): cycles `FFT_BARS`, `WAVEFORM`, and `OFF`.
    * Column 2 (`EQUALIZER`): displays active preset or bass boost (`BASS +6dB` / `DSP ON`) and opens `EqualizerDrawer`.
    * Column 3 (`UP NEXT`): displays the next queued track title and opens `QueueDrawer`.
* Bottom-anchored modular drawers (`LyricsDrawer`, `EqualizerDrawer`, `QueueDrawer`):
  * When `drawerMode != ProfilerDrawerMode.NONE`, the active drawer anchors to `Alignment.BottomCenter` (`320.dp` height).
  * When `bottomFirst = true`, the `#1FB6F0` drawer header bar and its `44.dp` Close `X` button dock at the **bottom edge** of the drawer right above the Bento/Nav deck. A vertical downward drag exceeding `56.dp` dismisses the drawer.
  * `LyricsDrawer`: renders auto-scrolling timestamped lines from ArchiveTune's `LyricsEntity`, sidecar `.lrc` files, or embedded tags (`LrcParser`). The active line highlights in `#2CE5A7` Mint, and tapping any line seeks `ExoPlayer` to that timestamp.
  * `EqualizerDrawer`: binds `AudioEffectsController` (`Equalizer` and `BassBoost` attached to `ExoPlayer.audioSessionId` and persisted in `DataStore`), rendering hardware band sliders (`60Hz` to `14kHz`), a Bass Boost slider (`0..1000`), and bottom-docked `MASTER DSP STATUS` (`44.dp`) + preset chips. Displays `HARDWARE DSP UNAVAILABLE ON THIS DEVICE` if the OEM HAL throws an exception.
  * `QueueDrawer`: connects to `PlayerConnection`'s live playback queue with `44.dp` Up, Down, and Remove buttons per item and a bottom-docked `44.dp` `SAVE QUEUE AS PLAYLIST` action.

## 4. Backend bridge and DSP architecture (`moe.rukamori.archivetune.watchdogs`)

* `WatchDogsBridgeViewModel`:
  * Combines flows from `MusicDatabase` (`songs`, `albums`, `artists`, `playlists`, `downloadedSongs`, `currentLyrics`), `MediaStoreScanner` (local audio files and folder hierarchy), `HomeViewModel` / `YouTube` (online feed sections and live online search results), `PlayerConnection` (playback state, queue items, current format, visualizer frames), and `AudioEffectsController` into immutable UI states for `WatchDogsAppRoot`.
* `FftAudioProcessor` and `VisualizerEngine`:
  * Injected into `MusicService.createRenderersFactory()` via `DefaultAudioSink.DefaultAudioProcessorChain`.
  * Copies PCM samples into a lock-free 4096-float ring buffer with zero heap allocations on the audio thread and computes 16 logarithmic FFT bands (`31Hz` to `16kHz`) plus waveform samples at 60fps while the player UI is visible.
* `M3uManager` and `LrcParser`:
  * Support UTF-8 `.m3u8` playlist import/export via Storage Access Framework intents and `[mm:ss.xx]` / `[mm:ss.xxx]` synced lyric parsing with `O(log n)` binary-search lookup.

## 5. Testing and verification

1. Pure unit tests (`app/src/test/kotlin/moe/rukamori/archivetune/watchdogs/`):
   * `TriangleHitTest`: verifies barycentric point-in-triangle hit detection for interior points, exterior points, and shared diagonal edges across all 8 triangle nodes.
   * `WatchDogsNavigationTest`: verifies `resolveBackAction` priority order (`CLOSE_SYSTEM_ROUTE`, `CLOSE_DRAWER`, `CLOSE_PLAYLIST`, `COLLAPSE_PLAYLIST_CREATOR`, `CLEAR_BROWSER_FILTER`, `CLEAR_SEARCH_QUERY`, `COLLAPSE_SEARCH`, `POP_DESTINATION`) and `resolveFooterSelectAction` mapping.
   * `FftAudioProcessorTest`: verifies synthetic 100Hz, 1kHz, and 8kHz sine wave band peaks and unmodified PCM pass-through.
   * `LrcParserTest` and `M3uManagerTest`: verify LRC timestamp parsing/binary search and `.m3u8` round-trip serialization.
2. Robolectric Compose UI tests (`app/src/test/kotlin/moe/rukamori/archivetune/watchdogs/ui/`):
   * Verify compact bottom-first scaffold ordering (`TopOsStatusBar` and `TelemetryProgressStrip` at top; `SkewedNavStrip`, `WhiteTransportScrubberBar`, and `BottomOsFooterBar` in the lower half of a `390.dp x 844.dp` viewport).
   * Verify wide dual-pane preservation (`compactBottomFirst = false`).
   * Verify `>= 44.dp` touch target bounds on `BottomOsFooterBar` buttons, `SkewedNavStrip` tabs, `BrowserCategoryStrip` pills, `SEARCH`, `SCAN`, `FAVORITE`, `LRC`, `MENU`, drawer Close `X`, queue item actions, and `StoragePermissionCard` buttons.
   * Verify open drawers (`QUEUE`, `LYRICS`, `EQUALIZER`) place their Close `X` button along the bottom edge (`closeBounds.top >= bodyBounds.bottom`) and dismiss when clicked.
   * Verify lower-zone `TriangleHubScreen(bottomFirst = true)` hit testing across all 8 triangles.
3. Build verification:
   * Run `./gradlew testFossDebugUnitTest` and `./gradlew assembleFossDebug` with zero compilation or runtime errors.
