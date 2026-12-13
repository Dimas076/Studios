package com.music.bitchord.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val MaterialEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Material 3 Container Transform Lightbox for profile avatars & media previews
 * (Radio / Listen Together & Settings).
 *
 * Smoothly morphs container position, width, height, corner shape, elevation,
 * backdrop blur, and synchronized caption along the Material Emphasized curve,
 * and morphs right back into the exact origin bounds on dismiss.
 */
@Composable
fun SharedImageTransitionOverlay() {
    val req by SpotifyModState.sharedImageTransition.collectAsState()
    val current = req ?: return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val progress = remember(current.id) { Animatable(0f) }
    var closing by remember(current.id) { mutableStateOf(false) }

    LaunchedEffect(current.id) {
        progress.snapTo(0f)
        closing = false
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = MaterialEmphasized),
        )
    }

    fun dismissLightbox() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 320, easing = MaterialEmphasized),
            )
            if (SpotifyModState.sharedImageTransition.value?.id == current.id) {
                SpotifyModState.sharedImageTransition.value = null
            }
        }
    }

    BackHandler(enabled = true) { dismissLightbox() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::dismissLightbox,
            ),
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val p = progress.value.coerceIn(0f, 1f)

        val targetSize = minOf(screenW, screenH) * 0.86f
        val targetLeft = (screenW - targetSize) / 2f
        val targetTop = (screenH - targetSize) / 2f - with(density) { 24.dp.toPx() }

        val curLeft = lerpF(current.left, targetLeft, p)
        val curTop = lerpF(current.top, targetTop, p)
        val curW = lerpF(current.width, targetSize, p).coerceAtLeast(1f)
        val curH = lerpF(current.height, targetSize, p).coerceAtLeast(1f)

        val startCorner = if (current.isCircle) {
            with(density) { (minOf(current.width, current.height) / 2f).toDp() }
        } else {
            current.cornerDp.dp
        }
        val curCorner = androidx.compose.ui.unit.lerp(startCorner, 26.dp, p)

        // Material Container Transform Scrim + Blurred Backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f * p)),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                AsyncImage(
                    model = current.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 0.30f * p
                            val blurPx = 44.dp.toPx()
                            renderEffect = AndroidRenderEffect
                                .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                        },
                )
            }
        }

        // Morphing Container Surface
        val shape = RoundedCornerShape(curCorner)
        Box(
            modifier = Modifier
                .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                .size(
                    width = with(density) { curW.toDp() },
                    height = with(density) { curH.toDp() },
                )
                .shadow(elevation = (24f * p).dp, shape = shape, clip = false)
                .clip(shape)
                .background(Color(0xFF1A1A1D)),
        ) {
            AsyncImage(
                model = current.imageUrl,
                contentDescription = current.title.ifBlank { null },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Coordinated Caption Reveal
        if (current.title.isNotBlank() || current.subtitle.isNotBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 28.dp, vertical = 54.dp)
                    .graphicsLayer {
                        val textAlpha = ((p - 0.32f) / 0.68f).coerceIn(0f, 1f)
                        alpha = textAlpha
                        translationY = (1f - textAlpha) * 20.dp.toPx()
                        scaleX = 0.96f + 0.04f * textAlpha
                        scaleY = 0.96f + 0.04f * textAlpha
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (current.title.isNotBlank()) {
                    Text(
                        text = current.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (current.subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = current.subtitle,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Tap anywhere to close",
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 11.sp,
                )
            }
        }
    }
}

private fun lerpF(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
