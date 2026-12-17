# `studios-dsp-rs`

Native Rust DSP, audio analysis, poster graphics, and binary container core for **Studios**, compiled into `libstudios_rust.so` (`arm64-v8a`, 16KB ELF page-aligned) and bridged to Kotlin via `StudiosRustBridge` with transparent fallback.

## Modules (24 Verified Units)
- **Audio & DSP**: `colour_stage.rs`, `peak_limiter.rs`, `mochy_eq.rs`, `eight_d.rs`, `loudness_dsp.rs`, `reverb_dsp.rs`, `spatial_dsp.rs`, `svf_eq.rs`, `main_loudness.rs`, `main_spatial.rs`, `transition_filter.rs`, `mix_waveform.rs`, `audio_aligner.rs`
- **Analysis & Containers**: `chord_dsp.rs`, `beat_tracker.rs`, `chord_viterbi.rs`, `dsd_crc.rs`, `mp4_sidx.rs`, `embedded_lyrics.rs`, `webm_tagger.rs`, `sha256_hash.rs`
- **Poster & Graphics**: `pixel_blur.rs`, `poster_grade.rs`, `enhance_filter.rs`

## Testing
```bash
cargo test --release
cargo build --release
```

Differential Kotlin-vs-Rust verification is executed by `StudiosRustDifferentialTest` (`./gradlew :app:testDevDebugUnitTest`).
