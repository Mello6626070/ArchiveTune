# 05: Lock-free FFT visualizer and hardware Equalizer DSP

**What to build:** `FftAudioProcessor` (`AudioProcessor`) wired into `ExoPlayer` copying PCM into a lock-free ring buffer, `VisualizerEngine` computing 16 logarithmic FFT bands (`31Hz` to `16kHz`) and waveform samples at 60fps without `RECORD_AUDIO` permission, live cyan/mint spectrum bars on `ProfilerPlayerScreen`, and `AudioEffectsController` binding hardware `Equalizer` and `BassBoost` with `DataStore` persistence and `EqualizerDrawer`.

**Blocked by:** 03: Foreground Media3 playback service and ScoutX profiler player

**Status:** done

- [x] `FftAudioProcessor` captures PCM frames without heap allocations on the audio thread
- [x] `FftAudioProcessorTest` verifies peak frequency band response on synthetic 100Hz, 1kHz, and 8kHz sine waves
- [x] `ProfilerPlayerScreen` renders live 60fps FFT bars and oscilloscope waveform modes
- [x] `AudioEffectsController` binds `Equalizer` + `BassBoost`, persists settings in `DataStore`, and handles unsupported HALs gracefully in `EqualizerDrawer`
