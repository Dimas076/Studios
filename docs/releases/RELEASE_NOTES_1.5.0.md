# Studios v1.5.0

### Highlights
- **Auvalys-Style Media Player `...` Menu & Sound Style**: Redesigned the Media Player three-dots menu with 4 circular quick actions (*Playlist, Share, Radio, Timer*), *Song* section (*Copy link, Make poster, Listen together*), *Sound* section (*Equalizer, Sound style, Tempo and pitch, Ambient mode, System equalizer*), and smooth transition to *More actions*. Integrated Auvalys's authentic `ColourStage` DSP (*Normal, Sped up, Slowed + reverb, Nightcore, Lo-fi, 8D, Concert*) directly into `DspChain` and `PlaybackService`.
- **Listen Together Monochrome Overhaul & Anti-Stutter Sync**:
  - Removed the green Live Online indicator and rebuilt the UI in a clean borderless monochrome theme with fade/morph/scale transitions.
  - Added Minimize (3 rooms) / Maximize (5 rooms) paging via `HorizontalPager` with `•` page dot indicators.
  - Eliminated playback stuttering by reading live `currentMediaItem`, raising drift tolerance to 4.5s with a 10s seek cooldown, and adding a free user timeline slider + one-tap **Resync**.
  - Added smart auto-scroll to both Room Chat and Public Chat (auto-scrolls for new messages when near the bottom, or shows a monochrome unread pill + down-arrow button when scrolled up more than 4 messages).
- **Home Hero Listen Together Card**: Added a Mochy-style monochrome borderless Listen Together card with live chat preview to the Home Hero Carousel.
- **Fast 512 KB Range Chunked Chords Engine**: Replaced throttled single-request audio fetching with fast 512 KB `Range` chunking so Auvalys chord analysis completes rapidly without timing out.
