# 04: Isometric triangle hub with barycentric touch hit-testing

**What to build:** `TriangleHubScreen` rendering the interlocking low-poly isometric triangle mesh (`Now Playing`, `All Songs`, `Albums`, `Artists`, `Folders`, `Playlists`, `Equalizer`, `Lyrics`), monochrome cover art clipping inside triangle cells, `#2CE5A7` Mint active triangle highlight, `#E8441A` `+` vertex badges, and exact barycentric point-in-triangle tap detection.

**Blocked by:** 02: MediaStore scanner, Room cache, and 2-column grid browser; 03: Foreground Media3 playback service and ScoutX profiler player

**Status:** done

- [x] `TriangleHitDetector` evaluates barycentric coordinates across triangles with exact edge handling
- [x] `TriangleHitTest` verifies interior, exterior, and shared diagonal edge coordinates
- [x] `TriangleHubScreen` renders clipped monochrome artwork, `#2CE5A7` active highlight, and `#E8441A` `+` badges, navigating on tap
