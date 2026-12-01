# 01: Watch Dogs Glance widget design system and 8 HUD home screen widgets

**What to build:** Replace Material3 dynamic colors and rounded shapes in `WidgetDesign.kt` with Watch Dogs tokens (`#121822`, `#1E2533`, `#25E2FF`, `#2CE5A7`, `#E8441A`, `#FFFFFF`), add HUD panel XML drawables and Canvas bitmap framing (`FrameStyle.SCOUTX_SQUARE` and `FrameStyle.CTOS_RADAR`), reskin all 8 Glance widgets (`MusicWidget`, `NowPlayingCardWidget`, `PlaybackDeckWidget`, `AlbumArtWidget`, `PlaybackCapsuleWidget`, `PlaybackSpotlightWidget`, `PlaybackCommandWidget`, `ListeningInsightsWidget`), and verify palette and bitmap framing in `WatchDogsWidgetDesignTest`.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `WidgetDesign.kt` provides deterministic Watch Dogs `WidgetPalette` and `WidgetArtworkCache` framing (`SCOUTX_SQUARE` and `CTOS_RADAR`)
- [x] HUD XML drawables (`widget_watchdogs_panel_bg.xml`, `widget_watchdogs_elevated_bg.xml`, `widget_watchdogs_mint_bg.xml`, `widget_watchdogs_cyan_button_bg.xml`) exist under `app/src/main/res/drawable/`
- [x] All 8 Glance widgets use sharp `2.dp` geometry and Watch Dogs HUD layouts
- [x] `WatchDogsWidgetDesignTest` passes
