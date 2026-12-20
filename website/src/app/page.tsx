"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import gsap from "gsap";
import { ScrollTrigger } from "gsap/ScrollTrigger";
import Lenis from "lenis";
import { IosHelloIntro } from "@/components/IosHelloIntro";
import { DynamicStudiosWord } from "@/components/DynamicStudiosWord";
import { ScreenshotShowcase } from "@/components/ScreenshotShowcase";
import { BitChordMiniPlayer } from "@/components/BitChordMiniPlayer";
import TimeLeaderboard from "@/components/TimeLeaderboard";
import { FALLBACK_RELEASES, SOCIAL_LINKS, type ReleaseInfo } from "@/data/studios";

gsap.registerPlugin(ScrollTrigger);
gsap.config({ force3D: true });

const HERO_PHRASES: [string, string][] = [
  ["sculpted", "in glass."],
  ["carved", "in silence."],
  ["tuned", "for purists."],
  ["woven", "in light."],
  ["built", "in rust."],
];

const PHRASE_FONTS_A = [
  { family: "'Bebas Neue', sans-serif", style: "normal" },
  { family: "'Anton', sans-serif", style: "normal" },
  { family: "'Rubik Glitch', system-ui", style: "normal" },
  { family: "'Oswald', sans-serif", style: "normal" },
  { family: "'Syne', sans-serif", style: "normal" },
  { family: "'Teko', sans-serif", style: "normal" },
  { family: "'Permanent Marker', cursive", style: "normal" },
];

const PHRASE_FONTS_B = [
  { family: "'Instrument Serif', Georgia, serif", style: "italic" },
  { family: "'Playfair Display', Georgia, serif", style: "italic" },
  { family: "'Bodoni Moda', Georgia, serif", style: "italic" },
  { family: "'Permanent Marker', cursive", style: "normal" },
  { family: "'Syne', sans-serif", style: "normal" },
  { family: "'Bebas Neue', sans-serif", style: "normal" },
  { family: "'JetBrains Mono', monospace", style: "normal" },
];

const MULTILINGUAL_LINES = [
  "La música es poesía que respira.",
  "Η μουσική είναι η φωνή της ψυχής.",
  "Музыка — это архитектура тишины.",
  "音乐是流动的诗意与光影。",
  "Nada adalah sastra yang tak pernah padam.",
  "Musik malt Gefühle in die Stille.",
];

export default function StudiosHomePage() {
  const router = useRouter();
  const [posterLeaving, setPosterLeaving] = useState(false);
  const [releases, setReleases] = useState<ReleaseInfo[]>(FALLBACK_RELEASES);
  const [selected, setSelected] = useState<ReleaseInfo>(FALLBACK_RELEASES[0]);
  const [cinemaMuted, setCinemaMuted] = useState(true);
  const [demoMuted, setDemoMuted] = useState(true);
  const [phraseIdx, setPhraseIdx] = useState(0);
  const [fontIdx, setFontIdx] = useState(0);
  const [swapping, setSwapping] = useState(false);
  const [fxClass, setFxClass] = useState("fx-glitch");
  const [navScrolled, setNavScrolled] = useState(false);
  const [ctaMorphed, setCtaMorphed] = useState(false);
  const [ctaUnmorphing, setCtaUnmorphing] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);

  const cinemaRef = useRef<HTMLVideoElement | null>(null);
  const demoRef = useRef<HTMLVideoElement | null>(null);
  const lenisRef = useRef<Lenis | null>(null);

  useEffect(() => {
    // Smart Viewport Culling + Preload (pauses off-screen sections & videos, preloads 420px ahead)
    const onVisChange = () => {
      document.body.classList.toggle('is-tab-hidden', document.hidden);
      if (document.hidden) {
        document.querySelectorAll('video').forEach((v) => { try { v.pause(); } catch {} });
      }
    };
    document.addEventListener('visibilitychange', onVisChange);
    let sectionCullIo: IntersectionObserver | null = null;
    if (typeof IntersectionObserver !== 'undefined') {
      const targets = document.querySelectorAll('section, footer');
      sectionCullIo = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          const el = entry.target;
          if (entry.isIntersecting) {
            el.classList.remove('is-offscreen-culled');
            el.querySelectorAll('video[preload="none"]').forEach((v) => { (v as HTMLVideoElement).preload = 'metadata'; });
          } else {
            el.classList.add('is-offscreen-culled');
            el.querySelectorAll('video').forEach((v) => {
              const vid = v as HTMLVideoElement;
              if (!vid.paused) { try { vid.pause(); } catch {} }
            });
          }
        });
      }, { rootMargin: '420px 0px 420px 0px', threshold: 0 });
      targets.forEach((t) => sectionCullIo?.observe(t));
    }

    fetch("/api/release")
      .then((r) => r.json())
      .then((data) => {
        if (data?.releases?.length) {
          setReleases(data.releases);
          setSelected(data.latest || data.releases[0]);
        }
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    let swaps = 0;
    const id = setInterval(() => {
      swaps += 1;
      setSwapping(true);
      setTimeout(() => {
        setFontIdx((f) => f + 1);
        if (swaps % 2 === 0) setPhraseIdx((p) => (p + 1) % HERO_PHRASES.length);
        setFxClass(["fx-glitch", "fx-morph", "fx-stamp"][swaps % 3]);
        setSwapping(false);
      }, 210);
    }, 2600);
    return () => clearInterval(id);
  }, []);

  useEffect(() => {
    const lenis = new Lenis({ duration: 1.15, smoothWheel: true, touchMultiplier: 1.5 });
    lenisRef.current = lenis;
    lenis.on("scroll", () => ScrollTrigger.update());
    const raf = (time: number) => lenis.raf(time * 1000);
    gsap.ticker.add(raf);
    gsap.ticker.lagSmoothing(0);

    const ctx = gsap.context(() => {
      gsap.to(".bg-grid-mesh", { y: -70, ease: "none", scrollTrigger: { trigger: document.body, start: "top top", end: "bottom bottom", scrub: 0.45 } });
      gsap.to(".bg-float-field", { y: -260, ease: "none", scrollTrigger: { trigger: document.body, start: "top top", end: "bottom bottom", scrub: 0.4 } });
      const isMob = window.innerWidth < 1024;
      [
        [".hero-kicker-row", isMob ? -22 : -38, isMob ? 0.42 : 0.25],
        [".hero-title", isMob ? -34 : -58, isMob ? 0.34 : 0.16],
        [".hero-tagline", isMob ? -42 : -74, isMob ? 0.3 : 0.14],
        [".hero-actions", isMob ? -48 : -88, isMob ? 0.28 : 0.12],
        [".hero-bottom-bar", isMob ? -54 : -100, isMob ? 0.25 : 0.1],
      ].forEach(([sel, yDist, endOp]) => {
        gsap.to(sel as string, {
          y: yDist as number,
          opacity: endOp as number,
          ease: "none",
          scrollTrigger: { trigger: ".hero", start: "top top", end: "bottom top", scrub: 0.4 },
        });
      });
      gsap.to(".hero-phone-main", {
        y: isMob ? -56 : -100,
        scale: isMob ? 1.04 : 1.06,
        rotateZ: isMob ? -1.2 : -2.2,
        ease: "none",
        scrollTrigger: { trigger: ".hero", start: "top top", end: "bottom top", scrub: 0.4 },
      });
      gsap.utils.toArray<HTMLElement>(".reveal-blur").forEach((el, idx) => {
        gsap.fromTo(
          el,
          { y: isMob ? 46 : 68, x: isMob ? (idx % 2 === 0 ? -14 : 14) : (idx % 2 === 0 ? -30 : 30), scale: isMob ? 0.95 : 0.94, opacity: 0 },
          { y: 0, x: 0, scale: 1, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: el, start: "top 95%", end: isMob ? "top 60%" : "top 48%", scrub: 0.42 } }
        );
      });
      gsap.utils.toArray<HTMLElement>(".dot-index-btn").forEach((row, i) => {
        gsap.fromTo(
          row,
          { x: isMob ? (i % 2 === 0 ? -18 : 18) : (i % 2 === 0 ? -42 : 42), y: isMob ? 28 : 26, opacity: 0 },
          { x: 0, y: 0, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: row, start: "top 96%", end: isMob ? "top 64%" : "top 52%", scrub: 0.4 } }
        );
      });
      gsap.fromTo(
        ".dot-preview-stage",
        { y: isMob ? 44 : 62, scale: isMob ? 0.94 : 0.92, opacity: 0.14 },
        { y: 0, scale: 1, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: ".dot-preview-stage", start: "top 95%", end: isMob ? "top 60%" : "top 48%", scrub: 0.42 } }
      );
      gsap.fromTo(
        ".filmstrip-shell",
        { y: isMob ? 44 : 60, scale: isMob ? 0.94 : 0.93, opacity: 0.15 },
        { y: 0, scale: 1, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: ".filmstrip-shell", start: "top 95%", end: isMob ? "top 60%" : "top 48%", scrub: 0.42 } }
      );
      gsap.fromTo(
        ".cinema-frame",
        { y: isMob ? 48 : 72, scale: isMob ? 0.93 : 0.9, opacity: 0.14 },
        { y: 0, scale: 1, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: "#cinema", start: "top 95%", end: isMob ? "top 58%" : "top 46%", scrub: 0.42 } }
      );
      gsap.fromTo(
        ".reel-phone-wrap",
        { scale: isMob ? 0.9 : 0.84, y: isMob ? 50 : 78, rotateZ: isMob ? 1.5 : 2.5, opacity: 0.14 },
        { scale: isMob ? 1 : 1.02, y: 0, rotateZ: 0, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: "#walkthrough", start: "top 95%", end: isMob ? "top 58%" : "top 46%", scrub: 0.42 } }
      );
      gsap.fromTo(
        ".download-card",
        { y: isMob ? 46 : 68, scale: isMob ? 0.94 : 0.92, opacity: 0.14 },
        { y: 0, scale: 1, opacity: 1, ease: "power2.out", scrollTrigger: { trigger: "#download", start: "top 95%", end: isMob ? "top 66%" : "top 54%", scrub: 0.42 } }
      );
    });

    return () => {
      ctx.revert();
      gsap.ticker.remove(raf);
      lenis.destroy();
    };
  }, []);

  useEffect(() => {
    let morphed = false;
    let unmorphTimer: ReturnType<typeof setTimeout> | null = null;
    let rafPending = false;

    const updateNav = () => {
      rafPending = false;
      const y = window.scrollY || window.pageYOffset || 0;
      setNavScrolled(y > 36);
      const shouldMorph = morphed ? y > 300 : y > 380;
      if (shouldMorph !== morphed) {
        morphed = shouldMorph;
        if (unmorphTimer) {
          clearTimeout(unmorphTimer);
          unmorphTimer = null;
        }
        if (shouldMorph) {
          setCtaUnmorphing(false);
          setCtaMorphed(true);
        } else {
          setCtaMorphed(false);
          setCtaUnmorphing(true);
          unmorphTimer = setTimeout(() => setCtaUnmorphing(false), 560);
        }
      }
    };

    const onScroll = () => {
      if (!rafPending) {
        rafPending = true;
        requestAnimationFrame(updateNav);
      }
    };

    window.addEventListener("scroll", onScroll, { passive: true });
    updateNav();
    return () => {
      window.removeEventListener("scroll", onScroll);
      if (unmorphTimer) clearTimeout(unmorphTimer);
    };
  }, []);

  const handleIntroComplete = useCallback(() => {
    if (lenisRef.current) lenisRef.current.scrollTo(0, { immediate: true });
    else window.scrollTo(0, 0);
  }, []);

  const openPosterPage = useCallback(() => {
    setPosterLeaving(true);
    setTimeout(() => router.push("/poster"), 320);
  }, [router]);

  const fontA = PHRASE_FONTS_A[fontIdx % PHRASE_FONTS_A.length];
  const fontB = PHRASE_FONTS_B[fontIdx % PHRASE_FONTS_B.length];
  const [wordA, wordB] = HERO_PHRASES[phraseIdx];


  // Viewport Culling for videos & off-screen sections (preload ready, play ONLY when visible)
  useEffect(() => {
    const vids = [cinemaRef.current, demoRef.current].filter((v): v is HTMLVideoElement => Boolean(v));
    vids.forEach((v) => { v.pause(); });

    const videoObs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          const v = entry.target as HTMLVideoElement;
          if (entry.isIntersecting && !document.hidden) {
            if (v.paused) v.play().catch(() => {});
          } else {
            if (!v.paused) v.pause();
          }
        });
      },
      { rootMargin: "60px 0px", threshold: 0.15 }
    );
    vids.forEach((v) => videoObs.observe(v));

    const cullEls = Array.from(document.querySelectorAll("#filmstripShell, #gallery, #cinema, #walkthrough, #download"));
    const secObs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          entry.target.classList.toggle("is-offscreen", !entry.isIntersecting);
        });
      },
      { rootMargin: "160px 0px", threshold: 0.01 }
    );
    cullEls.forEach((el) => secObs.observe(el));

    const onVis = () => {
      document.body.classList.toggle("is-tab-hidden", document.hidden);
      vids.forEach((v) => {
        if (document.hidden) v.pause();
        else {
          const r = v.getBoundingClientRect();
          if (r.bottom > 0 && r.top < window.innerHeight) v.play().catch(() => {});
        }
      });
    };
    document.addEventListener("visibilitychange", onVis);
    return () => {
      videoObs.disconnect();
      secObs.disconnect();
      document.removeEventListener("visibilitychange", onVis);
    };
  }, []);

  return (
    <>
            <IosHelloIntro onComplete={handleIntroComplete} />

      {/* 1 Right-Edge Vertical Multilingual Marquee + Drifting Micro-Elements */}
      <div className="kinetic-bg" id="kineticBg" aria-hidden="true">
        <div className="bg-grid-mesh" aria-hidden="true" />
        <div className="bg-float-field">
          <svg className="bg-float-el f1" width="14" height="14" viewBox="0 0 16 16" fill="none"><rect x="2" y="2" width="12" height="12" rx="2" stroke="currentColor" strokeWidth="1.4" /></svg>
          <svg className="bg-float-el f2" width="14" height="14" viewBox="0 0 16 16" fill="currentColor"><rect x="3" y="2" width="3.2" height="12" rx="1" /><rect x="9.8" y="2" width="3.2" height="12" rx="1" /></svg>
          <svg className="bg-float-el f3" width="16" height="16" viewBox="0 0 16 16" fill="currentColor"><polygon points="2,3 10,8 2,13" /><rect x="11.5" y="3" width="2.2" height="10" rx="0.8" /></svg>
          <svg className="bg-float-el f4" width="12" height="12" viewBox="0 0 16 16" fill="none"><circle cx="8" cy="8" r="5.5" stroke="currentColor" strokeWidth="1.4" /></svg>
          <svg className="bg-float-el f5" width="13" height="13" viewBox="0 0 16 16" fill="none"><polygon points="4,2.5 13,8 4,13.5" stroke="currentColor" strokeWidth="1.4" strokeLinejoin="round" /></svg>
          <svg className="bg-float-el f6" width="13" height="13" viewBox="0 0 16 16" fill="none"><line x1="8" y1="2" x2="8" y2="14" stroke="currentColor" strokeWidth="1.4" /><line x1="2" y1="8" x2="14" y2="8" stroke="currentColor" strokeWidth="1.4" /></svg>
          <svg className="bg-float-el f7" width="13" height="13" viewBox="0 0 16 16" fill="none"><polygon points="8,1.5 14.5,8 8,14.5 1.5,8" stroke="currentColor" strokeWidth="1.3" /></svg>
          <svg className="bg-float-el f8" width="15" height="15" viewBox="0 0 16 16" fill="currentColor"><rect x="2.2" y="3" width="2.2" height="10" rx="0.8" /><polygon points="14,3 6,8 14,13" /></svg>
          <svg className="bg-float-el f9" width="16" height="16" viewBox="0 0 16 16" fill="currentColor"><rect x="2" y="7" width="2.2" height="7" rx="1" /><rect x="6.8" y="3" width="2.2" height="11" rx="1" /><rect x="11.6" y="5.5" width="2.2" height="8.5" rx="1" /></svg>
          <svg className="bg-float-el f10" width="15" height="15" viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.35"><path d="M6 12V3.5L13 2V10.5" /><circle cx="4.5" cy="12" r="1.8" /><circle cx="11.5" cy="10.5" r="1.8" /></svg>
          <svg className="bg-float-el f11" width="13" height="13" viewBox="0 0 16 16" fill="none"><polygon points="8,13.5 2,3 14,3" stroke="currentColor" strokeWidth="1.3" /></svg>
          <svg className="bg-float-el f12" width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.35" strokeLinecap="round"><path d="M2 8h2l2-4 3 8 2-4h3" /></svg>
          <svg className="bg-float-el f13" width="14" height="14" viewBox="0 0 16 16" fill="none"><circle cx="8" cy="8" r="6" stroke="currentColor" strokeWidth="1.2" /><circle cx="8" cy="8" r="2" fill="currentColor" /></svg>
        </div>
        
      </div>

      <div className={`poster-transition-curtain${posterLeaving ? " is-active" : ""}`} aria-hidden="true" />

      {/* Top Navigation (Black-to-Transparent Fade + Smooth Get APK -> 3-Line Outline Morph) */}
      <header
        className={`site-nav${navScrolled ? " is-scrolled" : ""}${ctaMorphed ? " is-cta-morphed" : ""}${ctaUnmorphing ? " is-cta-unmorphing" : ""}`}
      >
        <div className="nav-inner">
          <a href="#top" className="nav-brand" aria-label="STUDIOS Home">
            <img src="/assets/user_logo.png" alt="STUDIOS logo" className="nav-brand-icon" />
          </a>
          <nav className="nav-links">
            <a href="#gallery">Screenshots</a>
            <a href="#cinema">Showreel</a>
            <a href="#walkthrough">Live APK</a>
            <a href="#leaderboard">Leaderboard</a>
            <a href="#download">Download</a>
          </nav>
          <div className="nav-actions">
            <a href={SOCIAL_LINKS.instagram} target="_blank" rel="noopener noreferrer" className="social-mini" aria-label="Instagram">IG</a>
            <a href={SOCIAL_LINKS.telegram} target="_blank" rel="noopener noreferrer" className="social-mini" aria-label="Telegram">TG</a>
            <div className="nav-morph-cluster">
              <button
                type="button"
                className="nav-cta"
                onClick={() => {
                  setPosterLeaving(true);
                  setTimeout(() => router.push("/poster"), 320);
                }}
              >
                <span>Try Poster</span>
              </button>
              <button
                type="button"
                className="nav-menu-btn"
                aria-label="Toggle navigation menu"
                aria-expanded={menuOpen}
                onClick={() => setMenuOpen((o) => !o)}
              >
                <span className="nav-menu-morph-ring" aria-hidden="true" />
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                  <line x1="4" y1="6.5" x2="20" y2="6.5" />
                  <line x1="4" y1="12" x2="20" y2="12" />
                  <line x1="4" y1="17.5" x2="20" y2="17.5" />
                </svg>
              </button>
            </div>
          </div>
        </div>
      </header>

      <BitChordMiniPlayer />

      {/* Navigation Drawer */}
      <div className={`mobile-drawer${menuOpen ? " is-open" : ""}`} aria-hidden={!menuOpen}>
        <div className="drawer-close-layer">
          <button
            type="button"
            className="drawer-close-btn"
            aria-label="Close navigation menu"
            onClick={() => setMenuOpen(false)}
          >
            CLOSE
          </button>
        </div>
        <a href="#cinema" className="drawer-link" onClick={() => setMenuOpen(false)}>
          <span className="drawer-num-box">01</span>
          <span className="drawer-link-text">SHOWREEL</span>
        </a>
        <a href="#walkthrough" className="drawer-link" onClick={() => setMenuOpen(false)}>
          <span className="drawer-num-box">02</span>
          <span className="drawer-link-text">LIVE APK</span>
        </a>
        <a href="#gallery" className="drawer-link" onClick={() => setMenuOpen(false)}>
          <span className="drawer-num-box">03</span>
          <span className="drawer-link-text">SCREENSHOTS</span>
        </a>
        <a href="#download" className="drawer-link" onClick={() => setMenuOpen(false)}>
          <span className="drawer-num-box">04</span>
          <span className="drawer-link-text">DOWNLOAD</span>
        </a>
        <div className="drawer-footer-bar" style={{ marginTop: 24 }}>
          <button
            type="button"
            className="drawer-cta"
            style={{ margin: 0, border: "none", cursor: "pointer" }}
            onClick={() => {
              setMenuOpen(false);
              openPosterPage();
            }}
          >
            Make Poster
          </button>
        </div>
      </div>

      <main id="top">
        {/* Hero */}
        <section className="hero">
          <div className="hero-grid">
            <div className="hero-copy">
              <div className="hero-kicker-row">
                <div className="hero-brand-slot">
                  <DynamicStudiosWord className="hero-dynamic-studios" intervalMs={5000} />
                </div>
                <span className="hero-kicker-dash" aria-hidden="true" />
                <span className="hero-kicker-credit">Made with <strong>@Fadiba</strong></span>
              </div>
              <h1 className="hero-title">
                <span className="line-mask"><span className="line-inner"><span className="text-shimmer">Pure sound,</span></span></span>
                <span className="line-mask hero-phrase-line">
                  <span className="line-inner hero-phrase-inner">
                    <span className={`text-outline phrase-part ${swapping ? "is-swapping" : fxClass}`} style={{ fontFamily: fontA.family, fontStyle: fontA.style }}>{wordA}</span>
                    <span className={`serif-accent phrase-part ${swapping ? "is-swapping" : fxClass}`} style={{ fontFamily: fontB.family, fontStyle: fontB.style }}>{wordB}</span>
                  </span>
                </span>
              </h1>
              <p className="hero-tagline">
                An audiophile, Liquid Glass Android music client powered by Media3, a 24-unit native Rust DSP core, real-time chords, and synchronized Listen Together rooms.
              </p>
              <div className="hero-actions">
                <a href="#download" onClick={(e) => { e.preventDefault(); lenisRef.current?.scrollTo("#download", { duration: 1.2 }); }} className="btn-primary"><svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" /><polyline points="7 10 12 15 17 10" /><line x1="12" y1="15" x2="12" y2="3" /></svg><span>Get Started</span></a>
                <div className="hero-github-col">
                  <a href={SOCIAL_LINKS.github} target="_blank" rel="noopener noreferrer" className="btn-secondary">GitHub</a>
                  
                </div>
              </div>
              <div className="hero-bottom-bar">
                <div className="hero-social-row">
                  <a href={SOCIAL_LINKS.instagram} target="_blank" rel="noopener noreferrer" className="hero-social-pill">@f2iba_21</a>
                  <a href={SOCIAL_LINKS.telegram} target="_blank" rel="noopener noreferrer" className="hero-social-pill">@FeyiShi</a>
                </div>
              </div>
            </div>
            <div className="hero-stage">
              <div className="hero-phone-main">
                <div className="phone-chassis"><div className="phone-screen"><img src="/assets/ss_now_playing.jpg" alt="STUDIOS Now Playing" /></div></div>
              </div>
            </div>
          </div>
        </section>

        {/* Monthly Time Leaderboard right below Get Started (Hero) */}
        <TimeLeaderboard />

        {/* Interface Review right below Leaderboard */}
        <ScreenshotShowcase />

        {/* Curated Showreel */}
        <section className="cinema-section" id="cinema">
          <div className="cinema-header reveal-blur">
            <div>
              <span className="eyebrow"><span className="eyebrow-dot" />02 / Monochrome Film</span>
              <h2 className="cinema-heading">Sound, <span className="text-outline">IN PURE</span> <span className="serif-accent">motion.</span></h2>
            </div>
            <button
              type="button"
              className="btn-secondary"
              onClick={() => {
                if (cinemaRef.current) {
                  const next = !cinemaMuted;
                  cinemaRef.current.muted = next;
                  setCinemaMuted(next);
                }
              }}
            >
              {cinemaMuted ? "Sound: Off" : "Sound: On"}
            </button>
          </div>
          <div className="cinema-frame">
            <video ref={cinemaRef} muted={cinemaMuted} loop playsInline preload="auto" style={{ width: "100%", borderRadius: 24 }}>
              <source src="/assets/studios-film-cut.mp4" type="video/mp4" />
            </video>
          </div>
        </section>

        {/* Live APK Capture */}
        <section className="reel-section" id="walkthrough">
          <div className="reel-grid">
            <div className="reel-copy reveal-blur">
              <span className="eyebrow"><span className="eyebrow-dot" />03 / Live APK Capture</span>
              <h2 className="reel-heading">Recorded straight from <span className="serif-accent">STUDIOS.</span></h2>
              <p className="reel-desc">Real on-device screen recording showing Listen Together live rooms and Liquid Glass UI Sandbox HUD popups.</p>
              <button
                type="button"
                className="btn-secondary"
                onClick={() => {
                  if (demoRef.current) {
                    const next = !demoMuted;
                    demoRef.current.muted = next;
                    setDemoMuted(next);
                  }
                }}
              >
                {demoMuted ? "Sound: Off" : "Sound: On"}
              </button>
            </div>
            <div className="reel-phone-wrap">
              <div className="phone-chassis"><div className="phone-screen">
                <video ref={demoRef} muted={demoMuted} loop playsInline preload="auto" poster="/assets/ss_listen_together.jpg">
                  <source src="/assets/studios-live-demo.mp4" type="video/mp4" />
                </video>
              </div></div>
            </div>
          </div>
        </section>

        {/* Auto-Latest Download */}
        <section className="download-section" id="download">
          <div className="download-card reveal-blur">
            <span className="eyebrow"><span className="eyebrow-dot" />Auto-Synced GitHub Releases</span>
            <h2 className="download-heading">Download <span className="serif-accent">STUDIOS</span> {selected.tag}</h2>
            <p className="reel-desc">{selected.apkName} · {selected.apkSizeMB} · arm64-v8a</p>
            <div className="hero-actions" style={{ marginTop: 22 }}>
              <a href={selected.downloadUrl} className="btn-primary">Download Latest APK ({selected.tag})</a>
              <a href={SOCIAL_LINKS.github} target="_blank" rel="noopener noreferrer" className="btn-secondary">View Releases on GitHub</a>
            </div>
            <div style={{ display: "flex", gap: 8, marginTop: 18, flexWrap: "wrap" }}>
              {releases.map((r) => (
                <button key={r.tag} type="button" className={`version-tab ${r.tag === selected.tag ? "is-active" : ""}`} onClick={() => setSelected(r)}>
                  {r.tag}
                </button>
              ))}
            </div>
          </div>

          <div className="download-card reveal-blur" style={{ marginTop: 28 }}>
            <span className="eyebrow"><span className="eyebrow-dot" />Desktop Edition · Coming Soon</span>
            <h2 className="download-heading">Download <span className="serif-accent">STUDIOS</span> for Windows</h2>
            <p className="reel-desc">Windows 10 / 11 · x64 &amp; ARM64 · Native Rust DSP Audio Engine</p>
            <div className="hero-actions" style={{ marginTop: 22 }}>
              <button type="button" className="btn-coming-soon" disabled aria-disabled="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                  <path d="M3 5.5L10.8 4.4V11.5H3V5.5ZM11.9 4.2L21 3V11.5H11.9V4.2ZM3 12.6H10.8V19.6L3 18.5V12.6ZM11.9 12.6H21V21L11.9 19.8V12.6Z" />
                </svg>
                <span>Coming Soon</span>
              </button>
              <a href={SOCIAL_LINKS.github} target="_blank" rel="noopener noreferrer" className="btn-secondary">Follow on GitHub</a>
            </div>
          </div>
        </section>
      </main>
    </>
  );
}
