# Roci Music

Roci Music is an Android music player built with Kotlin and Jetpack Compose featuring a Watch Dogs ctOS and DedSec HUD interface.

## Features

### Interface and HUD

- Isometric Triangle Hub with barycentric hit detection (`TriangleHubScreen`)
- Two-column DedSec grid browser (`GridBrowserScreen`) for local tracks, albums, artists, folders, playlists, downloads, and online feeds
- Profiler player (`ProfilerPlayerScreen`) with square cover art frame, 60fps FFT spectrum and waveform visualizer, synced lyric ribbon, and bottom-anchored drawers for Lyrics, Equalizer, and Queue
- One-handed mobile layout (`width < 600dp`) and dual-pane split deck (`width >= 600dp`)
- Watch Dogs styled home widgets, lockscreen/AOD mode, and custom media notification

### Playback and Audio

- Local audio playback via `MediaStore` and `.m3u8` playlist import/export
- YouTube Music streaming, search, and account sync
- Real-time 16-band logarithmic FFT spectrum and waveform processor (`FftAudioProcessor`)
- Hardware `Equalizer` and `BassBoost` DSP controls
- EBU R128 loudness normalization, crossfade, playback speed, and pitch controls

### Lyrics and Integrations

- Local sidecar `.lrc`, embedded tag lyrics, LRCLIB, BetterLyrics, SimpMusic, KuGou, and Paxsenix providers
- Music recognition, Last.fm and ListenBrainz scrobbling, Discord Rich Presence, and Android Auto

## Credits and Upstream Projects

Roci Music is an independent fork and UI overhaul built on top of open-source work:

- **ArchiveTune** by [Rukamori](https://github.com/rukamori) and the [ArchiveTune contributors](https://github.com/rukamori/ArchiveTune/graphs/contributors) ([github.com/rukamori/ArchiveTune](https://github.com/rukamori/ArchiveTune)) for the upstream playback, streaming, database, and integration architecture.
- **Metrolist** by [Mostafa Alagamy](https://github.com/mostafaalagamy/Metrolist) for the base framework.
- **InnerTune** by [Zion Huang](https://github.com/z-huang/InnerTune) as the original foundation.
- **SimpMusic** by [maxrave-dev](https://github.com/maxrave-dev/SimpMusic) and [BetterLyrics](https://better-lyrics.boidu.dev/) for lyrics provider support.

## Disclaimer and License

Roci Music is an independent fork and is not affiliated with, endorsed by, or an official release of ArchiveTune, Google LLC, or YouTube.

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**. See [`LICENSE`](LICENSE) for the complete license terms.
