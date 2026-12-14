# Studios v2.2.0 — Wave 2 Rust Audio Lab Rewrite + Startup & Streaming Tuning

## Highlights
- **Wave 2 Rust DSP Rewrite (`libstudios_rust.so`, `arm64-v8a`, 16KB ELF-aligned)** — Expanded the `rust-anything` piece-by-piece native rewrite from 4 units to **9 verified DSP units** across the real-time Audio Lab and chord/beat analysis pipelines:
  - **Unit 5 — `MochyParametricEqProcessor` (`mochy_eq.rs`)**: 10-band cascaded Direct Form II Transposed biquad filter + headroom preamp + soft-clip limiter (`maxLsbDiff = 0`).
  - **Unit 6 — `EightDAudioProcessor` (`eight_d.rs`)**: Stereo 8D rotation panning with smoothed depth/enable transitions (`maxLsbDiff = 0`, **2.74×** speedup on 10s 48kHz stereo).
  - **Unit 7 — `LoudnessAudioProcessor` (`loudness_dsp.rs`)**: Stereo-linked dynamic range compressor, track normalization boost, and soft-knee peak limiter (`maxLsbDiff = 0`, **2.95×** speedup).
  - **Unit 8 — `ReverbAudioProcessor` (`reverb_dsp.rs`)**: Jezar's Freeverb (8 damped combs + 4 allpasses per channel, pre-delay, 1-pole low-cut, `maxLsbDiff = 0`, **1.49×** speedup).
  - **Unit 9 — `MochySpatialAudioProcessor` (`spatial_dsp.rs`)**: BS2B headphone crossfeed + Brown & Duda spherical-head HRTF renderer for Virtual Speakers and 3..8-channel Atmos surround fold-down (`maxLsbDiff = 0`).
  - **Wave 1 Units Retained**: `ColourStage`, `PeakLimiter`, `FeatureExtractor` (**4.68×**), and `BeatTracker` (**15.73×**).
- **Cold-Start Main-Thread Optimization (`BitChordApplication.kt`)**:
  - Deferred non-critical startup initializers (`AutomixModels`, `PlaylistSync`, `DriveBackup`, `ArtistFacts`, `LastFM`, `AndroidPresence`) off the main thread onto `Dispatchers.IO` for faster first-frame launch.
- **Faster Streaming Start-to-Play & Seek (`PlaybackService.kt`)**:
  - Tuned ExoPlayer `DefaultLoadControl` thresholds: `START_PLAYBACK_MS` reduced from `500ms` to `350ms` and `RESUME_PLAYBACK_MS` reduced from `2000ms` to `1500ms`, while retaining the 8MB far buffer and 30s back buffer to prevent rebuffer regressions.
- **Runtime Kill Switch & 100% Fallback**:
  - Every Rust DSP unit remains guarded by `StudiosRustBridge.isAvailable` with zero-regression fallback to the original Kotlin implementation.

## Verification
- `cargo test --release`: **4/4 passed**.
- `./gradlew :app:testProdDebugUnitTest --tests "com.music.bitchord.rust.StudiosRustDifferentialTest"`: **9/9 units passed** with `0 LSB` / IEEE-f32 exact parity.
- Native library ELF alignment: all `PT_LOAD` segments verified at `0x4000` (16KB page-size compliant for Android 15+/16+).
