"use client";

import { useState, useRef, useEffect } from "react";
import { AnimatePresence, motion } from "motion/react";
import { SCREENSHOTS } from "@/data/studios";

export function ScreenshotShowcase() {
  const [selectedDotId, setSelectedDotId] = useState<number | null>(null);
  const [cfIndex, setCfIndex] = useState(0);
  const [dragPx, setDragPx] = useState(0);
  const [isDragging, setIsDragging] = useState(false);
  const [cfVisible, setCfVisible] = useState(true);
  const [lightboxIdx, setLightboxIdx] = useState<number | null>(null);
  const [vpWidth, setVpWidth] = useState(1200);
  const startXRef = useRef(0);
  const dragDeltaRef = useRef(0);
  const cfWrapRef = useRef<HTMLDivElement | null>(null);
  const islandBannerRef = useRef<HTMLDivElement | null>(null);
  const islandVideoRef = useRef<HTMLVideoElement | null>(null);
  const [islandMuted, setIslandMuted] = useState(false);
  const [islandAwaitingGesture, setIslandAwaitingGesture] = useState(false);
  const islandUserMutedRef = useRef(false);
  const islandInViewRef = useRef(false);

  useEffect(() => {
    const banner = islandBannerRef.current;
    const video = islandVideoRef.current;
    if (!banner || !video) return;

    const TARGET_VOLUME = 0.22;
    video.volume = TARGET_VOLUME;
    video.muted = false;

    const isBlocked = () =>
      document.hidden || document.body.classList.contains("poster-studio-open");

    const tryPlay = () => {
      if (!islandInViewRef.current || isBlocked()) return;
      video.volume = TARGET_VOLUME;
      video.muted = islandUserMutedRef.current;
      const p = video.play();
      if (p && typeof p.then === "function") {
        p.then(() => {
          setIslandAwaitingGesture(false);
          setIslandMuted(video.muted);
        }).catch(() => {
          video.muted = true;
          setIslandMuted(true);
          setIslandAwaitingGesture(!islandUserMutedRef.current);
          const fb = video.play();
          if (fb && typeof fb.catch === "function") fb.catch(() => {});
        });
      }
    };

    const pauseVideo = () => {
      if (!video.paused) video.pause();
    };

    const onGesture = () => {
      if (islandUserMutedRef.current || !video.muted) return;
      video.volume = TARGET_VOLUME;
      video.muted = false;
      setIslandMuted(false);
      setIslandAwaitingGesture(false);
      if (islandInViewRef.current && !isBlocked() && video.paused) {
        const p = video.play();
        if (p && typeof p.catch === "function") p.catch(() => {});
      }
    };

    window.addEventListener("pointerdown", onGesture, { passive: true });
    window.addEventListener("keydown", onGesture, { passive: true });

    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting && entry.intersectionRatio >= 0.3) {
            islandInViewRef.current = true;
            tryPlay();
          } else if (!entry.isIntersecting || entry.intersectionRatio < 0.12) {
            islandInViewRef.current = false;
            pauseVideo();
          }
        });
      },
      { threshold: [0, 0.12, 0.3, 0.6] }
    );
    io.observe(banner);

    const onVis = () => {
      if (document.hidden) pauseVideo();
      else if (islandInViewRef.current) tryPlay();
    };
    document.addEventListener("visibilitychange", onVis);

    const bodyObs = new MutationObserver(() => {
      if (document.body.classList.contains("poster-studio-open")) pauseVideo();
      else if (islandInViewRef.current && !document.hidden) tryPlay();
    });
    bodyObs.observe(document.body, { attributes: true, attributeFilter: ["class"] });

    return () => {
      io.disconnect();
      bodyObs.disconnect();
      window.removeEventListener("pointerdown", onGesture);
      window.removeEventListener("keydown", onGesture);
      document.removeEventListener("visibilitychange", onVis);
    };
  }, []);

  const toggleIslandAudio = () => {
    const video = islandVideoRef.current;
    if (!video) return;
    const nextMuted = islandAwaitingGesture ? false : !video.muted;
    islandUserMutedRef.current = nextMuted;
    video.muted = nextMuted;
    if (!nextMuted) video.volume = 0.22;
    setIslandMuted(nextMuted);
    setIslandAwaitingGesture(false);
    if (islandInViewRef.current && video.paused) {
      const p = video.play();
      if (p && typeof p.catch === "function") p.catch(() => {});
    }
  };

  useEffect(() => {
    const onResize = () => setVpWidth(window.innerWidth);
    onResize();
    window.addEventListener("resize", onResize);
    return () => window.removeEventListener("resize", onResize);
  }, []);

  // Hide carousel photos when scrolled away, reveal smoothly when back at its position
  useEffect(() => {
    const el = cfWrapRef.current;
    if (!el || typeof IntersectionObserver === "undefined") return;
    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => setCfVisible(entry.isIntersecting));
      },
      { rootMargin: "40px 0px 40px 0px", threshold: 0.05 }
    );
    io.observe(el);
    return () => io.disconnect();
  }, []);

  const indexShots = [0, 1, 2, 3, 4, 5, 8, 9, 11, 12].map((id) => SCREENSHOTS[id]);
  const filmstrip = [...SCREENSHOTS.slice(3), ...SCREENSHOTS.slice(3)];
  const safeIndex = ((cfIndex % SCREENSHOTS.length) + SCREENSHOTS.length) % SCREENSHOTS.length;
  const activeShot = SCREENSHOTS[safeIndex];
  const activeLightbox = lightboxIdx !== null ? SCREENSHOTS[(lightboxIdx + SCREENSHOTS.length) % SCREENSHOTS.length] : null;

  const stepCf = (dir: number) => {
    setCfIndex((cur) => (cur + dir + SCREENSHOTS.length) % SCREENSHOTS.length);
  };

  useEffect(() => {
    if (!cfVisible || lightboxIdx !== null) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "ArrowLeft") stepCf(-1);
      if (e.key === "ArrowRight") stepCf(1);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [cfVisible, lightboxIdx]);

  const computeSlot = (rel: number) => {
    const baseGap = vpWidth < 640 ? 124 : vpWidth < 1024 ? 172 : 206;
    const abs = Math.abs(rel);
    if (abs > 3) return { x: (rel > 0 ? 1 : -1) * baseGap * 3.4 + dragPx, scale: 0.48, opacity: 0, z: 1, visible: false };
    const sign = rel < 0 ? -1 : 1;
    const distMap = [0, baseGap * 0.96, baseGap * 1.78, baseGap * 2.48];
    const scaleMap = [1.0, 0.82, 0.68, 0.56];
    const opMap = [1.0, 0.66, 0.34, 0.14];
    const zMap = [10, 8, 6, 4];
    return { x: sign * distMap[abs] + dragPx, scale: scaleMap[abs], opacity: opMap[abs], z: zMap[abs], visible: true };
  };

  return (
    <section className="gallery-section" id="gallery" aria-label="Application Screenshots">
      <div className="gallery-header reveal-blur">
        <div>
          <span className="eyebrow"><span className="eyebrow-dot" />05 / Interface Review</span>
          <h2 className="gallery-heading">
            Every <span className="text-outline">SCREEN</span>,<br />
            <span className="serif-accent">curated in motion.</span>
          </h2>
        </div>
        <p className="reel-desc">
          Tap any dot &amp; title below to inspect inline, glide through the reel, or swipe all 13 screens directly in the center-highlight carousel.
        </p>
      </div>

      {/* Layer 1: Inline-Split Interactive Line + Dot + Title Index */}
      <div className="dot-index-shell" id="dotIndexShell">
        <div className="dot-index-list" role="list">
          {indexShots.map((shot) => {
            const isAct = selectedDotId === shot.id;
            return (
              <div key={shot.id} className={`dot-index-item ${isAct ? "is-open" : ""}`} role="listitem">
                <button
                  type="button"
                  className={`dot-index-btn ${isAct ? "is-active" : ""}`}
                  onClick={() => setSelectedDotId((cur) => (cur === shot.id ? null : shot.id))}
                  aria-expanded={isAct}
                >
                  <span className="dot-node" aria-hidden="true" />
                  <span className="dot-line" aria-hidden="true" />
                  <span className="dot-num">{shot.num}</span>
                  <span className="dot-label">{shot.title}</span>
                  <span className="dot-state">{isAct ? "Close" : "Reveal"}</span>
                </button>
                <div className="dot-inline-drawer" aria-hidden={!isAct}>
                  <div className="dot-inline-drawer-clip">
                    <div className="dot-inline-card">
                      <div
                        className="phone-chassis dot-inline-phone"
                        role="button"
                        tabIndex={0}
                        onClick={() => setLightboxIdx(shot.id)}
                        onKeyDown={(e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); setLightboxIdx(shot.id); } }}
                      >
                        <div className="phone-screen"><img src={shot.src} alt={shot.title} loading="lazy" decoding="async" /></div>
                      </div>
                      <div className="dot-inline-meta">
                        <span className="dot-inline-kicker">SCREEN {shot.num}</span>
                        <h3 className="dot-inline-title">{shot.title}</h3>
                        <p className="dot-inline-desc">{shot.desc}</p>
                        <div className="dot-inline-actions">
                          <button type="button" className="dot-mini-btn" onClick={() => setLightboxIdx(shot.id)}>Zoom Full</button>
                          <button type="button" className="dot-mini-btn" onClick={() => setSelectedDotId(null)}>Close</button>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Layer 2: Lightweight GPU Auto-Gliding Filmstrip */}
      <div className="filmstrip-shell" id="filmstripShell">
        <div className="filmstrip-header">
          <span className="filmstrip-kicker"><span className="filmstrip-dot" />Auto-Gliding Reel · 10 More Views</span>
          <span className="filmstrip-hint">Hover to pause · Click any screen to zoom</span>
        </div>
        <div className="filmstrip-track">
          {filmstrip.map((shot, idx) => (
            <div key={`${shot.id}-${idx}`} className="strip-shot" onClick={() => setLightboxIdx(shot.id)} role="button" tabIndex={0}>
              <div className="phone-chassis"><div className="phone-screen"><img src={shot.src} alt={shot.title} loading="lazy" decoding="async" /></div></div>
              <span className="strip-shot-name">{shot.num} · {shot.title}</span>
            </div>
          ))}
        </div>
      </div>

      {/* Layer 3: All 13 Screenshots Directly Shown (Center-Highlight Carousel + Auto Scroll-Hide) */}
      <div ref={cfWrapRef} className={`vault-cf-wrap ${cfVisible ? "" : "is-scrolled-hidden"}`}>
        <div className="vault-cf-inner">
          <div
            className={`vault-cf-stage ${isDragging ? "is-dragging" : ""}`}
            onPointerDown={(e) => {
              if ((e.target as HTMLElement).closest(".vault-cf-arrow")) return;
              setIsDragging(true);
              startXRef.current = e.clientX;
              dragDeltaRef.current = 0;
              setDragPx(0);
              try { e.currentTarget.setPointerCapture(e.pointerId); } catch {}
            }}
            onPointerMove={(e) => {
              if (!isDragging) return;
              const dx = e.clientX - startXRef.current;
              dragDeltaRef.current = dx;
              setDragPx(dx * 0.65);
            }}
            onPointerUp={() => {
              if (!isDragging) return;
              setIsDragging(false);
              setDragPx(0);
              if (dragDeltaRef.current < -36) stepCf(1);
              else if (dragDeltaRef.current > 36) stepCf(-1);
              setTimeout(() => { dragDeltaRef.current = 0; }, 40);
            }}
            onPointerCancel={() => { setIsDragging(false); setDragPx(0); dragDeltaRef.current = 0; }}
          >
            <div className="vault-cf-fade-l" aria-hidden="true" />
            <div className="vault-cf-fade-r" aria-hidden="true" />

            <button type="button" className="vault-cf-arrow is-prev" aria-label="Previous screenshot" onClick={(e) => { e.stopPropagation(); stepCf(-1); }}>
              <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.25" strokeLinecap="round" strokeLinejoin="round"><polyline points="15 18 9 12 15 6" /></svg>
            </button>
            <button type="button" className="vault-cf-arrow is-next" aria-label="Next screenshot" onClick={(e) => { e.stopPropagation(); stepCf(1); }}>
              <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.25" strokeLinecap="round" strokeLinejoin="round"><polyline points="9 18 15 12 9 6" /></svg>
            </button>

            {SCREENSHOTS.map((shot, i) => {
              const n = SCREENSHOTS.length;
              let rel = i - safeIndex;
              if (rel > n / 2) rel -= n;
              if (rel < -n / 2) rel += n;
              const st = computeSlot(rel);
              return (
                <article
                  key={shot.id}
                  className={`vault-cf-slide ${rel === 0 ? "is-center" : ""}`}
                  style={{
                    zIndex: st.z,
                    opacity: st.opacity,
                    visibility: st.visible ? "visible" : "hidden",
                    pointerEvents: st.visible ? "auto" : "none",
                    transform: `translate3d(calc(-50% + ${Math.round(st.x)}px), -50%, 0) scale(${st.scale})`,
                  }}
                  onClick={() => {
                    if (Math.abs(dragDeltaRef.current) > 10) return;
                    if (rel === 0) setLightboxIdx(shot.id);
                    else setCfIndex(i);
                  }}
                >
                  <div className="phone-chassis">
                    <div className="phone-screen">
                      <img src={shot.src} alt={shot.title} loading="lazy" decoding="async" />
                    </div>
                  </div>
                </article>
              );
            })}
          </div>

          {activeShot && (
            <div className="vault-cf-meta">
              <div className="vault-cf-count">{String(safeIndex + 1).padStart(2, "0")} / {String(SCREENSHOTS.length).padStart(2, "0")} · SCREEN {activeShot.num}</div>
              <div className="vault-cf-title">{activeShot.title}</div>
              <div className="vault-cf-desc">{activeShot.desc}</div>
            </div>
          )}
        </div>
      </div>

      {/* Xiaomi Hyper Island Live Lyrics Video Showcase */}
      <div className="island-banner morph-reveal" ref={islandBannerRef}>
        <div>
          <span className="eyebrow">
            <span className="eyebrow-dot" />
            System HUD
          </span>
          <h3>Xiaomi Hyper Island live lyrics</h3>
          <p>
            Background lyrics stream directly into Xiaomi Hyper Island alongside macOS and iOS 26-inspired punch-hole Volume, Bluetooth, and Update notification pills.
          </p>
        </div>
        <div className="island-media-col">
          <div
            className="island-video-wrap"
            onClick={toggleIslandAudio}
            title="Click to toggle audio"
          >
            <video
              ref={islandVideoRef}
              className="island-video"
              src="/assets/hyper-island-lyrics.mp4"
              playsInline
              loop
              preload="metadata"
              aria-label="Xiaomi Hyper Island live lyrics video demo from STUDIOS"
            />
          </div>
          <div className="island-audio-row">
            <button
              type="button"
              className={`island-audio-btn ${!islandMuted ? "is-unmuted" : ""}`}
              onClick={toggleIslandAudio}
              aria-label="Toggle Hyper Island audio"
            >
              {islandMuted ? (
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" />
                  <line x1="22" y1="9" x2="16" y2="15" />
                  <line x1="16" y1="9" x2="22" y2="15" />
                </svg>
              ) : (
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" />
                  <path d="M15.54 8.46a5 5 0 0 1 0 7.07" />
                </svg>
              )}
              <span>
                {islandAwaitingGesture
                  ? "Tap for Audio · 22%"
                  : islandMuted
                  ? "Audio Muted"
                  : "Audio On · 22%"}
              </span>
            </button>
          </div>
        </div>
      </div>

      {/* Lightbox */}
      <AnimatePresence>
        {activeLightbox && (
          <motion.div className="lightbox is-open" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => setLightboxIdx(null)}>
            <div className="lightbox-stage" onClick={(e) => e.stopPropagation()}>
              <div className="phone-chassis"><div className="phone-screen"><img src={activeLightbox.src} alt={activeLightbox.title} /></div></div>
            </div>
            <div className="lightbox-text" onClick={(e) => e.stopPropagation()}>
              <div className="lightbox-caption">{activeLightbox.num} / {activeLightbox.title}</div>
              <div className="lightbox-desc">{activeLightbox.desc}</div>
            </div>
            <div className="lightbox-bar" onClick={(e) => e.stopPropagation()}>
              <button type="button" className="lightbox-btn" onClick={() => setLightboxIdx((i) => (i ?? 0) - 1)}>Prev</button>
              <button type="button" className="lightbox-btn" onClick={() => setLightboxIdx(null)}>Close</button>
              <button type="button" className="lightbox-btn" onClick={() => setLightboxIdx((i) => (i ?? 0) + 1)}>Next</button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </section>
  );
}
