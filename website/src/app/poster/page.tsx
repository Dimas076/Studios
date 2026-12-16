"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import Script from "next/script";

declare global {
  interface Window {
    initStudiosPosterStudio?: (opts: any) => any;
  }
}

export default function PosterStudioPage() {
  const router = useRouter();

  const tryMount = () => {
    if (typeof window === "undefined") return;
    const root = document.getElementById("posterStudioPage");
    if (!root || root.dataset.mounted === "1") return;
    if (typeof window.initStudiosPosterStudio === "function") {
      root.dataset.mounted = "1";
      window.initStudiosPosterStudio({
        isStandalonePage: true,
        apiSearchUrl: "/api/songs/search",
        coverProxyUrl: "/api/cover-proxy",
        onExit: () => router.push("/"),
      });
    }
  };

  useEffect(() => {
    const timer = setInterval(tryMount, 80);
    return () => clearInterval(timer);
  }, []);

  return (
    <>
      <Script src="/poster/poster-engine.js" strategy="afterInteractive" onLoad={tryMount} />
      <Script src="/poster/poster-studio-web.js" strategy="afterInteractive" onLoad={tryMount} />
      <div className="poster-transition-curtain" id="posterTransitionCurtain" aria-hidden="true" />
      <section className="poster-page-root is-mounted" id="posterStudioPage" aria-label="STUDIOS Make Poster Studio" />
    </>
  );
}
