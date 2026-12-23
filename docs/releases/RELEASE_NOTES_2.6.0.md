# Studios v2.6.0 (`versionCode 260`)

## Highlights
- **Time Leaderboard Sync** (`TimeLeaderboardSync`): monthly active listening time is tracked in-app (WIB, UTC+7) and synced with the website Time Leaderboard.
- **Floating Lyrics Pill** (`MochyFloatingPillOverlay`, `FloatingLyricsServiceController`): new floating pill overlay with a dedicated controller for the floating lyrics service.
- **Player Styles Overlay** (`StudiosPlayerStylesOverlay`): new style options layered over the Now Playing screen, with updated player/lyrics UI in `sharedUi`.
- **Recap Scratch Card** (`MochyRecapScratchCard`): new scratch-card recap experience, plus a bundled display-font set for poster/recap artwork.
- **Browser Sign-In** (`StudiosBrowserSignInSheet`): new in-app browser sign-in sheet; YouTube Music login screen refreshed.
- **Onboarding Refresh**: lighter onboarding flow; the bundled onboarding video/audio resources were removed, shrinking the APK.
- **Poster & Share**: refreshed poster panels, view model and card rendering, share brand mark, image saver, and video maker.
- **Playback, Sources & Downloads**: updates across `PlaybackService`, addon sources/auth/client, download store and FLAC tagger, Discord RPC, backup, and settings.
- **UI Polish**: home, explore, library and mixes screens, Liquid Glass components, navigation/search bars, menus, gacha card, HUD overlays, splash, and settings/help sheets.

## Packaging
- Version raised from 2.5.0 (`versionCode 250`) to 2.6.0 (`versionCode 260`) everywhere: app and bundled Wear OS app, in-app version label (now read from `BuildConfig.VERSION_NAME`), Rust DSP crate, website, and documentation.
- Release APK: 64-bit `arm64-v8a` only, 16KB page-aligned, signed with APK Signature Scheme v2 + v3.
- Asset: `SpotifyBitChord-2.6.0_arm64-v8a.apk`
