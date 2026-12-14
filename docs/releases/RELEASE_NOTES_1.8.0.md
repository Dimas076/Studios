# Studios v1.8.0

### Highlights
- **Chords Engine Fixed**: Resolved the `MediaController` background-thread error (`MediaController method is called from a wrong thread`) so live chord analysis runs smoothly without failing.
- **Enlarged Home Hero Lyrics & Idle Aphorisms**: Scaled up live synced lyrics to fill the Home Hero card cleanly with a bottom black fade layered behind the text, and enlarged the rotating idle video aphorism text.
- **Listen Together Overhaul**:
  - iOS WhatsApp-style monochrome chat bubbles (deep black for others, frosted semi-transparent white for your messages) with smooth spring entrance animations and slightly larger scale.
  - Full **Reply** support in Room Chat and Public Chat.
  - **Join / Cancel** confirmation dialog before joining any room.
  - Symmetrical, slightly scaled-up active room layout.
  - **Listening • N** Liquid Glass pill now triggers whenever opening the Media Player while actively in a room.
- **Ambient Mode -> Spotify Canvas Auto-Hide**: Replaced the standalone ambient overlay with a direct **Ambient mode** toggle in the Media Player menu that triggers and syncs Spotify Canvas **Auto-hide player controls** (now **Off** by default in Spotify Canvas settings).
- **New Liquid Glass Pills**:
  - Cold-start Instagram pill (`@f2iba_21`, 4.5s, clickable to Instagram profile; skipped when resuming from Recents or while music is playing).
  - Wired 3.5mm headphone jack **Connected / Disconnected** Liquid Glass notification.
  - TWS / Bluetooth **Battery Low (<20%)** warning pill with animated crimson circular ring indicator.

### Package Details
- **Version**: `1.8.0` (`versionCode = 180`)
- **Architecture**: `arm64-v8a` (64-bit), 16KB page-aligned
