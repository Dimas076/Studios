package com.music.bitchord.ui.screens.settings

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.music.bitchord.ui.components.LocalAnimatedVisibilityScope
import com.music.bitchord.ui.components.LocalSharedTransitionScope

/**
 * Exact port of Mochy-Music's ContainerTransform.kt for Settings grid cards.
 * Uses real Jetpack Compose SharedTransitionLayout + sharedBounds with live-bounds corner
 * morphing and returning-card opacity blend (83% -> 96%), zero fake blur/scale hacks.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private val MochyCardOpenSpec = spring(
    dampingRatio = 0.88f,
    stiffness = 150f,
    visibilityThreshold = Rect.VisibilityThreshold,
)

private val MochyCardCloseSpec = tween<Rect>(
    durationMillis = 600,
    easing = MochyContainerCloseEasing,
)

@OptIn(ExperimentalSharedTransitionApi::class)
private val MochyCardBoundsTransform = BoundsTransform { initial, target ->
    if (target.width < initial.width || target.height < initial.height) MochyCardCloseSpec else MochyCardOpenSpec
}

private object MochyCardBoundsRegistry {
    val sourceWidths = HashMap<String, Float>()
    val sourceHeights = HashMap<String, Float>()
    val sourceRadii = HashMap<String, Dp>()
    var targetWidth = 0f
    var targetHeight = 0f
}

@OptIn(ExperimentalSharedTransitionApi::class)
private class MochyMorphingCornerClip(
    private val key: String,
    private val startRadius: Dp,
    private val endRadiusPx: () -> Float,
    private val fallbackW: () -> Float,
    private val fallbackH: () -> Float,
    private val onBounds: ((Rect, Float) -> Unit)? = null,
) : SharedTransitionScope.OverlayClip {
    private var clipPath: Path? = null

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val path = clipPath ?: Path().also { clipPath = it }
        path.rewind()
        if (!bounds.left.isFinite() || !bounds.top.isFinite() ||
            !bounds.right.isFinite() || !bounds.bottom.isFinite() ||
            bounds.width <= 0f || bounds.height <= 0f
        ) {
            return path
        }
        val fromW = MochyCardBoundsRegistry.sourceWidths[key]
        val toW = MochyCardBoundsRegistry.targetWidth.takeIf { it > 1f } ?: fallbackW()
        val fromH = MochyCardBoundsRegistry.sourceHeights[key]
        val toH = MochyCardBoundsRegistry.targetHeight.takeIf { it > 1f } ?: fallbackH()
        val dw = if (fromW != null) toW - fromW else 0f
        val dh = if (fromH != null) toH - fromH else 0f
        val t = when {
            dh > dw && dh > 1f && fromH != null -> ((bounds.height - fromH) / dh).coerceIn(0f, 1f)
            dw > 1f && fromW != null -> ((bounds.width - fromW) / dw).coerceIn(0f, 1f)
            else -> 0f
        }
        onBounds?.invoke(bounds, t)
        val start = MochyCardBoundsRegistry.sourceRadii[key] ?: startRadius
        val radius = lerp(with(density) { start.toPx() }, endRadiusPx(), t).coerceAtLeast(0f)
        path.addRoundRect(RoundRect(bounds, CornerRadius(radius)))
        return path
    }
}

@Composable
private fun rememberMochyMorphingCornerClip(
    key: String,
    startRadius: Dp,
    onBounds: ((Rect, Float) -> Unit)? = null,
): MochyMorphingCornerClip {
    val view = LocalView.current
    val endRadius = remember(view) { screenCornerRadiusPx(view) }
    val display = remember(view) { view.resources.displayMetrics }
    return remember(key, startRadius, endRadius, onBounds) {
        MochyMorphingCornerClip(
            key = key,
            startRadius = startRadius,
            endRadiusPx = { endRadius },
            fallbackW = { display.widthPixels.toFloat().coerceAtLeast(1f) },
            fallbackH = { display.heightPixels.toFloat().coerceAtLeast(1f) },
            onBounds = onBounds,
        )
    }
}

private fun screenCornerRadiusPx(view: View): Float =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) roundedCornerRadiusPx(view) else 0f

@RequiresApi(Build.VERSION_CODES.S)
private fun roundedCornerRadiusPx(view: View): Float =
    view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f

/** Source card modifier with smooth Crop morph and zero offscreen saveLayer overhead. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.mochyCardTransformSource(
    key: String?,
    cornerRadius: Dp = MochySettingsCardCornerRadius,
): Modifier {
    if (key == null) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this

    val placed = this.onPlaced { coords ->
        if (coords.size.width > 0 && coords.size.height > 0) {
            MochyCardBoundsRegistry.sourceWidths[key] = coords.size.width.toFloat()
            MochyCardBoundsRegistry.sourceHeights[key] = coords.size.height.toFloat()
            MochyCardBoundsRegistry.sourceRadii[key] = cornerRadius
        }
    }

    val cardOpacity = remember(key) { mutableFloatStateOf(1f) }
    val onBounds = remember(key, visibilityScope) {
        { _: Rect, progress: Float ->
            // Smooth crossfade on both opening and closing so the card never pops or clips abruptly
            val p = progress.coerceIn(0f, 1f)
            val t = if (visibilityScope.transition.targetState == EnterExitState.Visible) {
                ((0.36f - p) / 0.30f).coerceIn(0f, 1f)
            } else {
                ((0.28f - p) / 0.24f).coerceIn(0f, 1f)
            }
            cardOpacity.floatValue = t * t * (3f - 2f * t)
        }
    }
    val clip = rememberMochyMorphingCornerClip(key, cornerRadius, onBounds)

    return with(sharedScope) {
        val state = rememberSharedContentState(key)
        placed
            .sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = visibilityScope,
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                boundsTransform = MochyCardBoundsTransform,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds, Alignment.Center),
                zIndexInOverlay = 2f,
                clipInOverlayDuringTransition = clip,
            )
            .drawWithCache {
                var paint: Paint? = null
                val bounds = Rect(Offset.Zero, size)
                onDrawWithContent {
                    if (!state.isMatchFound || !sharedScope.isTransitionActive) {
                        drawContent()
                    } else {
                        val opacity = cardOpacity.floatValue
                        if (opacity >= 0.99f) {
                            drawContent()
                        } else if (opacity > 0.01f) {
                            val blend = paint ?: Paint().also { paint = it }
                            blend.alpha = opacity
                            drawContext.canvas.withSaveLayer(bounds, blend) { drawContent() }
                        }
                    }
                }
            }
    }
}

/** Destination Settings sub-page root modifier. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.mochyCardTransformTarget(
    key: String?,
    sourceCornerRadius: Dp = MochySettingsCardCornerRadius,
): Modifier {
    if (key == null) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this
    val clip = rememberMochyMorphingCornerClip(key, sourceCornerRadius)

    return with(sharedScope) {
        val state = rememberSharedContentState(key)
        this@mochyCardTransformTarget
            .sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = visibilityScope,
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                boundsTransform = MochyCardBoundsTransform,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.TopCenter),
                zIndexInOverlay = 1f,
                clipInOverlayDuringTransition = clip,
            )
            .onSizeChanged {
                if (it.width > 0 && it.height > 0) {
                    MochyCardBoundsRegistry.targetWidth = it.width.toFloat()
                    MochyCardBoundsRegistry.targetHeight = it.height.toFloat()
                }
            }
    }
}
