package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.player.mochy.MochyInterFontFamily
import com.music.bitchord.ui.player.mochy.MochyInterludeDots
import com.music.bitchord.ui.player.mochy.MochyProgressiveLyricText
import com.music.bitchord.ui.player.mochy.computeMochyCharsSungAt
import kotlinx.coroutines.delay

private val PillOutEasing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f)
private val PillInEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Lightweight in-app Liquid Glass punch-hole 1-line lyrics pill.
 * Mirrors [MacOsVolumeHudOverlay] exact dimensions (218.dp x 42.dp) and camera punch-hole
 * spring/collapse animation: pops out when exiting Media Player, collapses back into the
 * punch-hole when entering Media Player or when the Volume/BT/Jack pill is active, and unmounts
 * completely (zero GPU blur / zero frame clock) whenever hidden or disabled.
 */
@Composable
fun FloatingLyricsPillOverlay(
    songId: String?,
    lyrics: List<LyricLine>?,
    isPlaying: Boolean,
    inPlayer: Boolean,
    positionProvider: () -> Long,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled by SpotifyModState.floatingLyricsEnabled.collectAsStateWithLifecycle()
    val volumeHudVisible by SpotifyModState.volumeHudVisible.collectAsStateWithLifecycle()

    val usableLyrics = remember(lyrics) {
        lyrics.orEmpty().filter { it.isGap || it.text.isNotBlank() }
    }
    val hasDisplayableLyrics = remember(usableLyrics) {
        usableLyrics.any { !it.isGap && it.text.isNotBlank() }
    }
    val shouldShow = enabled && isPlaying && !inPlayer && !volumeHudVisible && !songId.isNullOrBlank() && hasDisplayableLyrics

    val openAnim = remember { Animatable(0f) }
    LaunchedEffect(shouldShow) {
        if (shouldShow) {
            delay(80L)
            openAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 235f),
            )
        } else if (openAnim.value > 0.001f) {
            openAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 340, easing = PillOutEasing),
            )
        }
    }

    if (!shouldShow && openAnim.value <= 0.002f) return

    val lyricsOffsetMs by com.music.bitchord.data.settings.AppSettings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val livePosMs = remember(songId) { mutableLongStateOf(positionProvider() + lyricsOffsetMs) }
    LaunchedEffect(isPlaying, songId, lyricsOffsetMs, shouldShow) {
        livePosMs.longValue = positionProvider() + lyricsOffsetMs
        if (!isPlaying || !shouldShow) return@LaunchedEffect
        while (true) {
            withFrameNanos {
                livePosMs.longValue = positionProvider() + lyricsOffsetMs
            }
        }
    }

    val isSynced = remember(usableLyrics) { usableLyrics.any { it.timeMs > 0L } }
    val activeIdx by remember(usableLyrics, isSynced) {
        derivedStateOf {
            if (usableLyrics.isEmpty()) return@derivedStateOf -1
            if (!isSynced) return@derivedStateOf usableLyrics.indexOfFirst { !it.isGap && it.text.isNotBlank() }
            val pos = livePosMs.longValue
            usableLyrics.indexOfLast { it.timeMs <= pos }
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassTint = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.28f)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.12f)
    val brightInk = if (isDark) Color.White else Color(0xFF141418)
    val dimInk = if (isDark) Color.White.copy(alpha = 0.40f) else Color(0xFF141418).copy(alpha = 0.34f)
    val fallbackBg = if (isDark) Color(0xFF282A30).copy(alpha = 0.62f) else Color(0xFFF2F2F7).copy(alpha = 0.80f)

    val density = LocalDensity.current
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer(cacheSize = 16)
    val lyricStyle = remember {
        TextStyle(
            fontFamily = MochyInterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            letterSpacing = (-0.02).em,
        )
    }
    val activeLineForSize = usableLyrics.getOrNull(activeIdx)
    val targetWidthDp = remember(activeLineForSize?.text, activeLineForSize?.isGap, density) {
        val text = activeLineForSize?.text?.trim().orEmpty()
        if (activeLineForSize == null || activeLineForSize.isGap || text.isEmpty()) {
            64.dp
        } else {
            val measuredPx = runCatching {
                textMeasurer.measure(text = text, style = lyricStyle, maxLines = 1, softWrap = false).size.width
            }.getOrDefault(0)
            val measuredDp = with(density) { measuredPx.toDp() }
            (measuredDp + 32.dp).coerceIn(76.dp, 218.dp)
        }
    }
    val animatedTargetW by androidx.compose.animation.core.animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 260f),
        label = "lyricsPillDynamicW",
    )

    val p = openAnim.value.coerceIn(0f, 1.15f)
    val pClamped = p.coerceIn(0f, 1f)
    val pillW = 32.dp + (animatedTargetW - 32.dp) * pClamped
    val pillH = 32.dp + (42.dp - 32.dp) * pClamped
    val topPad = 6.dp + (48.dp - 6.dp) * pClamped
    val innerViewportPx = with(density) { (animatedTargetW - 30.dp).toPx().coerceAtLeast(1f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPad),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    val sc = 0.70f + 0.30f * p
                    scaleX = sc
                    scaleY = sc
                    alpha = PillInEasing.transform(pClamped)
                }
                .width(pillW)
                .height(pillH)
                .then(
                    if (isGlassSupported()) {
                        Modifier
                            .liquidGlass(
                                shape = CircleShape,
                                surfaceTint = glassTint,
                            )
                            .border(0.65.dp, borderColor, CircleShape)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(fallbackBg)
                            .border(0.65.dp, borderColor, CircleShape)
                    },
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = shouldShow,
                    onClick = onExpandPlayer,
                )
                .padding(horizontal = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = activeIdx,
                modifier = Modifier.graphicsLayer {
                    alpha = ((pClamped - 0.32f) / 0.68f).coerceIn(0f, 1f)
                },
                transitionSpec = {
                    (slideInVertically(spring(dampingRatio = 0.84f, stiffness = 240f)) { it / 2 } +
                        scaleIn(spring(dampingRatio = 0.82f, stiffness = 260f), 0.90f) +
                        fadeIn(tween(220)))
                        .togetherWith(
                            slideOutVertically(spring(dampingRatio = 0.86f, stiffness = 200f)) { -it / 2 } +
                                scaleOut(tween(180), 0.92f) +
                                fadeOut(tween(180)),
                        )
                        .using(SizeTransform(clip = true))
                },
                label = "lyricsPillLine",
            ) { idx ->
                val line = usableLyrics.getOrNull(idx)
                if (line == null || line.isGap || line.text.isBlank()) {
                    MochyInterludeDots(
                        isPlaying = isPlaying,
                        color = brightInk.copy(alpha = 0.85f),
                        dotSize = 6.dp,
                        gap = 5.dp,
                    )
                } else {
                    val nextStartMs = remember(usableLyrics, idx) {
                        ((idx + 1) until usableLyrics.size)
                            .firstOrNull { !usableLyrics[it].isGap && usableLyrics[it].text.isNotBlank() }
                            ?.let { usableLyrics[it].timeMs }
                            ?: (line.timeMs + 4200L)
                    }
                    var lineWidthPx by remember(idx, line.text) { mutableFloatStateOf(0f) }
                    val isOverflowing = lineWidthPx > innerViewportPx + 4f
                    Box(
                        modifier = Modifier
                            .clipToBounds(),
                        contentAlignment = if (isOverflowing) Alignment.CenterStart else Alignment.Center,
                    ) {
                        MochyProgressiveLyricText(
                            line = line,
                            nextLineStartMs = nextStartMs,
                            positionMsProvider = {
                                if (isSynced) livePosMs.longValue else nextStartMs
                            },
                            brightColor = brightInk,
                            dimColor = dimInk,
                            style = lyricStyle,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            featherDp = 22.dp,
                            onTextLayoutResult = { tl ->
                                lineWidthPx = tl.size.width.toFloat()
                            },
                            modifier = Modifier.graphicsLayer {
                                val overflow = (lineWidthPx - innerViewportPx).coerceAtLeast(0f)
                                if (overflow > 4f && isSynced) {
                                    val len = line.text.length.coerceAtLeast(1).toFloat()
                                    val pRaw = computeMochyCharsSungAt(line, nextStartMs, livePosMs.longValue) / len
                                    val u = ((pRaw - 0.14f) / 0.72f).coerceIn(0f, 1f)
                                    val eased = u * u * (3f - 2f * u)
                                    translationX = -overflow * eased
                                } else {
                                    translationX = 0f
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
