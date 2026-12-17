<div align="center">

<img src="Banner.png" alt="Studios Banner" width="100%" />

<br />

# Studios

**An audiophile, Liquid Glass Android music client powered by Media3, a 24-unit native Rust DSP & binary core (`libstudios_rust.so`), synchronized Listen Together rooms, and expressive motion design.**

[![Release](https://img.shields.io/badge/Release-2.5.0-1ED760?style=for-the-badge)](https://github.com/Fadiba21/Studios/releases/tag/v2.5.0)
[![Build APK](https://img.shields.io/github/actions/workflow/status/Fadiba21/Studios/build.yml?branch=main&style=for-the-badge&label=APK%20Build)](https://github.com/Fadiba21/Studios/actions/workflows/build.yml)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(12%2B%20Rec.)-1ED760?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Rust Core](https://img.shields.io/badge/Rust%20Native-24%20Units-CE422B?style=for-the-badge&logo=rust&logoColor=white)](#native-rust-core-libstudios_rustso)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge)](LICENSE)

<br />

[Download Latest APK (v2.5.0)](https://github.com/Fadiba21/Studios/releases/latest) · [Release Notes](docs/releases/RELEASE_NOTES_2.5.0.md) · [Report a Bug](https://github.com/Fadiba21/Studios/issues/new?template=bug_report.yml) · [Request a Feature](https://github.com/Fadiba21/Studios/issues/new?template=feature_request.yml)

</div>

---

## Download

Grab the latest signed **64-bit (`arm64-v8a`)** APK directly from **[GitHub Releases](https://github.com/Fadiba21/Studios/releases/latest)**:

- **Asset:** `SpotifyBitChord-2.5.0_arm64-v8a.apk`
- **Minimum Android:** Android 8.0+ (`minSdk 26`; Android 12+ recommended for hardware `RenderEffect` Liquid Glass)
- **Alignment & Signing:** 16KB ELF/ZIP page-aligned, APK Signature Scheme v2 + v3

---

## What's New in v2.5.0

See [docs/releases/RELEASE_NOTES_2.5.0.md](docs/releases/RELEASE_NOTES_2.5.0.md) for the full changelog (archived notes for [v2.1.0](docs/releases/RELEASE_NOTES_2.1.0.md), [v2.2.0](docs/releases/RELEASE_NOTES_2.2.0.md), [v2.3.0](docs/releases/RELEASE_NOTES_2.3.0.md), and [v2.4.0](docs/releases/RELEASE_NOTES_2.4.0.md)):

- **Wave 5 Native Rust Core (24 Verified Units Total)**: Added pure-Rust `Mp4Sidx` fragmented MP4 index builder (**59.90×**), `EmbeddedLyrics` multi-container parser for MP4/FLAC/WebM/ID3v2 (**12.77×**), `WebmTagger` EBML tag & cover appender (**4.39×**), and `BucketMath` FIPS 180-4 SHA-256 hash engine (**22.74×**).
- **Waves 1–4 Native Rust Engines**: Complete Float32 DSP chain, Mochy Audio Lab, Automix transitions & waveforms, on-device Chord/Beat FFT + Viterbi recognition, SACD DST CRC-32, Version Audio Aligner, and Poster blur/color-grade/denoise-upscale filters (`0` pixel/LSB diff with automatic Kotlin fallback).
- **Auvalys Live & Crossfade Sync Fixes**: Direct `PlaybackService` host broadcast hooks, race-free manual Next crossfade handoff with zero UI bounce-back, multi-source track IDs (Spotify, Tidal, Qobuz, Addon, YouTube), and 20-track queue sync.
- **Cold-Start & Streaming Tuning**: Off-main-thread startup initialization and tuned ExoPlayer `DefaultLoadControl` (`350ms` start-to-play, `1500ms` resume-playback).

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td align="center"><img src="screenshots/home.jpg" alt="Home" width="185" /><br /><sub><b>Home &amp; Liquid Glass</b></sub></td>
    <td align="center"><img src="screenshots/player.jpg" alt="Media Player" width="185" /><br /><sub><b>Media Player</b></sub></td>
    <td align="center"><img src="screenshots/lyrics.jpg" alt="Synced Lyrics" width="185" /><br /><sub><b>Live Synced Lyrics</b></sub></td>
    <td align="center"><img src="screenshots/chords.jpg" alt="Live Chords" width="185" /><br /><sub><b>Real-Time Chords</b></sub></td>
  </tr>
</table>
<table>
  <tr>
    <td align="center"><img src="screenshots/hyper_island.jpg" alt="Hyper Island" width="215" /><br /><sub><b>Hyper Island Lyrics</b></sub></td>
    <td align="center"><img src="screenshots/replay.jpg" alt="Replay" width="215" /><br /><sub><b>Replay &amp; Listening Stats</b></sub></td>
    <td align="center"><img src="screenshots/settings.jpg" alt="Settings" width="215" /><br /><sub><b>Customization &amp; DSP</b></sub></td>
  </tr>
</table>
</div>

---

## Key Features

### Interface & Motion
- **Liquid Glass Navigation & Morphing Player**: Hardware-accelerated `RenderEffect` floating navigation bar, bottom Liquid Glass search bar, and fluid Mini Player-to-Media Player morph transitions.
- **Dynamic Platform Style Switcher**: Switch app identity on the fly between **Spotify**, **SoundCloud**, and **Apple Music** — dynamically updating launcher icons, brand marks, and accent palettes.
- **Optional UI Style V2 (Mochy)**: Toggle between the classic monochrome interface and a Mochy-inspired frosted V2 layout for Hero Cards and Listen Together rooms in *Settings → Appearance*.
- **Cinematic First-Install Onboarding**: Fullscreen video intro with direct Google / YouTube Music sign-in and a seamless cross-screen blur transition into Home.

### Audio Engine & DSP
- **Mochy Audio Lab**: Real-time on-device DSP suite featuring 1-tap FX presets, **8D Binaural Audio**, **Spatial Sound** (BS2B Headphone Crossfeed & Brown-Duda HRTF 3D Speakers / Surround fold-down), **Studio Reverb**, and **Loudness & Peak Limiter**.
- **Audiophile Playback Pipeline**: 32-bit float audio processing, gapless playback, equal-power crossfade, 10-band SVF/biquad parametric EQ, SACD/DSD playback, and USB DAC bit-perfect support powered by AndroidX Media3 / ExoPlayer.

### Native Rust Core (`libstudios_rust.so`)
- **24 Bit-Exact Verified Units** (`rust/studios-dsp-rs`, `arm64-v8a`, 16KB ELF page-aligned) bridged via `StudiosRustBridge` with transparent runtime fallback to Kotlin:
  - **Audio & DSP**: `ColourStage`, `PeakLimiter`, `MochyParametricEqProcessor`, `EightDAudioProcessor`, `LoudnessAudioProcessor`, `ReverbAudioProcessor`, `MochySpatialAudioProcessor`, `EqualizerProcessor`, `LoudnessProcessor`, `SpatialAudioProcessor`, `TransitionFilterProcessor`, `MixWaveform`, `VersionAudioAligner`.
  - **Analysis & Containers**: `FeatureExtractor`, `BeatTracker`, `ChordRecognizer` (Viterbi), `DstFrameCrc`, `Mp4Sidx`, `EmbeddedLyrics`, `WebmTagger`, `BucketMath.hash`.
  - **Poster & Graphics**: `BackdropBlurTransformation` / `Gfx.blurInPlace`, `Effects.GradeMap.apply`, `EnhanceFilter` (Lee denoise + Catmull-Rom 4-tap upscale).

### Live Lyrics, Chords & System Integrations
- **On-Device Real-Time Chord Detection**: Zero-network local DSP chord recognition synced directly to live lyrics with progressive active-chord tracking.
- **Xiaomi Hyper Island & System HUDs**: Background live lyrics inside Xiaomi Hyper Island alongside iOS 26 / macOS-inspired punch-hole Volume, Bluetooth, and Update notification pills.
- **Playlist Poster Studio & Replay**: Generate shareable aesthetic posters and explore Weekly, Monthly, Yearly, and Lifetime Replay listening recaps.

### Social & Listen Together
- **Auvalys Live Listening Rooms**: Create or join real-time synced rooms with bidirectional queue sync (up to 20 tracks across Spotify, Tidal, Qobuz, Addon, and YouTube), song suggestions, QR/code sharing, and live room + global chat with message replies.
- **Full Host Controls**: Dedicated Room Settings (public/private visibility, playback control mode, song suggestions toggle, global chat invites), member moderation (transfer host / remove member), and Guest Mode or Google profile sync.

---

## Requirements

- **Android 8.0+** (`minSdk 26`; **Android 12+ / API 31+** recommended for full hardware `RenderEffect` Liquid Glass)
- **Architecture**: `arm64-v8a` (16KB page-aligned ELF & APK, v2 + v3 signed)

---

## Build from Source

```bash
git clone https://github.com/Fadiba21/Studios.git
cd Studios
./gradlew :app:assembleProdRelease -x lintVitalProdRelease
```

Prebuilt `libstudios_rust.so` (`arm64-v8a`) is bundled under `app/src/main/jniLibs/arm64-v8a/` (source in `rust/studios-dsp-rs/`). The release APK is generated at `app/build/outputs/apk/prod/release/`.

See [CONTRIBUTING.md](CONTRIBUTING.md) and [ADDITIONAL.md](ADDITIONAL.md) for development setup, test commands, and architecture docs.

---

## Credits & Acknowledgements

Built on the **BitChord** engine ([@kushagrasinghx](https://github.com/kushagrasinghx)) and inspired / Contains by **Auvalys**, **Mochy Music**, and **Auris**.

Listening Togather Server By **Auvalys** You Can Crossplay Frome **Studios** To **Auvalys**

## License

Licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE](LICENSE) for details.
