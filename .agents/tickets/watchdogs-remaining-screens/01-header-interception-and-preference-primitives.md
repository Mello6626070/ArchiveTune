# 01: Shared HUD sub-screen header, route interception, and preference primitives

**What to build:** Add `WatchDogsSubScreenHeader` and `WatchDogsTopAppBar`, remove the duplicate outer cyan `BACK` strip in `WatchDogsAppRoot`, intercept `album/{albumId}`, `artist/{artistId}`, `online_playlist/{playlistId}`, `local_playlist/{playlistId}`, `podcast/{browseId}`, and `music_recognition` routes into `WatchDogsBridgeViewModel` and `DetailScreen` / `SearchScreen`, align `AppBarHeight` and `Theme.kt` shapes to `0.dp`, and reskin `Preference.kt`, `SettingsDimensions.kt`, `SettingsComponents.kt`, and `Material3SettingsGroup.kt` into sharp `#121822` Watch Dogs HUD rows with square `#1E2533` icon frames, `#2CE5A7` Mint `ON` / `#1E2533` `OFF` toggles, and sharp cyan sliders.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `WatchDogsSubScreenHeader` and `WatchDogsTopAppBar` render `44.dp` `#121822` header bars with `< BACK`, uppercase `BarlowCondensedFontFamily` title, and optional right tag/actions
- [x] `WatchDogsAppRoot` removes the duplicate outer cyan `BACK` strip above `systemOverlayContent` and intercepts entity detail and recognition routes into Watch Dogs `DetailScreen` and `SearchScreen`
- [x] `WatchDogsBridgeViewModel` provides `openAlbumById`, `openArtistById`, `openPlaylistById`, and `openPodcastById`
- [x] `Theme.kt`, `Preference.kt`, `SettingsDimensions.kt`, `SettingsComponents.kt`, and `Material3SettingsGroup.kt` use sharp `0.dp` HUD containers, square icon frames, `#2CE5A7` / `#1E2533` toggles, and sharp option sheets
