package com.music.bitchord.ui.player

import com.music.bitchord.ui.tr
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import android.os.Build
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.onSizeChanged
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    sheetMotion: PlayerSheetMotion? = null,
) {
    val activeStyle by SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle()
    val selectorOpen by SpotifyModState.playerStyleSelectorOpen.collectAsStateWithLifecycle()
    val lyricsOffsetMs by AppSettings.lyricsOffsetMs.collectAsStateWithLifecycle()
    val hideStatusBarSetting by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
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

    val hostView = androidx.compose.ui.platform.LocalView.current
    val isClosing = sheetMotion?.isClosing == true
    val hideStatusBar = (activeStyle.isBedside || (activeStyle != PlayerStyle.ORIGINAL && hideStatusBarSetting)) && !selectorOpen && !isClosing
    val shouldRotate = (activeStyle.isBedside || (activeStyle.turnable && mochyLandscape)) && !selectorOpen

    // Keep screen awake across ALL media player styles while mounted
    DisposableEffect(hostView) {
        val prev = hostView.keepScreenOn
        hostView.keepScreenOn = true
        onDispose {
            hostView.keepScreenOn = prev
        }
    }

    // Manage landscape orientation independently so status bar can animate back in smoothly mid-close
    DisposableEffect(shouldRotate, context) {
        val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()
        if (activity != null && shouldRotate) {
            runCatching {
                activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
        onDispose {
            if (activity != null && shouldRotate) {
                runCatching {
                    activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
    }

    // Honor Bedside & Hide Status Bar setting, revealing status bars smoothly as soon as close starts
    androidx.compose.runtime.DisposableEffect(hideStatusBar, hostView) {
        val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()
        val dialogWindow = generateSequence(hostView.parent) { it.parent }
            .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
            .firstOrNull()
            ?.window
        // Hide status bar ONLY on the player's own Dialog window when present so HomeScreen behind it never shifts or jumps on close
        val targetWindows = listOfNotNull(dialogWindow ?: activity?.window).distinct()
        val prevCutoutModes = if (hideStatusBar && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            targetWindows.associateWith { it.attributes.layoutInDisplayCutoutMode }
        } else {
            emptyMap()
        }

        fun applyHiddenStatusBars() {
            targetWindows.forEach { win ->
                runCatching {
                    val controller = androidx.core.view.WindowCompat.getInsetsController(win, win.decorView)
                    controller.systemBarsBehavior =
                        androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val lp = win.attributes
                        if (lp.layoutInDisplayCutoutMode != android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                            lp.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                            win.attributes = lp
                        }
                    }
                }
            }
        }

        fun restoreStatusBars() {
            targetWindows.forEach { win ->
                runCatching {
                    @Suppress("DEPRECATION")
                    win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        prevCutoutModes[win]?.let { prev ->
                            val lp = win.attributes
                            lp.layoutInDisplayCutoutMode = prev
                            win.attributes = lp
                        }
                    }
                    val controller = androidx.core.view.WindowCompat.getInsetsController(win, win.decorView)
                    controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                }
            }
        }

        val focusListener = if (hideStatusBar && hostView.viewTreeObserver.isAlive) {
            android.view.ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                if (hasFocus) applyHiddenStatusBars()
            }.also { hostView.viewTreeObserver.addOnWindowFocusChangeListener(it) }
        } else null
        if (hideStatusBar) {
            applyHiddenStatusBars()
            hostView.post { applyHiddenStatusBars() }
        } else {
            restoreStatusBars()
        }
        onDispose {
            if (focusListener != null && hostView.viewTreeObserver.isAlive) {
                runCatching { hostView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener) }
            }
            if (hideStatusBar) restoreStatusBars()
        }
    }
    LaunchedEffect(hideStatusBar, hostView) {
        if (hideStatusBar) {
            delay(220L)
            val dialogWin = generateSequence(hostView.parent) { it.parent }
                .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
                .firstOrNull()
                ?.window
            dialogWin?.let { win ->
                runCatching {
                    val c = androidx.core.view.WindowCompat.getInsetsController(win, win.decorView)
                    c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    c.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                }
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

    val bedsideEnterZoom = remember { Animatable(1f) }
    val bedsideEnterBlur = remember { Animatable(0f) }
    var bedsideTransitionActive by remember { mutableStateOf(false) }
    var isViewportWide by remember { mutableStateOf(false) }
    val bedsideEntryScope = rememberCoroutineScope()

    if (activeStyle != PlayerStyle.ORIGINAL && !selectorOpen) {
        val gestureGuard = remember { com.music.bitchord.ui.player.mochy.MochyGestureGuard() }
        val styleMenuBackdrop = rememberSnapshotBackdrop()
        LaunchedEffect(activeStyle, selectorOpen) {
            if (activeStyle == PlayerStyle.ORIGINAL || selectorOpen) styleMenuBackdrop.release()
        }
        DisposableEffect(Unit) {
            onDispose { styleMenuBackdrop.release() }
        }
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
                .onSizeChanged { isViewportWide = it.width > it.height }
                .graphicsLayer {
                    val z = bedsideEnterZoom.value
                    scaleX = z
                    scaleY = z
                    translationX = 0f
                    translationY = dismissOffsetY.value
                    if (z < 0.995f || kotlin.math.abs(dismissOffsetY.value) > 2f) {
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
                                if (ch == null || !ch.pressed || ch.isConsumed || (ch.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                                    break
                                }
                            }
                        }
                    }
                }
                .pointerInput(selectorOpen, lyricsOpen, queueOpen, customizeOpen, outputOpen, gestureGuard, activeStyle, sheetMotion) {
                    if (selectorOpen || lyricsOpen || queueOpen || customizeOpen || outputOpen) return@pointerInput
                    val slop = viewConfiguration.touchSlop
                    awaitPointerEventScope {
                        while (true) {
                            val downEv = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                            val down = downEv.changes.firstOrNull { it.pressed && !it.previousPressed && !it.isConsumed }
                                ?: continue
                            if (gestureGuard.isLocked) continue
                            val downId = down.id
                            val startPos = down.position
                            var prevY = down.position.y
                            var draggingBack = false
                            var pullingSheet = false
                            var totalDy = 0f
                            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                            tracker.addPosition(down.uptimeMillis, down.position)
                            while (true) {
                                val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                                val ch = ev.changes.firstOrNull { it.id == downId } ?: break
                                if (gestureGuard.isLocked || (ch.isConsumed && !draggingBack)) {
                                    if (pullingSheet && sheetMotion != null) {
                                        sheetMotion.release(0f)
                                    } else if (draggingBack) {
                                        dismissScope.launch {
                                            dismissOffsetY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 340f))
                                        }
                                    }
                                    break
                                }
                                if (!ch.pressed) {
                                    if (pullingSheet && sheetMotion != null) {
                                        sheetMotion.release(tracker.calculateVelocity().y)
                                    } else if (draggingBack) {
                                        val finalDy = totalDy
                                        if (finalDy < -180f) {
                                            dismissScope.launch {
                                                dismissOffsetY.snapTo(0f)
                                                onDismissPlayer()
                                            }
                                        } else {
                                            dismissScope.launch {
                                                dismissOffsetY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 340f))
                                            }
                                        }
                                    }
                                    break
                                }
                                val dx = ch.position.x - startPos.x
                                val dy = ch.position.y - startPos.y
                                val deltaY = ch.position.y - prevY
                                prevY = ch.position.y
                                tracker.addPosition(ch.uptimeMillis, ch.position)
                                if (!draggingBack) {
                                    if (kotlin.math.hypot(dx, dy) < slop * 1.4f) continue
                                    // Yield if horizontal or child-owned (pagers, timelines, sliders, lists)
                                    if (kotlin.math.abs(dy) <= kotlin.math.abs(dx) * 1.35f) break
                                    draggingBack = true
                                    pullingSheet = dy > 0f && sheetMotion != null
                                }
                                totalDy = dy
                                ch.consume()
                                if (pullingSheet && sheetMotion != null) {
                                    sheetMotion.dragFromOpen(deltaY)
                                } else {
                                    dismissScope.launch {
                                        dismissOffsetY.snapTo((dy * 0.45f).coerceAtMost(0f))
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            if (true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                if (bedsideEnterBlur.value > 0.4f) {
                    val veilAlpha = (bedsideEnterBlur.value / 20f).coerceIn(0f, 1f) *
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.36f else 0.52f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = veilAlpha)),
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
                    if (!activeStyle.isBedside && activeStyle != PlayerStyle.TURNTABLE) {
                        Box(
                            Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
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
                actions = actions,
                onOpenQueue = { lyricsOpen = false; queueOpen = true },
                onDismiss = { lyricsOpen = false },
            )
            MochyQueueSheetOverlay(
                visible = queueOpen,
                session = session,
                actions = actions,
                tones = tones,
                position = mochyPos,
                onOpenLyrics = { queueOpen = false; lyricsOpen = true },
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
                if (picked == PlayerStyle.BEDSIDE && activeStyle != PlayerStyle.BEDSIDE) {
                    bedsideEntryScope.launch {
                        bedsideTransitionActive = true
                        try {
                            bedsideEnterZoom.snapTo(0.90f)
                            bedsideEnterBlur.snapTo(0f)
                            SpotifyModState.mediaPlayerStyle.value = picked
                            SpotifyModState.mochyStyleLandscape.value = false
                            SpotifyModState.playerStyleSelectorOpen.value = false
                            SpotifyModPrefs.saveAll()
                            withTimeoutOrNull(320L) {
                                snapshotFlow { isViewportWide }.first { it }
                            }
                            bedsideEnterZoom.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 280f),
                            )
                        } finally {
                            bedsideTransitionActive = false
                        }
                    }
                } else {
                    bedsideTransitionActive = false
                    bedsideEntryScope.launch {
                        bedsideEnterZoom.snapTo(0.95f)
                        bedsideEnterBlur.snapTo(0f)
                        SpotifyModState.mediaPlayerStyle.value = picked
                        SpotifyModState.mochyStyleLandscape.value = false
                        SpotifyModState.playerStyleSelectorOpen.value = false
                        SpotifyModPrefs.saveAll()
                        bedsideEnterZoom.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.90f, stiffness = 340f),
                        )
                    }
                }
            },
            onCustomize = { picked ->
                SpotifyModState.mediaPlayerStyle.value = picked
                SpotifyModState.mochyStyleLandscape.value = false
                SpotifyModState.playerStyleSelectorOpen.value = false
                SpotifyModPrefs.saveAll()
                if (picked.editable) customizeOpen = true
            },
            onDismiss = {
                bedsideEntryScope.launch {
                    bedsideEnterZoom.snapTo(0.96f)
                    SpotifyModState.playerStyleSelectorOpen.value = false
                    bedsideEnterZoom.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 360f),
                    )
                }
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
        PlayerStyle.ORIGINAL -> Unit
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
    val context = LocalContext.current
    val isId = com.music.bitchord.ui.AppLocale.isIndonesian()

    var lockMode by remember { mutableStateOf(SpotifyModState.openSelectorLockMode.value) }
    LaunchedEffect(Unit) {
        if (SpotifyModState.openSelectorLockMode.value) {
            lockMode = true
            SpotifyModState.openSelectorLockMode.value = false
        }
    }

    val enterAnim = remember { Animatable(0f) }
    val exitAnim = remember { Animatable(0f) }
    var exiting by remember { mutableStateOf(false) }
    val selectorExitEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }
    val triggerSelect: (PlayerStyle) -> Unit = { picked ->
        if (!exiting) {
            exiting = true
            scope.launch {
                exitAnim.animateTo(1f, tween(160, easing = selectorExitEase))
                onSelect(picked)
            }
        }
    }
    val triggerDismiss: () -> Unit = {
        if (!exiting) {
            exiting = true
            scope.launch {
                exitAnim.animateTo(1f, tween(150, easing = selectorExitEase))
                onDismiss()
            }
        }
    }
    LaunchedEffect(Unit) {
        enterAnim.animateTo(1f, spring(dampingRatio = 0.90f, stiffness = 360f))
    }

    PredictiveBackHandler { flow ->
        try {
            flow.collect { }
            triggerDismiss()
        } catch (_: CancellationException) {
        }
    }

    val currentStyle = styles[pagerState.currentPage.coerceIn(0, styles.lastIndex)]
    val cardShape = remember { RoundedCornerShape(30.dp) }
    val pausedPreviewSession = remember(session) { session.copy(isPreview = true, isPlaying = false) }
    val chromeVisibility = (enterAnim.value * (1f - exitAnim.value)).coerceIn(0f, 1f)
    var settledPreviewPage by remember { mutableIntStateOf(-1) }
    LaunchedEffect(pagerState, lockMode, exiting) {
        if (lockMode || exiting) {
            settledPreviewPage = -1
            return@LaunchedEffect
        }
        snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .collect { (scrolling, page) ->
                if (scrolling) {
                    settledPreviewPage = -1
                } else {
                    delay(240L)
                    if (!pagerState.isScrollInProgress && pagerState.settledPage == page) {
                        settledPreviewPage = page
                    }
                }
            }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = chromeVisibility }
            .background(Color.Black),
    ) {
        val wide = maxWidth > maxHeight
        val horizPad = if (wide) maxWidth * 0.24f else 48.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header: < back circle left, title/subtitle centered, [♪ | 🔒] mode pill right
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
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { triggerDismiss() },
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
                        text = if (lockMode) {
                            com.music.bitchord.ui.trUi("Lock screen", "Layar kunci")
                        } else {
                            com.music.bitchord.ui.trUi("Styles", "Gaya")
                        },
                        color = Color.White,
                        fontFamily = MochyInterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = (-0.05).em,
                    )
                    Text(
                        text = if (lockMode) {
                            com.music.bitchord.ui.trUi("Beryl Lock Screen Player", "Pemutar Layar Kunci Beryl")
                        } else {
                            currentStyle.label
                        },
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

            if (!lockMode) {
                Spacer(Modifier.height(if (wide) 12.dp else 18.dp))
                val fling = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = 0.22f,
                )
                HorizontalPager(
                    state = pagerState,
                    flingBehavior = fling,
                    beyondViewportPageCount = 0,
                    contentPadding = PaddingValues(horizontal = horizPad),
                    pageSpacing = 14.dp,
                    key = { styles[it].key },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { pageIdx ->
                    val style = styles[pageIdx]
                    val isCurrent = pageIdx == pagerState.currentPage
                    val isApplied = style == activeStyle
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                                val dist = kotlin.math.abs(pageOffset)
                                val enterScale = 1.10f - 0.10f * enterAnim.value
                                val exitScale = 1f + 0.08f * exitAnim.value
                                val focusScale = if (isCurrent) enterScale * exitScale else (1f - dist * 0.055f)
                                scaleX = focusScale
                                scaleY = focusScale
                                val sideFade = if (isCurrent) 1f else (1f - exitAnim.value)
                                alpha = ((1f - dist * 0.26f) * sideFade).coerceIn(0f, 1f)
                            }
                            .clip(cardShape)
                            .background(Color(0xFF101012))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = if (isCurrent) 0.28f else 0.12f),
                                shape = cardShape,
                            )
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!isCurrent) {
                                    scope.launch { pagerState.animateScrollToPage(pageIdx) }
                                } else {
                                    triggerSelect(style)
                                }
                            },
                    ) {
                        LightweightStylePreviewCard(
                            style = style,
                            title = session.song.title,
                            artist = session.song.artist,
                            artworkUrl = session.song.thumbnailUrl,
                            accent = tones.accent,
                        )
                        val showSettledPreview = pageIdx == settledPreviewPage && !exiting && !lockMode
                        if (showSettledPreview) {
                            if (style != PlayerStyle.ORIGINAL) {
                                ScaledMochyPreviewFrame(
                                    style = style,
                                    session = pausedPreviewSession,
                                    position = position,
                                    tones = tones,
                                )
                            } else {
                                OriginalAuthenticPreviewCard(
                                    session = pausedPreviewSession,
                                    position = position,
                                    tones = tones,
                                )
                            }
                        }
                        if (isApplied) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 16.dp, end = 16.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.92f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF141416),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = com.music.bitchord.ui.trUi("Active", "Aktif"),
                                    color = Color(0xFF141416),
                                    fontFamily = MochyInterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                    }
                }

                // Indicator dots + Edit & Set pills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = if (wide) 14.dp else 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(styles.size) { i ->
                            Box(
                                Modifier
                                    .size(if (i == pagerState.currentPage) 7.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (i == pagerState.currentPage) 0.95f else 0.28f)),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .then(if (wide) Modifier.widthIn(max = 440.dp) else Modifier)
                            .fillMaxWidth()
                            .padding(horizontal = 30.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MochySelectorCardButton(
                            label = com.music.bitchord.ui.trUi("Edit", "Ubah"),
                            enabled = currentStyle.editable,
                            dimmed = !currentStyle.editable,
                            onClick = { onCustomize(currentStyle) },
                            modifier = Modifier.weight(1f),
                        )
                        MochySelectorCardButton(
                            label = com.music.bitchord.ui.trUi("Set", "Pakai"),
                            enabled = true,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                triggerSelect(currentStyle)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                // BitChord v1.12 Lock Screen Player control sheet (replaces legacy Mochy lock screen)
                BitChordLockScreenSelectorPanel(
                    context = context,
                    isId = isId,
                    artworkUrl = session.song.thumbnailUrl,
                    songTitle = session.song.title,
                    songArtist = session.song.artist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                )
            }
        }

        // First-install Step 2 tutorial
        PlayerStyleSwipeTutorialOverlay(
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/**
 * Ultra-light culled preview card rendered while the Style Selector is open.
 * Zero live players, zero video Canvas, zero FFT/spectrum ticks, zero Modifier.blur.
 */
@Composable
private fun LightweightStylePreviewCard(
    style: PlayerStyle,
    title: String,
    artist: String,
    artworkUrl: String?,
    accent: Color,
) {
    val bgBrush = remember(style, accent) {
        when (style) {
            PlayerStyle.ORIGINAL -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), Color(0xFF141418), Color.Black))
            PlayerStyle.TURNTABLE -> Brush.verticalGradient(listOf(Color(0xFF231F1B), Color(0xFF12100E), Color.Black))
            PlayerStyle.IPOD -> Brush.verticalGradient(listOf(Color(0xFFD8D9DE), Color(0xFFBFC1C8)))
            PlayerStyle.BEDSIDE -> Brush.horizontalGradient(listOf(Color(0xFF15161A), Color(0xFF0A0A0D)))
            PlayerStyle.POSTER -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.62f), Color(0xFF0D0D10)))
        }
    }
    val fg = if (style == PlayerStyle.IPOD) Color(0xFF18181B) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush),
    ) {
        when (style) {
            PlayerStyle.ORIGINAL -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                    )
                    Spacer(Modifier.height(22.dp))
                    Text(title, color = fg, fontFamily = MochyInterFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(artist, color = fg.copy(alpha = 0.65f), fontFamily = MochyInterFontFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth(0.82f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))) {
                        Box(Modifier.fillMaxWidth(0.38f).height(4.dp).clip(CircleShape).background(Color.White))
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)))
                        Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("DEFAULT · LIQUID GLASS", color = fg.copy(alpha = 0.55f), fontFamily = MochyInterFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.em)
                }
            }
            PlayerStyle.TURNTABLE -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth(0.80f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(Color(0xFF141416))
                            .border(2.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                    ) {
                        Box(Modifier.fillMaxSize(0.76f).clip(CircleShape).border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape))
                        Box(Modifier.fillMaxSize(0.58f).clip(CircleShape).border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape))
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(0.44f).clip(CircleShape),
                        )
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF141416)))
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(title, color = fg, fontFamily = MochyInterFontFamily, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(artist, color = fg.copy(alpha = 0.62f), fontFamily = MochyInterFontFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Text("VINYL DECK", color = fg.copy(alpha = 0.45f), fontFamily = MochyInterFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.14.em)
                }
            }
            PlayerStyle.IPOD -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFEFF1F5))
                            .border(2.dp, Color(0xFF3A3A40), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth(0.68f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(title, color = Color(0xFF111113), fontFamily = MochyInterFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, color = Color(0xFF55555C), fontFamily = MochyInterFontFamily, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(126.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color(0xFFB4B6BE), CircleShape),
                    ) {
                        Text("MENU", color = Color(0xFF7B7E86), fontFamily = MochyInterFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFC8CAD2)))
                    }
                }
            }
            PlayerStyle.BEDSIDE -> {
                Row(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth(0.88f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(title, color = fg, fontFamily = MochyInterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("09:41", color = fg, fontFamily = MochyInterFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.fillMaxWidth(0.92f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.72f)))
                        Box(Modifier.fillMaxWidth(0.75f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
                        Box(Modifier.fillMaxWidth(0.84f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
                        Spacer(Modifier.height(4.dp))
                        Text("LANDSCAPE", color = fg.copy(alpha = 0.50f), fontFamily = MochyInterFontFamily, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.12.em)
                    }
                }
            }
            PlayerStyle.POSTER -> {
                Box(Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.78f },
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.92f)))),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
                    ) {
                        Text("POSTER", color = Color.White.copy(alpha = 0.65f), fontFamily = MochyInterFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.16.em)
                        Spacer(Modifier.height(4.dp))
                        Text(title, color = Color.White, fontFamily = MochyInterFontFamily, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(artist, color = Color.White.copy(alpha = 0.75f), fontFamily = MochyInterFontFamily, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(8, 16, 12, 22, 14, 24, 18, 10, 20, 14, 9, 17).forEach { h ->
                                Box(Modifier.width(3.dp).height(h.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * BitChord v1.12 Lock Screen Player controls wired to the Style Selector's top-right Lock icon.
 * Strictly replaces the legacy Mochy lock screen edit sheet and honors LockScreenAccess (including MIUI/HyperOS).
 */
@Composable
private fun BitChordLockScreenSelectorPanel(
    context: android.content.Context,
    isId: Boolean,
    artworkUrl: String?,
    songTitle: String,
    songArtist: String,
    modifier: Modifier = Modifier,
) {
    val enabled by AppSettings.lockScreenPlayer.collectAsStateWithLifecycle()
    val largeClock by AppSettings.lockScreenLargeClock.collectAsStateWithLifecycle()
    val animatedArt by AppSettings.lockScreenAnimatedArtwork.collectAsStateWithLifecycle()
    val tallArt by AppSettings.lockScreenTallArtwork.collectAsStateWithLifecycle()
    val whenPaused by AppSettings.lockScreenWhenPaused.collectAsStateWithLifecycle()
    val quickActions by AppSettings.lockScreenQuickActions.collectAsStateWithLifecycle()
    val keepAwake by AppSettings.lockScreenKeepAwake.collectAsStateWithLifecycle()

    var granted by remember { mutableStateOf(com.music.bitchord.ui.lockscreen.LockScreenAccess.granted(context)) }
    var pendingEnable by remember { mutableStateOf(false) }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        val nowGranted = com.music.bitchord.ui.lockscreen.LockScreenAccess.granted(context)
        granted = nowGranted
        if (pendingEnable && nowGranted) {
            pendingEnable = false
            AppSettings.setLockScreenPlayer(true)
        } else if (!nowGranted) {
            pendingEnable = false
        }
    }

    val setEnabled: (Boolean) -> Unit = { next ->
        if (next && !com.music.bitchord.ui.lockscreen.LockScreenAccess.granted(context)) {
            pendingEnable = true
            com.music.bitchord.ui.lockscreen.LockScreenAccess.openNextMissing(context)
        } else {
            pendingEnable = false
            AppSettings.setLockScreenPlayer(next)
        }
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
    ) {
        item {
            // Static lightweight visual preview of BitChord's glass-clock lock screen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1D1D22), Color(0xFF0A0A0D))))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.28f },
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    if (largeClock) {
                        Text("09:41", color = Color.White.copy(alpha = 0.92f), fontFamily = MochyInterFontFamily, fontSize = 44.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.04).em)
                    } else {
                        Text("09:41  ·  $songTitle", color = Color.White.copy(alpha = 0.88f), fontFamily = MochyInterFontFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        AsyncImage(
                            model = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Column(Modifier.widthIn(max = 170.dp)) {
                            Text(songTitle, color = Color.White, fontFamily = MochyInterFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(songArtist, color = Color.White.copy(alpha = 0.65f), fontFamily = MochyInterFontFamily, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        if (!granted) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF332614))
                        .border(1.dp, Color(0xFFFFB74D).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .clickable {
                            pendingEnable = true
                            com.music.bitchord.ui.lockscreen.LockScreenAccess.openNextMissing(context)
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = if (isId) "Izinkan Akses Overlay" else "Allow Overlay Access",
                            color = Color(0xFFFFD180),
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        )
                        Text(
                            text = if (isId) "Ketuk untuk mengaktifkan izin tampil di atas aplikasi lain / layar kunci" else "Tap to grant Display over other apps / lock screen permission",
                            color = Color.White.copy(alpha = 0.78f),
                            fontFamily = MochyInterFontFamily,
                            fontSize = 11.5.sp,
                        )
                    }
                    Text(
                        text = if (isId) "Buka" else "Grant",
                        color = Color.Black,
                        fontFamily = MochyInterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFFB74D))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        item {
            LockToggleCardRow(
                title = if (isId) "Pemutar Layar Kunci" else "Lock Screen Player",
                subtitle = if (isId) "Aktifkan pemutar layar penuh saat layar mati" else "Show full-screen player over keyguard when screen turns off",
                checked = enabled && granted,
                onToggle = { setEnabled(!(enabled && granted)) },
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    true to (if (isId) "Jam Besar" else "Large Clock"),
                    false to (if (isId) "Jam Ringkas" else "Compact"),
                ).forEach { (isLarge, label) ->
                    val sel = largeClock == isLarge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Color.White else Color.White.copy(alpha = 0.10f))
                            .clickable { AppSettings.setLockScreenLargeClock(isLarge) },
                    ) {
                        Text(
                            text = label,
                            color = if (sel) Color.Black else Color.White,
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
        item {
            LockToggleCardRow(
                title = if (isId) "Sampul Animasi / Canvas" else "Animated Artwork / Canvas",
                subtitle = if (isId) "Putar Canvas atau motion cover di layar kunci" else "Play Canvas and motion covers over the lock screen",
                checked = animatedArt,
                onToggle = { AppSettings.setLockScreenAnimatedArtwork(!animatedArt) },
            )
        }
        item {
            LockToggleCardRow(
                title = if (isId) "Sampul Tinggi (3:4)" else "Tall Artwork (3:4)",
                subtitle = if (isId) "Potong sampul diam ke rasio tinggi" else "Crop still covers to a tall 3:4 portrait frame",
                checked = tallArt,
                onToggle = { AppSettings.setLockScreenTallArtwork(!tallArt) },
            )
        }
        item {
            LockToggleCardRow(
                title = if (isId) "Tampilkan Saat Dijeda" else "Show While Paused",
                subtitle = if (isId) "Tetap muncul meski musik sedang pause" else "Also appear when playback is paused",
                checked = whenPaused,
                onToggle = { AppSettings.setLockScreenWhenPaused(!whenPaused) },
            )
        }
        item {
            LockToggleCardRow(
                title = if (isId) "Tombol Senter & Beryl" else "Flashlight & Beryl Buttons",
                subtitle = if (isId) "Dua tombol cepat di bawah kartu pemutar" else "Show quick action buttons below the player card",
                checked = quickActions,
                onToggle = { AppSettings.setLockScreenQuickActions(!quickActions) },
            )
        }
        item {
            LockToggleCardRow(
                title = if (isId) "Tetap Nyalakan Layar" else "Keep Screen Awake",
                subtitle = if (isId) "Cegah layar mati saat pemutar terbuka" else "Prevent screen timeout while showing",
                checked = keepAwake,
                onToggle = { AppSettings.setLockScreenKeepAwake(!keepAwake) },
            )
        }
        item {
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.lock_screen_footer),
                color = Color.White.copy(alpha = 0.50f),
                fontFamily = MochyInterFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun LockToggleCardRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onToggle() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Color.White, fontFamily = MochyInterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.62f), fontFamily = MochyInterFontFamily, fontSize = 11.5.sp)
        }
        Box(
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else Color.White.copy(alpha = 0.22f))
                .padding(3.dp),
        ) {
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.Black else Color.White),
            )
        }
    }
}

/**
 * First-install Step 1 tutorial shown over the Original media player.
 */
@Composable
fun PlayerStyleHoldTutorialOverlay(
    modifier: Modifier = Modifier,
) {
    val tutorialDone by AppSettings.playerStyleTutorialDone.collectAsStateWithLifecycle()
    var visible by remember { mutableStateOf(!tutorialDone) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(tutorialDone) {
        if (tutorialDone) {
            visible = false
            return@LaunchedEffect
        }
        visible = true
        alphaAnim.animateTo(1f, tween(380, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        delay(10_000L)
        alphaAnim.animateTo(0f, tween(450))
        visible = false
    }
    if (!visible) return

    val pulse = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        while (visible) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(1750, easing = CubicBezierEasing(0.2f, 0.0f, 0.2f, 1f)))
            delay(180L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = alphaAnim.value }
            .background(Color.Black.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val p = pulse.value
                val baseR = size.minDimension * 0.28f
                val waveR = baseR + (size.minDimension * 0.22f) * p
                drawCircle(
                    color = Color.White.copy(alpha = (1f - p) * 0.65f),
                    radius = waveR,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                )
                val p2 = ((p + 0.5f) % 1f)
                drawCircle(
                    color = Color.White.copy(alpha = (1f - p2) * 0.42f),
                    radius = baseR + (size.minDimension * 0.22f) * p2,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.94f),
                    radius = baseR,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.6.dp.toPx()),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 64.dp)
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = "Hold / Tahan",
                color = Color.White,
                fontFamily = MochyInterFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "(Sequel Style)",
                color = Color.White.copy(alpha = 0.78f),
                fontFamily = MochyInterFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlayerStyleSwipeTutorialOverlay(
    modifier: Modifier = Modifier,
) {
    val tutorialDone by AppSettings.playerStyleTutorialDone.collectAsStateWithLifecycle()
    var visible by remember { mutableStateOf(!tutorialDone) }
    val alphaAnim = remember { Animatable(0f) }
    val glide = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (tutorialDone) return@LaunchedEffect
        alphaAnim.animateTo(1f, tween(300))
        delay(4_000L)
        alphaAnim.animateTo(0f, tween(420))
        visible = false
        AppSettings.setPlayerStyleTutorialDone()
    }
    LaunchedEffect(visible) {
        while (visible) {
            glide.snapTo(1f)
            glide.animateTo(-1f, tween(1150, easing = CubicBezierEasing(0.35f, 0f, 0.25f, 1f)))
            delay(280L)
        }
    }
    if (!visible) return

    Box(
        modifier = modifier
            .graphicsLayer { alpha = alphaAnim.value }
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.62f))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.ChevronLeft, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
            Box(Modifier.width(72.dp).height(26.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(22.dp)
                        .graphicsLayer { translationX = glide.value * 20.dp.toPx() }
                        .border(2.dp, Color.White, CircleShape),
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
            Text(
                text = com.music.bitchord.ui.trUi("Swipe to pick style", "Swipe untuk pilih style"),
                color = Color.White,
                fontFamily = MochyInterFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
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
        animationSpec = tween(200),
        label = "pillPlayerFill",
    )
    val lockFill by animateColorAsState(
        targetValue = if (lockMode) Color.White.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(200),
        label = "pillLockFill",
    )
    val playerTint by animateColorAsState(
        targetValue = if (!lockMode) Color.White else Color.White.copy(alpha = 0.52f),
        animationSpec = tween(200),
        label = "pillPlayerTint",
    )
    val lockTint by animateColorAsState(
        targetValue = if (lockMode) Color.White else Color.White.copy(alpha = 0.52f),
        animationSpec = tween(200),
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
        Box(Modifier.width(1.dp).height(16.dp).background(Color.White.copy(alpha = 0.80f)))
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
                contentDescription = "Lock screen player",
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

@Composable
private fun ScaledMochyPreviewFrame(
    style: PlayerStyle,
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
) {
    val baseDensity = LocalDensity.current
    val fade = remember(style) { Animatable(0f) }
    LaunchedEffect(style) {
        fade.animateTo(1f, tween(180))
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) return@BoxWithConstraints
        val outerWInt = constraints.maxWidth
        val outerHInt = constraints.maxHeight
        if (outerWInt < 64 || outerHInt < 64) return@BoxWithConstraints
        val outerW = outerWInt.toFloat()
        val outerH = outerHInt.toFloat()
        val virtualWPx = with(baseDensity) { 390.dp.roundToPx() }.coerceAtLeast(1)
        val virtualHPx = (virtualWPx.toFloat() * (outerH / outerW)).toInt().coerceAtLeast(1)
        val rawScale = outerW / virtualWPx.toFloat()
        val scale = if (rawScale.isFinite()) rawScale.coerceIn(0.1f, 2f) else 1f
        val previewGuard = remember(style) { com.music.bitchord.ui.player.mochy.MochyGestureGuard() }
        CompositionLocalProvider(
            com.music.bitchord.ui.player.mochy.LocalMochyGestureGuard provides previewGuard,
            LocalMochyMenuBackdrop provides null,
        ) {
            Box(
                modifier = Modifier
                    .layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints.fixed(virtualWPx, virtualHPx))
                        layout(outerWInt, outerHInt) {
                            placeable.place((outerWInt - virtualWPx) / 2, (outerHInt - virtualHPx) / 2)
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            ) {
                androidx.compose.runtime.key(style) {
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
    }
}

@Composable
private fun OriginalAuthenticPreviewCard(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
) {
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(180)) }
    val palette = rememberArtworkPalette(imageUrl = session.song.thumbnailUrl, dark = true)
    val dur = session.safeDurationMs.toFloat().coerceAtLeast(1f)
    val rawFrac = position.positionMs().toFloat() / dur
    val frac = if (rawFrac.isFinite()) rawFrac.coerceIn(0.03f, 1f) else 0.03f
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(Brush.verticalGradient(listOf(palette.wash, palette.background, Color.Black))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .width(34.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f)),
            )
            Spacer(Modifier.height(22.dp))
            AsyncImage(
                model = session.song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
            )
            Spacer(Modifier.height(26.dp))
            Column(Modifier.fillMaxWidth(0.90f)) {
                Text(
                    text = session.song.title,
                    color = Color.White,
                    fontFamily = MochyInterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = session.song.artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = MochyInterFontFamily,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
            Spacer(Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp))
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp))
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "BERYL · LIQUID GLASS",
                    color = tones.inkSoft,
                    fontFamily = MochyInterFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.12.em,
                )
            }
        }
    }
}
