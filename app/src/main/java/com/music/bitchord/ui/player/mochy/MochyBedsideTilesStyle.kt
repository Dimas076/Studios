package com.music.bitchord.ui.player.mochy

import com.music.bitchord.ui.tr
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VectorConverter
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.size.Size as CoilSize
import com.music.bitchord.R
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.rewarp.BackdropBlurTransformation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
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
    val ink = rememberBedsideTileTint(tones)
    val clock = rememberBedsideClockData(live = true)
    val rest = rememberBedsideTileRest(live = !session.isPreview, saver = saver)
    val greyFilter = remember(rest.sleep.value) {
        val sat = 1f - rest.sleep.value * 0.85f
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(sat) })
    }
    var menuOpen by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val blurredBgReq = remember(session.song.thumbnailUrl, context) {
        session.song.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(CoilSize(64, 64))
                .allowHardware(false)
                .transformations(BackdropBlurTransformation(radiusPx = 6))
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

        val driftMod = Modifier.graphicsLayer {
            val d = rest.drift.value
            translationX = d.x
            translationY = d.y
            alpha = if (saver) 1f - 0.45f * rest.sleep.value else 1f
        }

        val musicTile: @Composable (Modifier) -> Unit = { mod ->
            VerticalPager(
                state = musicPager,
                userScrollEnabled = !session.isPreview && !menuOpen && !isScrubbing,
                modifier = mod,
            ) { page ->
                if (page == 0) {
                    BedsideCoverTilePage(session, position, ink, greyFilter, wide, actions, onScrubbingChange = { isScrubbing = it })
                } else {
                    BedsideCardTilePage(session, position, ink, greyFilter, actions, onScrubbingChange = { isScrubbing = it })
                }
            }
        }

        val infoTile: @Composable (Modifier) -> Unit = { mod ->
            VerticalPager(
                state = infoPager,
                userScrollEnabled = !session.isPreview && !menuOpen && !isScrubbing,
                modifier = mod,
            ) { page ->
                when (page) {
                    0 -> BedsideLyricsTilePage(session, position, ink)
                    1 -> BedsideStackedClockTile(clock, ink)
                    2 -> BedsideAnalogDialTile(clock, ink)
                    3 -> BedsideDigitalBarsTile(clock, session, ink)
                    else -> BedsideDialBarsTile(clock, session, ink)
                }
            }
        }

        // Full-screen artwork background pulled from the cover across the entire screen,
        // with a lightweight low-res blurred copy feathered seamlessly across the middle seam.
        Box(Modifier.fillMaxSize().then(driftMod)) {
            AsyncImage(
                model = session.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = greyFilter,
                modifier = Modifier.fillMaxSize(),
            )
            if (blurredBgReq != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            val mask = if (wide) {
                                Brush.horizontalGradient(
                                    0.00f to Color.Transparent,
                                    0.36f to Color.Transparent,
                                    0.56f to Color.Black,
                                    1.00f to Color.Black,
                                )
                            } else {
                                Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.36f to Color.Transparent,
                                    0.56f to Color.Black,
                                    1.00f to Color.Black,
                                )
                            }
                            drawRect(brush = mask, blendMode = BlendMode.DstIn)
                        },
                ) {
                    AsyncImage(
                        model = blurredBgReq,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = greyFilter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            // Feathered readability scrim fading softly from sharp cover into blurred lyrics/clock side
            Spacer(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val scrim = if (wide) {
                            Brush.horizontalGradient(
                                0.00f to Color.Transparent,
                                0.36f to Color.Transparent,
                                0.56f to Color.Black.copy(alpha = 0.42f),
                                1.00f to Color.Black.copy(alpha = 0.56f),
                            )
                        } else {
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.36f to Color.Transparent,
                                0.56f to Color.Black.copy(alpha = 0.44f),
                                1.00f to Color.Black.copy(alpha = 0.58f),
                            )
                        }
                        onDrawBehind { drawRect(scrim) }
                    },
            )
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    musicTile(Modifier.weight(MusicShare).fillMaxHeight())
                    infoTile(Modifier.weight(1f - MusicShare).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    musicTile(Modifier.fillMaxWidth().weight(MusicShare))
                    infoTile(Modifier.fillMaxWidth().weight(1f - MusicShare))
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
    coverFilter: ColorFilter,
    landscape: Boolean,
    actions: MochyPlayerActions,
    onScrubbingChange: (Boolean) -> Unit = {},
) {
    val dur = session.safeDurationMs
    val playedSec by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    val posMs = playedSec * 1000L
    val frac = (position.positionMs().toFloat() / dur).coerceIn(0f, 1f)

    Box(Modifier.fillMaxSize()) {
        // Artwork is rendered full-screen behind the split panes so the cover blends seamlessly into the blurred lyrics side
        Spacer(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val under = Brush.verticalGradient(0.38f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))
                    onDrawBehind {
                        drawRect(under)
                    }
                },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .then(if (landscape) Modifier.navigationBarsPadding() else Modifier.statusBarsPadding())
                .padding(start = 30.dp, end = 22.dp, bottom = 18.dp, top = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = session.song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = coverFilter,
                    modifier = Modifier.size(44.dp).clip(ThumbShape).background(Color.White.copy(alpha = 0.08f)),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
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
                    )
                }
                Box(
                    Modifier
                        .size(40.dp)
                        .clickable(enabled = !session.isPreview) { actions.onToggleLike() },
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
                modifier = Modifier.fillMaxWidth().height(28.dp),
                interactive = !session.isPreview,
                durationMs = dur,
                onSeekTo = actions.onSeekTo,
                onScrubbingChange = onScrubbingChange,
            )
            Spacer(Modifier.height(4.dp))
            BedsideTileTransport(session, actions, ink, vertical = false, gap = 36.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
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
                    modifier = Modifier.weight(1f).height(28.dp),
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
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableStateOf(0f) }
    val shown = (if (dragging) dragFrac else fraction).coerceIn(0f, 1f)
    val trackHeight = if (dragging) 7.dp else 4.dp
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .then(
                if (!interactive) Modifier else Modifier
                    .systemGestureExclusionCompat()
                    .pointerInput(durationMs, guard) {
                        awaitEachGesture {
                            // Claim on Initial pass so VerticalPager, song swipe, and system sheet never steal the scrub
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            guard?.begin()
                            onScrubbingChange(true)
                            try {
                                dragging = true
                                down.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                dragFrac = (down.position.x / w).coerceIn(0f, 1f)
                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    ch.consume()
                                    if (!ch.pressed) break
                                    dragFrac = (ch.position.x / w).coerceIn(0f, 1f)
                                }
                                onSeekTo((dragFrac * durationMs.coerceAtLeast(1L)).toLong())
                            } finally {
                                dragging = false
                                onScrubbingChange(false)
                                guard?.end()
                            }
                        }
                    },
            ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(50))
                .background(ink.copy(alpha = 0.24f)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(shown)
                    .clip(RoundedCornerShape(50))
                    .background(ink),
            )
        }
    }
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
) {
    val lines = remember(session.lyrics) { session.syncedLyrics }
    val offsetMs = session.lyricsOffsetMs.toLong()
    val density = LocalDensity.current.density
    val activeIdx by remember(lines, position, offsetMs) {
        derivedStateOf {
            if (lines.isEmpty()) -1
            else {
                val ms = position.positionMs() + offsetMs
                lines.indexOfLast { it.timeMs <= ms }
            }
        }
    }
    val waitingForFirst = lines.isNotEmpty() && activeIdx < 0
    val listState = rememberLazyListState()
    val scrollEase = remember { CubicBezierEasing(0.42f, 0f, 0.16f, 1f) }
    LaunchedEffect(activeIdx) {
        if (activeIdx in lines.indices) {
            val info = listState.layoutInfo
            val targetItem = info.visibleItemsInfo.firstOrNull { it.index == activeIdx }
            val anchorY = (info.viewportEndOffset * 0.36f).toInt()
            if (targetItem != null) {
                val delta = (targetItem.offset - anchorY).toFloat()
                if (abs(delta) > 4f) {
                    listState.animateScrollBy(delta, tween(650, easing = scrollEase))
                }
            } else {
                listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
            }
        }
    }
    if (lines.isEmpty() || waitingForFirst) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MochyInterludeDots(
                isPlaying = session.isPlaying,
                color = ink.copy(alpha = 0.80f),
                dotSize = 9.dp,
                gap = 8.dp,
            )
        }
        return
    }
    LazyColumn(
        state = listState,
        userScrollEnabled = false,
        contentPadding = PaddingValues(start = 20.dp, end = 24.dp, top = 72.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.14f to Color.Black,
                        0.82f to Color.Black,
                        1.00f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        itemsIndexed(lines, key = { i, l -> "${l.timeMs}_$i" }) { idx, line ->
            val safeActive = activeIdx.coerceAtLeast(0)
            val isActive = idx == safeActive
            val distance = abs(idx - safeActive)
            val targetBlurPx = when {
                isActive -> 0f
                distance == 1 -> density * 1.8f
                else -> density * 4.0f
            }
            val blurPx by animateFloatAsState(
                targetValue = targetBlurPx,
                animationSpec = tween(350),
                label = "bedsideLyricBlur",
            )
            val targetScale = when {
                isActive -> 1.04f
                idx > safeActive -> 0.97f
                else -> 0.93f
            }
            val scale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = tween(480, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                label = "bedsideLyricScale",
            )
            val targetAlpha = when {
                isActive -> 1f
                idx > safeActive -> 0.50f
                else -> 0.26f
            }
            val lineAlpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = tween(600),
                label = "bedsideLyricAlpha",
            )
            val nextMs = lines.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 3500L)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = lineAlpha
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        if (blurPx > 0.15f) {
                            renderEffect = mochyLyricBlurEffect(blurPx)
                        }
                    },
            ) {
                if (isActive) {
                    MochyProgressiveLyricText(
                        line = line,
                        nextLineStartMs = nextMs,
                        positionMsProvider = { position.positionMs() + offsetMs },
                        brightColor = ink,
                        dimColor = ink.copy(alpha = 0.42f),
                        style = berylLyricStyle(TextStyle(
                            fontFamily = MochyInterFontFamily,
                            fontSize = TextUnit(19f, TextUnitType.Sp),
                            lineHeight = TextUnit(24f, TextUnitType.Sp),
                            fontWeight = FontWeight.Bold,
                        )),
                        featherDp = 26.dp,
                    )
                } else {
                    Text(
                        text = line.text,
                        color = ink,
                        style = berylLyricStyle(
                            TextStyle(
                                fontFamily = MochyInterFontFamily,
                                fontSize = TextUnit(17.5f, TextUnitType.Sp),
                                lineHeight = TextUnit(23f, TextUnitType.Sp),
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ),
                    )
                }
            }
        }
    }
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
private fun BedsideDigitalBarsTile(clock: BedsideClockData, session: MochyPlayerSession, ink: Color) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val digits = minOf(maxHeight * 0.17f, maxWidth * 0.15f).coerceAtLeast(18.dp)
        Box(Modifier.align(Alignment.TopEnd).padding(top = 48.dp, end = 28.dp)) {
            BedsideFlipDigits("${clock.hours}:${clock.minutes}", bedsideClockStyle(digits, FontWeight.ExtraBold), ink)
        }
        BedsideAudioBars(
            isPlaying = session.isPlaying,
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
private fun BedsideDialBarsTile(clock: BedsideClockData, session: MochyPlayerSession, ink: Color) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dialSize = (minOf(maxHeight * 0.17f, maxWidth * 0.15f) * 1.2f).coerceAtLeast(28.dp)
        BedsideRingDial(
            clock = clock,
            ink = ink,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 28.dp).size(dialSize),
        )
        BedsideAudioBars(
            isPlaying = session.isPlaying,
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
private fun BedsideAudioBars(isPlaying: Boolean, ink: Color, modifier: Modifier) {
    val phase = remember { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (now - last >= 33_000_000L) {
                    last = now
                    phase.longValue = now
                }
            }
        }
    }
    Spacer(modifier.drawBehind {
        val t = (phase.longValue / 1_000_000_000.0).toFloat()
        val w = BarWidth.toPx()
        val gap = BarGap.toPx()
        val count = ((size.width + gap) / (w + gap)).toInt().coerceIn(4, 24)
        val start = (size.width - (count * w + (count - 1) * gap)) / 2f
        val rest = BarRest.toPx()
        for (i in 0 until count) {
            val level = if (isPlaying) {
                val a = abs(sin(t * 3.1f + i * 0.72f))
                val b = abs(sin(t * 1.9f - i * 0.44f + 1.2f))
                (0.18f + 0.78f * (a * 0.6f + b * 0.4f)).coerceIn(0.08f, 1f)
            } else {
                0.35f + 0.25f * abs(sin(i * 0.9f) * sin(i * 0.37f + 1f))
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
