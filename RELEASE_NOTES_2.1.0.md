# Studios v2.1.0

## Highlights
- **Rust Native DSP Engine (`libstudios_rust.so` via `erkamyaman/rust-anything` Methodology)**:
  - Ported 4 high-impact pure-Kotlin audio DSP hot paths to native Rust (`aarch64-linux-android`, API 26+, 16KB ELF page-aligned, LTO + `-O3`):
    - **Auvalys `ColourStage`**: Lo-Fi 4.2 kHz one-pole filter, stereo Schroeder/Freeverb (8 parallel combs + 4 series all-pass per channel), 8D equal-power auto-pan, and `tanh` soft limiter.
    - **Mochy `PeakLimiter`**: Lookahead peak limiter with monotonic deque windowing, sliding-window gain smoother, circular delay line, and `boostRoomDb`.
    - **Auvalys `ChordDsp` & `FeatureExtractor`**: Streaming Blackman-sinc decimation, 1024-pt & 2048-pt radix-2 real FFT, 40-band log-flux onset detection, parabolic spectral peak picking, tuning estimation, and 12-bin treble/bass chroma extraction.
    - **Auvalys `BeatTracker`**: 50–200 BPM autocorrelation tempo estimation with log-normal prior and dynamic programming beat tracking.
  - Added `StudiosRustBridge` JNI front-door with runtime kill-switch fallback to original Kotlin implementations, keeping UI, Android lifecycle, and Jetpack Compose in Kotlin per `rust-anything` Android guidelines.
  - Verified every ported unit via automated Kotlin-vs-Rust differential testing (`StudiosRustDifferentialTest`) across edge cases and fuzzed audio buffers before release.

## Build Info
- Package: `com.spotify.bitchord`
- Version: `2.1.0` (`versionCode 210`)
- ABI: `arm64-v8a` (16KB page-aligned ELF + APK, v2 + v3 signed)
