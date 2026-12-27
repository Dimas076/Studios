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
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.music.bitchord.R
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.components.backdrop.backdrops.rememberSnapshotBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.snapshotBackdropSource
import com.music.bitchord.ui.player.mochy.LocalMochyMenuBackdrop
import com.music.bitchord.ui.player.mochy.MochyBedsideStyle
import com.music.bitchord.ui.player.mochy.MochyInterFontFamily
import com.music.bitchord.ui.player.mochy.MochyIpodStyle
import com.music.bitchord.ui.player.mochy.MochyLivePosition
import com.music.bitchord.ui.player.mochy.MochyLyricsSheetOverlay
import com.music.bitchord.ui.player.mochy.MochyPlayerActions
import com.music.bitchord.ui.player.mochy.MochyPlayerSession
import com.music.bitchord.ui.player.mochy.MochyPosterStyle
import com.music.bitchord.ui.player.mochy.MochyQueueSheetOverlay
import com.music.bitchord.ui.player.mochy.MochyStyleCustomizeSheetOverlay
import com.music.bitchord.ui.player.mochy.MochyTurntableStyle
import com.music.bitchord.ui.player.mochy.StyleTones
import com.music.bitchord.ui.player.mochy.rememberMochyLivePosition
import com.music.bitchord.ui.player.mochy.rememberMochyStyleTones
import com.music.bitchord.ui.theme.rememberArtworkPalette
import com.music.bitchord.ui.utils.containSheetGestures
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SmoothEase = CubicBezierEasing(0.20f, 1f, 0.30f, 1f)

private val NoOpMochyActions = MochyPlayerActions(
    onPlayPause = {},
    onNext = {},
    onPrevious = {},
    onSeekTo = {},
    onSeekBy = {},
    onToggleLike = {},
    onToggleShuffle = {},
    onCycleRepeat = {},
    onToggleAutoplay = {},
    onJumpToQueue = {},
    onRemoveFromQueue = {},
    onOpenMenu = {},
    onOpenLyrics = {},
    onOpenQueue = {},
    onOpenAudioOutput = {},
    onOpenCustomize = {},
    onOpenStyleSelector = {},
    onToggleLandscape = {},
    onDismissPlayer = {},
)

/**
 * Unified Mochy-Music player host & selector overlay.
 *
 * - [PlayerStyle.ORIGINAL] stays untouched and is rendered directly by Studios' `NowPlayingScreen`.
 * - Every alternate style comes from Mochy-Music's design system (`FLAGSHIP`, `TURNTABLE`, `VIDEO`,
 *   `IPOD`, `POSTER`, `TIMELINE`, `LYRICS`, `BEDSIDE`, `BEDSIDE_TILES`), sharing ONE unified
 *   [MochyPlayerSession], ONE [MochyPlayerActions], ONE frame-synced [MochyLivePosition] clock,
 *   and shared Lyrics / Queue / Customize / Audio Output overlays.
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
    queue: List<Song> = emptyList(),
    queueIndex: Int = 0,
    hasPrevious: Boolean = true,
    hasNext: Boolean = true,
    autoplayEnabled: Boolean = false,
    lyrics: List<LyricLine>? = null,
    lyricsUnavailable: Boolean = false,
    onToggleAutoplay: () -> Unit = {},
    onJumpToQueue: (Int) -> Unit = {},
    onRemoveFromQueue: (Int) -> Unit = {},
    onOpenAlbum: ((String) -> Unit)? = null,
    onOpenArtist: ((String?, String) -> Unit)? = null,
) {
    val activeStyle by SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle()
    val selectorOpen by SpotifyModState.playerStyleSelectorOpen.collectAsStateWithLifecycle()
    val lyricsOffsetMs by AppSettings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val host = remember { runCatching { PlayerPlatform.host }.getOrNull() }
    val outputFormat = host?.outputFormat?.collectAsStateWithLifecycle()?.value
    val haptics = LocalHapticFeedback.current

    // Shared overlay sheets across ALL Mochy styles (no more switching back to ORIGINAL!)
    var lyricsOpen by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var customizeOpen by remember { mutableStateOf(false) }
    var outputOpen by remember { mutableStateOf(false) }
    val mochyLandscape by SpotifyModState.mochyStyleLandscape.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Honor Bedside immediate landscape mode + Rotate toggle for turnable styles; restore automatically on exit/switch
    androidx.compose.runtime.DisposableEffect(activeStyle, mochyLandscape, selectorOpen) {
        val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()
        val shouldRotate = (activeStyle.isBedside || (activeStyle.turnable && mochyLandscape)) && !selectorOpen
        if (activity != null && shouldRotate) {
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            if (activity != null && shouldRotate) {
                activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Close sub-sheets cleanly when leaving alternate style or opening selector
    LaunchedEffect(activeStyle, selectorOpen) {
        if (activeStyle == PlayerStyle.ORIGINAL || selectorOpen) {
            lyricsOpen = false
            queueOpen = false
            customizeOpen = false
            outputOpen = false
        }
    }

    // Unified fallback reader for live playback position
    val livePosFallback = remember(song.videoId) {
        { SpotifyModState.livePositionReader?.invoke() ?: 0L }
    }
    // Single frame-synced position clock shared by EVERY Mochy style & Lyrics sheet
    val mochyPos = rememberMochyLivePosition(
        songId = song.videoId,
        isPlaying = isPlaying && !selectorOpen && activeStyle != PlayerStyle.ORIGINAL,
        isPreview = false,
        durationMs = durationMs,
        fallbackReader = livePosFallback,
    )

    // Prefer direct lyrics from MainActivity; gracefully fall back to SpotifyModState.activeLyricsEntries
    val fallbackEntries by SpotifyModState.activeLyricsEntries.collectAsStateWithLifecycle()
    val effectiveLyrics = remember(lyrics, fallbackEntries, song.videoId) {
        if (!lyrics.isNullOrEmpty()) {
            lyrics
        } else {
            fallbackEntries.map { e ->
                LyricLine(
                    timeMs = e.timeMs,
                    text = e.text,
                    sungUntilMs = e.endMs.takeIf { it > e.timeMs },
                )
            }
        }
    }

    val session = remember(
        song, queue, queueIndex, isPlaying, likeStatus, shuffleEnabled, repeatMode,
        autoplayEnabled, hasPrevious, hasNext, durationMs, effectiveLyrics,
        lyricsUnavailable, lyricsOffsetMs, outputFormat?.summary, mochyPos,
    ) {
        MochyPlayerSession(
            song = song,
            queue = queue,
            queueIndex = queueIndex,
            isPlaying = isPlaying,
            likeStatus = likeStatus,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
            autoplayEnabled = autoplayEnabled,
            hasPrevious = hasPrevious,
            hasNext = hasNext,
            durationMs = durationMs,
            lyrics = effectiveLyrics,
            lyricsUnavailable = lyricsUnavailable,
            lyricsOffsetMs = lyricsOffsetMs,
            outputFormatSummary = outputFormat?.summary.orEmpty(),
            positionProvider = { mochyPos.positionMs() },
            isPreview = false,
        )
    }

    val actions = remember(
        onPlayPause, onNext, onPrevious, onSeekTo, onToggleLike, onToggleShuffle,
        onCycleRepeat, onToggleAutoplay, onJumpToQueue, onRemoveFromQueue, onOpenMenu,
        onOpenAlbum, onOpenArtist, onDismissPlayer, durationMs,
    ) {
        MochyPlayerActions(
            onPlayPause = onPlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onSeekTo = onSeekTo,
            onSeekBy = { delta ->
                val target = (mochyPos.positionMs() + delta).coerceIn(0L, durationMs.coerceAtLeast(1L))
                onSeekTo(target)
            },
            onToggleLike = onToggleLike,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onToggleAutoplay = onToggleAutoplay,
            onJumpToQueue = onJumpToQueue,
            onRemoveFromQueue = onRemoveFromQueue,
            onOpenMenu = onOpenMenu,
            onOpenLyrics = { lyricsOpen = true },
            onOpenQueue = { queueOpen = true },
            onOpenAudioOutput = { outputOpen = true },
            onOpenCustomize = { customizeOpen = true },
            onOpenStyleSelector = { SpotifyModState.playerStyleSelectorOpen.value = true },
            onToggleLandscape = {
                SpotifyModState.mochyStyleLandscape.value = !SpotifyModState.mochyStyleLandscape.value
                SpotifyModPrefs.saveAll()
            },
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist,
            onDismissPlayer = onDismissPlayer,
        )
    }

    val tones = rememberMochyStyleTones(song.thumbnailUrl)

    // Back handling for open sub-sheets
    BackHandler(enabled = lyricsOpen || queueOpen || customizeOpen || outputOpen) {
        when {
            customizeOpen -> customizeOpen = false
            outputOpen -> outputOpen = false
            lyricsOpen -> lyricsOpen = false
            queueOpen -> queueOpen = false
        }
    }

    if (activeStyle != PlayerStyle.ORIGINAL) {
        val gestureGuard = remember { com.music.bitchord.ui.player.mochy.MochyGestureGuard() }
        val styleMenuBackdrop = rememberSnapshotBackdrop()
        LaunchedEffect(activeStyle, selectorOpen) {
            if (activeStyle == PlayerStyle.ORIGINAL || selectorOpen) styleMenuBackdrop.release()
        }
        DisposableEffect(Unit) {
            onDispose { styleMenuBackdrop.release() }
        }
        val zoomState = animateFloatAsState(
            targetValue = if (selectorOpen) 0.66f else 1f,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 260f),
            label = "mochyPlayerSelectorZoom",
        )
        val rounded28 = remember { RoundedCornerShape(28.dp) }
        val dismissOffsetY = remember { Animatable(0f) }
        val dismissScope = rememberCoroutineScope()

        CompositionLocalProvider(
            com.music.bitchord.ui.player.mochy.LocalMochyGestureGuard provides gestureGuard,
            LocalMochyMenuBackdrop provides styleMenuBackdrop,
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .graphicsLayer {
                    val z = zoomState.value
                    scaleX = z
                    scaleY = z
                    translationY = if (selectorOpen) 0f else dismissOffsetY.value
                    if (z < 0.995f || dismissOffsetY.value > 2f) {
                        clip = true
                        shape = rounded28
                    }
                }
                .pointerInput(selectorOpen, lyricsOpen, queueOpen, customizeOpen, outputOpen, gestureGuard) {
                    if (selectorOpen || lyricsOpen || queueOpen || customizeOpen || outputOpen) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val downEv = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                            val down = downEv.changes.firstOrNull { it.pressed && !it.previousPressed && !it.isConsumed }
                                ?: continue
                            if (gestureGuard.isLocked) continue
                            val downId = down.id
                            val downPos = down.position
                            val startMs = android.os.SystemClock.uptimeMillis()
                            while (true) {
                                val rem = (560L - (android.os.SystemClock.uptimeMillis() - startMs)).coerceAtLeast(1L)
                                val nextEv = withTimeoutOrNull(rem) {
                                    awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                                }
                                if (nextEv == null) {
                                    if (!gestureGuard.isLocked) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        SpotifyModState.playerStyleSelectorOpen.value = true
                                    }
                                    break
                                }
                                if (gestureGuard.isLocked) break
                                val ch = nextEv.changes.firstOrNull { it.id == downId }
                                if (ch == null || !ch.pressed || ch.isConsumed || (ch.position - downPos).getDistance() > 20f) {
                                    break
                                }
                            }
                        }
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .containSheetGestures()
                    .snapshotBackdropSource(styleMenuBackdrop, floor = Color.Black),
            ) {
                AnimatedContent(
                    targetState = activeStyle,
                    transitionSpec = {
                        (fadeIn(tween(240, easing = SmoothEase)) + scaleIn(tween(280, easing = SmoothEase), initialScale = 0.97f)) togetherWith
                            fadeOut(tween(180))
                    },
                    label = "mochyStyleDispatcher",
                ) { style ->
                    MochyStyleDispatcher(
                        style = style,
                        session = session,
                        position = mochyPos,
                        tones = tones,
                        actions = actions,
                    )
                }
            }

            // Safe top-edge swipe-down-to-dismiss handle (stays clear of Timeline/Lyrics/Turntable/Bedside/iPod gestures)
            if (!selectorOpen && !lyricsOpen && !queueOpen && !customizeOpen && !outputOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .fillMaxWidth(0.54f)
                        .height(28.dp)
                        .pointerInput(gestureGuard) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    dismissScope.launch {
                                        if (dismissOffsetY.value > 220f) {
                                            dismissOffsetY.animateTo(1600f, tween(210))
                                            dismissOffsetY.snapTo(0f)
                                            onDismissPlayer()
                                        } else {
                                            dismissOffsetY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 340f))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    dismissScope.launch {
                                        dismissOffsetY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 340f))
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (gestureGuard.isLocked) return@detectVerticalDragGestures
                                    if (dragAmount > 0f || dismissOffsetY.value > 0f) {
                                        change.consume()
                                        dismissScope.launch {
                                            dismissOffsetY.snapTo((dismissOffsetY.value + dragAmount).coerceAtLeast(0f))
                                        }
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!activeStyle.isBedside) {
                        Box(
                            Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.30f)),
                        )
                    }
                }
            }

            // Unified Shared Sheets across ALL Mochy styles
            MochyLyricsSheetOverlay(
                visible = lyricsOpen,
                session = session,
                position = mochyPos,
                tones = tones,
                onSeekTo = onSeekTo,
                onOpenQueue = { lyricsOpen = false; queueOpen = true },
                onDismiss = { lyricsOpen = false },
            )
            MochyQueueSheetOverlay(
                visible = queueOpen,
                session = session,
                actions = actions,
                tones = tones,
                onDismiss = { queueOpen = false },
            )
            MochyStyleCustomizeSheetOverlay(
                visible = customizeOpen,
                style = activeStyle,
                tones = tones,
                onDismiss = { customizeOpen = false },
            )
            if (outputOpen && host != null) {
                val outputs = host.rememberAudioOutputs()
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable { outputOpen = false },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(Color(0xFF16161B))
                            .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .clickable(enabled = false) {}
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = tr("Audio output", "Keluaran audio"),
                                    color = Color.White,
                                    fontFamily = MochyInterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                )
                                outputFormat?.summary?.takeIf { it.isNotBlank() }?.let { fmt ->
                                    Text(
                                        text = fmt,
                                        color = Color.White.copy(alpha = 0.60f),
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable { outputOpen = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (outputs.isEmpty()) {
                            Text(
                                text = tr("Using default system audio output", "Memakai keluaran audio bawaan sistem"),
                                color = Color.White.copy(alpha = 0.65f),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 13.5.sp,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        } else {
                            outputs.forEach { dev ->
                                val label = dev.name.ifBlank {
                                    when (dev.kind) {
                                        AudioOutputKind.BLUETOOTH -> "Bluetooth"
                                        AudioOutputKind.WIRED -> "Wired headphones"
                                        AudioOutputKind.USB -> "USB DAC"
                                        AudioOutputKind.HDMI -> "HDMI"
                                        AudioOutputKind.PHONE -> "Phone speaker"
                                        AudioOutputKind.OTHER -> "Audio output"
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (dev.isActive) Color.White else Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            host.selectAudioOutput(dev.id)
                                            outputOpen = false
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = label,
                                        color = if (dev.isActive) Color.Black else Color.White,
                                        fontFamily = MochyInterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (dev.isActive) {
                                        Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
        }
    }

    if (selectorOpen) {
        PlayerStyleSelectorOverlay(
            session = session,
            position = mochyPos,
            tones = tones,
            activeStyle = activeStyle,
            onSelect = { picked ->
                SpotifyModState.mediaPlayerStyle.value = picked
                SpotifyModState.mochyStyleLandscape.value = false
                SpotifyModState.playerStyleSelectorOpen.value = false
                SpotifyModPrefs.saveAll()
            },
            onCustomize = { picked ->
                SpotifyModState.mediaPlayerStyle.value = picked
                SpotifyModState.mochyStyleLandscape.value = false
                SpotifyModState.playerStyleSelectorOpen.value = false
                SpotifyModPrefs.saveAll()
                if (picked.editable) customizeOpen = true
            },
            onDismiss = {
                SpotifyModState.playerStyleSelectorOpen.value = false
            },
        )
    }
}

@Composable
private fun MochyStyleDispatcher(
    style: PlayerStyle,
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    actions: MochyPlayerActions,
) {
    when (style) {
        PlayerStyle.TURNTABLE -> MochyTurntableStyle(session, position, tones, actions)
        PlayerStyle.IPOD -> MochyIpodStyle(session, position, tones, actions)
        PlayerStyle.BEDSIDE -> MochyBedsideStyle(session, position, tones, actions)
        PlayerStyle.POSTER -> MochyPosterStyle(session, position, tones, actions)
        PlayerStyle.ORIGINAL -> OriginalPlayerPreviewCard(session, position, tones)
    }
}

@Composable
private fun OriginalPlayerPreviewCard(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
) {
    val palette = rememberArtworkPalette(imageUrl = session.song.thumbnailUrl, dark = true)
    val dur = session.safeDurationMs.toFloat()
    val frac = (position.positionMs().toFloat() / dur).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.wash, palette.background, Color.Black))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AsyncImage(
                model = session.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = session.song.title,
                color = Color.White,
                fontFamily = MochyInterFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = session.song.artist,
                color = Color.White.copy(alpha = 0.68f),
                fontFamily = MochyInterFontFamily,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(22.dp))
            // Live progress bar preview
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac.coerceAtLeast(0.02f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)))
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
                )
                Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)))
            }
            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = tr("BERYL DEFAULT · LIQUID GLASS", "BAWAAN BERYL · LIQUID GLASS"),
                    color = tones.inkSoft,
                    fontFamily = MochyInterFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.12.em,
                )
            }
        }
    }
}

// =================================================================================================
// EXACT MOCHY-MUSIC PLAYER SELECTOR (vid1 00:23 & vid2 00:26 — PlayerSelector.kt)
// =================================================================================================

@Composable
fun PlayerStyleSelectorOverlay(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    activeStyle: PlayerStyle,
    onSelect: (PlayerStyle) -> Unit,
    onCustomize: (PlayerStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val styles = remember { PlayerStyle.entries }
    val initialIdx = remember { styles.indexOf(activeStyle).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialIdx, pageCount = { styles.size })
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var lockMode by remember { mutableStateOf(false) }
    val lockLabels = remember { listOf("Turntable", "Bedside", "Off") }
    val lockPager = rememberPagerState(initialPage = 0, pageCount = { lockLabels.size })

    val enterAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enterAnim.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 210f)) }

    var backProgress by remember { mutableStateOf(0f) }
    PredictiveBackHandler { flow ->
        try {
            flow.collect { ev -> backProgress = ev.progress }
            onDismiss()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val livePreviewSession = remember(session) {
        session.copy(isPreview = true, isPlaying = session.isPlaying)
    }
    val pausedPreviewSession = remember(session) {
        session.copy(isPreview = true, isPlaying = false)
    }

    val currentStyle = styles[pagerState.currentPage]
    val subtitleText = if (lockMode) lockLabels[lockPager.currentPage] else currentStyle.label
    val cardShape = remember { RoundedCornerShape(30.dp) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = enterAnim.value * (1f - backProgress * 0.25f)
                alpha = enterAnim.value * (1f - backProgress * 0.35f)
                scaleX = 0.94f + 0.06f * p
                scaleY = 0.94f + 0.06f * p
            }
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val wide = maxWidth > maxHeight
        val horizPad = if (wide) maxWidth * 0.22f else 56.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Exact Mochy Header: < back circle left, Styles / subtitle centered, [♪ | 🔒] mode pill right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 22.dp, end = 22.dp)
                    .height(40.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { onDismiss() },
                ) {
                    Image(
                        painter = painterResource(R.drawable.arrow_back_ios),
                        contentDescription = "Back",
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(15.dp).offset(x = (-0.5).dp),
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (lockMode) tr("Lock screen", "Layar kunci") else tr("Styles", "Gaya"),
                        color = Color.White,
                        fontFamily = MochyInterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = (-0.05).em,
                    )
                    Text(
                        text = subtitleText,
                        color = Color.White.copy(alpha = 0.65f),
                        fontFamily = MochyInterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = (-0.03).em,
                    )
                }

                MochySelectorModePill(
                    lockMode = lockMode,
                    onSelectMode = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lockMode = it
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Spacer(Modifier.height(if (wide) 12.dp else 18.dp))

            if (!lockMode) {
                var preloadCount by remember { mutableIntStateOf(0) }
                LaunchedEffect(Unit) {
                    delay(180L)
                    preloadCount = 1
                }
                val styleFling = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = 0.25f,
                )
                HorizontalPager(
                    state = pagerState,
                    flingBehavior = styleFling,
                    beyondViewportPageCount = preloadCount,
                    contentPadding = PaddingValues(horizontal = horizPad),
                    pageSpacing = 14.dp,
                    key = { styles[it].key },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { pageIdx ->
                    val style = styles[pageIdx]
                    val isCurrent = pageIdx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                                val dist = kotlin.math.abs(pageOffset)
                                val sc = 1f - dist * 0.04f
                                scaleX = sc
                                scaleY = sc
                                alpha = 1f - dist * 0.28f
                            }
                            .clip(cardShape)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = if (isCurrent) 0.24f else 0.14f),
                                shape = cardShape,
                            ),
                    ) {
                        ScaledMochyPreviewFrame(
                            style = style,
                            session = if (isCurrent) livePreviewSession else pausedPreviewSession,
                            position = position,
                            tones = tones,
                        )
                        // Transparent click catcher sitting above preview content:
                        // yields cleanly to HorizontalPager drags, selects center card on tap,
                        // and scrolls smoothly to side cards on tap.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isCurrent) onSelect(style)
                                    else scope.launch { pagerState.animateScrollToPage(pageIdx) }
                                },
                        )
                    }
                }
            } else {
                val lockFling = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                    state = lockPager,
                    snapPositionalThreshold = 0.25f,
                )
                HorizontalPager(
                    state = lockPager,
                    flingBehavior = lockFling,
                    contentPadding = PaddingValues(horizontal = horizPad),
                    pageSpacing = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { pageIdx ->
                    val label = lockLabels[pageIdx]
                    val isCurrent = pageIdx == lockPager.currentPage
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(cardShape)
                            .background(Color(0xFF0E0E10))
                            .border(1.dp, Color.White.copy(alpha = if (isCurrent) 0.22f else 0.14f), cardShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!isCurrent) scope.launch { lockPager.animateScrollToPage(pageIdx) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.lock),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.52f)),
                                modifier = Modifier.size(30.dp),
                            )
                            Text(
                                text = label,
                                color = Color.White,
                                fontFamily = MochyInterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = (-0.04).em,
                            )
                            Text(
                                text = if (label == "Off") tr("System lock screen", "Layar kunci bawaan") else tr("Lock screen style preview", "Pratinjau gaya layar kunci"),
                                color = Color.White.copy(alpha = 0.52f),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            // Centered indicator dots + Edit & Set dark pills (exact Mochy PlayerSelector!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = if (wide) 14.dp else 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val count = if (lockMode) lockLabels.size else styles.size
                val current = if (lockMode) lockPager.currentPage else pagerState.currentPage
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(count) { i ->
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (i == current) 0.92f else 0.28f)),
                        )
                    }
                }

                val editable = !lockMode && currentStyle.editable
                Row(
                    modifier = Modifier
                        .then(if (wide) Modifier.widthIn(max = 440.dp) else Modifier)
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochySelectorCardButton(
                        label = tr("Edit", "Ubah"),
                        enabled = editable,
                        dimmed = !editable,
                        onClick = { onCustomize(currentStyle) },
                        modifier = Modifier.weight(1f),
                    )
                    MochySelectorCardButton(
                        label = tr("Set", "Pakai"),
                        enabled = true,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (lockMode) {
                                lockMode = false
                            } else {
                                onSelect(currentStyle)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MochySelectorModePill(
    lockMode: Boolean,
    onSelectMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerFill by animateColorAsState(
        targetValue = if (!lockMode) Color.White.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(220),
        label = "pillPlayerFill",
    )
    val lockFill by animateColorAsState(
        targetValue = if (lockMode) Color.White.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(220),
        label = "pillLockFill",
    )
    val playerTint by animateColorAsState(
        targetValue = if (!lockMode) Color.White else Color.White.copy(alpha = 0.52f),
        animationSpec = tween(220),
        label = "pillPlayerTint",
    )
    val lockTint by animateColorAsState(
        targetValue = if (lockMode) Color.White else Color.White.copy(alpha = 0.52f),
        animationSpec = tween(220),
        label = "pillLockTint",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(3.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 36.dp, height = 28.dp)
                .clip(RoundedCornerShape(50))
                .background(playerFill)
                .clickable { onSelectMode(false) },
        ) {
            Image(
                painter = painterResource(R.drawable.music_note),
                contentDescription = "Player styles",
                colorFilter = ColorFilter.tint(playerTint),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(16.dp)
                .background(Color.White.copy(alpha = 0.80f)),
        )
        Spacer(Modifier.width(4.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 36.dp, height = 28.dp)
                .clip(RoundedCornerShape(50))
                .background(lockFill)
                .clickable { onSelectMode(true) },
        ) {
            Image(
                painter = painterResource(R.drawable.lock),
                contentDescription = "Lock screen styles",
                colorFilter = ColorFilter.tint(lockTint),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun MochySelectorCardButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = if (dimmed) 0.06f else 0.15f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = if (dimmed) 0.35f else 1f),
            fontFamily = MochyInterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            letterSpacing = (-0.05).em,
        )
    }
}

/** Scales a live phone-sized style cleanly inside a selector carousel card with zero cropping (matching Mochy PlayerSelector). */
@Composable
private fun ScaledMochyPreviewFrame(
    style: PlayerStyle,
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
) {
    val baseDensity = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val outerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val outerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val outerWInt = constraints.maxWidth.coerceAtLeast(1)
        val outerHInt = constraints.maxHeight.coerceAtLeast(1)
        val virtualWPx = with(baseDensity) { 390.dp.roundToPx() }.coerceAtLeast(1)
        val virtualHPx = (virtualWPx.toFloat() * (outerH / outerW)).toInt().coerceAtLeast(1)
        val scale = (outerW / virtualWPx.toFloat()).coerceAtLeast(0.1f)

        Box(
            modifier = Modifier
                .layout { measurable, _ ->
                    val p = measurable.measure(Constraints.fixed(virtualWPx, virtualHPx))
                    layout(outerWInt, outerHInt) {
                        p.place((outerWInt - virtualWPx) / 2, (outerHInt - virtualHPx) / 2)
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            MochyStyleDispatcher(
                style = style,
                session = session,
                position = position,
                tones = tones,
                actions = NoOpMochyActions,
            )
        }
    }
}
