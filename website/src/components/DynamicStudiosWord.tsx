"use client";

import { useEffect, useState } from "react";
import { STUDIO_FONTS } from "@/data/studios";

interface DynamicStudiosWordProps {
  className?: string;
  intervalMs?: number;
}

export function DynamicStudiosWord({ className = "", intervalMs = 2500 }: DynamicStudiosWordProps) {
  const [fontIdx, setFontIdx] = useState(0);
  const [bursting, setBursting] = useState(false);

  useEffect(() => {
    const id = setInterval(() => {
      setBursting(true);
      setTimeout(() => {
        setFontIdx((prev) => (prev + 1) % STUDIO_FONTS.length);
      }, 110);
      setTimeout(() => setBursting(false), 400);
    }, intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);

  const spec = STUDIO_FONTS[fontIdx];

  return (
    <span className={`glitch-word-wrap ${bursting ? "is-graffiti-burst" : ""}`}>
      <svg className="nfs-graffiti-fx" viewBox="0 0 420 150" fill="none" aria-hidden="true">
        <path d="M22 46 L52 24 L42 54 L76 34" stroke="#ffffff" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" opacity="0.9" />
        <path d="M350 28 L382 14 L368 44 L402 32" stroke="#ffffff" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" opacity="0.85" />
        <path d="M34 118 Q128 142 220 124 T392 114" stroke="#ffffff" strokeWidth="2.4" strokeDasharray="12 8" strokeLinecap="round" opacity="0.72" />
        <path d="M188 12 L198 28 L216 14 L208 32" stroke="#ffffff" strokeWidth="2.6" strokeLinecap="round" opacity="0.82" />
        <circle cx="88" cy="22" r="3" fill="#ffffff" opacity="0.8" />
        <circle cx="332" cy="126" r="3.5" fill="#ffffff" opacity="0.8" />
        <line x1="14" y1="84" x2="54" y2="78" stroke="#ffffff" strokeWidth="2.2" strokeLinecap="round" opacity="0.75" />
        <line x1="364" y1="74" x2="408" y2="68" stroke="#ffffff" strokeWidth="2.2" strokeLinecap="round" opacity="0.75" />
      </svg>
      <span
        className={`dynamic-font-target ${className}`}
        data-text="STUDIOS"
        style={{
          fontFamily: spec.family,
          fontWeight: spec.weight,
          fontStyle: spec.style,
          letterSpacing: spec.ls,
        }}
      >
        STUDIOS
      </span>
    </span>
  );
}
