# ArchiveTune Watch Dogs UI conversion for remaining screens, settings modules, menus, and dialogs

## 1. Overview and goals

This specification completes the Watch Dogs HUD UI conversion across all remaining screens, settings modules, discovery and analytics views, bottom-sheet action menus, dialogs, onboarding, and Always-On Display (AOD) in ArchiveTune.

Core goals:
* Eliminate the duplicate outer cyan `BACK` strip in `WatchDogsAppRoot` and replace stock Material 3 `TopAppBar` and `LargeFlexibleTopAppBar` headers across sub-screens with a single unified `WatchDogsSubScreenHeader`.
* Intercept `album/{albumId}`, `artist/{artistId}`, `online_playlist/{playlistId}`, `local_playlist/{playlistId}`, `podcast/{browseId}`, and `music_recognition` routes in `WatchDogsAppRoot` so navigating from bottom-sheet menus (`SongMenu`, `YouTubeSongMenu`, `PlayerMenu`, `AlbumMenu`, `ArtistMenu`) or deep links opens the Watch Dogs `DetailScreen` or `SearchScreen` recognition mode directly.
* Replace Material 3 Expressive rounded bubbles (`RoundedCornerShape(24.dp..28.dp)`), `MaterialShapes.Ghostish` icon blobs, `SegmentedListItem` containers, and standard Material 3 switches and sliders in `Preference.kt`, `SettingsComponents.kt`, `Material3SettingsGroup.kt`, `NewMenuComponents.kt`, and `Theme.kt` with sharp `0.dp` Watch Dogs HUD components.
* Convert all 27 Settings sub-screens (`ui/screens/settings/*`) and `LoginScreen.kt` to use `WatchDogsSubScreenHeader` and sharp HUD panels while preserving every existing DataStore preference key and ViewModel binding.
* Convert all secondary discovery, browse, analytics, and drill-down routes (`MoodAndGenresScreen`, `ChartsScreen`, `StatsScreen`, `YearInMusicScreen`, `BrowseScreen`, `YouTubeBrowseScreen`, `NewReleaseScreen`, `NewsScreen`, `ViewNewsScreen`, `HistoryScreen`, `AccountScreen`, `ArtistSongsScreen`, `ArtistAlbumsScreen`, `ArtistItemsScreen`, `AutoPlaylistScreen`, `CachePlaylistScreen`, `TopPlaylistScreen`, `SpotifyPlaylistScreen`, `SpotifyLikedSongsScreen`, `LocalSongScreen`) to Watch Dogs HUD layouts.
* Convert bottom-sheet menus, dialogs, `OnboardingScreen`, and `AodModeEntryPoint` to the Watch Dogs HUD palette and typography.

## 2. Shared HUD primitives, sub-screen chrome, and route interception

### 1. Unified sub-screen header (`WatchDogsSubScreenHeader`)

File: `app/src/main/kotlin/moe/rukamori/archivetune/watchdogs/ui/components/WatchDogsSubScreenHeader.kt`

* Renders a `44.dp` minimum-height horizontal bar (`#121822` `WatchDogsTokens.PanelFill` background, `1.dp` `#2D3648` `WatchDogsTokens.BorderStroke` border).
* Left slot (`minWidth = 64.dp`, `minHeight = 44.dp`, `testTag = "subscreen_back_button"`): displays `< BACK` in `FontFamily.Monospace`, `11.sp` bold, `#25E2FF` `WatchDogsTokens.CtOsCyan`, invoking `onBack`.
* Center slot: displays the uppercase screen title in `BarlowCondensedFontFamily`, `13.sp` extra-bold, `#FFFFFF` `WatchDogsTokens.HudWhite`, `1.2.sp` letter spacing, single-line ellipsis.
* Right slot: renders an optional monospace tag badge (`10.sp` bold `#9AB0C8` `WatchDogsTokens.OnSurfaceMuted` or `#2CE5A7` `WatchDogsTokens.DedSecMint`) and optional trailing action buttons (`44.dp` minimum touch targets).
* In `WatchDogsAppRoot.kt`, remove the outer `44.dp` cyan `BACK` row above `systemOverlayContent()` so sub-screens display a single unified header bar.

### 2. Entity detail and recognition route interception (`WatchDogsAppRoot.kt` and `WatchDogsBridgeViewModel.kt`)

When `navController` navigates to an entity detail or recognition route from a bottom-sheet menu or external intent, `WatchDogsAppRoot` intercepts the route in `LaunchedEffect(currentBackStack)`:
* `album/{albumId}`: calls `bridgeViewModel.openAlbumById(albumId)`, pops back to `"watchdogs_idle"`, sets `showSystemOverlay = false`, and renders `DetailScreen`.
* `artist/{artistId}`: calls `bridgeViewModel.openArtistById(artistId)`, pops back to `"watchdogs_idle"`, sets `showSystemOverlay = false`, and renders `DetailScreen`.
* `online_playlist/{playlistId}` and `local_playlist/{playlistId}`: calls `bridgeViewModel.openPlaylistById(playlistId)`, pops back to `"watchdogs_idle"`, sets `showSystemOverlay = false`, and renders `DetailScreen`.
* `podcast/{browseId}`: calls `bridgeViewModel.openPodcastById(browseId)`, pops back to `"watchdogs_idle"`, sets `showSystemOverlay = false`, and renders `DetailScreen`.
* `music_recognition`: activates `isRecognitionMode = true`, navigates `navState` to `WatchDogsDestination.SEARCH`, pops back to `"watchdogs_idle"`, and sets `showSystemOverlay = false`.

### 3. Global theme shapes and preference primitives (`Theme.kt`, `Preference.kt`, `SettingsComponents.kt`, `Material3SettingsGroup.kt`)

* `Theme.kt`:
  * Configure `Shapes` in `ArchiveTuneTheme` to use `RoundedCornerShape(0.dp)` across `extraSmall`, `small`, `medium`, `large`, and `extraLarge` so all Material 3 surfaces, cards, and segmented items default to sharp HUD corners.
* `Preference.kt`:
  * `PreferenceGroupTitle`: renders a `3.dp x 14.dp` `#25E2FF` left accent bar, uppercase `FontFamily.Monospace` `10.sp` bold `#25E2FF` title, and a `1.dp` `#2D3648` horizontal rule.
  * `PreferenceGroup`: stacks child entries with `4.dp` vertical spacing and `10.dp` horizontal padding on `#1A1F2B` `SlateCanvas`.
  * `PreferenceEntry`:
    * Sharp `0.dp` `#121822` `PanelFill` container with `1.dp` `#2D3648` `BorderStroke` border (`minHeight = 60.dp`, horizontal padding `12.dp`, vertical padding `10.dp`).
    * Leading icon frame (when `icon != null`): `36.dp` square `#1E2533` `PanelElevatedFill` box with `1.dp` `#2D3648` border and `#25E2FF` `CtOsCyan` icon tint (replacing `MaterialShapes.Ghostish`).
    * Title in `InterFontFamily` `13.sp` bold `#FFFFFF` `HudWhite`; description in `InterFontFamily` `11.sp` `#9AB0C8` `OnSurfaceMuted`.
  * `SwitchPreference`:
    * Replaces the Material 3 pill `Switch` with a sharp rectangular HUD toggle (`52.dp x 24.dp`):
      * Checked state: `#2CE5A7` `DedSecMint` fill, `1.dp` `#2CE5A7` border, and `#141923` `DarkInk` `FontFamily.Monospace` `10.sp` extra-bold `ON` label with a right `#141923` indicator block.
      * Unchecked state: `#1E2533` `PanelElevatedFill` fill, `1.dp` `#2D3648` border, and `#9AB0C8` `OnSurfaceMuted` `FontFamily.Monospace` `10.sp` bold `OFF` label with a left `#2D3648` indicator block.
  * `SliderPreference`:
    * Renders the current value in a `#1E2533` monospace badge (`1.dp` `#25E2FF` border, `#25E2FF` `10.sp` bold text) and styles the slider track with `#25E2FF` active fill over `#232A38` `GridLine` inactive track.
  * `SegmentedPreference`:
    * Renders options as a horizontal row of sharp `0.dp` HUD buttons (`#25E2FF` fill with `#141923` bold text when selected; `#1E2533` fill with `1.dp` `#2D3648` border and `#FFFFFF` text when unselected).
  * `ListPreference`, `EnumListPreference`, and `EditTextPreference`:
    * Use `DefaultDialog` (`0.dp` corners, `#121822` fill, `1.dp` `#2D3648` border, `3.dp` `#25E2FF` top accent strip) with sharp `#1E2533` option rows (`2.dp` `#25E2FF` border and `#2CE5A7` Mint square indicator when selected).
* `SettingsComponents.kt` and `Material3SettingsGroup.kt`:
  * Reskin `SettingsProfileHeader`, `SettingsSectionHeader`, `SettingsGroupCard`, `SettingsItemRow`, and `Material3SettingsGroup` to use `0.dp` `#121822` containers, `1.dp` `#2D3648` borders, `36.dp` square `#1E2533` icon frames, and `#25E2FF` / `#2CE5A7` status badges.

## 3. Settings sub-screens and LoginScreen (`ui/screens/settings/*` and `LoginScreen.kt`)

All 27 settings routes and `LoginScreen.kt` replace their Material 3 `TopAppBar` or `LargeFlexibleTopAppBar` with `WatchDogsSubScreenHeader` and use `#1A1F2B` `SlateCanvas` backgrounds:

1. **Account, Integrations, and Authentication (`AccountSettings.kt`, `IntegrationScreen.kt`, `AiIntegrationSettings.kt`, `LastFMSettings.kt`, `DiscordSettings.kt`, `DiscordExperimental.kt`, `LoginScreen.kt`)**:
   * `AccountSettings.kt`: replaces rounded profile cards and `SegmentedListItem` blocks with sharp `#121822` HUD account panels (`2.dp` `#FFFFFF` border on active account, `1.dp` `#2D3648` border on secondary cards, square avatar frame, `#2CE5A7` `SYNCED` / `#9AB0C8` `LOCAL` status pills, and sharp `#1E2533` / `#25E2FF` action buttons).
   * `DiscordSettings.kt`, `DiscordExperimental.kt`, `LastFMSettings.kt`, `AiIntegrationSettings.kt`, `IntegrationScreen.kt`: replace rounded preview/status cards with `#121822` HUD telemetry panels (`1.dp` `#2D3648` border, `3.dp` `#25E2FF` or `#2CE5A7` left accent bar) and reskinned `PreferenceEntry` rows.
   * `LoginScreen.kt`: replaces stock `TopAppBar` with `WatchDogsSubScreenHeader(title = "ACCOUNT LOGIN", tag = "AUTH")` above the WebView.

2. **Appearance, Palette, Icons, Lyrics Animations, and AOD (`AppearanceSettings.kt`, `PalettePickerScreen.kt`, `ThemeCreatorScreen.kt`, `IconScreen.kt`, `LyricsAnimationSettings.kt`, `AodCustomizedScreen.kt`, `CustomizeBackground.kt`)**:
   * Replace all hardcoded `RoundedCornerShape(16.dp..28.dp)` preview cards, color swatch blobs, and icon tiles with sharp `0.dp` `#121822` HUD cards (`1.dp` `#2D3648` inactive border, `2.dp` `#FFFFFF` or `#25E2FF` active border, and monospace status labels).

3. **Playback, Lyrics, Canvas, Content, Android Auto, Network, Storage, and Privacy (`PlayerSettings.kt`, `LyricsSettings.kt`, `CanvasSettings.kt`, `ContentSettings.kt`, `AndroidAutoSettings.kt`, `InternetSettings.kt`, `StorageSettings.kt`, `PrivacySettings.kt`, `HiddenPlaylistsScreen.kt`)**:
   * `StorageSettings.kt`: renders cache and download storage breakdowns inside sharp `#121822` telemetry cards with `#25E2FF` / `#2CE5A7` / `#E8441A` linear progress bars, tabular monospace byte counts, and sharp `#1E2533` `CLEAR` action buttons.
   * All other screens use `WatchDogsSubScreenHeader` and the reskinned `PreferenceGroup` / `PreferenceEntry` / `SwitchPreference` / `SliderPreference` components.

4. **Modules, Backup, Developer, Logcat, About, Changelog, and Updates (`ModulesSettings.kt`, `ModuleDetailsSettings.kt`, `BackupAndRestore.kt`, `DebugSettings.kt`, `LogcatScreen.kt`, `AboutScreen.kt`, `ChangelogScreen.kt`, `UpdateScreen.kt`)**:
   * `LogcatScreen.kt`: renders a `#121822` monospace console with `#25E2FF` filter chips (`ALL`, `DEBUG`, `INFO`, `WARN`, `ERROR`), `1.dp` `#2D3648` borders, and sharp HUD action buttons (`COPY`, `SHARE`, `CLEAR`).
   * `AboutScreen.kt`, `ChangelogScreen.kt`, `UpdateScreen.kt`, `BackupAndRestore.kt`, `ModulesSettings.kt`, `ModuleDetailsSettings.kt`, `DebugSettings.kt`: replace rounded hero banners, `CircularWavyProgressIndicator`, and `SegmentedListItem` rows with sharp `#121822` and `#FFFFFF` Bento cards, linear `#25E2FF` progress bars, and monospace metadata tags.

## 4. Discovery, browse, analytics, and entity sub-route screens (`ui/screens/*`)

1. **Moods & Genres and Browse screens (`MoodAndGenresScreen.kt`, `BrowseScreen.kt`, `YouTubeBrowseScreen.kt`, `NewReleaseScreen.kt`)**:
   * `MoodAndGenresScreen.kt`: wraps content in a `Column` with `WatchDogsSubScreenHeader(title = "MOODS & GENRES", tag = "CATEGORIES")` over `#1A1F2B` `SlateCanvas`. Renders a 2-column grid (`6.dp` spacing) of sharp `56.dp`-tall HUD category tiles (`#121822` fill, `1.dp` `#2D3648` border, `4.dp` left accent bar cycling `#25E2FF`, `#2CE5A7`, and `#E8441A`, monospace index tag, and bold `InterFontFamily` title).
   * `BrowseScreen.kt`, `YouTubeBrowseScreen.kt`, `NewReleaseScreen.kt`: replace Material 3 `TopAppBar` with `WatchDogsSubScreenHeader` and render items using the reskinned Watch Dogs grid cards and list rows in `Items.kt`.

2. **Charts, Listening Stats, and Year in Music (`ChartsScreen.kt`, `StatsScreen.kt`, `YearInMusicScreen.kt`)**:
   * `ChartsScreen.kt`: uses `WatchDogsSubScreenHeader(title = "CHARTS // TOP 100", tag = "RANKING")`, sharp section headers, ranked track rows with `#25E2FF` monospace rank badges (`01`, `02`, ...), and 2-column chart media cards.
   * `StatsScreen.kt`: replaces `LargeFlexibleTopAppBar`, `ElevatedCard`, and `SegmentedListItem` rows with `WatchDogsSubScreenHeader(title = "LISTENING STATS", tag = "TELEMETRY")`, a horizontal period chip bar (`#25E2FF` active fill, `#121822` inactive fill), sharp `#121822` / `#FFFFFF` Bento summary cards (`PLAYS`, `DURATION`, `ARTISTS`, `TRACKS`), `#25E2FF` / `#2CE5A7` time-of-day distribution bars, and ranked track/artist/album rows.
   * `YearInMusicScreen.kt`: replaces rounded recap cards with a Watch Dogs dossier layout (`WatchDogsSubScreenHeader(title = "YEAR IN MUSIC", tag = "ARCHIVE")`, `#FFFFFF` polaroid hero summary card, `#121822` Bento stat tiles, and sharp `#25E2FF` share action button).

3. **News, History, Account, and Drill-Down Sub-Routes (`NewsScreen.kt`, `ViewNewsScreen.kt`, `HistoryScreen.kt`, `AccountScreen.kt`, `ArtistSongsScreen.kt`, `ArtistAlbumsScreen.kt`, `ArtistItemsScreen.kt`, `AutoPlaylistScreen.kt`, `CachePlaylistScreen.kt`, `TopPlaylistScreen.kt`, `SpotifyPlaylistScreen.kt`, `SpotifyLikedSongsScreen.kt`, `LocalSongScreen.kt`)**:
   * Replace stock `TopAppBar` with `WatchDogsSubScreenHeader`, use `#1A1F2B` `SlateCanvas` background, reskin filter/action headers to sharp `#121822` strips with `#25E2FF` / `#1E2533` buttons, and render items through Watch Dogs `Items.kt` components.

## 5. Bottom-sheet menus, dialogs, Onboarding, and Always-On Display

1. **Bottom-sheet menus (`NewMenuComponents.kt`, `SongMenu.kt`, `YouTubeSongMenu.kt`, `PlayerMenu.kt`, `LyricsMenu.kt`, `AlbumMenu.kt`, `ArtistMenu.kt`, `PlaylistMenu.kt`, `YouTubeAlbumMenu.kt`, `YouTubeArtistMenu.kt`, `YouTubePlaylistMenu.kt`, `SelectionSongsMenu.kt`)**:
   * `NewActionButton`: renders a sharp `0.dp` `#1E2533` `PanelElevatedFill` Bento tile (`1.dp` `#2D3648` border, `2.dp` `#25E2FF` top accent strip, `minHeight = 76.dp`, `#25E2FF` icon, and `BarlowCondensedFontFamily` `11.sp` bold uppercase text).
   * `MenuSurfaceSection`: renders a sharp `0.dp` `#121822` `PanelFill` box with `1.dp` `#2D3648` border (replacing `MaterialTheme.shapes.extraLarge`).
   * `NewMenuItem`: renders a sharp `#121822` row (`minHeight = 52.dp`, `1.dp` `#232A38` bottom divider, `#25E2FF` leading icon tint, and `InterFontFamily` `13.sp` bold `#FFFFFF` headline).
   * `NewIconButton`: renders a sharp `36.dp` `#1E2533` square button with `1.dp` `#2D3648` border.

2. **Dialogs (`Dialog.kt`, `AddToPlaylistDialog.kt`, `AddToPlaylistDialogOnline.kt`, `CreatePlaylistDialog.kt`, `ImportPlaylistDialog.kt`, `ImportReviewScreen.kt`, `EqualizerDialog.kt`, `LyricsShareDialog.kt`, `StarDialog.kt`, `TagsManagementDialog.kt`, `AssignTagsDialog.kt`, `LibraryChipOrderDialog.kt`, `PlaylistTagOrderDialog.kt`, `ArtistSeparatorsDialog.kt`, `SongSourceReplacementDialog.kt`)**:
   * Lock `DefaultDialog` and custom `AlertDialog` / `ModalBottomSheet` containers to `RectangleShape` (`0.dp`), `#121822` `PanelFill` background, `1.dp` `#2D3648` border, `3.dp` `#25E2FF` top accent bar, and sharp rectangular action buttons (`#25E2FF` primary fill with `#141923` text; `#1E2533` secondary fill with `#FFFFFF` text).

3. **Onboarding and Always-On Display (`OnboardingScreen.kt`, `AodModeEntryPoint.kt`)**:
   * `OnboardingScreen.kt`: renders the `MUSIC ON DEMAND // SETUP` top bar and `#2CE5A7` Mint step status strip above sharp `#121822` HUD step cards (`1.dp` `#2D3648` border, `36.dp` square `#1E2533` icon boxes replacing `MaterialShapes.Ghostish`, `#2CE5A7` `GRANTED` / `#E8441A` `REQUIRED` monospace badges, and bottom `#25E2FF` `CONTINUE` / `#1E2533` `SKIP` HUD buttons).
   * `AodModeEntryPoint.kt`: renders a pure `#000000` OLED canvas with a `BarlowCondensedFontFamily` telemetry clock, sharp `1.dp` `#2D3648` ScoutX cover/track frame, and `#25E2FF` / `#2CE5A7` linear progress bar.

## 6. Verification plan

1. Unit and Robolectric Compose UI tests (`./gradlew testFossDebugUnitTest`):
   * Verify `WatchDogsSubScreenHeader` renders `< BACK`, uppercase title, and optional tag, and invokes `onBack` when clicked.
   * Verify `WatchDogsAppRoot` does not render a duplicate outer cyan `BACK` strip when `showSystemOverlay` is active, and intercepts `album/{id}`, `artist/{id}`, `online_playlist/{id}`, `local_playlist/{id}`, and `podcast/{id}` routes into Watch Dogs `DetailScreen`.
   * Verify `PreferenceEntry`, `SwitchPreference`, `SegmentedPreference`, and `NewActionGrid` render with sharp Watch Dogs HUD styling (`ON`/`OFF` toggle states and action callbacks).
   * Verify `MoodAndGenresScreen`, `ChartsScreen`, and `OnboardingScreen` render their Watch Dogs HUD headers and tiles cleanly.
2. Full build verification:
   * Run `./gradlew assembleFossDebug` and verify zero compilation errors.
