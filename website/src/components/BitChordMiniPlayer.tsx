"use client";

import { useEffect, useRef, useState } from "react";

interface BitChordTrack {
  id: string;
  title: string;
  artist: string;
  streamUrl: string;
  artwork: string;
}

interface TrackSeed {
  query: string;
  artist: string;
}

const VIBE_CLUSTERS: [string, string][][] = [
  [
    ["Blinding Lights", "The Weeknd"], ["Starboy", "The Weeknd"], ["Save Your Tears", "The Weeknd"],
    ["Die For You", "The Weeknd"], ["The Hills", "The Weeknd"], ["After Hours", "The Weeknd"],
    ["Snooze", "SZA"], ["Kill Bill", "SZA"], ["Saturn", "SZA"], ["Good Days", "SZA"],
    ["Pink + White", "Frank Ocean"], ["Nights", "Frank Ocean"], ["Thinkin Bout You", "Frank Ocean"],
    ["Best Part", "Daniel Caesar"], ["Get You", "Daniel Caesar"], ["Heartbreak Anniversary", "Giveon"],
    ["Location", "Khalid"], ["Young Dumb & Broke", "Khalid"], ["Love Lies", "Khalid"],
    ["All The Stars", "Kendrick Lamar"], ["One Dance", "Drake"], ["Passionfruit", "Drake"],
    ["Hold On Were Going Home", "Drake"], ["Hotline Bling", "Drake"], ["Redbone", "Childish Gambino"],
  ],
  [
    ["Birds of a Feather", "Billie Eilish"], ["Bad Guy", "Billie Eilish"], ["Wildflower", "Billie Eilish"],
    ["Lovely", "Billie Eilish"], ["Ocean Eyes", "Billie Eilish"], ["Espresso", "Sabrina Carpenter"],
    ["Please Please Please", "Sabrina Carpenter"], ["Taste", "Sabrina Carpenter"],
    ["Cruel Summer", "Taylor Swift"], ["Anti-Hero", "Taylor Swift"], ["Blank Space", "Taylor Swift"],
    ["Style", "Taylor Swift"], ["Lover", "Taylor Swift"], ["Cardigan", "Taylor Swift"],
    ["We Cant Be Friends", "Ariana Grande"], ["7 Rings", "Ariana Grande"], ["Into You", "Ariana Grande"],
    ["Levitating", "Dua Lipa"], ["Dont Start Now", "Dua Lipa"], ["New Rules", "Dua Lipa"],
    ["Vampire", "Olivia Rodrigo"], ["Drivers License", "Olivia Rodrigo"], ["Good 4 U", "Olivia Rodrigo"],
    ["Flowers", "Miley Cyrus"], ["Stay", "The Kid LAROI"], ["Peaches", "Justin Bieber"],
    ["Love Yourself", "Justin Bieber"], ["Shape of You", "Ed Sheeran"], ["Perfect", "Ed Sheeran"],
  ],
  [
    ["Die With A Smile", "Bruno Mars"], ["Locked Out of Heaven", "Bruno Mars"], ["Thats What I Like", "Bruno Mars"],
    ["Just The Way You Are", "Bruno Mars"], ["Uptown Funk", "Bruno Mars"], ["APT", "ROSE Bruno Mars"],
    ["Sunflower", "Post Malone"], ["Circles", "Post Malone"], ["Congratulations", "Post Malone"],
    ["Viva La Vida", "Coldplay"], ["Yellow", "Coldplay"], ["A Sky Full of Stars", "Coldplay"],
    ["Fix You", "Coldplay"], ["Something Just Like This", "Coldplay"],
    ["As It Was", "Harry Styles"], ["Watermelon Sugar", "Harry Styles"], ["Sign of the Times", "Harry Styles"],
    ["Beautiful Things", "Benson Boone"], ["Lose Control", "Teddy Swims"], ["Too Sweet", "Hozier"],
    ["Take Me To Church", "Hozier"], ["Counting Stars", "OneRepublic"], ["Believer", "Imagine Dragons"],
    ["Demons", "Imagine Dragons"], ["Payphone", "Maroon 5"], ["Attention", "Charlie Puth"],
  ],
  [
    ["Not Like Us", "Kendrick Lamar"], ["HUMBLE", "Kendrick Lamar"], ["Money Trees", "Kendrick Lamar"],
    ["SICKO MODE", "Travis Scott"], ["Goosebumps", "Travis Scott"], ["FEIN", "Travis Scott"],
    ["Highest In The Room", "Travis Scott"], ["Creepin", "Metro Boomin"], ["Superhero", "Metro Boomin"],
    ["See You Again", "Tyler The Creator"], ["EARFQUAKE", "Tyler The Creator"],
    ["Lose Yourself", "Eminem"], ["Without Me", "Eminem"], ["Mockingbird", "Eminem"],
    ["Runaway", "Kanye West"], ["Flashing Lights", "Kanye West"], ["Heartless", "Kanye West"],
    ["Paint The Town Red", "Doja Cat"], ["Kiss Me More", "Doja Cat"], ["Say So", "Doja Cat"],
    ["Rich Flex", "Drake"], ["Rockstar", "Post Malone"], ["Lucid Dreams", "Juice WRLD"],
  ],
  [
    ["I Wanna Be Yours", "Arctic Monkeys"], ["Do I Wanna Know", "Arctic Monkeys"], ["505", "Arctic Monkeys"],
    ["R U Mine", "Arctic Monkeys"], ["Cinnamon Girl", "Lana Del Rey"], ["Summertime Sadness", "Lana Del Rey"],
    ["Young and Beautiful", "Lana Del Rey"], ["Video Games", "Lana Del Rey"],
    ["Glimpse of Us", "Joji"], ["Slow Dancing in the Dark", "Joji"], ["Sanctuary", "Joji"],
    ["Sweater Weather", "The Neighbourhood"], ["Daddy Issues", "The Neighbourhood"], ["Softcore", "The Neighbourhood"],
    ["Apocalypse", "Cigarettes After Sex"], ["Sunsetz", "Cigarettes After Sex"], ["K.", "Cigarettes After Sex"],
    ["The Less I Know The Better", "Tame Impala"], ["Borderline", "Tame Impala"],
    ["Heat Waves", "Glass Animals"], ["Midnight City", "M83"], ["From The Start", "Laufey"],
    ["Glue Song", "Beabadoobee"], ["Limbo", "Keshi"], ["Lowkey", "NIKI"], ["Every Summertime", "NIKI"],
  ],
  [
    ["Get Lucky", "Daft Punk"], ["Instant Crush", "Daft Punk"], ["One More Time", "Daft Punk"],
    ["Summer", "Calvin Harris"], ["One Kiss", "Calvin Harris"], ["Wake Me Up", "Avicii"],
    ["The Nights", "Avicii"], ["Closer", "The Chainsmokers"], ["Dont Let Me Down", "The Chainsmokers"],
    ["Happier", "Marshmello"], ["In The Name of Love", "Martin Garrix"], ["Clarity", "Zedd"],
    ["Diamonds", "Rihanna"], ["Umbrella", "Rihanna"], ["We Found Love", "Rihanna"],
    ["Poker Face", "Lady Gaga"], ["Bad Romance", "Lady Gaga"], ["Shallow", "Lady Gaga"],
    ["Rolling in the Deep", "Adele"], ["Someone Like You", "Adele"], ["Set Fire to the Rain", "Adele"],
    ["Seven", "Jung Kook"], ["Standing Next to You", "Jung Kook"], ["Super Shy", "NewJeans"],
    ["Shinunoga E-Wa", "Fujii Kaze"], ["Night Dancer", "imase"], ["Numb", "Linkin Park"],
    ["In The End", "Linkin Park"], ["Creep", "Radiohead"], ["Bohemian Rhapsody", "Queen"],
  ],
];

function shufflePairs(arr: [string, string][]): [string, string][] {
  const a = arr.slice();
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

function normalizeTrackKey(title: string, artist: string): string {
  const t = String(title || "").toLowerCase().replace(/\([^)]*\)|\[[^\]]*\]/g, "").replace(/[^a-z0-9]+/g, " ").trim();
  const a = String(artist || "").toLowerCase().split(",")[0].replace(/[^a-z0-9]+/g, " ").trim();
  return `${t}|${a}`;
}

const SAAVN_MIRRORS = [
  "https://saavn.sumit.co/api/search/songs?query=",
  "https://jiosaavn-api-privatecvc2.vercel.app/search/songs?query=",
];
const JUNK_VERSION_RE =
  /(nightcore|sped up|slowed|reverb|karaoke|instrumental|tribute|cover|8d audio|lofi|lo-fi|ringtone|pitched)/i;

const SCROLL_THRESHOLD = 360;
const IDLE_COLLAPSE_MS = 4000;

function decodeText(s: string): string {
  return String(s || "")
    .replace(/&quot;/g, '"')
    .replace(/&#039;|&apos;/g, "'")
    .replace(/&amp;/g, "&");
}

function fmtSec(sec: number): string {
  if (!sec || !isFinite(sec) || sec < 0) return "0:00";
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${s < 10 ? "0" + s : s}`;
}

export function BitChordMiniPlayer() {
  const pillRef = useRef<HTMLElement | null>(null);
  const pillProgRef = useRef<SVGRectElement | null>(null);
  const orbProgRef = useRef<SVGCircleElement | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const idleTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const currentTrackRef = useRef<BitChordTrack | null>(null);
  const playedIdsRef = useRef<Set<string>>(new Set());
  const playedTitleKeysRef = useRef<Set<string>>(new Set());
  const lastArtistRef = useRef<string>("");
  const clusterDecksRef = useRef<[string, string][][]>(VIBE_CLUSTERS.map(() => []));
  const clusterRef = useRef<number>(Math.floor(Math.random() * VIBE_CLUSTERS.length));
  const fetchingRef = useRef<boolean>(false);
  const playingRef = useRef<boolean>(false);
  const scrolledDeepRef = useRef<boolean>(false);
  const draggingRef = useRef<boolean>(false);
  const pausedVideosRef = useRef<HTMLVideoElement[]>([]);

  const [trackMeta, setTrackMeta] = useState<{ title: string; artist: string; artwork: string }>({
    title: "Loading track…",
    artist: "Studios Radio",
    artwork: "",
  });
  const [artLoaded, setArtLoaded] = useState<boolean>(false);
  const [artSwitching, setArtSwitching] = useState<boolean>(false);
  const [isPlaying, setIsPlaying] = useState<boolean>(false);
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [isCollapsed, setIsCollapsed] = useState<boolean>(false);
  const [isNavScrolled, setIsNavScrolled] = useState<boolean>(false);
  const [nextNudged, setNextNudged] = useState<boolean>(false);
  const [modalOpen, setModalOpen] = useState<boolean>(false);
  const [curTime, setCurTime] = useState<number>(0);
  const [duration, setDuration] = useState<number>(0);
  const [isDraggingScrub, setIsDraggingScrub] = useState<boolean>(false);

  const pillLenRef = useRef<number>(288);
  const orbLenRef = useRef<number>(119.38);

  const setProgress = (ratio: number, instant = false) => {
    const c = Math.max(0, Math.min(1, ratio || 0));
    const trans = instant ? "none" : "stroke-dashoffset 0.25s linear";
    if (pillProgRef.current) {
      pillProgRef.current.style.transition = trans;
      pillProgRef.current.style.strokeDashoffset = String(pillLenRef.current * (1 - c));
    }
    if (orbProgRef.current) {
      orbProgRef.current.style.transition = trans;
      orbProgRef.current.style.strokeDashoffset = String(orbLenRef.current * (1 - c));
    }
  };

  const clearIdleTimer = () => {
    if (idleTimerRef.current) {
      clearTimeout(idleTimerRef.current);
      idleTimerRef.current = null;
    }
  };

  const collapsePill = () => {
    clearIdleTimer();
    setIsCollapsed(true);
  };

  const resetInactivityTimer = () => {
    clearIdleTimer();
    idleTimerRef.current = setTimeout(() => setIsCollapsed(true), IDLE_COLLAPSE_MS);
  };

  const expandPill = () => {
    setIsCollapsed(false);
    resetInactivityTimer();
  };

  const clearCurrentAudioCache = () => {
    const audio = audioRef.current;
    if (audio) {
      try {
        audio.pause();
        audio.removeAttribute("src");
        audio.load();
      } catch {}
    }
    currentTrackRef.current = null;
    playingRef.current = false;
    setIsPlaying(false);
    setCurTime(0);
    setDuration(0);
    setProgress(0, true);
  };

  const pickNextSeed = (): TrackSeed => {
    if (Math.random() > 0.6) {
      clusterRef.current =
        (clusterRef.current + 1 + Math.floor(Math.random() * (VIBE_CLUSTERS.length - 1))) %
        VIBE_CLUSTERS.length;
    }
    if (!clusterDecksRef.current[clusterRef.current].length) {
      clusterDecksRef.current[clusterRef.current] = shufflePairs(VIBE_CLUSTERS[clusterRef.current]);
    }
    const deck = clusterDecksRef.current[clusterRef.current];
    let pickIdx = deck.length - 1;
    for (let i = deck.length - 1; i >= 0; i--) {
      if (deck[i][1].toLowerCase() !== lastArtistRef.current.toLowerCase()) {
        pickIdx = i;
        break;
      }
    }
    const pair = deck.splice(pickIdx, 1)[0];
    lastArtistRef.current = pair[1];
    return { query: `${pair[0]} ${pair[1]}`, artist: pair[1] };
  };

  const resolveSingleTrack = async (seed: TrackSeed): Promise<BitChordTrack | null> => {
    for (const mirror of SAAVN_MIRRORS) {
      try {
        const res = await fetch(`${mirror}${encodeURIComponent(seed.query)}&limit=6`, {
          cache: "no-store",
        });
        if (!res.ok) continue;
        const data = await res.json();
        const results = data?.data?.results || [];
        let best: any = null;
        let bestScore = -999;

        for (const cand of results) {
          const cid = String(cand?.id || "");
          const cArtist = Array.isArray(cand.artists?.primary) ? cand.artists.primary.map((a: any) => a.name || "").join(", ") : String(cand.primaryArtists || seed.artist);
          const cKey = normalizeTrackKey(String(cand.name || cand.title || ""), cArtist);
          if (!cid || playedIdsRef.current.has(cid) || playedTitleKeysRef.current.has(cKey)) continue;
          const dls = Array.isArray(cand.downloadUrl) ? cand.downloadUrl : [];
          const streamObj =
            dls.find((d: any) => d?.quality === "160kbps" && (d.url || d.link)) ||
            dls.find((d: any) => d?.quality === "96kbps" && (d.url || d.link)) ||
            dls.find((d: any) => d?.quality === "320kbps" && (d.url || d.link)) ||
            dls[dls.length - 1];
          const streamUrl = streamObj?.url || streamObj?.link || "";
          const dur = Number(cand.duration || 0);
          if (!streamUrl || dur < 90) continue;

          const name = String(cand.name || cand.title || "");
          const artistRaw = Array.isArray(cand.artists?.primary)
            ? cand.artists.primary.map((a: any) => a.name || "").join(", ")
            : String(cand.primaryArtists || seed.artist);

          let score = 0;
          if (artistRaw.toLowerCase().includes(seed.artist.toLowerCase())) score += 60;
          if (JUNK_VERSION_RE.test(name)) score -= 80;
          if (dur >= 140 && dur <= 390) score += 25;
          if (streamUrl.includes("_160.")) score += 15;

          if (score > bestScore) {
            bestScore = score;
            best = { cand, streamUrl, artistRaw };
          }
        }

        if (best && bestScore > -20) {
          const imgs = Array.isArray(best.cand.image) ? best.cand.image : [];
          const lastImg = imgs[imgs.length - 1];
          const artwork = lastImg?.url || lastImg?.link || "";
          if (artwork) {
            return {
              id: String(best.cand.id),
              title: decodeText(best.cand.name || best.cand.title || seed.query),
              artist: decodeText(best.artistRaw || seed.artist),
              streamUrl: best.streamUrl,
              artwork,
            };
          }
        }
      } catch {}
    }
    return null;
  };

  // Strictly loads ONLY 1 track on demand; never prefetches the next track while playing
  const loadSingleTrack = async (autoPlay: boolean) => {
    if (fetchingRef.current) return;
    fetchingRef.current = true;
    setIsLoading(true);
    clearCurrentAudioCache();

    let track: BitChordTrack | null = null;
    for (let attempt = 0; attempt < 4 && !track; attempt++) {
      track = await resolveSingleTrack(pickNextSeed());
    }
    fetchingRef.current = false;

    if (!track || !audioRef.current) {
      setIsLoading(false);
      return;
    }

    currentTrackRef.current = track;
    playedIdsRef.current.add(track.id);
    playedTitleKeysRef.current.add(normalizeTrackKey(track.title, track.artist));
    if (playedIdsRef.current.size > 140) {
      playedIdsRef.current.clear();
      playedTitleKeysRef.current.clear();
    }

    setArtSwitching(true);
    setTrackMeta({ title: track.title, artist: track.artist, artwork: track.artwork });

    if (autoPlay) {
      audioRef.current.src = track.streamUrl;
      try {
        await audioRef.current.play();
        playingRef.current = true;
        setIsPlaying(true);
        setIsLoading(false);
      } catch {
        playingRef.current = false;
        setIsPlaying(false);
        setIsLoading(false);
      }
    } else {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    if (pillProgRef.current) {
      pillLenRef.current = pillProgRef.current.getTotalLength();
      pillProgRef.current.style.strokeDasharray = String(pillLenRef.current);
      pillProgRef.current.style.strokeDashoffset = String(pillLenRef.current);
    }
    if (orbProgRef.current) {
      orbLenRef.current = orbProgRef.current.getTotalLength();
      orbProgRef.current.style.strokeDasharray = String(orbLenRef.current);
      orbProgRef.current.style.strokeDashoffset = String(orbLenRef.current);
    }

    const audio = new Audio();
    audio.preload = "none";
    audio.volume = 0.52;
    audioRef.current = audio;

    const onEnded = () => {
      clearCurrentAudioCache();
      loadSingleTrack(true);
    };
    const onErr = () => {
      if (playingRef.current) {
        clearCurrentAudioCache();
        loadSingleTrack(true);
      }
    };
    const onTime = () => {
      if (document.hidden || draggingRef.current) return;
      const cur = audio.currentTime || 0;
      const dur = audio.duration && isFinite(audio.duration) ? audio.duration : 0;
      setCurTime(cur);
      if (dur > 0) {
        setDuration(dur);
        setProgress(cur / dur, false);
      }
    };
    audio.addEventListener("ended", onEnded);
    audio.addEventListener("error", onErr);
    audio.addEventListener("timeupdate", onTime);
    audio.addEventListener("loadedmetadata", onTime);

    const syncPillPos = () => {
      const el = pillRef.current;
      if (!el) return;
      const menuBtn = document.getElementById("menuToggleBtn") || document.querySelector(".nav-menu-btn");
      if (menuBtn) {
        const rect = menuBtn.getBoundingClientRect();
        if (rect.width > 0 && rect.height > 0) {
          el.style.left = (rect.left + rect.width / 2).toFixed(1) + "px";
          el.style.right = "auto";
          el.style.top = Math.round(rect.bottom + 10) + "px";
          return;
        }
      }
      const navInner = document.querySelector(".nav-inner");
      if (navInner) {
        const nr = navInner.getBoundingClientRect();
        el.style.left = (nr.right - 22).toFixed(1) + "px";
        el.style.right = "auto";
        el.style.top = "";
      }
    };
    syncPillPos();
    window.addEventListener("resize", syncPillPos, { passive: true });

    const onScroll = () => {
      const y = window.scrollY || 0;
      setIsNavScrolled(y > 36);
      setTimeout(syncPillPos, 200);
      const deep = y > SCROLL_THRESHOLD;
      if (deep && !scrolledDeepRef.current) collapsePill();
      scrolledDeepRef.current = deep;
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();
    resetInactivityTimer();

    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setModalOpen(false);
        document.body.classList.remove("bc-modal-open");
      }
    };
    window.addEventListener("keydown", onKey);

    const bodyObs = new MutationObserver(() => {
      if (document.body.classList.contains("poster-studio-open") && playingRef.current) {
        audio.pause();
        playingRef.current = false;
        setIsPlaying(false);
      }
    });
    bodyObs.observe(document.body, { attributes: true, attributeFilter: ["class"] });

    const bootTimer = setTimeout(() => loadSingleTrack(false), 700);

    return () => {
      clearTimeout(bootTimer);
      clearIdleTimer();
      clearCurrentAudioCache();
      audio.removeEventListener("ended", onEnded);
      audio.removeEventListener("error", onErr);
      audio.removeEventListener("timeupdate", onTime);
      audio.removeEventListener("loadedmetadata", onTime);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", syncPillPos);
      window.removeEventListener("keydown", onKey);
      document.body.classList.remove("bc-modal-open");
      bodyObs.disconnect();
    };
  }, []);

  const openModal = () => {
    clearIdleTimer();
    const g = (window as any).gsap;
    if (g?.globalTimeline) g.globalTimeline.pause();
    pausedVideosRef.current = [];
    document.querySelectorAll("video").forEach((v) => {
      if (!v.paused) {
        v.pause();
        pausedVideosRef.current.push(v);
      }
    });
    setModalOpen(true);
    document.body.classList.add("bc-modal-open");
  };

  const closeModal = () => {
    draggingRef.current = false;
    setIsDraggingScrub(false);
    setModalOpen(false);
    document.body.classList.remove("bc-modal-open");
    const g = (window as any).gsap;
    if (g?.globalTimeline) g.globalTimeline.resume();
    pausedVideosRef.current.forEach((v) => {
      const p = v.play();
      if (p && typeof p.catch === "function") p.catch(() => {});
    });
    pausedVideosRef.current = [];
    resetInactivityTimer();
  };

  const handlePillClick = () => {
    if (isCollapsed) expandPill();
    else resetInactivityTimer();
  };

  const handlePosterClick = (e: React.MouseEvent) => {
    if (isCollapsed) return;
    e.stopPropagation();
    openModal();
  };

  const handleTogglePlay = async (e?: React.MouseEvent) => {
    if (e && isCollapsed) return;
    if (e) e.stopPropagation();
    if (!modalOpen) resetInactivityTimer();
    const audio = audioRef.current;
    if (!audio || !currentTrackRef.current) {
      await loadSingleTrack(true);
      return;
    }
    if (playingRef.current) {
      audio.pause();
      playingRef.current = false;
      setIsPlaying(false);
    } else {
      setIsLoading(true);
      if (!audio.getAttribute("src")) audio.src = currentTrackRef.current.streamUrl;
      try {
        await audio.play();
        playingRef.current = true;
        setIsPlaying(true);
        setIsLoading(false);
      } catch {
        await loadSingleTrack(true);
      }
    }
  };

  const handleNext = async (e?: React.MouseEvent) => {
    if (e && isCollapsed) return;
    if (e) e.stopPropagation();
    if (!modalOpen) resetInactivityTimer();
    setNextNudged(false);
    requestAnimationFrame(() => setNextNudged(true));
    await loadSingleTrack(true);
  };

  const applyScrubPointer = (el: HTMLDivElement, clientX: number, commit: boolean) => {
    const audio = audioRef.current;
    if (!audio || !audio.duration || !isFinite(audio.duration)) return;
    const rect = el.getBoundingClientRect();
    if (!rect.width) return;
    const ratio = Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
    setCurTime(ratio * audio.duration);
    setProgress(ratio, true);
    if (commit) audio.currentTime = ratio * audio.duration;
  };

  const scrubPct = duration > 0 ? Math.max(0, Math.min(100, (curTime / duration) * 100)) : 0;

  return (
    <>
      <aside
        ref={pillRef}
        className={`bc-mini-pill${isCollapsed ? " is-collapsed" : ""}${
          isNavScrolled ? " is-nav-scrolled" : ""
        }${isPlaying ? " is-playing" : ""}${isLoading ? " is-loading" : ""}`}
        aria-label="BitChord Mini Music Player"
        onClick={handlePillClick}
        onPointerDown={() => {
          if (!isCollapsed) resetInactivityTimer();
        }}
        onPointerEnter={() => {
          if (!isCollapsed) resetInactivityTimer();
        }}
      >
        <svg className="bc-ring bc-ring-pill" viewBox="0 0 44 124" aria-hidden="true">
          <rect className="bc-ring-track" x="0.85" y="0.85" width="42.3" height="122.3" rx="21.15" ry="21.15" />
          <rect ref={pillProgRef} className="bc-ring-progress" x="0.85" y="0.85" width="42.3" height="122.3" rx="21.15" ry="21.15" />
        </svg>

        <svg className="bc-ring bc-ring-orb" viewBox="0 0 40 40" aria-hidden="true">
          <circle className="bc-ring-track" cx="20" cy="20" r="19" />
          <circle ref={orbProgRef} className="bc-ring-progress" cx="20" cy="20" r="19" transform="rotate(-90 20 20)" />
        </svg>

        <div className={`bc-art-wrap${artSwitching ? " is-switching" : ""}`} onClick={handlePosterClick}>
          {trackMeta.artwork && (
            <img
              src={trackMeta.artwork}
              alt=""
              decoding="async"
              className={`bc-art-img${artLoaded ? " is-loaded" : ""}`}
              onLoad={() => {
                setArtLoaded(true);
                setArtSwitching(false);
              }}
            />
          )}
        </div>

        <div className="bc-controls">
          <button type="button" className="bc-ctrl-btn" aria-label="Play or pause music" onClick={handleTogglePlay}>
            <svg className="bc-icon-play" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M7.8 5.95c0-1.14 1.24-1.84 2.22-1.26l9.28 5.48a1.46 1.46 0 0 1 0 2.52l-9.28 5.48c-.98.58-2.22-.12-2.22-1.26V5.95z" />
            </svg>
            <svg className="bc-icon-pause" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <rect x="6.6" y="5.4" width="3.7" height="13.2" rx="1.85" />
              <rect x="13.7" y="5.4" width="3.7" height="13.2" rx="1.85" />
            </svg>
            <svg className="bc-icon-spin" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.9" strokeLinecap="round" aria-hidden="true">
              <path d="M12 3a9 9 0 0 1 9 9" />
            </svg>
          </button>

          <button type="button" className={`bc-ctrl-btn bc-next-btn${nextNudged ? " is-nudged" : ""}`} aria-label="Next track" onClick={handleNext}>
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path d="M5.6 6.85c0-1.02 1.12-1.64 1.98-1.11l7.46 4.62a1.3 1.3 0 0 1 0 2.22l-7.46 4.62c-.86.53-1.98-.09-1.98-1.11V6.85z" fill="currentColor" />
              <rect x="17.1" y="5.8" width="2" height="12.4" rx="1" fill="currentColor" />
            </svg>
          </button>
        </div>
      </aside>

      <div
        className={`bc-am-backdrop${modalOpen ? " is-open" : ""}`}
        role="dialog"
        aria-modal="true"
        aria-label="Studios Media Player"
        onClick={(e) => {
          if (e.target === e.currentTarget) closeModal();
        }}
      >
        <div className={`bc-am-card${isPlaying ? " is-playing" : ""}`}>
          <div
            className="bc-am-ambient"
            style={trackMeta.artwork ? { backgroundImage: `url("${trackMeta.artwork}")` } : undefined}
            aria-hidden="true"
          />
          <div className="bc-am-inner">
            <div className="bc-am-top">
              <span className="bc-am-badge">Studios</span>
              <button type="button" className="bc-am-close" aria-label="Close media player" onClick={closeModal}>
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round">
                  <line x1="6" y1="6" x2="18" y2="18" />
                  <line x1="18" y1="6" x2="6" y2="18" />
                </svg>
              </button>
            </div>

            <div className="bc-am-cover-wrap">
              {trackMeta.artwork && <img className="bc-am-cover" src={trackMeta.artwork} alt="Album cover" decoding="async" />}
            </div>

            <div className="bc-am-meta">
              <div className="bc-am-title">{trackMeta.title}</div>
              <div className="bc-am-artist">{trackMeta.artist}</div>
            </div>

            <div className="bc-am-scrub-wrap">
              <div
                className={`bc-am-scrub-hit${isDraggingScrub ? " is-dragging" : ""}`}
                role="slider"
                aria-label="Playback progress"
                onPointerDown={(e) => {
                  draggingRef.current = true;
                  setIsDraggingScrub(true);
                  e.currentTarget.setPointerCapture(e.pointerId);
                  applyScrubPointer(e.currentTarget, e.clientX, false);
                }}
                onPointerMove={(e) => {
                  if (!draggingRef.current) return;
                  applyScrubPointer(e.currentTarget, e.clientX, false);
                }}
                onPointerUp={(e) => {
                  if (!draggingRef.current) return;
                  draggingRef.current = false;
                  setIsDraggingScrub(false);
                  applyScrubPointer(e.currentTarget, e.clientX, true);
                }}
                onPointerCancel={(e) => {
                  if (!draggingRef.current) return;
                  draggingRef.current = false;
                  setIsDraggingScrub(false);
                  applyScrubPointer(e.currentTarget, e.clientX, true);
                }}
              >
                <div className="bc-am-scrub-track">
                  <div className="bc-am-scrub-fill" style={{ width: `${scrubPct}%` }}>
                    <span className="bc-am-scrub-thumb" aria-hidden="true" />
                  </div>
                </div>
              </div>
              <div className="bc-am-times">
                <span>{fmtSec(curTime)}</span>
                <span>-{fmtSec(Math.max(0, duration - curTime))}</span>
              </div>
            </div>

            <div className="bc-am-transport">
              <button
                type="button"
                className="bc-am-btn"
                aria-label="Rewind"
                onClick={() => {
                  if (audioRef.current) {
                    audioRef.current.currentTime = 0;
                    setCurTime(0);
                    setProgress(0, true);
                  }
                }}
              >
                <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                  <rect x="3.2" y="5" width="3" height="14" rx="1.4" />
                  <path d="M19.8 6.45c0-1.24-1.36-2-2.42-1.35l-9.12 5.55a1.58 1.58 0 0 0 0 2.7l9.12 5.55c1.06.65 2.42-.11 2.42-1.35V6.45z" />
                </svg>
              </button>

              <button type="button" className="bc-am-btn bc-am-btn-main" aria-label="Play or pause" onClick={() => handleTogglePlay()}>
                {isPlaying ? (
                  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <rect x="5.4" y="4.5" width="4.8" height="15" rx="2.2" />
                    <rect x="13.8" y="4.5" width="4.8" height="15" rx="2.2" />
                  </svg>
                ) : (
                  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <path d="M7.2 5.4c0-1.35 1.48-2.18 2.64-1.48l10.62 6.6c1.08.67 1.08 2.29 0 2.96l-10.62 6.6c-1.16.7-2.64-.13-2.64-1.48V5.4z" />
                  </svg>
                )}
              </button>

              <button type="button" className="bc-am-btn" aria-label="Next track" onClick={() => handleNext()}>
                <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                  <path d="M4.2 6.45c0-1.24 1.36-2 2.42-1.35l9.12 5.55a1.58 1.58 0 0 1 0 2.7l-9.12 5.55c-1.06.65-2.42-.11-2.42-1.35V6.45z" />
                  <rect x="17.8" y="5" width="3" height="14" rx="1.4" />
                </svg>
              </button>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}
