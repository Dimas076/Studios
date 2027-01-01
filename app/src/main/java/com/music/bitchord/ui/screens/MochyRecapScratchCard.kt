package com.music.bitchord.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.IntOffset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import com.music.bitchord.data.LeaderboardEntry
import com.music.bitchord.data.TimeLeaderboardSync
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Full-bleed top Settings header faithfully matching Mochy-Music's `ProfileScreen.kt` + `IdCardBack.kt`:
 * - Edge-to-edge dark dot-grid showcase stage with giant sliding vertical "STUDIOS" column on the right edge.
 * - 3D-flippable Profile ID Card revealing Mochy-Music's exact Code 128 barcode hidden under silver `ScratchCoating`.
 * - Scratching past 42% dissolves the foil, sweeps the green scanner laser, stamps `VERIFIED`,
 *   and opens **Rewrap Yearly Story** (`onOpenRewrap`) directly!
 */

private const val IdCardAspect = 1.89f
private val ScanGreen = Color(0xFF52FF7A)
private val ScanRed = Color(0xFFFF4D4D)
private var lastLeaderboardRefreshMs = 0L

private enum class MochyScanVerdict { Valid, Invalid }

private fun easeOutCubic(t: Float): Float = 1f - (1f - t).pow(3)
private fun easeInOutCubic(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f
private fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
}
private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

@Stable
internal class MochyScratchState {
    val path = Path()
    var version by mutableIntStateOf(0)
        private set

    private val cells = BooleanArray(GridCols * GridRows)
    private var clearedCount = 0
    val revealed: Float get() = clearedCount.toFloat() / cells.size

    val dissolve = Animatable(0f)
    val flakes = ArrayList<FloatArray>()

    private var last: Offset? = null
    private val random = Random(7)

    fun begin(point: Offset, size: Size, brush: Float, now: Float) {
        last = point
        path.moveTo(point.x, point.y)
        path.lineTo(point.x + 0.1f, point.y)
        mark(point, size, brush)
        spawnFlakes(point, now, 3)
        version++
    }

    fun moveTo(point: Offset, size: Size, brush: Float, now: Float) {
        val from = last ?: return begin(point, size, brush, now)
        path.lineTo(point.x, point.y)
        val steps = (hypot(point.x - from.x, point.y - from.y) / (brush * 0.4f)).toInt().coerceIn(1, 40)
        for (s in 1..steps) mark(from + (point - from) * (s.toFloat() / steps), size, brush)
        spawnFlakes(point, now, 1 + random.nextInt(2))
        last = point
        version++
    }

    fun end() {
        last = null
    }

    private fun mark(p: Offset, size: Size, brush: Float) {
        if (size.width <= 0f || size.height <= 0f) return
        val cw = size.width / GridCols
        val ch = size.height / GridRows
        val r = brush / 2f
        val c0 = ((p.x - r) / cw).toInt().coerceIn(0, GridCols - 1)
        val c1 = ((p.x + r) / cw).toInt().coerceIn(0, GridCols - 1)
        val r0 = ((p.y - r) / ch).toInt().coerceIn(0, GridRows - 1)
        val r1 = ((p.y + r) / ch).toInt().coerceIn(0, GridRows - 1)
        for (row in r0..r1) for (col in c0..c1) {
            val cx = (col + 0.5f) * cw
            val cy = (row + 0.5f) * ch
            if (hypot(cx - p.x, cy - p.y) <= r + min(cw, ch) * 0.5f) {
                val i = row * GridCols + col
                if (!cells[i]) {
                    cells[i] = true
                    clearedCount++
                }
            }
        }
    }

    private fun spawnFlakes(at: Offset, now: Float, count: Int) {
        repeat(count) {
            flakes += floatArrayOf(
                at.x, at.y,
                (random.nextFloat() - 0.5f) * 260f,
                -random.nextFloat() * 160f,
                now,
                2.5f + random.nextFloat() * 4f,
            )
        }
        if (flakes.size > 60) flakes.subList(0, flakes.size - 60).clear()
    }

    companion object {
        private const val GridCols = 28
        private const val GridRows = 8
    }
}

@Stable
class MochyRecapPullController {
    internal var onPullDelta: ((Float) -> Boolean)? = null
    internal var onPullRelease: (() -> Unit)? = null

    fun pullDelta(dy: Float): Boolean = onPullDelta?.invoke(dy) ?: false
    fun release() { onPullRelease?.invoke() }
}

@Composable
fun MochySettingsRecapHeader(
    username: String,
    onOpenRecap: () -> Unit,
    onOpenRewrap: () -> Unit,
    modifier: Modifier = Modifier,
    pullController: MochyRecapPullController? = null,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val screenH = LocalConfiguration.current.screenHeightDp.dp

    // Exact Mochy ProfileScreen pull-down state: expand 0f (collapsed header) -> 1f (full-screen scratch stage)
    val expandAnim = remember { Animatable(0f) }
    val flipAnim = remember { Animatable(0f) }
    var isExpanded by remember { mutableStateOf(false) }
    val leaderboardEntries by TimeLeaderboardSync.entries.collectAsState()
    val myLeaderboardRank by TimeLeaderboardSync.myRank.collectAsState()
    val myLeaderboardSeconds by TimeLeaderboardSync.myTotalSeconds.collectAsState()
    LaunchedEffect(username) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastLeaderboardRefreshMs > 30_000L) {
            lastLeaderboardRefreshMs = now
            TimeLeaderboardSync.refreshLeaderboard(displayName = username)
        }
    }
    var scratchKey by remember { mutableIntStateOf(0) }
    val scratch = remember(scratchKey) { MochyScratchState() }
    val scanAnim = remember(scratchKey) { Animatable(0f) }
    var verdict by remember(scratchKey) { mutableStateOf<MochyScanVerdict?>(null) }
    var scanTriggered by remember(scratchKey) { mutableStateOf(false) }

    val cal = remember { Calendar.getInstance() }
    val year = cal.get(Calendar.YEAR)
    val isId = com.music.bitchord.ui.AppLocale.isIndonesian()
    val joinedText = remember(isId) {
        val prefix = if (isId) "Bergabung " else "Joined "
        val loc = if (isId) Locale.forLanguageTag("id-ID") else Locale.US
        prefix + SimpleDateFormat("MMM yyyy", loc).format(Date())
    }
    val payload = remember(year) { "STD-WRAP-$year" }
    val cardNumber = remember(username) {
        val h = abs((username.ifBlank { "Beryl" }).hashCode())
        "STD-%04d".format(h % 10000)
    }
    val caption = remember(payload, cardNumber) {
        payload.toList().joinToString(" ") + "  " + cardNumber
    }

    // Pause idle clock when scrolled off-screen so Settings scrolling stays locked at 120fps!
    val headerActive by com.music.bitchord.ui.SpotifyModState.settingsAtTop.collectAsState()
    var swayTime by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(headerActive, isExpanded) {
        if (!headerActive && !isExpanded) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (lastNs != 0L) {
                    swayTime = (swayTime + ((now - lastNs) / 1_000_000_000f).coerceAtMost(0.05f)) % 100f
                }
                lastNs = now
            }
        }
    }

    LaunchedEffect(isExpanded) {
        com.music.bitchord.ui.SpotifyModState.scratchCardExpanded.value = isExpanded
    }
    DisposableEffect(Unit) {
        onDispose { com.music.bitchord.ui.SpotifyModState.scratchCardExpanded.value = false }
    }

    fun expandToScratch() {
        isExpanded = true
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            launch { expandAnim.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 240f)) }
            delay(90L)
            flipAnim.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 220f))
        }
    }

    fun collapseBack() {
        isExpanded = false
        scope.launch {
            launch { flipAnim.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 280f)) }
            expandAnim.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 260f))
        }
    }

    DisposableEffect(pullController, isExpanded) {
        if (pullController != null) {
            pullController.onPullDelta = { dy ->
                when {
                    !isExpanded && dy > 0f -> {
                        val next = (expandAnim.value + dy / 520f).coerceIn(0f, 0.85f)
                        scope.launch { expandAnim.snapTo(next) }
                        true
                    }
                    !isExpanded && dy < 0f && expandAnim.value > 0.002f -> {
                        val next = (expandAnim.value + dy / 420f).coerceIn(0f, 0.85f)
                        scope.launch { expandAnim.snapTo(next) }
                        true
                    }
                    isExpanded && dy < 0f -> {
                        val next = (expandAnim.value + dy / 320f).coerceIn(0.15f, 1f)
                        scope.launch { expandAnim.snapTo(next) }
                        true
                    }
                    else -> false
                }
            }
            pullController.onPullRelease = {
                if (!isExpanded) {
                    if (expandAnim.value > 0.16f) expandToScratch()
                    else if (expandAnim.value > 0.001f) collapseBack()
                } else {
                    if (expandAnim.value < 0.88f) collapseBack()
                    else expandToScratch()
                }
            }
        }
        onDispose {
            pullController?.onPullDelta = null
            pullController?.onPullRelease = null
        }
    }

    BackHandler(enabled = isExpanded) { collapseBack() }

    fun triggerScanAndOpenWrap() {
        if (scanTriggered) return
        scanTriggered = true
        scope.launch {
            scratch.dissolve.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            verdict = MochyScanVerdict.Valid
            scanAnim.animateTo(1f, tween(1100, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(260)
            onOpenRewrap()
        }
    }

    val giantMeasurer = rememberTextMeasurer()
    val giantStyle = remember {
        TextStyle(
            color = Color.White.copy(alpha = 0.085f),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 68.sp,
            letterSpacing = 5.sp,
        )
    }
    val giantLayout = remember(giantMeasurer) {
        giantMeasurer.measure("BERYL  BERYL", giantStyle, softWrap = false, maxLines = 1)
    }

    val expand = expandAnim.value.coerceIn(0f, 1f)
    val flipAngle = (flipAnim.value * 180f).coerceIn(0f, 180f)
    val collapsedHeight = 318.dp
    val expandedHeight = (screenH * 0.84f).coerceAtLeast(520.dp)
    val currentHeight = androidx.compose.ui.unit.lerp(collapsedHeight, expandedHeight, expand)

    // Authentic Mochy ProfileScreen Full-Bleed Pull-Down Header Stage (#1C1C1C dot-grid + giant vertical STUDIOS)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(currentHeight)
            .background(Color(0xFF1C1C1C))
            .pointerInput(isExpanded) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (!isExpanded) {
                            if (expandAnim.value > 0.18f) expandToScratch() else collapseBack()
                        } else {
                            if (expandAnim.value < 0.88f) collapseBack() else expandToScratch()
                        }
                    },
                    onDragCancel = {
                        if (isExpanded) expandToScratch() else collapseBack()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (!isExpanded && dragAmount > 0f) {
                            change.consume()
                            val next = (expandAnim.value + dragAmount / 520f).coerceIn(0f, 0.85f)
                            scope.launch { expandAnim.snapTo(next) }
                        } else if (isExpanded && dragAmount < 0f) {
                            change.consume()
                            val next = (expandAnim.value + dragAmount / 320f).coerceIn(0.15f, 1f)
                            scope.launch { expandAnim.snapTo(next) }
                        }
                    },
                )
            },
    ) {
        // Cached Mochy dot-grid background
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val step = 17.5.dp.toPx()
                    val r = 1.25.dp.toPx()
                    val dotColor = Color(0xFF343438)
                    onDrawBehind {
                        var y = step * 0.5f
                        while (y < size.height) {
                            var x = step * 0.5f
                            while (x < size.width) {
                                drawCircle(dotColor, radius = r, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                },
        )

        // Giant vertical STUDIOS column sliding up the right edge (exact Mochy ProfileScreen aesthetic)
        Canvas(modifier = Modifier.matchParentSize()) {
            clipRect(0f, 0f, size.width, size.height) {
                val driftY = -((swayTime * 24f) % (giantLayout.size.width * 0.5f))
                rotate(-90f, pivot = Offset(size.width - 28.dp.toPx(), size.height * 0.5f)) {
                    drawText(
                        giantLayout,
                        topLeft = Offset(
                            size.width - 28.dp.toPx() - giantLayout.size.width * 0.5f + driftY,
                            size.height * 0.5f - giantLayout.size.height * 0.5f,
                        ),
                    )
                }
            }
        }

        // Centered 3D Flippable Profile ID Card that glides down & flips as you pull!
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (expand > 0.35f) Arrangement.Center else Arrangement.Top,
        ) {
            if (expand <= 0.35f) {
                Spacer(Modifier.height(22.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val liveSwayY = sin(swayTime * 0.9f) * 2.5f * (1f - flipAnim.value * 0.5f)
                        val liveSwayX = cos(swayTime * 0.7f) * 1.8f * (1f - flipAnim.value * 0.5f) - (if (!isExpanded) expand * 12f else 0f)
                        rotationY = flipAngle + liveSwayY
                        rotationX = liveSwayX
                        cameraDistance = 14f * density
                    },
            ) {
                if (flipAngle <= 90f) {
                    MochyIdCardFront(
                        username = username.ifBlank { "Listener" },
                        cardNumber = cardNumber,
                        joinedText = joinedText,
                        leaderboardRank = myLeaderboardRank,
                        onPullOrTap = { expandToScratch() },
                    )
                } else {
                    Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                        MochyIdCardBack(
                            payload = payload,
                            caption = caption,
                            scratch = if (scanTriggered && scratch.dissolve.value >= 0.99f) null else scratch,
                            nowSeconds = { swayTime },
                            scan = { scanAnim.value },
                            verdict = { verdict },
                            onScratchProgress = { p ->
                                if (p >= 0.45f) triggerScanAndOpenWrap()
                            },
                        )
                    }
                }
            }

            // Collapsed pull-down hint chevron (exact Mochy ProfileScreen chevron + subtle bounce)
            if (expand < 0.4f) {
                Spacer(Modifier.height(10.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { expandToScratch() }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .graphicsLayer {
                            alpha = (1f - expand * 3f).coerceIn(0f, 1f)
                            translationY = ((sin(swayTime * 2.6f) + 1f) * 2.5f)
                        },
                ) {
                    Text(
                        text = "PULL DOWN FOR $year WRAP",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        color = Color.White.copy(alpha = 0.52f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Pull down to reveal scratch card",
                        tint = Color.White.copy(alpha = 0.52f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                // Expanded scratch instructions + swipe up to close
                Spacer(Modifier.height(24.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = ((expand - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    },
                ) {
                    Text(
                        text = if (scanTriggered) "Verified · Opening $year Wrap…" else "Scratch!",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (scanTriggered) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable { scratchKey++ }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text("Scratch again", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable { collapseBack() }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text("Swipe up to close", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.72f))
                        }
                    }
                }
            }
        }

        // Curved black Settings sheet lip overlapping bottom of dot-grid header (exact Mochy ProfileScreen transition)
        if (expand < 0.85f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(24.dp)
                    .graphicsLayer { alpha = (1f - expand * 1.4f).coerceIn(0f, 1f) }
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color.Black),
            )
        }
    }
}

@Composable
private fun MochyIdCardFront(
    username: String,
    cardNumber: String,
    joinedText: String,
    leaderboardRank: Int?,
    onPullOrTap: () -> Unit,
) {
    val initial = username.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(IdCardAspect)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF171717))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPullOrTap,
            ),
    ) {
        val unit = maxWidth / 332f
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = unit * 20f, top = unit * 15f, end = unit * 10f, bottom = unit * 14f),
            ) {
                val rankAnim = remember { Animatable(0f) }
                LaunchedEffect(leaderboardRank) {
                    rankAnim.snapTo(0f)
                    rankAnim.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 360f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Beryl",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (unit.value * 9.5f).sp,
                        letterSpacing = 1.6.sp,
                        color = Color(0xFF8A8A8A),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(unit * 76f)
                            .clip(CircleShape)
                            .background(Color(0xFFD0D0D0)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            color = Color(0xFF171717),
                            fontSize = (unit.value * 29f).sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(unit * 15f))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = username,
                            color = Color(0xFFEAEAEA),
                            fontSize = (unit.value * 25f).sp,
                            lineHeight = (unit.value * 27f).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(unit * 2f))
                        Text(
                            text = joinedText,
                            color = Color(0xFF8A8A8A),
                            fontSize = (unit.value * 11f).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = cardNumber,
                    fontFamily = FontFamily.Monospace,
                    fontSize = (unit.value * 10.5f).sp,
                    color = Color(0xFF8A8A8A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.End),
                )
            }

            MochyVerticalStubStrip(
                label = "Beryl",
                modifier = Modifier
                    .width(unit * 42f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun MochyIdCardBack(
    payload: String,
    caption: String,
    scratch: MochyScratchState?,
    nowSeconds: () -> Float,
    scan: () -> Float,
    verdict: () -> MochyScanVerdict?,
    onScratchProgress: (Float) -> Unit,
) {
    val modules = remember(payload) { MochyCode128.encode(payload) }
    val measurer = rememberTextMeasurer()
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(IdCardAspect)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF22232A))
            .border(1.2.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(24.dp)),
    ) {
        val unit = maxWidth / 332f
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val captionStyle = remember(unit) {
                    TextStyle(
                        color = Color(0xFFD9D9D9),
                        fontFamily = FontFamily.Monospace,
                        fontSize = (unit.value * 8.6f).sp,
                    )
                }
                val stampStyle = remember(unit) {
                    TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (unit.value * 22f).sp,
                        letterSpacing = (unit.value * 3f).sp,
                    )
                }
                val captionLayout = remember(caption, captionStyle, measurer) {
                    measurer.measure(caption, captionStyle, softWrap = false, maxLines = 1)
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val u = size.width / 292f
                    val bars = Rect(26f * u, 44f * u, size.width - 26f * u, 118f * u)
                    val s = scan()
                    val v = verdict()
                    drawMochyBarcode(modules, bars, Color(0xFFD9D9D9))
                    drawText(
                        captionLayout,
                        topLeft = Offset((size.width - captionLayout.size.width) / 2f, bars.bottom + 8f * u),
                    )
                    if (s > 0f) drawMochyScanner(modules, bars, s, v, u)
                    if (v != null && s >= 0.86f) {
                        val p = easeOutBack(((s - 0.86f) / 0.14f).coerceIn(0f, 1f))
                        val label = if (v == MochyScanVerdict.Valid) "VERIFIED" else "INVALID"
                        val color = if (v == MochyScanVerdict.Valid) ScanGreen else ScanRed
                        val layout = measurer.measure(label, stampStyle.copy(color = color), softWrap = false, maxLines = 1)
                        val center = bars.center
                        drawContext.canvas.save()
                        drawContext.transform.rotate(-8f, center)
                        drawContext.transform.scale(1.6f - 0.6f * p, 1.6f - 0.6f * p, center)
                        val box = Rect(
                            center.x - layout.size.width / 2f - 10f * u,
                            center.y - layout.size.height / 2f - 4f * u,
                            center.x + layout.size.width / 2f + 10f * u,
                            center.y + layout.size.height / 2f + 4f * u,
                        )
                        drawRoundRect(
                            Color(0xFF151515),
                            box.topLeft,
                            box.size,
                            CornerRadius(8f * u),
                            alpha = 0.92f * p.coerceIn(0f, 1f),
                        )
                        drawRoundRect(
                            color,
                            box.topLeft,
                            box.size,
                            CornerRadius(8f * u),
                            style = Stroke(2f * u),
                            alpha = p.coerceIn(0f, 1f),
                        )
                        drawText(
                            layout,
                            topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f),
                            alpha = p.coerceIn(0f, 1f),
                        )
                        drawContext.canvas.restore()
                    }
                }

                if (scratch != null) {
                    MochyScratchCoating(
                        state = scratch,
                        nowSeconds = nowSeconds,
                        onProgress = onScratchProgress,
                        onTick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                    )
                }
            }

            MochyVerticalStubStrip(
                label = "Beryl",
                modifier = Modifier
                    .width(unit * 42f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun MochyVerticalStubStrip(
    label: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val style = remember {
        TextStyle(
            color = Color(0xFF6B6B6B),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 3.sp,
        )
    }
    val textLayout = remember(label, measurer) {
        measurer.measure("$label   $label", style, softWrap = false, maxLines = 1)
    }
    Canvas(modifier = modifier.background(Color(0xFF222222))) {
        rotate(90f, pivot = Offset(size.width / 2f, size.height / 2f)) {
            drawText(
                textLayout,
                topLeft = Offset(
                    (size.width - textLayout.size.width) / 2f,
                    (size.height - textLayout.size.height) / 2f,
                ),
            )
        }
        val dotR = 3.2.dp.toPx()
        var y = 10.dp.toPx()
        while (y < size.height - 6.dp.toPx()) {
            drawCircle(Color(0xFF0A0A0C), radius = dotR, center = Offset(0f, y))
            y += 14.dp.toPx()
        }
    }
}

@Composable
private fun MochyScratchCoating(
    state: MochyScratchState,
    nowSeconds: () -> Float,
    onProgress: (Float) -> Unit,
    onTick: () -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val microStyle = remember {
        TextStyle(
            color = Color(0xFF8E9096),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 2.sp,
        )
    }
    val micro = remember(measurer, microStyle) {
        measurer.measure("SCRATCH · WRAP · ", microStyle, softWrap = false, maxLines = 1)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                val d = state.dissolve.value
                alpha = 1f - d
                scaleX = 1f + d * 0.06f
                scaleY = 1f + d * 0.06f
            }
            .pointerInput(state) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val strip = mochyStripRect(size.width.toFloat(), size.height.toFloat())
                    val brush = 28.dp.toPx()
                    val local = { p: Offset -> Offset(p.x - strip.left, p.y - strip.top) }
                    state.begin(local(down.position), strip.size, brush, nowSeconds())
                    down.consume()
                    var travelled = 0f
                    var previous = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        state.moveTo(local(change.position), strip.size, brush, nowSeconds())
                        travelled += (change.position - previous).getDistance()
                        previous = change.position
                        if (travelled > 22.dp.toPx()) {
                            travelled = 0f
                            onTick()
                        }
                        onProgress(state.revealed)
                    }
                    state.end()
                    onProgress(state.revealed)
                }
            }
            .drawWithCache {
                val strip = mochyStripRect(size.width, size.height)
                val r = CornerRadius(12f * size.width / 292f)
                val clearStroke = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val baseBrush = Brush.linearGradient(
                    0f to Color(0xFFB9BBC1),
                    0.35f to Color(0xFFE6E7EB),
                    0.55f to Color(0xFFA6A8AF),
                    0.8f to Color(0xFFD5D7DC),
                    1f to Color(0xFF9A9CA3),
                    start = Offset.Zero,
                    end = Offset(strip.width, strip.height),
                )
                val shimmerBrush = Brush.linearGradient(
                    0f to Color.Transparent,
                    0.5f to Color.White.copy(alpha = 0.5f),
                    1f to Color.Transparent,
                    start = Offset(-strip.width * 0.25f, 0f),
                    end = Offset(strip.width * 0.1f, strip.height),
                )
                onDrawBehind {
                    state.version
                    val now = nowSeconds()
                    translate(strip.left, strip.top) {
                        drawRoundRect(baseBrush, size = strip.size, cornerRadius = r)
                        val sweep = ((now * 0.45f) % 1.6f - 0.3f) * strip.width
                        clipRect(0f, 0f, strip.width, strip.height) {
                            translate(left = sweep) {
                                drawRect(
                                    shimmerBrush,
                                    topLeft = Offset(-strip.width * 0.3f, 0f),
                                    size = Size(strip.width * 0.6f, strip.height),
                                    blendMode = BlendMode.Screen,
                                )
                            }
                            var y = strip.height * 0.18f
                            var row = 0
                            while (y < strip.height) {
                                var x = -((row * 37f) % micro.size.width)
                                while (x < strip.width) {
                                    drawText(micro, topLeft = Offset(x, y - micro.size.height / 2f), alpha = 0.55f)
                                    x += micro.size.width
                                }
                                y += strip.height * 0.32f
                                row++
                            }
                        }
                        drawPath(
                            path = state.path,
                            color = Color.Black,
                            style = clearStroke,
                            blendMode = BlendMode.Clear,
                        )
                        val iter = state.flakes.iterator()
                        while (iter.hasNext()) {
                            val f = iter.next()
                            val age = now - f[4]
                            if (age > 0.7f || age < 0f) {
                                iter.remove()
                                continue
                            }
                            val x = f[0] + f[2] * age
                            val y = f[1] + f[3] * age + 0.5f * 1400f * age * age
                            drawRect(
                                Color(0xFFC9CBD0),
                                topLeft = Offset(x, y),
                                size = Size(f[5], f[5] * 0.7f),
                                alpha = (1f - age / 0.7f).coerceIn(0f, 1f),
                            )
                        }
                    }
                }
            },
    )
}

private fun mochyStripRect(w: Float, h: Float): Rect {
    val u = w / 292f
    return Rect(18f * u, 34f * u, w - 18f * u, min(h - 14f * u, 144f * u))
}

private fun DrawScope.drawMochyBarcode(modules: BooleanArray, area: Rect, color: Color) {
    if (modules.isEmpty()) return
    val m = area.width / modules.size
    var i = 0
    while (i < modules.size) {
        if (!modules[i]) {
            i++
            continue
        }
        var j = i
        while (j < modules.size && modules[j]) j++
        drawRect(color, topLeft = Offset(area.left + i * m, area.top), size = Size((j - i) * m, area.height))
        i = j
    }
}

private fun DrawScope.drawMochyScanner(modules: BooleanArray, bars: Rect, s: Float, verdict: MochyScanVerdict?, u: Float) {
    val tint = if (verdict == MochyScanVerdict.Invalid && s > 0.74f) ScanRed else ScanGreen
    val frame = Rect(bars.left - 10f * u, bars.top - 10f * u, bars.right + 10f * u, bars.bottom + 22f * u)

    val bp = easeOutCubic((s / 0.15f).coerceIn(0f, 1f))
    val grow = (1f - bp) * 14f * u
    val arm = 16f * u
    val stroke = 3f * u
    val corners = listOf(
        Offset(frame.left - grow, frame.top - grow) to Offset(1f, 1f),
        Offset(frame.right + grow, frame.top - grow) to Offset(-1f, 1f),
        Offset(frame.left - grow, frame.bottom + grow) to Offset(1f, -1f),
        Offset(frame.right + grow, frame.bottom + grow) to Offset(-1f, -1f),
    )
    corners.forEach { (c, d) ->
        drawLine(tint, c, Offset(c.x + arm * d.x, c.y), strokeWidth = stroke, cap = StrokeCap.Round, alpha = bp)
        drawLine(tint, c, Offset(c.x, c.y + arm * d.y), strokeWidth = stroke, cap = StrokeCap.Round, alpha = bp)
    }

    if (s in 0.15f..0.76f) {
        val t = (s - 0.15f) / 0.61f
        val pass = if (t < 0.5f) easeInOutCubic(t * 2f) else 1f - easeInOutCubic((t - 0.5f) * 2f)
        val y = lerpF(frame.top, frame.bottom, pass)
        val lit = if (t < 0.5f) Rect(bars.left, bars.top, bars.right, min(bars.bottom, y)) else bars
        clipRect(lit.left, lit.top, lit.right, max(lit.top, lit.bottom)) { drawMochyBarcode(modules, bars, tint) }
        val trail = 26f * u * if (t < 0.5f) -1f else 1f
        drawRect(
            Brush.verticalGradient(listOf(tint.copy(alpha = 0f), tint.copy(alpha = 0.35f)), startY = y + trail, endY = y),
            topLeft = Offset(frame.left, min(y, y + trail)),
            size = Size(frame.width, abs(trail)),
        )
        drawLine(tint, Offset(frame.left - 6f * u, y), Offset(frame.right + 6f * u, y), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(frame.left, y), Offset(frame.right, y), strokeWidth = 0.8f * u, alpha = 0.8f)
    } else if (s > 0.76f) {
        val f = ((s - 0.76f) / 0.1f).coerceIn(0f, 1f)
        drawMochyBarcode(modules, bars, tint.copy(alpha = if (verdict == null) 1f - f * 0.5f else 1f))
        drawRect(tint, frame.topLeft, frame.size, alpha = 0.22f * (1f - f))
    }
}

private object MochyCode128 {
    fun encode(text: String): BooleanArray {
        val values = ArrayList<Int>(text.length + 3)
        values += StartB
        var checksum = StartB
        text.filter { it.code in 32..126 }.forEachIndexed { i, ch ->
            val v = ch.code - 32
            values += v
            checksum += (i + 1) * v
        }
        values += checksum % 103
        val bits = ArrayList<Boolean>(values.size * 11 + 13)
        values.forEach { v ->
            val pattern = Patterns[v]
            for (b in 10 downTo 0) bits += (pattern shr b) and 1 == 1
        }
        for (b in 12 downTo 0) bits += (Stop shr b) and 1 == 1
        return bits.toBooleanArray()
    }

    private const val StartB = 104
    private const val Stop = 0b1100011101011

    private val Patterns = intArrayOf(
        0b11011001100, 0b11001101100, 0b11001100110, 0b10010011000, 0b10010001100, 0b10001001100, 0b10011001000, 0b10011000100,
        0b10001100100, 0b11001001000, 0b11001000100, 0b11000100100, 0b10110011100, 0b10011011100, 0b10011001110, 0b10111001100,
        0b10011101100, 0b10011100110, 0b11001110010, 0b11001011100, 0b11001001110, 0b11011100100, 0b11001110100, 0b11101101110,
        0b11101001100, 0b11100101100, 0b11100100110, 0b11101100100, 0b11100110100, 0b11100110010, 0b11011011000, 0b11011000110,
        0b11000110110, 0b10100011000, 0b10001011000, 0b10001000110, 0b10110001000, 0b10001101000, 0b10001100010, 0b11010001000,
        0b11000101000, 0b11000100010, 0b10110111000, 0b10110001110, 0b10001101110, 0b10111011000, 0b10111000110, 0b10001110110,
        0b11101110110, 0b11010001110, 0b11000101110, 0b11011101000, 0b11011100010, 0b11011101110, 0b11101011000, 0b11101000110,
        0b11100010110, 0b11101101000, 0b11101100010, 0b11100011010, 0b11101111010, 0b11001000010, 0b11110001010, 0b10100110000,
        0b10100001100, 0b10010110000, 0b10010000110, 0b10000101100, 0b10000100110, 0b10110010000, 0b10110000100, 0b10011010000,
        0b10011000010, 0b10000110100, 0b10000110010, 0b11000010010, 0b11001010000, 0b11110111010, 0b11000010100, 0b10001111010,
        0b10100111100, 0b10010111100, 0b10010011110, 0b10111100100, 0b10011110100, 0b10011110010, 0b11110100100, 0b11110010100,
        0b11110010010, 0b11011011110, 0b11011110110, 0b11110110110, 0b10101111000, 0b10100011110, 0b10001011110, 0b10111101000,
        0b10111100010, 0b11110101000, 0b11110100010, 0b10111011110, 0b10111101110, 0b11101011110, 0b11110101110, 0b11010000100,
        0b11010010000, 0b11010011100,
    )
}


@Composable
private fun StudiosScratchLeaderboardPodium(
    top3: List<LeaderboardEntry>,
    revealProgress: Float,
    modifier: Modifier = Modifier,
) {
    val first = top3.getOrNull(0)
    val second = top3.getOrNull(1)
    val third = top3.getOrNull(2)

    Column(
        modifier = modifier.graphicsLayer {
            alpha = revealProgress
            translationY = -(1f - revealProgress) * 26.dp.toPx()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "TIME LEADERBOARD",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = Color.White.copy(alpha = 0.56f),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
        ) {
            PodiumSlot(
                entry = second,
                rankNum = 2,
                pillarHeight = 52.dp,
                accentColor = Color(0xFFC0C4CE),
                reveal = ((revealProgress - 0.12f) / 0.88f).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
            )
            PodiumSlot(
                entry = first,
                rankNum = 1,
                pillarHeight = 76.dp,
                accentColor = Color(0xFFFFFFFF),
                reveal = revealProgress,
                isWinner = true,
                modifier = Modifier.weight(1.12f),
            )
            PodiumSlot(
                entry = third,
                rankNum = 3,
                pillarHeight = 40.dp,
                accentColor = Color(0xFF8E909A),
                reveal = ((revealProgress - 0.22f) / 0.78f).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PodiumSlot(
    entry: LeaderboardEntry?,
    rankNum: Int,
    pillarHeight: androidx.compose.ui.unit.Dp,
    accentColor: Color,
    reveal: Float,
    isWinner: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val avatarSize = if (isWinner) 52.dp else 40.dp
    val displayName = entry?.name?.takeIf { it.isNotBlank() } ?: "—"
    val timeLabel = entry?.let { TimeLeaderboardSync.formatDurationShort(it.totalSeconds) } ?: "0m"
    val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"

    Column(
        modifier = modifier.graphicsLayer {
            alpha = reveal
            translationY = (1f - reveal) * 28.dp.toPx()
            val s = 0.88f + 0.12f * reveal
            scaleX = s
            scaleY = s
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(Color(0xFF222228))
                .border(
                    width = if (isWinner) 1.6.dp else 1.dp,
                    color = accentColor.copy(alpha = if (isWinner) 0.85f else 0.35f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!entry?.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = entry?.avatarUrl,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = initial,
                    color = accentColor,
                    fontSize = if (isWinner) 18.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = displayName,
            color = Color.White.copy(alpha = if (isWinner) 0.95f else 0.78f),
            fontSize = if (isWinner) 12.sp else 11.sp,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = timeLabel,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.50f),
            fontSize = 10.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pillarHeight)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(if (isWinner) 0xFF2B2B32 else 0xFF1C1C22),
                            Color(0xFF111115),
                        ),
                    ),
                )
                .border(
                    width = 0.8.dp,
                    color = accentColor.copy(alpha = if (isWinner) 0.32f else 0.14f),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "#$rankNum",
                fontFamily = FontFamily.Monospace,
                fontSize = if (isWinner) 19.sp else 15.sp,
                fontWeight = FontWeight.Black,
                color = accentColor.copy(alpha = if (isWinner) 0.92f else 0.55f),
            )
        }
    }
}
