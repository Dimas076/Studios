# Studios v1.7.0

## What's New
- **Dynamic 3-Mode Home Hero Card**:
  - **Listen Together Mode**: Shows the live 5-row monochrome chat highlight stack while you're in a room.
  - **Live Lyrics Mode**: When playing music outside a room, the card smoothly transforms into live synced lyrics with the active line anchored at the bottom, lightweight progressive blur on previous lines, and a blurred album artwork backdrop.
  - **Idle Motion Mode**: When paused or idle outside a room, plays a crisp 720p 30fps looping ambient animation (aspect-ratio preserved, auto-paused off-screen) paired with rotating poetic English aphorisms.
- **Listen Together Improvements**:
  - Fixed ghost playback syncing after leaving or ending a room — leaving a room now completely detaches playback sync.
  - Hid page indicator dots on the Radio room list when minimized.
  - Expanded active room member avatar row to show up to 5 circular profile photos.
  - Synced Google account login hint with Studios' active Google account and added tap-to-change profile photo support.
- **Poster Studio Upgrades**:
  - Opening **Make poster** from a Playlist or Liked Songs now pre-loads the actual songs from that list into Poster Studio.
  - Added an **+ Add song** search button inside Poster Studio's Songs panel so you can search and add any track directly.
- **Auvalys Chords Reliability Fix**:
  - Rebuilt audio source handoff to copy fully cached tracks directly to a local file for native WebM/Opus extraction, added multi-fallback stream resolution (`StreamResolver` + `SourceResolver` + plain GET fallback), and added automatic retry in the Chord Controls sheet.
- **Automated 64-bit GitHub Actions Build**:
  - Added `.github/workflows/build.yml` for automatic `arm64-v8a` release APK builds on push and tag releases.
