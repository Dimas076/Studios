@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/**
 * Provides the active root [SharedTransitionScope] across Home, Explore, Library,
 * Radio, Settings, DetailScreen, and Audio Lab for true Jetpack Compose
 * Material Container Transform & Shared Element morphing.
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * Provides the active [AnimatedVisibilityScope] (from AnimatedContent / AnimatedVisibility)
 * paired with [LocalSharedTransitionScope].
 */
val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Material 3 Emphasized Decelerate container transform curve (Android Material Motion spec).
 * Produces fluid, unified size + position + shape morphing without stiff linear jumps.
 */
val MaterialEmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Default Material Container Transform [BoundsTransform] for shared artwork, cards, and headers.
 */
val MaterialContainerBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = 420, easing = MaterialEmphasizedEasing)
}

/**
 * Expressive spring [BoundsTransform] for tactile interactive morphing elements.
 */
val MaterialSpringBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow,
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
 * Attaches a true Jetpack Compose [SharedTransitionScope.sharedBounds] modifier for
 * Material Container Transform morphing (size + position + corner shape + content crossfade).
 */
@Composable
fun Modifier.materialSharedBounds(
    key: String,
    boundsTransform: BoundsTransform = MaterialContainerBoundsTransform,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visScope = LocalAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@materialSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visScope,
            enter = fadeIn(tween(260, easing = MaterialEmphasizedEasing)),
            exit = fadeOut(tween(180, easing = MaterialEmphasizedEasing)),
            boundsTransform = boundsTransform,
            resizeMode = resizeMode,
        )
    }
}
