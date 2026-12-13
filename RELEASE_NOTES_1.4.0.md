# Studios v1.4.0

### Highlights
- **Fixed Auvalys Chords Engine**: Resolved the "unavailable" chord failure on release builds by adding R8 keep rules for `com.auvalys.**` and `concentus` Opus decoding, plus automatic direct-stream fallback via `StreamResolver` when tracks are not yet cached locally.
- **Listen Together on Radio (Auvalys ORI UI)**: Moved Listen Together out of Settings to the very top of the **Radio** tab with Auvalys's authentic ORI layout (`Rooms` / `Global Chat` segmented toggle, animated `Your Room` glass card, spring-press `+ Create Room` & `Join with Code` buttons, active public rooms with album artwork, and full cross-app room sync on `srv.auvalys.id`).
- **Cleaner Categorized Settings & Simplified Titles**: Streamlined Spotify Mod Studio on the Settings page and inside the Studio sheet into essential categories (`Display`, `Lyrics & Chords`, `Overlays`) with concise titles while keeping all `(?)` visual help popups.
- **Codebase Cleanup & Optimization**: Removed unused legacy poster UI code (`PosterStudioSheet.kt`, 51 KB) and rebuilt with R8 minification and 16KB page alignment.
