package com.music.bitchord.floating

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean-room Service-hosted Floating Lyrics Controller owned by [com.music.bitchord.playback.PlaybackService].
 *
 * Visibility gate (ALL must be true):
 * 1. Feature toggle enabled (`SpotifyModState.floatingLyricsEnabled`)
 * 2. Overlay permission granted (`Settings.canDrawOverlays`)
 * 3. App is in background (`SpotifyModState.isAppInBackground`)
 * 4. Active track exists (`SpotifyModState.floatingSongTitle.isNotBlank()`)
 * 5. Screen is ON (`ACTION_SCREEN_ON/OFF` + `PowerManager.isInteractive`)
 * 6. Not dismissed for current background session (`floatingLyricsDismissed == false`; reset on app open)
 *
 * Zero periodic work runs when hidden. Safely tears down all receivers, coroutines, and
 * WindowManager overlays on `onTaskRemoved` / `onDestroy` or if permission is revoked.
 */
object FloatingLyricsServiceController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var serviceContext: Context? = null
    private var scope: CoroutineScope? = null
    private var observerJob: Job? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var configCallback: ComponentCallbacks? = null
    private var overlayWindow: FloatingLyricsWindow? = null

    private val screenOnState = kotlinx.coroutines.flow.MutableStateFlow(true)
    @Volatile private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val appCtx = context.applicationContext
        serviceContext = appCtx

        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        screenOnState.value = pm?.isInteractive ?: true

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_ON -> screenOnState.value = true
                    Intent.ACTION_SCREEN_OFF -> screenOnState.value = false
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        runCatching { appCtx.registerReceiver(receiver, filter) }
        screenReceiver = receiver

        val cfgCb = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                mainHandler.post { overlayWindow?.clampToScreen() }
            }
            override fun onLowMemory() = Unit
        }
        runCatching { appCtx.registerComponentCallbacks(cfgCb) }
        configCallback = cfgCb

        val cs = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = cs
        observerJob = cs.launch {
            combine(
                SpotifyModState.floatingLyricsEnabled,
                SpotifyModState.isAppInBackground,
                SpotifyModState.floatingSongTitle,
                screenOnState,
                SpotifyModState.floatingLyricsDismissed,
            ) { enabled, inBg, title, screenOn, dismissed ->
                // Reset session close flag whenever user returns to app foreground
                if (!inBg && dismissed) {
                    SpotifyModState.floatingLyricsDismissed.value = false
                }
                val hasPerm = canDrawOverlays(appCtx)
                if (enabled && !hasPerm) {
                    // Permission revoked at runtime -> turn switch off cleanly without crashing
                    SpotifyModState.floatingLyricsEnabled.value = false
                }
                enabled && hasPerm && inBg && title.isNotBlank() && screenOn && !dismissed
            }.collect { shouldShow ->
                if (shouldShow) showOverlay(appCtx) else hideOverlay()
            }
        }
    }

    fun stop() {
        started = false
        observerJob?.cancel()
        observerJob = null
        scope?.cancel()
        scope = null
        val ctx = serviceContext
        screenReceiver?.let { r -> runCatching { ctx?.unregisterReceiver(r) } }
        screenReceiver = null
        configCallback?.let { cb -> runCatching { ctx?.unregisterComponentCallbacks(cb) } }
        configCallback = null
        mainHandler.post { hideOverlay() }
        serviceContext = null
    }

    fun canDrawOverlays(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    private fun showOverlay(context: Context) {
        if (overlayWindow != null) return
        if (!canDrawOverlays(context)) return
        val win = FloatingLyricsWindow(
            context = context,
            onDismissSession = {
                SpotifyModState.floatingLyricsDismissed.value = true
                hideOverlay()
            },
            onDisableFeature = {
                SpotifyModState.floatingLyricsEnabled.value = false
                SpotifyModPrefs.saveAll()
                hideOverlay()
            },
        )
        if (win.attach()) {
            overlayWindow = win
        }
    }

    private fun hideOverlay() {
        overlayWindow?.detach()
        overlayWindow = null
    }
}

/**
 * Self-contained WindowManager Compose overlay with drag-to-edge docking,
 * bottom "Tutup" / "Matikan" drop targets while dragging, album-colored speech bubble,
 * synced/plain/empty lyrics handling, and tap-to-expand controls.
 */
private class FloatingLyricsWindow(
    private val context: Context,
    private val onDismissSession: () -> Unit,
    private val onDisableFeature: () -> Unit,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val owner = OverlayOwner()
    private var pillFrame: FrameLayout? = null
    private var pillParams: WindowManager.LayoutParams? = null
    private var dropFrame: FrameLayout? = null

    private val draggingState = mutableStateOf(false)
    private val hoverTargetState = mutableIntStateOf(0) // 0=none, 1=Tutup, 2=Matikan
    private val dockRightState = mutableStateOf(SpotifyModState.floatingLyricsDockRight.value)
    private val expandedState = mutableStateOf(false)
    private val touchTickState = mutableIntStateOf(0)

    private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val reg = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = reg
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
        fun create() {
            saved.performAttach()
            saved.performRestore(Bundle())
            reg.currentState = Lifecycle.State.CREATED
            reg.currentState = Lifecycle.State.STARTED
            reg.currentState = Lifecycle.State.RESUMED
        }
        fun destroy() {
            reg.currentState = Lifecycle.State.DESTROYED
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun attach(): Boolean {
        if (pillFrame != null) return true
        val dm = context.resources.displayMetrics
        val dp = dm.density
        val winW = ((dm.widthPixels / dp).coerceAtMost(348f) * dp).roundToInt()

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            winW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (dockRightState.value) (dm.widthPixels - winW - (6f * dp).roundToInt()).coerceAtLeast(0)
            else (6f * dp).roundToInt()
            y = SpotifyModState.floatingLyricsPosY.value.coerceIn(
                (48f * dp).roundToInt(),
                (dm.heightPixels - (140f * dp).roundToInt()).coerceAtLeast((48f * dp).roundToInt()),
            )
        }

        owner.create()

        val frame = object : FrameLayout(context) {
            private var downRawX = 0f
            private var downRawY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false
            private val slop = 10f * dp

            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    if (expandedState.value) expandedState.value = false
                    return false
                }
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
                            expandedState.value = false
                            showDropTargets(overlayType)
                            return true
                        }
                    }
                }
                return false
            }

            override fun onTouchEvent(ev: MotionEvent): Boolean {
                if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    if (expandedState.value) expandedState.value = false
                    return false
                }
                val curDm = context.resources.displayMetrics
                when (ev.actionMasked) {
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (ev.rawX - downRawX).roundToInt()
                        val dy = (ev.rawY - downRawY).roundToInt()
                        lp.x = (startX + dx).coerceIn(0, (curDm.widthPixels - (64f * dp).roundToInt()).coerceAtLeast(0))
                        lp.y = (startY + dy).coerceIn((28f * dp).roundToInt(), (curDm.heightPixels - (96f * dp).roundToInt()).coerceAtLeast(28))
                        runCatching { wm.updateViewLayout(this, lp) }

                        // Detect hover over bottom "Tutup" (left) or "Matikan" (right) drop targets
                        val inBottomZone = ev.rawY > curDm.heightPixels * 0.78f
                        hoverTargetState.intValue = when {
                            !inBottomZone -> 0
                            ev.rawX < curDm.widthPixels * 0.5f -> 1
                            else -> 2
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val target = hoverTargetState.intValue
                        hoverTargetState.intValue = 0
                        hideDropTargets()
                        draggingState.value = false
                        if (moved) {
                            moved = false
                            when (target) {
                                1 -> {
                                    onDismissSession()
                                    return true
                                }
                                2 -> {
                                    onDisableFeature()
                                    return true
                                }
                                else -> {
                                    val snapRight = ev.rawX > curDm.widthPixels * 0.5f
                                    dockRightState.value = snapRight
                                    lp.x = if (snapRight) (curDm.widthPixels - lp.width - (6f * dp).roundToInt()).coerceAtLeast(0)
                                    else (6f * dp).roundToInt()
                                    SpotifyModState.floatingLyricsDockRight.value = snapRight
                                    SpotifyModState.floatingLyricsPosX.value = lp.x
                                    SpotifyModState.floatingLyricsPosY.value = lp.y
                                    SpotifyModPrefs.saveAll()
                                    runCatching { wm.updateViewLayout(this, lp) }
                                }
                            }
                        }
                        return true
                    }
                }
                return super.onTouchEvent(ev)
            }
        }

        val compose = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                FloatingLyricsBubbleUi(
                    dragging = draggingState.value,
                    dockRight = dockRightState.value,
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
                        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    },
                    onPrevious = {
                        touchTickState.intValue++
                        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                    },
                    onNext = {
                        touchTickState.intValue++
                        sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                    },
                )
            }
        }
        frame.setViewTreeLifecycleOwner(owner)
        frame.setViewTreeSavedStateRegistryOwner(owner)
        frame.addView(compose, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        return runCatching {
            wm.addView(frame, lp)
            pillFrame = frame
            pillParams = lp
            true
        }.getOrElse {
            owner.destroy()
            false
        }
    }

    fun clampToScreen() {
        val frame = pillFrame ?: return
        val lp = pillParams ?: return
        val dm = context.resources.displayMetrics
        val dp = dm.density
        val newW = ((dm.widthPixels / dp).coerceAtMost(348f) * dp).roundToInt()
        lp.width = newW
        lp.x = if (dockRightState.value) (dm.widthPixels - newW - (6f * dp).roundToInt()).coerceAtLeast(0)
        else (6f * dp).roundToInt()
        lp.y = lp.y.coerceIn((48f * dp).roundToInt(), (dm.heightPixels - (140f * dp).roundToInt()).coerceAtLeast((48f * dp).roundToInt()))
        runCatching { wm.updateViewLayout(frame, lp) }
    }

    private fun showDropTargets(overlayType: Int) {
        if (dropFrame != null) return
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (36 * context.resources.displayMetrics.density).roundToInt()
        }
        val holder = FrameLayout(context)
        val cv = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                FloatingDropTargetsBar(hoverTarget = hoverTargetState.intValue)
            }
        }
        holder.setViewTreeLifecycleOwner(owner)
        holder.setViewTreeSavedStateRegistryOwner(owner)
        holder.addView(cv)
        runCatching {
            wm.addView(holder, lp)
            dropFrame = holder
        }
    }

    private fun hideDropTargets() {
        dropFrame?.let { runCatching { wm.removeView(it) } }
        dropFrame = null
    }

    fun detach() {
        hideDropTargets()
        pillFrame?.let { runCatching { wm.removeView(it) } }
        pillFrame = null
        pillParams = null
        runCatching { owner.destroy() }
    }

    private fun sendMediaKey(keyCode: Int) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }
}

@Composable
private fun FloatingDropTargetsBar(hoverTarget: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DropTargetPill(
            icon = Icons.Rounded.Close,
            label = "Close",
            highlighted = hoverTarget == 1,
            highlightColor = Color(0xFF3A3A44),
        )
        DropTargetPill(
            icon = Icons.Rounded.PowerSettingsNew,
            label = "Turn Off",
            highlighted = hoverTarget == 2,
            highlightColor = Color(0xFFD93848),
        )
    }
}

@Composable
private fun DropTargetPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    highlightColor: Color,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (highlighted) highlightColor else Color(0xDD141418))
            .border(1.dp, Color.White.copy(alpha = if (highlighted) 0.6f else 0.16f), RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FloatingLyricsBubbleUi(
    dragging: Boolean,
    dockRight: Boolean,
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
    val unsynced by SpotifyModState.activeLyricsUnsynced.collectAsState()
    val title by SpotifyModState.floatingSongTitle.collectAsState()
    val artist by SpotifyModState.floatingSongArtist.collectAsState()
    val artworkUrl by SpotifyModState.floatingArtworkUrl.collectAsState()
    val isPlaying by SpotifyModState.floatingIsPlaying.collectAsState()
    val durationMs by SpotifyModState.floatingDurationMs.collectAsState()

    val palette = rememberArtworkPalette(artworkUrl)
    val bgCol = palette.background
    val bubbleTintTarget = if (bgCol != Color.Unspecified) Color(bgCol.red * 0.55f, bgCol.green * 0.55f, bgCol.blue * 0.55f, 1f) else Color(0xFF1A1A22)
    val bubbleTint by animateColorAsState(bubbleTintTarget.copy(alpha = 0.92f), tween(450), label = "bubbleTint")

    var posMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying, expanded) {
        while (isPlaying || expanded) {
            posMs = SpotifyModState.livePositionReader?.invoke() ?: posMs
            delay(if (isPlaying) 350L else 900L)
        }
    }

    LaunchedEffect(expanded, touchTick) {
        if (!expanded) return@LaunchedEffect
        delay(4_500L)
        onCollapse()
    }

    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 360f))
    }

    val tuck = remember { Animatable(0f) }
    LaunchedEffect(dragging) {
        tuck.animateTo(
            if (dragging) 1f else 0f,
            if (dragging) spring(dampingRatio = 1f, stiffness = 850f) else spring(dampingRatio = 0.60f, stiffness = 400f),
        )
    }

    val controlsOpen = remember { Animatable(0f) }
    LaunchedEffect(expanded, dragging) {
        controlsOpen.animateTo(
            if (expanded && !dragging) 1f else 0f,
            tween(if (expanded) 380 else 260, easing = CubicBezierEasing(0.18f, 1f, 0.3f, 1f)),
        )
    }

    val ctx = LocalContext.current
    val coverPx = with(LocalDensity.current) { 58.dp.roundToPx() }
    val artRequest = remember(artworkUrl, coverPx) {
        ImageRequest.Builder(ctx).data(artworkUrl).size(coverPx, coverPx).build()
    }
    val progressFrac = if (durationMs > 0L) (posMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    // Lyrics rules: empty -> song title; unsynced -> static title/plain text; synced -> live line
    val primaryText = when {
        unsynced -> title.ifBlank { "STUDIOS" }
        line.isNotBlank() -> line
        else -> title.ifBlank { "STUDIOS" }
    }
    val secondaryText = if (!unsynced && line.isNotBlank()) "$title • $artist".trim(' ', '•') else artist

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = if (dockRight) Alignment.End else Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val coverNode = @Composable {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .graphicsLayer {
                            val s = (0.5f + 0.5f * appear.value) * (1f + 0.08f * tuck.value)
                            scaleX = s
                            scaleY = s
                            alpha = appear.value.coerceIn(0f, 1f)
                        }
                        .drawBehind {
                            val sw = 2.5.dp.toPx()
                            drawArc(Color.White.copy(alpha = 0.16f), -90f, 360f, false, style = Stroke(sw))
                            drawArc(Color.White, -90f, 360f * progressFrac, false, style = Stroke(sw, cap = StrokeCap.Round))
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
                    AsyncImage(model = artRequest, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }

            val bubbleNode = @Composable {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer {
                            val k = tuck.value
                            val s = (1f - 0.72f * k).coerceAtLeast(0.15f)
                            scaleX = s
                            scaleY = s
                            alpha = ((1f - k * 1.5f) * appear.value).coerceIn(0f, 1f)
                            translationX = (if (dockRight) 1f else -1f) * 16.dp.toPx() * k
                            transformOrigin = TransformOrigin(if (dockRight) 1f else 0f, 0.6f)
                        }
                        .drawWithCache {
                            val path = createSpeechBubblePath(size, 18.dp.toPx(), 8.dp.toPx(), 12.dp.toPx(), size.height * 0.6f, dockRight)
                            onDrawBehind {
                                drawPath(path, bubbleTint)
                                drawPath(path, Color.White.copy(alpha = 0.15f), style = Stroke(0.9.dp.toPx()))
                            }
                        }
                        .clickable { onToggleExpanded() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AnimatedContent(
                            targetState = primaryText,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "floatLyricLine",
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
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (!dockRight) {
                coverNode()
                bubbleNode()
            } else {
                bubbleNode()
                coverNode()
            }
        }

        if (controlsOpen.value > 0.02f) {
            Row(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .graphicsLayer {
                        val o = controlsOpen.value
                        alpha = o
                        scaleY = 0.75f + 0.25f * o
                        transformOrigin = TransformOrigin(if (dockRight) 1f else 0f, 0f)
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(bubbleTint)
                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = onPrevious))
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White).clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = Color.Black, modifier = Modifier.size(20.dp))
                }
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = onNext))
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .drawBehind {
                            drawRoundRect(Color.White, size = Size(size.width * progressFrac, size.height), cornerRadius = CornerRadius(size.height, size.height))
                        },
                )
            }
        }
    }
}

private fun createSpeechBubblePath(
    size: Size,
    corner: Float,
    tailW: Float,
    tailH: Float,
    tailY: Float,
    tailRight: Boolean,
): Path {
    val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(corner))) }
    val x = { from: Float -> if (tailRight) size.width - from else from }
    val tail = Path().apply {
        moveTo(x(2f), tailY - tailH / 2f)
        quadraticTo(x(-tailW * 0.55f), tailY - tailH * 0.1f, x(-tailW), tailY + tailH * 0.08f)
        quadraticTo(x(-tailW * 0.4f), tailY + tailH * 0.4f, x(2f), tailY + tailH / 2f)
        close()
    }
    return Path().apply { op(body, tail, PathOperation.Union) }
}
