package com.music.bitchord.ui.onboarding

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import android.graphics.Typeface
import android.os.Build
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import com.music.bitchord.R
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private const val UI_ENTER_START_MS = 11_000L    // Exact 00:11 UI entrance trigger
private const val CLOUD_MOON_PAUSE_MS = 13_000L
private const val SLOWDOWN_WINDOW_MS = 1_600L
private const val SLOWDOWN_START_MS = CLOUD_MOON_PAUSE_MS - SLOWDOWN_WINDOW_MS // 11_400ms
private const val RESUME_RAMP_MS = 1_600L
private const val MIN_RAMP_SPEED = 0.16f
private const val BLUR_BRIDGE_START_MS = 20_408L // Exact 2.0s before video ends (22.408s)
private const val LOOP_AUDIO_FADE_MS = 3_500L    // 3.5-second smooth fade-in ONLY on audio loop

private const val HELLO_PHRASE = "Who Listening?"

// Exact design tokens from studios_login_alt_buttons.html
private val ColorLightPrimary = Color(0xFF134235)
private val ColorLightPrimaryContainer = Color(0xFF2D5A4C)
private val ColorLightOnPrimary = Color(0xFFFFFFFF)
private val ColorLightSurfaceLowest95 = Color(0xF2FFFFFF)
private val ColorLightOnSurface = Color(0xFF1A1C1B)
private val ColorLightOnSurfaceVariant = Color(0xFF404945)
private val ColorLightOutlineVariant = Color(0xFFC0C8C3)
private val ColorLightInverseSurface90 = Color(0xE62E312F)
private val ColorLightInverseSurface100 = Color(0xFF2E312F)
private val ColorLightInverseOnSurface = Color(0xFFF0F1EE)
private val ColorConnectedTint = Color(0xFFA1D1BF)

private enum class OnboardingStage {
    INTRO_PLAYING,
    AWAITING_NAME,
    SUBMITTING,
    OUTRO_PLAYING,
    FINISHED,
}

private enum class HelloAnimMode {
    KINETIC_SCATTER,
    SVG_LIQUID,
    KINETIC_WAVE,
    KINETIC_FLIP,
    SVG_GLIDE,
    KINETIC_CONVERGE,
    STROKE_REDRAW,
}

private data class HelloFontSpec(
    val resId: Int,
    val family: FontFamily,
    val sizeSp: Float,
    val weight: FontWeight,
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun easeInOutCubic(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f

/**
 * First-install cinematic video onboarding powered by Media3 ExoPlayer + TextureView + Preferences DataStore,
 * with a 100% native Jetpack Compose recreation of the Studios Login UI & choreography:
 *
 * - Runs in true immersive fullscreen (status bar & navigation bar hidden during intro, restored on exit).
 * - At 00:11 (11_000ms), the bottom login controls rise smoothly from below while scaling up from 0.72x -> 1.0x,
 *   while the top "Studios" mark + 3-bar equalizer logo enters with a smooth Morph Fade.
 * - Video smoothly decelerates over 1.6s (11.4s -> 13.0s) to pause cleanly on the native cloud & moon frame.
 * - Authentic Apple "hello"-style multi-morph & kinetic letter "Who Listening?" heading with all 4 Google Fonts
 *   (Dancing Script, Pacifico, Caveat, Sacramento) and all 7 animation modes (scatter, liquid morph, wave,
 *   3D flip, glide morph, converge, and real native PathMeasure stroke-draw).
 * - Unified white pill input with integrated circular forest-green submit arrow + direct Google / YouTube Music
 *   login button ("Continue with Google") wired directly to BitChord's YtMusicLoginScreen.
 * - On submit (arrow tap or IME Go), the input pill smoothly shrinks & slides into the circular arrow button
 *   as the text glides into it, then all UI elements dissolve with a smooth Morph Fade before the video
 *   accelerates back to 1.0x and triggers the 4.5-second cross-screen progressive blur bridge into Home.
 */
@OptIn(UnstableApi::class)
@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    initialName: String,
    accountName: String = "",
    onNameChosen: (String) -> Unit,
    onSignIn: () -> Unit,
    onFinish: () -> Unit,
    isTestMode: Boolean = false,
) {
    BackHandler(enabled = true) {
        if (isTestMode) onFinish()
    }

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Immersive fullscreen: hide status bar & nav bar while video plays; restore cleanly on exit
    DisposableEffect(view) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        }
    }

    // Native Instrument Sans font family (exact match to HTML)
    val instrumentSans = remember {
        FontFamily(
            Font(R.font.font_instrument_sans_regular, FontWeight.Normal),
            Font(R.font.font_instrument_sans_medium, FontWeight.Medium),
            Font(R.font.font_instrument_sans_semibold, FontWeight.SemiBold),
        )
    }

    // 4 cursive/script fonts for the Apple "hello"-style "Who Listening?" heading
    val helloFonts = remember {
        listOf(
            HelloFontSpec(
                resId = R.font.font_dancing_script_bold,
                family = FontFamily(Font(R.font.font_dancing_script_bold, FontWeight.Bold)),
                sizeSp = 50f,
                weight = FontWeight.Bold,
            ),
            HelloFontSpec(
                resId = R.font.font_pacifico_regular,
                family = FontFamily(Font(R.font.font_pacifico_regular, FontWeight.Normal)),
                sizeSp = 42f,
                weight = FontWeight.Normal,
            ),
            HelloFontSpec(
                resId = R.font.font_caveat_bold,
                family = FontFamily(Font(R.font.font_caveat_bold, FontWeight.Bold)),
                sizeSp = 56f,
                weight = FontWeight.Bold,
            ),
            HelloFontSpec(
                resId = R.font.font_sacramento_regular,
                family = FontFamily(Font(R.font.font_sacramento_regular, FontWeight.Normal)),
                sizeSp = 54f,
                weight = FontWeight.Normal,
            ),
        )
    }

    val helloTypefaces = remember(context) {
        helloFonts.map { spec ->
            runCatching { ResourcesCompat.getFont(context, spec.resId) }.getOrNull() ?: Typeface.SERIF
        }
    }

    var stage by remember { mutableStateOf(OnboardingStage.INTRO_PLAYING) }
    var nameInput by remember { mutableStateOf(initialName) }
    var inputFocused by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var audioPart2Started by remember { mutableStateOf(false) }
    var blurBridgeFired by remember { mutableStateOf(false) }
    var loopFadeJob by remember { mutableStateOf<Job?>(null) }

    // Detect when Google / YouTube Music sign-in completes while on the onboarding screen
    var prevSignedIn by remember { mutableStateOf(signedIn) }
    LaunchedEffect(signedIn, accountName) {
        if (signedIn && !prevSignedIn) {
            if (nameInput.isBlank() && accountName.isNotBlank()) {
                nameInput = accountName
            }
            statusMessage = if (accountName.isNotBlank()) {
                "Connected to YouTube Music · $accountName"
            } else {
                "Connected to YouTube Music."
            }
        }
        prevSignedIn = signedIn
    }

    // Core choreography animatables
    var uiRevealTriggered by remember { mutableStateOf(false) }
    val scrimAlpha = remember { Animatable(0f) }
    val brandMorphIn = remember { Animatable(0f) }   // Top "Studios" + logo Morph Fade In
    val bottomRiseIn = remember { Animatable(0f) }   // Bottom UI rise from below + scale up
    val pillCollapse = remember { Animatable(0f) }   // 0 -> 1: pill shrinks right into arrow button
    val arrowPulse = remember { Animatable(1f) }     // Tactile absorb pulse when pill enters arrow
    val uiMorphExit = remember { Animatable(0f) }    // 0 -> 1: all elements smooth morph fade out

    LaunchedEffect(uiRevealTriggered) {
        if (uiRevealTriggered) {
            launch {
                scrimAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                )
            }
            launch {
                // Top "Studios" + 3-bar equalizer logo: smooth Morph Fade In
                brandMorphIn.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 980, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                )
            }
            launch {
                // Bottom login UI: rises from bottom while scaling smoothly from small -> full native size
                bottomRiseIn.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1050, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                )
            }
        }
    }

    val audioAttrs = remember {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }

    // Video-only ExoPlayer rendered to TextureView so parent RenderEffect blur & alpha fade work seamlessly
    val videoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            repeatMode = Player.REPEAT_MODE_OFF
            val uri = RawResourceDataSource.buildRawResourceUri(R.raw.onboarding_video)
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }

    // Audio Part 1 (00:00 -> 00:13)
    val audioPart1Player = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(audioAttrs, false)
            repeatMode = Player.REPEAT_MODE_OFF
            val uri = RawResourceDataSource.buildRawResourceUri(R.raw.onboarding_audio_part1)
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }

    // Audio Part 2 (00:13 -> end), manual loop via STATE_ENDED so ONLY loops get the 3.5-second fade-in
    val audioPart2Player = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(audioAttrs, false)
            repeatMode = Player.REPEAT_MODE_OFF
            val uri = RawResourceDataSource.buildRawResourceUri(R.raw.onboarding_audio_part2)
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = false
        }
    }

    fun startPart2FirstPassIfNeeded() {
        if (!audioPart2Started) {
            audioPart2Started = true
            runCatching {
                audioPart1Player.pause()
                audioPart2Player.seekTo(0L)
                audioPart2Player.volume = 1f
                audioPart2Player.playWhenReady = true
            }
        }
    }

    // Listeners for video end, Part 1 -> Part 2 handoff, and Part 2 loop-only 3.5-second fade-in
    DisposableEffect(videoPlayer, audioPart1Player, audioPart2Player) {
        val part1Listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    startPart2FirstPassIfNeeded()
                }
            }
        }
        val part2Listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && stage != OnboardingStage.FINISHED) {
                    loopFadeJob?.cancel()
                    runCatching {
                        audioPart2Player.seekTo(0L)
                        audioPart2Player.volume = 0f
                        audioPart2Player.playWhenReady = true
                    }
                    // Smooth 3.5-second volume fade-in ONLY on audio loop
                    loopFadeJob = scope.launch {
                        val steps = 56
                        val stepDelay = LOOP_AUDIO_FADE_MS / steps
                        for (i in 1..steps) {
                            if (!isActive || stage == OnboardingStage.FINISHED) break
                            val t = i.toFloat() / steps.toFloat()
                            val smooth = t * t * (3f - 2f * t)
                            runCatching { audioPart2Player.volume = smooth }
                            delay(stepDelay)
                        }
                        if (stage != OnboardingStage.FINISHED) {
                            runCatching { audioPart2Player.volume = 1f }
                        }
                    }
                }
            }
        }
        val videoListener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && stage == OnboardingStage.OUTRO_PLAYING) {
                    if (!blurBridgeFired) {
                        blurBridgeFired = true
                        SpotifyModState.onboardingBlurBridgeTrigger.value = System.nanoTime()
                    }
                    stage = OnboardingStage.FINISHED
                }
            }
        }
        audioPart1Player.addListener(part1Listener)
        audioPart2Player.addListener(part2Listener)
        videoPlayer.addListener(videoListener)
        onDispose {
            loopFadeJob?.cancel()
            audioPart1Player.removeListener(part1Listener)
            audioPart2Player.removeListener(part2Listener)
            videoPlayer.removeListener(videoListener)
            runCatching { videoPlayer.clearVideoTextureView(null) }
            runCatching { videoPlayer.release() }
            runCatching { audioPart1Player.release() }
            runCatching { audioPart2Player.release() }
        }
    }

    // Monitor video timeline:
    // - 00:11 (11_000ms): Trigger UI entrance (bottom rise + scale up, top Studios morph fade)
    // - 11.4s -> 13.0s: 1.6-second smooth deceleration (1.0x -> 0.16x) into exact pause on cloud & moon frame
    // - OUTRO_PLAYING: 1.6-second smooth acceleration (0.16x -> 1.0x), trigger 4.5s cross-screen blur bridge at last 2.0s
    LaunchedEffect(stage) {
        when (stage) {
            OnboardingStage.INTRO_PLAYING -> {
                while (isActive && stage == OnboardingStage.INTRO_PLAYING) {
                    val pos = videoPlayer.currentPosition
                    if (pos >= UI_ENTER_START_MS && !uiRevealTriggered) {
                        uiRevealTriggered = true
                    }
                    if (pos >= SLOWDOWN_START_MS && pos < CLOUD_MOON_PAUSE_MS) {
                        val frac = ((pos - SLOWDOWN_START_MS).toFloat() / SLOWDOWN_WINDOW_MS.toFloat())
                            .coerceIn(0f, 1f)
                        val eased = 1f - (1f - frac) * (1f - frac)
                        val targetSpeed = (1f - (1f - MIN_RAMP_SPEED) * eased).coerceIn(MIN_RAMP_SPEED, 1f)
                        runCatching { videoPlayer.setPlaybackSpeed(targetSpeed) }
                    }
                    if (pos >= CLOUD_MOON_PAUSE_MS) {
                        if (!uiRevealTriggered) uiRevealTriggered = true
                        runCatching {
                            videoPlayer.pause()
                            videoPlayer.seekTo(CLOUD_MOON_PAUSE_MS)
                            videoPlayer.setPlaybackSpeed(1f)
                        }
                        startPart2FirstPassIfNeeded()
                        stage = OnboardingStage.AWAITING_NAME
                        break
                    }
                    delay(24L)
                }
            }

            OnboardingStage.OUTRO_PLAYING -> {
                val rampStartWall = System.currentTimeMillis()
                runCatching {
                    videoPlayer.setPlaybackSpeed(MIN_RAMP_SPEED)
                    videoPlayer.playWhenReady = true
                }
                while (isActive && stage == OnboardingStage.OUTRO_PLAYING) {
                    val elapsedRamp = System.currentTimeMillis() - rampStartWall
                    if (elapsedRamp <= RESUME_RAMP_MS) {
                        val frac = (elapsedRamp.toFloat() / RESUME_RAMP_MS.toFloat()).coerceIn(0f, 1f)
                        val eased = frac * frac * (3f - 2f * frac)
                        val targetSpeed = (MIN_RAMP_SPEED + (1f - MIN_RAMP_SPEED) * eased)
                            .coerceIn(MIN_RAMP_SPEED, 1f)
                        runCatching { videoPlayer.setPlaybackSpeed(targetSpeed) }
                    } else {
                        runCatching { videoPlayer.setPlaybackSpeed(1f) }
                    }

                    val pos = videoPlayer.currentPosition
                    val dur = videoPlayer.duration
                    val triggerAt = if (dur > 3_000L) dur - 2_000L else BLUR_BRIDGE_START_MS
                    if (!blurBridgeFired && pos >= triggerAt) {
                        blurBridgeFired = true
                        SpotifyModState.onboardingBlurBridgeTrigger.value = System.nanoTime()
                    }
                    if (dur > 0L && pos >= dur - 60L) {
                        stage = OnboardingStage.FINISHED
                        break
                    }
                    delay(24L)
                }
            }

            OnboardingStage.FINISHED -> {
                loopFadeJob?.cancel()
                val startVol = runCatching { audioPart2Player.volume }.getOrDefault(1f)
                for (i in 1..16) {
                    val v = startVol * (1f - i / 16f)
                    runCatching { audioPart2Player.volume = v.coerceAtLeast(0f) }
                    delay(28L)
                }
                runCatching {
                    audioPart1Player.pause()
                    audioPart2Player.pause()
                }
                onFinish()
            }

            else -> Unit
        }
    }

    // Submit choreography:
    // 1. Pill smoothly shrinks & slides right into the circular arrow button while text glides inside it (520ms)
    // 2. Subtle absorption pulse on the arrow button
    // 3. Smooth Morph Fade-Out of all UI elements (620ms), overlapping the smooth video resume!
    fun handleSubmitName() {
        if (stage != OnboardingStage.AWAITING_NAME) return
        val trimmed = nameInput.trim()
        val finalName = trimmed.ifBlank {
            accountName.ifBlank { initialName.ifBlank { "Listener" } }
        }
        keyboardController?.hide()
        focusManager.clearFocus()
        statusMessage = "Welcome to Studios, $finalName."
        onNameChosen(finalName)
        stage = OnboardingStage.SUBMITTING

        scope.launch {
            if (!isTestMode) {
                runCatching { OnboardingPreferences.saveUserName(context, finalName) }
            }
            // Step 1: Pill shrinks smoothly toward & into the circular arrow button
            pillCollapse.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 520,
                    easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f),
                ),
            )
            // Step 2: Gentle tactile absorption pulse on the arrow button
            arrowPulse.animateTo(1.13f, animationSpec = tween(110, easing = FastOutSlowInEasing))
            arrowPulse.animateTo(1.0f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f))
            delay(80L)

            // Step 3: Smooth Morph Fade-Out of ALL UI elements + seamlessly kick off video acceleration
            val exitJob = launch {
                uiMorphExit.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 640,
                        easing = CubicBezierEasing(0.32f, 0f, 0.22f, 1f),
                    ),
                )
            }
            // Start smooth video acceleration overlapping the final 45% of the morph-out so it feels one fluid motion
            delay(340L)
            stage = OnboardingStage.OUTRO_PLAYING
            exitJob.join()
        }
    }

    val exitProgress = uiMorphExit.value
    val exitAlpha = (1f - exitProgress).coerceIn(0f, 1f)
    val exitScale = 1f - 0.055f * exitProgress
    val exitBlurPx = exitProgress * 14f
    val blurEffectCache = remember { HashMap<Int, androidx.compose.ui.graphics.RenderEffect>(24) }
    fun cachedBlur(radiusPx: Float): androidx.compose.ui.graphics.RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val q = radiusPx.toInt()
        if (q < 1) return null
        return blurEffectCache.getOrPut(q) {
            android.graphics.RenderEffect
                .createBlurEffect(q.toFloat(), q.toFloat(), android.graphics.Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Layer 1: Native full-bleed TextureView video (pauses directly on the 00:13 cloud & moon frame)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = true
                    videoPlayer.setVideoTextureView(this)
                }
            },
            update = { tv ->
                videoPlayer.setVideoTextureView(tv)
            },
        )

        // Layer 2: Entire Studios Login UI overlay (only mounted while visible & not fully morphed out)
        if (uiRevealTriggered && exitAlpha > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = exitAlpha
                        scaleX = exitScale
                        scaleY = exitScale
                        renderEffect = cachedBlur(exitBlurPx)
                    },
            ) {
                // Lighter, ultra-smooth multi-stop top & bottom vignettes
                val sAlpha = scrimAlpha.value
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(96.dp)
                        .graphicsLayer { alpha = sAlpha }
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.42f),
                                0.28f to Color.Black.copy(alpha = 0.26f),
                                0.58f to Color.Black.copy(alpha = 0.11f),
                                0.82f to Color.Black.copy(alpha = 0.03f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.46f)
                        .graphicsLayer { alpha = sAlpha }
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.25f to Color.Black.copy(alpha = 0.05f),
                                0.52f to Color.Black.copy(alpha = 0.16f),
                                0.78f to Color.Black.copy(alpha = 0.30f),
                                1.0f to Color.Black.copy(alpha = 0.44f),
                            ),
                        ),
                )

                // Top-center brand mark: 3-bar equalizer logo + "Studios" with Morph Fade In (nudged slightly lower)
                val brandT = brandMorphIn.value
                val brandBlurPx = (1f - brandT) * 10f
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 56.dp)
                        .graphicsLayer {
                            alpha = brandT
                            val sc = 0.88f + 0.12f * brandT
                            scaleX = sc
                            scaleY = sc
                            translationY = with(density) { (-8.dp).toPx() } * (1f - brandT)
                            renderEffect = cachedBlur(brandBlurPx)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudiosEqualizerLogo(
                        modifier = Modifier.size(16.dp),
                        color = ColorLightOnPrimary,
                    )
                    Text(
                        text = "Studios",
                        style = TextStyle(
                            fontFamily = instrumentSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            letterSpacing = 0.4.sp,
                            color = ColorLightOnPrimary,
                        ),
                    )
                }

                // Bottom-anchored Login Controls: rises smoothly from bottom while scaling up from 0.72x -> 1.0x
                val riseT = bottomRiseIn.value
                val riseOffsetY = with(density) { 170.dp.toPx() } * (1f - riseT)
                val riseScale = 0.72f + 0.28f * riseT
                val riseAlpha = (riseT * 1.35f).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 52.dp)
                        .graphicsLayer {
                            translationY = riseOffsetY
                            scaleX = riseScale
                            scaleY = riseScale
                            alpha = riseAlpha
                            transformOrigin = TransformOrigin(0.5f, 0.85f)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Apple "hello"-style multi-morph & kinetic letter "Who Listening?" heading
                    HelloKineticHeading(
                        fonts = helloFonts,
                        typefaces = helloTypefaces,
                        isActiveCycle = stage == OnboardingStage.AWAITING_NAME || stage == OnboardingStage.INTRO_PLAYING,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Unified Pill Input with integrated circular submit button + collapse-into-arrow animation
                    val collapse = pillCollapse.value
                    val hasText = nameInput.trim().isNotEmpty()
                    val arrowHasTextScale by animateFloatAsState(
                        targetValue = if (hasText && collapse < 0.05f) 1.05f else 1.0f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "arrowHasTextScale",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (inputFocused && collapse < 0.1f) {
                            ColorLightPrimary
                        } else {
                            ColorLightOutlineVariant
                        },
                        animationSpec = tween(durationMillis = 150),
                        label = "pillBorderColor",
                    )
                    val submitInteraction = remember { MutableInteractionSource() }
                    val submitPressed by submitInteraction.collectIsPressedAsState()
                    val submitBg by animateColorAsState(
                        targetValue = if (submitPressed) ColorLightPrimaryContainer else ColorLightPrimary,
                        animationSpec = tween(durationMillis = 160),
                        label = "submitBg",
                    )
                    val submitPressScale by animateFloatAsState(
                        targetValue = if (submitPressed) 0.94f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
                        label = "submitPressScale",
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        val fullPillWidth = maxWidth
                        val collapsedPillWidth = 64.dp // 48dp circular arrow + 8dp padding each side
                        val currentPillWidth = collapsedPillWidth + (fullPillWidth - collapsedPillWidth) * (1f - collapse)

                        Row(
                            modifier = Modifier
                                .width(currentPillWidth)
                                .height(64.dp)
                                .clip(CircleShape)
                                .background(ColorLightSurfaceLowest95)
                                .border(
                                    width = if (inputFocused && collapse < 0.1f) 1.5.dp else 1.dp,
                                    color = borderColor,
                                    shape = CircleShape,
                                )
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                        ) {
                            // Text input smoothly slides right & fades into the circular arrow button
                            if (collapse < 0.92f) {
                                val textFade = (1f - collapse * 2.1f).coerceIn(0f, 1f)
                                val textSlideX = with(density) { 56.dp.toPx() } * collapse
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clipToBounds()
                                        .padding(start = 16.dp, end = 8.dp)
                                        .graphicsLayer {
                                            alpha = textFade
                                            translationX = textSlideX
                                        },
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (nameInput.isEmpty()) {
                                        Text(
                                            text = "Your Name",
                                            maxLines = 1,
                                            style = TextStyle(
                                                fontFamily = instrumentSans,
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 16.sp,
                                                lineHeight = 24.sp,
                                                color = ColorLightOnSurfaceVariant,
                                            ),
                                        )
                                    }
                                    BasicTextField(
                                        value = nameInput,
                                        onValueChange = { if (it.length <= 28) nameInput = it },
                                        enabled = stage == OnboardingStage.AWAITING_NAME,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = instrumentSans,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 16.sp,
                                            lineHeight = 24.sp,
                                            color = ColorLightOnSurface,
                                        ),
                                        cursorBrush = SolidColor(ColorLightPrimary),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Go,
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onGo = { handleSubmitName() },
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { inputFocused = it.isFocused },
                                    )
                                }
                            }

                            // Integrated circular forest-green submit arrow button (48dp x 48dp)
                            val totalBtnScale = arrowHasTextScale * submitPressScale * arrowPulse.value
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        scaleX = totalBtnScale
                                        scaleY = totalBtnScale
                                    }
                                    .clip(CircleShape)
                                    .background(submitBg)
                                    .clickable(
                                        interactionSource = submitInteraction,
                                        indication = null,
                                        enabled = stage == OnboardingStage.AWAITING_NAME,
                                        onClick = { handleSubmitName() },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Continue with name",
                                    tint = ColorLightOnPrimary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Thicker pill Google / YouTube Music Login button
                    val googleInteraction = remember { MutableInteractionSource() }
                    val googlePressed by googleInteraction.collectIsPressedAsState()
                    val googleScale by animateFloatAsState(
                        targetValue = if (googlePressed) 0.98f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 450f),
                        label = "googleBtnScale",
                    )
                    val googleBg by animateColorAsState(
                        targetValue = if (googlePressed) ColorLightInverseSurface100 else ColorLightInverseSurface90,
                        animationSpec = tween(durationMillis = 150),
                        label = "googleBtnBg",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .graphicsLayer {
                                scaleX = googleScale
                                scaleY = googleScale
                            }
                            .clip(CircleShape)
                            .background(googleBg)
                            .border(
                                width = 1.dp,
                                color = if (signedIn) ColorConnectedTint.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.20f),
                                shape = CircleShape,
                            )
                            .clickable(
                                interactionSource = googleInteraction,
                                indication = null,
                                enabled = stage == OnboardingStage.AWAITING_NAME,
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    if (signedIn) {
                                        statusMessage = "Already connected with Google."
                                        handleSubmitName()
                                    } else {
                                        statusMessage = "Continuing with Google..."
                                        onSignIn()
                                    }
                                },
                            )
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        GoogleGLogo(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (signedIn) "Connected with Google" else "Continue with Google",
                            style = TextStyle(
                                fontFamily = instrumentSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                letterSpacing = 0.1.sp,
                                color = ColorLightInverseOnSurface,
                            ),
                        )
                        if (signedIn) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ColorConnectedTint,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live interactive status feedback
                    val statusAlpha by animateFloatAsState(
                        targetValue = if (statusMessage.isNotBlank()) 1f else 0f,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                        label = "statusAlpha",
                    )
                    Text(
                        text = statusMessage,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = instrumentSans,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.1.sp,
                            color = ColorLightOnPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 20.dp)
                            .graphicsLayer { alpha = statusAlpha },
                    )
                }
            }
        }
    }
}

/**
 * Exact 3-bar rounded equalizer brand mark from studios_login_alt_buttons.html (viewBox 18x18).
 */
@Composable
private fun StudiosEqualizerLogo(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 18f
        val sy = size.height / 18f
        val r = 1.5f * sx
        val cr = CornerRadius(r, r)
        drawRoundRect(
            color = color,
            topLeft = Offset(2f * sx, 5f * sy),
            size = Size(3f * sx, 8f * sy),
            cornerRadius = cr,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(7.5f * sx, 2f * sy),
            size = Size(3f * sx, 14f * sy),
            cornerRadius = cr,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(13f * sx, 6f * sy),
            size = Size(3f * sx, 6f * sy),
            cornerRadius = cr,
        )
    }
}

/**
 * Authentic 4-color Google "G" vector icon (viewBox 24x24).
 */
@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = w / 24f
        val sy = h / 24f

        // Blue
        val blue = Path().apply {
            moveTo(23.745f * sx, 12.27f * sy)
            cubicTo(23.745f * sx, 11.57f * sy, 23.685f * sx, 10.87f * sy, 23.555f * sx, 10.20f * sy)
            lineTo(12f * sx, 10.20f * sy)
            lineTo(12f * sx, 14.71f * sy)
            lineTo(18.60f * sx, 14.71f * sy)
            cubicTo(18.31f * sx, 16.23f * sy, 17.46f * sx, 17.53f * sy, 16.20f * sx, 18.39f * sy)
            lineTo(16.20f * sx, 21.44f * sy)
            lineTo(20.08f * sx, 21.44f * sy)
            cubicTo(22.35f * sx, 19.35f * sy, 23.745f * sx, 16.27f * sy, 23.745f * sx, 12.27f * sy)
            close()
        }
        drawPath(blue, color = Color(0xFF4285F4))

        // Green
        val green = Path().apply {
            moveTo(12f * sx, 24f * sy)
            cubicTo(15.24f * sx, 24f * sy, 17.95f * sx, 22.92f * sy, 19.93f * sx, 21.09f * sy)
            lineTo(16.05f * sx, 18.04f * sy)
            cubicTo(14.97f * sx, 18.76f * sy, 13.60f * sx, 19.20f * sy, 12f * sx, 19.20f * sy)
            cubicTo(8.88f * sx, 19.20f * sy, 6.23f * sx, 17.09f * sy, 5.28f * sx, 14.24f * sy)
            lineTo(1.29f * sx, 14.24f * sy)
            lineTo(1.29f * sx, 17.38f * sy)
            cubicTo(3.26f * sx, 21.30f * sy, 7.31f * sx, 24f * sy, 12f * sx, 24f * sy)
            close()
        }
        drawPath(green, color = Color(0xFF34A853))

        // Yellow
        val yellow = Path().apply {
            moveTo(5.28f * sx, 14.24f * sy)
            cubicTo(5.04f * sx, 13.52f * sy, 4.90f * sx, 12.75f * sy, 4.90f * sx, 12f * sy)
            cubicTo(4.90f * sx, 11.25f * sy, 5.04f * sx, 10.48f * sy, 5.28f * sx, 9.76f * sy)
            lineTo(5.28f * sx, 6.62f * sy)
            lineTo(1.29f * sx, 6.62f * sy)
            cubicTo(0.47f * sx, 8.24f * sy, 0f, 10.06f * sy, 0f, 12f * sy)
            cubicTo(0f, 13.94f * sy, 0.47f * sx, 15.76f * sy, 1.29f * sx, 17.38f * sy)
            lineTo(5.28f * sx, 14.24f * sy)
            close()
        }
        drawPath(yellow, color = Color(0xFFFBBC05))

        // Red
        val red = Path().apply {
            moveTo(12f * sx, 4.75f * sy)
            cubicTo(13.77f * sx, 4.75f * sy, 15.35f * sx, 5.36f * sy, 16.60f * sx, 6.55f * sy)
            lineTo(20.02f * sx, 3.13f * sy)
            cubicTo(17.95f * sx, 1.19f * sy, 15.24f * sx, 0f, 12f * sx, 0f)
            cubicTo(7.31f * sx, 0f, 3.26f * sx, 2.70f * sy, 1.29f * sx, 6.62f * sy)
            lineTo(5.28f * sx, 9.76f * sy)
            cubicTo(6.23f * sx, 6.91f * sy, 8.88f * sx, 4.75f * sy, 12f * sx, 4.75f * sy)
            close()
        }
        drawPath(red, color = Color(0xFFEA4335))
    }
}

/**
 * Native Jetpack Compose recreation of the Apple "hello"-style multi-morph & kinetic letter heading
 * from studios_login_alt_buttons.html:
 * - Starts with a true vector stroke-draw intro (Paint.getTextPath + PathMeasure -> fill white over 2.1s).
 * - Continuous 4.6s gentle floating idle motion.
 * - Cycles automatically every 5.0s (or on tap) across all 7 animation modes and 4 bundled cursive fonts:
 *   1. Kinetic Scatter  2. Liquid Morph  3. Kinetic Wave  4. Kinetic 3D Flip
 *   5. Glide Morph      6. Kinetic Converge  7. Stroke Redraw
 */
@Composable
private fun HelloKineticHeading(
    fonts: List<HelloFontSpec>,
    typefaces: List<Typeface>,
    isActiveCycle: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var currentFontIdx by remember { mutableIntStateOf(0) }
    var targetFontIdx by remember { mutableIntStateOf(0) }
    var animModeIdx by remember { mutableIntStateOf(0) }
    var activeMode by remember { mutableStateOf<HelloAnimMode?>(HelloAnimMode.STROKE_REDRAW) }
    var manualTapNonce by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    // Progress animatable driven per active transition mode
    val transitionProgress = remember { Animatable(0f) }

    // Continuous 4.6s Apple "hello" idle float
    val idleTransition = rememberInfiniteTransition(label = "helloFloatIdle")
    val floatT by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2300, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "helloFloatT",
    )
    val floatOffsetY = with(density) { (-4.dp).toPx() } * floatT
    val floatScale = 1f + 0.012f * floatT

    // Initial Apple "hello" stroke-draw intro
    LaunchedEffect(Unit) {
        isAnimating = true
        activeMode = HelloAnimMode.STROKE_REDRAW
        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 2100,
                easing = CubicBezierEasing(0.37f, 0f, 0.22f, 1f),
            ),
        )
        activeMode = null
        isAnimating = false
    }

    fun triggerNextMode() {
        if (isAnimating) return
        val nextFont = (currentFontIdx + 1) % fonts.size
        val mode = HelloAnimMode.entries[animModeIdx]
        animModeIdx = (animModeIdx + 1) % HelloAnimMode.entries.size

        scope.launch {
            isAnimating = true
            targetFontIdx = nextFont
            activeMode = mode
            transitionProgress.snapTo(0f)

            val durationMs = when (mode) {
                HelloAnimMode.SVG_LIQUID, HelloAnimMode.SVG_GLIDE -> 1100
                HelloAnimMode.STROKE_REDRAW -> 2100
                HelloAnimMode.KINETIC_SCATTER,
                HelloAnimMode.KINETIC_WAVE,
                HelloAnimMode.KINETIC_FLIP,
                HelloAnimMode.KINETIC_CONVERGE,
                -> 1280
            }
            val easing = when (mode) {
                HelloAnimMode.STROKE_REDRAW -> CubicBezierEasing(0.37f, 0f, 0.22f, 1f)
                else -> CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
            }
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = easing),
            )
            currentFontIdx = nextFont
            activeMode = null
            isAnimating = false
        }
    }

    // Auto-cycle every 5.0 seconds (resets timer on manual tap)
    LaunchedEffect(isActiveCycle, manualTapNonce) {
        if (!isActiveCycle) return@LaunchedEffect
        while (isActive) {
            delay(5_000L)
            if (isActiveCycle && !isAnimating) {
                triggerNextMode()
            }
        }
    }

    val p = transitionProgress.value
    val tapInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = floatOffsetY
                scaleX = floatScale
                scaleY = floatScale
            }
            .clickable(
                interactionSource = tapInteraction,
                indication = null,
                onClick = {
                    manualTapNonce++
                    triggerNextMode()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (val mode = activeMode) {
            HelloAnimMode.STROKE_REDRAW -> {
                val spec = fonts[targetFontIdx]
                val tf = typefaces[targetFontIdx]
                StrokeDrawHeadingCanvas(
                    text = HELLO_PHRASE,
                    typeface = tf,
                    fontSizeSp = spec.sizeSp,
                    progress = p,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            HelloAnimMode.SVG_LIQUID, HelloAnimMode.SVG_GLIDE -> {
                val t = easeInOutCubic(p)
                val outSpec = fonts[currentFontIdx]
                val inSpec = fonts[targetFontIdx]
                val blurFactor = sin(p * PI).toFloat()
                val blurX = if (mode == HelloAnimMode.SVG_LIQUID) {
                    blurFactor * with(density) { 3.6.dp.toPx() }
                } else {
                    blurFactor * with(density) { 4.4.dp.toPx() }
                }
                val blurY = if (mode == HelloAnimMode.SVG_LIQUID) {
                    blurX
                } else {
                    blurFactor * with(density) { 1.1.dp.toPx() }
                }
                val glidePx = with(density) { 22.dp.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (blurX >= 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val qx = ((blurX * 2f).toInt() / 2f).coerceAtLeast(0.5f)
                                val qy = ((blurY * 2f).toInt() / 2f).coerceAtLeast(0.5f)
                                renderEffect = android.graphics.RenderEffect
                                    .createBlurEffect(qx, qy, android.graphics.Shader.TileMode.CLAMP)
                                    .asComposeRenderEffect()
                            } else {
                                renderEffect = null
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Outgoing font layer
                    Text(
                        text = HELLO_PHRASE,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = outSpec.family,
                            fontWeight = outSpec.weight,
                            fontSize = outSpec.sizeSp.sp,
                            color = Color.White,
                        ),
                        modifier = Modifier.graphicsLayer {
                            alpha = (1f - t).coerceIn(0f, 1f).pow(1.25f)
                            if (mode == HelloAnimMode.SVG_LIQUID) {
                                val s = 1f - 0.05f * t
                                scaleX = s
                                scaleY = s
                            } else {
                                translationX = -glidePx * t
                            }
                        },
                    )
                    // Incoming font layer
                    Text(
                        text = HELLO_PHRASE,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = inSpec.family,
                            fontWeight = inSpec.weight,
                            fontSize = inSpec.sizeSp.sp,
                            color = Color.White,
                        ),
                        modifier = Modifier.graphicsLayer {
                            alpha = t.coerceIn(0f, 1f).pow(1.25f)
                            if (mode == HelloAnimMode.SVG_LIQUID) {
                                val s = 1.05f - 0.05f * t
                                scaleX = s
                                scaleY = s
                            } else {
                                translationX = glidePx * (1f - t)
                            }
                        },
                    )
                }
            }

            HelloAnimMode.KINETIC_SCATTER,
            HelloAnimMode.KINETIC_WAVE,
            HelloAnimMode.KINETIC_FLIP,
            HelloAnimMode.KINETIC_CONVERGE,
            -> {
                val chars = remember { HELLO_PHRASE.toList() }
                val halfLen = chars.size / 2f
                val showNewFont = p >= 0.48f
                val activeSpec = if (showNewFont) fonts[targetFontIdx] else fonts[currentFontIdx]

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    chars.forEachIndexed { idx, ch ->
                        // Per-character staggered phase matching 22ms-24ms HTML stagger
                        val stagger = (idx.toFloat() / chars.size.toFloat()) * 0.22f
                        val localOut = ((p - stagger * 0.6f) / 0.36f).coerceIn(0f, 1f)
                        val localIn = ((p - 0.44f - stagger * 0.7f) / 0.38f).coerceIn(0f, 1f)
                        val intensity = if (!showNewFont) {
                            easeInOutCubic(localOut)
                        } else {
                            1f - easeInOutCubic(localIn)
                        }

                        Text(
                            text = if (ch == ' ') "\u00A0" else ch.toString(),
                            style = TextStyle(
                                fontFamily = activeSpec.family,
                                fontWeight = activeSpec.weight,
                                fontSize = activeSpec.sizeSp.sp,
                                color = Color.White,
                            ),
                            modifier = Modifier.graphicsLayer {
                                cameraDistance = 12f * density.density
                                when (mode) {
                                    HelloAnimMode.KINETIC_SCATTER -> {
                                        val dx = with(density) { ((idx - halfLen) * 8f).dp.toPx() }
                                        val dy = with(density) { (if (idx % 2 == 0) -18f else 18f).dp.toPx() }
                                        val rot = if (idx % 2 == 0) -12f else 12f
                                        alpha = (1f - intensity).coerceIn(0f, 1f)
                                        translationX = dx * intensity
                                        translationY = dy * intensity
                                        rotationZ = rot * intensity
                                        val s = 1f - 0.15f * intensity
                                        scaleX = s
                                        scaleY = s
                                    }

                                    HelloAnimMode.KINETIC_WAVE -> {
                                        val dy = with(density) { (-20f).dp.toPx() }
                                        alpha = 1f - 0.85f * intensity
                                        translationY = dy * intensity
                                        val s = 1f + 0.12f * intensity
                                        scaleX = s
                                        scaleY = s
                                    }

                                    HelloAnimMode.KINETIC_FLIP -> {
                                        val dy = with(density) { 10f.dp.toPx() }
                                        alpha = (1f - intensity).coerceIn(0f, 1f)
                                        rotationX = 85f * intensity
                                        translationY = dy * intensity
                                    }

                                    HelloAnimMode.KINETIC_CONVERGE -> {
                                        val spread = with(density) { ((idx - halfLen) * 10f).dp.toPx() }
                                        alpha = 1f - 0.90f * intensity
                                        translationX = spread * intensity
                                        val s = 1f - 0.10f * intensity
                                        scaleX = s
                                        scaleY = s
                                    }

                                    else -> Unit
                                }
                            },
                        )
                    }
                }
            }

            null -> {
                val spec = fonts[currentFontIdx]
                Text(
                    text = HELLO_PHRASE,
                    maxLines = 1,
                    style = TextStyle(
                        fontFamily = spec.family,
                        fontWeight = spec.weight,
                        fontSize = spec.sizeSp.sp,
                        color = Color.White,
                    ),
                )
            }
        }
    }
}

/**
 * True native Android Canvas vector stroke-draw animation (matches Apple "hello" CSS stroke-dashoffset):
 * - 0.00 -> 0.68: Draws the outline path of "Who Listening?" smoothly from start to finish via PathMeasure.
 * - 0.68 -> 1.00: Smoothly fills the glyphs with solid white while keeping crisp edges.
 */
@Composable
private fun StrokeDrawHeadingCanvas(
    text: String,
    typeface: Typeface,
    fontSizeSp: Float,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val textSizePx = with(density) { fontSizeSp.sp.toPx() }
    val strokeWidthPx = with(density) { 1.8.dp.toPx() }

    val textPath = remember(text, typeface, textSizePx) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
        }
        val raw = AndroidPath()
        paint.getTextPath(text, 0, text.length, 0f, 0f, raw)
        raw
    }

    val totalPathLength = remember(textPath) {
        val pm = PathMeasure(textPath, false)
        var sum = 0f
        do {
            sum += pm.length
        } while (pm.nextContour())
        sum.coerceAtLeast(1f)
    }

    val pathBounds = remember(textPath) {
        val r = android.graphics.RectF()
        textPath.computeBounds(r, true)
        r
    }

    val scratchPartial = remember { AndroidPath() }
    val scratchFull = remember { AndroidPath() }
    val scratchMeasure = remember { PathMeasure() }

    Canvas(modifier = modifier) {
        val dx = (size.width - pathBounds.width()) / 2f - pathBounds.left
        val dy = (size.height - pathBounds.height()) / 2f - pathBounds.top

        val strokeFraction = (progress / 0.68f).coerceIn(0f, 1f)
        val fillAlpha = ((progress - 0.68f) / 0.32f).coerceIn(0f, 1f)

        scratchPartial.rewind()
        scratchMeasure.setPath(textPath, false)
        var remaining = totalPathLength * strokeFraction
        do {
            val len = scratchMeasure.length
            if (remaining <= 0f) break
            if (remaining >= len) {
                scratchMeasure.getSegment(0f, len, scratchPartial, true)
                remaining -= len
            } else {
                scratchMeasure.getSegment(0f, remaining, scratchPartial, true)
                remaining = 0f
            }
        } while (scratchMeasure.nextContour())

        scratchPartial.offset(dx, dy)
        val composePartial = scratchPartial.asComposePath()

        if (fillAlpha > 0.005f) {
            scratchFull.set(textPath)
            scratchFull.offset(dx, dy)
            drawPath(
                path = scratchFull.asComposePath(),
                color = Color.White.copy(alpha = fillAlpha),
                style = Fill,
            )
        }

        val strokeAlpha = (1f - fillAlpha * 0.55f).coerceIn(0.45f, 1f)
        drawPath(
            path = composePartial,
            color = Color.White.copy(alpha = strokeAlpha),
            style = Stroke(
                width = strokeWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
