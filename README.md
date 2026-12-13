<div align="center">

<img src="Banner.png" alt="Studios Banner" width="100%" />

<br />

# Studios

**An audiophile, Liquid Glass Android music client powered by Media3, real-time on-device DSP, synchronized Listen Together rooms, and expressive motion design.**

[![Release](https://img.shields.io/badge/Release-2.0.0-1ED760?style=for-the-badge)](https://github.com/Fadiba21/Studios/releases)
[![Android](https://img.shields.io/badge/Android-12%2B-1ED760?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![16KB Aligned](https://img.shields.io/badge/16KB%20Page%20Aligned-Ready-00C853?style=for-the-badge)](#build-from-source)

</div>

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td align="center"><img src="screenshots/home.jpg" alt="Home" width="235" /><br /><sub><b>Home &amp; Liquid Glass</b></sub></td>
    <td align="center"><img src="screenshots/player.jpg" alt="Media Player" width="235" /><br /><sub><b>Media Player</b></sub></td>
    <td align="center"><img src="screenshots/lyrics.jpg" alt="Synced Lyrics" width="235" /><br /><sub><b>Live Synced Lyrics</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/chords.jpg" alt="Live Chords" width="235" /><br /><sub><b>Real-Time Chords</b></sub></td>
    <td align="center"><img src="screenshots/hyper_island.jpg" alt="Hyper Island" width="235" /><br /><sub><b>Hyper Island Lyrics</b></sub></td>
    <td align="center"><img src="screenshots/settings.jpg" alt="Settings" width="235" /><br /><sub><b>Customization &amp; DSP</b></sub></td>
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
- **Mochy Audio Lab**: Real-time on-device DSP suite featuring 1-tap FX presets, **8D Binaural Audio**, **Spatial Sound** (Headphone Crossfeed & 3D Speakers), **Studio Reverb**, and **Loudness & Peak Limiter**.
- **Audiophile Playback Pipeline**: 32-bit float audio processing, gapless playback, crossfade, parametric EQ, and USB DAC support powered by AndroidX Media3 / ExoPlayer.

### Live Lyrics, Chords & System Integrations
- **On-Device Real-Time Chord Detection**: Zero-network local DSP chord recognition synced directly to live lyrics with progressive active-chord tracking.
- **Xiaomi Hyper Island & System HUDs**: Background live lyrics inside Xiaomi Hyper Island alongside iOS 26 / macOS-inspired punch-hole Volume, Bluetooth, and Update notification pills.
- **Playlist Poster Studio**: Generate clean, shareable aesthetic posters from your favorite tracks and playlists.

### Social & Listen Together
- **Auvalys Live Listening Rooms**: Create or join real-time synced rooms with bidirectional queue sync (up to 20 tracks), song suggestions, QR/code sharing, and live room + global chat with message replies.
- **Full Host Controls**: Dedicated Room Settings (public/private visibility, playback control mode, song suggestions toggle, global chat invites), member moderation (transfer host / remove member), and Guest Mode or Google profile sync.

---

## Requirements

- **Android 12+** (API 31+ recommended for full hardware `RenderEffect` Liquid Glass; `minSdk 26`)
- **Architecture**: `arm64-v8a` (16KB page-aligned)

---

## Build from Source

```bash
git clone https://github.com/Fadiba21/Studios.git
cd Studios
./gradlew :app:assembleProdRelease -x lintVitalProdRelease
```

The release APK is generated at `app/build/outputs/apk/prod/release/`.

---

## Credits & Acknowledgements

Built on the **BitChord** engine and inspired by **Auvalys**, **Mochy Music**, and **Auris**.
