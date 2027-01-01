package com.music.bitchord.floating.mochy

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.music.bitchord.ui.trNow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Exact drop pills (Close / Never) rendered inside the roaming overlay window while dragging,
 * ported faithfully from Mochy-Music's PillDropTargets.kt.
 */
internal enum class MochyPillDrop { CLOSE, NEVER }

private const val RestFill = 0xF0242528.toInt()
private const val CloseFill = 0xFFFFFFFF.toInt()
private const val CloseInk = 0xFF1C1C1E.toInt()
private const val NeverFill = 0xFFE5484D.toInt()
private const val ScrimDark = 0x8C000000.toInt()
private const val ScrimHeightDp = 220f
private const val FromBottomDp = 28f
private const val PillGapDp = 12f
private const val ReachDp = 28f
private const val LeaveDp = 18f
private const val RestAboveDp = 10f

internal class MochyPillDropTargets(private val context: Context, private val coverPx: Int) {
    private val density = context.resources.displayMetrics.density
    private val targets = listOf(
        Target(MochyPillDrop.CLOSE, trNow("Close", "Tutup"), CloseFill, CloseInk),
        Target(MochyPillDrop.NEVER, trNow("Turn off", "Matikan"), NeverFill, Color.WHITE),
    )

    private val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        clipChildren = false
        clipToPadding = false
        targets.forEachIndexed { i, target ->
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            if (i > 0) lp.marginStart = px(PillGapDp)
            addView(target.view, lp)
        }
    }

    val view = FrameLayout(context).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(ScrimDark, Color.TRANSPARENT),
        )
        alpha = 0f
        visibility = View.GONE
        clipChildren = false
        clipToPadding = false
        addView(
            row,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            ),
        )
    }

    private val bounds = RectF()
    var hovered: MochyPillDrop? = null
        private set

    fun layoutParams(bottomInset: Int): FrameLayout.LayoutParams =
        FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            px(ScrimHeightDp) + bottomInset,
            Gravity.BOTTOM,
        )

    fun show(bottomInset: Int) {
        view.animate().cancel()
        view.layoutParams = layoutParams(bottomInset)
        (row.layoutParams as FrameLayout.LayoutParams).bottomMargin = px(FromBottomDp) + bottomInset
        hovered = null
        targets.forEach { it.reset() }
        view.visibility = View.VISIBLE
        view.animate().alpha(1f).setDuration(180L).start()
        targets.forEachIndexed { i, target ->
            target.view.translationY = px(72f).toFloat()
            target.view.alpha = 0f
            target.view.animate()
                .translationY(0f)
                .alpha(1f)
                .setStartDelay(i * 45L)
                .setDuration(360L)
                .setInterpolator(OvershootInterpolator(1.4f))
                .start()
        }
    }

    fun hide(then: (() -> Unit)? = null) {
        if (view.visibility != View.VISIBLE) {
            then?.invoke()
            return
        }
        targets.forEach { target ->
            target.stop()
            target.view.animate()
                .translationY(px(56f).toFloat())
                .alpha(0f)
                .setStartDelay(0L)
                .setDuration(170L)
                .setInterpolator(AccelerateInterpolator())
                .start()
        }
        view.animate().alpha(0f).setDuration(200L).withEndAction {
            view.visibility = View.GONE
            then?.invoke()
        }.start()
    }

    fun hideNow() {
        targets.forEach { it.stop() }
        view.animate().cancel()
        view.alpha = 0f
        view.visibility = View.GONE
        hovered = null
    }

    fun hover(centerX: Float, centerY: Float): MochyPillDrop? {
        var best: MochyPillDrop? = null
        var bestDistance = Float.MAX_VALUE
        for (target in targets) {
            if (!boundsOf(target)) continue
            val reach = px(ReachDp) + if (target.drop == hovered) px(LeaveDp) else 0
            val inside = centerX >= bounds.left - reach && centerX <= bounds.right + reach &&
                centerY >= bounds.top - coverPx - reach && centerY <= bounds.bottom + reach
            val distance = abs(centerX - bounds.centerX())
            if (inside && distance < bestDistance) {
                best = target.drop
                bestDistance = distance
            }
        }
        if (best != hovered) {
            hovered = best
            targets.forEach { it.light(it.drop == best) }
            if (best != null) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        return best
    }

    fun restSpot(drop: MochyPillDrop): PointF? {
        if (!boundsOf(targets.first { it.drop == drop })) return null
        return PointF(bounds.centerX() - coverPx / 2f, bounds.top - px(RestAboveDp) - coverPx)
    }

    fun centerOf(drop: MochyPillDrop): PointF? {
        if (!boundsOf(targets.first { it.drop == drop })) return null
        return PointF(bounds.centerX(), bounds.centerY())
    }

    fun swallow(drop: MochyPillDrop) {
        val pill = targets.first { it.drop == drop }.view
        pill.animate().scaleX(0.92f).scaleY(0.92f).setDuration(110L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                pill.animate().scaleX(1f).scaleY(1f).setDuration(220L)
                    .setInterpolator(OvershootInterpolator(2f)).start()
            }
            .start()
    }

    private fun boundsOf(target: Target): Boolean {
        val pill = target.view
        if (view.visibility != View.VISIBLE || !view.isLaidOut || !pill.isLaidOut) return false
        val left = view.left + row.left + pill.left.toFloat()
        val top = view.top + row.top + pill.top.toFloat()
        bounds.set(left, top, left + pill.width, top + pill.height)
        return true
    }

    private fun px(dp: Float): Int = (dp * density).roundToInt()

    private inner class Target(
        val drop: MochyPillDrop,
        labelText: String,
        private val litFill: Int,
        private val litInk: Int,
    ) {
        private val fill = GradientDrawable().apply {
            cornerRadius = px(100f).toFloat()
            setColor(RestFill)
        }
        private var colorAnim: ValueAnimator? = null
        private val label = TextView(context).apply {
            text = labelText
            textSize = 14f
            setTextColor(Color.WHITE)
            setSingleLine(true)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(px(22f), px(12f), px(22f), px(12f))
        }

        val view = FrameLayout(context).apply {
            background = fill
            addView(label)
        }

        fun reset() {
            stop()
            view.scaleX = 1f
            view.scaleY = 1f
            fill.setColor(RestFill)
            label.setTextColor(Color.WHITE)
        }

        fun stop() {
            colorAnim?.cancel()
            colorAnim = null
            view.animate().cancel()
        }

        fun light(on: Boolean) {
            stop()
            val fromFill = if (on) RestFill else litFill
            val toFill = if (on) litFill else RestFill
            val fromInk = if (on) Color.WHITE else litInk
            val toInk = if (on) litInk else Color.WHITE
            colorAnim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 160L
                val eval = ArgbEvaluator()
                addUpdateListener {
                    val f = it.animatedFraction
                    fill.setColor(eval.evaluate(f, fromFill, toFill) as Int)
                    label.setTextColor(eval.evaluate(f, fromInk, toInk) as Int)
                }
                start()
            }
            view.animate()
                .scaleX(if (on) 1.09f else 1f)
                .scaleY(if (on) 1.09f else 1f)
                .setDuration(200L)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        }
    }
}
