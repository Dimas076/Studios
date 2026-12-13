# Studios v1.6.0

### Highlights
- **Chords Engine Fix**: Connected Auvalys's chord analyzer directly to Studios's `AudioCache` (`bitchord://watch?v=<id>`) with automatic buffering wait and chunked range-request fallback, fixing "Unavailable" chord detection across cached and streamed tracks.
- **Auvalys Ambient Mode**: Added full-screen Ambient Mode in the Media Player `...` menu with dynamic artwork color extraction, slow-drifting ambient radial glows, live clock, keep-screen-on, and auto-hiding glass playback controls.
- **Media Player Menu Refinements**: Fixed the Timer button circular geometry so all quick actions are perfect 1:1 circles, added a **Chords** toggle inside **More actions**, and removed the redundant System equalizer entry.
- **Listen Together Overhaul**:
  - **Profile Avatars**: Displays real user profile pictures across room members, members sheet, Room Chat, Global Chat, and the Home Hero card.
  - **Full-Screen Pullable Sheets**: Global Chat and Active Room sheets expand to full-screen on pull-up, minimize or dismiss by dragging the top pill handle down, and respond cleanly to Back gestures.
  - **Global Chat `+` Room Invite**: Share live room invite cards directly into Public Chat with one-tap `Join`.
  - **Active Rooms List**: Minimized mode shows 1 room per page and Maximized mode shows 7 rooms per page with the toggle placed inline beside `Active rooms` (Refresh button removed).
  - **Active Room Cleanup**: Displays up to 4 circular member avatars with an icon-only Members button + compact count, adds **Add song / Suggest song** search inside the room, and moves **Copy code** into a new Auvalys-style **Share** popup complete with generated QR code, Copy code, Copy link, Share link, and Share to Public Chat.
  - **Smart Chat Scroll**: Updated manual scroll hold + unread jump-to-bottom threshold to 7 messages.
- **Liquid Glass Listening Room Pill**: Displays a sleek Liquid Glass `Listening • <N>` pill with a 4-bar rounded animated audio wave once per room session when entering Home, Radio, Explore, or Library while playing in a room (4s duration, tap to open Listen Together).
- **Home Hero Listen Together Card**: Pure monochrome, zero-outline 5-row live chat highlight stack where the newest message enters smoothly at the bottom enlarged and crisp while older messages shift upward with progressive blur and fade.
- **Performance & Culling**: Added off-screen culling for Hero animations and reduced unnecessary recompositions without altering active visuals.
