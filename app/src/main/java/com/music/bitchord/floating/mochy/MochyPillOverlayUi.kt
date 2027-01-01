package com.music.bitchord.floating.mochy

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.ui.player.mochy.MochyInterFontFamily
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val CoverPlaceholder = Color(0xFF55585C)
private val BubbleCorner = 18.dp
private val TailWidth = 8.dp
private val TailHeight = 13.dp
private const val TailAt = 0.64f
private val BubbleShadowBlur = 14.dp
private val BubbleShadowDrop = 5.dp
private const val BubbleShadowAlpha = 0.2f
private val CoverShadowBlur = 12.dp
private val CoverShadowDrop = 4.dp
private const val CoverShadowAlpha = 0.28f
private const val LiftScale = 1.08f
private val LiftShadowDrop = 5.dp
private const val LiftShadowAlpha = 0.1f
private val TuckSlide = 18.dp
private const val TuckShrink = 0.72f
private const val AutoCollapseMs = 4_500L
private const val AppearStaggerMs = 90L
private val OpenEase = tween<Float>(durationMillis = 640, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))
private val CloseEase = tween<Float>(durationMillis = 460, easing = CubicBezierEasing(0.33f, 0.9f, 0.3f, 1f))
private val TuckSpring = spring<Float>(dampingRatio = 1f, stiffness = 900f)
private val PopSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 420f)
private val AppearSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 380f)
private val ButtonCorner = 16.dp
private val ButtonShadowBlur = 12.dp
private val ButtonShadowDrop = 4.dp
private const val ButtonShadowAlpha = 0.18f
private val RingStroke = 2.5.dp
private val RingInset = 5.dp
private val RingTrack = Color.Black.copy(alpha = 0.2f)
private val BarTrack = Color.White.copy(alpha = 0.42f)
private val TimesTop = 10.dp
private val BarShade = Color.Black.copy(alpha = 0.22f)
private val BarShadeWidth = 3.dp
private val TimesShade = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 1f), blurRadius = 5f)
private val GrabWidth = 3.dp
private val KnobRadius = 7.dp
private const val MorphSteps = 64
private const val MorphStagger = 0.45f
private val PlaySpring = spring<Float>(dampingRatio = 0.55f, stiffness = 520f)
private val GrabSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 600f)
private const val NoScrub = -1f

internal enum class MochyPillShape { COVER, PILL, OPEN }

@Immutable
internal class MochyPillMetrics(val bubbleWidth: Dp) {
    val pillWidth: Dp get() = Margin * 2 + Cover + Gap + bubbleWidth

    fun width(shape: MochyPillShape): Dp = when (shape) {
        MochyPillShape.COVER -> Margin * 2 + Cover
        MochyPillShape.PILL -> pillWidth
        MochyPillShape.OPEN -> pillWidth + ButtonExtra
    }

    fun height(shape: MochyPillShape): Dp = when (shape) {
        MochyPillShape.COVER -> Margin * 2 + Cover
        MochyPillShape.PILL -> Margin * 2 + maxOf(Cover, BubbleTop + BubbleHeight)
        MochyPillShape.OPEN -> Margin * 2 + maxOf(Cover, BubbleTop + BubbleHeight) + BarArea
    }

    companion object {
        val Margin = 20.dp
        val Cover = 62.dp
        val Gap = 10.dp
        val BubbleHeight = 58.dp
        val BubbleTop = (Cover - BubbleHeight) / 2
        val ButtonExtra = 48.dp
        val BarArea = 40.dp
        val BarTop = 14.dp
        val BarHeight = 4.dp
        val SeekReach = 22.dp
        private val WidestScreen = 412.dp

        fun bodyHeight(): Dp = maxOf(Cover, BubbleTop + BubbleHeight)
        fun barY(): Dp = Margin + bodyHeight() + BarTop + BarHeight / 2

        fun forScreen(screenWidth: Dp): MochyPillMetrics {
            val width = minOf(screenWidth, WidestScreen)
            val room = width - Margin * 2 - Cover - Gap - ButtonExtra - 12.dp
            return MochyPillMetrics(room.coerceIn(140.dp, (screenWidth - Margin * 2 - Cover - Gap - ButtonExtra - 4.dp).coerceAtLeast(150.dp)))
        }
    }
}

internal interface MochyPillHost {
    fun reserveFrame(shape: MochyPillShape)
    fun fitFrame(shape: MochyPillShape)
    fun openApp()
    fun togglePlay()
    fun seekTo(positionMs: Long)
}

@Stable
internal class MochyPillState {
    var title by mutableStateOf("")
    var artist by mutableStateOf("")
    var artworkUrl by mutableStateOf<String?>(null)
    var currentLineFallback by mutableStateOf("")
    var lyrics by mutableStateOf<List<LyricLine>>(emptyList())
    var positionMs by mutableLongStateOf(0L)
    var positionAnchorUptimeMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var accent by mutableStateOf<Color?>(null)
    var playing by mutableStateOf(false)
    var expanded by mutableStateOf(false)
    var dockEnd by mutableStateOf(true)
    var tucked by mutableStateOf(false)
    var lifted by mutableStateOf(false)
    var touchTick by mutableIntStateOf(0)
}

/**
 * Authentic Mochy FloatingPill + RingMorph + PlayButton + Speech Bubble + Scrolling Word-Synced Lyrics.
 * Ported directly from Mochy-Music's FloatingPill.kt, PillControls.kt, and PillLyrics.kt.
 */
@Composable
internal fun MochyFloatingPill(
    state: MochyPillState,
    metrics: MochyPillMetrics,
    host: MochyPillHost,
) {
    val expand = remember { Animatable(0f) }
    val tuck = remember { Animatable(1f) }
    val appear = remember { Animatable(0f) }
    val shape = when {
        state.tucked -> MochyPillShape.COVER
        state.expanded -> MochyPillShape.OPEN
        else -> MochyPillShape.PILL
    }
    LaunchedEffect(Unit) { appear.animateTo(1f, AppearSpring) }
    LaunchedEffect(shape) {
        host.reserveFrame(shape)
        if (appear.value < 0.5f) delay(AppearStaggerMs)
        coroutineScope {
            launch { expand.animateTo(if (shape == MochyPillShape.OPEN) 1f else 0f, if (shape == MochyPillShape.OPEN) OpenEase else CloseEase) }
            launch { tuck.animateTo(if (shape == MochyPillShape.COVER) 1f else 0f, if (shape == MochyPillShape.COVER) TuckSpring else PopSpring) }
        }
        host.fitFrame(shape)
    }

    val scrub = remember { mutableFloatStateOf(NoScrub) }
    val scrubbing by remember { derivedStateOf { scrub.floatValue >= 0f } }
    LaunchedEffect(state.expanded, state.touchTick, scrubbing) {
        if (!state.expanded || scrubbing) return@LaunchedEffect
        delay(AutoCollapseMs)
        state.expanded = false
    }

    val progress = remember { mutableFloatStateOf(0f) }
    val elapsed = remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.positionMs, state.durationMs) {
        val dur = state.durationMs
        progress.floatValue = if (dur > 0L) (state.positionMs.toFloat() / dur).coerceIn(0f, 1f) else 0f
        elapsed.longValue = state.positionMs
    }

    var pressed by remember { mutableStateOf(false) }
    val press = animateFloatAsState(if (pressed) 0.93f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "coverPress")
    val lift = animateFloatAsState(if (state.lifted) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "coverLift")

    val baseColors = remember(state.accent) { MochyPillColors.from(state.accent) }
    val bubbleColor = animateColorAsState(baseColors.bubble, tween(700), label = "pillBubble")
    val inkColor = animateColorAsState(baseColors.ink, tween(700), label = "pillInk")
    val tint = remember { MochyPillTint(bubbleColor, inkColor) }
    val timesShown by remember { derivedStateOf { expand.value > 0.01f } }

    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f), LocalMochyPillTint provides tint) {
        val end = state.dockEnd
        val opened = { expand.value.coerceIn(0f, 1f) }
        val tucked = { tuck.value }
        val coverScale = { press.value * (1f + (LiftScale - 1f) * lift.value) * (0.4f + 0.6f * appear.value) }
        val coverAlpha = { (appear.value * 2f).coerceIn(0f, 1f) }
        Box(Modifier.fillMaxSize()) {
            PlayButton(state, host, end, opened)
            CoverDisc(state, host, end, coverScale, coverAlpha, { lift.value }) { pressed = it }
            ProgressRing(progress, scrub, end, opened, coverScale, coverAlpha)
            if (timesShown) SongTimes(state, elapsed, scrub, opened)
            Bubble(state, metrics, end, opened, tucked)
            SeekBarTouch(state, host, scrub, progress)
        }
    }
}

private fun Modifier.fromCoverSide(end: Boolean, x: Density.() -> Float, y: Density.() -> Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(placeable.width, placeable.height) {
            val left = x()
            val placed = if (end) constraints.maxWidth - left - placeable.width else left
            placeable.place(placed.roundToInt(), y().roundToInt())
        }
    }

@Composable
private fun CoverDisc(
    state: MochyPillState,
    host: MochyPillHost,
    end: Boolean,
    coverScale: () -> Float,
    coverAlpha: () -> Float,
    lift: () -> Float,
    onPressed: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val coverPx = with(LocalDensity.current) { MochyPillMetrics.Cover.roundToPx() }
    val url = state.artworkUrl
    val request = remember(url, coverPx) { ImageRequest.Builder(context).data(url).size(coverPx).build() }
    Box(
        Modifier
            .fromCoverSide(end, { MochyPillMetrics.Margin.toPx() }, { MochyPillMetrics.Margin.toPx() })
            .size(MochyPillMetrics.Cover)
            .graphicsLayer {
                val s = coverScale()
                scaleX = s
                scaleY = s
                alpha = coverAlpha()
            }
            .mochySoftShadow(
                corner = MochyPillMetrics.Cover / 2,
                blur = CoverShadowBlur,
                offsetY = { CoverShadowDrop + LiftShadowDrop * lift() },
                alpha = { CoverShadowAlpha + LiftShadowAlpha * lift() },
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressed(true)
                        tryAwaitRelease()
                        onPressed(false)
                    },
                    onTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        state.touchTick++
                        state.expanded = !state.expanded
                    },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        host.openApp()
                    },
                )
            },
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape).background(CoverPlaceholder),
        )
    }
}

@Composable
private fun PlayButton(
    state: MochyPillState,
    host: MochyPillHost,
    end: Boolean,
    opened: () -> Float,
) {
    val haptics = LocalHapticFeedback.current
    val tint = LocalMochyPillTint.current
    val playing = animateFloatAsState(if (state.playing) 1f else 0f, PlaySpring, label = "pillPlaying")
    var pressed by remember { mutableStateOf(false) }
    val press = animateFloatAsState(if (pressed) 0.82f else 1f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "pillPlayPress")
    Box(
        Modifier
            .fromCoverSide(end, { (MochyPillMetrics.Margin + MochyPillMetrics.Cover / 2).toPx() }, { MochyPillMetrics.Margin.toPx() })
            .layout { measurable, _ ->
                val width = (MochyPillMetrics.Cover / 2).roundToPx() + (MochyPillMetrics.ButtonExtra.toPx() * opened()).roundToInt()
                val height = MochyPillMetrics.Cover.roundToPx()
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(0, 0) }
            }
            .graphicsLayer { alpha = (opened() * 4f).coerceIn(0f, 1f) }
            .mochySoftShadow(ButtonCorner, ButtonShadowBlur, { ButtonShadowDrop }, { ButtonShadowAlpha * opened() })
            .drawBehind {
                val corner = ButtonCorner.toPx()
                drawRoundRect(tint.bubble, cornerRadius = CornerRadius(corner, corner))
            },
    )
    val tapToggle = if (state.expanded) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = {
                    state.touchTick++
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    host.togglePlay()
                },
            )
        }
    } else {
        Modifier
    }
    val toCover = if (end) 1f else -1f
    Box(
        modifier = Modifier
            .fromCoverSide(end, { (MochyPillMetrics.Margin + MochyPillMetrics.Cover).toPx() }, { MochyPillMetrics.Margin.toPx() })
            .size(MochyPillMetrics.ButtonExtra, MochyPillMetrics.Cover)
            .then(tapToggle)
            .graphicsLayer {
                val t = opened()
                val shown = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)
                alpha = shown
                val scale = (0.6f + 0.4f * shown) * press.value
                scaleX = scale
                scaleY = scale
                translationX = toCover * MochyPillMetrics.ButtonExtra.toPx() / 2f * (1f - t)
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Pause,
            contentDescription = null,
            tint = tint.ink,
            modifier = Modifier.size(26.dp).graphicsLayer {
                val k = playing.value.coerceIn(0f, 1f)
                alpha = k
                scaleX = 0.5f + 0.5f * k
                scaleY = 0.5f + 0.5f * k
            },
        )
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = tint.ink,
            modifier = Modifier.size(26.dp).graphicsLayer {
                val k = (1f - playing.value).coerceIn(0f, 1f)
                alpha = k
                scaleX = 0.5f + 0.5f * k
                scaleY = 0.5f + 0.5f * k
            },
        )
    }
}

@Composable
private fun Bubble(
    state: MochyPillState,
    metrics: MochyPillMetrics,
    end: Boolean,
    opened: () -> Float,
    tucked: () -> Float,
) {
    val toCover = if (end) 1f else -1f
    val tint = LocalMochyPillTint.current
    Box(
        Modifier
            .fromCoverSide(
                end,
                { (MochyPillMetrics.Margin + MochyPillMetrics.Cover + MochyPillMetrics.Gap).toPx() + MochyPillMetrics.ButtonExtra.toPx() * opened() },
                { (MochyPillMetrics.Margin + MochyPillMetrics.BubbleTop).toPx() },
            )
            .size(metrics.bubbleWidth, MochyPillMetrics.BubbleHeight)
            .graphicsLayer {
                val k = tucked()
                val scale = 1f - TuckShrink * k
                scaleX = scale
                scaleY = scale
                alpha = (1f - k * 1.6f).coerceIn(0f, 1f)
                translationX = toCover * TuckSlide.toPx() * k
                transformOrigin = TransformOrigin(if (end) 1f else 0f, TailAt)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .mochySoftShadow(BubbleCorner, BubbleShadowBlur, { BubbleShadowDrop }, { BubbleShadowAlpha })
            .drawWithCache {
                val outline = bubblePath(size, BubbleCorner.toPx(), TailWidth.toPx(), TailHeight.toPx(), size.height * TailAt, end)
                onDrawBehind { drawPath(outline, tint.bubble) }
            },
    ) {
        val lines = state.lyrics
        val livePosMs = remember { mutableLongStateOf(state.positionMs) }
        LaunchedEffect(state.playing, lines.isNotEmpty()) {
            if (!state.playing || lines.isEmpty()) {
                livePosMs.longValue = state.positionMs
                return@LaunchedEffect
            }
            while (true) {
                androidx.compose.runtime.withFrameNanos {
                    val anchorUptime = state.positionAnchorUptimeMs
                    val base = state.positionMs
                    val delta = if (anchorUptime > 0L) {
                        (android.os.SystemClock.elapsedRealtime() - anchorUptime).coerceIn(0L, 480L)
                    } else 0L
                    livePosMs.longValue = base + delta
                }
            }
        }
        val pos = if (state.playing && lines.isNotEmpty()) livePosMs.longValue else state.positionMs
        val activeIdx by remember(lines) {
            derivedStateOf {
                if (lines.isEmpty()) -1 else lines.indexOfLast { it.timeMs <= livePosMs.longValue && !it.isGap }
            }
        }
        val activeLine = lines.getOrNull(activeIdx)
        val nextLine = remember(lines, activeIdx) {
            if (activeIdx >= 0) {
                ((activeIdx + 1) until lines.size).firstOrNull { !lines[it].isGap && lines[it].text.isNotBlank() }?.let { lines[it] }
            } else {
                lines.firstOrNull { !it.isGap && it.text.isNotBlank() }
            }
        }
        val nextStartMs = nextLine?.timeMs ?: ((activeLine?.timeMs ?: pos) + 3800L)

        val topText = when {
            activeLine != null && activeLine.text.isNotBlank() -> activeLine.text
            state.currentLineFallback.isNotBlank() -> state.currentLineFallback
            state.title.isNotBlank() -> state.title
            else -> "Beryl"
        }
        val subText = when {
            activeLine != null && nextLine != null -> nextLine.text
            state.currentLineFallback.isNotBlank() -> state.title.ifBlank { state.artist }
            else -> state.artist
        }

        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(BubbleCorner))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            AnimatedContent(
                targetState = activeIdx to topText,
                transitionSpec = {
                    (slideInVertically(spring(dampingRatio = 0.84f, stiffness = 240f)) { it / 2 } +
                        scaleIn(spring(dampingRatio = 0.82f, stiffness = 260f), 0.90f) +
                        fadeIn(tween(220)))
                        .togetherWith(
                            slideOutVertically(spring(dampingRatio = 0.86f, stiffness = 200f)) { -it / 2 } +
                                scaleOut(tween(180), 0.92f) +
                                fadeOut(tween(180)),
                        )
                        .using(SizeTransform(clip = true))
                },
                label = "mochyPillTopLine",
            ) { (idx, txt) ->
                val renderedLine = lines.getOrNull(idx)
                if (renderedLine != null && renderedLine.text == txt) {
                    val renderedNextMs = ((idx + 1) until lines.size)
                        .firstOrNull { !lines[it].isGap && lines[it].text.isNotBlank() }
                        ?.let { lines[it].timeMs }
                        ?: (renderedLine.timeMs + 3800L)
                    val density = LocalDensity.current
                    val maxViewportPx = with(density) { (metrics.bubbleWidth - 28.dp).toPx().coerceAtLeast(1f) }
                    var textWidthPx by remember(idx, txt) { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp)),
                    ) {
                        com.music.bitchord.ui.player.mochy.MochyProgressiveLyricText(
                            line = renderedLine,
                            nextLineStartMs = renderedNextMs,
                            positionMsProvider = { if (state.playing) livePosMs.longValue else state.positionMs },
                            brightColor = tint.ink,
                            dimColor = tint.waiting,
                            style = TextStyle(
                                fontFamily = MochyInterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                letterSpacing = (-0.025).em,
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            featherDp = 22.dp,
                            onTextLayoutResult = { tl ->
                                textWidthPx = tl.size.width.toFloat()
                            },
                            modifier = Modifier.graphicsLayer {
                                val overflow = (textWidthPx - maxViewportPx).coerceAtLeast(0f)
                                if (overflow > 4f) {
                                    val len = renderedLine.text.length.coerceAtLeast(1).toFloat()
                                    val pRaw = com.music.bitchord.ui.player.mochy.computeMochyCharsSungAt(
                                        renderedLine,
                                        renderedNextMs,
                                        if (state.playing) livePosMs.longValue else state.positionMs,
                                    ) / len
                                    val u = ((pRaw - 0.14f) / 0.72f).coerceIn(0f, 1f)
                                    val eased = u * u * (3f - 2f * u)
                                    translationX = -overflow * eased
                                } else {
                                    translationX = 0f
                                }
                            },
                        )
                    }
                } else {
                    BasicText(
                        text = txt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            letterSpacing = (-0.025).em,
                            color = tint.ink,
                        ),
                    )
                }
            }
            if (subText.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = MochyInterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = (-0.02).em,
                        color = tint.waiting,
                    ),
                )
            }
        }
    }
}

private fun bubblePath(size: Size, corner: Float, tailWidth: Float, tailHeight: Float, tailY: Float, end: Boolean): Path {
    val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(corner))) }
    val x = { from: Float -> if (end) size.width - from else from }
    val tail = Path().apply {
        moveTo(x(2f), tailY - tailHeight / 2f)
        quadraticTo(x(-tailWidth * 0.55f), tailY - tailHeight * 0.1f, x(-tailWidth), tailY + tailHeight * 0.08f)
        quadraticTo(x(-tailWidth * 0.4f), tailY + tailHeight * 0.4f, x(2f), tailY + tailHeight / 2f)
        close()
    }
    return Path().apply { op(body, tail, PathOperation.Union) }
}

@Composable
private fun ProgressRing(
    progress: MutableFloatState,
    scrub: MutableFloatState,
    end: Boolean,
    opened: () -> Float,
    coverScale: () -> Float,
    coverAlpha: () -> Float,
) {
    val morph = remember { RingMorph() }
    val grabbing by remember { derivedStateOf { scrub.floatValue >= 0f } }
    val grab = animateFloatAsState(if (grabbing) 1f else 0f, GrabSpring, label = "pillBarGrab")
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val t = opened()
            val shown = coverAlpha()
            if (shown <= 0f) return@drawBehind
            val margin = MochyPillMetrics.Margin.toPx()
            val cover = MochyPillMetrics.Cover.toPx()
            val barHeight = MochyPillMetrics.BarHeight.toPx()
            val center = Offset(if (end) size.width - margin - cover / 2f else margin + cover / 2f, margin + cover / 2f)
            val radius = (cover / 2f - RingInset.toPx()) * coverScale()
            val barLeft = margin + barHeight / 2f
            val barRight = size.width - margin - barHeight / 2f
            val barY = MochyPillMetrics.barY().toPx()
            val stroke = RingStroke.toPx() + (barHeight - RingStroke.toPx()) * t
            val track = lerp(RingTrack, BarTrack, t).copy(alpha = lerp(RingTrack, BarTrack, t).alpha * shown)
            val head = Color.White.copy(alpha = shown)
            val played = scrub.floatValue.takeIf { it >= 0f } ?: progress.floatValue
            val shade = ((t - 0.85f) / 0.15f).coerceIn(0f, 1f)
            if (shade > 0f) {
                val wide = stroke + GrabWidth.toPx() * grab.value + BarShadeWidth.toPx()
                drawLine(BarShade.copy(alpha = BarShade.alpha * shade), Offset(barLeft, barY), Offset(barRight, barY), wide, StrokeCap.Round)
            }
            when {
                t <= 0.001f -> {
                    drawCircle(track, radius, center, style = Stroke(stroke))
                    drawArc(
                        color = head,
                        startAngle = -90f,
                        sweepAngle = 360f * played,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                t >= 0.999f -> {
                    val thick = stroke + GrabWidth.toPx() * grab.value
                    val headX = barLeft + (barRight - barLeft) * played
                    drawLine(track, Offset(barLeft, barY), Offset(barRight, barY), thick, StrokeCap.Round)
                    drawLine(head, Offset(barLeft, barY), Offset(headX, barY), thick, StrokeCap.Round)
                    if (grab.value > 0.01f) drawCircle(head, KnobRadius.toPx() * grab.value, Offset(headX, barY))
                }
                else -> with(morph) {
                    set(center, radius, barLeft, barRight, barY, t)
                    drawMorph(track, head, played, stroke)
                }
            }
        },
    )
}

private class RingMorph {
    private val trackPath = Path()
    private val playedPath = Path()
    private val point = FloatArray(2)
    private var center = Offset.Zero
    private var radius = 0f
    private var barLeft = 0f
    private var barRight = 0f
    private var barY = 0f
    private var t = 0f

    fun set(center: Offset, radius: Float, barLeft: Float, barRight: Float, barY: Float, t: Float) {
        this.center = center
        this.radius = radius
        this.barLeft = barLeft
        this.barRight = barRight
        this.barY = barY
        this.t = t
    }

    fun DrawScope.drawMorph(track: Color, head: Color, played: Float, stroke: Float) {
        trace(trackPath, 1f)
        trace(playedPath, played)
        val style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(trackPath, track, style = style)
        if (played > 0f) drawPath(playedPath, head, style = style)
    }

    private fun trace(path: Path, upTo: Float) {
        path.reset()
        pointAt(0f)
        path.moveTo(point[0], point[1])
        val last = (upTo * MorphSteps).toInt()
        for (i in 1..last) {
            pointAt(i / MorphSteps.toFloat())
            path.lineTo(point[0], point[1])
        }
        if (upTo * MorphSteps > last) {
            pointAt(upTo)
            path.lineTo(point[0], point[1])
        }
    }

    private fun pointAt(s: Float) {
        val raw = (t * (1f + MorphStagger) - s * MorphStagger).coerceIn(0f, 1f)
        val m = raw * raw * (3f - 2f * raw)
        val angle = (-90f + 360f * s) * (PI.toFloat() / 180f)
        val ringX = center.x + radius * cos(angle)
        val ringY = center.y + radius * sin(angle)
        val lineX = barLeft + (barRight - barLeft) * s
        point[0] = ringX + (lineX - ringX) * m
        point[1] = ringY + (barY - ringY) * m
    }
}

@Composable
private fun SeekBarTouch(state: MochyPillState, host: MochyPillHost, scrub: MutableFloatState, progress: MutableFloatState) {
    if (!state.expanded) return
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .layout { measurable, constraints ->
                val height = (MochyPillMetrics.SeekReach * 2).roundToPx()
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(placeable.width, placeable.height) {
                    placeable.place(0, (MochyPillMetrics.barY() - MochyPillMetrics.SeekReach).roundToPx())
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val left = (MochyPillMetrics.Margin + MochyPillMetrics.BarHeight / 2).toPx()
                    val span = (size.width - left * 2f).coerceAtLeast(1f)
                    val at = { x: Float -> ((x - left) / span).coerceIn(0f, 1f) }
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    state.touchTick++
                    scrub.floatValue = at(down.position.x)
                    down.consume()
                    var letGo = false
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                letGo = true
                                break
                            }
                            scrub.floatValue = at(change.position.x)
                            change.consume()
                        }
                    } finally {
                        val to = scrub.floatValue
                        val dur = state.durationMs
                        if (letGo && to >= 0f && dur > 0L) {
                            progress.floatValue = to
                            host.seekTo((to * dur).toLong())
                        }
                        state.touchTick++
                        scrub.floatValue = NoScrub
                    }
                }
            },
    )
}

@Composable
private fun SongTimes(state: MochyPillState, elapsed: MutableLongState, scrub: MutableFloatState, opened: () -> Float) {
    val style = remember {
        TextStyle(
            fontFamily = MochyInterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.86f),
            shadow = TimesShade,
        )
    }
    val timesY: Density.() -> Int = { (MochyPillMetrics.barY() + MochyPillMetrics.BarHeight / 2 + TimesTop).roundToPx() }
    val shown: GraphicsLayerScope.() -> Unit = {
        val k = ((opened() - 0.5f) / 0.5f).coerceIn(0f, 1f)
        alpha = k
        translationY = (1f - k) * 6.dp.toPx()
    }
    val dur = state.durationMs
    val gone = scrub.floatValue.takeIf { it >= 0f }?.let { (it * dur).toLong() } ?: elapsed.longValue
    BasicText(
        text = formatPillTime(gone),
        style = style,
        modifier = Modifier.offset { IntOffset(MochyPillMetrics.Margin.roundToPx(), timesY()) }.graphicsLayer(shown),
    )
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
        BasicText(
            text = formatPillTime(dur),
            style = style,
            modifier = Modifier.offset { IntOffset(-MochyPillMetrics.Margin.roundToPx(), timesY()) }.graphicsLayer(shown),
        )
    }
}

private fun formatPillTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "$m:${s.toString().padStart(2, '0')}"
}
