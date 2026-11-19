# 03: Discovery, browse, analytics, and drill-down sub-route screens conversion

**What to build:** Convert `MoodAndGenresScreen`, `ChartsScreen`, `StatsScreen`, `YearInMusicScreen`, `BrowseScreen`, `YouTubeBrowseScreen`, `NewReleaseScreen`, `NewsScreen`, `ViewNewsScreen`, `HistoryScreen`, `AccountScreen`, and drill-down sub-routes (`AlbumScreen`, `ArtistScreen`, `ArtistSongsScreen`, `ArtistAlbumsScreen`, `ArtistItemsScreen`, `AutoPlaylistScreen`, `CachePlaylistScreen`, `TopPlaylistScreen`, `LocalPlaylistScreen`, `OnlinePlaylistScreen`, `SpotifyPlaylistScreen`, `SpotifyLikedSongsScreen`, `PodcastScreen`, `LocalSongScreen`, `DownloadLibraryScreen`, `MusicRecognitionScreen`, `MusicRecognitionDetailsScreen`) to use `WatchDogsTopAppBar` / `WatchDogsSubScreenHeader` and sharp `0.dp` Watch Dogs HUD tiles and rows.

**Blocked by:** 01: Shared HUD sub-screen header, route interception, and preference primitives

**Status:** done

- [x] `MoodAndGenresScreen` uses `WatchDogsSubScreenHeader` and sharp 2-column Watch Dogs HUD category tiles with left `#25E2FF` / `#2CE5A7` / `#E8441A` accent bars
- [x] `ChartsScreen`, `StatsScreen`, `YearInMusicScreen`, `BrowseScreen`, `YouTubeBrowseScreen`, `NewReleaseScreen`, `NewsScreen`, `ViewNewsScreen`, `HistoryScreen`, `AccountScreen`, and entity sub-routes use `WatchDogsTopAppBar` and sharp `0.dp` HUD containers
