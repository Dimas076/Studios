package com.music.bitchord.ui.player.mochy

import com.music.bitchord.ui.tr
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.toBitmap
import coil3.size.Size as CoilSize
import com.music.bitchord.R
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.data.canvas.CanvasRepository
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.player.AndroidCanvasArtworkPlayer
import com.music.bitchord.ui.player.CanvasContentMode
import com.music.bitchord.ui.rewarp.BackdropBlurTransformation
import com.music.bitchord.ui.rewarp.boxBlurPixels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Exact Mochy-Music BedsideTilesStyle matching vid2_021511.mp4

private const val MusicShare = 0.54f
private const val MusicPages = 2
private const val InfoPages = 5
private val BedsideOrange = Color(0xFFF4A68C)
private val ThumbShape = RoundedCornerShape(8.dp)
private val CardShape = RoundedCornerShape(26.dp)
private val CardCoverShape = RoundedCornerShape(14.dp)
private val CardFill = Color(0xFF1C1C1E)
private val BarWidth = 14.dp
private val BarGap = 20.dp
private val BarRest = 14.dp
private val DigitSlide = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.85f, stiffness = 260f)
private val HandSpring = spring<Float>(dampingRatio = 0.62f, stiffness = 140f)

@Immutable
private data class BedsideClockData(
    val hours: String,
    val minutes: String,
    val shortDate: String,
    val hour24: Int,
    val minute: Int,
)

@Composable
private fun rememberBedsideClockData(live: Boolean): BedsideClockData {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    if (live) {
        DisposableEffect(context) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    now = System.currentTimeMillis()
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            onDispose { runCatching { context.unregisterReceiver(receiver) } }
        }
    }
    return remember(now, context) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val is24 = DateFormat.is24HourFormat(context)
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val shownH = if (is24) h24 else (h24 % 12).takeIf { it != 0 } ?: 12
        val shortDate = DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEd"), cal)
            .toString()
            .lowercase(Locale.getDefault())
        BedsideClockData(
            hours = shownH.toString().padStart(2, '0'),
            minutes = m.toString().padStart(2, '0'),
            shortDate = shortDate,
            hour24 = h24,
            minute = m,
        )
    }
}

@Composable
private fun rememberBedsideTileTint(tones: StyleTones): Color {
    val tintKey by SpotifyModState.mochyBedsideNightTint.collectAsStateWithLifecycle()
    return when (tintKey) {
        "ORANGE" -> BedsideOrange
        "COVER" -> tones.accent
        else -> Color.White
    }
}

private class BedsideTileRest(
    val chrome: Animatable<Float, *>,
    val sleep: Animatable<Float, *>,
    val drift: Animatable<Offset, *>,
    val wake: () -> Unit,
    val watcher: Modifier,
)

@Composable
private fun rememberBedsideTileRest(live: Boolean, saver: Boolean): BedsideTileRest {
    val scope = rememberCoroutineScope()
    val chrome = remember { Animatable(1f) }
    val sleep = remember { Animatable(0f) }
    val drift = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var lastTouch by remember { mutableLongStateOf(android.os.SystemClock.uptimeMillis()) }
    val wake = remember(scope) {
        {
            lastTouch = android.os.SystemClock.uptimeMillis()
            scope.launch { chrome.animateTo(1f, tween(180)) }
            scope.launch { sleep.animateTo(0f, tween(220)) }
            scope.launch { drift.animateTo(Offset.Zero, tween(220)) }
            Unit
        }
    }
    LaunchedEffect(live, lastTouch, saver) {
        if (!live) return@LaunchedEffect
        delay(4_000L)
        chrome.animateTo(0f, tween(500))
        if (saver) {
            delay(11_000L)
            sleep.animateTo(1f, tween(900))
            while (true) {
                delay(45_000L)
                val dx = ((-14..14).random()).toFloat()
                val dy = ((-14..14).random()).toFloat()
                drift.animateTo(Offset(dx, dy), tween(2400))
            }
        }
    }
    val watcher = if (!live) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            wake()
        }
    }
    return remember(chrome, sleep, drift, wake, watcher) {
        BedsideTileRest(chrome, sleep, drift, wake, watcher)
    }
}

@Composable
fun MochyBedsideStyle(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    actions: MochyPlayerActions,
    modifier: Modifier = Modifier,
) {
    val saver by SpotifyModState.mochyBedsideScreenSaver.collectAsStateWithLifecycle()
    val animatedCanvasEnabled by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val ink = rememberBedsideTileTint(tones)
    val clock = rememberBedsideClockData(live = !session.isPreview)
    val rest = rememberBedsideTileRest(live = !session.isPreview, saver = saver)
    val greyFilter = remember(rest.sleep.value) {
        val sat = 1f - rest.sleep.value * 0.85f
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(sat) })
    }
    var menuOpen by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var leftLuminance by remember(session.song.thumbnailUrl) { mutableStateOf(0.22f) }
    LaunchedEffect(session.song.thumbnailUrl, context) {
        val url = session.song.thumbnailUrl?.takeIf { it.isNotBlank() } ?: run {
            leftLuminance = 0.22f
            return@LaunchedEffect
        }
        val lum = withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(CoilSize(8, 8))
                    .allowHardware(false)
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp = (res as? SuccessResult)?.image?.toBitmap(8, 8) ?: return@runCatching 0.22f
                var sum = 0f
                var count = 0
                val startY = bmp.height / 2
                for (y in startY until bmp.height) {
                    for (x in 0 until bmp.width) {
                        val px = bmp.getPixel(x, y)
                        val r = ((px shr 16) and 0xFF) / 255f
                        val g = ((px shr 8) and 0xFF) / 255f
                        val b = (px and 0xFF) / 255f
                        sum += 0.299f * r + 0.587f * g + 0.114f * b
                        count++
                    }
                }
                if (count > 0) sum / count else 0.22f
            }.getOrDefault(0.22f)
        }
        leftLuminance = lum
    }
    val leftIsLight = leftLuminance > 0.62f
    val leftInk = if (leftIsLight) Color(0xFF141416) else Color.White

    // Fetch song Canvas (Spotify / Apple Music source from Studios' CanvasRepository) when enabled
    var canvasArtwork by remember(session.song.videoId, animatedCanvasEnabled, session.isPreview) {
        mutableStateOf(
            if (animatedCanvasEnabled && !session.isPreview) CanvasRepository.cached(session.song) else null,
        )
    }
    var canvasRendered by remember(session.song.videoId) { mutableStateOf(false) }
    var blurredCanvasBitmap by remember(session.song.videoId) { mutableStateOf<ImageBitmap?>(null) }
    var latestCanvasFrame by remember(session.song.videoId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(session.song.videoId, session.song.albumName, animatedCanvasEnabled, session.isPreview) {
        if (!animatedCanvasEnabled || session.isPreview) {
            canvasArtwork = null
            canvasRendered = false
            blurredCanvasBitmap = null
            return@LaunchedEffect
        }
        if (canvasArtwork == null && session.song.albumName == null) {
            delay(650L)
        }
        val fetched = runCatching { CanvasRepository.canvasFor(session.song) }.getOrNull()
        if (fetched != null) {
            canvasArtwork = fetched
        }
    }
    // Blur tiny 96px Canvas frames off the main thread using Studios' Rust box blur (zero second decoder!)
    LaunchedEffect(latestCanvasFrame) {
        val frame = latestCanvasFrame ?: return@LaunchedEffect
        val blurred = withContext(Dispatchers.Default) {
            runCatching {
                val raw = frame.asAndroidBitmap()
                if (raw.isRecycled) return@runCatching null
                val src = if (raw.config == Bitmap.Config.HARDWARE) {
                    raw.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching null
                } else {
                    raw
                }
                val w = src.width
                val h = src.height
                if (w <= 1 || h <= 1) return@runCatching null
                val pixels = IntArray(w * h)
                src.getPixels(pixels, 0, w, 0, 0, w, h)
                if (src !== raw) src.recycle()
                boxBlurPixels(pixels, w, h, radius = 3)
                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                out.setPixels(pixels, 0, w, 0, 0, w, h)
                out.asImageBitmap()
            }.getOrNull()
        }
        if (blurred != null) blurredCanvasBitmap = blurred
    }

    // Original-style creamy atmospheric blur while keeping soft silhouettes faintly visible behind lyrics
    val blurredBgReq = remember(session.song.thumbnailUrl, context) {
        session.song.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(CoilSize(148, 148))
                .allowHardware(false)
                .transformations(BackdropBlurTransformation(radiusPx = 4))
                .build()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(rest.watcher)
            .mochySongSwipe(
                enabled = !session.isPreview && !menuOpen && !isScrubbing,
                onNext = actions.onNext,
                onPrevious = actions.onPrevious,
            ),
    ) {
        val wide = maxWidth > maxHeight
        val musicPager = rememberPagerState(initialPage = 0) { MusicPages }
        val infoPager = rememberPagerState(initialPage = if (wide) 0 else 1) { InfoPages }

        // Match video 2: portrait starts on stacked clock (page 1), landscape starts on live lyrics (page 0)
        var userTouchedInfo by remember { mutableStateOf(false) }
        LaunchedEffect(infoPager.isScrollInProgress) {
            if (infoPager.isScrollInProgress) userTouchedInfo = true
        }
        LaunchedEffect(wide) {
            if (!userTouchedInfo) infoPager.scrollToPage(if (wide) 0 else 1)
        }

        // Collapse right lyrics layout smoothly to the right and expand left panel full-screen when song has no lyrics
        val noLyrics = session.lyricsUnavailable && session.syncedLyrics.isEmpty()
        val collapseRight = wide && !session.isPreview && noLyrics && infoPager.currentPage == 0 && infoPager.targetPage == 0
        val rightVisibility by animateFloatAsState(
            targetValue = if (collapseRight) 0f else 1f,
            animationSpec = tween(680, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
            label = "bedsideRightCollapse",
        )
        val liveSplitFrac = MusicShare + (1f - MusicShare) * (1f - rightVisibility)
        val pagerScope = rememberCoroutineScope()

        val driftMod = Modifier.graphicsLayer {
            val d = rest.drift.value
            translationX = d.x
            translationY = d.y
            alpha = if (saver) 1f - 0.45f * rest.sleep.value else 1f
        }

        val musicTile: @Composable (Modifier) -> Unit = { mod ->
            if (session.isPreview) {
                Box(mod) {
                    BedsideCoverTilePage(
                        session = session,
                        position = position,
                        ink = leftInk,
                        isLightCover = leftIsLight,
                        coverLuminance = leftLuminance,
                        coverFilter = greyFilter,
                        landscape = wide,
                        menuOpen = false,
                        isScrubbing = false,
                        actions = actions,
                        onScrubbingChange = {},
                    )
                }
            } else {
                VerticalPager(
                    state = musicPager,
                    userScrollEnabled = !menuOpen && !isScrubbing,
                    modifier = mod,
                ) { page ->
                    if (page == 0) {
                        BedsideCoverTilePage(
                            session = session,
                            position = position,
                            ink = leftInk,
                            isLightCover = leftIsLight,
                            coverLuminance = leftLuminance,
                            coverFilter = greyFilter,
                            landscape = wide,
                            menuOpen = menuOpen,
                            isScrubbing = isScrubbing,
                            actions = actions,
                            onScrubbingChange = { isScrubbing = it },
                        )
                    } else {
                        BedsideCardTilePage(session, position, Color.White, greyFilter, actions, onScrubbingChange = { isScrubbing = it })
                    }
                }
            }
        }

        val infoTile: @Composable (Modifier) -> Unit = { mod ->
            if (session.isPreview) {
                Box(mod) {
                    if (wide) {
                        BedsideLyricsTilePage(session, position, ink, false, actions.onSeekTo)
                    } else {
                        BedsideStackedClockTile(clock, ink)
                    }
                }
            } else {
                VerticalPager(
                    state = infoPager,
                    beyondViewportPageCount = 0,
                    userScrollEnabled = !menuOpen && !isScrubbing,
                    modifier = mod,
                ) { page ->
                    val isTileActive = infoPager.currentPage == page
                    when (page) {
                        0 -> BedsideLyricsTilePage(session, position, ink, isTileActive, actions.onSeekTo)
                        1 -> BedsideStackedClockTile(clock, ink)
                        2 -> BedsideAnalogDialTile(clock, ink)
                        3 -> BedsideDigitalBarsTile(clock, session, ink, isTileActive)
                        else -> BedsideDialBarsTile(clock, session, ink, isTileActive)
                    }
                }
            }
        }

        // Right-edge vertical dot-indicator pill auto-hide state (5s idle, wakes on touch or page change)
        var lastDotWakeMs by remember { mutableLongStateOf(android.os.SystemClock.uptimeMillis()) }
        var dotPillShown by remember { mutableStateOf(true) }
        var dotScrubbing by remember { mutableStateOf(false) }
        LaunchedEffect(infoPager.currentPage, infoPager.isScrollInProgress, lastDotWakeMs, dotScrubbing, session.isPreview) {
            if (session.isPreview) {
                dotPillShown = false
                return@LaunchedEffect
            }
            dotPillShown = true
            if (dotScrubbing || infoPager.isScrollInProgress) return@LaunchedEffect
            delay(5_000L)
            dotPillShown = false
        }
        val dotPillAlpha by animateFloatAsState(
            targetValue = if (dotPillShown || dotScrubbing) 1f else 0f,
            animationSpec = tween(if (dotPillShown || dotScrubbing) 200 else 520),
            label = "bedsideDotPillAlpha",
        )

        val canvasToPlay = canvasArtwork
        val hasRightOverlay = rightVisibility > 0.01f

        // Full-screen artwork / Canvas video background with Original-style 21-stop smootherStep blend seam
        Box(Modifier.fillMaxSize().then(driftMod)) {
            AsyncImage(
                model = session.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = greyFilter,
                modifier = Modifier.fillMaxSize(),
            )
            if (canvasToPlay != null && !session.isPreview && animatedCanvasEnabled) {
                androidx.compose.runtime.key(canvasToPlay.url) {
                    AndroidCanvasArtworkPlayer(
                        canvas = canvasToPlay,
                        isPlaying = session.isPlaying && !menuOpen,
                        contentMode = CanvasContentMode.CROP,
                        nowPlaying = true,
                        frameCapturePx = if (hasRightOverlay) 96 else 0,
                        refreshFrameEveryMs = if (hasRightOverlay && session.isPlaying) 180L else null,
                        onRenderedChanged = { canvasRendered = it },
                        onFrameCaptured = { latestCanvasFrame = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (hasRightOverlay && (blurredBgReq != null || blurredCanvasBitmap != null)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            alpha = rightVisibility
                        }
                        .drawWithContent {
                            drawContent()
                            // Exact Original-style smootherStep curve over FADE_CURVE_STOPS across the divider
                            val from = (MusicShare - 0.055f).coerceIn(0f, 1f)
                            val to = (MusicShare + 0.032f).coerceIn(from + 0.01f, 1f)
                            val stops = Array(23) { i ->
                                when (i) {
                                    0 -> 0f to Color.Transparent
                                    22 -> 1f to Color.Black
                                    else -> {
                                        val u = (i - 1) / 20f
                                        val eased = u * u * u * (u * (u * 6f - 15f) + 10f)
                                        (from + (to - from) * u) to Color.Black.copy(alpha = eased)
                                    }
                                }
                            }
                            val mask = if (wide) {
                                Brush.horizontalGradient(colorStops = stops)
                            } else {
                                Brush.verticalGradient(colorStops = stops)
                            }
                            drawRect(brush = mask, blendMode = BlendMode.DstIn)
                        },
                ) {
                    val liveBlur = blurredCanvasBitmap
                    if (canvasRendered && liveBlur != null) {
                        Image(
                            bitmap = liveBlur,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = greyFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (blurredBgReq != null) {
                        AsyncImage(
                            model = blurredBgReq,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = greyFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            // Matching Original-style smootherStep readability scrim strictly on lyrics side
            if (hasRightOverlay) {
                Spacer(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = rightVisibility }
                        .drawWithCache {
                            val from = (MusicShare - 0.050f).coerceIn(0f, 1f)
                            val to = (MusicShare + 0.036f).coerceIn(from + 0.01f, 1f)
                            val maxAlpha = if (wide) 0.36f else 0.38f
                            val stops = Array(23) { i ->
                                when (i) {
                                    0 -> 0f to Color.Transparent
                                    22 -> 1f to Color.Black.copy(alpha = maxAlpha)
                                    else -> {
                                        val u = (i - 1) / 20f
                                        val eased = u * u * u * (u * (u * 6f - 15f) + 10f)
                                        (from + (to - from) * u) to Color.Black.copy(alpha = maxAlpha * eased)
                                    }
                                }
                            }
                            val scrim = if (wide) {
                                Brush.horizontalGradient(colorStops = stops)
                            } else {
                                Brush.verticalGradient(colorStops = stops)
                            }
                            onDrawBehind { drawRect(scrim) }
                        },
                )
            }
            if (wide) {
                // Place left panel at animated full-expansion width, and slide right panel cleanly off the right edge without squishing text
                Box(Modifier.fillMaxSize()) {
                    musicTile(
                        Modifier
                            .fillMaxHeight()
                            .layout { measurable, constraints ->
                                val maxW = constraints.maxWidth.coerceAtLeast(1)
                                val maxH = constraints.maxHeight.coerceAtLeast(1)
                                val w = (maxW * liveSplitFrac).roundToInt().coerceIn(0, maxW)
                                val p = measurable.measure(Constraints.fixed(w, maxH))
                                layout(maxW, maxH) { p.place(0, 0) }
                            },
                    )
                    if (rightVisibility > 0.01f) {
                        infoTile(
                            Modifier
                                .fillMaxHeight()
                                .layout { measurable, constraints ->
                                    val maxW = constraints.maxWidth.coerceAtLeast(1)
                                    val maxH = constraints.maxHeight.coerceAtLeast(1)
                                    val w = (maxW * (1f - MusicShare)).roundToInt().coerceAtLeast(1)
                                    val x = (maxW * liveSplitFrac).roundToInt()
                                    val p = measurable.measure(Constraints.fixed(w, maxH))
                                    layout(maxW, maxH) { p.place(x, 0) }
                                }
                                .graphicsLayer { alpha = rightVisibility },
                        )
                    } else if (collapseRight) {
                        Box(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .fillMaxWidth(0.38f)
                                .pointerInput(infoPager, menuOpen, isScrubbing) {
                                    if (menuOpen || isScrubbing) return@pointerInput
                                    val slop = viewConfiguration.touchSlop
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        lastDotWakeMs = android.os.SystemClock.uptimeMillis()
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!ch.pressed) break
                                            val dx = ch.position.x - down.position.x
                                            val dy = ch.position.y - down.position.y
                                            if (abs(dy) > slop * 1.5f && abs(dy) > abs(dx) * 1.3f) {
                                                ch.consume()
                                                userTouchedInfo = true
                                                val target = if (dy < 0f) 1 else (infoPager.pageCount - 1)
                                                pagerScope.launch { infoPager.animateScrollToPage(target) }
                                                break
                                            }
                                        }
                                    }
                                },
                        )
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    musicTile(Modifier.fillMaxWidth().weight(MusicShare))
                    infoTile(Modifier.fillMaxWidth().weight(1f - MusicShare))
                }
            }

            // Backgroundless vertical dot-indicator pill along right edge for reliable Lyrics <-> Clock <-> Wave switching
            if (!session.isPreview) {
                val dotGuard = LocalMochyGestureGuard.current
                val dotInk = if (collapseRight && leftIsLight) Color(0xFF141416) else Color.White
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                        .width(44.dp)
                        .fillMaxHeight(0.60f)
                        .systemGestureExclusionCompat()
                        .pointerInput(infoPager, dotGuard, menuOpen) {
                            if (menuOpen) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                down.consume()
                                dotGuard?.begin()
                                dotScrubbing = true
                                userTouchedInfo = true
                                lastDotWakeMs = android.os.SystemClock.uptimeMillis()
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val topPad = h * 0.16f
                                val usable = (h - topPad * 2f).coerceAtLeast(1f)
                                fun pageForY(y: Float): Int {
                                    val f = ((y - topPad) / usable).coerceIn(0f, 1f)
                                    return (f * (InfoPages - 1)).roundToInt().coerceIn(0, InfoPages - 1)
                                }
                                var lastPage = -1
                                fun applyPage(p: Int) {
                                    if (p != lastPage) {
                                        lastPage = p
                                        pagerScope.launch { infoPager.animateScrollToPage(p) }
                                    }
                                }
                                try {
                                    applyPage(pageForY(down.position.y))
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        ch.consume()
                                        lastDotWakeMs = android.os.SystemClock.uptimeMillis()
                                        if (!ch.pressed) break
                                        applyPage(pageForY(ch.position.y))
                                    }
                                } finally {
                                    dotScrubbing = false
                                    lastDotWakeMs = android.os.SystemClock.uptimeMillis()
                                    dotGuard?.end()
                                }
                            }
                        },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer { alpha = dotPillAlpha },
                    ) {
                        val activePage = infoPager.targetPage
                        repeat(InfoPages) { idx ->
                            val selected = idx == activePage
                            val sizeDp by animateDpAsState(
                                targetValue = if (selected) (if (dotScrubbing) 11.dp else 9.dp) else 5.dp,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                                label = "bedsideDotSize",
                            )
                            val dotAlpha by animateFloatAsState(
                                targetValue = if (selected) 0.98f else 0.44f,
                                animationSpec = tween(220),
                                label = "bedsideDotAlpha",
                            )
                            Box(
                                Modifier
                                    .size(sizeDp)
                                    .clip(CircleShape)
                                    .background(dotInk.copy(alpha = dotAlpha)),
                            )
                        }
                    }
                }
            }
        }

        if (!session.isPreview) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (menuOpen) 1f else rest.chrome.value }) {
                MochyStyleMenu(
                    style = PlayerStyle.BEDSIDE,
                    open = menuOpen,
                    onOpenChange = { rest.wake(); menuOpen = it },
                    tones = tones,
                    session = session,
                    actions = actions,
                    atBottom = false,
                    edge = 14.dp,
                    end = 18.dp,
                    buttonSize = 34.dp,
                    pill = true,
                    buttonIconRes = R.drawable.more_horiz,
                    hideLandscapeItem = true,
                )
            }
        }
    }
}

@Composable
private fun BedsideCoverTilePage(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    ink: Color,
    isLightCover: Boolean,
    coverLuminance: Float,
    coverFilter: ColorFilter,
    landscape: Boolean,
    menuOpen: Boolean,
    isScrubbing: Boolean,
    actions: MochyPlayerActions,
    onScrubbingChange: (Boolean) -> Unit = {},
) {
    val dur = session.safeDurationMs
    val playedSec by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    val posMs = playedSec * 1000L
    val frac = (position.positionMs().toFloat() / dur).coerceIn(0f, 1f)

    // 5-second inactivity auto-hide for left panel controls (page 0 ONLY: love, timeline, timestamps, transport)
    var lastLeftTouchMs by remember { mutableLongStateOf(android.os.SystemClock.uptimeMillis()) }
    var controlsIdle by remember { mutableStateOf(false) }
    LaunchedEffect(session.isPreview, lastLeftTouchMs, isScrubbing, menuOpen) {
        if (session.isPreview || isScrubbing || menuOpen) {
            controlsIdle = false
            return@LaunchedEffect
        }
        controlsIdle = false
        delay(5_000L)
        controlsIdle = true
    }
    val controlsShown by animateFloatAsState(
        targetValue = if (controlsIdle) 0f else 1f,
        animationSpec = tween(520, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "bedsideLeftControlsHide",
    )

    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (session.isPreview) Modifier else Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        lastLeftTouchMs = android.os.SystemClock.uptimeMillis()
                        controlsIdle = false
                    }
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .then(if (landscape) Modifier.navigationBarsPadding() else Modifier)
                .padding(start = 30.dp, end = 22.dp, bottom = 18.dp, top = 12.dp),
        ) {
            val idleScale = 1f + 0.17f * (1f - controlsShown)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = idleScale
                        scaleY = idleScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.92f)
                    },
            ) {
                AsyncImage(
                    model = session.song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = coverFilter,
                    modifier = Modifier.size(44.dp).clip(ThumbShape).background(ink.copy(alpha = 0.10f)),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(end = 24.dp * (1f - controlsShown))) {
                    BasicText(
                        text = session.song.title,
                        style = bedsideLabelStyle(20.dp, FontWeight.Bold),
                        color = { ink },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = session.song.artist,
                        style = bedsideLabelStyle(13.dp, FontWeight.Medium),
                        color = { ink.copy(alpha = 0.72f) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (!session.isPreview && actions.onOpenArtist != null && session.song.artist.isNotBlank()) {
                            Modifier.clickable {
                                lastLeftTouchMs = android.os.SystemClock.uptimeMillis()
                                actions.onOpenArtist.invoke(session.song.artistId, session.song.artist)
                            }
                        } else {
                            Modifier
                        },
                    )
                }
                if (controlsShown > 0.01f) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                alpha = controlsShown
                                translationY = (1f - controlsShown) * 28.dp.toPx()
                            }
                            .clickable(enabled = !session.isPreview && !controlsIdle) {
                                lastLeftTouchMs = android.os.SystemClock.uptimeMillis()
                                actions.onToggleLike()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(if (session.liked) R.drawable.favorite else R.drawable.favorite_border),
                            contentDescription = "Like",
                            colorFilter = ColorFilter.tint(ink),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            // Collapsible controls block: smoothly slides down & hides leaving only cover, title, and artist!
            if (controlsShown > 0.01f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val p = measurable.measure(constraints)
                            val h = (p.height * controlsShown).roundToInt().coerceAtLeast(0)
                            layout(p.width, h) {
                                p.placeWithLayer(0, 0) {
                                    alpha = controlsShown
                                    translationY = (1f - controlsShown) * 32.dp.toPx()
                                }
                            }
                        },
                ) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        BasicText(formatMochyTime(posMs), style = bedsideLabelStyle(12.dp, FontWeight.SemiBold), color = { ink })
                        Spacer(Modifier.weight(1f))
                        BasicText(formatMochyTime(dur), style = bedsideLabelStyle(12.dp, FontWeight.SemiBold), color = { ink })
                    }
                    Spacer(Modifier.height(2.dp))
                    BedsideProgressLine(
                        fraction = frac,
                        ink = ink,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        interactive = !session.isPreview && !controlsIdle,
                        durationMs = dur,
                        onSeekTo = {
                            lastLeftTouchMs = android.os.SystemClock.uptimeMillis()
                            actions.onSeekTo(it)
                        },
                        onScrubbingChange = {
                            if (it) lastLeftTouchMs = android.os.SystemClock.uptimeMillis()
                            onScrubbingChange(it)
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    BedsideTileTransport(
                        session = session,
                        actions = actions,
                        ink = ink,
                        vertical = false,
                        gap = 36.dp,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
}

@Composable
private fun BedsideCardTilePage(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    ink: Color,
    coverFilter: ColorFilter,
    actions: MochyPlayerActions,
    onScrubbingChange: (Boolean) -> Unit = {},
) {
    val dur = session.safeDurationMs
    val posMs = (position.positionMs() / 1000L) * 1000L
    val frac = (position.positionMs().toFloat() / dur).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val cover = minOf(maxHeight - 150.dp, maxWidth - 140.dp).coerceAtLeast(80.dp)
        Column(
            Modifier
                .clip(CardShape)
                .background(CardFill)
                .padding(18.dp)
                .width(cover + 16.dp + 44.dp),
        ) {
            BasicText(tr("Now playing", "Sedang diputar"), style = bedsideLabelStyle(11.dp, FontWeight.SemiBold), color = { ink.copy(alpha = 0.65f) })
            BasicText(session.song.title, style = bedsideLabelStyle(18.dp, FontWeight.Bold), color = { ink }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = session.song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = coverFilter,
                    modifier = Modifier.size(cover).clip(CardCoverShape).background(Color.White.copy(alpha = 0.06f)),
                )
                Spacer(Modifier.width(16.dp))
                BedsideTileTransport(session, actions, ink, vertical = true, gap = 10.dp)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(formatMochyTime(posMs), style = bedsideLabelStyle(11.dp, FontWeight.SemiBold), color = { ink.copy(alpha = 0.72f) })
                Spacer(Modifier.width(10.dp))
                BedsideProgressLine(
                    fraction = frac,
                    ink = ink,
                    modifier = Modifier.weight(1f).height(40.dp),
                    interactive = !session.isPreview,
                    durationMs = dur,
                    onSeekTo = actions.onSeekTo,
                    onScrubbingChange = onScrubbingChange,
                )
                Spacer(Modifier.width(10.dp))
                BasicText(formatMochyTime(dur), style = bedsideLabelStyle(11.dp, FontWeight.SemiBold), color = { ink.copy(alpha = 0.72f) })
            }
        }
    }
}

@Composable
private fun BedsideProgressLine(
    fraction: Float,
    ink: Color,
    modifier: Modifier,
    interactive: Boolean = false,
    durationMs: Long = 1L,
    onSeekTo: (Long) -> Unit = {},
    onScrubbingChange: (Boolean) -> Unit = {},
) {
    val guard = LocalMochyGestureGuard.current
    val scope = rememberCoroutineScope()
    val currentInteractive by androidx.compose.runtime.rememberUpdatedState(interactive)
    val currentDurationMs by androidx.compose.runtime.rememberUpdatedState(durationMs)
    val currentOnSeekTo by androidx.compose.runtime.rememberUpdatedState(onSeekTo)
    val currentOnScrubbingChange by androidx.compose.runtime.rememberUpdatedState(onScrubbingChange)
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableStateOf(0f) }
    var pendingDragFrac by remember { mutableStateOf<Float?>(null) }
    val shown = (when {
        dragging -> dragFrac
        pendingDragFrac != null -> pendingDragFrac!!
        else -> fraction
    }).coerceIn(0f, 1f)
    val trackHeight = if (dragging) 7.5.dp else 4.5.dp
    val thumbRadius = if (dragging) 6.5.dp else 4.5.dp
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .then(if (interactive) Modifier.systemGestureExclusionCompat() else Modifier)
            .pointerInput(guard) {
                awaitEachGesture {
                    // Claim on Initial pass so VerticalPager, song swipe, and system sheet never steal the scrub
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!currentInteractive) return@awaitEachGesture
                    guard?.begin()
                    currentOnScrubbingChange(true)
                    var committed = false
                    try {
                        dragging = true
                        pendingDragFrac = null
                        down.consume()
                        val pad = 6.dp.toPx()
                        val usable = (size.width.toFloat() - pad * 2f).coerceAtLeast(1f)
                        dragFrac = ((down.position.x - pad) / usable).coerceIn(0f, 1f)
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            ch.consume()
                            if (!ch.pressed) {
                                committed = true
                                break
                            }
                            dragFrac = ((ch.position.x - pad) / usable).coerceIn(0f, 1f)
                        }
                        if (committed) {
                            val target = dragFrac
                            pendingDragFrac = target
                            currentOnSeekTo((target * currentDurationMs.coerceAtLeast(1L)).toLong())
                            scope.launch {
                                kotlinx.coroutines.delay(400L)
                                if (pendingDragFrac == target) pendingDragFrac = null
                            }
                        }
                    } finally {
                        dragging = false
                        currentOnScrubbingChange(false)
                        guard?.end()
                    }
                }
            }
            .drawBehind {
                val trackPx = trackHeight.toPx()
                val cy = size.height / 2f
                val pad = if (interactive) 6.dp.toPx() else 0f
                val barW = (size.width - pad * 2f).coerceAtLeast(1f)
                drawRoundRect(
                    color = ink.copy(alpha = 0.24f),
                    topLeft = Offset(pad, cy - trackPx / 2f),
                    size = Size(barW, trackPx),
                    cornerRadius = CornerRadius(trackPx / 2f),
                )
                val fillW = (barW * shown).coerceAtLeast(if (shown > 0f) trackPx else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(pad, cy - trackPx / 2f),
                        size = Size(fillW, trackPx),
                        cornerRadius = CornerRadius(trackPx / 2f),
                    )
                }
                if (interactive) {
                    val thumbX = (pad + barW * shown).coerceIn(pad, pad + barW)
                    drawCircle(
                        color = ink,
                        radius = thumbRadius.toPx(),
                        center = Offset(thumbX, cy),
                    )
                }
            },
    ) {}
}

private fun Modifier.systemGestureExclusionCompat(): Modifier =
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        this.systemGestureExclusion()
    } else this

@Composable
private fun BedsideTileTransport(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    ink: Color,
    vertical: Boolean,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val prevCycle = remember { MochySkipCycleState() }
    val nextCycle = remember { MochySkipCycleState() }
    val buttons: @Composable () -> Unit = {
        Box(Modifier.size(40.dp).clickable(enabled = !session.isPreview) { scope.launch { prevCycle.step() }; actions.onPrevious() }, contentAlignment = Alignment.Center) {
            MochyAnimatedSkipGlyph(prevCycle, backwards = true, color = ink, width = 22.dp, small = true)
        }
        Box(Modifier.size(42.dp).clickable(enabled = !session.isPreview) { actions.onPlayPause() }, contentAlignment = Alignment.Center) {
            MochyAnimatedPlayGlyph(session.isPlaying, color = ink, height = 22.dp, small = true)
        }
        Box(Modifier.size(40.dp).clickable(enabled = !session.isPreview) { scope.launch { nextCycle.step() }; actions.onNext() }, contentAlignment = Alignment.Center) {
            MochyAnimatedSkipGlyph(nextCycle, backwards = false, color = ink, width = 22.dp, small = true)
        }
    }
    if (vertical) Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) { buttons() }
    else Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) { buttons() }
}

@Composable
private fun BedsideLyricsTilePage(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    ink: Color,
    isActive: Boolean,
    onSeekTo: (Long) -> Unit,
) {
    val playbackPos = remember(session.song.videoId) { com.music.bitchord.playback.PlaybackPosition() }
    LaunchedEffect(session.song.videoId, session.isPlaying, isActive, position) {
        if (!isActive) return@LaunchedEffect
        var lastReported = -1L
        while (true) {
            val ms = position.positionMs()
            if (lastReported >= 0L && abs(ms - lastReported) > 900L) {
                playbackPos.seeks++
            }
            playbackPos.report(ms, isPlaying = session.isPlaying)
            lastReported = ms
            delay(if (session.isPlaying) 160L else 480L)
        }
    }
    com.music.bitchord.ui.player.SyncedLyricsPanel(
        lines = session.lyricsWithGaps,
        trackKey = session.song.videoId,
        position = playbackPos,
        looking = !session.lyricsUnavailable && session.syncedLyrics.isEmpty(),
        isPlaying = session.isPlaying && isActive,
        onSeekToLine = onSeekTo,
        centerFocus = true,
        enhancedBlur = true,
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 12.dp, end = 26.dp),
    )
}

@Composable
private fun BedsideStackedClockTile(clock: BedsideClockData, ink: Color) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val line = minOf(maxHeight * 0.30f, maxWidth * 0.38f).coerceAtLeast(36.dp)
        val style = bedsideClockStyle(line, FontWeight.ExtraBold, lineHeight = 0.86f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(clock.shortDate, style = bedsideLabelStyle(line * 0.17f, FontWeight.Bold), color = { ink })
            Spacer(Modifier.height(line * 0.10f))
            BedsideFlipDigits(clock.hours, style, ink)
            BedsideFlipDigits(clock.minutes, style, ink)
        }
    }
}

@Composable
private fun BedsideAnalogDialTile(clock: BedsideClockData, ink: Color) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val side = minOf(maxHeight * 0.76f, maxWidth * 0.72f).coerceAtLeast(48.dp)
        BedsideRingDial(clock, ink, Modifier.size(side))
    }
}

@Composable
private fun BedsideDigitalBarsTile(clock: BedsideClockData, session: MochyPlayerSession, ink: Color, isActive: Boolean) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val digits = minOf(maxHeight * 0.17f, maxWidth * 0.15f).coerceAtLeast(18.dp)
        Box(Modifier.align(Alignment.TopEnd).padding(top = 48.dp, end = 28.dp)) {
            BedsideFlipDigits("${clock.hours}:${clock.minutes}", bedsideClockStyle(digits, FontWeight.ExtraBold), ink)
        }
        BedsideAudioBars(
            isPlaying = session.isPlaying && isActive,
            active = session.isPlaying && !session.isPreview && isActive,
            positionMsProvider = session.positionProvider,
            ink = ink,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.44f)
                .padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun BedsideDialBarsTile(clock: BedsideClockData, session: MochyPlayerSession, ink: Color, isActive: Boolean) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dialSize = (minOf(maxHeight * 0.17f, maxWidth * 0.15f) * 1.2f).coerceAtLeast(28.dp)
        BedsideRingDial(
            clock = clock,
            ink = ink,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 28.dp).size(dialSize),
        )
        BedsideAudioBars(
            isPlaying = session.isPlaying && isActive,
            active = session.isPlaying && !session.isPreview && isActive,
            positionMsProvider = session.positionProvider,
            ink = ink,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.44f)
                .padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun BedsideRingDial(clock: BedsideClockData, ink: Color, modifier: Modifier) {
    val targetMin = clock.minute * 6f
    val targetHr = (clock.hour24 % 12) * 30f + clock.minute * 0.5f
    val minTurn = remember { Animatable(targetMin) }
    val hrTurn = remember { Animatable(targetHr) }
    LaunchedEffect(clock.hour24, clock.minute) {
        launch { minTurn.animateTo(minTurn.value + (((targetMin - minTurn.value) % 360f + 540f) % 360f - 180f), HandSpring) }
        launch { hrTurn.animateTo(hrTurn.value + (((targetHr - hrTurn.value) % 360f + 540f) % 360f - 180f), HandSpring) }
    }
    Spacer(modifier.drawWithCache {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val ticks = FloatArray(60 * 4)
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90.0)
            val inner = r * 0.86f
            ticks[i * 4] = c.x + cos(a).toFloat() * inner
            ticks[i * 4 + 1] = c.y + sin(a).toFloat() * inner
            ticks[i * 4 + 2] = c.x + cos(a).toFloat() * r * 0.98f
            ticks[i * 4 + 3] = c.y + sin(a).toFloat() * r * 0.98f
        }
        val stroke = r * 0.03f
        onDrawBehind {
            val faint = ink.copy(alpha = ink.alpha * 0.55f)
            for (i in 0 until 60) {
                drawLine(faint, Offset(ticks[i * 4], ticks[i * 4 + 1]), Offset(ticks[i * 4 + 2], ticks[i * 4 + 3]), stroke, StrokeCap.Round)
            }
            rotate(hrTurn.value, c) {
                drawLine(ink, c, Offset(c.x, c.y - r * 0.48f), r * 0.075f, StrokeCap.Round)
            }
            rotate(minTurn.value, c) {
                drawLine(ink, c, Offset(c.x, c.y - r * 0.74f), r * 0.06f, StrokeCap.Round)
            }
        }
    })
}

@Composable
private fun BedsideAudioBars(
    isPlaying: Boolean,
    ink: Color,
    modifier: Modifier,
    positionMsProvider: (() -> Long)? = null,
    active: Boolean = isPlaying,
) {
    val spectrum = com.music.bitchord.playback.mochy.rememberLiveAudioSpectrum(
        active = active,
        positionMsProvider = positionMsProvider,
    )
    Spacer(modifier.drawBehind {
        spectrum.frame.longValue
        val useSpectrum = active && (spectrum.hasSignal || !spectrum.isSettled())
        val w = BarWidth.toPx()
        val gap = BarGap.toPx()
        val count = ((size.width + gap) / (w + gap)).toInt().coerceIn(4, 24)
        val start = (size.width - (count * w + (count - 1) * gap)) / 2f
        val rest = BarRest.toPx()
        for (i in 0 until count) {
            // Exact Mochy BedsideInfoTile.kt bar formula
            val level = if (useSpectrum) {
                spectrum.sample(count, i).coerceIn(0f, 1f)
            } else {
                0.35f + 0.3f * sin(i * 0.9f) * sin(i * 0.37f + 1f)
            }
            val h = rest + (size.height - rest) * level
            drawRoundRect(
                color = ink,
                topLeft = Offset(start + i * (w + gap), size.height - h),
                size = Size(w, h + w),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    })
}

@Composable
private fun BedsideFlipDigits(text: String, style: TextStyle, ink: Color) {
    Row {
        text.forEachIndexed { idx, ch ->
            key(text.length - idx) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        (slideInVertically(DigitSlide) { it / 3 } + fadeIn(tween(420))) togetherWith
                            (slideOutVertically(DigitSlide) { -it / 3 } + fadeOut(tween(260))) using
                            SizeTransform(clip = false)
                    },
                    contentAlignment = Alignment.Center,
                    label = "bedsideDigit",
                ) { shown ->
                    BasicText(shown.toString(), style = style, color = { ink })
                }
            }
        }
    }
}

@Composable
private fun bedsideClockStyle(size: Dp, weight: FontWeight, lineHeight: Float = 1f): TextStyle {
    val sp = with(LocalDensity.current) { size.toSp() }
    return TextStyle(
        fontFamily = MochyInterFontFamily,
        fontWeight = weight,
        fontSize = sp,
        lineHeight = sp * lineHeight,
        letterSpacing = (-0.04).em,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    )
}

@Composable
private fun bedsideLabelStyle(size: Dp, weight: FontWeight = FontWeight.Medium): TextStyle {
    val sp = with(LocalDensity.current) { size.toSp() }
    return TextStyle(
        fontFamily = MochyInterFontFamily,
        fontWeight = weight,
        fontSize = sp,
        letterSpacing = (-0.02).em,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
}
