export interface ScreenshotItem {
  id: number;
  src: string;
  cat: "playback" | "social" | "dsp";
  num: string;
  title: string;
  desc: string;
}

export interface ReleaseInfo {
  tag: string;
  name: string;
  publishedAt: string;
  apkName: string;
  apkSizeMB: string;
  downloadUrl: string;
  htmlUrl: string;
  notes: string[];
}

export const STUDIO_FONTS = [
  { family: "'Bebas Neue', sans-serif", weight: "400", style: "normal", ls: "0.16em" },
  { family: "'Anton', sans-serif", weight: "400", style: "normal", ls: "0.1em" },
  { family: "'Rubik Glitch', system-ui", weight: "400", style: "normal", ls: "0.06em" },
  { family: "'Oswald', sans-serif", weight: "700", style: "normal", ls: "0.14em" },
  { family: "'Teko', sans-serif", weight: "700", style: "normal", ls: "0.16em" },
  { family: "'Permanent Marker', cursive", weight: "400", style: "normal", ls: "0.06em" },
  { family: "'Instrument Serif', Georgia, serif", weight: "400", style: "italic", ls: "0.08em" },
  { family: "'Syne', sans-serif", weight: "800", style: "normal", ls: "0.08em" },
] as const;

export const SCREENSHOTS: ScreenshotItem[] = [
  { id: 0, src: "/assets/ss_home_rewrap.jpg", cat: "playback", num: "01", title: "Home & Yearly Rewrap", desc: "Yearly Rewrap hero stack, Top Picks for You, and floating Liquid Glass mini player dock." },
  { id: 1, src: "/assets/ss_now_playing.jpg", cat: "playback", num: "02", title: "Full-Bleed Now Playing", desc: "Ambient blurred artwork canvas, synced live lyric preview, and clean iOS-inspired controls." },
  { id: 2, src: "/assets/ss_lyrics_chords.jpg", cat: "playback", num: "03", title: "Live Lyrics & Inline Chords", desc: "Real-time chord progression strip with Capo & Diagrams synced above bold active lyrics." },
  { id: 3, src: "/assets/ss_audio_fx.jpg", cat: "dsp", num: "04", title: "Audio FX & 8D Spatial", desc: "Flat, Studio Warm, Concert Hall & 8D presets with live Reverb and 360° binaural orbit radar." },
  { id: 4, src: "/assets/ss_audio_lab.jpg", cat: "dsp", num: "05", title: "Audio Lab & Output Precision", desc: "Custom Equalizer, Loudness FX, Wi-Fi High quality, 5s Crossfade, and 48.0 kHz PCM telemetry." },
  { id: 5, src: "/assets/ss_song_poster.jpg", cat: "playback", num: "06", title: "Song Poster Studio", desc: "1:1 Square shareable posters with Orbit floating track cards, Shuffle Design, and custom photos." },
  { id: 6, src: "/assets/ss_explore.jpg", cat: "social", num: "07", title: "Explore Moods & Genres", desc: "Curated Chill, Commute, Focus, Gaming, and Sleep tiles above the translucent Liquid Glass dock." },
  { id: 7, src: "/assets/ss_speed_dial.jpg", cat: "social", num: "08", title: "Summon Speed Dial", desc: "Dynamic tilted album collage hero on Home with one-tap Summon playback." },
  { id: 8, src: "/assets/ss_listen_together.jpg", cat: "social", num: "09", title: "Listen Together Live Room", desc: "Synced multi-listener rooms with live queue, suggest, resync, and integrated Room Chat." },
  { id: 9, src: "/assets/ss_public_chat.jpg", cat: "social", num: "10", title: "Live Global Public Chat", desc: "Real-time community Public Chat with live online counter embedded right on the Home feed." },
  { id: 10, src: "/assets/ss_liked_playlist.jpg", cat: "playback", num: "11", title: "Liked Music & Playlists", desc: "Auto playlists with dynamic artwork tint, track duration overview, and one-tap Make Poster." },
  { id: 11, src: "/assets/ss_mod_studio.jpg", cat: "dsp", num: "12", title: "Mod Studio — Lyrics Engine", desc: "Auvalys inline chord toggle, Active Line alignment (Top/Balanced/Center), and typography sliders." },
  { id: 12, src: "/assets/ss_appearance.jpg", cat: "dsp", num: "13", title: "Appearance & Identity", desc: "Switch App Style between Spotify, SoundCloud, and Apple Music plus UI Style V2 (Mochy) & SF Pro." },
];

export const FALLBACK_RELEASES: ReleaseInfo[] = [
  {
    tag: "v2.6.0",
    name: "Studios v2.6.0",
    publishedAt: "2026-12-14T05:14:04Z",
    apkName: "SpotifyBitChord-2.6.0_arm64-v8a.apk",
    apkSizeMB: "87.95 MB",
    downloadUrl: "https://github.com/Fadiba21/Studios/releases/download/v2.6.0/SpotifyBitChord-2.6.0_arm64-v8a.apk",
    htmlUrl: "https://github.com/Fadiba21/Studios/releases/tag/v2.6.0",
    notes: [
      "24-unit native Rust core (libstudios_rust.so) with 16KB ELF alignment",
      "Media3 32-bit float playback, Mochy Audio Lab DSP, and USB DAC bit-perfect mode",
      "Liquid Glass RenderEffect UI, Xiaomi Hyper Island live lyrics, and Listen Together rooms",
    ],
  },
];

export const SOCIAL_LINKS = {
  github: "https://github.com/Fadiba21/Studios",
  instagram: "https://instagram.com/f2iba_21",
  telegram: "https://t.me/FeyiShi",
} as const;
