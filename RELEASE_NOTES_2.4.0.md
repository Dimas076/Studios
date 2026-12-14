# Studios v2.4.0 (`versionCode 240`)

## Auvalys Live / Listen Together Host Sync Fixes
- **Direct `PlaybackService` Hooks for Auvalys Live**: Added `syncAuvalysLiveAsHost(force = true)` inside `PlaybackService.kt` reading live `player` state (`currentMediaItem`, `currentMediaItemIndex`, upcoming 20 non-device queue items, `playWhenReady`, `currentPosition`, `duration`) and broadcasting immediately to `AuvalysLiveClient` on:
  - `adoptPlayer()` (manual Next crossfade handoff and auto crossfade)
  - `onMediaItemTransition()`
  - `onPlayWhenReadyChanged()`
  - `onTimelineChanged()`
  - Active room creation/host takeover and `hostForceBroadcastRequests`
- **No More Stale `playing = false` During Next Buffering**: Updated all 4 broadcast sites in `AuvalysListenTogetherSheet.kt` to read live `controller.currentMediaItemIndex` and `controller.playWhenReady` instead of `player.queue.indexOfFirst` and `isPlaying` (which previously broadcast `playing = false` during `STATE_BUFFERING` immediately after Next and broke on duplicate queue entries).
- **Multi-Source Track ID & Full Queue Sync**:
  - Relaxed `AuvalysLiveClient.kt` `songId` and queue item validation regex from `^[A-Za-z0-9_-]{6,32}$` to `^[A-Za-z0-9_.:|-]{2,96}$` (still rejecting `content://` and `file://` local URIs) so Spotify, Tidal, Qobuz, Addon, and YouTube tracks sync cleanly instead of being dropped to `null`.
  - Expanded queue deduplication hash (`qKey`) from 6 items to 20 items and updated `roomQueue` optimistically on host broadcast.
  - Hardened stale self-echo guards in `room.state` and `play.state` even when `controlAll == true`, and added automatic `requestHostBroadcast()` when a newly created room has `play.song == null`.

## Wave 4 Rust Native Compute Rewrite (`libstudios_rust.so`, 20 Verified Units Total)
All 4 new units were ported using the `rust-anything` piece-by-piece methodology with bit-exact differential verification (`StudiosRustDifferentialTest`) and transparent Kotlin runtime fallback via `StudiosRustBridge.isAvailable`:
- **Unit 17 — `VersionAudioAligner`** (`audio_aligner.rs`): RMS energy envelope + FFT-accelerated normalized cross-correlation (`envMaxDiff = 0.0`, `confDiff = 0.0`, exact lag match, **5.54×** faster on host benchmark).
- **Unit 18 — `BackdropBlurTransformation` & `Gfx.blurInPlace`** (`pixel_blur.rs`): 3-pass sliding-window ARGB box blur for both clamped and unclamped radius modes (`diffPixels = 0`, **4.63×** faster).
- **Unit 19 — `Effects.GradeMap.apply`** (`poster_grade.rs`): Q12 fixed-point colour grading, saturation, vignette/key-light gain, Bayer 4×4 dithering, and hash film grain (`diffPixels = 0`, **29.76×** faster).
- **Unit 20 — `EnhanceFilter`** (`enhance_filter.rs`): 5×5 Lee edge-preserving local-statistics denoise + Catmull-Rom 4-tap cubic upscale (`diffPixels = 0`, `maxChannelDiff = 0`, **4.09×** faster).

## Build & Verification
- `cargo test --release`: 6/6 Rust unit tests passed.
- `StudiosRustDifferentialTest` (20/20 units) + `Party*Test` + `VersionAudioAlignerCorrelationTest`: all passed.
- `libstudios_rust.so` (`arm64-v8a`): 16KB ELF page-size aligned (`-Wl,-z,max-page-size=16384`).
- Release APK: zipaligned (`-p 4`), signed with APK Signature Scheme v2 + v3 using persistent Studios release key.
