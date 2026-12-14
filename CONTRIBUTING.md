# Contributing to Studios

Thank you for contributing to **Studios**. Follow these guidelines to ensure an efficient development and review process.

## Proposing Contributions
- Substantial features, refactors, or UI redesigns should normally be discussed before implementation. Open an issue on GitHub to outline your proposal.
- Straightforward bug fixes, documentation improvements, or minor corrections can be submitted directly as a Pull Request.

## Branch and Pull Request Workflow
When contributing:
- Fork the repository and create a descriptive branch from `main` (e.g., `fix/streaming-buffer`, `docs/readme-update`).
- Keep pull requests focused on a single change or bug fix. Avoid mixing unrelated refactors, cosmetic tweaks, or mass reformatting with functional changes.
- Keep your branch synchronized with `main`.
- Provide a clear PR description explaining what was changed and why, along with test/build validation details.

## Development Setup
The project requires the following tools:
- **JDK**: Java Development Kit 17 (Eclipse Temurin 17 recommended).
- **Android SDK**: `compileSdk = android-37.0`, `targetSdk = 36`, `minSdk = 26`.
- **C/C++ NDK & CMake**: CMake `3.22.1` and Android NDK `27.3.13750724` (for native audio components under `app/src/main/cpp`).
- **Rust Native Core (Optional, prebuilt `.so` included)**: Rust toolchain (`rust/studios-dsp-rs`) if modifying native Rust DSP/container code (`libstudios_rust.so`).
- **Listen Together Backend (Optional)**: Go 1.22+ if developing or testing the party server (`backend/`).

## Build and Test Commands
Run Gradle commands from the repository root.

Build dev APK:
```bash
./gradlew :app:assembleDevDebug
```

Build prod release APK (arm64-v8a):
```bash
./gradlew :app:assembleProdRelease -x lintVitalProdRelease
```

Run unit tests:
```bash
./gradlew :app:testDevDebugUnitTest
```

Run a specific test:
```bash
./gradlew :app:testDevDebugUnitTest --tests "com.music.bitchord.rust.StudiosRustDifferentialTest"
```

Run Rust unit tests (when modifying `rust/studios-dsp-rs`):
```bash
cd rust/studios-dsp-rs && cargo test --release
```

## Code Quality
- Follow idiomatic Kotlin and Jetpack Compose conventions.
- Maintain the project's separation of concerns across UI, playback services, data repositories, and native Rust/C++ bridges.
- Any change to `rust/studios-dsp-rs` must pass differential tests (`StudiosRustDifferentialTest`) against the Kotlin fallback implementation.
- Keep diffs focused and minimal. Avoid unnecessary third-party dependencies.

## Audio Changes and Telemetry
For audio changes: application telemetry must not be presented as proof of physical hardware behavior unless that hardware behavior was actually verified.

Distinguish clearly between source metadata, decoder format, internal DSP format, AudioTrack output, AudioFlinger/HAL state, advertised device capability, and external physical endpoint behavior.

## Dependencies and Licensing
Studios is licensed under the **GNU General Public License v3.0 (GPLv3)**.

All contributed code and dependencies must be strictly compatible with GPLv3. Avoid introducing external dependencies unless strictly necessary; any new dependency must be evaluated for necessity, binary size, and license compliance.
