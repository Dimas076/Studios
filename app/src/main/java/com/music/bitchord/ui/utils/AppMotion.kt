package com.music.bitchord.ui.utils

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.TransformOrigin
import com.music.bitchord.ui.SpotifyModState

/**
 * Lightweight single-layer UI morphing engine aligned with latest Mochy-Music
 * (`MochyMotion.kt` + `ContainerTransform.kt`):
 * - Push: grows smoothly out of the exact tapped origin in ONE GPU layer with
 *   Mochy's soft critically-damped spring (zero double-layer offset jitter, zero lookahead lag).
 * - Pop: uses Mochy's fixed ease-out curve (`CubicBezierEasing(0.4f, 0f, 0.1f, 1f)`)
 *   so returning to Home/Explore/Library/Settings never jumps or stutters.
 */
object AppMotion {
    private var systemScale by mutableFloatStateOf(1f)

    @Volatile
    private var lastTapX: Float = 0.5f

    @Volatile
    private var lastTapY: Float = 0.5f

    private val originStack = ArrayDeque<Pair<Float, Float>>()

    @Volatile
    private var predictiveCommitted: Boolean = false

    // Mochy-Music ContainerTransform.kt exact close easing (prevents spring jump on back)
    private val MochyCloseEasing = CubicBezierEasing(0.4f, 0f, 0.1f, 1f)
    private val MochyOpenEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun markPredictiveCommit() {
        predictiveCommitted = true
    }

    fun recordTap(normX: Float, normY: Float) {
        lastTapX = normX.coerceIn(0.10f, 0.90f)
        lastTapY = normY.coerceIn(0.10f, 0.90f)
    }

    fun currentTapOrigin(): TransformOrigin = TransformOrigin(lastTapX, lastTapY)

    private fun pushOrigin(): TransformOrigin {
        val pair = lastTapX to lastTapY
        if (originStack.size > 16) originStack.removeFirst()
        originStack.addLast(pair)
        return TransformOrigin(pair.first, pair.second)
    }

    private fun popOrigin(): TransformOrigin {
        val pair = if (originStack.isNotEmpty()) originStack.removeLast() else (0.5f to 0.5f)
        return TransformOrigin(pair.first, pair.second)
    }

    val durationScale: MotionDurationScale = object : MotionDurationScale {
        override val scaleFactor: Float
            get() {
                if (!SpotifyModState.animationsEnabled.value) return 0f
                val spd = SpotifyModState.animationSpeed.value.coerceAtLeast(0.1f)
                return systemScale / spd
            }
    }

    fun followSystemScale(context: Context): ContentObserver {
        val resolver = context.contentResolver
        fun read() = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        systemScale = read()
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                systemScale = read()
            }
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        return observer
    }

    fun screenTransition(
        forward: Boolean = true,
        isPush: Boolean = false,
        isPop: Boolean = false,
    ): ContentTransform {
        if (!SpotifyModState.animationsEnabled.value) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        val speed = SpotifyModState.animationSpeed.value.coerceIn(0.5f, 2.0f)
        val enterMs = (260 / speed).toInt().coerceAtLeast(90)
        val exitMs = (210 / speed).toInt().coerceAtLeast(70)

        // Single-layer Mochy Container Morph: one unified layer expanding from / returning to tap origin
        if (isPush) {
            val origin = pushOrigin()
            val fadeMs = (240 / speed).toInt().coerceAtLeast(100)
            val bgMs = (280 / speed).toInt().coerceAtLeast(110)
            return (scaleIn(
                initialScale = 0.91f,
                transformOrigin = origin,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 300f),
            ) + fadeIn(tween(fadeMs, easing = MochyOpenEasing))) togetherWith
                (scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(bgMs, easing = MochyOpenEasing),
                ) + fadeOut(tween(bgMs, easing = MochyOpenEasing)))
        }
        if (isPop) {
            val origin = popOrigin()
            val closeMs = (320 / speed).toInt().coerceAtLeast(130)
            if (predictiveCommitted) {
                predictiveCommitted = false
                return (scaleIn(
                    initialScale = 0.96f,
                    animationSpec = tween(220, easing = MochyCloseEasing),
                ) + fadeIn(tween(200, easing = MochyCloseEasing))) togetherWith
                    fadeOut(tween(1))
            }
            return (scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(closeMs, easing = MochyCloseEasing),
            ) + fadeIn(tween(closeMs, easing = MochyCloseEasing))) togetherWith
                (scaleOut(
                    targetScale = 0.91f,
                    transformOrigin = origin,
                    animationSpec = tween(closeMs, easing = MochyCloseEasing),
                ) + fadeOut(tween((closeMs * 0.82f).toInt(), easing = MochyCloseEasing)))
        }

        return when (SpotifyModState.transitionStyle.value) {
            "SLIDE" -> {
                val dir = if (forward) 1 else -1
                (slideInHorizontally(tween(enterMs, easing = FastOutSlowInEasing)) { dir * it / 4 } +
                    fadeIn(tween(enterMs))) togetherWith
                    (slideOutHorizontally(tween(exitMs, easing = FastOutSlowInEasing)) { -dir * it / 5 } +
                        fadeOut(tween(exitMs)))
            }
            "SCALE" -> {
                (scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 320f),
                ) + fadeIn(tween(enterMs))) togetherWith
                    (scaleOut(
                        targetScale = 0.96f,
                        animationSpec = tween(exitMs, easing = MochyCloseEasing),
                    ) + fadeOut(tween(exitMs)))
            }
            else -> {
                fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(exitMs, easing = FastOutSlowInEasing))
            }
        }
    }
}
