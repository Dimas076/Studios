/* =========================================================================
   STUDIOS POSTER STUDIO UI — 1:1 APK INTERFACE & INTERACTION CONTROLLER
   Exact flow from PosterScreens.kt & PosterPanels.kt
   ========================================================================= */
(function (global) {
  'use strict';

  const DEFAULT_SEARCH_TERMS = ['The Weeknd', 'Frank Ocean', 'Billie Eilish', 'SZA', 'Joji'];
  const FALLBACK_SONGS = [
    { id: 'fallback-1', title: 'Blinding Lights', artist: 'The Weeknd', coverUrl: null, durationSec: 200 },
    { id: 'fallback-2', title: 'Nights', artist: 'Frank Ocean', coverUrl: null, durationSec: 307 },
    { id: 'fallback-3', title: 'BIRDS OF A FEATHER', artist: 'Billie Eilish', coverUrl: null, durationSec: 210 },
    { id: 'fallback-4', title: 'Snooze', artist: 'SZA', coverUrl: null, durationSec: 202 },
    { id: 'fallback-5', title: 'Glimpse of Us', artist: 'Joji', coverUrl: null, durationSec: 233 },
    { id: 'fallback-6', title: 'After Hours', artist: 'The Weeknd', coverUrl: null, durationSec: 361 },
  ];

  const TABS = [
    { key: 'PHOTO',      label: 'Photo' },
    { key: 'CARD',       label: 'Card' },
    { key: 'STYLE',      label: 'Card style' },
    { key: 'BACKGROUND', label: 'Background style' },
    { key: 'EFFECTS',    label: 'Effects' },
    { key: 'TEXT',       label: 'Text' },
    { key: 'STICKERS',   label: 'Stickers' },
    { key: 'SONGS',      label: 'Songs' },
    { key: 'EXPORT',     label: 'Export' },
  ];

  function uid() {
    return 'u' + Math.random().toString(36).slice(2, 9);
  }

  function cloneDoc(d) {
    return JSON.parse(JSON.stringify(d));
  }

  function pct(v) { return Math.round(v * 100) + '%'; }
  function deg(v) { return Math.round(v) + '°'; }

  function initPosterStudio(opts) {
    const E = global.StudiosPosterEngine;
    if (!E) return null;

    const config = Object.assign({
      isStandalonePage: false,
      onExit: null,
      apiSearchUrl: null,
      coverProxyUrl: null,
    }, opts || {});

    const root = document.getElementById('posterStudioPage');
    const curtain = document.getElementById('posterTransitionCurtain');
    if (!root) return null;

    const state = {
      open: Boolean(config.isStandalonePage),
      stage: 'PICKER', // 'PICKER' | 'EDITOR'
      tab: 'PHOTO',
      fullscreen: false,
      searchQuery: '',
      searching: false,
      searchResults: [],
      songLibrary: FALLBACK_SONGS.slice(),
      pickedIds: [],
      doc: null,
      undoStack: [],
      selection: null,
      coverMainColors: [[111, 156, 200]],
      assets: {
        covers: {},
        photoImg: null,
        cutout: null,
        userStickers: {},
        userStickerList: [],
      },
      cutoutRunning: false,
      cutoutProgress: 0,
      motionPlaying: false,
      sheetOpen: false,
      exportJob: { status: 'IDLE', progress: 0, output: 'VIDEO', blobUrl: null, blob: null, filename: '', mime: '' },
      modal: null, // { type: 'text' | 'addSong', editingUid?: string, value?: string }
      modalSearchResults: [],
      modalSearching: false,
    };

    let renderRaf = null;
    let dragInfo = null;
    let toastTimer = null;
    let isInteracting = false;
    let settleTimer = null;
    let motionRaf = null;
    let motionStartTs = 0;
    let cutoutJobId = 0;
    let activeExportCancel = null;

    // ---- Song Search (Next.js API or direct browser iTunes Search API) ----
    async function searchSongsLive(query) {
      const q = (query || '').trim();
      if (q.length < 1) return [];
      // 1. Try Next.js server route if configured
      if (config.apiSearchUrl) {
        try {
          const res = await fetch(config.apiSearchUrl + '?q=' + encodeURIComponent(q));
          if (res.ok) {
            const data = await res.json();
            if (Array.isArray(data.songs) && data.songs.length > 0) return data.songs;
          }
        } catch (e) { /* fallback to iTunes */ }
      }
      // 2. Direct browser iTunes Search API (official high-res 600x600 artwork + CORS enabled)
      try {
        const url = 'https://itunes.apple.com/search?term=' + encodeURIComponent(q) + '&media=music&entity=song&limit=24';
        const res = await fetch(url);
        if (res.ok) {
          const data = await res.json();
          const list = (data.results || []).map(item => ({
            id: 'it-' + item.trackId,
            title: item.trackName || 'Untitled',
            artist: item.artistName || 'Unknown Artist',
            coverUrl: item.artworkUrl100 ? item.artworkUrl100.replace('100x100bb', '600x600bb') : null,
            previewUrl: item.previewUrl || null,
            durationSec: item.trackTimeMillis ? Math.round(item.trackTimeMillis / 1000) : 200,
          }));
          if (list.length > 0) return list;
        }
      } catch (e) { /* fallback */ }
      return FALLBACK_SONGS.filter(s =>
        s.title.toLowerCase().includes(q.toLowerCase()) || s.artist.toLowerCase().includes(q.toLowerCase())
      );
    }

    function loadCoverImage(song) {
      if (!song || !song.coverUrl || state.assets.covers[song.id]) return;
      const img = new Image();
      img.crossOrigin = 'anonymous';
      const src = config.coverProxyUrl
        ? (config.coverProxyUrl + '?url=' + encodeURIComponent(song.coverUrl))
        : song.coverUrl;
      img.onload = () => {
        state.assets.covers[song.id] = img;
        scheduleRender();
      };
      img.onerror = () => {
        // Retry without crossOrigin only for display if needed
        const img2 = new Image();
        img2.onload = () => {
          state.assets.covers[song.id] = img2;
          scheduleRender();
        };
        img2.src = song.coverUrl;
      };
      img.src = src;
    }

    function showToast(msg) {
      let t = document.getElementById('psToast');
      if (!t) {
        t = document.createElement('div');
        t.id = 'psToast';
        t.className = 'ps-toast';
        document.body.appendChild(t);
      }
      t.textContent = msg;
      t.classList.add('is-show');
      clearTimeout(toastTimer);
      toastTimer = setTimeout(() => t.classList.remove('is-show'), 2200);
    }

    // ---- Undo & Doc Mutators ----
    function pushUndo() {
      if (!state.doc) return;
      state.undoStack.push(cloneDoc(state.doc));
      if (state.undoStack.length > 30) state.undoStack.shift();
    }

    function commitChange(mutator, skipUndo) {
      if (!state.doc) return;
      if (!skipUndo) pushUndo();
      mutator(state.doc);
      scheduleRender();
      renderPanelOnly();
      updateTitlebarState();
    }

    function markInteracting() {
      isInteracting = true;
      clearTimeout(settleTimer);
      settleTimer = setTimeout(() => {
        isInteracting = false;
        if (state.open && state.stage === 'EDITOR' && !state.motionPlaying) {
          scheduleRender();
        }
      }, 240);
    }

    function liveChange(mutator) {
      if (!state.doc) return;
      markInteracting();
      mutator(state.doc);
      scheduleRender();
    }

    function updateCutoutPill() {
      const pill = document.getElementById('psCutoutPill');
      const txt = document.getElementById('psCutoutPillText');
      if (!pill) return;
      if (state.cutoutRunning) {
        pill.classList.add('is-show');
        if (txt) txt.textContent = 'Removing background… ' + Math.round(state.cutoutProgress) + '%';
      } else {
        pill.classList.remove('is-show');
      }
    }

    async function runPersonDepthCutout(img) {
      if (!img || typeof E.detectPersonDepth !== 'function') return;
      const jobId = ++cutoutJobId;
      state.cutoutRunning = true;
      state.cutoutProgress = 4;
      updateCutoutPill();
      renderPanelOnly();
      try {
        const result = await E.detectPersonDepth(img, (pctVal) => {
          if (jobId !== cutoutJobId) return;
          state.cutoutProgress = Math.max(0, Math.min(100, pctVal || 0));
          updateCutoutPill();
        });
        if (jobId !== cutoutJobId) return;
        state.cutoutRunning = false;
        updateCutoutPill();
        if (result && result.personCanvas) {
          state.assets.cutout = result;
          showToast('Person depth active — cards sit behind subject');
        } else {
          state.assets.cutout = null;
          showToast('No person detected — showing full photo');
        }
        scheduleRender();
        renderPanelOnly();
        updateTitlebarState();
      } catch (err) {
        if (jobId !== cutoutJobId) return;
        state.cutoutRunning = false;
        updateCutoutPill();
        renderPanelOnly();
      }
    }

    function syncPlayButtonsUi() {
      const fab = document.getElementById('psCanvasPlayFab');
      if (fab) {
        fab.innerHTML = state.motionPlaying
          ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="4" width="4" height="16" rx="1"></rect><rect x="14" y="4" width="4" height="16" rx="1"></rect></svg>'
          : '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><polygon points="7 4 20 12 7 20 7 4"></polygon></svg>';
      }
    }

    function stopMotionLoop() {
      state.motionPlaying = false;
      if (motionRaf) {
        cancelAnimationFrame(motionRaf);
        motionRaf = null;
      }
      syncPlayButtonsUi();
    }

    function toggleMotionLoop() {
      if (state.motionPlaying) {
        stopMotionLoop();
        scheduleRender();
        return;
      }
      state.motionPlaying = true;
      motionStartTs = performance.now();
      syncPlayButtonsUi();
      const tick = (now) => {
        if (!state.motionPlaying || !state.open || state.stage !== 'EDITOR') {
          stopMotionLoop();
          return;
        }
        // Visibility culling: skip rendering while browser tab is hidden or share sheet is actively encoding
        if (!document.hidden && state.exportJob.status !== 'RUNNING') {
          const phase = ((now - motionStartTs) % 6000) / 6000;
          const cv = document.getElementById('posterPreviewCanvas');
          if (cv && state.doc) {
            const sh = E.POSTER_SHAPES[state.doc.shape] || E.POSTER_SHAPES.R9x16;
            E.renderPosterToCanvas(cv, state.doc, state.assets, {
              outScale: 0.26,
              selection: null,
              motionPhase: phase,
            });
            fitPreviewCanvasCss(cv, sh);
          }
        }
        motionRaf = requestAnimationFrame(tick);
      };
      motionRaf = requestAnimationFrame(tick);
    }

    function undo() {
      if (!state.undoStack.length) return;
      state.doc = state.undoStack.pop();
      state.selection = null;
      scheduleRender();
      renderPanelOnly();
      updateTitlebarState();
    }

    function shuffleDesign() {
      if (!state.doc) return;
      pushUndo();
      const arrs = ['ORBIT', 'STACK', 'ROW', 'COLUMN', 'COLLAGE', 'ONE_LARGE'];
      const glassKeys = Object.keys(E.GLASS_PRESETS);
      const lookKeys = Object.keys(E.LOOK_PRESETS);
      const bgs = state.assets.photoImg ? ['ORIGINAL', 'BLURRED_COVER', 'GRADIENT'] : ['ORIGINAL', 'BLURRED_COVER', 'GRADIENT', 'PLAIN'];
      const nextArr = arrs[Math.floor(Math.random() * arrs.length)];
      const nextGlass = E.GLASS_PRESETS[glassKeys[Math.floor(Math.random() * glassKeys.length)]];
      const nextLook = E.LOOK_PRESETS[lookKeys[Math.floor(Math.random() * lookKeys.length)]].look;
      state.doc.arrangement = nextArr;
      state.doc.cards = E.arrangeCards(nextArr, state.doc.songs.length, E.POSTER_SHAPES[state.doc.shape]);
      state.doc.glass.frost = nextGlass.frost;
      state.doc.glass.opacity = nextGlass.opacity;
      state.doc.glass.reflection = nextGlass.reflection;
      state.doc.look = Object.assign({}, nextLook);
      state.doc.background = bgs[Math.floor(Math.random() * bgs.length)];
      scheduleRender();
      renderPanelOnly();
      updateTitlebarState();
      showToast('Design shuffled');
    }

    function exportPoster() {
      if (!state.doc) return;
      const sh = E.POSTER_SHAPES[state.doc.shape] || E.POSTER_SHAPES.R9x16;
      const expCanvas = document.createElement('canvas');
      E.renderPosterToCanvas(expCanvas, state.doc, state.assets, { outScale: 1.0, selection: null });
      const isJpg = state.doc.format === 'JPEG';
      const mime = isJpg ? 'image/jpeg' : 'image/png';
      const ext = isJpg ? 'jpg' : 'png';
      const quality = isJpg ? (state.doc.jpegQuality / 100) : 1;
      try {
        const dataUrl = expCanvas.toDataURL(mime, quality);
        const a = document.createElement('a');
        a.href = dataUrl;
        a.download = 'STUDIOS-Poster-' + sh.ratio.replace(':', 'x') + '-' + Date.now() + '.' + ext;
        document.body.appendChild(a);
        a.click();
        a.remove();
        showToast('Poster saved (' + sh.w + ' × ' + sh.h + ' ' + state.doc.format + ')');
      } catch (e) {
        showToast('Cover CORS prevented export — try another photo or cover');
      }
    }

    // ---- Canvas Render Loop (Low-Resolution Preview First, Full 1.0x on Save) ----
    function scheduleRender() {
      if (renderRaf) return;
      renderRaf = requestAnimationFrame(() => {
        renderRaf = null;
        const cv = document.getElementById('posterPreviewCanvas');
        if (!cv || !state.doc) return;
        const sh = E.POSTER_SHAPES[state.doc.shape] || E.POSTER_SHAPES.R9x16;
        // Fast low-res preview: 0.26x while dragging/sliding, settles to 0.38x idle (1.0x native only on Save)
        const outScale = (isInteracting || dragInfo || state.motionPlaying)
          ? 0.26
          : (sh.w > 1400 ? 0.34 : 0.38);
        const colors = E.renderPosterToCanvas(cv, state.doc, state.assets, {
          outScale,
          selection: state.selection,
        });
        if (colors && colors.main) state.coverMainColors = colors.main;
        fitPreviewCanvasCss(cv, sh);
      });
    }

    function fitPreviewCanvasCss(cv, sh) {
      const area = cv.closest('.ps-canvas-area');
      if (!area) return;
      const aw = Math.max(120, area.clientWidth - 28);
      const ah = Math.max(120, area.clientHeight - 28);
      const ratio = sh.w / sh.h;
      let dw = aw, dh = aw / ratio;
      if (dh > ah) { dh = ah; dw = ah * ratio; }
      cv.style.width = Math.round(dw) + 'px';
      cv.style.height = Math.round(dh) + 'px';
    }

    // ---- Direct Canvas Pointer Gestures (1-Finger Drag + 2-Finger Pinch/Rotate + Wheel Zoom in Normal & Fullscreen) ----
    function bindCanvasPointerEvents() {
      const cv = document.getElementById('posterPreviewCanvas');
      if (!cv || cv.dataset.bound) return;
      cv.dataset.bound = '1';

      const activePointers = new Map();
      let pinchInfo = null;

      function toPosterCoords(ev) {
        const rect = cv.getBoundingClientRect();
        const sh = E.POSTER_SHAPES[state.doc.shape];
        return {
          x: ((ev.clientX - rect.left) / rect.width) * sh.w,
          y: ((ev.clientY - rect.top) / rect.height) * sh.h,
        };
      }

      function clampVal(v, lo, hi) { return v < lo ? lo : v > hi ? hi : v; }

      function getPinchMetrics() {
        const pts = Array.from(activePointers.values());
        if (pts.length < 2) return null;
        const a = pts[0], b = pts[1];
        const dx = b.x - a.x, dy = b.y - a.y;
        return {
          dist: Math.max(8, Math.hypot(dx, dy)),
          angle: Math.atan2(dy, dx) * 180 / Math.PI,
          mx: (a.x + b.x) * 0.5,
          my: (a.y + b.y) * 0.5,
        };
      }

      function startPinch() {
        const m = getPinchMetrics();
        if (!m || !state.doc) return;
        dragInfo = null;
        // Pick target: active selection, or item under midpoint, or background photo
        let target = state.selection;
        if (!target) {
          const hitMid = E.hitTestPoster(state.doc, m.mx, m.my, state.coverMainColors);
          if (hitMid) {
            target = hitMid;
            state.selection = hitMid;
          }
        }
        pushUndo();
        if (target && target.type === 'card' && state.doc.cards[target.index]) {
          const c = state.doc.cards[target.index];
          pinchInfo = {
            mode: 'card', index: target.index,
            startDist: m.dist, startAngle: m.angle, startMx: m.mx, startMy: m.my,
            origScale: c.scale, origTurn: c.turn, origX: c.x, origY: c.y,
          };
        } else if (target && target.type === 'sticker') {
          const s = state.doc.stickers.find(x => x.uid === target.uid);
          if (s) {
            pinchInfo = {
              mode: 'sticker', uid: s.uid,
              startDist: m.dist, startAngle: m.angle, startMx: m.mx, startMy: m.my,
              origScale: s.size, origTurn: s.turn, origX: s.x, origY: s.y,
            };
          }
        } else if (target && target.type === 'text') {
          const t = state.doc.texts.find(x => x.uid === target.uid);
          if (t) {
            pinchInfo = {
              mode: 'text', uid: t.uid,
              startDist: m.dist, startAngle: m.angle, startMx: m.mx, startMy: m.my,
              origScale: t.size, origTurn: t.turn, origX: t.x, origY: t.y,
            };
          }
        } else if (state.assets.photoImg) {
          pinchInfo = {
            mode: 'photo',
            startDist: m.dist, startAngle: m.angle, startMx: m.mx, startMy: m.my,
            origZoom: state.doc.photo.zoom, origX: state.doc.photo.panX, origY: state.doc.photo.panY,
          };
        } else if (state.doc.cards.length > 0) {
          // If no photo is loaded and nothing selected, pinch scales card #0 cleanly
          const c = state.doc.cards[0];
          state.selection = { type: 'card', index: 0 };
          pinchInfo = {
            mode: 'card', index: 0,
            startDist: m.dist, startAngle: m.angle, startMx: m.mx, startMy: m.my,
            origScale: c.scale, origTurn: c.turn, origX: c.x, origY: c.y,
          };
        }
      }

      cv.addEventListener('pointerdown', (ev) => {
        if (!state.doc) return;
        try { cv.setPointerCapture(ev.pointerId); } catch (e) {}
        const pt = toPosterCoords(ev);
        activePointers.set(ev.pointerId, pt);

        if (activePointers.size >= 2) {
          startPinch();
          scheduleRender();
          return;
        }

        const hit = E.hitTestPoster(state.doc, pt.x, pt.y, state.coverMainColors);
        state.selection = hit;
        if (hit) {
          if (hit.type === 'card' && state.tab !== 'CARD') state.tab = 'CARD';
          if (hit.type === 'text' && state.tab !== 'TEXT') state.tab = 'TEXT';
          if (hit.type === 'sticker' && state.tab !== 'STICKERS') state.tab = 'STICKERS';
          pushUndo();
          let origX = 0, origY = 0;
          if (hit.type === 'card') { origX = state.doc.cards[hit.index].x; origY = state.doc.cards[hit.index].y; }
          if (hit.type === 'sticker') { const s = state.doc.stickers.find(x => x.uid === hit.uid); origX = s.x; origY = s.y; }
          if (hit.type === 'text') { const t = state.doc.texts.find(x => x.uid === hit.uid); origX = t.x; origY = t.y; }
          dragInfo = { mode: 'item', hit, startX: pt.x, startY: pt.y, origX, origY };
          if (!state.fullscreen) renderTabsAndPanel();
        } else if (state.assets.photoImg && state.doc.background === 'ORIGINAL') {
          pushUndo();
          dragInfo = { mode: 'photo', startX: pt.x, startY: pt.y, origX: state.doc.photo.panX, origY: state.doc.photo.panY };
          if (!state.fullscreen) renderPanelOnly();
        } else {
          if (!state.fullscreen) renderPanelOnly();
        }
        scheduleRender();
      });

      cv.addEventListener('pointermove', (ev) => {
        if (!state.doc || !activePointers.has(ev.pointerId)) return;
        const pt = toPosterCoords(ev);
        activePointers.set(ev.pointerId, pt);

        // Two-finger pinch-to-zoom + twist-to-rotate + pan (normal & fullscreen)
        if (activePointers.size >= 2 && pinchInfo) {
          const m = getPinchMetrics();
          if (!m) return;
          const ratio = m.dist / pinchInfo.startDist;
          let dAngle = m.angle - pinchInfo.startAngle;
          if (dAngle > 180) dAngle -= 360;
          if (dAngle < -180) dAngle += 360;
          const dx = m.mx - pinchInfo.startMx;
          const dy = m.my - pinchInfo.startMy;

          if (pinchInfo.mode === 'card' && state.doc.cards[pinchInfo.index]) {
            const c = state.doc.cards[pinchInfo.index];
            c.scale = clampVal(pinchInfo.origScale * ratio, 0.3, 2.2);
            c.turn = clampVal(pinchInfo.origTurn + dAngle, -45, 45);
            c.x = pinchInfo.origX + dx;
            c.y = pinchInfo.origY + dy;
            c.moved = true;
          } else if (pinchInfo.mode === 'sticker') {
            const s = state.doc.stickers.find(x => x.uid === pinchInfo.uid);
            if (s) {
              s.size = clampVal(pinchInfo.origScale * ratio, 0.25, 3.5);
              s.turn = clampVal(pinchInfo.origTurn + dAngle, -180, 180);
              s.x = pinchInfo.origX + dx;
              s.y = pinchInfo.origY + dy;
            }
          } else if (pinchInfo.mode === 'text') {
            const t = state.doc.texts.find(x => x.uid === pinchInfo.uid);
            if (t) {
              t.size = clampVal(pinchInfo.origScale * ratio, 0.3, 3.2);
              t.turn = clampVal(pinchInfo.origTurn + dAngle, -180, 180);
              t.x = pinchInfo.origX + dx;
              t.y = pinchInfo.origY + dy;
            }
          } else if (pinchInfo.mode === 'photo') {
            state.doc.photo.zoom = clampVal(pinchInfo.origZoom * ratio, 0.3, 3.0);
            state.doc.photo.panX = pinchInfo.origX + dx;
            state.doc.photo.panY = pinchInfo.origY + dy;
          }
          markInteracting();
          scheduleRender();
          return;
        }

        if (!dragInfo) return;
        const dx = pt.x - dragInfo.startX;
        const dy = pt.y - dragInfo.startY;
        if (dragInfo.mode === 'item') {
          const h = dragInfo.hit;
          if (h.type === 'card' && state.doc.cards[h.index]) {
            state.doc.cards[h.index].x = dragInfo.origX + dx;
            state.doc.cards[h.index].y = dragInfo.origY + dy;
            state.doc.cards[h.index].moved = true;
          } else if (h.type === 'sticker') {
            const s = state.doc.stickers.find(x => x.uid === h.uid);
            if (s) { s.x = dragInfo.origX + dx; s.y = dragInfo.origY + dy; }
          } else if (h.type === 'text') {
            const t = state.doc.texts.find(x => x.uid === h.uid);
            if (t) { t.x = dragInfo.origX + dx; t.y = dragInfo.origY + dy; }
          }
        } else if (dragInfo.mode === 'photo') {
          state.doc.photo.panX = dragInfo.origX + dx;
          state.doc.photo.panY = dragInfo.origY + dy;
        }
        markInteracting();
        scheduleRender();
      });

      const endPointer = (ev) => {
        activePointers.delete(ev.pointerId);
        if (activePointers.size < 2 && pinchInfo) {
          pinchInfo = null;
          if (!state.fullscreen) renderPanelOnly();
        }
        if (activePointers.size === 0) {
          dragInfo = null;
          isInteracting = false;
          clearTimeout(settleTimer);
          scheduleRender();
          updateTitlebarState();
        }
      };
      cv.addEventListener('pointerup', endPointer);
      cv.addEventListener('pointercancel', endPointer);

      // Desktop trackpad pinch / wheel zoom (works in normal & fullscreen)
      cv.addEventListener('wheel', (ev) => {
        if (!state.doc) return;
        ev.preventDefault();
        const factor = Math.exp(-ev.deltaY * 0.0022);
        const sel = state.selection;
        if (sel && sel.type === 'card' && state.doc.cards[sel.index]) {
          state.doc.cards[sel.index].scale = clampVal(state.doc.cards[sel.index].scale * factor, 0.3, 2.2);
          state.doc.cards[sel.index].moved = true;
        } else if (sel && sel.type === 'sticker') {
          const s = state.doc.stickers.find(x => x.uid === sel.uid);
          if (s) s.size = clampVal(s.size * factor, 0.25, 3.5);
        } else if (sel && sel.type === 'text') {
          const t = state.doc.texts.find(x => x.uid === sel.uid);
          if (t) t.size = clampVal(t.size * factor, 0.3, 3.2);
        } else if (state.assets.photoImg) {
          state.doc.photo.zoom = clampVal(state.doc.photo.zoom * factor, 0.3, 3.0);
        }
        markInteracting();
        scheduleRender();
      }, { passive: false });
    }

    // ---- HTML Escaping ----
    function esc(s) {
      return String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }

    // ---- Render Master Shell ----
    function renderRoot() {
      if (state.stage === 'PICKER') {
        renderPickerStage();
      } else {
        renderEditorStage();
      }
      renderModal();
    }

    // ---- STAGE 1: PICKER ----
    function renderPickerStage() {
      const list = state.searchResults.length > 0 ? state.searchResults : state.songLibrary;
      const pickedSongs = state.pickedIds.map(id => state.songLibrary.find(s => s.id === id) || state.searchResults.find(s => s.id === id)).filter(Boolean);
      const ready = state.pickedIds.length > 0;

      root.innerHTML =
        '<div class="ps-titlebar">' +
          '<button type="button" class="ps-icon-btn" id="psBackMainBtn" aria-label="Back to website">' +
            '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"></polyline></svg>' +
          '</button>' +
          '<div class="ps-title">Choose songs</div>' +
        '</div>' +
        '<div class="ps-picker-stage">' +
          '<div class="ps-search-wrap">' +
            '<div class="ps-search-input-box">' +
              '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"></circle><line x1="20" y1="20" x2="16.2" y2="16.2"></line></svg>' +
              '<input type="search" id="psSearchInput" class="ps-search-input" placeholder="Search songs or artists (BitChord / iTunes)..." value="' + esc(state.searchQuery) + '" autocomplete="off" />' +
            '</div>' +
            '<button type="button" class="ps-search-btn" id="psSearchBtn">Search</button>' +
          '</div>' +
          '<div class="ps-picker-meta">' +
            '<span class="ps-picker-count">' + state.pickedIds.length + ' of 5</span>' +
            '<button type="button" class="ps-pill" id="psPickFirstFive">Choose the first 5</button>' +
          '</div>' +
          (pickedSongs.length ? (
            '<div class="ps-selected-chips">' +
              pickedSongs.map(s =>
                '<button type="button" class="ps-selected-chip" data-unpick="' + esc(s.id) + '">' +
                  (s.coverUrl ? '<img src="' + esc(s.coverUrl) + '" alt="" />' : '') +
                  '<span>' + esc(s.title) + '</span><span>×</span>' +
                '</button>'
              ).join('') +
            '</div>'
          ) : '') +
          '<div class="ps-song-list" id="psSongList">' +
            (state.searching
              ? '<div class="ps-hint" style="text-align:center;padding:36px 16px;">Searching songs…</div>'
              : list.map(song => {
                  const on = state.pickedIds.includes(song.id);
                  const full = state.pickedIds.length >= E.MAX_SONGS && !on;
                  return (
                    '<div class="ps-song-row' + (full ? ' is-dimmed' : '') + '" data-song-id="' + esc(song.id) + '">' +
                      '<div class="ps-song-cover">' + (song.coverUrl ? '<img src="' + esc(song.coverUrl) + '" alt="" loading="lazy" />' : '') + '</div>' +
                      '<div class="ps-song-info">' +
                        '<div class="ps-song-title">' + esc(song.title) + '</div>' +
                        '<div class="ps-song-artist">' + esc(song.artist) + '</div>' +
                      '</div>' +
                      '<div class="ps-round-check' + (on ? ' is-on' : '') + '">' +
                        (on ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>' : '') +
                      '</div>' +
                    '</div>'
                  );
                }).join('')
            ) +
          '</div>' +
          '<div class="ps-picker-footer">' +
            '<button type="button" class="ps-next-btn' + (ready ? ' is-ready' : '') + '" id="psNextBtn"' + (ready ? '' : ' disabled') + '>Next</button>' +
          '</div>' +
        '</div>';

      // Bind picker events
      const backBtn = document.getElementById('psBackMainBtn');
      if (backBtn) backBtn.addEventListener('click', closePosterPage);

      const searchInput = document.getElementById('psSearchInput');
      const searchBtn = document.getElementById('psSearchBtn');
      const runPickerSearch = async () => {
        const q = searchInput ? searchInput.value.trim() : '';
        state.searchQuery = q;
        if (!q) {
          state.searchResults = [];
          renderPickerStage();
          return;
        }
        state.searching = true;
        renderPickerStage();
        const found = await searchSongsLive(q);
        state.searching = false;
        state.searchResults = found;
        found.forEach(s => {
          if (!state.songLibrary.some(x => x.id === s.id)) state.songLibrary.push(s);
        });
        renderPickerStage();
        const inp = document.getElementById('psSearchInput');
        if (inp) { inp.focus(); inp.setSelectionRange(inp.value.length, inp.value.length); }
      };
      if (searchBtn) searchBtn.addEventListener('click', runPickerSearch);
      if (searchInput) {
        searchInput.addEventListener('keydown', (e) => {
          if (e.key === 'Enter') { e.preventDefault(); runPickerSearch(); }
        });
      }

      const firstFiveBtn = document.getElementById('psPickFirstFive');
      if (firstFiveBtn) {
        firstFiveBtn.addEventListener('click', () => {
          const srcList = state.searchResults.length > 0 ? state.searchResults : state.songLibrary;
          state.pickedIds = srcList.slice(0, E.MAX_SONGS).map(s => s.id);
          renderPickerStage();
        });
      }

      root.querySelectorAll('[data-unpick]').forEach(btn => {
        btn.addEventListener('click', () => {
          const id = btn.getAttribute('data-unpick');
          state.pickedIds = state.pickedIds.filter(x => x !== id);
          renderPickerStage();
        });
      });

      root.querySelectorAll('.ps-song-row').forEach(row => {
        row.addEventListener('click', () => {
          const id = row.getAttribute('data-song-id');
          const on = state.pickedIds.includes(id);
          if (on) {
            state.pickedIds = state.pickedIds.filter(x => x !== id);
          } else if (state.pickedIds.length < E.MAX_SONGS) {
            state.pickedIds.push(id);
          }
          renderPickerStage();
        });
      });

      const nextBtn = document.getElementById('psNextBtn');
      if (nextBtn && ready) {
        nextBtn.addEventListener('click', openEditorFromPicked);
      }
    }

    function openEditorFromPicked() {
      const songs = state.pickedIds
        .map(id => state.songLibrary.find(s => s.id === id) || state.searchResults.find(s => s.id === id))
        .filter(Boolean)
        .slice(0, E.MAX_SONGS);
      if (!songs.length) return;
      songs.forEach(loadCoverImage);
      state.doc = E.createDefaultDoc(songs);
      state.undoStack = [];
      state.selection = null;
      state.stage = 'EDITOR';
      state.tab = 'PHOTO';
      renderRoot();
      scheduleRender();
    }

    // ---- STAGE 2: EDITOR ----
    function renderEditorStage() {
      const sh = E.POSTER_SHAPES[state.doc.shape] || E.POSTER_SHAPES.R9x16;
      root.innerHTML =
        '<div class="ps-editor-stage' + (state.fullscreen ? ' is-fullscreen' : '') + '" id="psEditorStage">' +
          '<div class="ps-titlebar">' +
            '<button type="button" class="ps-icon-btn" id="psEditorBackBtn" title="Back to Songs">' +
              '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"></polyline></svg>' +
            '</button>' +
            '<div class="ps-title">Song poster</div>' +
            '<button type="button" class="ps-icon-btn" id="psFullscreenBtn" title="Fullscreen preview">' +
              '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 3 21 3 21 9"></polyline><polyline points="9 21 3 21 3 15"></polyline><line x1="21" y1="3" x2="14" y2="10"></line><line x1="3" y1="21" x2="10" y2="14"></line></svg>' +
            '</button>' +
            '<button type="button" class="ps-icon-btn" id="psUndoBtn" title="Undo"' + (state.undoStack.length ? '' : ' disabled') + '>' +
              '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 7v6h6"></path><path d="M21 17a9 9 0 0 0-9-9 9 9 0 0 0-6 2.3L3 13"></path></svg>' +
            '</button>' +
            '<button type="button" class="ps-icon-btn" id="psShuffleBtn" title="Shuffle design">' +
              '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 3 21 3 21 8"></polyline><line x1="4" y1="20" x2="21" y2="3"></line><polyline points="21 16 21 21 16 21"></polyline><line x1="15" y1="15" x2="21" y2="21"></line><line x1="4" y1="4" x2="9" y2="9"></line></svg>' +
            '</button>' +
            '<button type="button" class="ps-icon-btn" id="psShareBtn" title="Share poster">' +
              '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8"></path><polyline points="16 6 12 2 8 6"></polyline><line x1="12" y1="2" x2="12" y2="15"></line></svg>' +
            '</button>' +
            '<button type="button" class="ps-save-btn" id="psSaveBtn">Save</button>' +
          '</div>' +
          '<div class="ps-editor-body">' +
            '<div class="ps-canvas-area">' +
              '<div class="ps-progress-pill' + (state.cutoutRunning ? ' is-show' : '') + '" id="psCutoutPill">' +
                '<span class="ps-progress-spinner"></span>' +
                '<span id="psCutoutPillText">Removing background… ' + Math.round(state.cutoutProgress) + '%</span>' +
                '<button type="button" class="ps-progress-cancel" id="psCutoutCancelBtn">Cancel</button>' +
              '</div>' +
              '<button type="button" class="ps-fullscreen-exit" id="psFullscreenExitBtn">Exit Fullscreen</button>' +
              '<div class="ps-canvas-frame">' +
                '<canvas id="posterPreviewCanvas"></canvas>' +
                '<button type="button" class="ps-canvas-play-fab" id="psCanvasPlayFab" title="Play / Pause motion">' +
                  (state.motionPlaying
                    ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="4" width="4" height="16" rx="1"></rect><rect x="14" y="4" width="4" height="16" rx="1"></rect></svg>'
                    : '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><polygon points="7 4 20 12 7 20 7 4"></polygon></svg>') +
                '</button>' +
              '</div>' +
              '<div class="ps-canvas-badge" id="psCanvasBadge">' + sh.ratio + ' · Low-res preview · Full ' + sh.w + '×' + sh.h + ' on Save</div>' +
            '</div>' +
            '<div class="ps-controls-shell">' +
              '<div class="ps-tab-bar" id="psTabBar"></div>' +
              '<div class="ps-panel-scroll" id="psPanelScroll"></div>' +
            '</div>' +
          '</div>' +
        '</div>' +
        '<input type="file" id="psPhotoFileInput" accept="image/*" style="display:none" />' +
        '<input type="file" id="psStickerFileInput" accept="image/*" style="display:none" />';

      document.getElementById('psEditorBackBtn').addEventListener('click', () => {
        stopMotionLoop();
        state.stage = 'PICKER';
        renderRoot();
      });
      document.getElementById('psCanvasPlayFab').addEventListener('click', (e) => { e.stopPropagation(); toggleMotionLoop(); });
      document.getElementById('psShareBtn').addEventListener('click', openShareSheet);
      document.getElementById('psCutoutCancelBtn').addEventListener('click', () => {
        cutoutJobId++;
        state.cutoutRunning = false;
        updateCutoutPill();
        renderPanelOnly();
        showToast('Background removal cancelled');
      });
      document.getElementById('psFullscreenBtn').addEventListener('click', () => {
        state.fullscreen = true;
        document.getElementById('psEditorStage').classList.add('is-fullscreen');
        scheduleRender();
      });
      document.getElementById('psFullscreenExitBtn').addEventListener('click', () => {
        state.fullscreen = false;
        document.getElementById('psEditorStage').classList.remove('is-fullscreen');
        scheduleRender();
      });
      document.getElementById('psUndoBtn').addEventListener('click', undo);
      document.getElementById('psShuffleBtn').addEventListener('click', shuffleDesign);
      document.getElementById('psSaveBtn').addEventListener('click', openShareSheet);

      // File inputs for Photo & Custom Sticker
      const photoInput = document.getElementById('psPhotoFileInput');
      photoInput.addEventListener('change', (e) => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
          const img = new Image();
          img.onload = () => {
            pushUndo();
            state.assets.photoImg = img;
            state.assets.cutout = null;
            state.doc.background = 'ORIGINAL';
            state.doc.photo.zoom = 1;
            state.doc.photo.panX = 0;
            state.doc.photo.panY = 0;
            state.doc.photo.rotation = 0;
            state.doc.photo.mirror = false;
            scheduleRender();
            renderPanelOnly();
            updateTitlebarState();
            // Automatically detect person depth so cards sit behind subject (1:1 APK flow)
            runPersonDepthCutout(img);
          };
          img.src = reader.result;
        };
        reader.readAsDataURL(file);
        e.target.value = '';
      });

      const stickerInput = document.getElementById('psStickerFileInput');
      stickerInput.addEventListener('change', (e) => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
          const img = new Image();
          img.onload = () => {
            const sid = uid();
            state.assets.userStickers[sid] = img;
            state.assets.userStickerList.push({ id: sid, dataUrl: reader.result });
            placeSticker('USER', sid);
          };
          img.src = reader.result;
        };
        reader.readAsDataURL(file);
        e.target.value = '';
      });

      bindCanvasPointerEvents();
      renderTabsAndPanel();
      scheduleRender();
    }

    function updateTitlebarState() {
      const undoBtn = document.getElementById('psUndoBtn');
      if (undoBtn) undoBtn.disabled = state.undoStack.length === 0;
      const badge = document.getElementById('psCanvasBadge');
      if (badge && state.doc) {
        const sh = E.POSTER_SHAPES[state.doc.shape];
        const depthTag = (state.assets.photoImg && state.assets.cutout && state.assets.cutout.personCanvas) ? 'Depth ON · ' : '';
        badge.textContent = sh.ratio + ' · ' + depthTag + 'Low-res preview · Full ' + sh.w + '×' + sh.h + ' on Save';
      }
    }

    function renderTabsAndPanel() {
      const bar = document.getElementById('psTabBar');
      if (!bar) return;
      bar.innerHTML = TABS.map(t =>
        '<button type="button" class="ps-tab-btn' + (state.tab === t.key ? ' is-active' : '') + '" data-tab="' + t.key + '">' + t.label + '</button>'
      ).join('');
      bar.querySelectorAll('.ps-tab-btn').forEach(btn => {
        btn.addEventListener('click', () => {
          state.tab = btn.getAttribute('data-tab');
          renderTabsAndPanel();
        });
      });
      renderPanelOnly();
    }

    // ---- UI Panel Builders (exact 9 tabs of PosterPanels.kt) ----
    function sliderHtml(id, title, valText, min, max, step, val, disabled) {
      return (
        '<div class="ps-slider-row' + (disabled ? ' is-disabled' : '') + '">' +
          '<div class="ps-slider-head">' +
            '<span class="ps-slider-title">' + title + '</span>' +
            '<span class="ps-slider-val" id="' + id + '_val">' + valText + '</span>' +
          '</div>' +
          '<input type="range" class="ps-range" id="' + id + '" min="' + min + '" max="' + max + '" step="' + step + '" value="' + val + '"' + (disabled ? ' disabled' : '') + ' />' +
        '</div>'
      );
    }

    function bindSlider(id, fmt, onLive) {
      const el = document.getElementById(id);
      const valEl = document.getElementById(id + '_val');
      if (!el) return;
      let started = false;
      el.addEventListener('pointerdown', () => { if (!started) { pushUndo(); started = true; } });
      el.addEventListener('input', () => {
        const v = parseFloat(el.value);
        if (valEl) valEl.textContent = fmt(v);
        liveChange(() => onLive(v));
      });
      el.addEventListener('change', () => { started = false; updateTitlebarState(); });
    }

    function placeSticker(kind, userId) {
      if (!state.doc || state.doc.stickers.length >= E.MAX_STICKERS) {
        showToast('At most 30 stickers');
        return;
      }
      const sh = E.POSTER_SHAPES[state.doc.shape];
      const item = {
        uid: uid(),
        kind,
        userId: userId || null,
        x: sh.w * 0.5 + (Math.random() - 0.5) * 140,
        y: sh.h * 0.42 + (Math.random() - 0.5) * 140,
        size: 1,
        turn: 0,
        mirror: false,
      };
      commitChange(d => d.stickers.push(item));
      state.selection = { type: 'sticker', uid: item.uid };
      scheduleRender();
      renderPanelOnly();
    }

    function renderPanelOnly() {
      const container = document.getElementById('psPanelScroll');
      if (!container || !state.doc) return;
      const d = state.doc;
      const sh = E.POSTER_SHAPES[d.shape];

      if (state.tab === 'PHOTO') {
        const hasPhoto = Boolean(state.assets.photoImg);
        const hasCutout = Boolean(hasPhoto && state.assets.cutout && state.assets.cutout.personCanvas);
        const p = d.photo;
        const enhModes = [['OFF', 'Off'], ['SHARP', 'Sharp'], ['HD', 'HD']];
        container.innerHTML =
          '<div class="ps-flow">' +
            '<button type="button" class="ps-pill" id="psPickPhotoBtn">' + (hasPhoto ? 'Replace photo' : 'Choose photo') + '</button>' +
            (hasPhoto ? (
              '<button type="button" class="ps-pill' + (hasCutout ? ' is-selected' : '') + '" id="psToggleCutoutBtn"' + (state.cutoutRunning ? ' disabled' : '') + '>' +
                (state.cutoutRunning ? 'Detecting depth…' : (hasCutout ? 'Restore background' : 'Remove background')) +
              '</button>' +
              '<button type="button" class="ps-pill" id="psRemovePhotoBtn">Remove photo</button>'
            ) : '') +
          '</div>' +
          (hasPhoto ? (
            '<div class="ps-label">Enhance</div>' +
            '<div class="ps-segmented">' +
              enhModes.map(([k, lbl]) => '<button type="button" class="ps-seg-btn' + ((p.enhance || 'OFF') === k ? ' is-selected' : '') + '" data-enh="' + k + '">' + lbl + '</button>').join('') +
            '</div>' +
            sliderHtml('psPhotoZoom', 'Size', pct(p.zoom), 0.3, 3, 0.01, p.zoom) +
            sliderHtml('psPhotoPanX', 'Shift sideways', pct(p.panX / sh.w), -sh.w * 0.6, sh.w * 0.6, 2, p.panX) +
            sliderHtml('psPhotoPanY', 'Shift up or down', pct(p.panY / sh.h), -sh.h * 0.6, sh.h * 0.6, 2, p.panY) +
            '<div class="ps-flow">' +
              '<button type="button" class="ps-pill" id="psPhotoFillBtn">Fill screen</button>' +
              '<button type="button" class="ps-pill" id="psPhotoFitBtn">Fit to screen</button>' +
              '<button type="button" class="ps-pill" id="psPhotoRotateBtn">Rotate 90°</button>' +
              '<button type="button" class="ps-pill' + (p.mirror ? ' is-selected' : '') + '" id="psPhotoMirrorBtn">Mirror</button>' +
            '</div>'
          ) : '') +
          '<div class="ps-label">Background</div>' +
          sliderHtml('psPhotoDim', 'Dim', pct(p.dim / 0.7), 0, 0.7, 0.01, p.dim) +
          sliderHtml('psPhotoBlur', 'Blur', pct(p.blur), 0, 1, 0.01, p.blur) +
          sliderHtml('psCardLight', 'Card light', pct(p.cardLight), 0, 1, 0.01, p.cardLight) +
          '<div class="ps-label">Light colour</div>' +
          '<div class="ps-color-row">' +
            '<button type="button" class="ps-pill' + (p.lightColor === 'AUTO' ? ' is-selected' : '') + '" data-lcol="AUTO">Automatic</button>' +
            E.LIGHT_COLORS.filter(x => x.hex).map(c =>
              '<button type="button" class="ps-color-dot' + (p.lightColor === c.key ? ' is-selected' : '') + '" data-lcol="' + c.key + '" title="' + c.label + '"><span class="ps-color-dot-inner" style="background:' + c.hex + '"></span></button>'
            ).join('') +
          '</div>';

        document.getElementById('psPickPhotoBtn').addEventListener('click', () => document.getElementById('psPhotoFileInput').click());
        const cutBtn = document.getElementById('psToggleCutoutBtn');
        if (cutBtn) cutBtn.addEventListener('click', () => {
          if (state.assets.cutout && state.assets.cutout.personCanvas) {
            state.assets.cutout = null;
            scheduleRender();
            renderPanelOnly();
            updateTitlebarState();
            showToast('Background restored');
          } else if (state.assets.photoImg) {
            runPersonDepthCutout(state.assets.photoImg);
          }
        });
        const rmBtn = document.getElementById('psRemovePhotoBtn');
        if (rmBtn) rmBtn.addEventListener('click', () => {
          pushUndo();
          cutoutJobId++;
          state.cutoutRunning = false;
          updateCutoutPill();
          state.assets.photoImg = null;
          state.assets.cutout = null;
          scheduleRender();
          renderPanelOnly();
          updateTitlebarState();
        });
        if (hasPhoto) {
          container.querySelectorAll('[data-enh]').forEach(btn => {
            btn.addEventListener('click', () => commitChange(doc => { doc.photo.enhance = btn.getAttribute('data-enh'); }));
          });
          bindSlider('psPhotoZoom', pct, v => { d.photo.zoom = v; });
          bindSlider('psPhotoPanX', v => pct(v / sh.w), v => { d.photo.panX = v; });
          bindSlider('psPhotoPanY', v => pct(v / sh.h), v => { d.photo.panY = v; });
          document.getElementById('psPhotoFillBtn').addEventListener('click', () => commitChange(doc => { doc.photo.zoom = 1; doc.photo.panX = 0; doc.photo.panY = 0; }));
          document.getElementById('psPhotoFitBtn').addEventListener('click', () => commitChange(doc => { doc.photo.zoom = 0.72; doc.photo.panX = 0; doc.photo.panY = 0; }));
          document.getElementById('psPhotoRotateBtn').addEventListener('click', () => commitChange(doc => { doc.photo.rotation = (doc.photo.rotation + 90) % 360; }));
          document.getElementById('psPhotoMirrorBtn').addEventListener('click', () => commitChange(doc => { doc.photo.mirror = !doc.photo.mirror; }));
        }
        bindSlider('psPhotoDim', v => pct(v / 0.7), v => { d.photo.dim = v; });
        bindSlider('psPhotoBlur', pct, v => { d.photo.blur = v; });
        bindSlider('psCardLight', pct, v => { d.photo.cardLight = v; });
        container.querySelectorAll('[data-lcol]').forEach(btn => {
          btn.addEventListener('click', () => commitChange(doc => { doc.photo.lightColor = btn.getAttribute('data-lcol'); }));
        });
      }

      else if (state.tab === 'CARD') {
        const selCardIdx = state.selection && state.selection.type === 'card' ? state.selection.index : null;
        const card = selCardIdx !== null ? d.cards[selCardIdx] : null;
        const arrs = [
          ['ORBIT', 'Orbit'], ['STACK', 'Fan'], ['ROW', 'Row'],
          ['COLUMN', 'Column'], ['COLLAGE', 'Collage'], ['ONE_LARGE', 'One large'],
        ];
        container.innerHTML =
          (card ? (
            '<div class="ps-label">Card #' + (selCardIdx + 1) + ' — ' + esc(d.songs[selCardIdx]?.title || '') + '</div>' +
            sliderHtml('psCardScale', 'Size', pct(card.scale), 0.3, 1.8, 0.01, card.scale) +
            sliderHtml('psCardTurn', 'Turn', deg(card.turn), -45, 45, 1, card.turn) +
            sliderHtml('psCardTiltS', 'Tilt sideways', deg(card.tiltSide), -60, 60, 1, card.tiltSide) +
            sliderHtml('psCardTiltF', 'Tilt forward', deg(card.tiltForward), -45, 45, 1, card.tiltForward) +
            sliderHtml('psCardLift', 'Lift', pct(card.lift), 0, 1, 0.01, card.lift) +
            '<div class="ps-flow"><button type="button" class="ps-pill" id="psResetCardBtn">Reset card</button></div>'
          ) : '<div class="ps-hint">Tap a card on the poster to change its size, tilt & lift — or drag it anywhere.</div>') +
          '<div class="ps-label">Arrangement</div>' +
          '<div class="ps-flow">' +
            arrs.map(([k, lbl]) => '<button type="button" class="ps-pill' + (d.arrangement === k ? ' is-selected' : '') + '" data-arr="' + k + '">' + lbl + '</button>').join('') +
          '</div>' +
          '<div class="ps-flow"><button type="button" class="ps-pill" id="psRearrangeBtn">Rearrange all</button></div>';

        if (card) {
          bindSlider('psCardScale', pct, v => { card.scale = v; card.moved = true; });
          bindSlider('psCardTurn', deg, v => { card.turn = v; card.moved = true; });
          bindSlider('psCardTiltS', deg, v => { card.tiltSide = v; card.moved = true; });
          bindSlider('psCardTiltF', deg, v => { card.tiltForward = v; card.moved = true; });
          bindSlider('psCardLift', pct, v => { card.lift = v; });
          document.getElementById('psResetCardBtn').addEventListener('click', () => {
            commitChange(doc => {
              const fresh = E.arrangeCards(doc.arrangement, doc.songs.length, sh);
              if (fresh[selCardIdx]) doc.cards[selCardIdx] = fresh[selCardIdx];
            });
          });
        }
        container.querySelectorAll('[data-arr]').forEach(btn => {
          btn.addEventListener('click', () => {
            const k = btn.getAttribute('data-arr');
            commitChange(doc => {
              doc.arrangement = k;
              const fresh = E.arrangeCards(k, doc.songs.length, sh);
              doc.cards = doc.cards.map((c, i) => c.moved ? c : (fresh[i] || c));
            });
          });
        });
        document.getElementById('psRearrangeBtn').addEventListener('click', () => {
          commitChange(doc => {
            doc.cards = E.arrangeCards(doc.arrangement, doc.songs.length, sh);
          });
        });
      }

      else if (state.tab === 'STYLE') {
        const g = d.glass;
        const activePreset = Object.keys(E.GLASS_PRESETS).find(k => {
          const gp = E.GLASS_PRESETS[k];
          return Math.abs(gp.frost - g.frost) < 0.01 && Math.abs(gp.opacity - g.opacity) < 0.01 && Math.abs(gp.reflection - g.reflection) < 0.01;
        });
        container.innerHTML =
          '<div class="ps-label">Glass</div>' +
          '<div class="ps-segmented">' +
            Object.entries(E.GLASS_PRESETS).map(([k, gp]) =>
              '<button type="button" class="ps-seg-btn' + (activePreset === k ? ' is-selected' : '') + '" data-gpreset="' + k + '">' + gp.label.replace(' glass', '') + '</button>'
            ).join('') +
          '</div>' +
          sliderHtml('psGlPersp', 'Perspective', pct(g.perspective), 0, 1, 0.01, g.perspective) +
          sliderHtml('psGlThick', 'Thickness', pct(g.thickness), 0, 1, 0.01, g.thickness) +
          sliderHtml('psGlFrost', 'Frost', pct(g.frost), 0, 1, 0.01, g.frost) +
          sliderHtml('psGlOpac', 'Cloudiness', pct(g.opacity), 0, 1, 0.01, g.opacity) +
          sliderHtml('psGlCorn', 'Corners', pct(g.corners), 0, 1, 0.01, g.corners) +
          sliderHtml('psGlRefl', 'Reflection', pct(g.reflection), 0, 1, 0.01, g.reflection) +
          sliderHtml('psGlDof', 'Depth of field', pct(g.depthOfField || 0), 0, 1, 0.01, g.depthOfField || 0) +
          '<div class="ps-label">Shadow</div>' +
          sliderHtml('psShStr', 'Strength', pct(g.shadowStrength), 0, 1, 0.01, g.shadowStrength) +
          sliderHtml('psShBlur', 'Blur', pct(g.shadowBlur), 0, 1, 0.01, g.shadowBlur) +
          sliderHtml('psShDist', 'Distance', pct(g.shadowDistance), 0, 1, 0.01, g.shadowDistance) +
          sliderHtml('psShDir', 'Direction', deg(g.shadowDirection), 0, 360, 1, g.shadowDirection) +
          '<div class="ps-segmented">' +
            [['NEUTRAL', 'Neutral'], ['WARM', 'Warm'], ['COVER', 'Cover colour']].map(([k, lbl]) =>
              '<button type="button" class="ps-seg-btn' + (g.shadowTone === k ? ' is-selected' : '') + '" data-stone="' + k + '">' + lbl + '</button>'
            ).join('') +
          '</div>' +
          '<div class="ps-flow"><button type="button" class="ps-pill" id="psResetStyleBtn">Reset card style</button></div>';

        container.querySelectorAll('[data-gpreset]').forEach(btn => {
          btn.addEventListener('click', () => {
            const gp = E.GLASS_PRESETS[btn.getAttribute('data-gpreset')];
            commitChange(doc => { doc.glass.frost = gp.frost; doc.glass.opacity = gp.opacity; doc.glass.reflection = gp.reflection; });
          });
        });
        bindSlider('psGlPersp', pct, v => { g.perspective = v; });
        bindSlider('psGlThick', pct, v => { g.thickness = v; });
        bindSlider('psGlFrost', pct, v => { g.frost = v; });
        bindSlider('psGlOpac', pct, v => { g.opacity = v; });
        bindSlider('psGlCorn', pct, v => { g.corners = v; });
        bindSlider('psGlRefl', pct, v => { g.reflection = v; });
        bindSlider('psGlDof', pct, v => { g.depthOfField = v; });
        bindSlider('psShStr', pct, v => { g.shadowStrength = v; });
        bindSlider('psShBlur', pct, v => { g.shadowBlur = v; });
        bindSlider('psShDist', pct, v => { g.shadowDistance = v; });
        bindSlider('psShDir', deg, v => { g.shadowDirection = v; g.directionTouched = true; });
        container.querySelectorAll('[data-stone]').forEach(btn => {
          btn.addEventListener('click', () => commitChange(doc => { doc.glass.shadowTone = btn.getAttribute('data-stone'); }));
        });
        document.getElementById('psResetStyleBtn').addEventListener('click', () => {
          commitChange(doc => { doc.glass = E.createDefaultDoc([]).glass; });
        });
      }

      else if (state.tab === 'BACKGROUND') {
        const bgs = [['ORIGINAL', 'Original'], ['BLURRED_COVER', 'Blurred cover'], ['GRADIENT', 'Gradient'], ['PLAIN', 'Plain']];
        const hasCutout = Boolean(state.assets.photoImg && state.assets.cutout && state.assets.cutout.personCanvas);
        container.innerHTML =
          '<div class="ps-label">Background style</div>' +
          '<div class="ps-segmented">' +
            bgs.map(([k, lbl]) => '<button type="button" class="ps-seg-btn' + (d.background === k ? ' is-selected' : '') + '" data-bg="' + k + '">' + lbl + '</button>').join('') +
          '</div>' +
          (hasCutout ? '<div class="ps-hint">The cut-out person stays in front.</div>' : '') +
          sliderHtml('psVignette', 'Vignette', pct(d.vignette), 0, 1, 0.01, d.vignette);

        container.querySelectorAll('[data-bg]').forEach(btn => {
          btn.addEventListener('click', () => commitChange(doc => { doc.background = btn.getAttribute('data-bg'); }));
        });
        bindSlider('psVignette', pct, v => { d.vignette = v; });
      }

      else if (state.tab === 'EFFECTS') {
        const l = d.look;
        const grades = [['ORIGINAL', 'Original'], ['WARM', 'Warm'], ['COOL', 'Cool'], ['NEON', 'Neon'], ['FILM', 'Film']];
        container.innerHTML =
          '<div class="ps-label">Look</div>' +
          '<div class="ps-segmented">' +
            Object.entries(E.LOOK_PRESETS).map(([k, lp]) => {
              const match = lp.look.grade === l.grade && Math.abs(lp.look.glow - l.glow) < 0.01 && Math.abs(lp.look.grain - l.grain) < 0.01;
              return '<button type="button" class="ps-seg-btn' + (match ? ' is-selected' : '') + '" data-lpreset="' + k + '">' + lp.label + '</button>';
            }).join('') +
          '</div>' +
          '<div class="ps-label">Colour</div>' +
          '<div class="ps-segmented">' +
            grades.map(([k, lbl]) => '<button type="button" class="ps-seg-btn' + (l.grade === k ? ' is-selected' : '') + '" data-grade="' + k + '">' + lbl + '</button>').join('') +
          '</div>' +
          sliderHtml('psFxKey', 'Key light', pct(l.keyLight), 0, 1, 0.01, l.keyLight) +
          sliderHtml('psFxGlow', 'Glow', pct(l.glow), 0, 1, 0.01, l.glow) +
          sliderHtml('psFxSparkle', 'Sparkle', pct(l.sparkle), 0, 1, 0.01, l.sparkle) +
          sliderHtml('psFxStreak', 'Lens streak', pct(l.streak), 0, 1, 0.01, l.streak) +
          sliderHtml('psFxGrain', 'Film grain', pct(l.grain), 0, 1, 0.01, l.grain) +
          sliderHtml('psFxRim', 'Card rim', pct(l.rim), 0, 1, 0.01, l.rim);

        container.querySelectorAll('[data-lpreset]').forEach(btn => {
          btn.addEventListener('click', () => {
            const lp = E.LOOK_PRESETS[btn.getAttribute('data-lpreset')].look;
            commitChange(doc => { doc.look = Object.assign({}, lp); });
          });
        });
        container.querySelectorAll('[data-grade]').forEach(btn => {
          btn.addEventListener('click', () => commitChange(doc => { doc.look.grade = btn.getAttribute('data-grade'); }));
        });
        bindSlider('psFxKey', pct, v => { l.keyLight = v; });
        bindSlider('psFxGlow', pct, v => { l.glow = v; });
        bindSlider('psFxSparkle', pct, v => { l.sparkle = v; });
        bindSlider('psFxStreak', pct, v => { l.streak = v; });
        bindSlider('psFxGrain', pct, v => { l.grain = v; });
        bindSlider('psFxRim', pct, v => { l.rim = v; });
      }

      else if (state.tab === 'TEXT') {
        const selText = state.selection && state.selection.type === 'text' ? d.texts.find(x => x.uid === state.selection.uid) : null;
        const tStyles = [['CLEAN', 'Clean'], ['BOLD', 'Bold'], ['SERIF', 'Serif'], ['HIGHLIGHT', 'Highlight'], ['OUTLINE', 'Outline']];
        const colorOpts = [
          { id: -1, hex: '#FFFFFF' },
          { id: -2, hex: '#101216' },
          ...state.coverMainColors.map((rgb, idx) => ({ id: idx, hex: E.rgbToHex(rgb) })),
          { id: -3, hex: '#FFC857' },
        ];
        container.innerHTML =
          '<div class="ps-flow">' +
            '<button type="button" class="ps-pill" id="psAddTextBtn"' + (d.texts.length >= E.MAX_TEXTS ? ' disabled' : '') + '>+ Add text</button>' +
            (selText ? (
              '<button type="button" class="ps-pill" id="psEditTextBtn">Edit text</button>' +
              '<button type="button" class="ps-pill" id="psDupTextBtn">Duplicate</button>' +
              '<button type="button" class="ps-pill" id="psDelTextBtn">Delete</button>'
            ) : '') +
          '</div>' +
          (selText ? (
            '<div class="ps-segmented">' +
              tStyles.map(([k, lbl]) => '<button type="button" class="ps-seg-btn' + (selText.style === k ? ' is-selected' : '') + '" data-tstyle="' + k + '">' + lbl + '</button>').join('') +
            '</div>' +
            '<div class="ps-label">Colour</div>' +
            '<div class="ps-color-row">' +
              colorOpts.map(c => '<button type="button" class="ps-color-dot' + (selText.color === c.id ? ' is-selected' : '') + '" data-tcol="' + c.id + '"><span class="ps-color-dot-inner" style="background:' + c.hex + '"></span></button>').join('') +
            '</div>' +
            sliderHtml('psTxtSize', 'Size', pct(selText.size), 0.3, 3.2, 0.02, selText.size) +
            sliderHtml('psTxtTurn', 'Turn', deg(selText.turn), -180, 180, 1, selText.turn)
          ) : (d.texts.length ? '<div class="ps-hint">Tap a text on the poster to style or drag it.</div>' : '<div class="ps-hint">Add up to 6 custom text layers (Clean, Bold, Serif, Highlight, Outline).</div>'));

        document.getElementById('psAddTextBtn').addEventListener('click', () => {
          state.modal = { type: 'text', editingUid: null, value: '' };
          renderModal();
        });
        if (selText) {
          document.getElementById('psEditTextBtn').addEventListener('click', () => {
            state.modal = { type: 'text', editingUid: selText.uid, value: selText.text };
            renderModal();
          });
          document.getElementById('psDupTextBtn').addEventListener('click', () => {
            if (d.texts.length >= E.MAX_TEXTS) return showToast('At most 6 texts');
            const copy = Object.assign({}, selText, { uid: uid(), x: selText.x + 36, y: selText.y + 36 });
            commitChange(doc => doc.texts.push(copy));
            state.selection = { type: 'text', uid: copy.uid };
            scheduleRender();
            renderPanelOnly();
          });
          document.getElementById('psDelTextBtn').addEventListener('click', () => {
            commitChange(doc => { doc.texts = doc.texts.filter(x => x.uid !== selText.uid); });
            state.selection = null;
            scheduleRender();
            renderPanelOnly();
          });
          container.querySelectorAll('[data-tstyle]').forEach(btn => {
            btn.addEventListener('click', () => commitChange(() => { selText.style = btn.getAttribute('data-tstyle'); }));
          });
          container.querySelectorAll('[data-tcol]').forEach(btn => {
            btn.addEventListener('click', () => commitChange(() => { selText.color = parseInt(btn.getAttribute('data-tcol'), 10); }));
          });
          bindSlider('psTxtSize', pct, v => { selText.size = v; });
          bindSlider('psTxtTurn', deg, v => { selText.turn = v; });
        }
      }

      else if (state.tab === 'STICKERS') {
        const selSt = state.selection && state.selection.type === 'sticker' ? d.stickers.find(x => x.uid === state.selection.uid) : null;
        container.innerHTML =
          '<div class="ps-hint">' + d.stickers.length + ' of 30</div>' +
          '<div class="ps-flow">' +
            '<button type="button" class="ps-pill" id="psAddBirdBtn">Bird</button>' +
            '<button type="button" class="ps-pill" id="psAddSparkleBtn">Sparkle</button>' +
            '<button type="button" class="ps-pill" id="psAddCustomStickerBtn">+ Add sticker</button>' +
          '</div>' +
          (selSt ? (
            '<div class="ps-flow">' +
              '<button type="button" class="ps-pill' + (selSt.mirror ? ' is-selected' : '') + '" id="psMirrorStBtn">Mirror</button>' +
              '<button type="button" class="ps-pill" id="psDupStBtn">Duplicate</button>' +
              '<button type="button" class="ps-pill" id="psDelStBtn">Delete</button>' +
            '</div>' +
            sliderHtml('psStSize', 'Size', pct(selSt.size), 0.25, 3.5, 0.02, selSt.size) +
            sliderHtml('psStTurn', 'Turn', deg(selSt.turn), -180, 180, 1, selSt.turn)
          ) : (d.stickers.length ? '<div class="ps-hint">Tap a sticker on the poster to adjust or drag it.</div>' : '')) +
          (state.assets.userStickerList.length ? (
            '<div class="ps-label">Your stickers</div>' +
            '<div class="ps-flow">' +
              state.assets.userStickerList.map(u =>
                '<button type="button" class="ps-pill" data-place-ust="' + u.id + '" style="padding:4px 8px;"><img src="' + u.dataUrl + '" style="width:32px;height:32px;object-fit:contain;border-radius:6px;" /></button>'
              ).join('') +
            '</div>'
          ) : '');

        document.getElementById('psAddBirdBtn').addEventListener('click', () => placeSticker('BIRD'));
        document.getElementById('psAddSparkleBtn').addEventListener('click', () => placeSticker('SPARKLE'));
        document.getElementById('psAddCustomStickerBtn').addEventListener('click', () => document.getElementById('psStickerFileInput').click());
        container.querySelectorAll('[data-place-ust]').forEach(btn => {
          btn.addEventListener('click', () => placeSticker('USER', btn.getAttribute('data-place-ust')));
        });
        if (selSt) {
          document.getElementById('psMirrorStBtn').addEventListener('click', () => commitChange(() => { selSt.mirror = !selSt.mirror; }));
          document.getElementById('psDupStBtn').addEventListener('click', () => {
            if (d.stickers.length >= E.MAX_STICKERS) return showToast('At most 30 stickers');
            const copy = Object.assign({}, selSt, { uid: uid(), x: selSt.x + 36, y: selSt.y + 36 });
            commitChange(doc => doc.stickers.push(copy));
            state.selection = { type: 'sticker', uid: copy.uid };
            scheduleRender();
            renderPanelOnly();
          });
          document.getElementById('psDelStBtn').addEventListener('click', () => {
            commitChange(doc => { doc.stickers = doc.stickers.filter(x => x.uid !== selSt.uid); });
            state.selection = null;
            scheduleRender();
            renderPanelOnly();
          });
          bindSlider('psStSize', pct, v => { selSt.size = v; });
          bindSlider('psStTurn', deg, v => { selSt.turn = v; });
        }
      }

      else if (state.tab === 'SONGS') {
        const selectedIds = new Set(d.songs.map(s => s.id));
        container.innerHTML =
          '<div class="ps-picker-meta">' +
            '<span class="ps-picker-count">' + d.songs.length + ' of 5</span>' +
            '<button type="button" class="ps-pill" id="psEditorAddSongBtn">+ Add song</button>' +
          '</div>' +
          '<div>' +
            state.songLibrary.map(song => {
              const on = selectedIds.has(song.id);
              const full = d.songs.length >= E.MAX_SONGS && !on;
              return (
                '<div class="ps-song-row' + (full ? ' is-dimmed' : '') + '" data-ed-song="' + esc(song.id) + '">' +
                  '<div class="ps-song-cover">' + (song.coverUrl ? '<img src="' + esc(song.coverUrl) + '" alt="" />' : '') + '</div>' +
                  '<div class="ps-song-info">' +
                    '<div class="ps-song-title">' + esc(song.title) + '</div>' +
                    '<div class="ps-song-artist">' + esc(song.artist) + '</div>' +
                  '</div>' +
                  '<div class="ps-round-check' + (on ? ' is-on' : '') + '">' +
                    (on ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>' : '') +
                  '</div>' +
                '</div>'
              );
            }).join('') +
          '</div>';

        document.getElementById('psEditorAddSongBtn').addEventListener('click', () => {
          state.modal = { type: 'addSong', value: '' };
          state.modalSearchResults = [];
          renderModal();
        });
        container.querySelectorAll('[data-ed-song]').forEach(row => {
          row.addEventListener('click', () => {
            const id = row.getAttribute('data-ed-song');
            const on = selectedIds.has(id);
            if (on && d.songs.length <= 1) return showToast('Keep at least 1 song');
            if (!on && d.songs.length >= E.MAX_SONGS) return;
            commitChange(doc => {
              if (on) {
                doc.songs = doc.songs.filter(s => s.id !== id);
              } else {
                const found = state.songLibrary.find(s => s.id === id);
                if (found) { loadCoverImage(found); doc.songs.push(found); }
              }
              doc.cards = E.arrangeCards(doc.arrangement, doc.songs.length, sh);
              state.pickedIds = doc.songs.map(s => s.id);
              state.selection = null;
            });
          });
        });
      }

      else if (state.tab === 'EXPORT') {
        const wmStyles = [
          ['SPOTIFY', 'Spotify'], ['APPLE_MUSIC', 'Apple Music'], ['SOUNDCLOUD', 'SoundCloud'],
          ['AUVALYS', 'Auvalys'], ['CUSTOM', 'Custom'],
        ];
        container.innerHTML =
          '<div class="ps-label">Poster size & ratio</div>' +
          '<div class="ps-flow">' +
            Object.values(E.POSTER_SHAPES).map(s =>
              '<button type="button" class="ps-pill' + (d.shape === s.key ? ' is-selected' : '') + '" data-shape="' + s.key + '">' + s.label + ' ' + s.ratio + '</button>'
            ).join('') +
          '</div>' +
          '<div class="ps-switch-row">' +
            '<span class="ps-slider-title">Watermark</span>' +
            '<button type="button" class="ps-switch' + (d.watermarkEnabled ? ' is-on' : '') + '" id="psWmToggle" aria-label="Toggle watermark"></button>' +
          '</div>' +
          (d.watermarkEnabled ? (
            '<div class="ps-flow">' +
              wmStyles.map(([k, lbl]) => '<button type="button" class="ps-pill' + (d.watermarkStyle === k ? ' is-selected' : '') + '" data-wm="' + k + '">' + lbl + '</button>').join('') +
            '</div>' +
            (d.watermarkStyle === 'CUSTOM' ? '<input type="text" class="ps-text-input" id="psWmCustomInput" maxlength="28" placeholder="Enter custom watermark..." value="' + esc(d.watermarkCustomText) + '" />' : '')
          ) : '') +
          '<div class="ps-label">Format</div>' +
          '<div class="ps-segmented">' +
            '<button type="button" class="ps-seg-btn' + (d.format === 'PNG' ? ' is-selected' : '') + '" data-fmt="PNG">PNG</button>' +
            '<button type="button" class="ps-seg-btn' + (d.format === 'JPEG' ? ' is-selected' : '') + '" data-fmt="JPEG">JPEG</button>' +
          '</div>' +
          (d.format === 'JPEG' ? sliderHtml('psJpgQ', 'Quality', d.jpegQuality + '%', 50, 100, 1, d.jpegQuality) : '') +
          '<div class="ps-hint">Size ' + sh.w + ' × ' + sh.h + ' px (' + sh.label + ' ' + sh.ratio + ')</div>' +
          '<div class="ps-flow">' +
            '<button type="button" class="ps-pill is-selected" id="psOpenShareSheetBtn">Share / Export Video & Picture</button>' +
            '<button type="button" class="ps-pill" id="psExportNowBtn">Quick save ' + d.format + '</button>' +
          '</div>';

        container.querySelectorAll('[data-shape]').forEach(btn => {
          btn.addEventListener('click', () => {
            const toKey = btn.getAttribute('data-shape');
            pushUndo();
            state.doc = E.changeDocShape(state.doc, toKey);
            scheduleRender();
            renderPanelOnly();
            updateTitlebarState();
          });
        });
        document.getElementById('psWmToggle').addEventListener('click', () => commitChange(doc => { doc.watermarkEnabled = !doc.watermarkEnabled; }));
        container.querySelectorAll('[data-wm]').forEach(btn => {
          btn.addEventListener('click', () => commitChange(doc => { doc.watermarkStyle = btn.getAttribute('data-wm'); }));
        });
        const wmInp = document.getElementById('psWmCustomInput');
        if (wmInp) wmInp.addEventListener('input', () => liveChange(doc => { doc.watermarkCustomText = wmInp.value.slice(0, 28); }));
        container.querySelectorAll('[data-fmt]').forEach(btn => {
          btn.addEventListener('click', () => commitChange(doc => { doc.format = btn.getAttribute('data-fmt'); }));
        });
        if (d.format === 'JPEG') bindSlider('psJpgQ', v => Math.round(v) + '%', v => { d.jpegQuality = Math.round(v); });
        document.getElementById('psOpenShareSheetBtn').addEventListener('click', openShareSheet);
        document.getElementById('psExportNowBtn').addEventListener('click', exportPoster);
      }
    }

    // =========================================================================
    // SHARE POSTER BOTTOM SHEET (1:1 APK PosterShareSheet.kt / Screenshot Match)
    // =========================================================================
    function fmtClock(sec) {
      const s = Math.max(0, Math.floor(sec || 0));
      return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0');
    }

    function getVideoDimensions(doc) {
      const sh = E.POSTER_SHAPES[doc.shape] || E.POSTER_SHAPES.R9x16;
      const targetLong = (doc.motion && doc.motion.videoHeight) || 1080;
      const isPortrait = sh.h >= sh.w;
      const ratio = sh.w / sh.h;
      let w, h;
      if (isPortrait) {
        w = targetLong === 1440 ? 1440 : targetLong === 720 ? 720 : 1080;
        h = Math.round(w / ratio / 2) * 2;
      } else {
        h = targetLong === 1440 ? 1440 : targetLong === 720 ? 720 : 1080;
        w = Math.round(h * ratio / 2) * 2;
      }
      return { w, h, scale: w / sh.w };
    }

    function resetExportJob() {
      if (activeExportCancel) { try { activeExportCancel(); } catch (e) {} activeExportCancel = null; }
      if (state.exportJob.blobUrl) { try { URL.revokeObjectURL(state.exportJob.blobUrl); } catch (e) {} }
      state.exportJob = { status: 'IDLE', progress: 0, output: (state.doc && state.doc.motion ? state.doc.motion.output : 'VIDEO'), blobUrl: null, blob: null, filename: '', mime: '' };
    }

    function openShareSheet() {
      if (!state.doc) return;
      if (!state.doc.motion) {
        state.doc.motion = { output: 'VIDEO', lengthSec: 10, sound: 'SONG', songIndex: 0, songStartSec: 0, videoHeight: 1080, fps: 30 };
      }
      state.sheetOpen = true;
      renderShareSheet();
    }

    function closeShareSheet() {
      state.sheetOpen = false;
      renderShareSheet();
    }

    function triggerDownloadBlob(url, filename) {
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      a.remove();
    }

    async function runShareExport() {
      if (!state.doc) return;
      const d = state.doc;
      const m = d.motion;
      const sh = E.POSTER_SHAPES[d.shape] || E.POSTER_SHAPES.R9x16;

      if (m.output === 'PICTURE') {
        state.exportJob = { status: 'RUNNING', progress: 0.4, output: 'PICTURE', blobUrl: null, blob: null, filename: '', mime: '' };
        renderShareSheet();
        await new Promise(r => setTimeout(r, 40));
        const expCanvas = document.createElement('canvas');
        E.renderPosterToCanvas(expCanvas, d, state.assets, { outScale: 1.0, selection: null });
        const isJpg = d.format === 'JPEG';
        const mime = isJpg ? 'image/jpeg' : 'image/png';
        const ext = isJpg ? 'jpg' : 'png';
        const quality = isJpg ? (d.jpegQuality / 100) : 1;
        expCanvas.toBlob((blob) => {
          if (!blob) {
            resetExportJob();
            renderShareSheet();
            showToast('Unable to export picture');
            return;
          }
          const url = URL.createObjectURL(blob);
          const fn = 'STUDIOS-Poster-' + sh.ratio.replace(':', 'x') + '-' + Date.now() + '.' + ext;
          state.exportJob = { status: 'DONE', progress: 1, output: 'PICTURE', blobUrl: url, blob, filename: fn, mime };
          renderShareSheet();
          triggerDownloadBlob(url, fn);
          showToast('Picture saved (' + sh.w + ' × ' + sh.h + ')');
        }, mime, quality);
        return;
      }

      // VIDEO or MOVING_PHOTO real browser canvas video recording
      if (typeof MediaRecorder === 'undefined') {
        showToast('Video recording not supported in this browser — saving Picture instead');
        d.motion.output = 'PICTURE';
        renderShareSheet();
        return;
      }

      const dims = getVideoDimensions(d);
      const fps = m.fps || 30;
      const durationSec = m.output === 'MOTION_PHOTO' ? Math.min(m.lengthSec || 8, 8) : (m.lengthSec || 10);
      const recCanvas = document.createElement('canvas');
      recCanvas.width = dims.w;
      recCanvas.height = dims.h;

      const mimeCandidates = ['video/mp4;codecs=avc1', 'video/webm;codecs=vp9,opus', 'video/webm;codecs=vp8,opus', 'video/webm'];
      const chosenMime = mimeCandidates.find(mt => { try { return MediaRecorder.isTypeSupported(mt); } catch (e) { return false; } }) || '';
      const ext = chosenMime.includes('mp4') ? 'mp4' : 'webm';

      let cancelled = false;
      state.exportJob = { status: 'RUNNING', progress: 0.02, output: m.output, blobUrl: null, blob: null, filename: '', mime: chosenMime || 'video/webm' };
      renderShareSheet();

      const stream = recCanvas.captureStream(fps);
      let audioEl = null;
      let audioCtx = null;

      // Optional real song audio mixing via iTunes previewUrl
      if (m.sound === 'SONG' && d.songs.length > 0) {
        const song = d.songs[Math.min(m.songIndex || 0, d.songs.length - 1)];
        if (song && song.previewUrl) {
          try {
            audioEl = new Audio();
            audioEl.crossOrigin = 'anonymous';
            audioEl.src = song.previewUrl;
            audioEl.loop = true;
            await new Promise((res) => {
              audioEl.oncanplay = res;
              audioEl.onerror = res;
              setTimeout(res, 1800);
            });
            const AC = window.AudioContext || window.webkitAudioContext;
            if (AC && audioEl.readyState >= 2) {
              audioCtx = new AC();
              const srcNode = audioCtx.createMediaElementSource(audioEl);
              const dest = audioCtx.createMediaStreamDestination();
              srcNode.connect(dest);
              const startOffset = (m.songStartSec || 0) % Math.max(1, audioEl.duration || 30);
              audioEl.currentTime = startOffset;
              await audioEl.play().catch(() => {});
              dest.stream.getAudioTracks().forEach(t => stream.addTrack(t));
            }
          } catch (e) { /* graceful silent fallback */ }
        }
      }

      const chunks = [];
      let recorder;
      try {
        recorder = new MediaRecorder(stream, chosenMime ? { mimeType: chosenMime, videoBitsPerSecond: dims.w >= 1440 ? 9000000 : dims.w >= 1080 ? 6000000 : 3500000 } : undefined);
      } catch (e) {
        recorder = new MediaRecorder(stream);
      }

      const cleanupAudio = () => {
        if (audioEl) { try { audioEl.pause(); audioEl.src = ''; } catch (e) {} audioEl = null; }
        if (audioCtx) { try { audioCtx.close(); } catch (e) {} audioCtx = null; }
      };

      activeExportCancel = () => {
        cancelled = true;
        cleanupAudio();
        try { if (recorder && recorder.state !== 'inactive') recorder.stop(); } catch (e) {}
      };

      recorder.ondataavailable = (ev) => { if (ev.data && ev.data.size > 0) chunks.push(ev.data); };
      recorder.onstop = () => {
        cleanupAudio();
        activeExportCancel = null;
        if (cancelled) {
          resetExportJob();
          renderShareSheet();
          showToast('Export cancelled');
          return;
        }
        const blob = new Blob(chunks, { type: chosenMime || 'video/webm' });
        const url = URL.createObjectURL(blob);
        const fn = 'STUDIOS-Poster-' + dims.w + 'x' + dims.h + '-' + durationSec + 's.' + ext;
        state.exportJob = { status: 'DONE', progress: 1, output: m.output, blobUrl: url, blob, filename: fn, mime: blob.type };
        renderShareSheet();
        triggerDownloadBlob(url, fn);
        showToast((m.output === 'MOTION_PHOTO' ? 'Moving photo' : 'Video') + ' ready (' + dims.w + ' × ' + dims.h + ')');
      };

      recorder.start(250);
      const totalMs = durationSec * 1000;
      const startTs = performance.now();

      const stepFrame = () => {
        if (cancelled) return;
        const elapsed = performance.now() - startTs;
        const frac = Math.min(1, elapsed / totalMs);
        const phase = (elapsed % 6000) / 6000;
        E.renderPosterToCanvas(recCanvas, d, state.assets, { outScale: dims.scale, selection: null, motionPhase: phase });
        state.exportJob.progress = Math.max(0.02, frac);
        const bar = document.getElementById('psSheetBarFill');
        const lbl = document.getElementById('psSheetProgLbl');
        if (bar) bar.style.width = Math.round(frac * 100) + '%';
        if (lbl) lbl.textContent = (m.output === 'MOTION_PHOTO' ? 'Making moving photo… ' : 'Making video… ') + Math.round(frac * 100) + '%';
        if (elapsed < totalMs) {
          setTimeout(stepFrame, Math.round(1000 / fps));
        } else {
          try { if (recorder.state !== 'inactive') recorder.stop(); } catch (e) {}
        }
      };
      stepFrame();
    }

    function renderShareSheet() {
      let backdrop = document.getElementById('psSheetBackdrop');
      if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.id = 'psSheetBackdrop';
        backdrop.className = 'ps-sheet-backdrop';
        backdrop.addEventListener('click', (e) => {
          if (e.target === backdrop) closeShareSheet();
        });
        document.body.appendChild(backdrop);
      }
      if (!state.sheetOpen || !state.doc) {
        backdrop.classList.remove('is-open');
        backdrop.innerHTML = '';
        return;
      }
      backdrop.classList.add('is-open');

      const d = state.doc;
      const m = d.motion || (d.motion = { output: 'VIDEO', lengthSec: 10, sound: 'SONG', songIndex: 0, songStartSec: 0, videoHeight: 1080, fps: 30 });
      const sh = E.POSTER_SHAPES[d.shape] || E.POSTER_SHAPES.R9x16;
      const job = state.exportJob;
      const running = job.status === 'RUNNING';
      const dis = running ? ' disabled' : '';

      let bodyHtml = '';
      if (m.output === 'PICTURE') {
        bodyHtml =
          '<div class="ps-sheet-label">Format</div>' +
          '<div class="ps-sheet-seg">' +
            '<button type="button" class="ps-sheet-seg-btn' + (d.format === 'PNG' ? ' is-selected' : '') + '" data-sh-fmt="PNG"' + dis + '>PNG</button>' +
            '<button type="button" class="ps-sheet-seg-btn' + (d.format === 'JPEG' ? ' is-selected' : '') + '" data-sh-fmt="JPEG"' + dis + '>JPEG</button>' +
          '</div>' +
          (d.format === 'JPEG' ? (
            '<div class="ps-sheet-label">Quality</div>' +
            '<div class="ps-sheet-slider-row">' +
              '<span class="ps-sheet-clock" id="psShJpgVal">' + d.jpegQuality + '%</span>' +
              '<input type="range" class="ps-sheet-range" id="psShJpgRange" min="50" max="100" step="1" value="' + d.jpegQuality + '"' + dis + ' />' +
            '</div>'
          ) : '') +
          '<div class="ps-sheet-info">' + sh.w + ' × ' + sh.h + ' px · ' + sh.label + ' ' + sh.ratio + ' · ' + d.format + '</div>';
      } else {
        const lengths = [8, 10, 12, 15];
        const songIdx = Math.min(m.songIndex || 0, Math.max(0, d.songs.length - 1));
        const activeSong = d.songs[songIdx];
        const songDur = activeSong ? (activeSong.durationSec || 180) : 180;
        const maxStart = Math.max(10, songDur - (m.lengthSec || 10));
        const curStart = Math.min(m.songStartSec || 0, maxStart);
        const startPct = Math.round((curStart / maxStart) * 100);
        const dims = getVideoDimensions(d);

        bodyHtml =
          '<div class="ps-sheet-label">Length</div>' +
          '<div class="ps-sheet-seg">' +
            lengths.map(sec => '<button type="button" class="ps-sheet-seg-btn' + (m.lengthSec === sec ? ' is-selected' : '') + '" data-sh-len="' + sec + '"' + dis + '>' + sec + ' s</button>').join('') +
          '</div>' +
          '<div class="ps-sheet-label">Sound</div>' +
          '<div class="ps-sheet-seg">' +
            '<button type="button" class="ps-sheet-seg-btn' + (m.sound === 'SONG' ? ' is-selected' : '') + '" data-sh-snd="SONG"' + dis + '>Song</button>' +
            '<button type="button" class="ps-sheet-seg-btn' + (m.sound === 'NONE' ? ' is-selected' : '') + '" data-sh-snd="NONE"' + dis + '>No sound</button>' +
          '</div>' +
          (m.sound === 'SONG' && d.songs.length > 0 ? (
            '<div class="ps-sheet-select-wrap">' +
              '<select class="ps-sheet-select" id="psShSongSelect"' + dis + '>' +
                d.songs.map((s, idx) => '<option value="' + idx + '"' + (idx === songIdx ? ' selected' : '') + '>' + esc(s.title) + '</option>').join('') +
              '</select>' +
              '<svg class="ps-sheet-select-caret" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 12 15 18 9"></polyline></svg>' +
            '</div>' +
            '<div class="ps-sheet-label">Starts at</div>' +
            '<div class="ps-sheet-slider-row">' +
              '<span class="ps-sheet-clock" id="psShStartClock">' + fmtClock(curStart) + '</span>' +
              '<input type="range" class="ps-sheet-range" id="psShStartRange" min="0" max="' + maxStart + '" step="1" value="' + curStart + '" style="background:linear-gradient(to right, #ffffff 0%, #ffffff ' + startPct + '%, #3b3e46 ' + startPct + '%, #3b3e46 100%)"' + dis + ' />' +
            '</div>'
          ) : '') +
          '<div class="ps-sheet-label">Quality</div>' +
          '<div class="ps-sheet-seg">' +
            [[720, '720p'], [1080, '1080p'], [1440, '2K']].map(([qh, lbl]) =>
              '<button type="button" class="ps-sheet-seg-btn' + (m.videoHeight === qh ? ' is-selected' : '') + '" data-sh-q="' + qh + '"' + dis + '>' + lbl + '</button>'
            ).join('') +
          '</div>' +
          '<div class="ps-sheet-label">Frame rate</div>' +
          '<div class="ps-sheet-seg">' +
            [24, 30].map(f =>
              '<button type="button" class="ps-sheet-seg-btn' + (m.fps === f ? ' is-selected' : '') + '" data-sh-fps="' + f + '"' + dis + '>' + f + '</button>'
            ).join('') +
          '</div>' +
          '<div class="ps-sheet-info">' + dims.w + ' × ' + dims.h + ' px · ' + m.fps + ' fps · ' + m.lengthSec + ' s</div>';
      }

      let footerHtml = '';
      if (job.status === 'RUNNING') {
        const pctInt = Math.round((job.progress || 0) * 100);
        const makeText = m.output === 'PICTURE' ? 'Saving picture…' : (m.output === 'MOTION_PHOTO' ? 'Making moving photo… ' + pctInt + '%' : 'Making video… ' + pctInt + '%');
        footerHtml =
          '<div class="ps-sheet-progress-head">' +
            '<span id="psSheetProgLbl">' + makeText + '</span>' +
            '<button type="button" class="ps-sheet-cancel" id="psSheetCancelBtn">Cancel</button>' +
          '</div>' +
          '<div class="ps-sheet-bar-track"><div class="ps-sheet-bar-fill" id="psSheetBarFill" style="width:' + Math.max(4, pctInt) + '%"></div></div>';
      } else if (job.status === 'DONE') {
        const readyText = job.output === 'PICTURE' ? 'Picture ready' : (job.output === 'MOTION_PHOTO' ? 'Moving photo ready' : 'Video ready');
        footerHtml =
          '<div class="ps-sheet-progress-head"><span>' + readyText + '</span></div>' +
          '<div class="ps-sheet-done-chips">' +
            '<button type="button" class="ps-sheet-chip is-primary" id="psSheetSaveAgainBtn">Save to device</button>' +
            (navigator.share ? '<button type="button" class="ps-sheet-chip" id="psSheetWebShareBtn">Share…</button>' : '') +
            '<button type="button" class="ps-sheet-chip" id="psSheetMakeAgainBtn">Make again</button>' +
          '</div>';
      } else {
        const ctaLabel = m.output === 'VIDEO' ? 'Make video' : (m.output === 'MOTION_PHOTO' ? 'Make moving photo' : 'Save picture');
        footerHtml = '<button type="button" class="ps-sheet-cta" id="psSheetMakeBtn">' + ctaLabel + '</button>';
      }

      backdrop.innerHTML =
        '<div class="ps-sheet-card">' +
          '<div class="ps-sheet-handle"></div>' +
          '<div class="ps-sheet-title">Share poster</div>' +
          '<div class="ps-sheet-seg">' +
            [['VIDEO', 'Video'], ['MOTION_PHOTO', 'Moving photo'], ['PICTURE', 'Picture']].map(([k, lbl]) =>
              '<button type="button" class="ps-sheet-seg-btn' + (m.output === k ? ' is-selected' : '') + '" data-sh-out="' + k + '"' + dis + '>' + lbl + '</button>'
            ).join('') +
          '</div>' +
          bodyHtml +
          footerHtml +
        '</div>';

      // Bind Share sheet controls
      backdrop.querySelectorAll('[data-sh-out]').forEach(btn => {
        btn.addEventListener('click', () => {
          m.output = btn.getAttribute('data-sh-out');
          resetExportJob();
          renderShareSheet();
        });
      });
      backdrop.querySelectorAll('[data-sh-len]').forEach(btn => {
        btn.addEventListener('click', () => {
          m.lengthSec = parseInt(btn.getAttribute('data-sh-len'), 10);
          resetExportJob();
          renderShareSheet();
        });
      });
      backdrop.querySelectorAll('[data-sh-snd]').forEach(btn => {
        btn.addEventListener('click', () => {
          m.sound = btn.getAttribute('data-sh-snd');
          resetExportJob();
          renderShareSheet();
        });
      });
      backdrop.querySelectorAll('[data-sh-q]').forEach(btn => {
        btn.addEventListener('click', () => {
          m.videoHeight = parseInt(btn.getAttribute('data-sh-q'), 10);
          resetExportJob();
          renderShareSheet();
        });
      });
      backdrop.querySelectorAll('[data-sh-fps]').forEach(btn => {
        btn.addEventListener('click', () => {
          m.fps = parseInt(btn.getAttribute('data-sh-fps'), 10);
          resetExportJob();
          renderShareSheet();
        });
      });
      backdrop.querySelectorAll('[data-sh-fmt]').forEach(btn => {
        btn.addEventListener('click', () => {
          d.format = btn.getAttribute('data-sh-fmt');
          resetExportJob();
          renderShareSheet();
          renderPanelOnly();
        });
      });
      const songSel = document.getElementById('psShSongSelect');
      if (songSel) {
        songSel.addEventListener('change', () => {
          m.songIndex = parseInt(songSel.value, 10) || 0;
          m.songStartSec = 0;
          resetExportJob();
          renderShareSheet();
        });
      }
      const startRange = document.getElementById('psShStartRange');
      if (startRange) {
        startRange.addEventListener('input', () => {
          const val = parseInt(startRange.value, 10) || 0;
          const max = parseInt(startRange.max, 10) || 100;
          const pctFill = Math.round((val / Math.max(1, max)) * 100);
          m.songStartSec = val;
          startRange.style.background = 'linear-gradient(to right, #ffffff 0%, #ffffff ' + pctFill + '%, #3b3e46 ' + pctFill + '%, #3b3e46 100%)';
          const clk = document.getElementById('psShStartClock');
          if (clk) clk.textContent = fmtClock(val);
        });
      }
      const jpgRange = document.getElementById('psShJpgRange');
      if (jpgRange) {
        jpgRange.addEventListener('input', () => {
          d.jpegQuality = parseInt(jpgRange.value, 10) || 92;
          const lbl = document.getElementById('psShJpgVal');
          if (lbl) lbl.textContent = d.jpegQuality + '%';
        });
      }
      const makeBtn = document.getElementById('psSheetMakeBtn');
      if (makeBtn) makeBtn.addEventListener('click', runShareExport);
      const cancelBtn = document.getElementById('psSheetCancelBtn');
      if (cancelBtn) cancelBtn.addEventListener('click', () => { if (activeExportCancel) activeExportCancel(); });
      const saveAgainBtn = document.getElementById('psSheetSaveAgainBtn');
      if (saveAgainBtn && job.blobUrl) saveAgainBtn.addEventListener('click', () => triggerDownloadBlob(job.blobUrl, job.filename));
      const makeAgainBtn = document.getElementById('psSheetMakeAgainBtn');
      if (makeAgainBtn) makeAgainBtn.addEventListener('click', () => { resetExportJob(); renderShareSheet(); });
      const webShareBtn = document.getElementById('psSheetWebShareBtn');
      if (webShareBtn && job.blob) {
        webShareBtn.addEventListener('click', async () => {
          try {
            const file = new File([job.blob], job.filename, { type: job.mime });
            if (navigator.canShare && navigator.canShare({ files: [file] })) {
              await navigator.share({ files: [file], title: 'STUDIOS Song Poster' });
            } else {
              triggerDownloadBlob(job.blobUrl, job.filename);
            }
          } catch (e) {}
        });
      }
    }

    // ---- Modals (Add/Edit Text & Add Song Search in Editor) ----
    function renderModal() {
      let backdrop = document.getElementById('psModalBackdrop');
      if (!backdrop) {
        backdrop = document.createElement('div');
        backdrop.id = 'psModalBackdrop';
        backdrop.className = 'ps-modal-backdrop';
        document.body.appendChild(backdrop);
      }
      if (!state.modal) {
        backdrop.classList.remove('is-open');
        backdrop.innerHTML = '';
        return;
      }
      backdrop.classList.add('is-open');

      if (state.modal.type === 'text') {
        const isEdit = Boolean(state.modal.editingUid);
        backdrop.innerHTML =
          '<div class="ps-modal-card">' +
            '<div class="ps-modal-head"><span>' + (isEdit ? 'Edit text' : 'Add text') + '</span></div>' +
            '<textarea id="psModalTextInput" class="ps-text-input" style="width:100%;margin:0;min-height:84px;resize:none;" maxlength="80" placeholder="Write something...">' + esc(state.modal.value) + '</textarea>' +
            '<div class="ps-modal-actions">' +
              '<button type="button" class="ps-pill" id="psModalCancel">Cancel</button>' +
              '<button type="button" class="ps-pill is-selected" id="psModalConfirm">Done</button>' +
            '</div>' +
          '</div>';
        const inp = document.getElementById('psModalTextInput');
        inp.focus();
        document.getElementById('psModalCancel').addEventListener('click', () => { state.modal = null; renderModal(); });
        document.getElementById('psModalConfirm').addEventListener('click', () => {
          const val = inp.value.replace(/\r/g, '').split('\n').slice(0, 3).join('\n').trim();
          if (!val) return;
          const sh = E.POSTER_SHAPES[state.doc.shape];
          if (isEdit) {
            commitChange(doc => {
              const t = doc.texts.find(x => x.uid === state.modal.editingUid);
              if (t) t.text = val;
            });
          } else {
            const item = { uid: uid(), text: val, style: 'CLEAN', color: -1, x: sh.w * 0.5, y: sh.h * 0.22, size: 1, turn: 0 };
            commitChange(doc => doc.texts.push(item));
            state.selection = { type: 'text', uid: item.uid };
          }
          state.modal = null;
          renderModal();
          scheduleRender();
          renderPanelOnly();
        });
      } else if (state.modal.type === 'addSong') {
        backdrop.innerHTML =
          '<div class="ps-modal-card">' +
            '<div class="ps-modal-head"><span>Add song</span><button type="button" class="ps-pill" id="psModalClose" style="min-height:30px;padding:4px 12px;font-size:12px;">Close</button></div>' +
            '<div style="display:flex;gap:8px;">' +
              '<input type="search" id="psModalSongQuery" class="ps-search-input" style="padding-left:14px;" placeholder="Search song or artist..." value="' + esc(state.modal.value) + '" />' +
              '<button type="button" class="ps-search-btn" id="psModalSongSearchBtn">Search</button>' +
            '</div>' +
            '<div style="max-height:280px;overflow-y:auto;">' +
              (state.modalSearching
                ? '<div class="ps-hint">Searching…</div>'
                : state.modalSearchResults.map(s =>
                    '<div class="ps-song-row" style="padding:8px 4px;" data-pick-modal-song="' + esc(s.id) + '">' +
                      '<div class="ps-song-cover" style="width:38px;height:38px;">' + (s.coverUrl ? '<img src="' + esc(s.coverUrl) + '" alt="" />' : '') + '</div>' +
                      '<div class="ps-song-info"><div class="ps-song-title" style="font-size:14px;">' + esc(s.title) + '</div><div class="ps-song-artist" style="font-size:12px;">' + esc(s.artist) + '</div></div>' +
                      '<span style="font-weight:700;padding:0 8px;">+</span>' +
                    '</div>'
                  ).join('')
              ) +
            '</div>' +
          '</div>';
        document.getElementById('psModalClose').addEventListener('click', () => { state.modal = null; renderModal(); });
        const qInp = document.getElementById('psModalSongQuery');
        const runModalSearch = async () => {
          const q = qInp.value.trim();
          state.modal.value = q;
          if (q.length < 2) return;
          state.modalSearching = true;
          renderModal();
          state.modalSearchResults = await searchSongsLive(q);
          state.modalSearching = false;
          renderModal();
        };
        document.getElementById('psModalSongSearchBtn').addEventListener('click', runModalSearch);
        qInp.addEventListener('keydown', (e) => { if (e.key === 'Enter') { e.preventDefault(); runModalSearch(); } });
        backdrop.querySelectorAll('[data-pick-modal-song]').forEach(row => {
          row.addEventListener('click', () => {
            const id = row.getAttribute('data-pick-modal-song');
            const song = state.modalSearchResults.find(x => x.id === id);
            if (!song) return;
            if (!state.songLibrary.some(x => x.id === song.id)) state.songLibrary.unshift(song);
            loadCoverImage(song);
            if (state.doc.songs.length < E.MAX_SONGS && !state.doc.songs.some(x => x.id === song.id)) {
              commitChange(doc => {
                doc.songs.push(song);
                doc.cards = E.arrangeCards(doc.arrangement, doc.songs.length, E.POSTER_SHAPES[doc.shape]);
                state.pickedIds = doc.songs.map(s => s.id);
              });
            }
            state.modal = null;
            renderModal();
            renderPanelOnly();
          });
        });
      }
    }

    // ---- Page Open / Close with Animated Curtain Transition ----
    async function bootstrapInitialSongs() {
      if (state.songLibrary.length > FALLBACK_SONGS.length) return;
      const term = DEFAULT_SEARCH_TERMS[Math.floor(Math.random() * DEFAULT_SEARCH_TERMS.length)];
      const found = await searchSongsLive(term);
      if (found.length) {
        state.songLibrary = found;
        if (state.open && state.stage === 'PICKER') renderPickerStage();
      }
    }

    function openPosterPage() {
      if (state.open) return;
      state.open = true;
      if (curtain) curtain.classList.add('is-active');
      // Pause any playing main-page videos
      document.querySelectorAll('video').forEach(v => { try { v.pause(); } catch (e) {} });

      setTimeout(() => {
        document.body.classList.add('is-poster-page');
        root.classList.add('is-mounted');
        renderRoot();
        bootstrapInitialSongs();
        requestAnimationFrame(() => {
          root.classList.add('is-visible');
          if (curtain) setTimeout(() => curtain.classList.remove('is-active'), 140);
        });
      }, 280);
    }

    function closePosterPage() {
      stopMotionLoop();
      state.sheetOpen = false;
      renderShareSheet();
      if (config.isStandalonePage && typeof config.onExit === 'function') {
        if (curtain) curtain.classList.add('is-active');
        setTimeout(() => config.onExit(), 280);
        return;
      }
      if (!state.open) return;
      state.open = false;
      if (curtain) curtain.classList.add('is-active');
      root.classList.remove('is-visible');
      setTimeout(() => {
        root.classList.remove('is-mounted');
        document.body.classList.remove('is-poster-page');
        if (curtain) setTimeout(() => curtain.classList.remove('is-active'), 120);
      }, 300);
    }

    window.addEventListener('resize', () => {
      if (state.open && state.stage === 'EDITOR') scheduleRender();
    });

    if (config.isStandalonePage) {
      root.classList.add('is-mounted');
      renderRoot();
      bootstrapInitialSongs();
      requestAnimationFrame(() => root.classList.add('is-visible'));
    }

    return { openPosterPage, closePosterPage };
  }

  global.initStudiosPosterStudio = initPosterStudio;
})(typeof window !== 'undefined' ? window : globalThis);
