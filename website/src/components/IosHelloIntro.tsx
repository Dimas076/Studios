"use client";

import { useEffect, useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { DynamicStudiosWord } from "./DynamicStudiosWord";

interface IosHelloIntroProps {
  onComplete: () => void;
}

const NFS_BOLTS = [
  { d: "M138 92 L96 64 L112 84 L62 66", dx: -64, dy: -42, rot: -22, delay: 0, sw: 3.2 },
  { d: "M182 92 L226 62 L210 84 L262 68", dx: 68, dy: -38, rot: 24, delay: 0, sw: 3.2 },
  { d: "M138 118 L92 146 L112 128 L66 156", dx: -62, dy: 46, rot: -20, delay: 0.02, sw: 3 },
  { d: "M182 118 L228 148 L208 128 L256 154", dx: 64, dy: 44, rot: 22, delay: 0.02, sw: 3 },
] as const;

const NFS_SHARDS = [
  { type: "polygon", points: "124,100 94,88 102,108", dx: -78, dy: -10, rot: -44, delay: 0 },
  { type: "polygon", points: "196,104 226,92 218,116", dx: 80, dy: 8, rot: 42, delay: 0 },
  { type: "polygon", points: "154,74 162,38 172,68", dx: -10, dy: -68, rot: -18, delay: 0.01 },
  { type: "polygon", points: "164,136 156,172 146,142", dx: 12, dy: 68, rot: 20, delay: 0.01 },
  { type: "path", d: "M116 74 Q160 22 214 58", dx: -24, dy: -28, rot: -32, delay: 0.03, sw: 4.5, dash: "48 14" },
  { type: "path", d: "M204 136 Q160 188 106 152", dx: 24, dy: 28, rot: 30, delay: 0.03, sw: 4.5, dash: "44 12" },
  { type: "path", d: "M108 62 L113 50 L118 62 L130 67 L118 72 L113 84 L108 72 L96 67 Z", dx: -84, dy: -48, rot: -55, delay: 0.04, sw: 2.4 },
  { type: "path", d: "M204 54 L218 68 M218 54 L204 68", dx: 72, dy: -60, rot: 38, delay: 0.05, sw: 3.2 },
  { type: "path", d: "M102 142 L116 156 M116 142 L102 156", dx: -74, dy: 58, rot: -38, delay: 0.05, sw: 3.2 },
  { type: "path", d: "M98 98 L88 106 L98 114 M86 98 L76 106 L86 114", dx: -94, dy: 12, rot: -10, delay: 0.03, sw: 2.6 },
  { type: "path", d: "M222 96 L232 104 L222 112 M234 96 L244 104 L234 112", dx: 94, dy: -12, rot: 10, delay: 0.03, sw: 2.6 },
  { type: "circle", cx: 126, cy: 68, r: 4, dx: -52, dy: -62, rot: 0, delay: 0.02 },
  { type: "circle", cx: 194, cy: 142, r: 4.2, dx: 54, dy: 60, rot: 0, delay: 0.02 },
] as const;

export function IosHelloIntro({ onComplete }: IosHelloIntroProps) {
  const [visible, setVisible] = useState(true);
  const [phase, setPhase] = useState<"loading" | "hello" | "brand">("loading");
  const [fusionStep, setFusionStep] = useState<"split" | "pull" | "collide" | "merged">("split");

  useEffect(() => {
    let cancelled = false;
    const timers: ReturnType<typeof setTimeout>[] = [];

    const ready = Promise.all([
      new Promise<void>((resolve) => {
        if (document.readyState === "complete") resolve();
        else window.addEventListener("load", () => resolve(), { once: true });
      }),
      document.fonts ? document.fonts.ready.catch(() => {}) : Promise.resolve(),
    ]);

    Promise.race([ready, new Promise<void>((r) => setTimeout(r, 1600))]).then(() => {
      if (cancelled) return;
      setPhase("hello");
      timers.push(setTimeout(() => { if (!cancelled) setPhase("brand"); }, 2350));
      timers.push(setTimeout(() => { if (!cancelled) setFusionStep("pull"); }, 3150));
      timers.push(setTimeout(() => { if (!cancelled) setFusionStep("collide"); }, 3390));
      // Burst ONLY mounts after the 280ms collision travel completes at center!
      timers.push(setTimeout(() => { if (!cancelled) setFusionStep("merged"); }, 3670));
      timers.push(setTimeout(() => {
        if (!cancelled) {
          setVisible(false);
          onComplete();
        }
      }, 5450));
    });

    return () => {
      cancelled = true;
      timers.forEach(clearTimeout);
    };
  }, [onComplete]);

  return (
    <AnimatePresence>
      {visible && (
        <motion.div
          className="intro-curtain"
          initial={{ clipPath: "inset(0% 0% 0% 0% round 0px)", opacity: 1, scale: 1 }}
          exit={{
            clipPath: "inset(0% 0% 100% 0% round 0px 0px 44px 44px)",
            opacity: 0,
            scale: 1.04,
            transition: { duration: 1.0, ease: [0.87, 0, 0.13, 1] },
          }}
          aria-label="Welcome to STUDIOS"
        >
          <div className="intro-grid-mesh" aria-hidden="true" />
          <div className="intro-ambient-glow" aria-hidden="true" />

          <div className="intro-bg-kinetic" aria-hidden="true">
            <motion.div className="intro-bg-row" initial={{ x: "18%" }} animate={{ x: "-24%" }} transition={{ duration: 5.4, ease: [0.16, 1, 0.3, 1] }}>
              <span>STUDIOS</span><span>LIQUID GLASS</span><span>PURE SOUND</span><span>MONOCHROME</span><span>STUDIOS</span>
            </motion.div>
            <motion.div className="intro-bg-row is-outline" initial={{ x: "-22%" }} animate={{ x: "16%" }} transition={{ duration: 5.4, ease: [0.16, 1, 0.3, 1] }}>
              <span>AUDIOPHILE</span><span>RUST DSP</span><span>MEDIA3 FLOAT</span><span>HYPER ISLAND</span><span>AUDIOPHILE</span>
            </motion.div>
            <motion.div className="intro-bg-row" initial={{ x: "14%" }} animate={{ x: "-20%" }} transition={{ duration: 5.4, ease: [0.16, 1, 0.3, 1] }}>
              <span>LISTEN TOGETHER</span><span>LIVE CHORDS</span><span>SPATIAL 8D</span><span>BIT-PERFECT</span><span>LISTEN TOGETHER</span>
            </motion.div>
          </div>

          <svg className="intro-bg-vectors" viewBox="0 0 1200 700" preserveAspectRatio="xMidYMid slice" fill="none" aria-hidden="true">
            <g className="intro-vector-ring">
              <circle cx="600" cy="350" r="245" stroke="#ffffff" strokeWidth="0.8" strokeDasharray="6 12" opacity="0.55" />
              <circle cx="600" cy="350" r="320" stroke="#ffffff" strokeWidth="0.6" strokeDasharray="2 18" opacity="0.35" />
            </g>
            <line x1="60" y1="60" x2="96" y2="60" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="60" y1="60" x2="60" y2="96" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="1140" y1="60" x2="1104" y2="60" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="1140" y1="60" x2="1140" y2="96" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="60" y1="640" x2="96" y2="640" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="60" y1="640" x2="60" y2="604" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="1140" y1="640" x2="1104" y2="640" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <line x1="1140" y1="640" x2="1140" y2="604" stroke="#ffffff" strokeWidth="1.2" opacity="0.6" />
            <path d="M 140 595 Q 370 565, 600 595 T 1060 595" stroke="#ffffff" strokeWidth="0.9" opacity="0.35" />
          </svg>

          <div className="intro-stage">
            <AnimatePresence mode="wait">
              {phase !== "brand" ? (
                <motion.div
                  key="hello"
                  className="ios-hello-wrap"
                  initial={{ opacity: 0, scale: 0.96 }}
                  animate={{ opacity: 1, scale: 1, y: [0, -6, 0] }}
                  exit={{ opacity: 0, scale: 0.9, y: -18, transition: { duration: 0.38 } }}
                  transition={{ duration: 0.6 }}
                >
                  <svg className="ios-hello-svg" viewBox="0 0 560 190" aria-label="hello">
                    <motion.path
                      className="ios-hello-path"
                      d="M 38 134 C 60 116, 98 60, 102 30 C 104 14, 88 12, 82 30 C 72 58, 64 108, 60 144 C 65 112, 86 82, 106 82 C 122 82, 120 104, 114 126 C 110 140, 122 146, 138 134 C 160 118, 186 94, 188 80 C 189 68, 174 68, 162 82 C 148 100, 146 134, 168 140 C 192 146, 222 118, 244 80 C 264 46, 270 22, 258 18 C 246 14, 234 38, 226 78 C 218 116, 224 142, 248 140 C 272 138, 298 108, 318 74 C 338 42, 344 22, 332 18 C 320 14, 308 38, 300 78 C 292 116, 298 142, 324 140 C 346 138, 370 112, 388 90 C 402 74, 430 74, 440 94 C 450 114, 436 142, 410 142 C 384 142, 374 118, 386 96 C 396 74, 430 74, 448 96 C 460 110, 486 112, 512 94"
                      initial={{ pathLength: 0 }}
                      animate={{ pathLength: phase === "hello" ? 1 : 0.08 }}
                      transition={{ duration: 1.85, ease: [0.42, 0, 0.2, 1] }}
                    />
                    <motion.circle
                      cx="526"
                      cy="88"
                      r="6"
                      fill="#ffffff"
                      initial={{ opacity: 0, scale: 0 }}
                      animate={{ opacity: phase === "hello" ? 1 : 0, scale: phase === "hello" ? 1 : 0 }}
                      transition={{ delay: 1.55, duration: 0.24 }}
                    />
                  </svg>
                </motion.div>
              ) : (
                <motion.div
                  key="brand"
                  className="intro-brand-wrap"
                  style={{ opacity: 1, visibility: "visible" }}
                  initial={{ opacity: 0, scale: 1.04, y: 12 }}
                  animate={{ opacity: 1, scale: 1, y: 0 }}
                  transition={{ duration: 0.45, ease: [0.22, 1, 0.36, 1] }}
                >
                  <motion.div
                    className="intro-fusion-stage"
                    animate={fusionStep === "merged" ? { x: [-3, 3, 0], scale: [1.15, 0.96, 1] } : { x: 0, scale: 1 }}
                    transition={{ duration: 0.44, ease: [0.16, 1, 0.3, 1] }}
                  >
                    {/* Left: Pure White Spotify Logo */}
                    <motion.div
                      className="fusion-logo-piece is-left"
                      initial={{ x: -82, opacity: 0, scale: 0.84, rotate: -8 }}
                      animate={
                        fusionStep === "split"
                          ? { x: -64, opacity: 1, scale: 1, rotate: 0 }
                          : fusionStep === "pull"
                          ? { x: -74, opacity: 1, scale: 1, rotate: -7 }
                          : fusionStep === "collide"
                          ? { x: 0, opacity: 1, scaleX: 1.18, scaleY: 0.86, rotate: 5 }
                          : { x: 0, opacity: 0, scale: 0.72, filter: "blur(5px)" }
                      }
                      transition={
                        fusionStep === "collide"
                          ? { duration: 0.28, ease: [0.7, 0, 0.84, 0] }
                          : { duration: 0.34, ease: [0.22, 1, 0.36, 1] }
                      }
                    >
                      <svg viewBox="0 0 24 24" fill="#FFFFFF" aria-hidden="true">
                        <path d="M12 2C6.477 2 2 6.477 2 12s4.477 10 10 10 10-4.477 10-10S17.523 2 12 2zm4.586 14.424c-.18.294-.564.386-.857.207-2.347-1.434-5.302-1.758-8.782-.963-.335.076-.668-.133-.744-.468-.076-.335.133-.668.468-.744 3.809-.87 7.077-.495 9.708 1.112.293.179.386.563.207.856zm1.224-2.724c-.226.367-.706.483-1.073.257-2.687-1.651-6.783-2.13-9.963-1.165-.412.125-.848-.108-.973-.52-.125-.412.108-.848.52-.973 3.633-1.102 8.146-.568 11.232 1.328.367.226.483.706.257 1.073zm.105-2.835C14.692 8.951 9.376 8.775 6.3 9.708c-.494.15-1.016-.129-1.166-.623-.15-.494.129-1.016.623-1.166 3.531-1.071 9.402-.865 13.113 1.338.444.264.59.838.326 1.282-.264.444-.837.59-1.281.326z" />
                      </svg>
                    </motion.div>

                    {/* Right: Pure White Studios Vector Logo */}
                    <motion.div
                      className="fusion-logo-piece is-right"
                      initial={{ x: 82, opacity: 0, scale: 0.84, rotate: 8 }}
                      animate={
                        fusionStep === "split"
                          ? { x: 64, opacity: 1, scale: 1, rotate: 0 }
                          : fusionStep === "pull"
                          ? { x: 74, opacity: 1, scale: 1, rotate: 7 }
                          : fusionStep === "collide"
                          ? { x: 0, opacity: 1, scaleX: 1.18, scaleY: 0.86, rotate: -5 }
                          : { x: 0, opacity: 0, scale: 0.72, filter: "blur(5px)" }
                      }
                      transition={
                        fusionStep === "collide"
                          ? { duration: 0.28, ease: [0.7, 0, 0.84, 0] }
                          : { duration: 0.34, ease: [0.22, 1, 0.36, 1] }
                      }
                    >
                      <img src="/assets/studios_solo_logo.png" alt="" />
                    </motion.div>

                    {/* ONLY rendered on exact impact after both logos collide at center */}
                    {fusionStep === "merged" && (
                      <>
                        <motion.svg
                          className="fusion-comic-flash"
                          style={{ visibility: "visible" }}
                          viewBox="0 0 120 120"
                          fill="none"
                          initial={{ opacity: 0.98, scale: 0.22, rotate: -14 }}
                          animate={{ opacity: 0, scale: 1.48, rotate: 18 }}
                          transition={{ duration: 0.28, ease: "easeOut" }}
                          aria-hidden="true"
                        >
                          <polygon points="60,4 70,38 106,18 82,50 116,60 82,70 104,102 70,82 60,116 50,82 16,102 38,70 4,60 38,50 14,18 50,38" fill="#FFFFFF" stroke="#070709" strokeWidth="3.5" strokeLinejoin="round" />
                        </motion.svg>
                        <motion.div
                          className="fusion-shockwave"
                          style={{ visibility: "visible" }}
                          initial={{ opacity: 0.96, scale: 0.22 }}
                          animate={{ opacity: 0, scale: 2.05 }}
                          transition={{ duration: 0.56, ease: [0.16, 1, 0.3, 1] }}
                        />
                        <motion.svg
                          className="fusion-graffiti-burst"
                          style={{ visibility: "visible" }}
                          viewBox="0 0 320 210"
                          fill="none"
                          initial={{ opacity: 1, scale: 0.48 }}
                          animate={{ opacity: 0, scale: 1.42 }}
                          transition={{ duration: 0.68, ease: [0.16, 1, 0.3, 1] }}
                          aria-hidden="true"
                        >
                          {NFS_BOLTS.map((b, i) => (
                            <motion.g
                              key={`b-${i}`}
                              initial={{ x: 0, y: 0, rotate: 0, scale: 0.42, opacity: 1 }}
                              animate={{ x: b.dx, y: b.dy, rotate: b.rot, scale: 1.18, opacity: 0 }}
                              transition={{ delay: b.delay, duration: 0.62, ease: [0.16, 1, 0.3, 1] }}
                            >
                              <path d={b.d} stroke="#070709" strokeWidth={7.5} strokeLinecap="round" strokeLinejoin="round" />
                              <path d={b.d} stroke="#FFFFFF" strokeWidth={b.sw} strokeLinecap="round" strokeLinejoin="round" />
                            </motion.g>
                          ))}
                          {NFS_SHARDS.map((s, idx) =>
                            s.type === "polygon" ? (
                              <motion.polygon
                                key={idx}
                                points={s.points}
                                fill="#FFFFFF"
                                stroke="#070709"
                                strokeWidth={2.2}
                                initial={{ x: 0, y: 0, rotate: 0, scale: 0.42, opacity: 1 }}
                                animate={{ x: s.dx, y: s.dy, rotate: s.rot, scale: 1.18, opacity: 0 }}
                                transition={{ delay: s.delay, duration: 0.62, ease: [0.16, 1, 0.3, 1] }}
                              />
                            ) : s.type === "path" ? (
                              <motion.path
                                key={idx}
                                d={s.d}
                                stroke="#FFFFFF"
                                strokeWidth={s.sw}
                                strokeDasharray={"dash" in s ? s.dash : undefined}
                                strokeLinecap="round"
                                strokeLinejoin="round"
                                initial={{ x: 0, y: 0, rotate: 0, scale: 0.42, opacity: 1 }}
                                animate={{ x: s.dx, y: s.dy, rotate: s.rot, scale: 1.18, opacity: 0 }}
                                transition={{ delay: s.delay, duration: 0.62, ease: [0.16, 1, 0.3, 1] }}
                              />
                            ) : (
                              <motion.circle
                                key={idx}
                                cx={s.cx}
                                cy={s.cy}
                                r={s.r}
                                fill="#FFFFFF"
                                initial={{ x: 0, y: 0, scale: 0.42, opacity: 1 }}
                                animate={{ x: s.dx, y: s.dy, scale: 1.18, opacity: 0 }}
                                transition={{ delay: s.delay, duration: 0.62, ease: [0.16, 1, 0.3, 1] }}
                              />
                            )
                          )}
                        </motion.svg>
                      </>
                    )}

                    {/* Center Clean Pure-White Merged Fusion Emblem */}
                    <motion.img
                      src="/assets/user_logo.png"
                      alt="STUDIOS emblem"
                      className="intro-brand-logo"
                      initial={{ opacity: 0, scale: 0.66, filter: "blur(8px)" }}
                      animate={
                        fusionStep === "merged"
                          ? { opacity: 1, scale: [0.7, 1.08, 1], filter: "blur(0px)" }
                          : { opacity: 0, scale: 0.66, filter: "blur(8px)" }
                      }
                      transition={{ duration: 0.44, ease: [0.16, 1, 0.3, 1] }}
                    />
                  </motion.div>

                  <div className="intro-studios-slot">
                    <DynamicStudiosWord className="intro-studios-word" intervalMs={2500} />
                  </div>
                  <motion.div
                    className="intro-made-by"
                    initial={{ opacity: 0, y: 12, letterSpacing: "0.38em" }}
                    animate={{ opacity: 1, y: 0, letterSpacing: "0.26em" }}
                    transition={{ delay: 0.16, duration: 0.5 }}
                  >
                    Made with <strong>@Fadiba</strong>
                  </motion.div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
