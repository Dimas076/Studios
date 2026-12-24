package com.music.bitchord.ui

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FlightMillis = 720
private const val IntroMillis = 900
private val MoveEasing = CubicBezierEasing(0.55f, 0f, 0.1f, 1f)
private val ScaleEasing = CubicBezierEasing(0.45f, 0f, 0.1f, 1f)
private const val BlurPeakPx = 6f
private val SplashIconSize = 224.dp
private val SplashSilver = Color(0xFFD8D8DC)

/** Lapisan logo Beryl: gambar, waktu mulai dalam intro (0..1), dan titik tumbuhnya. */
private val BarLayers = listOf(
    R.drawable.beryl_bar1 to 0.00f,
    R.drawable.beryl_bar2 to 0.10f,
    R.drawable.beryl_bar3 to 0.20f,
)

@Composable
fun SpotifySplashOverlay(
    onPreloadStart: () -> Unit,
    onRevealStart: () -> Unit,
    onFinish: () -> Unit,
) {
    val intro = remember { Animatable(0f) }
    val flight = remember { Animatable(0f) }
    var lockedTarget by remember { mutableStateOf<FloatArray?>(null) }

    val blurCache = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (1..6).associateWith { r ->
                AndroidRenderEffect
                    .createBlurEffect(r.toFloat(), r.toFloat(), Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            emptyMap<Int, RenderEffect>()
        }
    }

    LaunchedEffect(Unit) {
        // Ensure top-left header always shows the Logo (never "Home" text) during splash handoff
        SpotifyModState.homeScrolled.value = false
        SpotifyModState.splashLanded.value = false
        onPreloadStart()
        intro.animateTo(1f, tween(IntroMillis, easing = LinearEasing))
        withTimeoutOrNull(1_200L) {
            snapshotFlow { SpotifyModState.homeLogoBounds.value != null }.first { it }
        }
        onRevealStart()
        repeat(3) { withFrameNanos { } }
        delay(260L)
        lockedTarget = SpotifyModState.homeLogoBounds.value?.copyOf()
        flight.animateTo(1f, tween(FlightMillis, easing = LinearEasing))
        // Hand off directly on the exact landing frame so the logo never vanishes
        SpotifyModState.splashLanded.value = true
        withFrameNanos { }
        onFinish()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
        val rootW = with(density) { maxWidth.toPx() }
        val rootH = with(density) { maxHeight.toPx() }
        val startSizePx = with(density) { SplashIconSize.toPx() }
        val t = flight.value
        val logoTint = colorLerp(SplashSilver, Color.White, smoothstep(0.14f, 0.84f, t))

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                }
                .drawBehind {
                    val backdrop = 1f - smoothstep(0.18f, 0.72f, flight.value)
                    if (backdrop > 0f) drawRect(Color.Black.copy(alpha = backdrop))
                    // Pendar lembut di belakang logo.
                    val glow = smoothstep(0.2f, 1f, intro.value) * backdrop
                    if (glow > 0f) {
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.13f * glow), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.55f,
                            ),
                        )
                    }
                },
        )

        val introT = intro.value

        Box(
            modifier = Modifier
                .size(SplashIconSize)
                .graphicsLayer {
                    val startCenter = Offset(rootW / 2f, rootH / 2f)
                    val target = lockedTarget ?: SpotifyModState.homeLogoBounds.value
                    val endCenter: Offset
                    val endSizePx: Float
                    if (target != null && target.size == 4) {
                        endSizePx = (target[2] - target[0]).coerceAtLeast(24f)
                        endCenter = Offset((target[0] + target[2]) / 2f, (target[1] + target[3]) / 2f)
                    } else {
                        // Exact status-bar-aware fallback matching CrispHomeLogoHeader (start=18.dp, top=statusBar+8.dp, size=40.dp)
                        endSizePx = with(density) { 40.dp.toPx() }
                        endCenter = Offset(
                            with(density) { 18.dp.toPx() } + endSizePx / 2f,
                            statusBarTopPx + with(density) { 8.dp.toPx() } + endSizePx / 2f,
                        )
                    }

                    val ratio = (endSizePx / startSizePx).coerceIn(0.05f, 1f)
                    val introScale = 0.92f + 0.08f * smoothstep(0f, 1f, introT)
                    val currentScale = introScale * ratio.pow(ScaleEasing.transform(t))
                    val currentCenter = lerp(startCenter, endCenter, MoveEasing.transform(t))

                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    translationX = currentCenter.x - startSizePx / 2f
                    translationY = currentCenter.y - startSizePx / 2f
                    scaleX = currentScale
                    scaleY = currentScale

                    if (blurCache.isNotEmpty()) {
                        val b = (BlurPeakPx * bell((t - 0.04f) / 0.76f)).roundToInt()
                        renderEffect = blurCache[b]
                    }
                },
        ) {
            BarLayers.forEach { (res, start) ->
                Image(
                    painter = painterResource(id = res),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(logoTint),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Batang equalizer tumbuh bergantian dengan sedikit pantulan.
                            val k = easeOutBack(((intro.value - start) / 0.45f).coerceIn(0f, 1f))
                            transformOrigin = TransformOrigin(0.5f, 0.56f)
                            scaleY = k
                            alpha = k.coerceIn(0f, 1f)
                        },
                )
            }
            Image(
                painter = painterResource(id = R.drawable.beryl_b),
                contentDescription = "Beryl",
                colorFilter = ColorFilter.tint(logoTint),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val k = smoothstep(0.30f, 0.72f, intro.value)
                        translationX = (1f - k) * size.width * 0.07f
                        alpha = k
                    },
            )
        }

        Text(
            text = "Beryl",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val k = smoothstep(0.58f, 1f, intro.value)
                    translationY = 92.dp.toPx() + (1f - k) * 14.dp.toPx()
                    alpha = k * (1f - smoothstep(0f, 0.22f, flight.value))
                },
        )
    }
}

private fun easeOutBack(x: Float): Float {
    val c = 1.4f
    val y = x - 1f
    return 1f + (c + 1f) * y * y * y + c * y * y
}

private fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun bell(x: Float): Float {
    if (x <= 0f || x >= 1f) return 0f
    val s = sin(PI.toFloat() * x)
    return s * s
}
