package com.music.bitchord.floating

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.music.bitchord.MainActivity
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Authentic Jetpack Compose Floating Lyrics Pill ported directly from FloatingPill.kt & PillWindow.kt:
 * - Circular 62dp album cover with progress ring + pointed speech-bubble lyrics pill (`PathOperation.Union`).
 * - Mirrors cleanly for left or right screen-edge docking (`fromCoverSide`).
 * - Exact springs & eases: AppearSpring (90ms stagger), LiftScale (1.08x) + TuckSpring while dragging,
 *   PopSpring on edge landing, and OpenEase (640ms) / CloseEase (460ms) for tap-to-expand playback controls
 *   with 4.5s auto-collapse.
 */
internal class MochyFloatingPillOverlay(
    private val context: Context,
    private val onPlayPause: () -> Unit,
    private val onNext: () -> Unit,
    private val onPrevious: () -> Unit,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val owner = OverlayLifecycleOwner()
    private var rootFrame: FrameLayout? = null
    private var params: WindowManager.LayoutParams? = null

    private val draggingState = mutableStateOf(false)
    private val dockEndState = mutableStateOf(false)
    private val expandedState = mutableStateOf(false)
    private val touchTickState = mutableIntStateOf(0)

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

        fun start() {
            savedStateController.performAttach()
            savedStateController.performRestore(Bundle())
            registry.currentState = Lifecycle.State.CREATED
            registry.currentState = Lifecycle.State.STARTED
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (rootFrame != null) return
        owner.start()
        val dm = context.resources.displayMetrics
        val dp = dm.density
        val winW = ((dm.widthPixels / dp).coerceAtMost(360f) * dp).roundToInt()

        val lp = WindowManager.LayoutParams(
            winW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (8f * dp).roundToInt()
            y = SpotifyModState.floatingLyricsPosY.value.coerceIn((48f * dp).roundToInt(), (dm.heightPixels * 0.75f).roundToInt())
        }

        val frame = object : FrameLayout(context) {
            private var downRawX = 0f
            private var downRawY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false
            private val slop = (10f * dp)

            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = ev.rawX
                        downRawY = ev.rawY
                        startX = lp.x
                        startY = lp.y
                        moved = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (abs(ev.rawX - downRawX) > slop || abs(ev.rawY - downRawY) > slop) {
                            moved = true
                            draggingState.value = true
                            return true
                        }
                    }
                }
                return false
            }

            override fun onTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (ev.rawX - downRawX).roundToInt()
                        val dy = (ev.rawY - downRawY).roundToInt()
                        lp.x = (startX + dx).coerceIn(-(20f * dp).roundToInt(), (dm.widthPixels - (60f * dp)).roundToInt())
                        lp.y = (startY + dy).coerceIn((28f * dp).roundToInt(), (dm.heightPixels - (110f * dp)).roundToInt())
                        runCatching { wm.updateViewLayout(this, lp) }
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (moved) {
                            // Snap cleanly to left or right edge and flip tail direction!
                            val snapRight = ev.rawX > dm.widthPixels * 0.55f
                            dockEndState.value = snapRight
                            lp.x = if (snapRight) (dm.widthPixels - winW - (6f * dp).roundToInt()).coerceAtLeast(0) else (6f * dp).roundToInt()
                            SpotifyModState.floatingLyricsPosX.value = lp.x
                            SpotifyModState.floatingLyricsPosY.value = lp.y
                            runCatching { wm.updateViewLayout(this, lp) }
                            draggingState.value = false
                        }
                        moved = false
                        return true
                    }
                }
                return super.onTouchEvent(ev)
            }
        }

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                MochyFloatingPillContent(
                    dragging = draggingState.value,
                    dockEnd = dockEndState.value,
                    expanded = expandedState.value,
                    touchTick = touchTickState.intValue,
                    onToggleExpanded = {
                        expandedState.value = !expandedState.value
                        touchTickState.intValue++
                    },
                    onCollapse = { expandedState.value = false },
                    onOpenApp = {
                        val intent = Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    onPlayPause = {
                        touchTickState.intValue++
                        onPlayPause()
                    },
                    onPrevious = {
                        touchTickState.intValue++
                        onPrevious()
                    },
                    onNext = {
                        touchTickState.intValue++
                        onNext()
                    },
                )
            }
        }
        frame.setViewTreeLifecycleOwner(owner)
        frame.setViewTreeSavedStateRegistryOwner(owner)
        frame.addView(composeView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        rootFrame = frame
        params = lp
        runCatching { wm.addView(frame, lp) }
    }

    fun hide() {
        val view = rootFrame ?: return
        runCatching { wm.removeView(view) }
        owner.destroy()
        rootFrame = null
        params = null
        draggingState.value = false
        expandedState.value = false
    }
}

// ============================================================================================
// AUTHENTIC MOCHY FLOATING PILL COMPOSABLE (FloatingPill.kt)
// ============================================================================================

private val CoverSize = 60.dp
private val BubbleHeight = 56.dp
private val BubbleCorner = 18.dp
private val TailWidth = 8.dp
private val TailHeight = 13.dp
private val PillGap = 10.dp
private val EdgeMargin = 10.dp
private const val TailAt = 0.62f
private const val LiftScale = 1.08f
private val TuckSlide = 18.dp
private const val TuckShrink = 0.72f
private const val AutoCollapseMs = 4_500L

private val OpenEase = tween<Float>(durationMillis = 520, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))
private val CloseEase = tween<Float>(durationMillis = 380, easing = CubicBezierEasing(0.33f, 0.9f, 0.3f, 1f))
private val TuckSpring = spring<Float>(dampingRatio = 1f, stiffness = 900f)
private val PopSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 420f)
private val AppearSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 380f)

@Composable
private fun MochyFloatingPillContent(
    dragging: Boolean,
    dockEnd: Boolean,
    expanded: Boolean,
    touchTick: Int,
    onToggleExpanded: () -> Unit,
    onCollapse: () -> Unit,
    onOpenApp: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val line by SpotifyModState.floatingCurrentLine.collectAsState()
    val title by SpotifyModState.floatingSongTitle.collectAsState()
    val artist by SpotifyModState.floatingSongArtist.collectAsState()
    val artworkUrl by SpotifyModState.floatingArtworkUrl.collectAsState()
    val isPlaying by SpotifyModState.floatingIsPlaying.collectAsState()
    val durationMs by SpotifyModState.floatingDurationMs.collectAsState()
    val opacity by SpotifyModState.floatingLyricsOpacity.collectAsState()

    var livePosMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying, expanded) {
        while (true) {
            livePosMs = SpotifyModState.livePositionReader?.invoke() ?: livePosMs
            delay(if (isPlaying) 350L else 900L)
        }
    }

    // Auto-collapse controls after 4.5s without touch (exact Mochy AutoCollapseMs)
    LaunchedEffect(expanded, touchTick) {
        if (!expanded) return@LaunchedEffect
        delay(AutoCollapseMs)
        onCollapse()
    }

    // Staggered Mochy entrance (cover first, bubble 90ms later)
    val coverAppear = remember { Animatable(0f) }
    val bubbleAppear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { coverAppear.animateTo(1f, AppearSpring) }
        delay(90L)
        bubbleAppear.animateTo(1f, AppearSpring)
    }

    val tuckAnim = remember { Animatable(0f) }
    LaunchedEffect(dragging) {
        tuckAnim.animateTo(if (dragging) 1f else 0f, if (dragging) TuckSpring else PopSpring)
    }

    val openAnim = remember { Animatable(0f) }
    LaunchedEffect(expanded, dragging) {
        val target = if (expanded && !dragging) 1f else 0f
        openAnim.animateTo(target, if (target > 0.5f) OpenEase else CloseEase)
    }

    val liftAnim = remember { Animatable(0f) }
    LaunchedEffect(dragging) {
        liftAnim.animateTo(if (dragging) 1f else 0f, spring(dampingRatio = 0.78f, stiffness = 500f))
    }

    val ctx = LocalContext.current
    val coverPx = with(LocalDensity.current) { CoverSize.roundToPx() }
    val artRequest = remember(artworkUrl, coverPx) {
        ImageRequest.Builder(ctx).data(artworkUrl).size(coverPx, coverPx).build()
    }
    val bubbleBg = Color(0xFF16161B).copy(alpha = opacity.coerceIn(0.72f, 0.96f))
    val primaryText = line.ifBlank { title.ifBlank { "STUDIOS" } }
    val secondaryText = if (line.isNotBlank()) "$title • $artist".trim(' ', '•') else artist

    val progressFrac = if (durationMs > 0L) (livePosMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = EdgeMargin, vertical = 8.dp),
        horizontalAlignment = if (dockEnd) Alignment.End else Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PillGap),
        ) {
            val coverNode = @Composable {
                Box(
                    modifier = Modifier
                        .size(CoverSize)
                        .graphicsLayer {
                            val s = (0.4f + 0.6f * coverAppear.value) * (1f + (LiftScale - 1f) * liftAnim.value)
                            scaleX = s
                            scaleY = s
                            alpha = (coverAppear.value * 2f).coerceIn(0f, 1f)
                        }
                        .drawBehind {
                            // Subtle progress ring around circular cover (Mochy ProgressRing)
                            val strokeW = 2.6.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.16f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW),
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * progressFrac,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2A2A32))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { onToggleExpanded() },
                                onLongPress = { onOpenApp() },
                            )
                        },
                ) {
                    AsyncImage(
                        model = artRequest,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            val bubbleNode = @Composable {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer {
                            val k = tuckAnim.value.coerceAtLeast(1f - bubbleAppear.value)
                            val s = (1f - TuckShrink * k).coerceAtLeast(0.15f)
                            scaleX = s
                            scaleY = s
                            alpha = (1f - k * 1.5f).coerceIn(0f, 1f)
                            translationX = (if (dockEnd) 1f else -1f) * TuckSlide.toPx() * k
                            transformOrigin = TransformOrigin(if (dockEnd) 1f else 0f, TailAt)
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        }
                        .drawWithCache {
                            val outline = mochyBubblePath(
                                size = size,
                                corner = BubbleCorner.toPx(),
                                tailWidth = TailWidth.toPx(),
                                tailHeight = TailHeight.toPx(),
                                tailY = size.height * TailAt,
                                end = dockEnd,
                            )
                            onDrawBehind {
                                drawPath(outline, bubbleBg)
                                drawPath(outline, Color.White.copy(alpha = 0.14f), style = Stroke(width = 0.9.dp.toPx()))
                            }
                        }
                        .clickable { onToggleExpanded() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AnimatedContent(
                            targetState = primaryText,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                            label = "floatingPillLyricLine",
                        ) { text ->
                            Text(
                                text = text,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (secondaryText.isNotBlank()) {
                            Text(
                                text = secondaryText,
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (!dockEnd) {
                coverNode()
                bubbleNode()
            } else {
                bubbleNode()
                coverNode()
            }
        }

        // Expanded playback controls bar (Mochy OpenEase / CloseEase)
        if (openAnim.value > 0.02f) {
            Row(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .graphicsLayer {
                        val o = openAnim.value
                        alpha = o
                        scaleY = 0.7f + 0.3f * o
                        translationY = -(1f - o) * 12.dp.toPx()
                        transformOrigin = TransformOrigin(if (dockEnd) 1f else 0f, 0f)
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xEE141418))
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp).clickable(onClick = onPrevious),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp).clickable(onClick = onNext),
                )
                // Mini live progress bar
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .drawBehind {
                            drawRoundRect(
                                color = Color.White,
                                size = Size(size.width * progressFrac, size.height),
                                cornerRadius = CornerRadius(size.height, size.height),
                            )
                        },
                )
            }
        }
    }
}

/** Exact Mochy `bubblePath` with `PathOperation.Union` rounded speech-bubble tail pointing toward cover. */
private fun mochyBubblePath(
    size: Size,
    corner: Float,
    tailWidth: Float,
    tailHeight: Float,
    tailY: Float,
    end: Boolean,
): Path {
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
