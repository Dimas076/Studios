package com.music.bitchord.floating.mochy

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.music.bitchord.ui.trNow
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private val EdgeGap = 8.dp
private val BarGap = 6.dp
private val EdgeGive = 5.dp
private const val PrivateFlagNoMoveAnimation = 0x00000040
private const val FlingCarrySec = 0.14f
private const val MaxFlingDpPerSec = 1_800f
private val LandSpring = MochyFlightSpring(stiffness = 420f, dampingRatio = 0.74f)
private val RoomSpring = MochyFlightSpring(stiffness = 700f, dampingRatio = 1f)
private val MagnetSpring = MochyFlightSpring(stiffness = 900f, dampingRatio = 0.72f)
private val CatchUpSpring = MochyFlightSpring(stiffness = 1_400f, dampingRatio = 1f)
private val VanishSpring = MochyFlightSpring(stiffness = 1_100f, dampingRatio = 1f)
private const val VanishMs = 220L
private const val VanishGiveUpMs = 900L

internal interface MochyPillWindowListener {
    fun onDocked(end: Boolean)
    fun onDragStarted()
    fun onSettling()
    fun onMoved(x: Int, y: Int)
    fun onDropped(drop: MochyPillDrop)
    fun onTouched()
    fun onTouchedOutside()
}

/**
 * Exact roaming WindowManager overlay ported from Mochy-Music's PillWindow.kt:
 * - While dragged/flying, expands to full screen and translates ComposeView internally (zero WM stutter!).
 * - Snaps cleanly left/right with velocity carry & screen-edge bounce.
 * - Shows Close / Turn off drop targets while dragging.
 */
internal class MochyPillWindow(
    private val context: Context,
    savedX: Int?,
    savedY: Int?,
    private val listener: MochyPillWindowListener,
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val owner = OverlayOwner()
    private val root = DragFrame()
    private val compose = ComposeView(context)
    private val flight = MochyPillFlight { x, y -> moveCover(x, y) }

    val metrics = MochyPillMetrics.forScreen((screenSize().x / density).dp)
    private val margin = px(MochyPillMetrics.Margin)
    private val cover = px(MochyPillMetrics.Cover)
    private val targets = MochyPillDropTargets(context, cover)

    private var coverX = 0f
    private var coverY = 0f
    private var dockEnd = true
    private var frameWidth = px(metrics.width(MochyPillShape.PILL))
    private var frameHeight = px(metrics.height(MochyPillShape.PILL))
    private var open = false
    private var landing = false
    private var arrived = false
    private var turnTo: Boolean? = null
    private var leaving = false
    private var vanishingTo: MochyPillDrop? = null
    private val vanishAnyway = Runnable { finishVanish() }
    private var removed = false
    private var roaming = false

    private val params = WindowManager.LayoutParams(
        frameWidth,
        frameHeight,
        overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
        title = trNow("Floating Lyrics", "Lirik Mengambang")
        noMoveAnimation()
    }

    init {
        val screen = screenSize()
        dockEnd = savedX?.let { it + frameWidth / 2 > screen.x / 2 } ?: true
        coverX = restX(dockEnd)
        coverY = clampY((savedY ?: (screen.y / 6)) + margin.toFloat(), frameHeight)
        place(apply = false)
    }

    fun show(content: @Composable () -> Unit): Boolean {
        listener.onDocked(dockEnd)
        root.setViewTreeLifecycleOwner(owner)
        root.setViewTreeSavedStateRegistryOwner(owner)
        compose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        compose.setContent(content)
        root.addView(targets.view, targets.layoutParams(0))
        root.addView(compose, FrameLayout.LayoutParams(frameWidth, frameHeight, Gravity.TOP or Gravity.START))
        owner.start()
        return runCatching { windowManager.addView(root, params) }
            .onFailure { owner.destroy() }
            .isSuccess
    }

    fun remove() {
        if (removed) return
        removed = true
        leaving = true
        landing = false
        vanishingTo = null
        root.removeCallbacks(vanishAnyway)
        flight.stop()
        targets.hideNow()
        root.release()
        compose.animate().cancel()
        compose.disposeComposition()
        owner.destroy()
        root.visibility = View.INVISIBLE
        val interactive = context.getSystemService(PowerManager::class.java)?.isInteractive != false
        if (interactive) {
            Choreographer.getInstance().postFrameCallback {
                root.post { runCatching { windowManager.removeView(root) } }
            }
        } else {
            runCatching { windowManager.removeView(root) }
        }
    }

    fun clampToScreen() {
        if (removed || roaming) return
        coverX = restX(dockEnd)
        coverY = clampY(coverY, frameHeight)
        place()
    }

    fun reserveFrame(shape: MochyPillShape) {
        open = shape == MochyPillShape.OPEN
        resize(maxOf(frameWidth, px(metrics.width(shape))), maxOf(frameHeight, px(metrics.height(shape))))
        if (!root.dragging && !flight.running && !leaving) makeRoom()
    }

    fun fitFrame(shape: MochyPillShape) {
        open = shape == MochyPillShape.OPEN
        resize(px(metrics.width(shape)), px(metrics.height(shape)))
        if (shape == MochyPillShape.COVER) {
            turnIfReady()
            popWhenReady()
        }
    }

    private fun resize(width: Int, height: Int) {
        if (width == frameWidth && height == frameHeight) return
        frameWidth = width
        frameHeight = height
        place()
    }

    private fun moveCover(x: Float, y: Float) {
        coverX = x
        coverY = y
        place()
    }

    private fun place(apply: Boolean = true) {
        val left = if (dockEnd) coverX + cover + margin - frameWidth else coverX - margin
        val top = coverY - margin
        val lp = compose.layoutParams
        if (lp != null && (lp.width != frameWidth || lp.height != frameHeight)) {
            lp.width = frameWidth
            lp.height = frameHeight
            compose.layoutParams = lp
        }
        if (roaming) {
            compose.translationX = left
            compose.translationY = top
            return
        }
        params.width = frameWidth
        params.height = frameHeight
        params.x = left.roundToInt()
        params.y = top.roundToInt()
        if (apply) update()
    }

    private fun roam() {
        if (roaming) return
        roaming = true
        val screen = screenSize()
        params.width = screen.x
        params.height = screen.y
        params.x = 0
        params.y = 0
        val lp = compose.layoutParams
        if (lp != null) {
            lp.width = frameWidth
            lp.height = frameHeight
            compose.layoutParams = lp
        }
        val left = if (dockEnd) coverX + cover + margin - frameWidth else coverX - margin
        compose.translationX = left
        compose.translationY = coverY - margin
        update()
    }

    private fun settle() {
        if (!roaming) return
        roaming = false
        compose.translationX = 0f
        compose.translationY = 0f
        place()
    }

    private fun update() {
        if (removed) return
        runCatching { windowManager.updateViewLayout(root, params) }
    }

    private fun makeRoom() {
        val targetY = clampY(coverY, frameHeight)
        if (abs(targetY - coverY) < 1f) return
        val endY = targetY
        roam()
        flight.flyTo(
            coverX,
            coverY,
            coverX,
            endY,
            RoomSpring,
            onLanded = {
                settle()
                listener.onMoved(params.x, params.y)
            },
        )
    }

    private fun startDrag() {
        landing = false
        arrived = false
        turnTo = null
        flight.stop()
        roam()
        targets.show(bottomInset())
        listener.onDragStarted()
    }

    private fun dragTo(targetX: Float, targetY: Float) {
        val drop = targets.hover(targetX + cover / 2f, targetY + cover / 2f)
        if (drop != null) {
            val rest = targets.restSpot(drop)
            if (rest != null) {
                flight.flyTo(coverX, coverY, rest.x, rest.y, MagnetSpring)
                return
            }
        }
        flight.flyTo(coverX, coverY, targetX, targetY, CatchUpSpring)
    }

    private fun drop(vx: Float, vy: Float) {
        val drop = targets.hovered
        if (drop != null) {
            vanishInto(drop)
            return
        }
        val screen = screenSize()
        val maxSpeed = MaxFlingDpPerSec * density
        val svx = vx.coerceIn(-maxSpeed, maxSpeed)
        val svy = vy.coerceIn(-maxSpeed, maxSpeed)
        val projectedX = coverX + cover / 2f + svx * FlingCarrySec
        val toEnd = projectedX > screen.x / 2f
        val endX = restX(toEnd)
        val endY = clampY(coverY + svy * FlingCarrySec, px(metrics.height(MochyPillShape.PILL)))
        val wallX = if (toEnd) endX + px(EdgeGive) else endX - px(EdgeGive)
        turnTo = toEnd
        landing = true
        arrived = false
        targets.hide()
        turnIfReady()
        flight.flyTo(
            fromX = coverX,
            fromY = coverY,
            toX = endX,
            toY = endY,
            spring = LandSpring,
            velocityX = svx,
            velocityY = svy,
            wallX = wallX,
            onHit = {
                arrived = true
                popWhenReady()
            },
            onLanded = {
                landing = false
                arrived = true
                turnIfReady()
                popWhenReady()
                settle()
                listener.onMoved(params.x, params.y)
            },
        )
    }

    private fun vanishInto(drop: MochyPillDrop) {
        leaving = true
        vanishingTo = drop
        val center = targets.centerOf(drop)
        targets.swallow(drop)
        root.postDelayed(vanishAnyway, VanishGiveUpMs)
        if (center == null) {
            finishVanish()
            return
        }
        val destX = center.x - cover / 2f
        val destY = center.y - cover / 2f
        flight.flyTo(coverX, coverY, destX, destY, VanishSpring)
        compose.pivotX = if (dockEnd) frameWidth - margin - cover / 2f else margin + cover / 2f
        compose.pivotY = margin + cover / 2f
        compose.animate()
            .scaleX(0.18f)
            .scaleY(0.18f)
            .alpha(0f)
            .setDuration(VanishMs)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                targets.hide { finishVanish() }
            }
            .start()
    }

    private fun finishVanish() {
        val drop = vanishingTo ?: return
        vanishingTo = null
        root.removeCallbacks(vanishAnyway)
        flight.stop()
        targets.hideNow()
        listener.onDropped(drop)
    }

    private fun turnIfReady() {
        val side = turnTo ?: return
        if (frameWidth > px(metrics.width(MochyPillShape.COVER)) + 4) return
        turnTo = null
        if (dockEnd != side) {
            dockEnd = side
            listener.onDocked(side)
            place()
        }
    }

    private fun popWhenReady() {
        if (!arrived || turnTo != null || leaving) return
        arrived = false
        listener.onSettling()
    }

    private fun restX(end: Boolean): Float {
        val screen = screenSize()
        return if (end) (screen.x - px(EdgeGap) - cover).toFloat() else px(EdgeGap).toFloat()
    }

    private fun clampY(value: Float, windowH: Int): Float {
        val screen = screenSize()
        val top = (topInset() + px(BarGap) + margin).toFloat()
        val bottom = (screen.y - bottomInset() - px(BarGap) - windowH + margin).toFloat()
        return value.coerceIn(minOf(top, bottom), maxOf(top, bottom))
    }

    private fun screenSize(): Point {
        val point = Point()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = windowManager.currentWindowMetrics.bounds
            point.set(b.width(), b.height())
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealSize(point)
        }
        return point
    }

    private fun topInset(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return windowManager.currentWindowMetrics.windowInsets
                .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()).top
        }
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else px(28.dp)
    }

    private fun bottomInset(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return windowManager.currentWindowMetrics.windowInsets
                .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom
        }
        val id = context.resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else px(24.dp)
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun WindowManager.LayoutParams.noMoveAnimation() {
        runCatching {
            val field = WindowManager.LayoutParams::class.java.getField("privateFlags")
            field.setInt(this, field.getInt(this) or PrivateFlagNoMoveAnimation)
        }
    }

    private fun px(value: Dp): Int = (value.value * density).roundToInt()

    private inner class DragFrame : FrameLayout(context) {
        private val slop = ViewConfiguration.get(context).scaledTouchSlop
        private var velocity: VelocityTracker? = null
        private var downX = 0f
        private var downY = 0f
        private var grabOffsetX = 0f
        private var grabOffsetY = 0f
        private var onBar = false
        var dragging = false
            private set

        @SuppressLint("ClickableViewAccessibility")
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (leaving) return false
            when (ev.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> {
                    listener.onTouchedOutside()
                    return false
                }
                MotionEvent.ACTION_DOWN -> {
                    listener.onTouched()
                    downX = ev.rawX
                    downY = ev.rawY
                    grabOffsetX = downX - coverX
                    grabOffsetY = downY - coverY
                    onBar = open && ev.y >= (frameHeight - px(MochyPillMetrics.BarArea + MochyPillMetrics.Margin + 12.dp))
                    velocity?.recycle()
                    velocity = VelocityTracker.obtain().also { it.addMovement(ev) }
                    dragging = false
                    return false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (onBar || landing) return false
                    velocity?.addMovement(ev)
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    if (!dragging && hypot(dx, dy) > slop) {
                        dragging = true
                        startDrag()
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    velocity?.recycle()
                    velocity = null
                }
            }
            return false
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(ev: MotionEvent): Boolean {
            if (leaving) return false
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging) return false
                    velocity?.addMovement(ev)
                    dragTo(ev.rawX - grabOffsetX, ev.rawY - grabOffsetY)
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!dragging) return false
                    dragging = false
                    velocity?.addMovement(ev)
                    velocity?.computeCurrentVelocity(1000)
                    val vx = velocity?.xVelocity ?: 0f
                    val vy = velocity?.yVelocity ?: 0f
                    velocity?.recycle()
                    velocity = null
                    drop(vx, vy)
                    return true
                }
            }
            return false
        }

        fun release() {
            dragging = false
            velocity?.recycle()
            velocity = null
        }
    }

    private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val savedState = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

        fun start() {
            savedState.performAttach()
            savedState.performRestore(Bundle())
            registry.currentState = Lifecycle.State.CREATED
            registry.currentState = Lifecycle.State.STARTED
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }
}
