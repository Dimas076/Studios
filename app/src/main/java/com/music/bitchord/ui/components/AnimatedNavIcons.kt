package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Fluid vector animations for the 4 main navigation tabs (Home, Explore, Radio, Library).
 * Strictly event-driven via Animatable on click/selection -> ZERO steady-state frame overhead.
 */
@Composable
fun AnimatedNavTabIcon(
    tabIndex: Int,
    imageVector: ImageVector,
    contentDescription: String,
    tint: Color,
    selected: Boolean,
    tapTrigger: Int,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val popScale = remember { Animatable(1f) }
    val spinDeg = remember { Animatable(0f) }
    val liftDp = remember { Animatable(0f) }

    LaunchedEffect(selected, tapTrigger) {
        if (!selected) return@LaunchedEffect
        if (tapTrigger == 0) return@LaunchedEffect
        launch {
            popScale.snapTo(0.84f)
            popScale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 480f))
        }
        when (tabIndex) {
            0 -> {
                // Home: gentle house hop
                launch {
                    liftDp.snapTo(-4.0f)
                    liftDp.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 440f))
                }
            }
            1 -> {
                // Explore: crisp compass half-turn sweep
                launch {
                    spinDeg.snapTo(0f)
                    spinDeg.animateTo(180f, spring(dampingRatio = 0.66f, stiffness = 320f))
                    spinDeg.snapTo(0f)
                }
            }
            2 -> {
                // Radio: sleek in-bounds broadcast tilt + micro lift (no messy outer circles)
                launch {
                    spinDeg.snapTo(-11f)
                    spinDeg.animateTo(7f, spring(dampingRatio = 0.62f, stiffness = 520f))
                    spinDeg.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 400f))
                }
                launch {
                    liftDp.snapTo(-3.2f)
                    liftDp.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 440f))
                }
            }
            else -> {
                // Library: shelf fan tilt & lift
                launch {
                    spinDeg.snapTo(-12f)
                    spinDeg.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 420f))
                }
                launch {
                    liftDp.snapTo(-2.4f)
                    liftDp.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 460f))
                }
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val s = popScale.value
                    scaleX = s
                    scaleY = s
                    rotationZ = spinDeg.value
                    translationY = liftDp.value.dp.toPx()
                },
        )
    }
}

/**
 * Lightweight vector animation badge for Settings rows: pops/tilts/pulses whenever
 * the row's bound setting value or switch state changes (zero cost at rest).
 */
@Composable
fun AnimatedSettingsIconBadge(
    changeKey: Any?,
    modifier: Modifier = Modifier,
    pulseColor: Color = Color(0xFF1C1C1E),
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val initialized = remember { booleanArrayOf(false) }

    LaunchedEffect(changeKey) {
        if (!initialized[0]) {
            initialized[0] = true
            return@LaunchedEffect
        }
        val turnedOn = changeKey == true
        launch {
            scale.snapTo(if (turnedOn) 1.22f else 0.88f)
            scale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 520f))
        }
        launch {
            tilt.snapTo(if (turnedOn) -13f else 9f)
            tilt.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 460f))
        }
        launch {
            ring.snapTo(0f)
            ring.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            ring.snapTo(0f)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .drawBehind {
                val p = ring.value
                if (p > 0.01f && p < 0.99f) {
                    drawCircle(
                        color = pulseColor.copy(alpha = (1f - p) * 0.28f),
                        radius = size.minDimension * (0.50f + p * 0.28f),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
            }
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
                rotationZ = tilt.value
            },
    ) {
        content()
    }
}
