/* =========================================================================
   STUDIOS POSTER ENGINE — 1:1 PORT OF com.auvalys.music.feature.poster
   Exact math from PosterModel.kt, PosterLayouts.kt, Backdrop.kt,
   CardPainter.kt, GlassBody.kt, Decorations.kt, Effects.kt, PosterScene.kt
   & poster_grade.rs — including Person Depth Cut-out, Person Shadow on Cards,
   Auto Segmentation (MediaPipe + Fallback), Enhance (Sharp/HD), & Motion Pose
   ========================================================================= */
(function (global) {
  'use strict';

  const CARD_W = 440;
  const CARD_H = 660;
  const MAX_SONGS = 5;
  const MAX_STICKERS = 30;
  const MAX_TEXTS = 6;
  const STICKER_BASE = 240;
  const TEXT_BASE = 104;

  const POSTER_SHAPES = {
    R9x16: { key: 'R9x16', w: 1080, h: 1920, ratio: '9:16', label: 'TikTok' },
    R16x9: { key: 'R16x9', w: 1920, h: 1080, ratio: '16:9', label: 'YouTube' },
    R4x5:  { key: 'R4x5',  w: 1080, h: 1350, ratio: '4:5',  label: 'Instagram' },
    R1x1:  { key: 'R1x1',  w: 1080, h: 1080, ratio: '1:1',  label: 'Square' },
    R3x4:  { key: 'R3x4',  w: 1080, h: 1440, ratio: '3:4',  label: 'Portrait' },
    R4x3:  { key: 'R4x3',  w: 1440, h: 1080, ratio: '4:3',  label: 'Screen' },
    R2x3:  { key: 'R2x3',  w: 1080, h: 1620, ratio: '2:3',  label: 'Pinterest' },
    R3x2:  { key: 'R3x2',  w: 1620, h: 1080, ratio: '3:2',  label: 'Photo' },
  };

  function shapeAspect(sh) { return sh.w / sh.h; }
  function shapeMarkBand(sh) { return sh.h === 1920 ? 260 : 190; }
  function shapeBandStart(sh) { return sh.key === 'R9x16' ? sh.h * 0.8 : (sh.h - 300); }

  const GLASS_PRESETS = {
    SMOKED: { label: 'Smoked glass', frost: 0.6,  opacity: 0.85, reflection: 0.5 },
    CLEAR:  { label: 'Clear glass',  frost: 0.35, opacity: 0.45, reflection: 0.7 },
    MILK:   { label: 'Milk glass',   frost: 0.8,  opacity: 0.7,  reflection: 0.4 },
    DARK:   { label: 'Dark',         frost: 0.1,  opacity: 0.97, reflection: 0.3 },
  };

  const LOOK_PRESETS = {
    CLEAN:    { label: 'Clean',    look: { grade: 'ORIGINAL', glow: 0.15, keyLight: 0.3,  streak: 0,    sparkle: 0.45, grain: 0,   rim: 0.5  } },
    CINEMA:   { label: 'Cinema',   look: { grade: 'WARM',     glow: 0.35, keyLight: 0.5,  streak: 0.35, sparkle: 0.7,  grain: 0,   rim: 0.6  } },
    OLD_FILM: { label: 'Old film', look: { grade: 'FILM',     glow: 0.25, keyLight: 0.35, streak: 0,    sparkle: 0.4,  grain: 0.5, rim: 0.35 } },
  };

  const LIGHT_COLORS = [
    { key: 'AUTO',       label: 'Auto',       hex: null },
    { key: 'WARM_WHITE', label: 'Warm white', hex: '#FFE9C9' },
    { key: 'GOLD',       label: 'Gold',       hex: '#FFC857' },
    { key: 'ORANGE',     label: 'Orange',     hex: '#FF9248' },
    { key: 'PINK',       label: 'Pink',       hex: '#FF7BA3' },
    { key: 'COOL_WHITE', label: 'Cool white', hex: '#DDE3F0' },
  ];

  function createDefaultDoc(songs) {
    const shape = 'R9x16';
    const arrangement = 'ORBIT';
    return {
      shape,
      songs: songs.slice(0, MAX_SONGS),
      cards: arrangeCards(arrangement, Math.min(songs.length, MAX_SONGS), POSTER_SHAPES[shape]),
      arrangement,
      glass: {
        perspective: 0.5,
        thickness: 0.4,
        frost: 0.6,
        opacity: 0.85,
        corners: 0.5,
        reflection: 0.5,
        depthOfField: 0.25,
        shadowStrength: 0.6,
        shadowBlur: 0.5,
        shadowDistance: 0.5,
        shadowDirection: 115,
        shadowTone: 'NEUTRAL',
        directionTouched: false,
      },
      background: 'ORIGINAL',
      vignette: 0.5,
      photo: {
        zoom: 1,
        panX: 0,
        panY: 0,
        rotation: 0,
        mirror: false,
        dim: 0.12,
        blur: 0,
        cardLight: 0.35,
        lightColor: 'AUTO',
        moves: true,
        enhance: 'OFF', // 'OFF' | 'SHARP' | 'HD'
      },
      look: {
        grade: 'ORIGINAL',
        glow: 0.15,
        keyLight: 0.3,
        streak: 0,
        sparkle: 0.45,
        grain: 0,
        rim: 0.5,
      },
      stickers: [],
      texts: [],
      format: 'PNG',
      jpegQuality: 92,
      watermarkEnabled: false,
      watermarkStyle: 'SPOTIFY',
      watermarkCustomText: '',
      motion: {
        output: 'VIDEO',      // 'VIDEO' | 'MOTION_PHOTO' | 'PICTURE'
        lengthSec: 10,        // 8 | 10 | 12 | 15
        sound: 'SONG',        // 'SONG' | 'NONE'
        songIndex: 0,
        songStartSec: 0,
        videoHeight: 1080,    // 720 | 1080 | 1440 (2K)
        fps: 30,              // 24 | 30
      },
    };
  }

  // ---- Color helpers ----
  function clamp(v, lo, hi) { return v < lo ? lo : v > hi ? hi : v; }

  function rgbToHsl(r, g, b) {
    r /= 255; g /= 255; b /= 255;
    const mx = Math.max(r, g, b), mn = Math.min(r, g, b);
    let h = 0, s = 0;
    const l = (mx + mn) / 2;
    if (mx !== mn) {
      const d = mx - mn;
      s = l > 0.5 ? d / (2 - mx - mn) : d / (mx + mn);
      if (mx === r) h = ((g - b) / d + (g < b ? 6 : 0)) * 60;
      else if (mx === g) h = ((b - r) / d + 2) * 60;
      else h = ((r - g) / d + 4) * 60;
    }
    return [h, s, l];
  }

  function hslToRgb(h, s, l) {
    h = ((h % 360) + 360) % 360;
    s = clamp(s, 0, 1);
    l = clamp(l, 0, 1);
    const c = (1 - Math.abs(2 * l - 1)) * s;
    const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
    const m = l - c / 2;
    let r = 0, g = 0, b = 0;
    if (h < 60) { r = c; g = x; }
    else if (h < 120) { r = x; g = c; }
    else if (h < 180) { g = c; b = x; }
    else if (h < 240) { g = x; b = c; }
    else if (h < 300) { r = x; b = c; }
    else { r = c; b = x; }
    return [Math.round((r + m) * 255), Math.round((g + m) * 255), Math.round((b + m) * 255)];
  }

  function rgbaStr(rgb, a) {
    return 'rgba(' + rgb[0] + ',' + rgb[1] + ',' + rgb[2] + ',' + clamp(a, 0, 1).toFixed(4) + ')';
  }

  function hexToRgb(hex) {
    const n = parseInt(hex.replace('#', ''), 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }

  function mixRgb(a, b, t) {
    return [
      Math.round(a[0] + (b[0] - a[0]) * t),
      Math.round(a[1] + (b[1] - a[1]) * t),
      Math.round(a[2] + (b[2] - a[2]) * t),
    ];
  }

  function luminance(rgb) {
    return (0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]) / 255;
  }

  // ---- Automatic Person Depth Cut-out (MediaPipe Selfie Segmentation + Fallback) ----
  let selfieSegPromise = null;

  function loadScriptOnce(src) {
    return new Promise((resolve, reject) => {
      const existing = document.querySelector('script[src="' + src + '"]');
      if (existing) {
        if (existing.dataset.loaded === '1') return resolve();
        existing.addEventListener('load', () => resolve());
        existing.addEventListener('error', reject);
        return;
      }
      const s = document.createElement('script');
      s.src = src;
      s.crossOrigin = 'anonymous';
      s.onload = () => { s.dataset.loaded = '1'; resolve(); };
      s.onerror = reject;
      document.head.appendChild(s);
    });
  }

  async function getMediaPipeSegmenter() {
    if (selfieSegPromise) return selfieSegPromise;
    selfieSegPromise = (async () => {
      const cdnBase = 'https://cdn.jsdelivr.net/npm/@mediapipe/selfie_segmentation';
      await loadScriptOnce(cdnBase + '/selfie_segmentation.js');
      if (typeof global.SelfieSegmentation !== 'function') throw new Error('SelfieSegmentation unavailable');
      const seg = new global.SelfieSegmentation({
        locateFile: (file) => cdnBase + '/' + file,
      });
      seg.setOptions({ modelSelection: 1 });
      await seg.initialize();
      return seg;
    })();
    return selfieSegPromise;
  }

  function buildPersonLayersFromMask(img, maskCanvasRaw) {
    const iw = img.naturalWidth || img.width;
    const ih = img.naturalHeight || img.height;
    // Cap working cutout resolution at 960px long side for crisp edges + fast browser speed
    const maxDim = 960;
    const k = Math.min(1, maxDim / Math.max(iw, ih));
    const w = Math.max(16, Math.round(iw * k));
    const h = Math.max(16, Math.round(ih * k));

    const personCv = document.createElement('canvas');
    personCv.width = w; personCv.height = h;
    const pctx = personCv.getContext('2d', { willReadFrequently: true });
    pctx.drawImage(img, 0, 0, w, h);

    const maskCv = document.createElement('canvas');
    maskCv.width = w; maskCv.height = h;
    const mctx = maskCv.getContext('2d', { willReadFrequently: true });
    if ('filter' in mctx) mctx.filter = 'blur(1.2px)';
    mctx.drawImage(maskCanvasRaw, 0, 0, w, h);
    if ('filter' in mctx) mctx.filter = 'none';

    const pData = pctx.getImageData(0, 0, w, h);
    const mData = mctx.getImageData(0, 0, w, h);
    const pd = pData.data, md = mData.data;

    let minX = w, minY = h, maxX = 0, maxY = 0, fgCount = 0;
    for (let i = 0; i < w * h; i++) {
      const idx = i * 4;
      // MediaPipe mask uses white/alpha for foreground person
      const raw = md[idx + 3] < 250 ? md[idx + 3] : md[idx];
      // Clean S-curve matte edge (reduces halo just like PhotoMatte.kt)
      let a = clamp((raw / 255 - 0.28) / 0.44, 0, 1);
      a = a * a * (3 - 2 * a);
      const aByte = Math.round(a * 255);
      pd[idx + 3] = aByte;
      // Mask canvas: pure black with matte alpha (used for person shadow & alpha lookup)
      md[idx] = 0; md[idx + 1] = 0; md[idx + 2] = 0; md[idx + 3] = aByte;
      if (aByte > 128) {
        fgCount++;
        const x = i % w, y = (i / w) | 0;
        if (x < minX) minX = x;
        if (x > maxX) maxX = x;
        if (y < minY) minY = y;
        if (y > maxY) maxY = y;
      }
    }

    const coverage = fgCount / (w * h);
    if (coverage < 0.02 || coverage > 0.98) {
      return null; // No clear person found
    }

    pctx.putImageData(pData, 0, 0);
    mctx.putImageData(mData, 0, 0);

    // Compact alpha lookup array (w/4 x h/4) for instant personAlphaAt()
    const lw = Math.max(8, Math.round(w / 4));
    const lh = Math.max(8, Math.round(h / 4));
    const lCv = document.createElement('canvas');
    lCv.width = lw; lCv.height = lh;
    const lCtx = lCv.getContext('2d', { willReadFrequently: true });
    lCtx.drawImage(maskCv, 0, 0, lw, lh);
    const lRaw = lCtx.getImageData(0, 0, lw, lh).data;
    const alphaLookup = new Uint8Array(lw * lh);
    for (let i = 0; i < lw * lh; i++) alphaLookup[i] = lRaw[i * 4 + 3];

    const personBox = {
      left: (minX / w) * iw,
      top: (minY / h) * ih,
      right: (maxX / w) * iw,
      bottom: (maxY / h) * ih,
    };

    return { personCanvas: personCv, maskCanvas: maskCv, alphaLookup, lw, lh, personBox };
  }

  // Pure-JS border-color + center-prior fallback matte (if CDN offline)
  function fallbackSubjectCutout(img) {
    const iw = img.naturalWidth || img.width;
    const ih = img.naturalHeight || img.height;
    const w = 160, h = Math.max(80, Math.round(160 * ih / Math.max(1, iw)));
    const cv = document.createElement('canvas');
    cv.width = w; cv.height = h;
    const ctx = cv.getContext('2d', { willReadFrequently: true });
    ctx.drawImage(img, 0, 0, w, h);
    const id = ctx.getImageData(0, 0, w, h);
    const d = id.data;

    // Sample border colors (top, left, right edges)
    const border = [];
    for (let x = 0; x < w; x += 4) {
      const idx = x * 4;
      border.push([d[idx], d[idx + 1], d[idx + 2]]);
    }
    for (let y = 0; y < h; y += 4) {
      const iL = y * w * 4, iR = (y * w + w - 1) * 4;
      border.push([d[iL], d[iL + 1], d[iL + 2]], [d[iR], d[iR + 1], d[iR + 2]]);
    }

    const maskCv = document.createElement('canvas');
    maskCv.width = w; maskCv.height = h;
    const mctx = maskCv.getContext('2d');
    const mid = mctx.createImageData(w, h);
    const md = mid.data;

    for (let y = 0; y < h; y++) {
      const ny = (y / h - 0.58) / 0.56;
      for (let x = 0; x < w; x++) {
        const nx = (x / w - 0.5) / 0.42;
        const idx = (y * w + x) * 4;
        const r = d[idx], g = d[idx + 1], b = d[idx + 2];
        let minDist = 999;
        for (let k = 0; k < border.length; k += 2) {
          const dr = r - border[k][0], dg = g - border[k][1], db = b - border[k][2];
          const dist = Math.sqrt(dr * dr + dg * dg + db * db);
          if (dist < minDist) minDist = dist;
        }
        const centerPrior = clamp(1 - (nx * nx + ny * ny) * 0.58, 0, 1);
        const colorScore = clamp((minDist - 22) / 52, 0, 1);
        const fg = clamp(colorScore * 0.72 + centerPrior * 0.45 - 0.18, 0, 1);
        const a = Math.round(fg * 255);
        md[idx] = a; md[idx + 1] = a; md[idx + 2] = a; md[idx + 3] = 255;
      }
    }
    mctx.putImageData(mid, 0, 0);
    return buildPersonLayersFromMask(img, maskCv);
  }

  async function detectPersonDepth(img, onProgress) {
    if (onProgress) onProgress(0.15);
    try {
      const seg = await getMediaPipeSegmenter();
      if (onProgress) onProgress(0.55);
      const maskCanvas = await new Promise((resolve, reject) => {
        const timer = setTimeout(() => reject(new Error('Segmentation timeout')), 9000);
        seg.onResults((results) => {
          clearTimeout(timer);
          resolve(results.segmentationMask);
        });
        seg.send({ image: img }).catch((err) => { clearTimeout(timer); reject(err); });
      });
      if (onProgress) onProgress(0.85);
      const built = buildPersonLayersFromMask(img, maskCanvas);
      if (onProgress) onProgress(1);
      if (built) return built;
    } catch (e) {
      // Offline / CDN blocked fallback
    }
    if (onProgress) onProgress(0.75);
    const fb = fallbackSubjectCutout(img);
    if (onProgress) onProgress(1);
    return fb;
  }

  // ---- CoverColors.of ----
  function extractCoverColors(coverImgs) {
    const fallback = [111, 156, 200];
    const main = [];
    const bins = new Float32Array(36);
    let total = 0;
    const sampleCv = document.createElement('canvas');
    sampleCv.width = 24; sampleCv.height = 24;
    const sctx = sampleCv.getContext('2d', { willReadFrequently: true });

    for (let i = 0; i < coverImgs.length; i++) {
      const img = coverImgs[i];
      if (!img) { main.push(fallback); continue; }
      try {
        sctx.clearRect(0, 0, 24, 24);
        sctx.drawImage(img, 0, 0, 24, 24);
        const data = sctx.getImageData(0, 0, 24, 24).data;
        let sumR = 0, sumG = 0, sumB = 0, cnt = 0;
        let bestVib = null, bestScore = -1;
        for (let p = 0; p < data.length; p += 4) {
          if (data[p + 3] < 128) continue;
          const r = data[p], g = data[p + 1], b = data[p + 2];
          sumR += r; sumG += g; sumB += b; cnt++;
          const [h, s, l] = rgbToHsl(r, g, b);
          total += 1;
          if (s >= 0.15 && l >= 0.08 && l <= 0.92) {
            bins[clamp(Math.floor(h / 10), 0, 35)] += s;
            const score = s * (1 - Math.abs(l - 0.5) * 1.4);
            if (score > bestScore && s > 0.25) { bestScore = score; bestVib = [r, g, b]; }
          }
        }
        main.push(bestVib || (cnt ? [Math.round(sumR / cnt), Math.round(sumG / cnt), Math.round(sumB / cnt)] : fallback));
      } catch (e) { main.push(fallback); }
    }
    let best = 0;
    for (let i = 1; i < 36; i++) if (bins[i] > bins[best]) best = i;
    const weight = total > 0 ? bins[best] / total : 0;
    const sharedHue = weight < 0.04 ? null : best * 10 + 5;
    return { main, sharedHue, hueWeight: clamp(weight * 4, 0, 1) };
  }

  // ---- SongFacts.of ----
  function songFactsOf(song) {
    let h = 2166136261;
    const idStr = String(song.id || song.title || '');
    for (let i = 0; i < idStr.length; i++) h = Math.imul(h ^ idStr.charCodeAt(i), 16777619) >>> 0;
    const r1 = ((h >>> 0) & 0xFFFF) / 65535;
    const h2 = Math.imul(h ^ 0x9e3779b9, 2246822519) >>> 0;
    const r2 = ((h2 >>> 0) & 0xFFFF) / 65535;
    const h3 = Math.imul(h2 ^ 0x85ebca6b, 3266489917) >>> 0;
    const r3 = ((h3 >>> 0) & 0xFFFF) / 65535;
    const dur = (song.durationSec && song.durationSec >= 20 && song.durationSec <= 3600)
      ? Math.round(song.durationSec) : (160 + Math.floor(r3 * 90));
    return { progress: 0.2 + 0.5 * r1, volume: 0.42 + 0.4 * r2, durationSec: dur };
  }

  // ---- PosterLayouts (exact PosterLayouts.kt) ----
  const GAP = 30;
  const MARGIN = 56;
  function makeCard(x, y, scale, turn, tiltSide) {
    return { x, y, scale, turn: turn || 0, tiltSide: tiltSide || 0, tiltForward: 0, lift: 0.5, moved: false };
  }
  function usableArea(sh, besidePerson) {
    const bp = besidePerson !== undefined ? besidePerson : shapeAspect(sh) > 1.2;
    const left = bp ? sh.w * 0.40 : MARGIN;
    return { left, top: MARGIN, right: sh.w - MARGIN, bottom: sh.h - shapeMarkBand(sh) - 14, width: (sh.w - MARGIN) - left, height: (sh.h - shapeMarkBand(sh) - 14) - MARGIN };
  }
  function cardBounds(card) {
    const w = CARD_W * card.scale, h = CARD_H * card.scale;
    const a = card.turn * Math.PI / 180, ca = Math.abs(Math.cos(a)), sa = Math.abs(Math.sin(a));
    const bw = w * ca + h * sa, bh = w * sa + h * ca;
    return { left: card.x - bw / 2, top: card.y - bh / 2, right: card.x + bw / 2, bottom: card.y + bh / 2 };
  }
  function safetyCard(card, sh) {
    const b = cardBounds(card);
    let dx = 0, dy = 0;
    const bottom = sh.h - shapeMarkBand(sh);
    if (b.left < -4) dx = -4 - b.left;
    else if (b.right > sh.w + 4) dx = sh.w + 4 - b.right;
    if (b.bottom > bottom) dy = bottom - b.bottom;
    if (b.top + dy < -4) dy = -4 - b.top;
    return (dx === 0 && dy === 0) ? card : Object.assign({}, card, { x: card.x + dx, y: card.y + dy });
  }
  function orbitLayout(n) {
    if (n === 1) return [makeCard(330, 720, 0.98, -5, 24)];
    if (n === 2) return [makeCard(275, 560, 0.88, -5, 26), makeCard(805, 480, 0.88, 5, -26)];
    if (n === 3) return [makeCard(275, 540, 0.86, -5, 26), makeCard(810, 455, 0.86, 5, -26), makeCard(250, 1350, 0.86, 4, 28)];
    if (n === 4) return [makeCard(275, 540, 0.86, -5, 26), makeCard(810, 455, 0.86, 5, -26), makeCard(250, 1350, 0.86, 4, 28), makeCard(850, 1285, 0.86, -4, -28)];
    return [makeCard(235, 470, 0.74, -6, 28), makeCard(850, 395, 0.74, 6, -28), makeCard(225, 1400, 0.76, 4, 30), makeCard(860, 1335, 0.76, -4, -30), makeCard(540, 800, 0.76, 0, 0)];
  }
  function tallLayout(kind, n) {
    if (kind === 'ORBIT') return orbitLayout(n);
    if (kind === 'STACK') {
      const sc = [0.9, 0.85, 0.8, 0.74, 0.68][clamp(n - 1, 0, 4)];
      return Array.from({ length: n }, (_, i) => {
        const a = (i - (n - 1) / 2) * 15, rad = a * Math.PI / 180;
        return makeCard(540 + 580 * Math.sin(rad), 1060 - 580 * Math.cos(rad), sc, a, -a / 3);
      });
    }
    if (kind === 'ROW') {
      const s = [0.95, 0.9, 0.78, 0.6, 0.5][clamp(n - 1, 0, 4)];
      const spacing = (1080 - 80) / n;
      return Array.from({ length: n }, (_, i) => {
        const outer = n >= 2 && (i === 0 || i === n - 1), left = i === 0;
        return makeCard(40 + spacing * (i + 0.5), 150 + CARD_H * s / 2 + (outer ? 22 : 0), s, !outer ? 0 : (left ? -3 : 3), !outer ? 0 : (left ? 15 : -15));
      });
    }
    if (kind === 'COLUMN') {
      const s = [0.8, 0.66, 0.58, 0.5, 0.47][clamp(n - 1, 0, 4)];
      const x = n <= 2 ? 780 : 835, step = 1.12 * CARD_H * s;
      return Array.from({ length: n }, (_, i) => makeCard(x, 960 + (i - (n - 1) / 2) * step, s, 3, -18));
    }
    return orbitLayout(n);
  }
  function mapFromTall(tall, sh) {
    const u = usableArea(sh), refW = 1080, refH = 1920 - 260, k = Math.min(u.width / refW, u.height / refH);
    return tall.map(t => Object.assign({}, t, { x: u.left + (t.x / refW) * u.width, y: u.top + (t.y / refH) * u.height, scale: t.scale * k }));
  }
  function gridCards(n, area, maxScale) {
    let bestCols = 1, bestScale = 0;
    for (let cols = 1; cols <= n; cols++) {
      const rows = Math.ceil(n / cols);
      const s = Math.min(Math.min((area.width - (cols - 1) * GAP) / (cols * CARD_W), (area.height - (rows - 1) * GAP) / (rows * CARD_H)), maxScale);
      if (s > bestScale) { bestScale = s; bestCols = cols; }
    }
    const s = Math.max(0.2, bestScale), cols = bestCols, rows = Math.ceil(n / cols);
    const cw = CARD_W * s, ch = CARD_H * s;
    const left = area.left + (area.width - (cols * cw + (cols - 1) * GAP)) / 2;
    const top = area.top + (area.height - (rows * ch + (rows - 1) * GAP)) / 2;
    return Array.from({ length: n }, (_, i) => makeCard(left + (i % cols) * (cw + GAP) + cw / 2, top + Math.floor(i / cols) * (ch + GAP) + ch / 2, s, i % 2 === 0 ? 1.5 : -1.5, 0));
  }
  function collageLayout(n, sh) {
    const u = usableArea(sh, false), maxScale = shapeAspect(sh) > 1.2 ? 1 : 0.95;
    let bestCols = 1, bestScale = 0;
    for (let cols = 1; cols <= n; cols++) {
      const rows = Math.ceil(n / cols);
      const s = Math.min(Math.min((u.width - (cols - 1) * GAP) / (cols * CARD_W), (u.height - (rows - 1) * GAP) / (rows * CARD_H)), maxScale);
      if (s > bestScale) { bestScale = s; bestCols = cols; }
    }
    const cols = bestCols, rows = Math.ceil(n / cols), cw = CARD_W * bestScale, ch = CARD_H * bestScale;
    const top = u.top + (u.height - (rows * ch + (rows - 1) * GAP)) / 2;
    return Array.from({ length: n }, (_, i) => {
      const r = Math.floor(i / cols), inRow = r === rows - 1 ? n - r * cols : cols, col = i - r * cols;
      const left = u.left + (u.width - (inRow * cw + (inRow - 1) * GAP)) / 2;
      const mid = (inRow - 1) / 2;
      return makeCard(left + col * (cw + GAP) + cw / 2, top + r * (ch + GAP) + ch / 2, bestScale, i % 2 === 0 ? -1.5 : 1.5, inRow <= 1 ? 0 : -14 * (col - mid) / mid);
    });
  }
  function oneLargeLayout(n, sh) {
    const u = usableArea(sh, false), wide = shapeAspect(sh) > 1.2;
    if (n === 1) return [makeCard(u.left + u.width / 2, u.top + u.height / 2, Math.min(1.2, Math.min(u.height * 0.95 / CARD_H, u.width * 0.95 / CARD_W)), 0, 0)];
    if (!wide) {
      const big = Math.min(Math.min(1.2, 0.56 * sh.h / CARD_H), u.width / CARD_W), bigH = CARD_H * big;
      return [makeCard(u.left + u.width / 2, u.top + bigH / 2, big, 0, 0)].concat(gridCards(n - 1, { left: u.left, top: u.top + bigH + GAP, right: u.right, bottom: u.bottom, width: u.width, height: u.bottom - (u.top + bigH + GAP) }, 0.62 * big));
    }
    const big = Math.min(1.2, u.height / CARD_H), bigW = CARD_W * big;
    return [makeCard(u.left + bigW / 2, u.top + u.height / 2, big, 0, 0)].concat(gridCards(n - 1, { left: u.left + bigW + GAP, top: u.top, right: u.right, bottom: u.bottom, width: u.right - (u.left + bigW + GAP), height: u.height }, 0.7 * big));
  }
  function arrangeCards(kind, n, sh) {
    if (n <= 0) return [];
    let raw = kind === 'COLLAGE' ? collageLayout(n, sh) : kind === 'ONE_LARGE' ? oneLargeLayout(n, sh) : (sh.key === 'R9x16' ? tallLayout(kind, n) : mapFromTall(tallLayout(kind, n), sh));
    return raw.map(c => safetyCard(c, sh));
  }
  function changeDocShape(doc, toKey) {
    if (doc.shape === toKey) return doc;
    const from = POSTER_SHAPES[doc.shape], to = POSTER_SHAPES[toKey];
    const fx = to.w / from.w, fy = to.h / from.h, k = clamp(Math.sqrt((to.w * to.h) / (from.w * from.h)), 0.5, 1.6);
    const fresh = arrangeCards(doc.arrangement, doc.cards.length, to);
    return Object.assign({}, doc, {
      shape: toKey,
      cards: doc.cards.map((card, i) => !card.moved ? Object.assign({}, fresh[i], { lift: card.lift }) : Object.assign({}, card, { x: card.x * fx, y: card.y * fy, scale: clamp(card.scale * k, 0.3, 1.8) })),
      stickers: doc.stickers.map(s => Object.assign({}, s, { x: clamp(s.x * fx, 0, to.w), y: clamp(s.y * fy, 0, to.h), size: clamp(s.size * k, 0.25, 4) })),
      texts: doc.texts.map(t => Object.assign({}, t, { x: clamp(t.x * fx, 0, to.w), y: clamp(t.y * fy, 0, to.h), size: clamp(t.size * k, 0.3, 4) })),
      photo: Object.assign({}, doc.photo, { panX: doc.photo.panX * fx, panY: doc.photo.panY * fy }),
    });
  }

  // ---- Geometry & text helpers ----
  function rrPath(ctx, x, y, w, h, r) {
    const rr = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + rr, y);
    ctx.arcTo(x + w, y, x + w, y + h, rr);
    ctx.arcTo(x + w, y + h, x, y + h, rr);
    ctx.arcTo(x, y + h, x, y, rr);
    ctx.arcTo(x, y, x + w, y, rr);
    ctx.closePath();
  }
  function clockStr(sec) { const s = Math.max(0, Math.floor(sec)); return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0'); }
  function ellipsize(ctx, text, maxW) {
    if (!text) return '';
    if (ctx.measureText(text).width <= maxW) return text;
    let lo = 0, hi = text.length;
    while (lo < hi) { const mid = (lo + hi + 1) >> 1; if (ctx.measureText(text.slice(0, mid) + '…').width <= maxW) lo = mid; else hi = mid - 1; }
    return text.slice(0, lo) + '…';
  }

  // ---- Photo transform math (shared by photo background, person cutout & person shadow!) ----
  function computePhotoTransform(doc, sh, iw, ih) {
    const p = doc.photo;
    const rot = ((p.rotation % 360) + 360) % 360;
    const rw = rot % 180 === 0 ? iw : ih;
    const rh = rot % 180 === 0 ? ih : iw;
    const base = Math.max(sh.w / rw, sh.h / rh);
    const sc = base * p.zoom;
    const drawW = rw * sc, drawH = rh * sc;
    const left = sh.w / 2 + p.panX - drawW / 2;
    const top = sh.h / 2 + p.panY - drawH / 2;
    const covers = left <= 1 && top <= 1 && (left + drawW) >= sh.w - 1 && (top + drawH) >= sh.h - 1;
    return { rot, sc, drawW, drawH, left, top, covers, cx: sh.w / 2 + p.panX, cy: sh.h / 2 + p.panY, mirror: p.mirror };
  }

  function personAlphaAt(doc, sh, assets, px, py) {
    if (!assets.photoImg || !assets.cutout || !assets.cutout.alphaLookup) return 0;
    const iw = assets.photoImg.naturalWidth || assets.photoImg.width;
    const ih = assets.photoImg.naturalHeight || assets.photoImg.height;
    const tf = computePhotoTransform(doc, sh, iw, ih);
    let dx = px - tf.cx, dy = py - tf.cy;
    const rad = -tf.rot * Math.PI / 180;
    const rx = dx * Math.cos(rad) - dy * Math.sin(rad);
    const ry = dx * Math.sin(rad) + dy * Math.cos(rad);
    const ux = (rx / (tf.sc * (tf.mirror ? -1 : 1))) + iw / 2;
    const uy = (ry / tf.sc) + ih / 2;
    if (ux < 0 || ux >= iw || uy < 0 || uy >= ih) return 0;
    const lx = clamp(Math.floor((ux / iw) * assets.cutout.lw), 0, assets.cutout.lw - 1);
    const ly = clamp(Math.floor((uy / ih) * assets.cutout.lh), 0, assets.cutout.lh - 1);
    return assets.cutout.alphaLookup[ly * assets.cutout.lw + lx] / 255;
  }

  // ---- Card Content (440x660) ----
  function renderCardContentCanvas(song, coverImg, tintRgb, glass, scaleFactor) {
    const k = clamp(scaleFactor, 0.35, 2.0);
    const fw = Math.max(32, Math.round(CARD_W * k));
    const fh = Math.max(48, Math.round(CARD_H * k));
    const cv = document.createElement('canvas');
    cv.width = fw; cv.height = fh;
    const c = cv.getContext('2d');
    c.scale(fw / CARD_W, fh / CARD_H);

    const r = 18 + 60 * glass.corners;
    c.save();
    rrPath(c, 0, 0, CARD_W, CARD_H, r);
    c.clip();
    const gRad = c.createRadialGradient(CARD_W / 2, 250, 0, CARD_W / 2, 250, 380);
    gRad.addColorStop(0, rgbaStr(tintRgb, 0.24));
    gRad.addColorStop(1, rgbaStr(tintRgb, 0));
    c.fillStyle = gRad;
    c.fillRect(0, 0, CARD_W, CARD_H);
    c.restore();

    const muted = '#C3C9D4', faint = '#A3AAB7';
    c.fillStyle = 'rgba(195,201,212,0.85)';
    for (let i = 0; i < 3; i++) { c.beginPath(); c.arc(370 + i * 10, 44, 3, 0, Math.PI * 2); c.fill(); }

    const cx = 44, cy = 72, cw = 352, ch = 352, cr = clamp(r * 0.5, 12, 36);
    c.save();
    c.shadowColor = 'rgba(0,0,0,0.42)'; c.shadowBlur = 22; c.shadowOffsetY = 10;
    rrPath(c, cx, cy, cw, ch, cr); c.fillStyle = '#181b22'; c.fill();
    c.restore();

    c.save();
    rrPath(c, cx, cy, cw, ch, cr); c.clip();
    if (coverImg && coverImg.naturalWidth > 0) {
      const iw = coverImg.naturalWidth, ih = coverImg.naturalHeight, side = Math.min(iw, ih);
      c.drawImage(coverImg, (iw - side) / 2, (ih - side) / 2, side, side, cx, cy, cw, ch);
    } else {
      const ph = c.createLinearGradient(cx, cy, cx + cw, cy + ch);
      ph.addColorStop(0, '#2B303A'); ph.addColorStop(1, '#14171D');
      c.fillStyle = ph; c.fillRect(cx, cy, cw, ch);
    }
    c.restore();
    rrPath(c, cx, cy, cw, ch, cr); c.strokeStyle = 'rgba(255,255,255,0.16)'; c.lineWidth = 1.2; c.stroke();

    c.save();
    c.shadowColor = 'rgba(0,0,0,0.38)'; c.shadowBlur = 4; c.shadowOffsetY = 1.2;
    c.fillStyle = '#F5F7FA'; c.font = '700 33px "Plus Jakarta Sans","Inter",sans-serif';
    c.fillText(ellipsize(c, song.title || 'Untitled', 352), 44, 474);
    c.fillStyle = muted; c.font = '500 23px "Plus Jakarta Sans","Inter",sans-serif';
    c.fillText(ellipsize(c, song.artist || 'Unknown Artist', 300), 44, 508);
    const hx = 382, hy = 498, hr = 13;
    c.beginPath();
    c.moveTo(hx, hy + hr * 0.95);
    c.bezierCurveTo(hx - hr * 1.6, hy - hr * 0.1, hx - hr * 0.75, hy - hr * 1.25, hx, hy - hr * 0.45);
    c.bezierCurveTo(hx + hr * 0.75, hy - hr * 1.25, hx + hr * 1.6, hy - hr * 0.1, hx, hy + hr * 0.95);
    c.closePath();
    c.strokeStyle = 'rgba(245,247,250,0.9)'; c.lineWidth = 2.6; c.lineJoin = 'round'; c.stroke();
    c.restore();

    const facts = songFactsOf(song);
    rrPath(c, 44, 532, 352, 6, 3); c.fillStyle = 'rgba(255,255,255,0.26)'; c.fill();
    const px = 44 + 352 * facts.progress;
    rrPath(c, 44, 532, Math.max(6, px - 44), 6, 3); c.fillStyle = '#F5F7FA'; c.fill();
    c.save(); c.shadowColor = 'rgba(0,0,0,0.38)'; c.shadowBlur = 4;
    c.beginPath(); c.arc(px, 535, 7, 0, Math.PI * 2); c.fill(); c.restore();

    c.fillStyle = faint; c.font = '500 17px "Plus Jakarta Sans","Inter",sans-serif';
    const elapsed = Math.floor(facts.durationSec * facts.progress);
    c.fillText(clockStr(elapsed), 44, 565);
    const rem = '-' + clockStr(facts.durationSec - elapsed);
    c.fillText(rem, 396 - c.measureText(rem).width, 565);

    c.save(); c.fillStyle = '#F5F7FA'; c.shadowColor = 'rgba(0,0,0,0.35)'; c.shadowBlur = 3;
    drawSkipGlyph(c, 140, 606, 15, false);
    rrPath(c, 207, 589, 9, 34, 3); c.fill();
    rrPath(c, 224, 589, 9, 34, 3); c.fill();
    drawSkipGlyph(c, 300, 606, 15, true);
    c.restore();

    const vy = 643;
    drawSpeakerGlyph(c, 50, vy, 7, false, faint);
    rrPath(c, 76, vy - 2, 288, 4, 2); c.fillStyle = 'rgba(255,255,255,0.26)'; c.fill();
    rrPath(c, 76, vy - 2, 288 * facts.volume, 4, 2); c.fillStyle = 'rgba(245,247,250,0.88)'; c.fill();
    drawSpeakerGlyph(c, 378, vy, 7, true, faint);
    return cv;
  }

  function drawSkipGlyph(c, cx, cy, s, forward) {
    const d = forward ? 1 : -1;
    c.beginPath();
    for (let i = 0; i <= 1; i++) {
      const x0 = cx + d * (-s + i * s);
      c.moveTo(x0, cy - s); c.lineTo(x0 + d * s * 1.05, cy); c.lineTo(x0, cy + s); c.closePath();
    }
    c.lineJoin = 'round'; c.fill();
  }

  function drawSpeakerGlyph(c, cx, cy, s, loud, col) {
    c.save(); c.fillStyle = col; c.strokeStyle = col;
    c.beginPath();
    c.moveTo(cx - s, cy - s * 0.45); c.lineTo(cx - s * 0.35, cy - s * 0.45);
    c.lineTo(cx + s * 0.35, cy - s); c.lineTo(cx + s * 0.35, cy + s);
    c.lineTo(cx - s * 0.35, cy + s * 0.45); c.lineTo(cx - s, cy + s * 0.45);
    c.closePath(); c.fill();
    if (loud) {
      c.lineWidth = 1.8; c.lineCap = 'round';
      c.beginPath(); c.arc(cx + s * 0.5, cy, s * 0.72, -0.85, 0.85); c.stroke();
      c.beginPath(); c.arc(cx + s * 0.5, cy, s * 1.25, -0.78, 0.78); c.stroke();
    }
    c.restore();
  }

  // ---- Liquid Glass 3D Card (CardPainter + GlassBody) ----
  function drawLiquidGlassCard(ctx, covCtx, bgCanvas, card, glass, song, coverImg, tintRgb, rimBrightness, outScale, sweep) {
    const r = 18 + 60 * glass.corners;
    const tiltSideRad = card.tiltSide * Math.PI / 180;
    const tiltFwdRad = card.tiltForward * Math.PI / 180;
    const turnRad = card.turn * Math.PI / 180;
    const sx3d = Math.max(0.38, Math.cos(tiltSideRad));
    const sy3d = Math.max(0.42, Math.cos(tiltFwdRad));
    const persp = 0.25 + 0.75 * glass.perspective;
    const skewY = Math.sin(tiltSideRad) * 0.14 * persp;
    const skewX = -Math.sin(tiltFwdRad) * 0.12 * persp;

    // 1. Directional Drop Shadow + Contact Shadow
    if (glass.shadowStrength > 0.01) {
      const length = (4 + 80 * glass.shadowDistance) * (0.2 + 1.6 * card.lift) * (0.6 + 0.4 * card.scale);
      const blur = (3 + 34 * glass.shadowBlur) * (0.5 + 1.1 * card.lift);
      const a = glass.shadowDirection * Math.PI / 180;
      const dx = Math.cos(a), dy = Math.sin(a);
      let scol = [0, 0, 0];
      if (glass.shadowTone === 'WARM') scol = mixRgb([0, 0, 0], [74, 40, 16], 0.75);
      else if (glass.shadowTone === 'COVER') {
        const [th] = rgbToHsl(tintRgb[0], tintRgb[1], tintRgb[2]);
        scol = mixRgb([0, 0, 0], hslToRgb(th, 0.6, 0.22), 0.5);
      }

      ctx.save();
      ctx.translate(card.x + dx * length, card.y + dy * length);
      ctx.rotate(turnRad); ctx.transform(sx3d, skewY, skewX, sy3d, 0, 0);
      ctx.scale(card.scale, card.scale); ctx.translate(-CARD_W / 2, -CARD_H / 2);
      ctx.shadowColor = rgbaStr(scol, 0.72 * glass.shadowStrength);
      ctx.shadowBlur = blur * 1.4;
      ctx.fillStyle = rgbaStr(scol, 0.48 * glass.shadowStrength);
      rrPath(ctx, 0, 0, CARD_W, CARD_H, r); ctx.fill();
      ctx.restore();

      ctx.save();
      ctx.translate(card.x + dx * length * 0.10, card.y + dy * length * 0.10 + 5 * card.scale);
      ctx.rotate(turnRad); ctx.transform(sx3d, skewY, skewX, sy3d, 0, 0);
      ctx.scale(card.scale, card.scale); ctx.translate(-CARD_W / 2, -CARD_H / 2);
      ctx.shadowColor = rgbaStr(scol, 0.46 * glass.shadowStrength);
      ctx.shadowBlur = 10 * Math.max(0.4, card.scale);
      ctx.fillStyle = rgbaStr(scol, 0.34 * glass.shadowStrength);
      rrPath(ctx, 0, 0, CARD_W, CARD_H, r); ctx.fill();
      ctx.restore();
    }

    // 2. 3D Glass Thickness Edge Slices
    const thick = 30 * glass.thickness;
    const [th, ts] = rgbToHsl(tintRgb[0], tintRgb[1], tintRgb[2]);
    const tintLight = hslToRgb(th, clamp(ts, 0.15, 0.6), 0.72);
    const slices = outScale >= 0.8 ? 7 : 4;
    if (thick > 0.5 && (Math.abs(card.tiltSide) > 1 || Math.abs(card.tiltForward) > 1)) {
      const exDir = -Math.sin(tiltSideRad) * 0.65;
      const eyDir = Math.sin(tiltFwdRad) * 0.65;
      for (let i = slices; i >= 1; i--) {
        const z = thick * (i / slices) * card.scale;
        ctx.save();
        ctx.translate(card.x + exDir * z, card.y + eyDir * z);
        ctx.rotate(turnRad); ctx.transform(sx3d, skewY, skewX, sy3d, 0, 0);
        ctx.scale(card.scale, card.scale); ctx.translate(-CARD_W / 2, -CARD_H / 2);
        rrPath(ctx, 0, 0, CARD_W, CARD_H, r);
        ctx.fillStyle = i === slices
          ? rgbaStr(mixRgb([7, 10, 15], tintRgb, 0.18), 0.55 + 0.25 * glass.opacity)
          : rgbaStr(mixRgb(tintLight, [255, 255, 255], 0.35 + 0.3 * (1 - i / slices)), 0.16 + 0.18 * (1 - i / slices));
        ctx.fill();
        ctx.restore();
      }
    }

    // Also stamp card silhouette into covCtx (for Person Shadow clipped to cards ONLY!)
    if (covCtx) {
      covCtx.save();
      covCtx.translate(card.x, card.y);
      covCtx.rotate(turnRad); covCtx.transform(sx3d, skewY, skewX, sy3d, 0, 0);
      covCtx.scale(card.scale, card.scale); covCtx.translate(-CARD_W / 2, -CARD_H / 2);
      rrPath(covCtx, 0, 0, CARD_W, CARD_H, r);
      covCtx.fillStyle = '#000';
      covCtx.fill();
      covCtx.restore();
    }

    // 3. Liquid Glass Body + Content + Specular Rim
    ctx.save();
    ctx.translate(card.x, card.y);
    ctx.rotate(turnRad); ctx.transform(sx3d, skewY, skewX, sy3d, 0, 0);
    ctx.scale(card.scale, card.scale); ctx.translate(-CARD_W / 2, -CARD_H / 2);

    rrPath(ctx, 0, 0, CARD_W, CARD_H, r);
    ctx.save();
    ctx.clip();

    if (bgCanvas) {
      ctx.save();
      ctx.translate(CARD_W / 2, CARD_H / 2);
      ctx.scale(1.035 / card.scale, 1.035 / card.scale);
      ctx.rotate(-turnRad);
      ctx.translate(-card.x, -card.y);
      const blurPx = (6 + 38 * glass.frost) * outScale;
      if ('filter' in ctx) ctx.filter = 'blur(' + Math.max(1.5, blurPx).toFixed(1) + 'px) saturate(1.42)';
      ctx.drawImage(bgCanvas, 0, 0, bgCanvas.width / outScale, bgCanvas.height / outScale);
      if ('filter' in ctx) ctx.filter = 'none';
      ctx.restore();
    }

    const tintC = hslToRgb(th, clamp(ts, 0.2, 0.65), 0.62);
    ctx.fillStyle = rgbaStr(tintC, 0.06 + 0.12 * glass.opacity);
    ctx.fillRect(0, 0, CARD_W, CARD_H);

    const milkA = 0.22 * glass.frost * glass.frost;
    if (milkA > 0.005) {
      ctx.fillStyle = 'rgba(238,241,246,' + milkA.toFixed(3) + ')';
      ctx.fillRect(0, 0, CARD_W, CARD_H);
    }

    const ink = mixRgb([10, 13, 19], tintRgb, 0.16);
    const veilBase = clamp(0.08 + 0.56 * Math.pow(glass.opacity, 2.2), 0.05, 0.84);
    const veilGrad = ctx.createLinearGradient(0, 0, 0, CARD_H);
    veilGrad.addColorStop(0, rgbaStr(ink, veilBase * 0.62));
    veilGrad.addColorStop(1, rgbaStr(ink, Math.min(0.86, veilBase * 1.14)));
    ctx.fillStyle = veilGrad;
    ctx.fillRect(0, 0, CARD_W, CARD_H);

    // Card content (with optional Depth of Field blur on low-lift cards)
    const contentCv = renderCardContentCanvas(song, coverImg, tintRgb, glass, card.scale * outScale * 1.15);
    const dofPx = glass.depthOfField * 4.5 * (1 - card.lift) * Math.max(0, 1.2 - card.scale) * outScale;
    if (dofPx >= 0.6 && 'filter' in ctx) ctx.filter = 'blur(' + dofPx.toFixed(1) + 'px)';
    ctx.drawImage(contentCv, 0, 0, CARD_W, CARD_H);
    if (dofPx >= 0.6 && 'filter' in ctx) ctx.filter = 'none';

    const refl = glass.reflection;
    if (refl > 0.01) {
      const shift = (card.tiltSide / 60) * CARD_W * 0.45, slant = CARD_H * 0.42, x0 = CARD_W * 0.10 + shift, bw = CARD_W * 0.30;
      const pGrad = ctx.createLinearGradient(0, 0, 0, CARD_H);
      pGrad.addColorStop(0, 'rgba(255,255,255,' + (0.11 * refl).toFixed(3) + ')');
      pGrad.addColorStop(1, 'rgba(255,255,255,0)');
      ctx.fillStyle = pGrad;
      ctx.beginPath(); ctx.moveTo(x0, 0); ctx.lineTo(x0 + bw, 0); ctx.lineTo(x0 + bw - slant, CARD_H); ctx.lineTo(x0 - slant, CARD_H); ctx.closePath(); ctx.fill();

      const sheenEnd = clamp(CARD_H * 0.36 + (card.tiltForward / 45) * CARD_H * 0.14, CARD_H * 0.12, CARD_H * 0.6);
      const sGrad = ctx.createLinearGradient(0, 0, 0, sheenEnd);
      sGrad.addColorStop(0, 'rgba(255,255,255,' + (0.20 * (0.3 + 0.7 * refl)).toFixed(3) + ')');
      sGrad.addColorStop(1, 'rgba(255,255,255,0)');
      ctx.fillStyle = sGrad; ctx.fillRect(0, 0, CARD_W, sheenEnd);
    }

    // Moving light sweep across the glass (when motion preview is playing)
    if (sweep >= 0 && sweep <= 1) {
      const bw = CARD_W * 0.22, xc = -0.35 * CARD_W + sweep * 1.7 * CARD_W;
      const sa = 0.26 * (0.45 + 0.55 * refl);
      ctx.save();
      ctx.translate(CARD_W / 2, CARD_H / 2); ctx.rotate(-24 * Math.PI / 180); ctx.translate(-CARD_W / 2, -CARD_H / 2);
      const lg = ctx.createLinearGradient(xc - bw, 0, xc + bw, 0);
      lg.addColorStop(0, 'rgba(255,255,255,0)');
      lg.addColorStop(0.5, 'rgba(255,255,255,' + sa.toFixed(3) + ')');
      lg.addColorStop(1, 'rgba(255,255,255,0)');
      ctx.fillStyle = lg; ctx.fillRect(xc - bw, -CARD_H, bw * 2, CARD_H * 3);
      ctx.restore();
    }

    rrPath(ctx, 3.2, 3.2, CARD_W - 6.4, CARD_H - 6.4, Math.max(4, r - 3.2));
    ctx.strokeStyle = 'rgba(0,0,0,0.22)'; ctx.lineWidth = 1.2; ctx.stroke();

    const pa = 0.14 * (0.4 + 0.6 * refl);
    const prismGrad = ctx.createLinearGradient(0, 0, CARD_W, CARD_H);
    prismGrad.addColorStop(0, 'rgba(127,232,255,' + pa.toFixed(3) + ')');
    prismGrad.addColorStop(0.5, 'rgba(198,155,255,' + pa.toFixed(3) + ')');
    prismGrad.addColorStop(1, 'rgba(255,208,138,' + pa.toFixed(3) + ')');
    rrPath(ctx, 4.6, 4.6, CARD_W - 9.2, CARD_H - 9.2, Math.max(4, r - 4.6));
    ctx.strokeStyle = prismGrad; ctx.lineWidth = 1.2; ctx.stroke();

    const lightDeg = (glass.shadowDirection + 180 - card.turn) * Math.PI / 180;
    const lx = Math.cos(lightDeg), ly = Math.sin(lightDeg), lit = 0.35 + 0.9 * rimBrightness;
    const rimGrad = ctx.createLinearGradient(CARD_W / 2 + lx * CARD_W * 0.6, CARD_H / 2 + ly * CARD_H * 0.6, CARD_W / 2 - lx * CARD_W * 0.6, CARD_H / 2 - ly * CARD_H * 0.6);
    rimGrad.addColorStop(0, 'rgba(255,255,255,' + clamp(0.95 * lit, 0.25, 0.98).toFixed(3) + ')');
    rimGrad.addColorStop(0.48, 'rgba(255,255,255,' + clamp(0.18 * lit, 0.08, 0.4).toFixed(3) + ')');
    rimGrad.addColorStop(1, 'rgba(255,255,255,' + clamp(0.42 * lit, 0.14, 0.65).toFixed(3) + ')');

    rrPath(ctx, 4, 4, CARD_W - 8, CARD_H - 8, Math.max(4, r - 4));
    ctx.strokeStyle = rimGrad; ctx.lineWidth = 7.5; ctx.globalAlpha = 0.28; ctx.stroke();
    ctx.globalAlpha = 1;
    rrPath(ctx, 1.4, 1.4, CARD_W - 2.8, CARD_H - 2.8, Math.max(4, r - 1.4));
    ctx.strokeStyle = rimGrad; ctx.lineWidth = 2.8; ctx.stroke();

    ctx.restore();
    ctx.restore();
  }

  // ---- Background Rendering ----
  function drawBackdrop(ctx, doc, sh, coverColors, coverImgs, photoImg, outScale) {
    const w = sh.w, h = sh.h;
    const photoShown = Boolean(photoImg) && doc.background === 'ORIGINAL';

    if (photoShown) {
      drawPhotoLayer(ctx, doc, sh, photoImg, outScale);
    } else if (doc.background === 'ORIGINAL') {
      let hue = coverColors.sharedHue !== null ? coverColors.sharedHue : 215;
      let sat = coverColors.sharedHue === null ? 0.16 : (0.16 + 0.10 * coverColors.hueWeight);
      if (coverColors.sharedHue !== null && hue >= 12 && hue <= 52) { hue = 354; sat = 0.34; }
      ctx.fillStyle = rgbaStr(hslToRgb(hue, sat, 0.075), 1);
      ctx.fillRect(0, 0, w, h);
      let fx = w / 2, fy = h * 0.45;
      if (doc.cards.length > 0) {
        fx = doc.cards.reduce((a, c) => a + c.x, 0) / doc.cards.length;
        fy = doc.cards.reduce((a, c) => a + c.y, 0) / doc.cards.length;
      }
      ctx.save();
      ctx.translate(fx, fy); ctx.scale(w * 0.78, h * 0.52);
      const rg = ctx.createRadialGradient(0, 0, 0, 0, 0, 1);
      rg.addColorStop(0, rgbaStr(hslToRgb(hue, sat, 0.255), 1));
      rg.addColorStop(0.5, rgbaStr(hslToRgb(hue, sat, 0.17), 1));
      rg.addColorStop(1, rgbaStr(hslToRgb(hue, sat, 0.075), 1));
      ctx.fillStyle = rg; ctx.fillRect(-2, -2, 4, 4);
      ctx.restore();
    } else if (doc.background === 'BLURRED_COVER') {
      const firstCover = coverImgs.find(Boolean);
      if (firstCover) {
        ctx.save();
        if ('filter' in ctx) ctx.filter = 'blur(' + Math.round(44 * outScale) + 'px)';
        const scale = Math.max((w * 1.25) / firstCover.naturalWidth, (h * 1.25) / firstCover.naturalHeight);
        const dw = firstCover.naturalWidth * scale, dh = firstCover.naturalHeight * scale;
        ctx.drawImage(firstCover, (w - dw) / 2, (h - dh) / 2, dw, dh);
        if ('filter' in ctx) ctx.filter = 'none';
        ctx.restore();
        ctx.fillStyle = 'rgba(0,0,0,0.4)'; ctx.fillRect(0, 0, w, h);
      } else drawGradientBackdrop(ctx, w, h, coverColors);
    } else if (doc.background === 'GRADIENT') {
      drawGradientBackdrop(ctx, w, h, coverColors);
    } else {
      const base = coverColors.main[0] || [111, 156, 200];
      const [h0, s0] = rgbToHsl(base[0], base[1], base[2]);
      ctx.fillStyle = rgbaStr(hslToRgb(h0, clamp(s0, 0.34, 0.62), 0.2), 1);
      ctx.fillRect(0, 0, w, h);
    }

    const strength = doc.photo.cardLight * (photoShown ? 0.22 : 0.30);
    if (strength > 0.005) {
      const chosen = LIGHT_COLORS.find(x => x.key === doc.photo.lightColor);
      let lightA, lightB;
      if (chosen && chosen.hex) lightA = lightB = hexToRgb(chosen.hex);
      else {
        const c0 = coverColors.main[0] || [111, 156, 200], c1 = coverColors.main[1] || c0;
        const gel = (rgb) => { const [gh, gs, gl] = rgbToHsl(rgb[0], rgb[1], rgb[2]); return hslToRgb(gh, clamp(gs, 0.18, 0.62), clamp(gl, 0.5, 0.6)); };
        lightA = gel(c0); lightB = gel(c1);
      }
      const k = Math.sqrt((w * h) / (1080 * 1920));
      drawGel(ctx, (170 / 1080) * w, (360 / 1920) * h, 820 * k, lightA, strength);
      drawGel(ctx, (930 / 1080) * w, (1500 / 1920) * h, 760 * k, lightB, strength);
    }
  }

  function drawGradientBackdrop(ctx, w, h, coverColors) {
    const base = coverColors.main.length ? coverColors.main : [[111, 156, 200]];
    const ls = [0.30, 0.24, 0.12];
    const grad = ctx.createLinearGradient(0, 0, w * 0.7, h);
    for (let i = 0; i < 3; i++) {
      const pick = base[i % base.length], [h0, s0] = rgbToHsl(pick[0], pick[1], pick[2]);
      grad.addColorStop(i * 0.5, rgbaStr(hslToRgb(base.length === 1 ? h0 + i * 14 : h0, clamp(s0, 0.38, 0.72), ls[i]), 1));
    }
    ctx.fillStyle = grad; ctx.fillRect(0, 0, w, h);
    const r = Math.max(w, h) * 0.7, rg = ctx.createRadialGradient(w * 0.15, h * 0.1, 0, w * 0.15, h * 0.1, r);
    rg.addColorStop(0, 'rgba(255,255,255,0.10)'); rg.addColorStop(1, 'rgba(255,255,255,0)');
    ctx.fillStyle = rg; ctx.fillRect(0, 0, w, h);
  }

  function drawGel(ctx, x, y, r, rgb, strength) {
    ctx.save(); ctx.globalCompositeOperation = 'screen';
    const rg = ctx.createRadialGradient(x, y, 0, x, y, r);
    rg.addColorStop(0, rgbaStr(rgb, strength));
    rg.addColorStop(0.45, rgbaStr(rgb, strength * 0.45));
    rg.addColorStop(1, rgbaStr(rgb, 0));
    ctx.fillStyle = rg; ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.fill();
    ctx.restore();
  }

  function photoFilterStr(doc, outScale) {
    const parts = [];
    const blurPx = 36 * doc.photo.blur * outScale;
    if (blurPx >= 0.8) parts.push('blur(' + blurPx.toFixed(1) + 'px)');
    if (doc.photo.enhance === 'SHARP') parts.push('contrast(1.08) saturate(1.06)');
    else if (doc.photo.enhance === 'HD') parts.push('contrast(1.14) saturate(1.12) brightness(1.03)');
    return parts.length ? parts.join(' ') : 'none';
  }

  function drawPhotoLayer(ctx, doc, sh, img, outScale) {
    const iw = img.naturalWidth || img.width, ih = img.naturalHeight || img.height;
    const tf = computePhotoTransform(doc, sh, iw, ih);

    if (!tf.covers) {
      ctx.save();
      if ('filter' in ctx) ctx.filter = 'blur(' + Math.round(36 * outScale) + 'px)';
      const bgScale = Math.max((sh.w * 1.3) / iw, (sh.h * 1.3) / ih);
      const bw = iw * bgScale, bh = ih * bgScale;
      ctx.drawImage(img, (sh.w - bw) / 2, (sh.h - bh) / 2, bw, bh);
      if ('filter' in ctx) ctx.filter = 'none';
      ctx.fillStyle = 'rgba(0,0,0,0.42)'; ctx.fillRect(0, 0, sh.w, sh.h);
      ctx.restore();

      ctx.save();
      ctx.shadowColor = 'rgba(0,0,0,0.5)'; ctx.shadowBlur = 40; ctx.shadowOffsetY = 18;
      rrPath(ctx, tf.left, tf.top, tf.drawW, tf.drawH, 34); ctx.fillStyle = '#000'; ctx.fill();
      ctx.restore();
    }

    ctx.save();
    if (!tf.covers) { rrPath(ctx, tf.left, tf.top, tf.drawW, tf.drawH, 34); ctx.clip(); }
    ctx.translate(tf.cx, tf.cy);
    ctx.rotate(tf.rot * Math.PI / 180);
    ctx.scale(tf.sc * (tf.mirror ? -1 : 1), tf.sc);
    const flt = photoFilterStr(doc, outScale);
    if (flt !== 'none' && 'filter' in ctx) ctx.filter = flt;
    ctx.drawImage(img, -iw / 2, -ih / 2, iw, ih);
    if (flt !== 'none' && 'filter' in ctx) ctx.filter = 'none';
    ctx.restore();

    if (doc.photo.dim > 0.005) {
      ctx.save();
      if (!tf.covers) { rrPath(ctx, tf.left, tf.top, tf.drawW, tf.drawH, 34); ctx.clip(); }
      ctx.fillStyle = 'rgba(0,0,0,' + clamp(doc.photo.dim, 0, 0.8) + ')';
      ctx.fillRect(0, 0, sh.w, sh.h);
      ctx.restore();
    }
  }

  // ---- Person Shadow on Cards ONLY + Foreground Person Cut-Out (PosterScene.kt 3 & 4) ----
  function drawPersonShadowOnCards(ctx, covCanvas, doc, sh, assets, outScale) {
    if (!assets.photoImg || !assets.cutout || !assets.cutout.maskCanvas || !covCanvas) return;
    const iw = assets.photoImg.naturalWidth || assets.photoImg.width;
    const ih = assets.photoImg.naturalHeight || assets.photoImg.height;
    const tf = computePhotoTransform(doc, sh, iw, ih);
    const a = doc.glass.shadowDirection * Math.PI / 180;

    const shCv = document.createElement('canvas');
    shCv.width = covCanvas.width; shCv.height = covCanvas.height;
    const sctx = shCv.getContext('2d');
    sctx.save();
    sctx.scale(outScale, outScale);
    sctx.translate(tf.cx + Math.cos(a) * 26, tf.cy + Math.sin(a) * 26);
    sctx.rotate(tf.rot * Math.PI / 180);
    sctx.scale(tf.sc * (tf.mirror ? -1 : 1), tf.sc);
    if ('filter' in sctx) sctx.filter = 'blur(' + Math.max(2, Math.round(20 * outScale)) + 'px)';
    sctx.globalAlpha = 0.6;
    sctx.drawImage(assets.cutout.maskCanvas, -iw / 2, -ih / 2, iw, ih);
    if ('filter' in sctx) sctx.filter = 'none';
    sctx.restore();

    // Clip person shadow strictly to cards coverage (DST_IN, exact PosterScene.kt line 433!)
    sctx.globalCompositeOperation = 'destination-in';
    sctx.drawImage(covCanvas, 0, 0);

    ctx.save();
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.drawImage(shCv, 0, 0);
    ctx.restore();
  }

  function drawForegroundPerson(ctx, doc, sh, assets, outScale) {
    if (!assets.photoImg || !assets.cutout || !assets.cutout.personCanvas) return;
    const iw = assets.photoImg.naturalWidth || assets.photoImg.width;
    const ih = assets.photoImg.naturalHeight || assets.photoImg.height;
    const tf = computePhotoTransform(doc, sh, iw, ih);

    ctx.save();
    if (!tf.covers && doc.background === 'ORIGINAL') {
      rrPath(ctx, tf.left, tf.top, tf.drawW, tf.drawH, 34);
      ctx.clip();
    }
    ctx.translate(tf.cx, tf.cy);
    ctx.rotate(tf.rot * Math.PI / 180);
    ctx.scale(tf.sc * (tf.mirror ? -1 : 1), tf.sc);
    if (doc.photo.enhance === 'SHARP' && 'filter' in ctx) ctx.filter = 'contrast(1.08) saturate(1.06)';
    else if (doc.photo.enhance === 'HD' && 'filter' in ctx) ctx.filter = 'contrast(1.14) saturate(1.12) brightness(1.03)';
    ctx.drawImage(assets.cutout.personCanvas, -iw / 2, -ih / 2, iw, ih);
    if ('filter' in ctx) ctx.filter = 'none';
    ctx.restore();
  }

  // ---- Glints (split behind vs on person) & Streak (stops 32px before person!) ----
  function computeGlints(doc, sh, assets) {
    const sp = doc.look.sparkle;
    if (sp <= 0.01 && doc.look.streak <= 0.01) return [];
    const light = (doc.glass.shadowDirection + 180) * Math.PI / 180;
    const lx = Math.cos(light), ly = Math.sin(light);
    const bandTop = sh.h - shapeMarkBand(sh);
    const glints = [];
    for (let i = 0; i < doc.cards.length; i++) {
      const card = doc.cards[i];
      const hw = CARD_W * card.scale * 0.44, hh = CARD_H * card.scale * 0.44;
      const a = card.turn * Math.PI / 180, ca = Math.cos(a), sa = Math.sin(a);
      const corners = [[-hw, -hh], [hw, -hh], [hw, hh], [-hw, hh]].map(([cx, cy]) => ({
        x: card.x + cx * ca - cy * sa, y: card.y + cx * sa + cy * ca,
      }));
      let best = corners[0], bestDot = -1e9;
      for (const pt of corners) { const dot = (pt.x - card.x) * lx + (pt.y - card.y) * ly; if (dot > bestDot) { bestDot = dot; best = pt; } }
      if (best.x > 0 && best.x < sh.w && best.y > 0 && best.y < bandTop) {
        const onPerson = personAlphaAt(doc, sh, assets, best.x, best.y) > 0.5;
        let len = i === 0 ? (70 + 120 * sp) : (26 + 56 * sp);
        if (onPerson) len = Math.min(len, 34);
        glints.push({ x: best.x, y: best.y, length: len, strength: clamp(0.65 + 0.35 * card.lift, 0, 1), onPerson });
      }
    }
    return glints;
  }

  function drawGlint(ctx, x, y, length, tintRgb, strength) {
    ctx.save(); ctx.globalCompositeOperation = 'screen';
    const core = Math.max(2, length * 0.16);
    const rg = ctx.createRadialGradient(x, y, 0, x, y, core * 2.2);
    rg.addColorStop(0, rgbaStr([255, 255, 255], strength));
    rg.addColorStop(0.35, rgbaStr(tintRgb, strength * 0.5));
    rg.addColorStop(1, rgbaStr(tintRgb, 0));
    ctx.fillStyle = rg; ctx.beginPath(); ctx.arc(x, y, core * 2.2, 0, Math.PI * 2); ctx.fill();
    function spike(angleDeg, len, width, a) {
      const rad = angleDeg * Math.PI / 180, dx = Math.cos(rad), dy = Math.sin(rad);
      const ex = x + dx * len, ey = y + dy * len, nx = -dy * width / 2, ny = dx * width / 2;
      const lg = ctx.createLinearGradient(x, y, ex, ey);
      lg.addColorStop(0, rgbaStr([255, 255, 255], a));
      lg.addColorStop(0.45, rgbaStr(tintRgb, a * 0.55));
      lg.addColorStop(1, rgbaStr(tintRgb, 0));
      ctx.fillStyle = lg; ctx.beginPath(); ctx.moveTo(x + nx, y + ny); ctx.lineTo(ex, ey); ctx.lineTo(x - nx, y - ny); ctx.closePath(); ctx.fill();
    }
    const w = Math.max(1.2, length * 0.045);
    [20, 110, 200, 290].forEach(ang => spike(ang, length, w, strength));
    [65, 155, 245, 335].forEach(ang => spike(ang, length * 0.42, w * 0.6, strength * 0.7));
    ctx.restore();
  }

  function drawStreakPass(ctx, doc, sh, assets, glints) {
    if (doc.look.streak <= 0.01 || !glints.length) return;
    const src = glints[0];
    const maxLen = sh.w * (0.14 + 0.36 * doc.look.streak) * src.strength;
    function reach(dir) {
      for (let d = 4; d < maxLen; d += 8) {
        if (personAlphaAt(doc, sh, assets, src.x + dir * d, src.y) > 0.5) return Math.max(0, d - 32);
      }
      return maxLen;
    }
    const left = Math.max(0, src.x - reach(-1));
    const right = Math.min(sh.w, src.x + reach(1));
    if (right - left < 6) return;
    const sTint = (doc.look.grade === 'WARM' || doc.look.grade === 'FILM') ? [255, 201, 154] : [156, 200, 255];
    ctx.save(); ctx.globalCompositeOperation = 'screen';
    const l = clamp((src.x - left) / (right - left), 0.05, 0.95);
    const strength = (0.55 + 0.45 * doc.look.streak) * src.strength;
    for (const [h, a] of [[10, 0.18], [3.5, 0.55], [1.4, 0.9]]) {
      const lg = ctx.createLinearGradient(left, src.y, right, src.y);
      lg.addColorStop(0, rgbaStr(sTint, 0));
      lg.addColorStop(Math.max(0.001, l * 0.6), rgbaStr(sTint, a * strength * 0.6));
      lg.addColorStop(l, rgbaStr([255, 255, 255], a * strength));
      lg.addColorStop(Math.min(0.999, l + (1 - l) * 0.4), rgbaStr(sTint, a * strength * 0.6));
      lg.addColorStop(1, rgbaStr(sTint, 0));
      ctx.fillStyle = lg;
      ctx.beginPath(); ctx.ellipse((left + right) / 2, src.y, (right - left) / 2, h / 2, 0, 0, Math.PI * 2); ctx.fill();
    }
    ctx.restore();
  }

  // ---- Stickers & Texts ----
  function drawSticker(ctx, st, userStickerImgs, shadowAngleDeg) {
    const base = STICKER_BASE * st.size;
    const uImg = st.kind === 'USER' ? userStickerImgs[st.userId] : null;
    let w = base, h = base;
    if (st.kind === 'USER' && uImg) {
      const k = base / Math.max(uImg.naturalWidth || 1, uImg.naturalHeight || 1);
      w = (uImg.naturalWidth || base) * k; h = (uImg.naturalHeight || base) * k;
    }
    ctx.save(); ctx.translate(st.x, st.y); ctx.rotate(st.turn * Math.PI / 180);
    if (st.mirror) ctx.scale(-1, 1);
    if (st.kind === 'BIRD') {
      const k = w / 240; ctx.scale(k, k);
      ctx.beginPath();
      ctx.moveTo(92, -6); ctx.quadraticCurveTo(70, -18, 56, -16);
      ctx.bezierCurveTo(40, -14, 24, -12, 14, -14); ctx.bezierCurveTo(0, -40, -30, -74, -78, -98);
      ctx.bezierCurveTo(-48, -62, -26, -34, -10, -12); ctx.bezierCurveTo(-30, -8, -52, -10, -70, -22);
      ctx.lineTo(-112, -34); ctx.bezierCurveTo(-88, -8, -72, 0, -58, 4); ctx.lineTo(-108, 30);
      ctx.bezierCurveTo(-80, 24, -56, 18, -36, 14); ctx.lineTo(-10, 10);
      ctx.bezierCurveTo(-26, 34, -52, 66, -86, 86); ctx.bezierCurveTo(-36, 70, -6, 44, 14, 16);
      ctx.bezierCurveTo(30, 14, 50, 12, 60, 8); ctx.quadraticCurveTo(74, 4, 92, -6); ctx.closePath();
      ctx.fillStyle = '#15191F'; ctx.fill();
    } else if (st.kind === 'SPARKLE') {
      const k = w / 240; ctx.scale(k, k);
      const glow = ctx.createRadialGradient(0, 0, 0, 0, 0, 70);
      glow.addColorStop(0, 'rgba(255,244,224,0.55)'); glow.addColorStop(1, 'rgba(255,226,188,0)');
      ctx.fillStyle = glow; ctx.beginPath(); ctx.arc(0, 0, 70, 0, Math.PI * 2); ctx.fill();
      ctx.beginPath();
      for (let i = 0; i < 16; i++) {
        const ang = (i * 360 / 16 - 90) * Math.PI / 180;
        const rad = i % 2 === 1 ? 13 : ((Math.floor(i / 2) % 2 === 0) ? 112 : 58);
        if (i === 0) ctx.moveTo(Math.cos(ang) * rad, Math.sin(ang) * rad); else ctx.lineTo(Math.cos(ang) * rad, Math.sin(ang) * rad);
      }
      ctx.closePath();
      const sg = ctx.createRadialGradient(0, 0, 0, 0, 0, 112);
      sg.addColorStop(0, '#FFFFFF'); sg.addColorStop(0.35, '#FFF6E8'); sg.addColorStop(1, '#FFE0B0');
      ctx.fillStyle = sg; ctx.fill();
      ctx.fillStyle = '#FFFFFF'; ctx.beginPath(); ctx.arc(0, 0, 16, 0, Math.PI * 2); ctx.fill();
    } else if (st.kind === 'USER' && uImg) {
      const a = (shadowAngleDeg - st.turn) * Math.PI / 180, off = 0.05 * Math.max(w, h);
      ctx.shadowColor = 'rgba(0,0,0,0.34)'; ctx.shadowBlur = Math.max(4, 0.04 * Math.max(w, h));
      ctx.shadowOffsetX = Math.cos(a) * off * (st.mirror ? -1 : 1); ctx.shadowOffsetY = Math.sin(a) * off;
      ctx.drawImage(uImg, -w / 2, -h / 2, w, h);
    }
    ctx.restore();
  }

  function resolveTextColor(colorId, coverMainColors) {
    if (colorId === -1) return [255, 255, 255];
    if (colorId === -2) return [16, 18, 22];
    if (colorId === -3) return [255, 200, 87];
    return coverMainColors[colorId] || [255, 255, 255];
  }

  function measureTextItem(ctx, t, coverMainColors) {
    const col = resolveTextColor(t.color, coverMainColors), size = TEXT_BASE * t.size * 0.78;
    let lines = String(t.text || '').split('\n').slice(0, 3);
    let font = '600 ' + size + 'px "Plus Jakarta Sans","Inter",sans-serif', plate = null, strokeCol = null, fillCol = rgbaStr(col, 1);
    if (t.style === 'BOLD') { font = '900 ' + size + 'px "Plus Jakarta Sans","Inter",sans-serif'; lines = lines.map(l => l.toUpperCase()); }
    else if (t.style === 'SERIF') { font = 'italic 700 ' + (size * 1.08) + 'px Georgia,"Times New Roman",serif'; }
    else if (t.style === 'HIGHLIGHT') { font = '900 ' + (size * 0.82) + 'px "Plus Jakarta Sans","Inter",sans-serif'; lines = lines.map(l => l.toUpperCase()); plate = col; fillCol = luminance(col) > 0.45 ? '#101216' : '#FFFFFF'; }
    else if (t.style === 'OUTLINE') { font = '900 ' + size + 'px "Plus Jakarta Sans","Inter",sans-serif'; fillCol = null; strokeCol = rgbaStr(col, 1); }
    ctx.save(); ctx.font = font;
    let maxW = 0; for (const ln of lines) maxW = Math.max(maxW, ctx.measureText(ln).width);
    ctx.restore();
    const lh = size * (t.style === 'SERIF' ? 1.18 : 1.12), pad = plate ? size * 0.32 : 0;
    return { font, lines, lh, width: maxW + pad * 2, height: lh * lines.length + pad * 1.2, plate, fillCol, strokeCol, size };
  }

  function drawTextItem(ctx, t, coverMainColors) {
    const m = measureTextItem(ctx, t, coverMainColors);
    ctx.save(); ctx.translate(t.x, t.y); ctx.rotate(t.turn * Math.PI / 180);
    ctx.font = m.font; ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
    if (m.plate) {
      const r = m.size * 0.24;
      ctx.save(); ctx.shadowColor = 'rgba(0,0,0,0.32)'; ctx.shadowBlur = r; ctx.shadowOffsetY = r * 0.3;
      rrPath(ctx, -m.width / 2, -m.height / 2, m.width, m.height, r); ctx.fillStyle = rgbaStr(m.plate, 1); ctx.fill(); ctx.restore();
    }
    const startY = -((m.lines.length - 1) * m.lh) / 2;
    for (let i = 0; i < m.lines.length; i++) {
      const ly = startY + i * m.lh;
      if (m.strokeCol) { ctx.strokeStyle = m.strokeCol; ctx.lineWidth = 5; ctx.lineJoin = 'round'; ctx.strokeText(m.lines[i], 0, ly); }
      if (m.fillCol) {
        if (!m.plate) { ctx.shadowColor = 'rgba(0,0,0,0.42)'; ctx.shadowBlur = m.size * 0.14; ctx.shadowOffsetY = m.size * 0.04; }
        ctx.fillStyle = m.fillCol; ctx.fillText(m.lines[i], 0, ly);
      }
    }
    ctx.restore();
  }

  // ---- LUT Grade + KeyLight + Vignette + Bottom Band + Grain ----
  const lutCache = {};
  function getGradeLut(grade) {
    if (lutCache[grade]) return lutCache[grade];
    const params = { ORIGINAL: [0, 1], WARM: [0.20, 0.97], COOL: [0.16, 0.93], NEON: [0.30, 1.06], FILM: [0.06, 0.86] }[grade] || [0, 1];
    const contrast = params[0], sat = params[1];
    const r = new Float32Array(256), g = new Float32Array(256), b = new Float32Array(256);
    for (let i = 0; i < 256; i++) {
      const x = i / 255, ss = x * x * (3 - 2 * x);
      let y = x + contrast * 1.6 * (ss - x), yr = y, yg = y, yb = y;
      const hi = x * x, lo = (1 - x) * (1 - x);
      if (grade === 'WARM') { yr += 0.05 * hi; yg += 0.015 * hi; yb -= 0.045 * hi; }
      else if (grade === 'COOL') { yr -= 0.035 * hi; yb += 0.055 * hi; }
      else if (grade === 'NEON') { yr += 0.045 * lo; yb += 0.085 * lo; yg -= 0.02 * lo; }
      else if (grade === 'FILM') { y = 0.05 + 0.92 * y; yr = y; yg = y + 0.015 * lo; yb = y - 0.005 * lo; }
      r[i] = yr; g[i] = yg; b[i] = yb;
    }
    lutCache[grade] = { r, g, b, sat };
    return lutCache[grade];
  }

  function applyGradeAndGrain(canvas, doc, sh, outScale) {
    const w = canvas.width, h = canvas.height;
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    let imgData;
    try { imgData = ctx.getImageData(0, 0, w, h); } catch (e) { return; }
    const data = imgData.data, l = getGradeLut(doc.look.grade), sat = l.sat, isCurve = doc.look.grade !== 'ORIGINAL';
    const a = doc.glass.shadowDirection * Math.PI / 180, lx = -Math.cos(a), ly = -Math.sin(a);
    const halfDiag = 0.5 * Math.sqrt(sh.w * sh.w + sh.h * sh.h), ev = 0.42 * doc.look.keyLight;
    const stepGain = Math.pow(2, ev * lx / halfDiag / outScale);
    const vigTable = new Float32Array(1025);
    for (let i = 0; i <= 1024; i++) vigTable[i] = Math.pow(2, -0.84 * doc.vignette * Math.pow(i / 1024, 1.35));
    const cx = w / 2, cy = h / 2, bandStartPx = shapeBandStart(sh) * outScale;
    const grainAmp = doc.look.grain > 0.01 ? 15 * doc.look.grain : 0;

    for (let y = 0; y < h; y++) {
      const py = y / outScale;
      let gain = Math.pow(2, ev * ((0 - sh.w / 2) * lx + (py - sh.h / 2) * ly) / halfDiag);
      const bt = y >= bandStartPx ? clamp((y - bandStartPx) / Math.max(1, h - bandStartPx), 0, 1) : 0;
      const band = 1 - 0.16 * (bt * bt * (3 - 2 * bt));
      const dy = (y - cy) / cy, dy2 = dy * dy, rowOff = y * w * 4, yTerm = Math.imul(y, 668265263);
      for (let x = 0; x < w; x++) {
        const idx = rowOff + x * 4;
        let rr, gg, bb;
        if (isCurve) {
          rr = l.r[data[idx]]; gg = l.g[data[idx + 1]]; bb = l.b[data[idx + 2]];
          if (sat !== 1) {
            const lum = 0.2126 * rr + 0.7152 * gg + 0.0722 * bb;
            rr = lum + sat * (rr - lum); gg = lum + sat * (gg - lum); bb = lum + sat * (bb - lum);
          }
        } else { rr = data[idx] / 255; gg = data[idx + 1] / 255; bb = data[idx + 2] / 255; }
        const dx = (x - cx) / cx, rn = Math.min(1, (dx * dx + dy2) * 0.5);
        const m = gain * band * vigTable[(rn * 1024) | 0] * 255;
        let n = 0;
        if (grainAmp > 0) {
          let hsh = (Math.imul(x, 374761393) + yTerm) | 0;
          hsh = Math.imul(hsh ^ (hsh >>> 13), 1274126177) | 0;
          hsh = hsh ^ (hsh >>> 16);
          n = (((hsh & 0xFFFF) / 32767.5) - 1) * grainAmp;
        }
        data[idx]     = clamp((rr * m + n + 0.5) | 0, 0, 255);
        data[idx + 1] = clamp((gg * m + n + 0.5) | 0, 0, 255);
        data[idx + 2] = clamp((bb * m + n + 0.5) | 0, 0, 255);
        gain *= stepGain;
      }
    }
    ctx.putImageData(imgData, 0, 0);
  }

  function applyBloom(canvas, glow, outScale) {
    if (glow <= 0.01) return;
    const sw = Math.max(24, Math.round(canvas.width / 4)), sh = Math.max(24, Math.round(canvas.height / 4));
    const small = document.createElement('canvas');
    small.width = sw; small.height = sh;
    const sctx = small.getContext('2d', { willReadFrequently: true });
    sctx.drawImage(canvas, 0, 0, sw, sh);
    try {
      const id = sctx.getImageData(0, 0, sw, sh), d = id.data;
      let any = false;
      for (let i = 0; i < d.length; i += 4) {
        const lum = (0.2126 * d[i] + 0.7152 * d[i + 1] + 0.0722 * d[i + 2]) / 255;
        const t = clamp((lum - 0.84) / 0.16, 0, 1);
        if (t > 0) any = true;
        const v = t * 255;
        d[i] = Math.round(v); d[i + 1] = Math.round(v * 0.78); d[i + 2] = Math.round(v * 0.60); d[i + 3] = 255;
      }
      if (!any) return;
      sctx.putImageData(id, 0, 0);
    } catch (e) { return; }
    const ctx = canvas.getContext('2d');
    ctx.save(); ctx.globalCompositeOperation = 'screen';
    if ('filter' in ctx) ctx.filter = 'blur(' + Math.max(3, Math.round(14 * outScale)) + 'px)';
    ctx.globalAlpha = clamp(glow * 0.72, 0, 0.85);
    ctx.drawImage(small, 0, 0, canvas.width, canvas.height);
    if ('filter' in ctx) ctx.filter = 'none';
    ctx.restore();
  }

  function drawWatermark(ctx, doc, sh) {
    if (!doc.watermarkEnabled) return;
    const cy = sh.h - shapeMarkBand(sh) * 0.46;
    const labels = { SPOTIFY: 'Spotify', APPLE_MUSIC: 'Apple Music', SOUNDCLOUD: 'SoundCloud', AUVALYS: 'STUDIOS · Auvalys', CUSTOM: (doc.watermarkCustomText || 'STUDIOS').trim() || 'STUDIOS' };
    ctx.save();
    ctx.fillStyle = 'rgba(245,247,250,0.82)'; ctx.font = '700 32px "Plus Jakarta Sans","Inter",sans-serif';
    ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
    ctx.shadowColor = 'rgba(0,0,0,0.45)'; ctx.shadowBlur = 10;
    ctx.fillText(labels[doc.watermarkStyle] || 'STUDIOS', sh.w / 2, cy);
    ctx.restore();
  }

  function drawSelectionOverlay(ctx, doc, selection, coverMainColors) {
    if (!selection) return;
    ctx.save(); ctx.strokeStyle = 'rgba(255,255,255,0.92)'; ctx.lineWidth = 4; ctx.setLineDash([14, 10]);
    if (selection.type === 'card') {
      const card = doc.cards[selection.index];
      if (card) {
        ctx.translate(card.x, card.y); ctx.rotate(card.turn * Math.PI / 180);
        const w = CARD_W * card.scale, h = CARD_H * card.scale, r = (18 + 60 * doc.glass.corners) * card.scale;
        rrPath(ctx, -w / 2 - 8, -h / 2 - 8, w + 16, h + 16, r + 6); ctx.stroke();
      }
    } else if (selection.type === 'sticker') {
      const st = doc.stickers.find(s => s.uid === selection.uid);
      if (st) {
        const base = STICKER_BASE * st.size;
        ctx.translate(st.x, st.y); ctx.rotate(st.turn * Math.PI / 180);
        rrPath(ctx, -base / 2 - 10, -base / 2 - 10, base + 20, base + 20, 18); ctx.stroke();
      }
    } else if (selection.type === 'text') {
      const t = doc.texts.find(x => x.uid === selection.uid);
      if (t) {
        const m = measureTextItem(ctx, t, coverMainColors);
        ctx.translate(t.x, t.y); ctx.rotate(t.turn * Math.PI / 180);
        rrPath(ctx, -m.width / 2 - 16, -m.height / 2 - 12, m.width + 32, m.height + 24, 16); ctx.stroke();
      }
    }
    ctx.restore();
  }

  // ---- Smart Culling & Offscreen Background Cache (60fps drag/pinch) ----
  const bgCache = { canvas: null, key: '' };
  let objCacheUid = 0;
  const objUidMap = new WeakMap();
  function getObjUid(obj) {
    if (!obj) return 0;
    let id = objUidMap.get(obj);
    if (!id) { id = ++objCacheUid; objUidMap.set(obj, id); }
    return id;
  }
  function isRectVisible(cx, cy, halfW, halfH, shW, shH, margin) {
    const m = margin || 140;
    return (cx + halfW + m >= 0) && (cx - halfW - m <= shW) && (cy + halfH + m >= 0) && (cy - halfH - m <= shH);
  }

  // ---- Master Render Pipeline (Exact PosterScene.kt Order) ----
  function renderPosterToCanvas(targetCanvas, doc, assets, options) {
    const opts = options || {};
    const sh = POSTER_SHAPES[doc.shape] || POSTER_SHAPES.R9x16;
    const outScale = opts.outScale || 0.36;
    const motionPhase = typeof opts.motionPhase === 'number' ? opts.motionPhase : null;
    const ow = Math.max(1, Math.round(sh.w * outScale));
    const oh = Math.max(1, Math.round(sh.h * outScale));
    if (targetCanvas.width !== ow || targetCanvas.height !== oh) {
      targetCanvas.width = ow;
      targetCanvas.height = oh;
    }

    const coverImgs = doc.songs.map(s => assets.covers[s.id] || null);
    const coverColors = extractCoverColors(coverImgs);

    // 1. Background (+ Card Light Gels) — cached offscreen during preview so card/sticker/text drag & pinch skips re-blurring
    const p = doc.photo;
    const bgKey = [
      doc.shape, doc.background, outScale.toFixed(3),
      getObjUid(assets.photoImg),
      coverImgs.map(getObjUid).join(','),
      p.zoom.toFixed(3), Math.round(p.panX), Math.round(p.panY), p.rotation, p.mirror ? 1 : 0,
      p.dim.toFixed(3), p.blur.toFixed(3), p.cardLight.toFixed(3), p.lightColor, p.enhance || 'OFF',
    ].join(';');

    let bgCanvas;
    if (outScale < 0.99) {
      if (!bgCache.canvas) bgCache.canvas = document.createElement('canvas');
      if (bgCache.key !== bgKey || bgCache.canvas.width !== ow || bgCache.canvas.height !== oh) {
        bgCache.canvas.width = ow; bgCache.canvas.height = oh;
        const bgCtx = bgCache.canvas.getContext('2d');
        bgCtx.save();
        bgCtx.scale(outScale, outScale);
        drawBackdrop(bgCtx, doc, sh, coverColors, coverImgs, assets.photoImg || null, outScale);
        bgCtx.restore();
        bgCache.key = bgKey;
      }
      bgCanvas = bgCache.canvas;
    } else {
      bgCanvas = document.createElement('canvas');
      bgCanvas.width = ow; bgCanvas.height = oh;
      const bgCtx = bgCanvas.getContext('2d');
      bgCtx.scale(outScale, outScale);
      drawBackdrop(bgCtx, doc, sh, coverColors, coverImgs, assets.photoImg || null, outScale);
    }

    const ctx = targetCanvas.getContext('2d');
    ctx.save();
    ctx.clearRect(0, 0, ow, oh);
    ctx.drawImage(bgCanvas, 0, 0);
    ctx.scale(outScale, outScale);

    // Prepare card coverage canvas if person depth cutout is active
    const hasCutout = Boolean(assets.photoImg && assets.cutout && assets.cutout.personCanvas);
    let covCanvas = null, covCtx = null;
    if (hasCutout && doc.cards.length > 0) {
      covCanvas = document.createElement('canvas');
      covCanvas.width = ow; covCanvas.height = oh;
      covCtx = covCanvas.getContext('2d');
      covCtx.scale(outScale, outScale);
    }

    // 2. Cards (with optional gentle MotionPose float + light sweep)
    for (let i = 0; i < doc.cards.length; i++) {
      const song = doc.songs[i];
      if (!song) continue;
      let card = doc.cards[i];
      let sweep = -1;
      if (motionPhase !== null) {
        const ph = motionPhase * Math.PI * 2 + i * 1.15;
        card = Object.assign({}, card, {
          x: card.x + Math.sin(ph * 0.7) * 8,
          y: card.y + Math.cos(ph) * 14,
          turn: card.turn + Math.sin(ph * 0.8) * 1.4,
          tiltSide: card.tiltSide + Math.cos(ph * 0.6) * 2.5,
        });
        sweep = ((motionPhase * 1.4 + i * 0.22) % 1.6) - 0.3;
      }
      const tintRgb = coverColors.main[i] || [111, 156, 200];
      drawLiquidGlassCard(ctx, covCtx, bgCanvas, card, doc.glass, song, coverImgs[i], tintRgb, doc.look.rim, outScale, sweep);
    }

    // 3. Person Shadow on Cards ONLY (exact PosterScene.kt step 3!)
    if (hasCutout && covCanvas) {
      drawPersonShadowOnCards(ctx, covCanvas, doc, sh, assets, outScale);
    }

    // 4. Glints behind person -> Foreground Person Cut-Out -> Glints on person
    const glints = computeGlints(doc, sh, assets);
    const tintHex = doc.look.grade === 'COOL' ? '#CFE4FF' : doc.look.grade === 'NEON' ? '#E6D2FF' : doc.look.grade === 'ORIGINAL' ? '#FFF3E2' : '#FFE2BC';
    const glintRgb = hexToRgb(tintHex);
    const sp = doc.look.sparkle;
    if (sp > 0.01) {
      for (const gl of glints) if (!gl.onPerson) drawGlint(ctx, gl.x, gl.y, gl.length, glintRgb, gl.strength * clamp(sp * 1.4, 0.2, 1));
    }

    if (hasCutout) {
      drawForegroundPerson(ctx, doc, sh, assets, outScale);
    }

    if (sp > 0.01) {
      for (const gl of glints) if (gl.onPerson) drawGlint(ctx, gl.x, gl.y, gl.length, glintRgb, gl.strength * clamp(sp * 1.4, 0.2, 1));
    }

    // 5. Stickers & Texts (with viewport bounds culling)
    for (let i = 0; i < doc.stickers.length; i++) {
      const st = doc.stickers[i];
      const half = STICKER_BASE * st.size * 0.75;
      if (!isRectVisible(st.x, st.y, half, half, sh.w, sh.h, 80)) continue;
      drawSticker(ctx, st, assets.userStickers || {}, doc.glass.shadowDirection);
    }
    for (let i = 0; i < doc.texts.length; i++) {
      const tx = doc.texts[i];
      const half = TEXT_BASE * tx.size * 3.5;
      if (!isRectVisible(tx.x, tx.y, half, half, sh.w, sh.h, 120)) continue;
      drawTextItem(ctx, tx, coverColors.main);
    }

    ctx.restore();

    // 6. Colour Grade + KeyLight + Vignette + Band + Grain
    applyGradeAndGrain(targetCanvas, doc, sh, outScale);

    // 7. Warm Bloom
    applyBloom(targetCanvas, doc.look.glow, outScale);

    // 8. Anamorphic Lens Streak + Watermark + Selection Overlay
    ctx.save();
    ctx.scale(outScale, outScale);
    drawStreakPass(ctx, doc, sh, assets, glints);
    drawWatermark(ctx, doc, sh);
    if (opts.selection) drawSelectionOverlay(ctx, doc, opts.selection, coverColors.main);
    ctx.restore();

    return coverColors;
  }

  function hitTestPoster(doc, px, py, coverMainColors) {
    const tmpCv = document.createElement('canvas');
    const tmpCtx = tmpCv.getContext('2d');
    for (let i = doc.texts.length - 1; i >= 0; i--) {
      const t = doc.texts[i], m = measureTextItem(tmpCtx, t, coverMainColors || []);
      const dx = px - t.x, dy = py - t.y, a = -t.turn * Math.PI / 180;
      const lx = dx * Math.cos(a) - dy * Math.sin(a), ly = dx * Math.sin(a) + dy * Math.cos(a);
      if (Math.abs(lx) <= m.width / 2 + 24 && Math.abs(ly) <= m.height / 2 + 24) return { type: 'text', uid: t.uid };
    }
    for (let i = doc.stickers.length - 1; i >= 0; i--) {
      const s = doc.stickers[i], half = (STICKER_BASE * s.size) / 2 + 16;
      if (Math.abs(px - s.x) <= half && Math.abs(py - s.y) <= half) return { type: 'sticker', uid: s.uid };
    }
    for (let i = doc.cards.length - 1; i >= 0; i--) {
      const c = doc.cards[i], dx = px - c.x, dy = py - c.y, a = -c.turn * Math.PI / 180;
      const lx = dx * Math.cos(a) - dy * Math.sin(a), ly = dx * Math.sin(a) + dy * Math.cos(a);
      if (Math.abs(lx) <= (CARD_W * c.scale) / 2 && Math.abs(ly) <= (CARD_H * c.scale) / 2) return { type: 'card', index: i };
    }
    return null;
  }

  global.StudiosPosterEngine = {
    CARD_W, CARD_H, MAX_SONGS, MAX_STICKERS, MAX_TEXTS,
    POSTER_SHAPES, GLASS_PRESETS, LOOK_PRESETS, LIGHT_COLORS,
    createDefaultDoc, arrangeCards, changeDocShape,
    renderPosterToCanvas, hitTestPoster, extractCoverColors,
    detectPersonDepth,
    rgbToHex: (rgb) => '#' + rgb.map(v => clamp(v, 0, 255).toString(16).padStart(2, '0')).join(''),
  };
})(typeof window !== 'undefined' ? window : globalThis);
