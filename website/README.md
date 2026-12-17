# STUDIOS — Official Website

Official monochrome editorial website and Poster Studio for **STUDIOS**, deployed on Vercel at **[https://fyrostudios.vercel.app](https://fyrostudios.vercel.app)** (`Root Directory: website`).

## Stack
- **Next.js 15** (App Router) + **TypeScript**
- **Tailwind CSS v4**
- **GSAP + ScrollTrigger** & **Lenis** smooth scroll
- **Motion** (`motion/react`)

## Routes
- `/` — Rewritten via `next.config.ts` (`beforeFiles`) to `/studios-canonical.html`
- `/poster` — Interactive web Poster Studio
- `/api/release` — Fetches the latest stable APK release from `Fadiba21/Studios`
- `/api/songs/search` — Track metadata search endpoint for Poster Studio
- `/api/cover-proxy` — CORS-safe artwork proxy for canvas rendering

## Local Development
```bash
npm install
npm run dev
```
