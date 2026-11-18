# 04: Non-invasive FFT spectrum visualizer tap and ScoutX Profiler full player, Queue, and Lyrics reskin

**What to build:** Port `FftMath.kt`, `FftAudioProcessor.kt`, `VisualizerEngine.kt`, and `SpectrumOverlay.kt` into `moe.rukamori.archivetune.watchdogs.dsp`, append `FftAudioProcessor` to `DefaultAudioSink.DefaultAudioProcessorChain` in `MusicService.kt`, and expose 60fps `VisualizerFrame` state via `PlayerConnection.kt`. Restyle `Player.kt`, `Thumbnail.kt`, `PlayerComponents.kt`, `PlayerTitleActions.kt`, `LandscapePlayerLayout.kt`, `Queue.kt`, `QueueScreen.kt`, `LyricsScreen.kt`, and `LyricsV2.kt` with the `#1FB6F0` `NOW PLAYING // PROFILER` header ribbon, `2.dp` `#FFFFFF` ScoutX cover frame, 60fps `SpectrumOverlay` (`FFT` / `WAVE` / `OFF`), `#FFFFFF` ScoutX title block, `#1FB6F0` lyric/status ribbon, sharp HUD transport controls, and `#2CE5A7` active lyric/queue highlights.

**Blocked by:** 01: Fork ArchiveTune, migrate workspace, and lock global ctOS theme and typography; 02: Add ctOS shell chrome, skewed bottom navigation bar, and high-contrast white MiniPlayer

**Status:** ready-for-agent

- [ ] Port `FftMath.kt`, `FftAudioProcessor.kt`, `VisualizerEngine.kt`, and `SpectrumOverlay.kt` into `moe.rukamori.archivetune.watchdogs.dsp` and wire `FftAudioProcessor` into `MusicService.kt` + `PlayerConnection.kt`
- [ ] Restyle `Thumbnail.kt`, `Player.kt`, `PlayerComponents.kt`, `PlayerTitleActions.kt`, and `LandscapePlayerLayout.kt` with the ScoutX `2.dp` `#FFFFFF` cover frame, `SpectrumOverlay`, `#FFFFFF` title block, `#1FB6F0` lyric ribbon, and sharp HUD transport controls
- [ ] Restyle `Queue.kt`, `QueueScreen.kt`, `LyricsScreen.kt`, and `LyricsV2.kt` with `#0A0D12`/`#141923` HUD surfaces and `#2CE5A7` active highlights while preserving all existing Queue and Lyrics features
- [ ] Add `FftAudioProcessorTest` and verify full unit test suite and debug APK build pass
