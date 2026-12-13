# Studios v2.0.0

## Highlights
- **Seamless Mini Player ↔ Media Player Morph & Blur Optimization**:
  - Refined the Mini Player ↔ Media Player open/close morph curve with continuous smoothstep width, corner radius, and closing tail handoff so collapsing back into the Mini Player connects seamlessly.
  - Lowered Media Player backdrop blur render resolution while preserving the same blur softness for smoother frame times.
- **Smooth Audio Fade & Instant Manual Next Crossfade**:
  - Added smooth volume fade-out on pause and smooth fade-in on resume instead of abrupt audio cuts.
  - Pressing the **Next** track button now triggers a smooth equal-power crossfade directly into the next track.
- **Smart First-Install Low-RAM Protection & Hyper Island Permissions**:
  - Added a one-time first-install RAM check: devices with 4 GB RAM or less automatically disable Liquid Glass for smoother performance and display a one-time notice upon entering Home.
  - Enabling **Hyper Island Lyrics** now automatically prompts for Android notification permission (`POST_NOTIFICATIONS` on Android 13+, or opens notification settings on older versions if disabled).
- **Auvalys Listen Together Polish & Host Controls**:
  - Restored the `Listening • N` popup to appear once per room on Home only (disabled when opening Media Player).
  - Authoritative host playback with optimistic room updates, Host **Room Controls** (Public Room, Everyone Can Control, Song Suggestions, Global Chat invite, Push Sync), Song Suggestions management in Queue, and Host Member Moderation (Transfer Host & Remove Member).
- **Optimized First-Install Video Onboarding & Native Studios Login**:
  - Fullscreen video intro (`00:11` rise + scale entrance, 1.6s smooth speed ramping, kinetic heading, direct Google / YouTube Music sign-in, pill-collapse submit animation, 3.5s loop-only audio fade-in, 4.5s cross-screen progressive blur bridge, and GPU-cached blurs).

## Build Info
- Package: `com.spotify.bitchord`
- Version: `2.0.0` (`versionCode 200`)
- ABI: `arm64-v8a` (16KB page-aligned, v1 + v2 + v3 signed)
