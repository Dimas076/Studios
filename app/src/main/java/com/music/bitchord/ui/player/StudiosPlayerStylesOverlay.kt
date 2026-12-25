package com.music.bitchord.ui.player

import com.music.bitchord.ui.tr
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val SmoothEase = CubicBezierEasing(0.20f, 1f, 0.30f, 1f)

/** Shared read-only UI snapshot consumed by every PlayerStyle. */
data class PlayerStyleUiState(
    val song: Song,
    val isPlaying: Boolean,
    val likeStatus: LikeStatus,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val durationMs: Long,
    val positionProvider: () -> Long,
    val isPreview: Boolean = false,
)

/** Shared action contract routing every style to the single existing ExoPlayer / MediaController. */
data class PlayerStyleActions(
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onToggleLike: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onOpenQueue: () -> Unit,
    val onOpenLyrics: () -> Unit,
    val onOpenMenu: () -> Unit,
    val onOpenStyleSelector: () -> Unit,
    val onDismissPlayer: () -> Unit,
)

private val NoOpActions = PlayerStyleActions(
    onPlayPause = {},
    onNext = {},
    onPrevious = {},
    onSeekTo = {},
    onToggleLike = {},
    onToggleShuffle = {},
    onCycleRepeat = {},
    onOpenQueue = {},
    onOpenLyrics = {},
    onOpenMenu = {},
    onOpenStyleSelector = {},
    onDismissPlayer = {},
)

/**
 * Single dispatcher host for STUDIOS alternate Player Styles (`VINYL`, `POSTER`, `LYRICS`, `TIMELINE`)
 * and the interactive `PlayerStyleSelector` with `PredictiveBackHandler`.
 *
 * - `PlayerStyle.ORIGINAL` is rendered untouched by `NowPlayingScreen` in `MainActivity.kt`.
 * - Switching styles never stops or restarts the playing track.
 * - Progress updates are read via `positionProvider: () -> Long` inside leaf/draw scopes so
 *   the whole player never recomposes on progress ticks.
 * - Animations pause automatically when the track is paused, in preview, or when the player closes.
 */
@Composable
fun StudiosPlayerStylesOverlay(
    song: Song,
    isPlaying: Boolean,
    likeStatus: LikeStatus,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    durationMs: Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissPlayer: () -> Unit,
) {
    val activeStyle by SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle()
    val selectorOpen by SpotifyModState.playerStyleSelectorOpen.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    // Live position ticker runs ONLY when an alternate style is active (zero work in ORIGINAL!)
    val livePosState = remember(song.videoId) {
        mutableLongStateOf(SpotifyModState.livePositionReader?.invoke() ?: 0L)
    }
    LaunchedEffect(song.videoId, isPlaying, activeStyle, selectorOpen) {
        if (activeStyle == PlayerStyle.ORIGINAL) return@LaunchedEffect
        livePosState.longValue = SpotifyModState.livePositionReader?.invoke() ?: 0L
        while (isPlaying && !selectorOpen) {
            delay(250L)
            livePosState.longValue = SpotifyModState.livePositionReader?.invoke() ?: livePosState.longValue
        }
    }
    val positionProvider = remember(livePosState) { { livePosState.longValue } }

    val uiState = PlayerStyleUiState(
        song = song,
        isPlaying = isPlaying,
        likeStatus = likeStatus,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
        durationMs = durationMs,
        positionProvider = positionProvider,
        isPreview = false,
    )
    val actions = PlayerStyleActions(
        onPlayPause = onPlayPause,
        onNext = onNext,
        onPrevious = onPrevious,
        onSeekTo = onSeekTo,
        onToggleLike = onToggleLike,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        onOpenQueue = {
            SpotifyModState.mediaPlayerStyle.value = PlayerStyle.ORIGINAL
            SpotifyModPrefs.saveAll()
        },
        onOpenLyrics = {
            val next = if (activeStyle == PlayerStyle.LYRICS) PlayerStyle.POSTER else PlayerStyle.LYRICS
            SpotifyModState.mediaPlayerStyle.value = next
            SpotifyModPrefs.saveAll()
        },
        onOpenMenu = onOpenMenu,
        onOpenStyleSelector = { SpotifyModState.playerStyleSelectorOpen.value = true },
        onDismissPlayer = onDismissPlayer,
    )

    if (activeStyle != PlayerStyle.ORIGINAL) {
        val dismissDrag = remember { mutableFloatStateOf(0f) }
        val zoomState = animateFloatAsState(
            targetValue = if (selectorOpen) 0.68f else 1f,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 260f),
            label = "altPlayerSelectorZoom",
        )
        val rounded28 = remember { RoundedCornerShape(28.dp) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .graphicsLayer {
                    val z = zoomState.value
                    scaleX = z
                    scaleY = z
                    translationY = dismissDrag.floatValue.coerceAtLeast(0f)
                    if (z < 0.995f) {
                        clip = true
                        shape = rounded28
                    }
                }
                .pointerInput(activeStyle, selectorOpen) {
                    if (selectorOpen || activeStyle == PlayerStyle.TIMELINE) return@pointerInput
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dismissDrag.floatValue > 165f) onDismissPlayer()
                            dismissDrag.floatValue = 0f
                        },
                        onDragCancel = { dismissDrag.floatValue = 0f },
                        onVerticalDrag = { _, dy ->
                            dismissDrag.floatValue = (dismissDrag.floatValue + dy).coerceAtLeast(0f)
                        },
                    )
                }
                .pointerInput(selectorOpen) {
                    if (selectorOpen) return@pointerInput
                    detectTapGestures(
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            SpotifyModState.playerStyleSelectorOpen.value = true
                        },
                    )
                },
        ) {
            AnimatedContent(
                targetState = activeStyle,
                transitionSpec = {
                    (fadeIn(tween(240, easing = SmoothEase)) + scaleIn(tween(280, easing = SmoothEase), initialScale = 0.97f)) togetherWith
                        fadeOut(tween(180))
                },
                label = "playerStyleDispatcher",
            ) { style ->
                PlayerStyleDispatcher(style = style, state = uiState, actions = actions)
            }
        }
    }

    if (selectorOpen) {
        PlayerStyleSelectorOverlay(
            song = song,
            activeStyle = activeStyle,
            durationMs = durationMs,
            positionProvider = positionProvider,
            onSelect = { picked ->
                // Switch UI state immediately without blocking on SharedPreferences I/O
                SpotifyModState.mediaPlayerStyle.value = picked
                SpotifyModState.playerStyleSelectorOpen.value = false
                SpotifyModPrefs.saveAll()
            },
            onDismiss = {
                SpotifyModState.playerStyleSelectorOpen.value = false
            },
        )
    }
}

/** Single clean dispatcher: `when (style)` selects the style composable. */
@Composable
private fun PlayerStyleDispatcher(
    style: PlayerStyle,
    state: PlayerStyleUiState,
    actions: PlayerStyleActions,
) {
    when (style) {
        PlayerStyle.VINYL -> VinylPlayerStyle(state, actions)
        PlayerStyle.POSTER -> PosterPlayerStyle(state, actions)
        PlayerStyle.LYRICS -> LyricsPlayerStyle(state, actions)
        PlayerStyle.TIMELINE -> TimelinePlayerStyle(state, actions)
        PlayerStyle.ORIGINAL -> OriginalPlayerPreview(state)
    }
}

// ============================================================================================
// SHARED ALBUM-COLOR BACKDROP & COMPACT CONTROLS
// ============================================================================================

@Composable
private fun rememberAlbumAccent(artworkUrl: String?): Pair<Color, Color> {
    val palette = rememberArtworkPalette(artworkUrl)
    val bgCol = palette.background
    val primaryTarget = if (bgCol != Color.Unspecified) bgCol else Color(0xFF282436)
    val darkTarget = if (bgCol != Color.Unspecified) Color(bgCol.red * 0.45f, bgCol.green * 0.45f, bgCol.blue * 0.45f, 1f) else Color(0xFF101016)
    val primary by animateColorAsState(primaryTarget, tween(550), label = "albumPrimary")
    val dark by animateColorAsState(darkTarget, tween(550), label = "albumDark")
    return primary to dark
}

@Composable
private fun AlbumBackdropWash(
    artworkUrl: String?,
    primary: Color,
    dark: Color,
    modifier: Modifier = Modifier,
    artworkAlpha: Float = 0.42f,
) {
    val ctx = LocalContext.current
    val lowResRequest = remember(artworkUrl) {
        ImageRequest.Builder(ctx).data(artworkUrl).size(96, 96).crossfade(350).build()
    }
    Box(modifier = modifier.background(dark)) {
        AsyncImage(
            model = lowResRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = artworkAlpha },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val brush = Brush.verticalGradient(
                        0f to primary.copy(alpha = 0.42f),
                        0.55f to dark.copy(alpha = 0.78f),
                        1f to Color(0xFF09090D).copy(alpha = 0.94f),
                    )
                    onDrawBehind { drawRect(brush) }
                },
        )
    }
}

@Composable
private fun StyleTopHeader(
    label: String,
    actions: PlayerStyleActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleActionButton(Icons.Rounded.KeyboardArrowDown, "Minimize", onClick = actions.onDismissPlayer)
        Text(
            text = label.uppercase(),
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.16.em,
            modifier = Modifier.clickable(onClick = actions.onOpenStyleSelector),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleActionButton(Icons.Rounded.Tune, "Switch Style", onClick = actions.onOpenStyleSelector)
            CircleActionButton(Icons.Rounded.MoreHoriz, "More", onClick = actions.onOpenMenu)
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean = false,
    sizeDp: Int = 38,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size((sizeDp * 0.52f).dp),
        )
    }
}

/** Complete basic transport & utility row present in every PlayerStyle. */
@Composable
private fun FullBasicControlsBar(
    state: PlayerStyleUiState,
    actions: PlayerStyleActions,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val liked = state.likeStatus == LikeStatus.LIKE
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (state.shuffleEnabled) Color.White else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp).clickable(onClick = actions.onToggleShuffle),
            )
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(34.dp).clickable(onClick = actions.onPrevious),
            )
            Box(
                modifier = Modifier
                    .size(if (compact) 54.dp else 62.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = actions.onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play or Pause",
                    tint = Color.Black,
                    modifier = Modifier.size(if (compact) 30.dp else 34.dp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(34.dp).clickable(onClick = actions.onNext),
            )
            Icon(
                imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Repeat",
                tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) Color.White else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp).clickable(onClick = actions.onCycleRepeat),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Like",
                tint = if (liked) Color(0xFFFF375F) else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp).clickable(onClick = actions.onToggleLike),
            )
            Icon(
                imageVector = Icons.Rounded.Subtitles,
                contentDescription = "Lyrics",
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(22.dp).clickable(onClick = actions.onOpenLyrics),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Queue",
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(22.dp).clickable(onClick = actions.onOpenQueue),
            )
        }
    }
}

/** Leaf time + progress bar: reads `positionProvider()` in draw/leaf scope without recomposing parent. */
@Composable
private fun LeafProgressScrubber(
    positionProvider: () -> Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    accentColor: Color = Color.White,
    barHeightDp: Float = 5f,
    modifier: Modifier = Modifier,
) {
    val dragFrac = remember { mutableStateOf<Float?>(null) }
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L && size.width > 0) {
                            onSeekTo(((offset.x / size.width).coerceIn(0f, 1f) * durationMs).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectDragGestures(
                        onDragEnd = {
                            val f = dragFrac.value
                            if (f != null && durationMs > 0L) onSeekTo((f * durationMs).toLong())
                            dragFrac.value = null
                        },
                        onDragCancel = { dragFrac.value = null },
                    ) { change, _ ->
                        if (durationMs > 0L && size.width > 0) {
                            dragFrac.value = (change.position.x / size.width).coerceIn(0f, 1f)
                        }
                    }
                }
                .drawBehind {
                    val frac = dragFrac.value
                        ?: if (durationMs > 0L) (positionProvider().toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                    val cy = size.height / 2f
                    val h = barHeightDp.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.20f),
                        topLeft = Offset(0f, cy - h / 2f),
                        size = Size(size.width, h),
                        cornerRadius = CornerRadius(h, h),
                    )
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(0f, cy - h / 2f),
                        size = Size(size.width * frac, h),
                        cornerRadius = CornerRadius(h, h),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = (barHeightDp * 1.15f).dp.toPx(),
                        center = Offset(size.width * frac, cy),
                    )
                },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LeafSecondText(
                positionProvider = {
                    val f = dragFrac.value
                    if (f != null && durationMs > 0L) (f * durationMs).toLong() else positionProvider()
                },
                style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.68f),
            )
            Text(
                text = formatTimeMs(durationMs),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.56f),
            )
        }
    }
}

@Composable
private fun LeafSecondText(
    positionProvider: () -> Long,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val sec by remember(positionProvider) { derivedStateOf { (positionProvider() / 1000L).coerceAtLeast(0L) } }
    Text(
        text = formatTimeMs(sec * 1000L),
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

// ============================================================================================
// GAYA 1: VINYL (Spinning Vinyl Disc + Interactive Tonearm Needle as Seek Bar)
// ============================================================================================

@Composable
private fun VinylPlayerStyle(state: PlayerStyleUiState, actions: PlayerStyleActions) {
    val (primary, dark) = rememberAlbumAccent(state.song.thumbnailUrl)
    val rotation = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.isPlaying, state.isPreview) {
        if (!state.isPlaying || state.isPreview) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceAtMost(0.05f)
                    rotation.floatValue = (rotation.floatValue + dt * 33.3f) % 360f
                }
                lastNs = now
            }
        }
    }
    // Dragging the tonearm scrubs progress from outer groove (0.0) to inner groove (1.0)
    val needleDragFrac = remember { mutableStateOf<Float?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val discSize = minOf(maxWidth * if (landscape) 0.38f else 0.76f, maxHeight * 0.42f).coerceIn(170.dp, 310.dp)

        AlbumBackdropWash(state.song.thumbnailUrl, primary, dark, Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            StyleTopHeader("Vinyl", actions)

            // Spinning Vinyl + Interactive Tonearm Seek Needle
            Box(
                modifier = Modifier
                    .size(discSize + 24.dp)
                    .pointerInput(state.durationMs, state.isPreview) {
                        if (state.isPreview || state.durationMs <= 0L) return@pointerInput
                        detectDragGestures(
                            onDragEnd = {
                                val f = needleDragFrac.value
                                if (f != null && state.durationMs > 0L) actions.onSeekTo((f * state.durationMs).toLong())
                                needleDragFrac.value = null
                            },
                            onDragCancel = { needleDragFrac.value = null },
                        ) { change, _ ->
                            val pivot = Offset(size.width * 0.88f, size.height * 0.14f)
                            val angleDeg = (atan2((change.position.y - pivot.y).toDouble(), (change.position.x - pivot.x).toDouble()) * 180.0 / PI).toFloat()
                            // Outer groove = 108 deg -> Inner groove = 144 deg
                            needleDragFrac.value = ((angleDeg - 108f) / 36f).coerceIn(0f, 1f)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(discSize)
                        .graphicsLayer { rotationZ = rotation.floatValue }
                        .drawWithCache {
                            val sheen = Brush.sweepGradient(
                                0f to Color.Transparent,
                                0.16f to Color.White.copy(alpha = 0.11f),
                                0.30f to Color.Transparent,
                                0.66f to Color.White.copy(alpha = 0.08f),
                                1f to Color.Transparent,
                            )
                            onDrawBehind {
                                val r = size.minDimension / 2f
                                drawCircle(Color(0xFF0E0E12), radius = r)
                                for (i in 1..13) {
                                    val gr = r * (0.43f + i * 0.04f)
                                    drawCircle(
                                        color = Color.White.copy(alpha = if (i % 3 == 0) 0.08f else 0.03f),
                                        radius = gr,
                                        style = Stroke(width = 1.dp.toPx()),
                                    )
                                }
                                drawCircle(brush = sheen, radius = r)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = state.song.thumbnailUrl,
                        contentDescription = state.song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(discSize * 0.42f)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFF1E1E24), CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF101014))
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                    )
                }

                // Interactive Tonearm Needle (angle directly represents playback progress 0..1!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val frac = needleDragFrac.value
                                ?: if (state.durationMs > 0L) (state.positionProvider().toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
                            val pivot = Offset(size.width * 0.88f, size.height * 0.14f)
                            val deg = if (state.isPlaying || needleDragFrac.value != null) 108f + frac * 36f else 94f
                            val rad = Math.toRadians(deg.toDouble())
                            val len = size.width * 0.50f
                            val tip = Offset(pivot.x + (cos(rad) * len).toFloat(), pivot.y + (sin(rad) * len).toFloat())
                            drawCircle(Color(0xFF2C2C34), radius = 15.dp.toPx(), center = pivot)
                            drawCircle(Color(0xFFB6B8C4), radius = 5.5.dp.toPx(), center = pivot)
                            drawLine(Color(0xFFE0E2EC), start = pivot, end = tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(Color.White, radius = 6.5.dp.toPx(), center = tip)
                        },
                )
            }

            // Song metadata + progress + basic controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = state.song.title,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = if (state.isPreview) 0 else Int.MAX_VALUE),
                )
                Text(
                    text = state.song.artist,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LeafProgressScrubber(
                    positionProvider = {
                        val f = needleDragFrac.value
                        if (f != null && state.durationMs > 0L) (f * state.durationMs).toLong() else state.positionProvider()
                    },
                    durationMs = state.durationMs,
                    onSeekTo = actions.onSeekTo,
                )
                FullBasicControlsBar(state, actions, compact = landscape)
            }
        }
    }
}

// ============================================================================================
// GAYA 2: POSTER (Full-Bleed Cover Art + Bold Editorial Title)
// ============================================================================================

@Composable
private fun PosterPlayerStyle(state: PlayerStyleUiState, actions: PlayerStyleActions) {
    val (primary, dark) = rememberAlbumAccent(state.song.thumbnailUrl)
    Box(Modifier.fillMaxSize().background(dark)) {
        // Full-bleed edge-to-edge cover art
        AsyncImage(
            model = state.song.thumbnailUrl,
            contentDescription = state.song.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Editorial gradient veil for crisp white typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val veil = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.42f),
                        0.35f to Color.Transparent,
                        0.60f to dark.copy(alpha = 0.72f),
                        1.0f to Color.Black.copy(alpha = 0.94f),
                    )
                    onDrawBehind { drawRect(veil) }
                },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            StyleTopHeader("Poster", actions)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = state.song.title,
                    color = Color.White,
                    fontSize = 34.sp,
                    lineHeight = 37.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.03).em,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.song.artist,
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                LeafProgressScrubber(
                    positionProvider = state.positionProvider,
                    durationMs = state.durationMs,
                    onSeekTo = actions.onSeekTo,
                    accentColor = primary.copy(alpha = 0.95f).takeIf { it != Color.Black } ?: Color.White,
                )
                FullBasicControlsBar(state, actions)
            }
        }
    }
}

// ============================================================================================
// GAYA 3: LYRICS (Synced Lyrics as Main Centerpiece)
// ============================================================================================

@Composable
private fun LyricsPlayerStyle(state: PlayerStyleUiState, actions: PlayerStyleActions) {
    val (primary, dark) = rememberAlbumAccent(state.song.thumbnailUrl)
    val entries by SpotifyModState.activeLyricsEntries.collectAsStateWithLifecycle()
    val unsynced by SpotifyModState.activeLyricsUnsynced.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val activeIdx by remember(entries, unsynced, state.isPreview) {
        derivedStateOf {
            if (entries.isEmpty() || unsynced || state.isPreview) -1
            else {
                val now = state.positionProvider()
                entries.indexOfLast { !it.isGap && it.text.isNotBlank() && it.timeMs <= now + 180L }
            }
        }
    }
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && !state.isPreview) {
            listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
        }
    }

    Box(Modifier.fillMaxSize()) {
        AlbumBackdropWash(state.song.thumbnailUrl, primary, dark, Modifier.fillMaxSize(), artworkAlpha = 0.34f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            StyleTopHeader("Lyrics", actions)

            // Compact song bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = state.song.thumbnailUrl,
                    contentDescription = state.song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(state.song.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(state.song.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Main Synced Lyrics Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (entries.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = state.song.title,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = tr("No synced lyrics for this track", "Lirik tersinkron belum tersedia"),
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(vertical = 28.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = entries,
                            key = { idx, item -> "${idx}_${item.timeMs}" },
                            contentType = { _, _ -> "lyric_line" },
                        ) { idx, item ->
                            if (item.text.isNotBlank()) {
                                val isCurrent = !unsynced && idx == activeIdx
                                Text(
                                    text = item.text,
                                    color = if (isCurrent || unsynced) Color.White else Color.White.copy(alpha = 0.34f),
                                    fontSize = if (isCurrent) 27.sp else 21.sp,
                                    lineHeight = if (isCurrent) 33.sp else 27.sp,
                                    fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !unsynced && !state.isPreview) {
                                            actions.onSeekTo(item.timeMs)
                                        },
                                )
                            }
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LeafProgressScrubber(positionProvider = state.positionProvider, durationMs = state.durationMs, onSeekTo = actions.onSeekTo)
                FullBasicControlsBar(state, actions, compact = true)
            }
        }
    }
}

// ============================================================================================
// GAYA 4: TIMELINE (Large Tactile Progress + Compact Song Info)
// ============================================================================================

@Composable
private fun TimelinePlayerStyle(state: PlayerStyleUiState, actions: PlayerStyleActions) {
    val (primary, dark) = rememberAlbumAccent(state.song.thumbnailUrl)
    val dragFrac = remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val frac = dragFrac.value
                    ?: if (state.durationMs > 0L) (state.positionProvider().toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
                val splitY = size.height * (0.18f + 0.62f * frac)
                drawRect(primary.copy(alpha = 0.55f), size = Size(size.width, splitY))
                drawRect(dark, topLeft = Offset(0f, splitY), size = Size(size.width, size.height - splitY))
                drawRect(Color.White.copy(alpha = 0.25f), topLeft = Offset(0f, splitY - 1f), size = Size(size.width, 2f))
            }
            .pointerInput(state.durationMs, state.isPreview) {
                if (state.isPreview || state.durationMs <= 0L) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        val f = dragFrac.value
                        if (f != null && state.durationMs > 0L) actions.onSeekTo((f * state.durationMs).toLong())
                        dragFrac.value = null
                    },
                    onDragCancel = { dragFrac.value = null },
                ) { change, _ ->
                    val lo = size.height * 0.18f
                    val hi = size.height * 0.80f
                    dragFrac.value = ((change.position.y - lo) / (hi - lo).coerceAtLeast(1f)).coerceIn(0f, 1f)
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                StyleTopHeader("Timeline", actions)
                // Compact Song Info Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = state.song.thumbnailUrl,
                        contentDescription = state.song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(state.song.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(state.song.artist, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Large Timecode Centerpiece
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LeafSecondText(
                    positionProvider = {
                        val f = dragFrac.value
                        if (f != null && state.durationMs > 0L) (f * state.durationMs).toLong() else state.positionProvider()
                    },
                    style = TextStyle(
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = (-0.04).em,
                    ),
                    color = Color.White,
                )
                Text(
                    text = "/ ${formatTimeMs(state.durationMs)}",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White.copy(alpha = 0.56f),
                )
            }

            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp)) {
                FullBasicControlsBar(state, actions)
            }
        }
    }
}

/** Faithful preview of the Original STUDIOS player inside the Style Selector card. */
@Composable
private fun OriginalPlayerPreview(state: PlayerStyleUiState) {
    val (primary, dark) = rememberAlbumAccent(state.song.thumbnailUrl)
    Box(Modifier.fillMaxSize()) {
        AlbumBackdropWash(state.song.thumbnailUrl, primary, dark, Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 54.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(8.dp))
            AsyncImage(
                model = state.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)),
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(state.song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.song.artist, color = Color.White.copy(alpha = 0.68f), fontSize = 15.sp, maxLines = 1)
            }
            LeafProgressScrubber(positionProvider = state.positionProvider, durationMs = state.durationMs, onSeekTo = {})
            FullBasicControlsBar(state, NoOpActions, compact = true)
        }
    }
}

// ============================================================================================
// STYLE SELECTOR WITH PREDICTIVE BACK HANDLER & REAL LIVE PREVIEWS
// ============================================================================================

@Composable
fun PlayerStyleSelectorOverlay(
    song: Song,
    activeStyle: PlayerStyle,
    durationMs: Long,
    positionProvider: () -> Long,
    onSelect: (PlayerStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val styles = remember { PlayerStyle.entries }
    val initialPage = remember(activeStyle) { styles.indexOf(activeStyle).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { styles.size })
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentStyle = styles[pagerState.currentPage]

    // 0f = full-screen player, 1f = selector cards; PredictiveBackHandler scrubs this 1f -> 0f!
    val openProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        openProgress.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 300f))
    }

    val animateCloseAndRun: (() -> Unit) -> Unit = { action ->
        scope.launch {
            openProgress.animateTo(0f, tween(240, easing = SmoothEase))
            action()
        }
    }

    PredictiveBackHandler(enabled = true) { backFlow ->
        try {
            backFlow.collect { event ->
                openProgress.snapTo((1f - event.progress).coerceIn(0f, 1f))
            }
            openProgress.animateTo(0f, tween(180, easing = SmoothEase))
            onDismiss()
        } catch (_: CancellationException) {
            openProgress.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = 360f))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .drawBehind { drawRect(Color.Black.copy(alpha = 0.88f * openProgress.value.coerceIn(0f, 1f))) }
            .graphicsLayer {
                val p = openProgress.value
                val s = 1.24f - 0.24f * p
                scaleX = s
                scaleY = s
                alpha = (p * 1.35f).coerceIn(0f, 1f)
            }
            .clickable { animateCloseAndRun(onDismiss) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(tr("Player Style", "Gaya Pemutar"), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${pagerState.currentPage + 1} / ${styles.size} • Swipe to preview",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 12.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { animateCloseAndRun(onDismiss) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 56.dp),
                pageSpacing = 18.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 14.dp),
            ) { page ->
                val item = styles[page]
                val isSelected = item == activeStyle
                val isVisibleCenter = pagerState.currentPage == page
                val previewState = PlayerStyleUiState(
                    song = song,
                    isPlaying = false, // Non-visible / preview cards never burn CPU animating!
                    likeStatus = LikeStatus.INDIFFERENT,
                    shuffleEnabled = false,
                    repeatMode = Player.REPEAT_MODE_OFF,
                    durationMs = durationMs.coerceAtLeast(180_000L),
                    positionProvider = positionProvider,
                    isPreview = true,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                            val sc = 1f - abs(offset) * 0.10f
                            scaleX = sc
                            scaleY = sc
                            alpha = 1f - abs(offset) * 0.32f
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF141418))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(28.dp),
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            animateCloseAndRun { onSelect(item) }
                        },
                ) {
                    // Render the ACTUAL style composable scaled into a virtual phone frame
                    if (isVisibleCenter || abs(pagerState.currentPage - page) <= 1) {
                        ScaledStylePreviewFrame(style = item, state = previewState)
                    }
                    if (isSelected) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                            Text("Active", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(currentStyle.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(currentStyle.subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp, textAlign = TextAlign.Center)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(Color.White)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            animateCloseAndRun { onSelect(currentStyle) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (currentStyle == activeStyle) "Keep ${currentStyle.label}" else "Apply ${currentStyle.label}",
                        color = Color.Black,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScaledStylePreviewFrame(style: PlayerStyle, state: PlayerStyleUiState) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { /* swallow internal clicks so card tap selects style */ },
    ) {
        val cardW = maxWidth
        val cardH = maxHeight
        val scale = minOf(cardW.value / 360f, cardH.value / 760f).coerceIn(0.45f, 1f)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .layout { measurable, _ ->
                    val wPx = (360.dp.toPx()).toInt()
                    val hPx = (760.dp.toPx()).toInt()
                    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
                    layout(cardW.roundToPx(), cardH.roundToPx()) {
                        placeable.placeWithLayer((cardW.roundToPx() - wPx) / 2, (cardH.roundToPx() - hPx) / 2) {
                            scaleX = scale
                            scaleY = scale
                        }
                    }
                },
        ) {
            PlayerStyleDispatcher(style = style, state = state, actions = NoOpActions)
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
