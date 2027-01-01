package com.music.bitchord.ui.player.mochy

import com.music.bitchord.ui.tr
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

// Exact Mochy StreamFormatBadge.kt
@Composable
fun MochyStreamFormatBadge(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 18.dp,
    color: Color = Color.White.copy(alpha = 0.55f),
) {
    val fontSize = with(LocalDensity.current) { (height * 0.5f).toSp() }
    val style = TextStyle(
        color = color,
        fontFamily = MochyInterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = fontSize,
        letterSpacing = 0.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .border(height * 0.0625f, color, RoundedCornerShape(height * 0.31f))
            .padding(horizontal = height * 0.29f),
    ) {
        Text(text = text, style = style, maxLines = 1, softWrap = false)
    }
}

fun extractMochyCodecBadge(outputFormatSummary: String): String? {
    val upper = outputFormatSummary.uppercase()
    val known = listOf("ALAC", "FLAC", "OPUS", "VORBIS", "AAC", "MP3", "DSD", "WAV", "PCM")
    val hit = known.firstOrNull { upper.contains(it) } ?: return null
    val rateMatch = Regex("""(\d{2,3}(?:[.,]\d)?)\s*KHZ""").find(upper)
    return if (rateMatch != null) {
        "$hit · ${rateMatch.groupValues[1].replace('.', ',')} KHz"
    } else {
        hit
    }
}

// Exact Mochy circular icon button backed by Mochy vector drawable resources
@Composable
fun MochyDrawableCircle(
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    fill: Color = Color.White.copy(alpha = 0.12f),
    tint: Color = Color.White.copy(alpha = 0.92f),
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 720f),
        label = "mochyCirclePress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(fill),
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(tint),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

// Exact Mochy LyricsGlowLine quantized DECAL RenderEffect cache (zero per-frame allocations)
private const val MochyBlurQuantStepPx = 0.5f
private val mochyLyricBlurCache: Array<androidx.compose.ui.graphics.RenderEffect?> = arrayOfNulls(32)

fun mochyLyricBlurEffect(radiusPx: Float): androidx.compose.ui.graphics.RenderEffect? {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S || radiusPx <= 0.15f) return null
    val step = (radiusPx / MochyBlurQuantStepPx).toInt().coerceIn(1, mochyLyricBlurCache.lastIndex)
    mochyLyricBlurCache[step]?.let { return it }
    val q = step * MochyBlurQuantStepPx
    return android.graphics.RenderEffect
        .createBlurEffect(q, q, android.graphics.Shader.TileMode.DECAL)
        .asComposeRenderEffect()
        .also { mochyLyricBlurCache[step] = it }
}

// Exact Mochy 3 breathing interlude dots shown in Poster & Turntable bottom deck (vid3 & vid4)
@Composable
fun MochyInterludeDots(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    dotSize: Dp = 9.dp,
    gap: Dp = 7.dp,
) {
    val infinite = rememberInfiniteTransition(label = "mochyInterlude")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dotPhase",
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { i ->
            val alpha = if (isPlaying) {
                val wave = ((sin((phase * 2f * PI) - i * 0.85) + 1.0) / 2.0).toFloat()
                0.28f + 0.72f * wave
            } else {
                0.35f + (if (i == 0) 0.25f else 0f)
            }
            val sc = if (isPlaying) {
                val wave = ((sin((phase * 2f * PI) - i * 0.85) + 1.0) / 2.0).toFloat()
                0.86f + 0.22f * wave
            } else {
                1f
            }
            Box(
                Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = sc
                        scaleY = sc
                    }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

// Builds word-by-word highlighted AnnotatedString using real LyricWord timings if available,
// or smoothly interpolating across words over the line duration.
fun buildMochyWordSyncedText(
    line: LyricLine,
    nextLineStartMs: Long,
    positionMs: Long,
    brightColor: Color,
    dimColor: Color,
    sungWeight: FontWeight? = null,
    unsungWeight: FontWeight? = null,
): AnnotatedString = buildAnnotatedString {
    if (line.words.isNotEmpty()) {
        val text = line.text
        var cursor = 0
        line.words.forEach { w ->
            val found = text.indexOf(w.text, startIndex = cursor, ignoreCase = false)
            if (found >= 0) {
                if (found > cursor) {
                    val gapCol = if (positionMs >= w.startMs) brightColor else dimColor
                    withStyle(SpanStyle(color = gapCol)) {
                        append(text.substring(cursor, found))
                    }
                }
                val endIdx = (found + w.text.length).coerceIn(found, text.length)
                val sungFrac = if (w.endMs > w.startMs) {
                    ((positionMs - w.startMs).toFloat() / (w.endMs - w.startMs)).coerceIn(0f, 1f)
                } else if (positionMs >= w.startMs) 1f else 0f
                val isBright = sungFrac > 0.15f
                withStyle(
                    SpanStyle(
                        color = if (isBright) brightColor else dimColor,
                        fontWeight = if (isBright) sungWeight else unsungWeight,
                    ),
                ) {
                    append(text.substring(found, endIdx))
                }
                cursor = endIdx
            }
        }
        if (cursor < text.length) {
            val tailCol = if (positionMs >= (line.words.lastOrNull()?.endMs ?: 0L)) brightColor else dimColor
            withStyle(SpanStyle(color = tailCol)) { append(text.substring(cursor)) }
        }
        return@buildAnnotatedString
    }
    // Line-synced fallback: interpolate word-by-word smoothly across line span
    val words = line.text.split(' ')
    val span = (nextLineStartMs - line.timeMs).coerceIn(900L, 6500L)
    val frac = ((positionMs - line.timeMs).toFloat() / span).coerceIn(0f, 1f)
    val litCount = (frac * (words.size + 0.35f)).toInt().coerceIn(1, words.size)
    words.forEachIndexed { idx, w ->
        val isLit = idx < litCount
        withStyle(
            SpanStyle(
                color = if (isLit) brightColor else dimColor,
                fontWeight = if (isLit) sungWeight else unsungWeight,
            ),
        ) {
            append(w)
            if (idx != words.lastIndex) append(' ')
        }
    }
}

/**
 * Computes continuous fractional character position sung in [line] at [positionMs].
 * Uses [com.music.bitchord.data.lyrics.LyricWord.charsSungAt] for real syllable/word timing
 * when available, falling back to smooth linear interpolation across the line span.
 */
fun computeMochyCharsSungAt(
    line: LyricLine,
    nextLineStartMs: Long,
    positionMs: Long,
): Float {
    val text = line.text
    if (text.isEmpty()) return 0f
    if (line.words.isNotEmpty()) {
        var cursor = 0
        var sungChars = 0f
        for (w in line.words) {
            val found = text.indexOf(w.text, startIndex = cursor, ignoreCase = false)
            if (found < 0) continue
            val endIdx = (found + w.text.length).coerceIn(found, text.length)
            if (positionMs < w.startMs) {
                return sungChars.coerceAtLeast(found.toFloat().let { if (sungChars > 0f) sungChars else 0f })
            }
            if (positionMs < w.endMs) {
                val within = w.charsSungAt(positionMs).coerceIn(0f, w.text.length.toFloat())
                return (found + within).coerceIn(0f, text.length.toFloat())
            }
            sungChars = endIdx.toFloat()
            cursor = endIdx
        }
        val lastEnd = line.words.lastOrNull()?.endMs ?: line.timeMs
        return if (positionMs >= lastEnd) text.length.toFloat() else sungChars
    }
    val endMs = line.sungUntilMs?.takeIf { it > line.timeMs } ?: nextLineStartMs
    val span = (endMs - line.timeMs).coerceIn(850L, 6500L)
    val frac = ((positionMs - line.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    return frac * text.length.toFloat()
}

/**
 * True continuous progressive lyric sweep (Apple Music / Mochy style):
 * renders dim base text once, and masks bright text on an offscreen GPU layer with a feathered
 * horizontal gradient per visual line using `BlendMode.DstOut`, advancing smoothly pixel-by-pixel
 * following [computeMochyCharsSungAt] instead of snapping whole words bright/dim.
 */
@Composable
fun MochyProgressiveLyricText(
    line: LyricLine,
    nextLineStartMs: Long,
    positionMsProvider: () -> Long,
    brightColor: Color,
    dimColor: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
    featherDp: Dp = 26.dp,
    onTextLayoutResult: ((androidx.compose.ui.text.TextLayoutResult) -> Unit)? = null,
) {
    val featherPx = with(LocalDensity.current) { featherDp.toPx() }
    var textLayout by remember(line.text, style, maxLines, softWrap) {
        androidx.compose.runtime.mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null)
    }
    Box(modifier = modifier) {
        // Base dim text
        Text(
            text = line.text,
            color = dimColor,
            style = style,
            maxLines = maxLines,
            softWrap = softWrap,
            overflow = overflow,
            onTextLayout = {
                textLayout = it
                onTextLayoutResult?.invoke(it)
            },
        )
        // Bright swept overlay masked per visual line via BlendMode.DstOut
        Text(
            text = line.text,
            color = brightColor,
            style = style,
            maxLines = maxLines,
            softWrap = softWrap,
            overflow = overflow,
            modifier = Modifier
                .graphicsLayer {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                }
                .then(
                    Modifier.drawWithContentCompat(
                        drawOverlay = {
                            drawContent()
                            val tl = textLayout
                            val textLen = tl?.layoutInput?.text?.length ?: 0
                            if (tl == null || textLen <= 0 || size.width <= 1f || size.height <= 1f) {
                                drawRect(
                                    color = Color.Black,
                                    blendMode = androidx.compose.ui.graphics.BlendMode.DstOut,
                                )
                                return@drawWithContentCompat
                            }
                            val sungChars = computeMochyCharsSungAt(line, nextLineStartMs, positionMsProvider())
                            val halfFeather = featherPx * 0.5f
                            val lineCount = tl.lineCount
                            for (i in 0 until lineCount) {
                                val lineStart = tl.getLineStart(i)
                                val lineEnd = tl.getLineEnd(i, visibleEnd = true)
                                val top = if (i == 0) 0f else tl.getLineTop(i) - 1.5f
                                val bottom = if (i == lineCount - 1) size.height else tl.getLineBottom(i) + 1.5f
                                val bandH = (bottom - top).coerceAtLeast(0f)
                                if (bandH <= 0f || lineEnd <= lineStart) continue
                                if (sungChars >= lineEnd.toFloat()) {
                                    // Line is completely sung — keep full bright text.
                                    continue
                                }
                                if (sungChars <= lineStart.toFloat()) {
                                    // Line has not started singing yet — erase completely so dim text shows.
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = androidx.compose.ui.geometry.Offset(0f, top),
                                        size = androidx.compose.ui.geometry.Size(size.width, bandH),
                                        blendMode = androidx.compose.ui.graphics.BlendMode.DstOut,
                                    )
                                    continue
                                }
                                val safeMaxChar = (minOf(lineEnd, textLen) - 1).coerceAtLeast(0)
                                val charIdx = sungChars.toInt().coerceIn(lineStart.coerceIn(0, safeMaxChar), safeMaxChar)
                                val charFrac = (sungChars - charIdx).coerceIn(0f, 1f)
                                val box = runCatching { tl.getBoundingBox(charIdx) }.getOrNull() ?: continue
                                val sweepX = (box.left + (box.right - box.left) * charFrac).coerceIn(0f, size.width)
                                val fadeStart = (sweepX - halfFeather).coerceAtLeast(0f)
                                val fadeEnd = (sweepX + halfFeather).coerceAtMost(size.width)
                                if (fadeEnd > fadeStart + 0.5f) {
                                    drawRect(
                                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0f to Color.Transparent,
                                                1f to Color.Black,
                                            ),
                                            startX = fadeStart,
                                            endX = fadeEnd,
                                        ),
                                        topLeft = androidx.compose.ui.geometry.Offset(fadeStart, top),
                                        size = androidx.compose.ui.geometry.Size(fadeEnd - fadeStart, bandH),
                                        blendMode = androidx.compose.ui.graphics.BlendMode.DstOut,
                                    )
                                }
                                if (fadeEnd < size.width) {
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = androidx.compose.ui.geometry.Offset(fadeEnd, top),
                                        size = androidx.compose.ui.geometry.Size(size.width - fadeEnd, bandH),
                                        blendMode = androidx.compose.ui.graphics.BlendMode.DstOut,
                                    )
                                }
                            }
                        },
                    ),
                ),
        )
    }
}

private fun Modifier.drawWithContentCompat(
    drawOverlay: androidx.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit,
): Modifier = this.drawWithContent(drawOverlay)

// Exact Mochy FlagshipCardLook & PlayerBottomCardStack used at bottom of Turntable (vid4!)
@Immutable
data class MochyCardLook(
    val corner: Dp = 24.dp,
    val frontFill: Float = 0.025f,
    val frontBorder: Float = 0.08f,
    val backFill: Float = 0.012f,
    val backBorder: Float = 0.04f,
    val borderWidth: Dp = 1.15.dp,
)

@Composable
fun MochyBottomCardStack(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    look: MochyCardLook = MochyCardLook(),
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val guard = LocalMochyGestureGuard.current
    val cardHeight = 46.dp
    val peekOffset = 7.dp
    val peekInset = 10.dp
    val bottomBleed = 100.dp
    val flipDistancePx = with(LocalDensity.current) { 70.dp.toPx() }
    var frontIsQueue by remember { mutableIntStateOf(0) } // 0 = Lyrics, 1 = Queue
    val flipOffset = remember { Animatable(0f) }

    val synced = remember(session.lyrics) { session.syncedLyrics }
    val offsetMs = session.lyricsOffsetMs.toLong()
    val posMs by remember(position) { derivedStateOf { position.positionMs() + offsetMs } }

    val activeIdx = remember(synced, posMs) {
        if (synced.isEmpty()) -1
        else synced.indexOfLast { it.timeMs <= posMs }
    }
    val activeLine = synced.getOrNull(activeIdx)
    val nextLineMs = synced.getOrNull(activeIdx + 1)?.timeMs ?: ((activeLine?.timeMs ?: 0L) + 3500L)
    val waitingForFirstLyric = synced.isNotEmpty() && activeIdx < 0
    val nextTrack = session.queue.getOrNull(session.queueIndex + 1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight + peekOffset)
            // Directional upward-only swipe matching Mochy PlayerBottomCardStack.kt
            .then(
                if (session.isPreview) {
                    Modifier
                } else {
                    Modifier.pointerInput(guard, flipDistancePx) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var claimed = false
                            var travelled = 0f
                            var dragAccum = 0f
                            val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    val dy = ch.position.y - ch.previousPosition.y
                                    travelled += dy
                                    if (!claimed) {
                                        if (travelled < -slop) {
                                            claimed = true
                                            guard?.begin()
                                            dragAccum = 0f
                                            velocityTracker.resetTracking()
                                        } else if (travelled > slop) {
                                            break
                                        }
                                    }
                                    if (claimed) {
                                        ch.consume()
                                        velocityTracker.addPosition(ch.uptimeMillis, ch.position)
                                        dragAccum += -dy
                                        val frac = (dragAccum / flipDistancePx).coerceIn(-0.15f, 1f)
                                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                            flipOffset.snapTo(frac)
                                        }
                                    }
                                }
                                if (claimed) {
                                    val velPx = -velocityTracker.calculateVelocity().y
                                    val velProgress = (velPx / flipDistancePx.coerceAtLeast(1f)).coerceIn(-6f, 6f)
                                    val shouldFlip = dragAccum >= flipDistancePx * 0.35f || velProgress > 1.8f
                                    if (shouldFlip) {
                                        frontIsQueue = 1 - frontIsQueue
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    scope.launch {
                                        flipOffset.animateTo(
                                            targetValue = 0f,
                                            initialVelocity = if (shouldFlip) 0f else velProgress * 0.4f,
                                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                                        )
                                    }
                                }
                            } finally {
                                if (claimed) guard?.end()
                            }
                        }
                    }
                },
            ),
    ) {
        // Back peeking card (exact BackCardScale = 0.94f, translucent fill & hairline border)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp + peekInset)
                .height(cardHeight + bottomBleed)
                .graphicsLayer {
                    scaleX = 0.94f
                    translationY = -flipOffset.value.coerceAtLeast(0f) * 8.dp.toPx()
                }
                .clip(RoundedCornerShape(topStart = look.corner, topEnd = look.corner))
                .background(Color.White.copy(alpha = look.backFill))
                .border(
                    width = look.borderWidth,
                    color = Color.White.copy(alpha = look.backBorder),
                    shape = RoundedCornerShape(topStart = look.corner, topEnd = look.corner),
                ),
        )

        // Front main card extending past bottom edge (no opaque slab hiding blurred backdrop)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = peekOffset)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(cardHeight + bottomBleed)
                .graphicsLayer {
                    translationY = -flipOffset.value.coerceIn(-0.1f, 0.35f) * 20.dp.toPx()
                }
                .clip(RoundedCornerShape(topStart = look.corner, topEnd = look.corner))
                .background(Color.White.copy(alpha = look.frontFill))
                .border(
                    width = look.borderWidth,
                    color = Color.White.copy(alpha = look.frontBorder),
                    shape = RoundedCornerShape(topStart = look.corner, topEnd = look.corner),
                )
                .clickable(enabled = !session.isPreview) {
                    if (frontIsQueue == 0) onOpenLyrics() else onOpenQueue()
                }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                AnimatedContent(
                    targetState = frontIsQueue,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(180)) { -it / 2 })
                    },
                    label = "deckCard",
                ) { cardMode ->
                    if (cardMode == 0) {
                        when {
                            activeLine != null -> {
                                MochyProgressiveLyricText(
                                    line = activeLine,
                                    nextLineStartMs = nextLineMs,
                                    positionMsProvider = { position.positionMs() + offsetMs },
                                    brightColor = Color.White,
                                    dimColor = Color.White.copy(alpha = 0.40f),
                                    style = berylLyricStyle(TextStyle(
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    featherDp = 22.dp,
                                )
                            }
                            waitingForFirstLyric -> {
                                MochyInterludeDots(
                                    isPlaying = session.isPlaying,
                                    color = Color.White.copy(alpha = 0.85f),
                                    dotSize = 7.dp,
                                    gap = 6.dp,
                                )
                            }
                            else -> {
                                Text(
                                    text = tr("Lyrics · Tap to open", "Lirik · Ketuk untuk membuka"),
                                    color = Color.White.copy(alpha = 0.56f),
                                    fontFamily = MochyInterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AsyncImage(
                                model = nextTrack?.thumbnailUrl ?: session.song.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.08f)),
                            )
                            Text(
                                text = if (nextTrack != null) tr("Next: ${nextTrack.title}", "Berikutnya: ${nextTrack.title}") else tr("Up Next · ${session.queue.size} songs", "Berikutnya · ${session.queue.size} lagu"),
                                color = Color.White.copy(alpha = 0.88f),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Beryl: terapkan "Font Size" dan "Bold Text" lirik; nilai bawaan tidak mengubah tampilan. */
@Composable
internal fun berylLyricStyle(base: TextStyle): TextStyle {
    val scale by com.music.bitchord.ui.SpotifyModState.lyricsFontSizeScale.collectAsStateWithLifecycle()
    val bold by com.music.bitchord.ui.SpotifyModState.lyricsBoldWeight.collectAsStateWithLifecycle()
    return base.copy(
        fontSize = if (base.fontSize.isSpecified) base.fontSize * scale else base.fontSize,
        lineHeight = if (base.lineHeight.isSpecified) base.lineHeight * scale else base.lineHeight,
        fontWeight = if (bold) base.fontWeight else FontWeight.Medium,
    )
}
