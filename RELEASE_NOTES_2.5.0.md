# Studios v2.5.0 (`versionCode 250`)

## Wave 5: Rust Logic & Binary Container Core (`libstudios_rust.so`, 24 Verified Units Total)
Ported 4 high-impact binary container and business-logic engines to native Rust using the `rust-anything` piece-by-piece methodology with byte-exact differential verification and transparent Kotlin runtime fallback (`StudiosRustBridge.isAvailable`), with zero UI or behavioral regressions:

- **Unit 21 — `Mp4Sidx`** (`mp4_sidx.rs`): Fragmented MP4 box walker and `sidx` segment index builder (`exactByteMatch = true`, **59.90×** faster on host benchmark: `0.84ms` → `0.01ms`; verified by `Mp4SidxTest`).
- **Unit 22 — `EmbeddedLyrics`** (`embedded_lyrics.rs`): Multi-container binary embedded lyrics parser supporting MP4/M4A (`©lyr` & `BITCHORD_LYRICS`), FLAC VorbisComment, Matroska/WebM EBML VINT, and MP3 ID3v2.2/2.3/2.4 `USLT`/`ULT` with unsynchronisation (`exactMatch = true`, **12.77×** faster on 144KB WebM: `2.77ms` → `0.22ms`; verified by `EmbeddedLyricsTest`).
- **Unit 23 — `WebmTagger`** (`webm_tagger.rs`): Matroska/WebM EBML binary tag and cover attachment appender (`exactByteMatch = true`, **4.39×** faster on 144KB WebM: `0.53ms` → `0.12ms`; verified by `MediaTaggerTest`).
- **Unit 24 — `BucketMath.hash`** (`sha256_hash.rs`): Pure-Rust zero-dependency FIPS 180-4 SHA-256 hex digest for Replay stats sync buckets (`exactMatch = true`, **22.74×** faster on 256KB payload: `19.73ms` → `0.87ms`; verified by `BucketMathTest`).

## Verification & Packaging
- `cargo test --release`: 7/7 Rust unit tests passed.
- Gradle JVM unit tests: `StudiosRustDifferentialTest` (24/24 units), `Mp4SidxTest`, `EmbeddedLyricsTest`, `MediaTaggerTest`, `BucketMathTest`, and `Party*Test` all passed.
- `libstudios_rust.so` (`arm64-v8a`): 16KB ELF page-size aligned (`-Wl,-z,max-page-size=16384`).
- Release APK: zipaligned (`-p 4`), signed with APK Signature Scheme v2 + v3 using persistent Studios release key.
