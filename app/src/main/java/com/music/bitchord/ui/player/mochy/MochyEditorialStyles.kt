package com.music.bitchord.ui.player.mochy

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// 3. MOCHY POSTER PLAYER (Circle corner cover + CoverRing rim seek & visualizer + Expressive text)
// =================================================================================================

private val PosterRingPush = 34.dp
private val PosterExpandSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 340f)
private val PosterCollapseSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 170f)

private fun ringLerp(a: Float, b: Float, t: Float) = a + (b - a) * t

@Composable
fun MochyPosterStyle(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    actions: MochyPlayerActions,
    modifier: Modifier = Modifier,
) {
    val bgKey by SpotifyModState.mochyFlagshipBg.collectAsStateWithLifecycle()
    val showVisualizer by SpotifyModState.mochyPosterVisualizer.collectAsStateWithLifecycle()
    val animatedCanvasEnabled by com.music.bitchord.data.settings.AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val labelStyle = remember {
        TextStyle(
            fontFamily = MochyInterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = Color.White,
        )
    }
    var menuOpen by remember { mutableStateOf(false) }

    // Fetch song Canvas (Spotify / Apple Music source from Studios' CanvasRepository) for Poster cover
    var canvasArtwork by remember(session.song.videoId, animatedCanvasEnabled, session.isPreview) {
        mutableStateOf(
            if (animatedCanvasEnabled && !session.isPreview) com.music.bitchord.data.canvas.CanvasRepository.cached(session.song) else null,
        )
    }
    LaunchedEffect(session.song.videoId, session.song.albumName, animatedCanvasEnabled, session.isPreview) {
        if (!animatedCanvasEnabled || session.isPreview) {
            canvasArtwork = null
            return@LaunchedEffect
        }
        if (canvasArtwork == null && session.song.albumName == null) {
            delay(650L)
        }
        val fetched = runCatching { com.music.bitchord.data.canvas.CanvasRepository.canvasFor(session.song) }.getOrNull()
        if (fetched != null) canvasArtwork = fetched
    }

    // Real audio-reactive frequency spectrum (zero overhead when visualizer OFF or paused)
    val spectrum = com.music.bitchord.playback.mochy.rememberLiveAudioSpectrum(
        active = showVisualizer && session.isPlaying && !session.isPreview && !menuOpen,
        positionMsProvider = session.positionProvider,
    )

    // CoverRing interactive expand state
    val ringExpand = remember { Animatable(0f) }
    var ringDragging by remember { mutableStateOf(false) }
    var ringScrubFrac by remember { mutableFloatStateOf(0f) }
    var pendingSeekFrac by remember { mutableFloatStateOf(-1f) }

    LaunchedEffect(pendingSeekFrac) {
        if (pendingSeekFrac >= 0f) {
            delay(420L)
            if (!ringDragging) pendingSeekFrac = -1f
        }
    }

    LaunchedEffect(session.song.videoId, session.isPlaying, session.isPreview) {
        if (session.isPreview || !session.isPlaying) return@LaunchedEffect
        ringExpand.animateTo(1f, PosterExpandSpring)
        delay(3000L)
        if (!ringDragging) ringExpand.animateTo(0f, PosterCollapseSpring)
    }

    val dur = session.safeDurationMs
    val lines = remember(session.lyrics) { session.syncedLyrics }
    val hasSynced = session.hasSyncedLyrics
    val offsetMs = session.lyricsOffsetMs.toLong()
    val latestDur by androidx.compose.runtime.rememberUpdatedState(dur)
    val latestActions by androidx.compose.runtime.rememberUpdatedState(actions)
    val latestShowVis by androidx.compose.runtime.rememberUpdatedState(showVisualizer)
    val latestMenuOpen by androidx.compose.runtime.rememberUpdatedState(menuOpen)

    Box(
        modifier = modifier
            .fillMaxSize()
            .mochySongSwipe(
                enabled = !session.isPreview && !menuOpen && !ringDragging,
                onNext = actions.onNext,
                onPrevious = actions.onPrevious,
            ),
    ) {
        MochyBackdrop(
            artworkUrl = session.song.thumbnailUrl,
            tones = tones,
            styleKey = bgKey,
            animate = session.isPlaying,
            modifier = Modifier.fillMaxSize(),
        )

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight
            val density = LocalDensity.current
            val w = maxWidth
            val h = maxHeight

            val posterUnit = if (isLandscape) minOf(h, w * 0.46f) else minOf(w, h * 0.50f)
            val circleCenter = if (isLandscape) Offset(0.04f, 0.30f) else Offset(0.13f, 0.06f)
            val circleRadiusFrac = if (isLandscape) 0.953f else 1.14f
            val unitPx = with(density) { posterUnit.toPx() }
            val pushPx = with(density) { PosterRingPush.toPx() }
            val cPx = Offset(circleCenter.x * unitPx, circleCenter.y * unitPx)
            val rPx = circleRadiusFrac * unitPx
            val wPx = with(density) { w.toPx() }
            val hPx = with(density) { h.toPx() }

            var pillsRect by remember { mutableStateOf<Rect?>(null) }
            val latestPillsRect by androidx.compose.runtime.rememberUpdatedState(pillsRect)

            fun angleAtX(x: Float, r: Float): Float {
                val dx = (x - cPx.x).coerceIn(-r * 0.999f, r * 0.999f)
                return Math.toDegrees(atan2(sqrt((r * r - dx * dx).coerceAtLeast(0f)), dx).toDouble()).toFloat()
            }

            fun angleAtY(y: Float, r: Float): Float {
                val dy = (y - cPx.y).coerceIn(-r * 0.999f, r * 0.999f)
                return Math.toDegrees(atan2(dy, sqrt((r * r - dy * dy).coerceAtLeast(0f))).toDouble()).toFloat()
            }

            fun barRadius(e: Float): Float = rPx + ringLerp(-15f, 22f, e) * density.density

            fun barEnds(e: Float): Pair<Float, Float> {
                val r = barRadius(e)
                val from = ringLerp(26f, 64f, e) * density.density
                val to = ringLerp(26f, 52f, e) * density.density
                return if (!isLandscape) {
                    angleAtX(from, r) to angleAtX(wPx - to, r)
                } else {
                    angleAtY(from, r) to angleAtY(hPx - to, r)
                }
            }

            // Great circular cover swung in from top-left (or left edge in landscape), with live Spotify/Apple Canvas video!
            MochyCircleCover(
                artworkUrl = session.song.thumbnailUrl,
                canvas = if (animatedCanvasEnabled && !session.isPreview) canvasArtwork else null,
                isPlaying = session.isPlaying && !menuOpen,
                center = cPx,
                radius = rPx,
                modifier = Modifier
                    .fillMaxWidth(if (isLandscape) 0.56f else 1f)
                    .fillMaxHeight(if (isLandscape) 1f else 0.62f),
            )

            fun barsSpanRange(): Pair<Float, Float> = if (!isLandscape) {
                angleAtX(14f * density.density, rPx) to angleAtX(wPx - 10f * density.density, rPx)
            } else {
                angleAtY(10f * density.density, rPx) to angleAtY(hPx - 10f * density.density, rPx)
            }

            val gestureGuard = LocalMochyGestureGuard.current
            val hostView = androidx.compose.ui.platform.LocalView.current
            val edgeWPx = with(density) { 48.dp.toPx().toInt() }
            val maxExclH = with(density) { 196.dp.toPx().toInt() }
            val exclMid = (cPx.y + rPx * 0.85f).toInt().coerceAtLeast(0)
            val exclHalf = maxExclH / 2
            val exclTop = (exclMid - exclHalf).coerceAtLeast(0)
            val exclBot = (exclMid + exclHalf).coerceAtMost(hPx.toInt().coerceAtLeast(exclTop))
            val exclRight = (wPx.toInt() - edgeWPx).coerceAtLeast(0)
            androidx.compose.runtime.DisposableEffect(session.isPreview, hostView, exclTop, exclBot, exclRight) {
                if (!session.isPreview && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val safeW = wPx.toInt().coerceAtLeast(0)
                    val safeEdge = minOf(edgeWPx, safeW).coerceAtLeast(0)
                    val safeRight = exclRight.coerceIn(0, safeW)
                    runCatching {
                        hostView.systemGestureExclusionRects = listOf(
                            android.graphics.Rect(0, exclTop, safeEdge, exclBot),
                            android.graphics.Rect(safeRight, exclTop, safeW, exclBot),
                        )
                    }
                }
                onDispose {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        runCatching { hostView.systemGestureExclusionRects = emptyList() }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(session.isPreview, cPx, rPx, isLandscape, wPx, hPx, gestureGuard) {
                        if (session.isPreview) return@pointerInput
                        awaitEachGesture {
                            if (latestMenuOpen) return@awaitEachGesture
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

                            // Never steal touches from Love / Prev / Play / Next pills or top-right menu button!
                            val pillHitPad = 14.dp.toPx()
                            val pRect = latestPillsRect
                            if (pRect != null && pRect.inflate(pillHitPad).contains(down.position)) {
                                return@awaitEachGesture
                            }
                            if (down.position.x > wPx - 78.dp.toPx() && down.position.y < 92.dp.toPx()) {
                                return@awaitEachGesture
                            }

                            val d = hypot(down.position.x - cPx.x, down.position.y - cPx.y)
                            val visOn = latestShowVis
                            // Covers BOTH resting arc (rPx - 15dp) AND full expanded frequency wave (rPx + 97dp)
                            val innerBand = rPx - 44.dp.toPx()
                            val outerBand = if (visOn) rPx + 108.dp.toPx() else rPx + 58.dp.toPx()
                            if (d < innerBand || d > outerBand) return@awaitEachGesture

                            val (s0, e0) = if (visOn) barsSpanRange() else barEnds(1f)
                            val ang0 = Math.toDegrees(atan2((down.position.y - cPx.y).toDouble(), (down.position.x - cPx.x).toDouble())).toFloat()
                            val angMargin = if (visOn) 14f else 20f
                            if (ang0 !in (minOf(s0, e0) - angMargin)..(maxOf(s0, e0) + angMargin)) return@awaitEachGesture

                            down.consume()
                            gestureGuard?.begin()
                            ringDragging = true
                            try {
                                scope.launch { ringExpand.animateTo(1f, PosterExpandSpring) }
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                var lastTick = -1L

                                fun fracAt(pt: Offset): Float {
                                    val (st, en) = if (latestShowVis) barsSpanRange() else barEnds(1f)
                                    val a = Math.toDegrees(atan2((pt.y - cPx.y).toDouble(), (pt.x - cPx.x).toDouble())).toFloat()
                                    val span = (en - st).takeIf { abs(it) > 0.01f } ?: 1f
                                    return ((a - st) / span).coerceIn(0f, 1f)
                                }

                                val startFrac = fracAt(down.position)
                                ringScrubFrac = startFrac
                                lastTick = ((startFrac * latestDur) / 10_000L).toLong()

                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    ch.consume()
                                    if (!ch.pressed) break
                                    val f = fracAt(ch.position)
                                    ringScrubFrac = f
                                    val tick = ((f * latestDur) / 10_000L).toLong()
                                    if (tick != lastTick) {
                                        if (lastTick >= 0L) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastTick = tick
                                    }
                                }
                                val finalFrac = ringScrubFrac.coerceIn(0f, 1f)
                                pendingSeekFrac = finalFrac
                                latestActions.onSeekTo((finalFrac * latestDur).toLong())
                            } finally {
                                ringDragging = false
                                gestureGuard?.end()
                                scope.launch {
                                    delay(1400L)
                                    if (!ringDragging) ringExpand.animateTo(0f, PosterCollapseSpring)
                                }
                            }
                        }
                    },
            ) {
                spectrum.frame.longValue
                val expand = ringExpand.value
                val activeFrac = when {
                    ringDragging -> ringScrubFrac
                    pendingSeekFrac >= 0f -> pendingSeekFrac
                    else -> (position.positionMs().toFloat() / dur).coerceIn(0f, 1f)
                }
                val liveMs = (activeFrac * dur).toLong()
                val arcR = barRadius(expand)
                val strokeW = ringLerp(3.5f, 7f, expand).dp.toPx()
                val (startAng, endAng) = barEnds(expand)
                val sweepTotal = endAng - startAng
                val topLeft = Offset(cPx.x - arcR, cPx.y - arcR)
                val arcSize = androidx.compose.ui.geometry.Size(arcR * 2f, arcR * 2f)
                val inkAlpha = ringLerp(0.42f, 1f, expand)

                drawArc(
                    color = Color.White.copy(alpha = 0.38f * inkAlpha),
                    startAngle = startAng,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokeW, cap = StrokeCap.Round),
                )
                val playedSweep = sweepTotal * activeFrac
                drawArc(
                    color = Color.White.copy(alpha = 0.96f * inkAlpha),
                    startAngle = startAng,
                    sweepAngle = if (abs(playedSweep) < 0.01f) 0.01f * sign(sweepTotal) else playedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokeW, cap = StrokeCap.Round),
                )
                // Crisp thumb indicator dot along the seek arc for clear drag/hold feedback
                val thumbRad = (startAng + playedSweep) * (PI.toFloat() / 180f)
                val thumbAt = Offset(cPx.x + cos(thumbRad) * arcR, cPx.y + sin(thumbRad) * arcR)
                drawCircle(
                    color = Color.White.copy(alpha = maxOf(0.65f, inkAlpha)),
                    radius = if (ringDragging) 7.5.dp.toPx() else ringLerp(4f, 5.5f, expand).dp.toPx(),
                    center = thumbAt,
                )

                // Tangent timestamps at both arc ends (fade in as ring expands)
                val labelShown = ((expand - 0.3f) / 0.7f).coerceIn(0f, 1f)
                if (labelShown > 0.005f && dur > 1L) {
                    val toward = sign(sweepTotal)
                    fun drawRingTime(text: String, endDeg: Float, outward: Float) {
                        val layout = measurer.measure(text, labelStyle)
                        val gapPx = (layout.size.width / 2f) + (8f + 10f * (1f - labelShown)).dp.toPx()
                        val gapDeg = Math.toDegrees((gapPx / arcR.coerceAtLeast(1f)).toDouble()).toFloat()
                        val deg = endDeg + outward * gapDeg
                        val rad = deg * (PI.toFloat() / 180f)
                        val at = Offset(cPx.x + cos(rad) * arcR, cPx.y + sin(rad) * arcR)
                        var turn = deg - 90f
                        while (turn > 90f) turn -= 180f
                        while (turn < -90f) turn += 180f
                        val s = 0.86f + 0.14f * labelShown
                        rotate(turn, at) {
                            scale(s, s, at) {
                                drawText(
                                    textLayoutResult = layout,
                                    topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f),
                                    alpha = labelShown,
                                )
                            }
                        }
                    }
                    drawRingTime(formatMochyTime(liveMs), startAng, -toward)
                    drawRingTime(formatMochyTime(dur), endAng, toward)
                }

                // Real audio-reactive FFT visualizer bars (exact Mochy CoverRing geometry: 5dp stroke, 50dp maxLen)
                if (showVisualizer) {
                    val barsSpan = barsSpanRange()
                    val spanRad = Math.toRadians(abs(barsSpan.first - barsSpan.second).toDouble()).toFloat()
                    val count = ((rPx * spanRad) / 21.dp.toPx()).toInt().coerceIn(12, 40)
                    val gap = (13f + 34f * expand).dp.toPx()
                    val minLen = 5.dp.toPx()
                    val maxLen = 56.dp.toPx()
                    val barAlpha = 0.72f * (1f - 0.25f * expand)
                    val useRealFft = !session.isPreview && (spectrum.hasSignal || !spectrum.isSettled())
                    for (i in 0 until count) {
                        val bf = if (count == 1) 0f else i.toFloat() / (count - 1)
                        val deg = barsSpan.first + (barsSpan.second - barsSpan.first) * bf
                        val rad = deg * (PI.toFloat() / 180f)
                        val energy = if (useRealFft) {
                            spectrum.sample(count, i).coerceIn(0f, 1f)
                        } else {
                            // Exact Mochy CoverRing.kt resting preview shape
                            0.35f + 0.3f * sin(i * 0.9f) * sin(i * 0.37f + 1f)
                        }
                        val taper = if (!isLandscape) 0.72f + 0.28f * bf.coerceAtMost(0.25f) / 0.25f else 1f
                        val len = minLen + (maxLen - minLen) * energy * taper
                        val sx = cPx.x + (rPx + gap) * cos(rad)
                        val sy = cPx.y + (rPx + gap) * sin(rad)
                        val ex = cPx.x + (rPx + gap + len) * cos(rad)
                        val ey = cPx.y + (rPx + gap + len) * sin(rad)
                        drawLine(
                            color = Color.White.copy(alpha = if (bf <= activeFrac) (barAlpha + 0.28f).coerceAtMost(0.96f) else barAlpha * 0.62f),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Expressive lyrics / poster title area + credit lines powered by exact Mochy ExpressiveLyrics
            if (!isLandscape) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(
                            top = (posterUnit * 1.24f).coerceAtMost(h * 0.58f) + (if (showVisualizer) 34.dp else 8.dp),
                            start = 26.dp,
                            end = 22.dp + 59.dp + 14.dp,
                            bottom = 32.dp,
                        ),
                ) {
                    MochyPosterTextBlock(
                        lines = if (hasSynced) lines else emptyList(),
                        position = position,
                        offsetMs = offsetMs,
                        isPlaying = session.isPlaying,
                        title = session.song.title,
                        artist = session.song.artist,
                        tones = tones,
                        baseSize = 42.sp,
                        smallTitleSize = 19.sp,
                        gap = 10.dp,
                        isPreview = session.isPreview,
                        onOpenLyrics = actions.onOpenLyrics,
                        onOpenArtist = if (!session.isPreview && actions.onOpenArtist != null && session.song.artist.isNotBlank()) {
                            { actions.onOpenArtist.invoke(session.song.artistId, session.song.artist) }
                        } else null,
                        push = { Offset(0f, ringExpand.value * pushPx) },
                    )
                }

                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 22.dp, bottom = 32.dp)
                        .onPlaced { coords ->
                            pillsRect = coords.boundsInParent()
                        },
                ) {
                    MochyTurntablePills(session, actions, tones, horizontal = false)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(
                            start = maxOf(posterUnit * 1.06f, w * 0.50f) + (if (showVisualizer) 28.dp else 8.dp),
                            end = 24.dp,
                            top = 74.dp,
                            bottom = 24.dp,
                        ),
                ) {
                    MochyPosterTextBlock(
                        lines = if (hasSynced) lines else emptyList(),
                        position = position,
                        offsetMs = offsetMs,
                        isPlaying = session.isPlaying,
                        title = session.song.title,
                        artist = session.song.artist,
                        tones = tones,
                        baseSize = 36.sp,
                        smallTitleSize = 18.sp,
                        gap = 8.dp,
                        isPreview = session.isPreview,
                        onOpenLyrics = actions.onOpenLyrics,
                        onOpenArtist = if (!session.isPreview && actions.onOpenArtist != null && session.song.artist.isNotBlank()) {
                            { actions.onOpenArtist.invoke(session.song.artistId, session.song.artist) }
                        } else null,
                        push = { Offset(ringExpand.value * pushPx, 0f) },
                    )
                }

                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 16.dp, end = 74.dp)
                        .onPlaced { coords ->
                            pillsRect = coords.boundsInParent()
                        },
                ) {
                    MochyTurntablePills(session, actions, tones, horizontal = true)
                }
            }

            // Exact Mochy top-center handle pill
            if (!session.isPreview) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 10.dp)
                        .width(64.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.78f)),
                )
            }
        }

        if (!session.isPreview) {
            MochyStyleMenu(
                style = PlayerStyle.POSTER,
                open = menuOpen,
                onOpenChange = { menuOpen = it },
                tones = tones,
                session = session,
                actions = actions,
                atBottom = false,
                edge = 26.dp,
                end = 22.dp,
                buttonSize = 40.dp,
                pill = true,
                buttonIconRes = com.music.bitchord.R.drawable.expand_more,
            )
        }
    }
}

/**
 * Matches Mochy `PosterText`: full `MochyExpressiveLyrics` word-by-word animated performance,
 * and expressive giant title that smoothly slides down and shrinks into its small credit slot when lyrics are present.
 */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.MochyPosterTextBlock(
    lines: List<LyricLine>,
    position: MochyLivePosition,
    offsetMs: Long,
    isPlaying: Boolean,
    title: String,
    artist: String,
    tones: StyleTones,
    baseSize: TextUnit,
    smallTitleSize: TextUnit,
    gap: Dp,
    isPreview: Boolean,
    onOpenLyrics: () -> Unit,
    onOpenArtist: (() -> Unit)? = null,
    push: () -> Offset,
) {
    val hasLyrics = lines.isNotEmpty()
    val found = remember { Animatable(if (hasLyrics) 1f else 0f) }
    LaunchedEffect(hasLyrics) {
        found.animateTo(
            if (hasLyrics) 1f else 0f,
            tween(820, easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)),
        )
    }
    val titleShown by remember { derivedStateOf { found.value < 0.999f } }
    val places = remember { arrayOfNulls<LayoutCoordinates>(3) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .graphicsLayer {
                val o = push()
                translationX = o.x
                translationY = o.y
            }
            .onPlaced { places[0] = it },
    ) {
        if (hasLyrics) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val f = found.value
                        if (f < 0.999f) alpha = ((f - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    }
                    .clickable(enabled = !isPreview) { onOpenLyrics() },
            ) {
                MochyExpressiveLyrics(
                    lines = lines,
                    position = position,
                    offsetMs = offsetMs,
                    isPlaying = isPlaying,
                    color = tones.ink,
                    baseSize = baseSize,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (titleShown) {
            Box(
                modifier = Modifier
                    .onPlaced { places[1] = it }
                    .graphicsLayer {
                        val f = found.value
                        val column = places[0]
                        val from = places[1]
                        val to = places[2]
                        if (f > 0.0005f && column != null && from != null && to != null &&
                            column.isAttached && from.isAttached && to.isAttached
                        ) {
                            val a = column.localPositionOf(from, Offset.Zero)
                            val b = column.localPositionOf(to, Offset.Zero)
                            translationX = (b.x - a.x) * f
                            translationY = (b.y - a.y) * f
                        }
                        val s = 1f + (smallTitleSize.value / baseSize.value - 1f) * f
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0f, 0f)
                        alpha = 1f - ((f - 0.6f) / 0.35f).coerceIn(0f, 1f)
                    },
            ) {
                MochyExpressiveTitle(
                    text = title,
                    baseSize = baseSize,
                    color = tones.ink,
                )
            }
        }
    }
    Spacer(Modifier.height(gap))
    if (artist.isNotBlank()) {
        Text(
            text = artist,
            color = tones.inkSoft,
            style = mochyPosterType(13.5.sp, FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .then(if (onOpenArtist != null) Modifier.clickable(onClick = onOpenArtist) else Modifier)
                .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2500, repeatDelayMillis = 2500, velocity = 26.dp),
        )
    }
    Spacer(Modifier.height(3.dp))
    Text(
        text = title,
        color = tones.inkSoft.copy(alpha = 0.90f),
        style = mochyPosterType(smallTitleSize, FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .onPlaced { places[2] = it }
            .graphicsLayer {
                alpha = ((found.value - 0.6f) / 0.4f).coerceIn(0f, 1f)
            }
            .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2500, repeatDelayMillis = 2500, velocity = 26.dp),
    )
}

@Composable
private fun MochyCircleCover(
    artworkUrl: String?,
    canvas: com.music.bitchord.data.canvas.CanvasArtwork? = null,
    isPlaying: Boolean = false,
    center: Offset,
    radius: Float,
    modifier: Modifier = Modifier,
) {
    val shape = remember(center, radius) {
        GenericShape { _, _ ->
            addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
        }
    }
    Box(
        modifier = modifier.drawBehind {
            if (radius <= 0f) return@drawBehind
            drawCircle(
                brush = Brush.radialGradient(
                    0.90f to Color.Black.copy(alpha = 0.24f),
                    1f to Color.Transparent,
                    center = center + Offset(0f, 10.dp.toPx()),
                    radius = radius * 1.06f,
                ),
                radius = radius * 1.06f,
                center = center + Offset(0f, 10.dp.toPx()),
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Color.White.copy(alpha = 0.06f))
                .drawWithContent {
                    drawContent()
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.82f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.28f),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                },
        ) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (canvas != null) {
                androidx.compose.runtime.key(canvas.url) {
                    com.music.bitchord.ui.player.AndroidCanvasArtworkPlayer(
                        canvas = canvas,
                        isPlaying = isPlaying,
                        contentMode = com.music.bitchord.ui.player.CanvasContentMode.CROP,
                        nowPlaying = true,
                        frameCapturePx = 0,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpressivePosterTitle(
    text: String,
    baseSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val words = remember(text) { text.split(' ').filter { it.isNotBlank() } }
    val emphasised = remember(words) {
        words.withIndex().filter { it.value.length >= 3 }.minByOrNull { it.value.length }?.index ?: -1
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        words.forEachIndexed { idx, word ->
            val scale = when {
                idx == emphasised && words.size > 1 -> 1.38f
                word.length >= 11 -> 0.74f
                word.length >= 9 -> 0.86f
                else -> 1f
            }
            Text(
                text = word,
                color = color,
                style = mochyPosterType(baseSize * scale, FontWeight.Bold),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// =================================================================================================
// 4. MOCHY TIMELINE PLAYER (Two-tone playhead split + giant draggable riding timestamps)
// =================================================================================================
// ---- Shared Mochy RidingTimes playhead split (draggable to seek!) -------------------------------

@Composable
private fun MochyRidingTimesSplit(
    tones: StyleTones,
    session: MochyPlayerSession,
    position: MochyLivePosition,
    actions: MochyPlayerActions,
    landscape: Boolean,
    topReserve: Dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer()
    val dur = session.safeDurationMs
    val totalStr = remember(dur) { formatMochyTime(dur) }
    val timeSize = if (landscape) 54.sp else 64.sp
    val timeStyle = remember(timeSize) { mochyPosterType(timeSize, FontWeight.Bold) }
    val timeW = remember(totalStr, timeStyle) { measurer.measure(totalStr, timeStyle).size.width.toFloat() }
    val timeH = remember(timeStyle) { measurer.measure("0:00", timeStyle).size.height.toFloat() }

    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val playedSec by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    val shownMs = if (dragging) (dragFrac * dur).toLong() else playedSec * 1000L

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val (lo, hi) = with(density) {
            if (!landscape) {
                val top = topReserve.toPx() + timeH
                val bottom = hPx - 102.dp.toPx() - timeH
                top to bottom.coerceAtLeast(top)
            } else {
                val left = 24.dp.toPx() + timeW + 12.dp.toPx()
                val right = wPx - 78.dp.toPx() - timeW - 12.dp.toPx()
                left to right.coerceAtLeast(left)
            }
        }
        val fracProvider = { if (dragging) dragFrac else (position.positionMs().toFloat() / dur).coerceIn(0f, 1f) }
        val linePxProvider = { lo + (hi - lo) * fracProvider() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val split = if (landscape) linePxProvider() / wPx else linePxProvider() / hPx
                    drawMochySplit(tones, vertical = !landscape, boundary = split)
                }
                .pointerInput(dur, lo, hi, landscape, session.isPreview) {
                    if (session.isPreview) return@pointerInput
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startCoord = if (landscape) down.position.x else down.position.y
                        val inBand = startCoord in (lo - 56.dp.toPx())..(hi + 56.dp.toPx())
                        if (!inBand) return@awaitEachGesture
                        var travel = Offset.Zero
                        var grabbed = false
                        val span = (hi - lo).coerceAtLeast(1f)
                        var lastTick = -1L
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            if (!grabbed) {
                                travel += ch.positionChange()
                                if (travel.getDistance() < slop) continue
                                val along = if (landscape) abs(travel.x) else abs(travel.y)
                                val cross = if (landscape) abs(travel.y) else abs(travel.x)
                                // Require dominant movement along the timeline axis so horizontal song swipe still works
                                if (along < cross * 1.15f) return@awaitEachGesture
                                grabbed = true
                                dragging = true
                                val f = ((startCoord - lo) / span).coerceIn(0f, 1f)
                                dragFrac = f
                                lastTick = ((f * dur).toLong()) / 10_000L
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            ch.consume()
                            val c = if (landscape) ch.position.x else ch.position.y
                            val f = ((c - lo) / span).coerceIn(0f, 1f)
                            dragFrac = f
                            val tick = ((f * dur).toLong()) / 10_000L
                            if (tick != lastTick) {
                                lastTick = tick
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        if (grabbed) {
                            actions.onSeekTo((dragFrac * dur).toLong())
                            dragging = false
                        }
                    }
                },
        ) {
            val gapPx = with(density) { 8.dp.toPx() }
            val startPx = with(density) { 24.dp.toPx() }
            val bottomPx = with(density) { 28.dp.toPx() }

            Text(
                text = formatMochyTime(shownMs),
                color = tones.ink,
                style = timeStyle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.layout { measurable, constraints ->
                    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        if (!landscape) {
                            p.place(startPx.toInt(), (linePxProvider() - p.height - gapPx * 0.4f).toInt())
                        } else {
                            p.place((linePxProvider() - p.width - gapPx * 1.4f).toInt(), (hPx - bottomPx - p.height).toInt())
                        }
                    }
                },
            )

            Text(
                text = totalStr,
                color = tones.ink.copy(alpha = 0.74f),
                style = timeStyle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.layout { measurable, constraints ->
                    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        if (!landscape) {
                            p.place(startPx.toInt(), (linePxProvider() + gapPx * 0.5f).toInt())
                        } else {
                            p.place((linePxProvider() + gapPx * 1.4f).toInt(), (hPx - bottomPx - p.height).toInt())
                        }
                    }
                },
            )

            content()
        }
    }
}
