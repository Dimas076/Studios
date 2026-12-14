# Studios v2.3.0 — Wave 3 Complete Rust Audio & Signal Engine Rewrite (16 Verified Units) + Listen Together & Crossfade Fixes

## Highlights
- **Wave 3 Rust Native Rewrite (`libstudios_rust.so`, 424 KB, `arm64-v8a`, 16KB ELF-aligned)** — Expanded the `rust-anything` piece-by-piece native rewrite from 9 units to **16 bit-exact verified Rust units**, covering 100% of Studios' main playback Float32 DSP chain, Audio Lab DSP processors, Automix transition/waveform engines, Chord/Beat analysis, and SACD DST CRC:
  - **Unit 10 — `EqualizerProcessor` (`svf_eq.rs`)**: Main 10-band trapezoidal State-Variable Filter (SVF) Float32 equalizer (`maxAbsDiff = 0.0`).
  - **Unit 11 — `LoudnessProcessor` (`main_loudness.rs`)**: Main Float32 loudness normalization, Automix crossfade blend trim, and peak catcher limiter (`maxAbsDiff = 0.0`, **2.48×** speedup).
  - **Unit 12 — `SpatialAudioProcessor` (`main_spatial.rs`)**: Main Float32 stereo mid/side widener and delayed low-pass crossfeed (`maxAbsDiff = 0.0`).
  - **Unit 13 — `TransitionFilterProcessor` (`transition_filter.rs`)**: Automix 24 dB/oct 2-stage Butterworth SVF low-pass/high-pass filter and tape feedback echo-out (`maxAbsDiff = 0.0`).
  - **Unit 14 — `MixWaveform` (`mix_waveform.rs`)**: Automix DJ 3-band 12 dB/oct crossover peak envelope accumulator (`maxAbsDiff = 0.0`, **2.17×** speedup).
  - **Unit 15 — `ChordRecognizer` (`chord_viterbi.rs`)**: 2-pass Viterbi dynamic programming chord decoder (`exactMatch = true`, **5.84×** speedup).
  - **Unit 16 — `DstFrameCrc` (`dsd_crc.rs`)**: Table-driven SACD DST CRC-32 (`0x80000011`, `exactMatch = true`, **43.46×** speedup).
- **Retained Wave 1 & Wave 2 Units (Units 1–9)**:
  - `ColourStage` (**2.08×**), `PeakLimiter` (**1.89×**), `FeatureExtractor` (**3.23×**), `BeatTracker` (**11.20×**), `MochyParametricEqProcessor`, `EightDAudioProcessor` (**2.84×**), `LoudnessAudioProcessor` (**2.68×**), `ReverbAudioProcessor` (**2.40×**), and `MochySpatialAudioProcessor` (**1.13×** on 5.1 surround).
- **Listen Together Host Track & Queue Sync Fixes (`PartySync.kt`, `ListenTogether.kt`, `PlaybackService.kt`)**:
  - **Crossfade Handoff Sync**: `PlaybackService.adoptPlayer()` now notifies `PartySync.onLocalIntent()` on every crossfade track swap so the Host's active song and queue stay synchronized across automatic and manual crossfades.
  - **Strict FIFO Control Channel**: Replaced parallel per-frame `scope.launch` WebSocket sends in `ListenTogether.kt` with a single-consumer FIFO `Channel<String>`, guaranteeing `setQueue` always arrives on the server before `setTrack`.
  - **Full Host Queue Preservation & Windowing**: Removed `QueueTier.CONTEXT` stripping in `PartySync.publish()` and `seedEmptyParty()`, and anchored published queues at `[currentTrack] + upcoming.take(25)` (`queueIndex = 0`) so album/playlist queues sync intact and server queue caps never truncate the Host's active or upcoming tracks when playback history grows.
  - **Race-Free Host Room Seeding**: Added `connection` to `ReconcileKey` so room seeding fires immediately when WebSocket becomes `LIVE`, and armed `reconcileQuietUntilMs` before seeding to prevent duplicate publish storms before the server echo lands.
- **Manual Next Crossfade UI Bounce-Back Fix (`CrossfadeController.kt`)**:
  - `triggerManualNextCrossfade()` now hands off the `MediaSession` and UI to the incoming player immediately while keeping the outgoing track audible and smoothly fading out once the incoming deck is ready. Pressing Next switches the UI cleanly to the next track once with zero bounce-back to the previous track, while preserving the smooth equal-power crossfade blend.
  - Fixed `stillWorthFading()`, `driveArming()`, and `driveFade()` for post-handoff manual Next fades so playback pause/skip controls follow the handed-off session player and the fade never aborts prematurely when the auto-crossfade slider is at 0.
- **Retained v2.2.0 Startup & Streaming Optimizations**:
  - Deferred non-critical cold-start initializers off the main thread onto `Dispatchers.IO` (`BitChordApplication.kt`).
  - Tuned ExoPlayer `DefaultLoadControl` (`START_PLAYBACK_MS = 350ms`, `RESUME_PLAYBACK_MS = 1500ms`) for faster start-to-play and seek response (`PlaybackService.kt`).

## Verification
- `cargo test --release`: **5/5 passed**.
- `./gradlew :app:testProdDebugUnitTest` (`StudiosRustDifferentialTest` + `Party*Test`): **16/16 Rust units + all Party tests passed**.
- Native library ELF alignment: all `PT_LOAD` segments verified at `0x4000` (16KB page-size compliant for Android 15+/16+).
