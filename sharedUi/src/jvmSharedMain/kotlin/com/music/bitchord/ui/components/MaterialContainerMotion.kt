@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Provides the active root [SharedTransitionScope] across Home, Explore, Library,
 * Radio, Settings, DetailScreen, and Audio Lab for true Jetpack Compose
 * Container Transform & Shared Element morphing.
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * Provides the active [AnimatedVisibilityScope] (from AnimatedContent / AnimatedVisibility)
 * paired with [LocalSharedTransitionScope].
 */
val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Fluid Apple/Material emphasized decelerate curve for silky, zero-jedug container morphing.
 */
val MaterialEmphasizedEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

// ---- Exact Mochy-Music ContainerTransform.kt Specs ----
const val ContainerOpenDamping = 0.88f
const val ContainerOpenStiffness = 150f
const val ContainerCloseMillis = 600
val ContainerCloseEasing = CubicBezierEasing(0.26f, 0.04f, 0.0f, 1.0f)

val MochyCardOpenSpec = spring(
    dampingRatio = ContainerOpenDamping,
    stiffness = ContainerOpenStiffness,
    visibilityThreshold = Rect.VisibilityThreshold,
)

val MochyCardCloseSpec = tween<Rect>(
    durationMillis = ContainerCloseMillis,
    easing = ContainerCloseEasing,
)

/**
 * Direction-aware Mochy Container Transform BoundsTransform:
 * - Opening (card -> full page): spring(damping = 0.88, stiffness = 150)
 * - Closing (full page -> card): tween(600ms, CubicBezier(0.26, 0.04, 0.0, 1.0))
 */
val MochyContainerBoundsTransform = BoundsTransform { initial, target ->
    if (target.width < initial.width || target.height < initial.height) {
        MochyCardCloseSpec
    } else {
        MochyCardOpenSpec
    }
}

/**
 * Tracks live source card dimensions & full-screen target dimensions so [MorphingCornerClip]
 * computes the corner radius directly from current bounds (predictive-back drags scrub size
 * and corner radius together with zero per-frame allocations).
 */
object MochyContainerRegistry {
    val sourceWidths = HashMap<String, Float>()
    val sourceHeights = HashMap<String, Float>()
    val sourceRadii = HashMap<String, Dp>()
    var targetWidth: Float = 0f
    var targetHeight: Float = 0f

    /**
     * Tracks whether the currently opened Settings sub-page was launched from Grid mode
     * on a narrow screen (< 600dp). List mode uses slide + fade instead of container transform.
     */
    var settingsGridTransformActive by mutableStateOf(true)
}

/**
 * Computes corner radius from live bounds ratio `t` using a single cached [Path] (`rewind()`).
 */
private class MorphingCornerClip(
    private val key: String,
    private val startRadius: Dp,
    private val endRadiusDp: Dp = 0.dp,
) : SharedTransitionScope.OverlayClip {
    private var clipPath: Path? = null

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val fromW = MochyContainerRegistry.sourceWidths[key]
        val toW = MochyContainerRegistry.targetWidth
        val fromH = MochyContainerRegistry.sourceHeights[key]
        val toH = MochyContainerRegistry.targetHeight
        val dw = if (fromW != null) toW - fromW else 0f
        val dh = if (fromH != null) toH - fromH else 0f
        val t = when {
            dh > dw && dh > 1f && fromH != null -> ((bounds.height - fromH) / dh).coerceIn(0f, 1f)
            dw > 1f && fromW != null -> ((bounds.width - fromW) / dw).coerceIn(0f, 1f)
            else -> 1f
        }
        val start = MochyContainerRegistry.sourceRadii[key] ?: startRadius
        val radiusPx = lerp(with(density) { start.toPx() }, with(density) { endRadiusDp.toPx() }, t)
        val path = clipPath ?: Path().also { clipPath = it }
        path.rewind()
        path.addRoundRect(RoundRect(bounds, CornerRadius(radiusPx)))
        return path
    }
}

/**
 * Slightly slower, ultra-smooth Container Transform [BoundsTransform] for shared artwork, cards, and headers.
 */
val MaterialContainerBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = 620, easing = MaterialEmphasizedEasing)
}

/**
 * Expressive spring [BoundsTransform] for tactile interactive morphing elements.
 */
val MaterialSpringBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessLow,
    )
}

/**
 * Attaches a true Jetpack Compose [SharedTransitionScope.sharedElement] modifier when
 * inside a [SharedTransitionLayout] + [AnimatedContent]/[AnimatedVisibility] pair.
 */
@Composable
fun Modifier.materialSharedElement(
    key: String,
    boundsTransform: BoundsTransform = MaterialContainerBoundsTransform,
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visScope = LocalAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@materialSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visScope,
            boundsTransform = boundsTransform,
        )
    }
}

/**
 * Attaches Mochy's Container Transform [SharedTransitionScope.sharedBounds] for Settings grid
 * cards and their destination pages:
 * - Open: spring(damping = 0.88, stiffness = 150)
 * - Close: tween(600ms, ContainerCloseEasing)
 * - Dynamic corner radius computed from current bounds (20dp card -> 0dp page, scrubbed by predictive back).
 */
@Composable
fun Modifier.materialSharedBounds(
    key: String,
    boundsTransform: BoundsTransform = MochyContainerBoundsTransform,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
    enabled: Boolean = true,
    isSourceCard: Boolean = false,
    cardCornerRadius: Dp = 20.dp,
): Modifier {
    if (!enabled) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visScope = LocalAnimatedVisibilityScope.current ?: return this
    val clip = remember(key, cardCornerRadius) {
        MorphingCornerClip(key = key, startRadius = cardCornerRadius, endRadiusDp = 0.dp)
    }
    val sizeTracker = if (isSourceCard) {
        Modifier.onSizeChanged { sz ->
            if (sz.width > 0 && sz.height > 0) {
                MochyContainerRegistry.sourceWidths[key] = sz.width.toFloat()
                MochyContainerRegistry.sourceHeights[key] = sz.height.toFloat()
                MochyContainerRegistry.sourceRadii[key] = cardCornerRadius
            }
        }
    } else {
        Modifier.onSizeChanged { sz ->
            if (sz.width > 0 && sz.height > 0) {
                MochyContainerRegistry.targetWidth = sz.width.toFloat()
                MochyContainerRegistry.targetHeight = sz.height.toFloat()
            }
        }
    }
    return with(sharedScope) {
        this@materialSharedBounds
            .then(sizeTracker)
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = visScope,
                enter = fadeIn(tween(240, easing = MaterialEmphasizedEasing)),
                exit = fadeOut(tween(220, easing = ContainerCloseEasing)),
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
                clipInOverlayDuringTransition = clip,
            )
    }
}
