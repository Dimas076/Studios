package com.music.bitchord.ui.player.mochy

import com.music.bitchord.ui.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.music.bitchord.R
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.player.AudioOutputKind
import com.music.bitchord.ui.player.PlayerPlatform
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// =================================================================================================
// 1. MOCHY FLAGSHIP PLAYER (AGSL 1/4-res ambient + ControlsShade + AppleVolume + PagesPill)
// =================================================================================================

@Composable
private fun MochyFlagshipCover(
    artworkUrl: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val coverScale = remember { Animatable(if (isPlaying) 1f else 0.91f) }
    LaunchedEffect(isPlaying) {
        coverScale.animateTo(
            if (isPlaying) 1f else 0.91f,
            spring(dampingRatio = 0.72f, stiffness = 260f),
        )
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = coverScale.value
                scaleY = coverScale.value
            }
            .shadow(
                elevation = if (isPlaying) 28.dp else 10.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f)),
    ) {
        AsyncImage(
            model = artworkUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Subtle Mochy CoverVeil at lower rim
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(42.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)))),
        )
    }
}

@Composable
private fun MochyFlagshipTitleRow(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    tones: StyleTones,
    onMenuClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = session.song.title,
                color = Color.White,
                fontFamily = MochyInterFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.025).em,
                maxLines = 1,
                modifier = Modifier
                    .clickable(enabled = !session.isPreview && actions.onOpenAlbum != null && session.song.albumId != null) {
                        session.song.albumId?.let { actions.onOpenAlbum?.invoke(it) }
                    }
                    .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2200),
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = session.song.artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = MochyInterFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(enabled = !session.isPreview && actions.onOpenArtist != null) {
                            actions.onOpenArtist?.invoke(session.song.artistId, session.song.artist)
                        },
                )
                if (session.outputFormatSummary.isNotBlank()) {
                    Text(
                        text = session.outputFormatSummary,
                        color = Color.White.copy(alpha = 0.85f),
                        fontFamily = MochyInterFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        MochyStyleCircle(
            icon = if (session.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            tones = tones,
            pill = true,
            active = session.liked,
            size = 38.dp,
            onClick = actions.onToggleLike,
        )
        Spacer(Modifier.width(8.dp))
        MochyStyleCircle(
            icon = Icons.Rounded.ExpandLess,
            tones = tones,
            pill = true,
            size = 38.dp,
            onClick = onMenuClick,
            modifier = Modifier.graphicsLayer { rotationZ = 180f },
        )
    }
}

@Composable
private fun MochyThinScrubber(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    actions: MochyPlayerActions,
) {
    val dur = session.safeDurationMs
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val thickness = remember { Animatable(6.5f) }
    LaunchedEffect(dragging) {
        thickness.animateTo(if (dragging) 12f else 6.5f, spring(dampingRatio = 0.7f, stiffness = 420f))
    }

    val playedSeconds by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    val displayPosMs = if (dragging) (dragFraction * dur).toLong() else playedSeconds * 1000L
    val remainMs = (dur - displayPosMs).coerceAtLeast(0L)

    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(dur, session.isPreview) {
                    if (session.isPreview) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        dragging = true
                        dragFraction = (down.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        drag(down.id) { change ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                        actions.onSeekTo((dragFraction * dur).toLong())
                        dragging = false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val trackH = thickness.value.dp.toPx()
                val y = (size.height - trackH) / 2f
                val r = CornerRadius(trackH / 2f)
                val f = if (dragging) dragFraction else (position.positionMs().toFloat() / dur).coerceIn(0f, 1f)
                drawRoundRect(Color.White.copy(alpha = 0.24f), Offset(0f, y), Size(size.width, trackH), r)
                drawRoundRect(Color.White.copy(alpha = if (dragging) 0.98f else 0.86f), Offset(0f, y), Size(size.width * f, trackH), r)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = formatMochyTime(displayPosMs),
                color = Color.White.copy(alpha = 0.68f),
                fontFamily = MochyInterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "-${formatMochyTime(remainMs)}",
                color = Color.White.copy(alpha = 0.68f),
                fontFamily = MochyInterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MochyFlagshipTransportRow(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    layoutKey: String,
    compact: Boolean,
) {
    val scope = rememberCoroutineScope()
    val prevCycle = remember { MochySkipCycleState() }
    val nextCycle = remember { MochySkipCycleState() }
    val playH = if (compact) 36.dp else 44.dp
    val skipW = if (compact) 36.dp else 44.dp

    when (layoutKey) {
        "TEN_SECONDS", "QUEUE_REPEAT" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (layoutKey == "TEN_SECONDS") {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = "Back 10s",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !session.isPreview) { actions.onSeekBy(-10_000L) }
                            .padding(8.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !session.isPreview) { actions.onOpenQueue() }
                            .padding(8.dp),
                    )
                }
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !session.isPreview) {
                            scope.launch { prevCycle.step() }
                            actions.onPrevious()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MochyAnimatedSkipGlyph(prevCycle, backwards = true, color = Color.White, width = skipW * 0.78f, small = true)
                }
                Box(
                    Modifier
                        .size(if (compact) 62.dp else 72.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(enabled = !session.isPreview) { actions.onPlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    MochyAnimatedPlayGlyph(session.isPlaying, color = Color.Black, height = playH * 0.68f, small = true)
                }
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !session.isPreview) {
                            scope.launch { nextCycle.step() }
                            actions.onNext()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MochyAnimatedSkipGlyph(nextCycle, backwards = false, color = Color.White, width = skipW * 0.78f, small = true)
                }
                if (layoutKey == "TEN_SECONDS") {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10s",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !session.isPreview) { actions.onSeekBy(10_000L) }
                            .padding(8.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (session.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (session.repeatMode != Player.REPEAT_MODE_OFF) Color.White else Color.White.copy(alpha = 0.52f),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !session.isPreview) { actions.onCycleRepeat() }
                            .padding(8.dp),
                    )
                }
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !session.isPreview) {
                            scope.launch { prevCycle.step() }
                            actions.onPrevious()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MochyAnimatedSkipGlyph(prevCycle, backwards = true, color = Color.White, width = skipW, small = false)
                }
                Box(
                    Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !session.isPreview) { actions.onPlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    MochyAnimatedPlayGlyph(session.isPlaying, color = Color.White, height = playH, small = false)
                }
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !session.isPreview) {
                            scope.launch { nextCycle.step() }
                            actions.onNext()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MochyAnimatedSkipGlyph(nextCycle, backwards = false, color = Color.White, width = skipW, small = false)
                }
            }
        }
    }
}

private fun mochyRubberBand(over: Float, reach: Float): Float {
    val c = 0.55f
    val a = abs(over)
    val d = (a * c * reach) / (reach + c * a)
    return if (over < 0f) -d else d
}

@Composable
private fun MochyFlagshipBottomBar(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
) {
    val host = remember { runCatching { PlayerPlatform.host }.getOrNull() }
    val volumeState = host?.volume?.level?.collectAsStateWithLifecycle()
    val outputs = if (!session.isPreview && host != null) host.rememberAudioOutputs() else emptyList()
    val activeOutput = outputs.firstOrNull { it.isActive }
    val outputIcon = when (activeOutput?.kind) {
        AudioOutputKind.BLUETOOTH -> Icons.Rounded.Bluetooth
        AudioOutputKind.WIRED -> Icons.Rounded.Headphones
        AudioOutputKind.USB -> Icons.Rounded.Usb
        else -> Icons.Rounded.Speaker
    }
    val outputLabel = activeOutput?.name?.takeIf { it.isNotBlank() } ?: when (activeOutput?.kind) {
        AudioOutputKind.BLUETOOTH -> "Bluetooth"
        AudioOutputKind.WIRED -> "Wired"
        AudioOutputKind.USB -> "USB DAC"
        else -> "Speaker"
    }

    // Authentic Mochy AppleVolume: swell under finger + rubber-band stretch past ends + smooth glide
    val scope = rememberCoroutineScope()
    val held = remember { Animatable(0f) }
    val stretch = remember { mutableFloatStateOf(0f) }
    val line = remember { Animatable(volumeState?.value ?: 0.7f) }
    var draggingVol by remember { mutableStateOf(false) }
    val settleJob = remember { arrayOfNulls<Job>(1) }

    LaunchedEffect(volumeState?.value) {
        if (!draggingVol && volumeState != null) {
            line.animateTo(volumeState.value, spring(dampingRatio = 1f, stiffness = 400f))
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(session.isPreview) {
                    if (session.isPreview) return@pointerInput
                    val reach = 26.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var travelled = 0f
                        val first = awaitHorizontalTouchSlopOrCancellation(down.id) { ch, over ->
                            ch.consume()
                            travelled = over
                        } ?: return@awaitEachGesture
                        settleJob[0]?.cancel()
                        draggingVol = true
                        scope.launch { held.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 500f)) }
                        val track = (size.width - 56.dp.toPx()).coerceAtLeast(1f)
                        val start = line.value
                        fun apply() {
                            val raw = start + travelled / track
                            val clamped = raw.coerceIn(0f, 1f)
                            scope.launch { line.snapTo(clamped) }
                            host?.volume?.set(clamped)
                            val over = when {
                                raw > 1f -> (raw - 1f) * track
                                raw < 0f -> raw * track
                                else -> 0f
                            }
                            stretch.floatValue = mochyRubberBand(over, reach)
                        }
                        apply()
                        horizontalDrag(first.id) { ch ->
                            travelled += ch.positionChange().x
                            ch.consume()
                            apply()
                        }
                        draggingVol = false
                        val from = stretch.floatValue
                        settleJob[0] = scope.launch {
                            animate(from, 0f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f)) { v, _ ->
                                stretch.floatValue = v
                            }
                        }
                        scope.launch { held.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 380f)) }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeMute,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.62f + 0.38f * held.value.coerceIn(0f, 1f)),
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        val s = stretch.floatValue
                        translationX = minOf(s, 0f) * 0.45f
                        val pull = (abs(s) / 26.dp.toPx()).coerceIn(0f, 1f)
                        val g = 1f + 0.10f * held.value + if (s < 0f) 0.12f * pull else 0f
                        scaleX = g; scaleY = g
                    },
            )
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                val h = held.value.coerceIn(0f, 1.2f)
                val s = stretch.floatValue
                val reach = 26.dp.toPx()
                val pull = (abs(s) / reach).coerceIn(0f, 1f)
                val cy = size.height / 2f
                val left = minOf(s, 0f)
                val right = size.width + maxOf(s, 0f)
                val thickness = (6.5.dp.toPx() + 5.5.dp.toPx() * h) * (1f - 0.18f * pull)
                val r = CornerRadius(thickness / 2f)
                val top = cy - thickness / 2f
                drawRoundRect(Color.White.copy(alpha = 0.22f + 0.08f * h), Offset(left, top), Size(right - left, thickness), r)
                val filled = (right - left) * line.value.coerceIn(0f, 1f)
                if (filled > 0.5f) {
                    drawRoundRect(Color.White, Offset(left, top), Size(filled.coerceAtLeast(thickness), thickness), r)
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.62f + 0.38f * held.value.coerceIn(0f, 1f)),
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        val s = stretch.floatValue
                        translationX = maxOf(s, 0f) * 0.45f
                        val pull = (abs(s) / 26.dp.toPx()).coerceIn(0f, 1f)
                        val g = 1f + 0.10f * held.value + if (s > 0f) 0.12f * pull else 0f
                        scaleX = g; scaleY = g
                    },
            )
        }

        // Mochy FlagshipBottomBar: Output pill on left, grouped PagesPill (Lyrics | Queue) on right
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.11f))
                    .clickable(onClick = actions.onOpenAudioOutput)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(outputIcon, contentDescription = outputLabel, tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(14.dp))
                Text(
                    text = outputLabel,
                    color = Color.White,
                    fontFamily = MochyInterFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            // Grouped PagesPill matching Mochy-Music's exact dual pill
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.11f))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = actions.onOpenLyrics)
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Subtitles, "Lyrics", tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(13.5.dp))
                    Text(tr("Lyrics", "Lirik"), color = Color.White, fontFamily = MochyInterFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.width(1.dp).height(14.dp).background(Color.White.copy(alpha = 0.16f)))
                Row(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = actions.onOpenQueue)
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(13.5.dp))
                    Text(tr("Queue", "Antrean"), color = Color.White, fontFamily = MochyInterFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =================================================================================================
// 2. MOCHY TURNTABLE PLAYER (Exact procedural vinyl + IK metallic tonearm + lifted soft shadow)
// =================================================================================================

private val VinylTrackGaps = floatArrayOf(0.665f, 0.745f, 0.83f, 0.905f)
private val VinylBlack = Color(0xFF09090A)

// Exact Mochy TurntableArt constants
private const val ArmLength = 0.876f
private const val ArmHeadBend = 27f
private const val ArmHeadLength = 0.145f
private const val ArmStylusAlong = 0.115f
private const val PivotX = 0.895f
private const val PivotY = 0.125f
private const val RecordX = 0.162f
private const val RecordY = 0.703f
private const val RecordDiameter = 1.406f
private const val RecordRadius = RecordDiameter / 2f
private const val RecordArt = 0.526f

private fun rad(degrees: Float) = Math.toRadians(degrees.toDouble()).toFloat()
private fun deg(radians: Float) = Math.toDegrees(radians.toDouble()).toFloat()

private val StylusReach = hypot(
    ArmLength + ArmStylusAlong * cos(rad(ArmHeadBend)),
    ArmStylusAlong * sin(rad(ArmHeadBend)),
)
private val StylusDegrees = deg(
    atan2(
        ArmStylusAlong * sin(rad(ArmHeadBend)),
        ArmLength + ArmStylusAlong * cos(rad(ArmHeadBend)),
    ),
)

private fun tubeDegreesFor(fraction: Float): Float {
    val vx = RecordX - PivotX
    val vy = RecordY - PivotY
    val v = hypot(vx, vy)
    val r = fraction * RecordRadius
    val turn = acos(((StylusReach * StylusReach + v * v - r * r) / (2f * StylusReach * v)).coerceIn(-1f, 1f))
    return deg(atan2(vy, vx)) - deg(turn) - StylusDegrees
}

private val StartDegrees = tubeDegreesFor(0.94f)
private val EndDegrees = tubeDegreesFor(RecordArt + 0.075f)

private val Aluminium = arrayOf(
    0.00f to Color(0xFF55585C), 0.10f to Color(0xFF6F7277), 0.30f to Color(0xFF8B8E93),
    0.52f to Color(0xFFA3A6AA), 0.66f to Color(0xFFBDC0C3), 0.76f to Color(0xFFD6D8DB),
    0.84f to Color(0xFFC3C5C8), 0.93f to Color(0xFF919498), 1.00f to Color(0xFF606368),
)
private val Anodised = arrayOf(
    0.00f to Color(0xFF09090A), 0.40f to Color(0xFF161618), 0.68f to Color(0xFF26272A),
    0.80f to Color(0xFF3A3B3F), 0.90f to Color(0xFF242528), 1.00f to Color(0xFF0F0F11),
)
private val FingerLift = arrayOf(
    0.00f to Color(0xFF3C3E42), 0.55f to Color(0xFF7A7D82), 0.75f to Color(0xFFA9ACB0), 1.00f to Color(0xFF55585C),
)

private class ArmFinish(val faceLit: Color, val faceShade: Color, val side: Color)
private val MatteFinish = ArmFinish(Color(0xFF2B2C2F), Color(0xFF18191B), Color(0xFF0C0C0E))
private val CapFinish = ArmFinish(Color(0xFF303135), Color(0xFF1B1C1E), Color(0xFF0D0D0F))
private val ShellFinish = ArmFinish(Color(0xFF34353A), Color(0xFF1F2023), Color(0xFF111113))

private fun vinylHash(i: Int): Float {
    val s = sin(i * 12.9898f + 78.233f) * 43758.547f
    return s - floor(s)
}

private fun vinylSheen(center: Offset, peak: Float, power: Double, floorVal: Float = 0f): Brush {
    val steps = 120
    val stops = Array(steps + 1) { i ->
        val f = i / steps.toFloat()
        val c = abs(cos(f * 2.0 * Math.PI)).pow(power).toFloat()
        f to Color.White.copy(alpha = floorVal + (peak - floorVal) * c)
    }
    return Brush.sweepGradient(*stops, center = center)
}

private fun vinylGrooveBands(center: Offset, radius: Float, from: Float, to: Float, bandPx: Float): Brush {
    val n = ((to - from) * radius / bandPx).toInt().coerceIn(12, 160)
    val stops = ArrayList<Pair<Float, Color>>(n + 3)
    stops += 0f to Color.Transparent
    for (i in 0..n) {
        val fine = vinylHash(i)
        val slow = 0.5f + 0.5f * sin(i * 0.23f + 1.7f * sin(i * 0.043f))
        val dark = (0.04f + 0.18f * fine * fine + 0.14f * slow).coerceAtMost(0.4f)
        stops += (from + (to - from) * i / n) to Color.Black.copy(alpha = dark)
    }
    stops += 1f to Color.Transparent
    return Brush.radialGradient(*stops.toTypedArray(), center = center, radius = radius.coerceAtLeast(1f))
}

fun DrawScope.drawMochyVinyl(center: Offset, radius: Float, labelFrac: Float) {
    if (!radius.isFinite() || radius <= 2f) return
    val runOut = (labelFrac + 0.055f).coerceAtMost(0.93f)
    val rimIn = 0.972f
    drawCircle(VinylBlack, radius, center)
    val bandR = (runOut + rimIn) / 2f * radius
    val bandW = ((rimIn - runOut) * radius).coerceAtLeast(1f)
    val band = Stroke(width = bandW)
    drawCircle(vinylSheen(center, 0.20f, 5.0, 0.012f), bandR, center, style = band)
    drawCircle(vinylGrooveBands(center, radius, runOut, rimIn, 2.4.dp.toPx()), bandR, center, style = band)
    val fineStep = max(3f, 2.6.dp.toPx())
    val fineStart = runOut * radius
    val fineEnd = rimIn * radius
    var r = fineStart
    val fineStroke = Stroke(width = max(1f, 0.75.dp.toPx()))
    val fineColor = Color.Black.copy(alpha = 0.14f)
    while (r < fineEnd) {
        drawCircle(fineColor, r, center, style = fineStroke)
        r += fineStep
    }
    val gap = max(1.5f, radius * 0.0045f)
    for (g in VinylTrackGaps) {
        if (g < runOut + 0.02f || g > rimIn - 0.01f) continue
        drawCircle(Color.Black.copy(alpha = 0.42f), g * radius, center, style = Stroke(gap))
        drawCircle(vinylSheen(center, 0.16f, 140.0), g * radius, center, style = Stroke(gap * 0.55f))
    }
    drawCircle(vinylSheen(center, 0.06f, 90.0), (labelFrac + runOut) / 2f * radius, center, style = Stroke(((runOut - labelFrac) * radius).coerceAtLeast(0.5f)))
    drawCircle(vinylSheen(center, 0.07f, 5.0), (rimIn + 1f) / 2f * radius, center, style = Stroke(((1f - rimIn) * radius).coerceAtLeast(0.5f)))
    drawCircle(vinylSheen(center, 0.32f, 12.0, 0.04f), radius * 0.991f, center, style = Stroke(max(1f, radius * 0.0035f)))
}

private fun DrawScope.drawArmBaseSlab(u: Float) {
    val left = (0.885f - 0.1f) * u
    val top = 0.02f * u
    val width = 0.2f * u
    val height = 0.38f * u
    val round = 0.1f * u
    for (i in 1..4) {
        val grow = u * 0.007f * i
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.08f),
            topLeft = Offset(left - grow + u * 0.008f, top - grow + u * 0.018f),
            size = Size(width + grow * 2f, height + grow * 2f),
            cornerRadius = CornerRadius(round + grow),
        )
    }
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF1A1B1E), Color(0xFF0F1012), Color(0xFF0A0B0C)), Offset(left, top), Offset(left + width, top + height)),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(round),
    )
    val hair = max(1f, u * 0.0016f)
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.025f), Color.Transparent), Offset(left, top), Offset(left + width, top + height * 0.6f)),
        topLeft = Offset(left + hair / 2f, top + hair / 2f),
        size = Size(width - hair, height - hair),
        cornerRadius = CornerRadius(round),
        style = Stroke(hair),
    )
}

private fun DrawScope.armCylinder(from: Float, to: Float, half: Float, stops: Array<Pair<Float, Color>>, silhouette: Boolean, round: Float = 0f) {
    drawRoundRect(
        brush = if (silhouette) SolidColor(Color.Black) else Brush.verticalGradient(*stops, startY = -half, endY = half),
        topLeft = Offset(from, -half),
        size = Size(to - from, half * 2f),
        cornerRadius = CornerRadius(round),
    )
}

private fun DrawScope.armBox(left: Float, top: Float, right: Float, bottom: Float, corner: Float, depth: Float, finish: ArmFinish, silhouette: Boolean, hair: Float) {
    val radius = CornerRadius(corner)
    if (silhouette) {
        drawRoundRect(Color.Black, Offset(left, top), Size(right - left, bottom - top), radius)
        return
    }
    drawRoundRect(finish.side, Offset(left, top), Size(right - left, bottom - top), radius)
    val faceTopLeft = Offset(left, top + depth)
    val faceSize = Size(right - left - depth, bottom - top - depth)
    drawRoundRect(
        brush = Brush.linearGradient(listOf(finish.faceLit, finish.faceShade), Offset(left, bottom), Offset(right, top)),
        topLeft = faceTopLeft,
        size = faceSize,
        cornerRadius = radius,
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f), Color.Transparent), Offset(left, bottom), Offset(right - depth, top + depth)),
        topLeft = faceTopLeft + Offset(hair / 2f, hair / 2f),
        size = Size(faceSize.width - hair, faceSize.height - hair),
        cornerRadius = radius,
        style = Stroke(hair),
    )
}

private fun DrawScope.drawMochyTonearmExact(pivot: Offset, degrees: Float, u: Float, silhouette: Boolean) {
    val hair = max(1f, u * 0.0014f)
    withTransform({
        translate(pivot.x, pivot.y)
        rotate(degrees, Offset.Zero)
    }) {
        val tubeHalf = 0.0145f * u
        val tubeFrom = 0.09f * u
        val tubeTo = (ArmLength - 0.05f) * u
        armCylinder(tubeFrom, tubeTo, tubeHalf, Aluminium, silhouette)
        if (!silhouette) {
            val ao = 0.022f * u
            drawRect(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.55f), 1f to Color.Transparent, startX = 0.1f * u, endX = 0.1f * u + ao), Offset(0.1f * u, -tubeHalf), Size(ao, tubeHalf * 2f))
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.5f), startX = tubeTo - ao, endX = tubeTo), Offset(tubeTo - ao, -tubeHalf), Size(ao, tubeHalf * 2f))
        }
        armCylinder((ArmLength - 0.055f) * u, (ArmLength + 0.004f) * u, 0.0175f * u, Anodised, silhouette, round = 0.003f * u)
        armCylinder(0.034f * u, 0.1f * u, 0.0188f * u, Anodised, silhouette, round = 0.003f * u)
        if (!silhouette) {
            for (x in floatArrayOf((ArmLength - 0.055f) * u, 0.1f * u)) {
                drawLine(Color.White.copy(alpha = 0.16f), Offset(x, -0.016f * u), Offset(x, 0.017f * u), strokeWidth = hair)
            }
        }
        armBox(-0.052f * u, -0.058f * u, 0.042f * u, 0.088f * u, corner = 0.012f * u, depth = 0.011f * u, MatteFinish, silhouette, hair)
        if (!silhouette) {
            drawLine(Color.Black.copy(alpha = 0.55f), Offset(-0.006f * u, -0.046f * u), Offset(-0.006f * u, 0.086f * u), strokeWidth = hair * 1.4f)
            drawLine(Color.White.copy(alpha = 0.07f), Offset(-0.009f * u, -0.046f * u), Offset(-0.009f * u, 0.086f * u), strokeWidth = hair)
        }
        armBox(-0.1f * u, -0.026f * u, -0.04f * u, 0.058f * u, corner = 0.01f * u, depth = 0.008f * u, CapFinish, silhouette, hair)
        if (!silhouette) {
            for (k in 1..3) {
                val x = (-0.092f + k * 0.012f) * u
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(x, -0.016f * u), Offset(x, 0.054f * u), strokeWidth = hair)
            }
        }
        withTransform({
            translate(ArmLength * u, 0f)
            rotate(ArmHeadBend, Offset.Zero)
        }) {
            drawLine(
                brush = if (silhouette) SolidColor(Color.Black) else Brush.linearGradient(*FingerLift, start = Offset(0.106f * u, 0f), end = Offset(0.132f * u, 0f)),
                start = Offset(0.112f * u, -0.024f * u),
                end = Offset(0.127f * u, -0.067f * u),
                strokeWidth = 0.0105f * u,
                cap = StrokeCap.Round,
            )
            armBox(-0.014f * u, -0.032f * u, ArmHeadLength * u, 0.032f * u, corner = 0.009f * u, depth = 0.008f * u, ShellFinish, silhouette, hair)
            if (!silhouette) {
                drawLine(Color.Black.copy(alpha = 0.5f), Offset(0.014f * u, -0.022f * u), Offset(0.014f * u, 0.03f * u), strokeWidth = hair)
                drawLine(Color.Black.copy(alpha = 0.6f), Offset(0.126f * u, 0.008f * u), Offset(0.126f * u, 0.026f * u), strokeWidth = hair * 1.6f)
            }
        }
    }
}

private const val TurntableArcRadius = 1.03f
private const val TurntableLabelGapDegrees = 5.5f

private fun unitVec(degrees: Float): Offset {
    val r = rad(degrees)
    return Offset(cos(r), sin(r))
}

private fun DrawScope.drawMochyTimeArc(
    pivot: Offset,
    degrees: Float,
    w: Float,
    alpha: Float,
    grow: Float,
    positionMs: Long,
    durationMs: Long,
    scrubbing: Boolean,
    measurer: androidx.compose.ui.text.TextMeasurer,
    labelStyle: TextStyle,
) {
    if (alpha <= 0.002f || !w.isFinite() || w <= 2f) return
    val radius = w * TurntableArcRadius
    if (!radius.isFinite() || radius <= 2f || size.width <= 1f || size.height <= 1f) return
    val stroke = (if (scrubbing) 6.dp else 5.dp).toPx()
    val topLeft = pivot - Offset(radius, radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val start = StartDegrees + StylusDegrees
    val totalSpan = EndDegrees - StartDegrees
    val reach = totalSpan * grow.coerceIn(0f, 1f)
    drawArc(
        color = Color.White.copy(alpha = 0.32f * alpha),
        startAngle = start,
        sweepAngle = if (reach >= 0f) reach.coerceAtLeast(0.01f) else reach.coerceAtMost(-0.01f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Round),
    )
    val progSweep = (degrees - StartDegrees)
    val clampedSweep = if (totalSpan >= 0f) {
        progSweep.coerceIn(0.01f, reach.coerceAtLeast(0.01f))
    } else {
        progSweep.coerceIn(reach.coerceAtMost(-0.01f), -0.01f)
    }
    drawArc(
        color = Color.White.copy(alpha = alpha),
        startAngle = start,
        sweepAngle = clampedSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Round),
    )
    if (durationMs <= 1000L) return
    drawMochyArcTimeLabel(formatMochyTime(positionMs), pivot, start - TurntableLabelGapDegrees, radius, alpha, measurer, labelStyle)
    val endAlpha = alpha * ((grow - 0.7f) / 0.3f).coerceIn(0f, 1f)
    if (endAlpha > 0.001f) {
        drawMochyArcTimeLabel(formatMochyTime(durationMs), pivot, EndDegrees + StylusDegrees + TurntableLabelGapDegrees, radius, endAlpha, measurer, labelStyle)
    }
}

private fun DrawScope.drawMochyArcTimeLabel(
    text: String,
    pivot: Offset,
    degrees: Float,
    radius: Float,
    alpha: Float,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: TextStyle,
) {
    if (!radius.isFinite() || radius <= 2f || size.width <= 1f || size.height <= 1f) return
    runCatching {
        val layout = measurer.measure(text, style.copy(color = style.color.copy(alpha = alpha)))
        val at = pivot + unitVec(degrees) * radius
        rotate(degrees - 90f, at) {
            drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
        }
    }
}

@Composable
private fun TurntableVinylDisc(
    parentWidthPx: Float,
    parentHeightPx: Float,
    center: Offset,
    radius: Float,
    labelFrac: Float,
    labelSizeDp: Dp,
    artUrl: String?,
    spinAngle: () -> Float,
    slideOffsetPx: () -> Float,
    density: androidx.compose.ui.unit.Density,
) {
    if (!radius.isFinite() || radius <= 2f || labelSizeDp <= 0.dp) return
    val boxSizePx = radius * 2f * 1.18f
    val boxSizeDp = with(density) { boxSizePx.toDp() }
    if (boxSizeDp <= 1.dp) return
    val labelFracSafe = labelFrac
    Box(
        modifier = Modifier
            .requiredSize(boxSizeDp)
            .graphicsLayer {
                translationX = (center.x - parentWidthPx / 2f) + slideOffsetPx()
                translationY = center.y - parentHeightPx / 2f
            },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val shadowCenter = Offset(c.x, c.y + radius * 0.035f)
                    val shadowR = (radius * 1.09f).coerceAtLeast(1f)
                    val shadowBrush = Brush.radialGradient(
                        0.86f to Color.Black.copy(alpha = 0.55f),
                        1.00f to Color.Transparent,
                        center = shadowCenter,
                        radius = shadowR,
                    )
                    val runOut = (labelFracSafe + 0.055f).coerceAtMost(0.93f)
                    val rimIn = 0.972f
                    val bandR = (runOut + rimIn) / 2f * radius
                    val bandW = ((rimIn - runOut) * radius).coerceAtLeast(1f)
                    val band = Stroke(width = bandW)
                    val sheenMain = vinylSheen(c, 0.20f, 5.0, 0.012f)
                    val grooves = vinylGrooveBands(c, radius, runOut, rimIn, 2.4.dp.toPx())
                    val sheenGap = vinylSheen(c, 0.16f, 140.0)
                    val sheenInner = vinylSheen(c, 0.06f, 90.0)
                    val sheenOuter = vinylSheen(c, 0.07f, 5.0)
                    val sheenRim = vinylSheen(c, 0.32f, 12.0, 0.04f)
                    val fineStep = max(3f, 2.6.dp.toPx())
                    val fineStart = runOut * radius
                    val fineEnd = rimIn * radius
                    val fineStroke = Stroke(width = max(1f, 0.75.dp.toPx()))
                    val fineColor = Color.Black.copy(alpha = 0.14f)
                    val gap = max(1.5f, radius * 0.0045f)
                    val innerR = (labelFracSafe + runOut) / 2f * radius
                    val innerStroke = Stroke(((runOut - labelFracSafe) * radius).coerceAtLeast(0.5f))
                    val outerR = (rimIn + 1f) / 2f * radius
                    val outerStroke = Stroke(((1f - rimIn) * radius).coerceAtLeast(0.5f))
                    val rimStroke = Stroke(max(1f, radius * 0.0035f))
                    onDrawBehind {
                        if (size.width <= 1f || size.height <= 1f || !radius.isFinite() || radius <= 2f) return@onDrawBehind
                        drawCircle(brush = shadowBrush, radius = shadowR, center = shadowCenter)
                        drawCircle(VinylBlack, radius, c)
                        drawCircle(sheenMain, bandR, c, style = band)
                        drawCircle(grooves, bandR, c, style = band)
                        var r = fineStart
                        while (r < fineEnd) {
                            drawCircle(fineColor, r, c, style = fineStroke)
                            r += fineStep
                        }
                        for (g in VinylTrackGaps) {
                            if (g < runOut + 0.02f || g > rimIn - 0.01f) continue
                            drawCircle(Color.Black.copy(alpha = 0.42f), g * radius, c, style = Stroke(gap))
                            drawCircle(sheenGap, g * radius, c, style = Stroke(gap * 0.55f))
                        }
                        drawCircle(sheenInner, innerR, c, style = innerStroke)
                        drawCircle(sheenOuter, outerR, c, style = outerStroke)
                        drawCircle(sheenRim, radius * 0.991f, c, style = rimStroke)
                    }
                },
        )
        Box(
            modifier = Modifier
                .size(labelSizeDp)
                .graphicsLayer {
                    rotationZ = spinAngle()
                    clip = true
                    shape = CircleShape
                }
                .background(Color(0xFF202024))
                .border(1.2.dp, Color.Black.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!artUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .size((labelSizeDp * 0.088f).coerceAtLeast(1.dp))
                    .clip(CircleShape)
                    .background(Color(0xFF0A0A0C))
                    .border(0.8.dp, Color.White.copy(alpha = 0.20f), CircleShape),
            )
        }
    }
}

@Composable
fun MochyTurntableStyle(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    actions: MochyPlayerActions,
    modifier: Modifier = Modifier,
) {
    val bgKey by SpotifyModState.mochyFlagshipBg.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer(cacheSize = 24)
    val arcLabelStyle = remember {
        TextStyle(
            fontFamily = MochyInterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = Color.White,
        )
    }
    var menuOpen by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val lifted = remember { Animatable(0f) }
    val peekAlpha = remember { Animatable(0f) }
    val peekGrow = remember { Animatable(0f) }
    val armAngle = remember { Animatable(StartDegrees) }

    // Full-vinyl horizontal carousel state (moves entire black CD + shadow + label together!)
    val carouselOffsetPx = remember { Animatable(0f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var lastSongId by remember { mutableStateOf(session.song.videoId) }
    var lastArtUrl by remember { mutableStateOf(session.song.thumbnailUrl) }
    var lastQueueIndex by remember { mutableIntStateOf(session.queueIndex) }
    var outgoingArtUrl by remember { mutableStateOf<String?>(null) }
    var slideDir by remember { mutableFloatStateOf(-1f) } // -1 = next (exits left, enters right), +1 = prev
    var suppressNextAutoSlide by remember { mutableStateOf(false) }
    var pendingArtUrl by remember { mutableStateOf<String?>(null) }
    var pendingSongId by remember { mutableStateOf<String?>(null) }

    val prevSong = if (session.queueIndex > 0) session.queue.getOrNull(session.queueIndex - 1) else null
    val nextSong = if (session.queueIndex in 0 until session.queue.lastIndex) session.queue.getOrNull(session.queueIndex + 1) else null

    // Safety reset if a swipe-committed track change never lands
    LaunchedEffect(pendingSongId) {
        if (pendingSongId != null) {
            delay(700L)
            pendingSongId = null
            pendingArtUrl = null
        }
    }

    // Auto-peek the curved time arc on song change / playback start (exact Mochy TurntableArm)
    LaunchedEffect(session.song.videoId, session.isPlaying, session.isPreview) {
        if (session.isPreview) {
            peekAlpha.snapTo(0.85f)
            peekGrow.snapTo(1f)
            return@LaunchedEffect
        }
        if (session.isPlaying && !scrubbing) {
            peekGrow.snapTo(0f)
            launch { peekAlpha.animateTo(1f, tween(240)) }
            launch { peekGrow.animateTo(1f, tween(760, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))) }
            delay(3_000L)
            if (!scrubbing) {
                peekAlpha.animateTo(0f, tween(420))
            }
        }
    }

    val spinAngle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(session.isPlaying, scrubbing) {
        if (!session.isPlaying || scrubbing) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    spinAngle.floatValue = (spinAngle.floatValue + dt * 48f) % 360f
                }
                last = now
            }
        }
    }

    val density = LocalDensity.current
    val shadowBlur = if (session.isPreview) {
        null
    } else {
        remember(density) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                with(density) { BlurEffect(5.dp.toPx(), 5.dp.toPx(), TileMode.Clamp) }
            } else null
        }
    }

    val dur = session.safeDurationMs
    var pendingSeekFrac by remember { mutableStateOf(-1f) }
    LaunchedEffect(pendingSeekFrac) {
        if (pendingSeekFrac >= 0f) {
            delay(420L)
            pendingSeekFrac = -1f
        }
    }
    val curPosMs by remember(position) { derivedStateOf { position.positionMs() } }
    val playedSec by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    val shownTimeMs = when {
        scrubbing -> (scrubFraction * dur).toLong()
        pendingSeekFrac >= 0f -> (pendingSeekFrac * dur).toLong()
        else -> playedSec * 1000L
    }
    val codecBadge = remember(session.outputFormatSummary) { extractMochyCodecBadge(session.outputFormatSummary) }

    // Smoothly follow track position; spring on large jumps (song change/seek), snap on small ticks
    LaunchedEffect(curPosMs, dur, scrubbing, pendingSeekFrac) {
        if (scrubbing || pendingSeekFrac >= 0f) return@LaunchedEffect
        val target = StartDegrees + (EndDegrees - StartDegrees) * (curPosMs.toFloat() / dur).coerceIn(0f, 1f)
        if (abs(target - armAngle.value) > 1.5f) {
            armAngle.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 120f))
        } else if (!armAngle.isRunning) {
            armAngle.snapTo(target)
        }
    }

    fun isOnTurntableArm(p: Offset, pivot: Offset, degrees: Float, u: Float, slop: Float): Boolean {
        val ux = cos(rad(degrees))
        val uy = sin(rad(degrees))
        val jointX = pivot.x + ux * (u * ArmLength)
        val jointY = pivot.y + uy * (u * ArmLength)
        val headX = jointX + cos(rad(degrees + ArmHeadBend)) * (u * ArmHeadLength * 0.5f)
        val headY = jointY + sin(rad(degrees + ArmHeadBend)) * (u * ArmHeadLength * 0.5f)
        if (hypot(p.x - headX, p.y - headY) < u * ArmHeadLength * 0.5f + slop * 0.85f) return true
        val rx = p.x - pivot.x
        val ry = p.y - pivot.y
        val along = rx * ux + ry * uy
        if (along < u * 0.08f || along > u * (ArmLength + 0.06f)) return false
        return abs(ry * ux - rx * uy) < slop
    }

    Box(modifier = modifier.fillMaxSize()) {
        MochyBackdrop(
            artworkUrl = session.song.thumbnailUrl,
            tones = tones,
            styleKey = bgKey,
            animate = session.isPlaying,
            modifier = Modifier.fillMaxSize(),
        )

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val isWide = maxWidth > maxHeight
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }
            val u = if (isWide) hPx * 0.92f else wPx
            val vinylRadius = if (isWide) u * 0.62f else u * RecordRadius
            val vinylCenter = if (isWide) Offset(u * 0.24f, hPx * 0.50f) else Offset(u * RecordX, u * RecordY)
            val pivot = if (isWide) Offset(u * 0.92f, hPx * 0.14f) else Offset(u * PivotX, u * PivotY)
            val labelFrac = RecordArt
            val labelSizeDp = with(density) { (vinylRadius * 2f * labelFrac).toDp() }
            // Exact Mochy DiscCoverStack spacing so full vinyl clears viewport completely
            val discSpacingPx = max(wPx - vinylCenter.x + vinylRadius, vinylCenter.x + vinylRadius) + wPx * 0.08f

            // Programmatic track changes (Next/Prev buttons or auto-advance) also slide the entire black vinyl CD
            LaunchedEffect(session.song.videoId, discSpacingPx) {
                if (session.song.videoId == lastSongId) return@LaunchedEffect
                if (suppressNextAutoSlide) {
                    suppressNextAutoSlide = false
                    pendingArtUrl = null
                    pendingSongId = null
                    lastSongId = session.song.videoId
                    lastArtUrl = session.song.thumbnailUrl
                    lastQueueIndex = session.queueIndex
                    return@LaunchedEffect
                }
                val dir = when {
                    lastQueueIndex >= 0 && session.queueIndex >= 0 && session.queueIndex < lastQueueIndex -> 1f
                    else -> -1f
                }
                outgoingArtUrl = lastArtUrl
                slideDir = dir
                lastSongId = session.song.videoId
                lastArtUrl = session.song.thumbnailUrl
                lastQueueIndex = session.queueIndex
                carouselOffsetPx.snapTo(-dir * discSpacingPx)
                carouselOffsetPx.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 210f))
                outgoingArtUrl = null
            }

            val hostView = LocalView.current
            val edgeWPx = with(density) { 48.dp.toPx().toInt() }
            val maxExclH = with(density) { 196.dp.toPx().toInt() }
            val exclMid = ((vinylCenter.y + vinylRadius * 0.20f).toInt()).coerceAtLeast(0)
            val exclHalf = minOf((vinylRadius * 0.35f).toInt(), maxExclH / 2)
            val exclTop = (exclMid - exclHalf).coerceAtLeast(0)
            val exclBot = (exclMid + exclHalf).coerceAtMost(hPx.toInt().coerceAtLeast(exclTop))
            val exclRight = (wPx.toInt() - edgeWPx).coerceAtLeast(0)
            androidx.compose.runtime.DisposableEffect(session.isPreview, isWide, hostView, exclTop, exclBot, exclRight) {
                if (!session.isPreview && !isWide && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val safeW = wPx.toInt().coerceAtLeast(0)
                    val safeEdge = minOf(edgeWPx, safeW).coerceAtLeast(0)
                    val safeRight = exclRight.coerceIn(0, safeW)
                    runCatching {
                        hostView.systemGestureExclusionRects = listOf(
                            android.graphics.Rect(0, exclTop, safeEdge, exclBot),
                            android.graphics.Rect(safeRight, exclTop, safeW, exclBot),
                        )
                    }
                }
                onDispose {
                    if (!session.isPreview && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        runCatching { hostView.systemGestureExclusionRects = emptyList() }
                    }
                }
            }

            val gestureGuard = LocalMochyGestureGuard.current
            val latestSession by androidx.compose.runtime.rememberUpdatedState(session)
            val latestActions by androidx.compose.runtime.rememberUpdatedState(actions)
            val latestPrevSong by androidx.compose.runtime.rememberUpdatedState(prevSong)
            val latestNextSong by androidx.compose.runtime.rememberUpdatedState(nextSong)
            val latestDur by androidx.compose.runtime.rememberUpdatedState(dur)
            val latestMenuOpen by androidx.compose.runtime.rememberUpdatedState(menuOpen)

            val totalCarouselOffset by remember { derivedStateOf { dragOffsetPx + carouselOffsetPx.value } }
            val showDragNext by remember { derivedStateOf { outgoingArtUrl == null && totalCarouselOffset < -0.5f } }
            val showDragPrev by remember { derivedStateOf { outgoingArtUrl == null && totalCarouselOffset > 0.5f } }

            var pillsRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var menuBtnRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var boxOrigin by remember { mutableStateOf(Offset.Zero) }
            val latestPillsRect by androidx.compose.runtime.rememberUpdatedState(pillsRect)
            val latestMenuBtnRect by androidx.compose.runtime.rememberUpdatedState(menuBtnRect)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            boxOrigin = coords.boundsInRoot().topLeft
                        }
                    }
                    .then(
                        if (session.isPreview) {
                            Modifier
                        } else {
                            Modifier.pointerInput(isWide, u, pivot, vinylCenter, vinylRadius, discSpacingPx, wPx, hPx, gestureGuard) {
                                val grabPx = 46.dp.toPx()
                                val arcBandPx = 54.dp.toPx() // 108.dp wide generous curved hitbox
                                val bottomControlZonePx = 112.dp.toPx()
                                val controlPad = 16.dp.toPx()
                                val slop = viewConfiguration.touchSlop
                                val arcStart = StartDegrees + StylusDegrees
                                val arcEnd = EndDegrees + StylusDegrees
                                val arcMin = minOf(arcStart, arcEnd) - 18f
                                val arcMax = maxOf(arcStart, arcEnd) + 18f

                        awaitEachGesture {
                            if (latestSession.isPreview || latestMenuOpen) return@awaitEachGesture
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

                            // Never steal touches from Love / Prev / Play / Next pills or menu chevron!
                            val pRect = latestPillsRect
                            if (pRect != null && pRect.inflate(controlPad).contains(down.position)) {
                                return@awaitEachGesture
                            }
                            val mRect = latestMenuBtnRect
                            if (mRect != null && mRect.inflate(controlPad).contains(down.position)) {
                                return@awaitEachGesture
                            }

                            val dPivot = hypot(down.position.x - pivot.x, down.position.y - pivot.y)
                            val touchDeg = deg(atan2(down.position.y - pivot.y, down.position.x - pivot.x))
                            val onArm = isOnTurntableArm(down.position, pivot, armAngle.value, u, grabPx)
                            val onArc = abs(dPivot - u * TurntableArcRadius) < arcBandPx &&
                                touchDeg in arcMin..arcMax

                            if (onArm || onArc) {
                                // Dedicated timeline scrubber: immediately consume so nothing else can steal the gesture
                                down.consume()
                                gestureGuard?.begin()
                                try {
                                    scrubbing = true
                                    pendingSeekFrac = -1f
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch { armAngle.stop() }
                                    scope.launch { lifted.animateTo(1f, tween(180)) }
                                    scope.launch {
                                        peekGrow.snapTo(1f)
                                        peekAlpha.animateTo(1f, tween(180))
                                    }
                                    var lastTick = -1L
                                    val grabbedOffset = if (onArm) armAngle.value - touchDeg else 0f
                                    val span = (EndDegrees - StartDegrees).takeIf { abs(it) > 0.01f } ?: 1f

                                    fun applyDegrees(raw: Float) {
                                        val next = raw.coerceIn(minOf(StartDegrees, EndDegrees), maxOf(StartDegrees, EndDegrees))
                                        val f = ((next - StartDegrees) / span).coerceIn(0f, 1f)
                                        scrubFraction = f
                                        scope.launch { armAngle.snapTo(next) }
                                        val tick = ((f * latestDur) / 10_000L).toLong()
                                        if (tick != lastTick) {
                                            if (lastTick >= 0L) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            lastTick = tick
                                        }
                                    }

                                    if (onArc) {
                                        applyDegrees(touchDeg - StylusDegrees)
                                    } else {
                                        scrubFraction = ((armAngle.value - StartDegrees) / span).coerceIn(0f, 1f)
                                    }

                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        ch.consume()
                                        if (!ch.pressed) break
                                        val curDeg = deg(atan2(ch.position.y - pivot.y, ch.position.x - pivot.x))
                                        val raw = if (onArm) curDeg + grabbedOffset else curDeg - StylusDegrees
                                        applyDegrees(raw)
                                    }
                                    pendingSeekFrac = scrubFraction
                                    latestActions.onSeekTo((scrubFraction * latestDur).toLong())
                                } finally {
                                    scrubbing = false
                                    gestureGuard?.end()
                                    scope.launch {
                                        delay(450L)
                                        lifted.animateTo(0f, tween(320))
                                        delay(1_350L)
                                        if (!scrubbing) peekAlpha.animateTo(0f, tween(420))
                                    }
                                }
                            } else {
                                // Full-vinyl horizontal carousel swipe anywhere outside timeline arc/arm, pills, and bottom card deck
                                if (down.position.y > hPx - bottomControlZonePx) return@awaitEachGesture
                                val tracker = VelocityTracker()
                                tracker.addPosition(down.uptimeMillis, down.position)
                                var dragging = false
                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                                    if (!ch.pressed) return@awaitEachGesture
                                    val delta = ch.position - down.position
                                    if (delta.getDistance() < slop) continue
                                    if (abs(delta.x) <= abs(delta.y) * 1.15f) return@awaitEachGesture
                                    ch.consume()
                                    tracker.addPosition(ch.uptimeMillis, ch.position)
                                    dragging = true
                                    break
                                }
                                if (!dragging) return@awaitEachGesture

                                gestureGuard?.begin()
                                try {
                                    val s = latestSession
                                    scope.launch { carouselOffsetPx.stop() }
                                    dragOffsetPx = 0f
                                    var prevX = down.position.x
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        ch.consume()
                                        if (!ch.pressed) break
                                        tracker.addPosition(ch.uptimeMillis, ch.position)
                                        val dx = ch.position.x - prevX
                                        prevX = ch.position.x
                                        val next = dragOffsetPx + dx
                                        dragOffsetPx = when {
                                            next < 0f && !s.hasNext -> next * 0.22f
                                            next > 0f && !s.hasPrevious -> next * 0.22f
                                            else -> next
                                        }
                                    }
                                    val vx = tracker.calculateVelocity().x
                                    val rawOff = dragOffsetPx
                                    val threshold = wPx * 0.20f
                                    val goNext = (rawOff < -threshold || vx < -520f) && s.hasNext
                                    val goPrev = (rawOff > threshold || vx > 520f) && s.hasPrevious
                                    if (goNext || goPrev) {
                                        val targetDir = if (goNext) -1f else 1f
                                        val targetSong = if (goNext) latestNextSong else latestPrevSong
                                        outgoingArtUrl = lastArtUrl
                                        pendingArtUrl = targetSong?.thumbnailUrl
                                        pendingSongId = targetSong?.videoId
                                        slideDir = targetDir
                                        suppressNextAutoSlide = true
                                        dragOffsetPx = 0f
                                        scope.launch {
                                            carouselOffsetPx.snapTo(rawOff)
                                            carouselOffsetPx.animateTo(
                                                targetDir * discSpacingPx,
                                                spring(dampingRatio = 0.86f, stiffness = 215f),
                                            )
                                            if (goNext) latestActions.onNext() else latestActions.onPrevious()
                                            outgoingArtUrl = null
                                            carouselOffsetPx.snapTo(0f)
                                        }
                                    } else {
                                        dragOffsetPx = 0f
                                        scope.launch {
                                            carouselOffsetPx.snapTo(rawOff)
                                            carouselOffsetPx.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 360f))
                                        }
                                    }
                                } finally {
                                    gestureGuard?.end()
                                }
                            }
                        }
                    }
                        }
                    ),
            ) {
                val deckOffset = if (isWide) 0f else with(density) { 42.dp.toPx() }
                // Full-vinyl horizontal carousel layers (centered so translationX/Y places disc center exactly at vinylCenter!)
                Box(
                    modifier = Modifier.fillMaxSize().graphicsLayer { translationY = -deckOffset * 0f },
                    contentAlignment = Alignment.Center,
                ) {
                    // Outgoing disc sliding out
                    val outUrl = outgoingArtUrl
                    if (outUrl != null) {
                        TurntableVinylDisc(
                            parentWidthPx = wPx,
                            parentHeightPx = hPx,
                            center = vinylCenter,
                            radius = vinylRadius,
                            labelFrac = labelFrac,
                            labelSizeDp = labelSizeDp,
                            artUrl = outUrl,
                            spinAngle = { spinAngle.floatValue },
                            slideOffsetPx = { totalCarouselOffset + slideDir * discSpacingPx },
                            density = density,
                        )
                    }

                    // Next disc waiting off-right during active drag
                    if (showDragNext && nextSong != null) {
                        TurntableVinylDisc(
                            parentWidthPx = wPx,
                            parentHeightPx = hPx,
                            center = vinylCenter,
                            radius = vinylRadius,
                            labelFrac = labelFrac,
                            labelSizeDp = labelSizeDp,
                            artUrl = nextSong.thumbnailUrl,
                            spinAngle = { spinAngle.floatValue },
                            slideOffsetPx = { totalCarouselOffset + discSpacingPx },
                            density = density,
                        )
                    }

                    // Prev disc waiting off-left during active drag
                    if (showDragPrev && prevSong != null) {
                        TurntableVinylDisc(
                            parentWidthPx = wPx,
                            parentHeightPx = hPx,
                            center = vinylCenter,
                            radius = vinylRadius,
                            labelFrac = labelFrac,
                            labelSizeDp = labelSizeDp,
                            artUrl = prevSong.thumbnailUrl,
                            spinAngle = { spinAngle.floatValue },
                            slideOffsetPx = { totalCarouselOffset - discSpacingPx },
                            density = density,
                        )
                    }

                    // Current active disc
                    TurntableVinylDisc(
                        parentWidthPx = wPx,
                        parentHeightPx = hPx,
                        center = vinylCenter,
                        radius = vinylRadius,
                        labelFrac = labelFrac,
                        labelSizeDp = labelSizeDp,
                        artUrl = pendingArtUrl ?: session.song.thumbnailUrl,
                        spinAngle = { spinAngle.floatValue },
                        slideOffsetPx = { totalCarouselOffset },
                        density = density,
                    )
                }

                // Slab arm base
                Canvas(Modifier.fillMaxSize()) {
                    if (!isWide && u.isFinite() && u > 2f && size.width > 1f && size.height > 1f) {
                        drawArmBaseSlab(u)
                    }
                }

                // Curved time arc (auto-peeks on song start/change and lights up while dragging/scrubbing)
                Canvas(Modifier.fillMaxSize()) {
                    if (u.isFinite() && u > 2f && size.width > 1f && size.height > 1f) {
                        val arcA = maxOf(lifted.value, peekAlpha.value)
                        drawMochyTimeArc(
                            pivot = pivot,
                            degrees = armAngle.value,
                            w = u,
                            alpha = arcA,
                            grow = if (scrubbing || lifted.value >= peekAlpha.value) 1f else peekGrow.value,
                            positionMs = shownTimeMs,
                            durationMs = dur,
                            scrubbing = scrubbing,
                            measurer = textMeasurer,
                            labelStyle = arcLabelStyle,
                        )
                    }
                }

                // Lifted soft blurred shadow under the tonearm (lifts gently while vinyl slides beneath!)
                Spacer(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (size.width <= 1f || size.height <= 1f || !u.isFinite() || u <= 2f) {
                                alpha = 0f
                                renderEffect = null
                                return@graphicsLayer
                            }
                            val away = (abs(totalCarouselOffset) / discSpacingPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val effLift = maxOf(lifted.value, (away * 2.5f).coerceAtMost(0.65f))
                            val shift = u * (0.012f + 0.024f * effLift)
                            val ox = (pivot.x / size.width).takeIf { it.isFinite() }?.coerceIn(-2f, 3f) ?: 0.5f
                            val oy = (pivot.y / size.height).takeIf { it.isFinite() }?.coerceIn(-2f, 3f) ?: 0.5f
                            transformOrigin = TransformOrigin(ox, oy)
                            rotationZ = armAngle.value - StartDegrees
                            translationX = shift * 0.55f
                            translationY = shift * 1.1f
                            alpha = (if (shadowBlur != null) 0.8f else 0.42f) - 0.2f * effLift
                            renderEffect = shadowBlur
                        }
                        .drawBehind {
                            if (size.width > 1f && size.height > 1f && u.isFinite() && u > 2f) {
                                drawMochyTonearmExact(pivot, StartDegrees, u, silhouette = true)
                            }
                        },
                )

                // Exact metallic tonearm rotating smoothly about pivot via GPU layer
                Spacer(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (size.width <= 1f || size.height <= 1f || !u.isFinite() || u <= 2f) {
                                alpha = 0f
                                return@graphicsLayer
                            }
                            val away = (abs(totalCarouselOffset) / discSpacingPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val effLift = maxOf(lifted.value, (away * 2.5f).coerceAtMost(0.65f))
                            val s = 1f + 0.012f * effLift
                            scaleX = s
                            scaleY = s
                            val ox = (pivot.x / size.width).takeIf { it.isFinite() }?.coerceIn(-2f, 3f) ?: 0.5f
                            val oy = (pivot.y / size.height).takeIf { it.isFinite() }?.coerceIn(-2f, 3f) ?: 0.5f
                            transformOrigin = TransformOrigin(ox, oy)
                            rotationZ = armAngle.value - StartDegrees
                            alpha = 1f
                        }
                        .drawBehind {
                            if (size.width > 1f && size.height > 1f && u.isFinite() && u > 2f) {
                                drawMochyTonearmExact(pivot, StartDegrees, u, silhouette = false)
                            }
                        },
                )
            }

            // Exact Mochy top-center handle pill (Photo 2!)
            if (!session.isPreview) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 10.dp)
                        .width(64.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.78f)),
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxWidth(0.56f)
                        .navigationBarsPadding()
                        .padding(end = 26.dp, bottom = 24.dp, start = 16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(
                        Modifier.onGloballyPositioned { coords ->
                            menuBtnRect = coords.boundsInRoot().translate(-boxOrigin)
                        },
                    ) {
                        MochyDrawableCircle(
                            iconRes = R.drawable.expand_less,
                            onClick = { menuOpen = !menuOpen },
                            size = 43.dp,
                            iconSize = 20.dp,
                            fill = Color.White.copy(alpha = 0.08f),
                            tint = Color.White.copy(alpha = 0.90f),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        MochyTurntableTitleBlock(
                            title = session.song.title,
                            artist = session.song.artist,
                            codecBadge = codecBadge,
                            onArtistClick = if (!session.isPreview && actions.onOpenArtist != null && session.song.artist.isNotBlank()) {
                                { actions.onOpenArtist.invoke(session.song.artistId, session.song.artist) }
                            } else null,
                        )
                        Spacer(Modifier.height(14.dp))
                        MochyTurntablePills(
                            session,
                            actions,
                            tones,
                            horizontal = true,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                pillsRect = coords.boundsInRoot().translate(-boxOrigin)
                            },
                        )
                    }
                }
            } else {
                // Exact Mochy portrait bottom layout: pills stacked right -> chevron + 27sp title + codec badge + 17sp artist -> bottom card deck!
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 30.dp),
                    ) {
                        MochyTurntablePills(
                            session,
                            actions,
                            tones,
                            horizontal = false,
                            modifier = Modifier
                                .align(Alignment.End)
                                .onGloballyPositioned { coords ->
                                    pillsRect = coords.boundsInRoot().translate(-boxOrigin)
                                },
                        )
                        Spacer(Modifier.height(15.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.onGloballyPositioned { coords ->
                                    menuBtnRect = coords.boundsInRoot().translate(-boxOrigin)
                                },
                            ) {
                                MochyDrawableCircle(
                                    iconRes = R.drawable.expand_less,
                                    onClick = { menuOpen = !menuOpen },
                                    size = 43.dp,
                                    iconSize = 20.dp,
                                    fill = Color.White.copy(alpha = 0.08f),
                                    tint = Color.White.copy(alpha = 0.90f),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            if (session.isPreview) {
                                Box(modifier = Modifier.weight(1f)) {
                                    MochyTurntableTitleBlock(
                                        title = session.song.title,
                                        artist = session.song.artist,
                                        codecBadge = codecBadge,
                                        onArtistClick = null,
                                    )
                                }
                            } else {
                                AnimatedContent(
                                    targetState = Triple(session.song.videoId, session.song.title, session.song.artist),
                                    transitionSpec = {
                                        (slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(240))) togetherWith
                                            (slideOutHorizontally(tween(240)) { -it / 3 } + fadeOut(tween(180)))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            translationX = dragOffsetPx * 0.25f
                                            alpha = 1f - (abs(dragOffsetPx) / discSpacingPx.coerceAtLeast(1f)).coerceIn(0f, 0.85f)
                                        },
                                    label = "turntableTitle",
                                ) { (_, title, artist) ->
                                    MochyTurntableTitleBlock(
                                        title = title,
                                        artist = artist,
                                        codecBadge = codecBadge,
                                        onArtistClick = if (actions.onOpenArtist != null && artist.isNotBlank()) {
                                            { actions.onOpenArtist.invoke(session.song.artistId, artist) }
                                        } else null,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    MochyBottomCardStack(
                        session = session,
                        position = position,
                        onOpenLyrics = actions.onOpenLyrics,
                        onOpenQueue = actions.onOpenQueue,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }
            }
        }

        if (!session.isPreview) {
            MochyStyleMenu(
                style = PlayerStyle.TURNTABLE,
                open = menuOpen,
                onOpenChange = { menuOpen = it },
                tones = tones,
                session = session,
                actions = actions,
                atBottom = true,
                atStart = true,
                edge = 128.dp,
                end = 30.dp,
                buttonSize = 43.dp,
                pill = true,
                showButton = false,
            )
        }
    }
}

@Composable
private fun MochyTurntableTitleBlock(
    title: String,
    artist: String,
    codecBadge: String?,
    onArtistClick: (() -> Unit)? = null,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = Color.White,
                fontFamily = MochyInterFontFamily,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.035).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2500, repeatDelayMillis = 2500, velocity = 26.dp),
            )
            if (codecBadge != null) {
                Spacer(Modifier.width(8.dp))
                MochyStreamFormatBadge(text = codecBadge, height = 18.dp)
            }
        }
        if (artist.isNotBlank()) {
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.55f),
                fontFamily = MochyInterFontFamily,
                fontSize = 17.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.02).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onArtistClick != null) Modifier.clickable(onClick = onArtistClick) else Modifier,
            )
        }
    }
}

@Composable
fun MochyTurntablePills(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    tones: StyleTones,
    horizontal: Boolean,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val prevCycle = remember { MochySkipCycleState() }
    val nextCycle = remember { MochySkipCycleState() }
    val pillW = 59.dp
    val pillH = 42.dp
    val pills: @Composable () -> Unit = {
        MochyPillButton(pillW, pillH, onClick = actions.onToggleLike) {
            Image(
                painter = painterResource(if (session.liked) R.drawable.ic_untitled_heart else R.drawable.ic_untitled_heart_unfill),
                contentDescription = "Like",
                colorFilter = ColorFilter.tint(if (session.liked) Color.White else Color.White.copy(alpha = 0.85f)),
                modifier = Modifier.size(20.dp),
            )
        }
        MochyPillButton(pillW, pillH, onClick = { scope.launch { prevCycle.step() }; actions.onPrevious() }) {
            MochyAnimatedSkipGlyph(prevCycle, backwards = true, color = Color.White, width = 20.dp, small = true)
        }
        MochyPillButton(pillW, pillH, onClick = actions.onPlayPause) {
            MochyAnimatedPlayGlyph(session.isPlaying, color = Color.White, height = 18.dp, small = true)
        }
        MochyPillButton(pillW, pillH, onClick = { scope.launch { nextCycle.step() }; actions.onNext() }) {
            MochyAnimatedSkipGlyph(nextCycle, backwards = false, color = Color.White, width = 20.dp, small = true)
        }
    }
    if (horizontal) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(11.dp)) { pills() }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(11.dp)) { pills() }
    }
}

@Composable
private fun MochyPillButton(
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        scale.animateTo(if (pressed) 0.84f else 1f, spring(dampingRatio = 0.54f, stiffness = 720f))
    }
    Box(
        modifier = Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
