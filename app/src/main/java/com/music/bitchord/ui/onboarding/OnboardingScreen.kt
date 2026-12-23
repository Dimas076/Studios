package com.music.bitchord.ui.onboarding

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.music.bitchord.auth.ImportProviderCardRow
import com.music.bitchord.auth.SpotifyLinkImportBody
import com.music.bitchord.auth.StudiosImportProvider
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Design tokens
// ---------------------------------------------------------------------------

private object SetupPalette {
    val Page = Color(0xFF1C1C1C)
    val Card = Color(0xFF2C2C2C)
    val Field = Color(0xFF2C2C2C)
    val Dot = Color(0xFF3A3A3E)
    val OutlineWord = Color(0xFF343434)
    val Title = Color.White
    val Subtitle = Color(0xFFBDBDBD)
    val Muted = Color(0xFF8C8C8C)
    val ButtonPrimary = Color(0xFF5E5E5E)
    val ButtonSecondary = Color(0xFF353535)
    val Badge = Color(0xFFD9D9D9)
    val CurtainFill = Color(0xFFD9D9D9)
    val CurtainOutline = Color(0xFFB4B4B4)
}

private val TitleTracking = (-0.04).em
private val SubtitleTracking = (-0.035).em

private val CurtainSpan = 1.45f
private val CurtainTravel = 1f + CurtainSpan
private val CurtainEasing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
private const val IdCardAspect = 1.89f
private const val HelloMomentMillis = 2900L
private const val DoneMomentMillis = 2200L

private val WELCOME_WORDS = listOf(
    "Welcome",
    "Selamat Datang",
    "Bienvenue",
    "Willkommen",
    "Bienvenido",
    "Benvenuto",
    "Bem-vindo",
    "ようこそ",
    "환영합니다",
    "欢迎",
    "Добро пожаловать",
    "أهلاً وسهلاً",
    "स्वागत है",
    "Välkommen",
    "Welkom",
    "Hoş Geldiniz",
    "Καλώς ήρθατε",
    "Witamy",
    "Chào mừng",
    "ยินดีต้อนรับ",
)

private enum class SetupStep {
    WELCOME,
    IMPORT_ASK,
    PROVIDERS,
    SPOTIFY_LINK,
    PROFILE,
    HELLO_CARD,
    DONE,
}

private data class SetupCardInfo(
    val username: String,
    val cardNumber: String,
    val joinedText: String,
)

private data class DotRippleWave(
    val origin: Offset,
    val startSec: Float,
)

private enum class GridShapeKind { SQUARE, TRIANGLE, CIRCLE, CROSS_X }

private data class GridHollowShape(
    val kind: GridShapeKind,
    val baseNormX: Float,
    val baseNormY: Float,
    val driftSpeedX: Float,
    val driftSpeedY: Float,
    val phase: Float,
    val radiusDp: Float,
    val color: Color,
)

/**
 * Low-pass filtered gyroscope / tilt sensor reader for smooth parallax on the Setup dot grid.
 */
@Composable
private fun rememberGyroParallax(): Pair<FloatState, FloatState> {
    val context = LocalContext.current
    val gyroX = remember { mutableFloatStateOf(0f) }
    val gyroY = remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gyro = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val sensor = gyro ?: accel

        var targetX = 0f
        var targetY = 0f
        var lastNs = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
                    val now = event.timestamp
                    if (lastNs != 0L) {
                        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        // Integrate angular velocity with gentle spring decay back toward center
                        targetX = ((targetX + event.values[1] * dt * 64f) * 0.975f).coerceIn(-76f, 76f)
                        targetY = ((targetY + event.values[0] * dt * 64f) * 0.975f).coerceIn(-76f, 76f)
                        gyroX.floatValue = gyroX.floatValue * 0.66f + targetX * 0.34f
                        gyroY.floatValue = gyroY.floatValue * 0.66f + targetY * 0.34f
                    }
                    lastNs = now
                } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    targetX = (-event.values[0] * 8.8f).coerceIn(-72f, 72f)
                    targetY = ((event.values[1] - 4.5f) * 8.0f).coerceIn(-72f, 72f)
                    gyroX.floatValue = gyroX.floatValue * 0.72f + targetX * 0.28f
                    gyroY.floatValue = gyroY.floatValue * 0.72f + targetY * 0.28f
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sm != null && sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }
    return gyroX to gyroY
}

@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    initialName: String,
    accountName: String,
    onNameChosen: (String) -> Unit,
    onSignIn: () -> Unit,
    isTestMode: Boolean = false,
    onImportPlaylist: (title: String, privacy: PlaylistPrivacy, songs: List<Song>) -> Unit = { _, _, _ -> },
    onFinish: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(SetupStep.WELCOME) }
    var username by remember { mutableStateOf(initialName.ifBlank { accountName }) }
    var importedPlaylistCount by remember { mutableIntStateOf(0) }

    val wipeProgress = remember { Animatable(0f) }
    var wiping by remember { mutableStateOf(false) }

    val cardNumber = remember {
        val code = (1000..9999).random()
        "STD-$code"
    }
    val joinedText = remember {
        val fmt = SimpleDateFormat("MMM yyyy", Locale.US)
        "Joined ${fmt.format(Date())}"
    }

    LaunchedEffect(accountName) {
        if (username.isBlank() && accountName.isNotBlank()) {
            username = accountName
        }
    }

    fun triggerWelcomeWipe() {
        if (wiping) return
        wiping = true
        scope.launch {
            wipeProgress.snapTo(0f)
            wipeProgress.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 480, easing = CurtainEasing),
            )
            step = SetupStep.IMPORT_ASK
            wipeProgress.animateTo(
                targetValue = CurtainTravel,
                animationSpec = tween(durationMillis = 520, easing = CurtainEasing),
            )
            wipeProgress.snapTo(0f)
            wiping = false
        }
    }

    BackHandler(enabled = step != SetupStep.HELLO_CARD && step != SetupStep.DONE) {
        when (step) {
            SetupStep.WELCOME -> if (isTestMode) onFinish()
            SetupStep.IMPORT_ASK -> step = SetupStep.WELCOME
            SetupStep.PROVIDERS -> step = SetupStep.IMPORT_ASK
            SetupStep.SPOTIFY_LINK -> step = SetupStep.PROVIDERS
            SetupStep.PROFILE -> step = SetupStep.IMPORT_ASK
            SetupStep.HELLO_CARD, SetupStep.DONE -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(500f)
            .background(SetupPalette.Page),
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (initialState == SetupStep.WELCOME && targetState == SetupStep.IMPORT_ASK) {
                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                } else if (targetState == SetupStep.HELLO_CARD || targetState == SetupStep.DONE) {
                    fadeIn(tween(340, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(240, easing = FastOutSlowInEasing))
                } else {
                    val forward = targetState.ordinal > initialState.ordinal
                    val enter = slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) {
                        if (forward) it / 3 else -it / 3
                    } + fadeIn(tween(260))
                    val exit = slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                        if (forward) -it / 4 else it / 4
                    } + fadeOut(tween(200))
                    enter togetherWith exit
                }
            },
            label = "setupStep",
        ) { currentStep ->
            when (currentStep) {
                SetupStep.WELCOME -> {
                    WelcomeStepContent(
                        isHiding = wiping,
                        onNext = { triggerWelcomeWipe() },
                    )
                }

                SetupStep.IMPORT_ASK -> {
                    ImportAskPage(
                        onImportClick = { step = SetupStep.PROVIDERS },
                        onSkipClick = { step = SetupStep.PROFILE },
                    )
                }

                SetupStep.PROVIDERS -> {
                    ProvidersSetupPage(
                        signedIn = signedIn,
                        importedCount = importedPlaylistCount,
                        onBack = { step = SetupStep.IMPORT_ASK },
                        onYouTubeClick = onSignIn,
                        onSpotifyClick = { step = SetupStep.SPOTIFY_LINK },
                        onContinue = { step = SetupStep.PROFILE },
                    )
                }

                SetupStep.SPOTIFY_LINK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SetupPalette.Page)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                    ) {
                        SpotifyLinkImportBody(
                            signedIn = signedIn,
                            onBack = { step = SetupStep.PROVIDERS },
                            onImported = { title, privacy, songs ->
                                importedPlaylistCount++
                                onImportPlaylist(title, privacy, songs)
                            },
                            onDone = { step = SetupStep.PROVIDERS },
                        )
                    }
                }

                SetupStep.PROFILE -> {
                    ProfileSetupPage(
                        username = username,
                        cardNumber = cardNumber,
                        joinedText = joinedText,
                        onUsernameChange = { username = it },
                        onBack = { step = SetupStep.IMPORT_ASK },
                        onContinue = {
                            val clean = username.trim()
                            if (clean.isNotEmpty()) onNameChosen(clean)
                            step = SetupStep.HELLO_CARD
                        },
                    )
                }

                SetupStep.HELLO_CARD -> {
                    HelloCardStep(
                        card = SetupCardInfo(
                            username = username.trim().ifEmpty { "Listener" },
                            cardNumber = cardNumber,
                            joinedText = joinedText,
                        ),
                        onFinished = { step = SetupStep.DONE },
                    )
                }

                SetupStep.DONE -> {
                    DoneStep(
                        card = SetupCardInfo(
                            username = username.trim().ifEmpty { "Listener" },
                            cardNumber = cardNumber,
                            joinedText = joinedText,
                        ),
                        onFinished = onFinish,
                    )
                }
            }
        }

        if (wiping || wipeProgress.value > 0f) {
            WipeCurtain(
                progress = { wipeProgress.value },
                modifier = Modifier.zIndex(50f),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Step 1: Welcome
// - Gyroscope-coupled dot grid + touch glow + finger-follow + 3D ripple wave
// - Crisp non-fading hollow geometric elements (Square, Triangle, Circle, X) lit on the dot grid
// - Rich 8-font kinetic "STUDIOS" wordmark with multi-variation graffiti transition effects
// - Centered full-white rounded pill "Continue" button
// ---------------------------------------------------------------------------

@Composable
private fun WelcomeStepContent(
    isHiding: Boolean,
    onNext: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val seconds = remember { mutableFloatStateOf(0f) }
    val (gyroX, gyroY) = rememberGyroParallax()

    var touchPoint by remember { mutableStateOf(Offset.Unspecified) }
    val touchGlow = remember { Animatable(0f) }
    val gridShiftX = remember { Animatable(0f) }
    val gridShiftY = remember { Animatable(0f) }
    val waves = remember { mutableStateListOf<DotRippleWave>() }

    // 4 simple hollow geometric shapes (Square, Triangle, Circle, X) with refined muted colors
    val gridShapes = remember {
        listOf(
            GridHollowShape(GridShapeKind.CIRCLE, 0.62f, 0.22f, 0.018f, 0.011f, 0.0f, 72f, Color(0xFF4B9EFF)),
            GridHollowShape(GridShapeKind.TRIANGLE, 0.30f, 0.46f, -0.015f, 0.013f, 1.8f, 68f, Color(0xFFFF6B57)),
            GridHollowShape(GridShapeKind.SQUARE, 0.64f, 0.68f, 0.014f, -0.012f, 3.3f, 64f, Color(0xFFFFA84C)),
            GridHollowShape(GridShapeKind.CROSS_X, 0.28f, 0.78f, 0.016f, 0.010f, 4.9f, 56f, Color(0xFF3FD8C9)),
        )
    }

    LaunchedEffect(Unit) {
        var last = -1L
        var t = 0f
        while (true) {
            withFrameNanos { now ->
                if (last >= 0L) {
                    t += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                last = now
                seconds.floatValue = t
                if (waves.isNotEmpty()) {
                    waves.removeAll { t - it.startSec > 2.2f }
                }
            }
        }
    }

    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }
    val leave by animateFloatAsState(
        targetValue = if (isHiding) 1f else 0f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "welcomeLeave",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SetupPalette.Page)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    touchPoint = down.position
                    val nowSec = seconds.floatValue
                    if (waves.size > 5) waves.removeAt(0)
                    waves.add(DotRippleWave(down.position, nowSec))
                    scope.launch {
                        touchGlow.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
                    }
                    var lastWaveAt = nowSec
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            scope.launch {
                                touchGlow.animateTo(0f, tween(620, easing = FastOutSlowInEasing))
                            }
                            scope.launch {
                                gridShiftX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
                            }
                            scope.launch {
                                gridShiftY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
                            }
                            break
                        }
                        val pos = change.position
                        touchPoint = pos
                        val dx = ((pos.x - startPos.x) * 0.14f).coerceIn(-28f, 28f)
                        val dy = ((pos.y - startPos.y) * 0.14f).coerceIn(-28f, 28f)
                        scope.launch { gridShiftX.snapTo(dx) }
                        scope.launch { gridShiftY.snapTo(dy) }
                        val curSec = seconds.floatValue
                        if (curSec - lastWaveAt > 0.24f) {
                            lastWaveAt = curSec
                            if (waves.size > 5) waves.removeAt(0)
                            waves.add(DotRippleWave(pos, curSec))
                        }
                    }
                }
            },
    ) {
        val w = maxWidth.value
        val h = maxHeight.value
        val u = if (w / h < 0.9f) {
            min(w / 393f, h / 820f).coerceIn(0.8f, 1.85f)
        } else {
            min(w / 900f, h / 520f).coerceIn(0.7f, 1.8f)
        }
        val titleStart = max(24f, 34f * u).dp
        val titleTop = max(62f, 76f * u).dp
        val wordsSize = (120f * u).dp
        val wordsTop = (h * 0.25f).dp
        val dotsSpacing = (15.5f * u).dp
        val fadeHeight = (h * 0.34f).dp

        InteractiveWelcomeDots(
            spacing = dotsSpacing,
            seconds = seconds,
            touchPoint = { touchPoint },
            touchGlow = { touchGlow.value },
            shiftX = { gridShiftX.value + gyroX.floatValue },
            shiftY = { gridShiftY.value + gyroY.floatValue },
            waves = waves,
            shapes = gridShapes,
        )

        WelcomeWords(
            seconds = seconds,
            fontSize = wordsSize,
            firstRowTop = wordsTop,
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(fadeHeight)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.52f to SetupPalette.Page.copy(alpha = 0.88f),
                        1f to SetupPalette.Page,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = titleStart, top = titleTop, end = 24.dp)
                .graphicsLayer {
                    alpha = enter.value * (1f - leave)
                    translationY = (1f - enter.value) * 18.dp.toPx()
                },
        ) {
            Text(
                text = "Welcome to",
                color = Color(0xFFA7A7A7),
                fontSize = (24f * u).sp,
                lineHeight = (28f * u).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = TitleTracking,
            )
            Spacer(Modifier.height(6.dp))
            StudiosKineticMultiFontTitle(scale = u)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 52.dp)
                .graphicsLayer {
                    alpha = enter.value * (1f - leave)
                    translationY = (1f - enter.value) * 16.dp.toPx()
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Let's listen",
                color = Color(0xFFD4D4D8),
                fontSize = (18f * u).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = TitleTracking,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .widthIn(min = 212.dp)
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onNext)
                    .padding(horizontal = 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Continue",
                    color = Color(0xFF101012),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.015).em,
                )
            }
        }
    }
}

private enum class LetterRenderMode {
    SOLID,
    HOLLOW_TO_FILL,
    DOUBLE_OUTLINE,
    STENCIL_GHOST,
}

private data class LetterStyleSpec(
    val family: FontFamily,
    val weight: FontWeight,
    val style: FontStyle,
    val renderMode: LetterRenderMode,
    val skewX: Float = 0f,
)

/**
 * Rich 8-font kinetic "STUDIOS" wordmark with distinct per-letter font transitions
 * AND multi-variation graffiti effects (spray scatter, diagonal slash, paint drips,
 * stencil echo, chalk starburst) triggered on every font shift.
 */
@Composable
private fun StudiosKineticMultiFontTitle(scale: Float) {
    val letters = remember { listOf("S", "T", "U", "D", "I", "O", "S") }
    var cycleTick by remember { mutableIntStateOf(0) }
    val graffitiBurst = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1550L)
            cycleTick++
            graffitiBurst.snapTo(1f)
            graffitiBurst.animateTo(0f, tween(560, easing = FastOutSlowInEasing))
        }
    }

    val measurer = rememberTextMeasurer()
    val fontSizeSp = (52f * scale).sp
    val graffitiVariant = cycleTick % 5

    Box(contentAlignment = Alignment.CenterStart) {
        // Multi-variation Graffiti Overlay Effect triggered on each font transition
        val burst = graffitiBurst.value
        if (burst > 0.01f) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = burst },
            ) {
                val w = size.width
                val h = size.height
                val rng = Random(cycleTick * 31 + 7)
                when (graffitiVariant) {
                    0 -> {
                        // Variation 1: Spray-paint scatter mist around the wordmark
                        repeat(28) {
                            val px = rng.nextFloat() * w
                            val py = rng.nextFloat() * h
                            val r = (1.1f + rng.nextFloat() * 2.4f) * density
                            drawCircle(
                                Color.White.copy(alpha = 0.72f * burst),
                                radius = r,
                                center = Offset(px, py),
                            )
                        }
                    }

                    1 -> {
                        // Variation 2: Bold diagonal graffiti tag slashes
                        val strokeW = 2.4.dp.toPx()
                        val p = 1f - burst
                        drawLine(
                            color = Color.White.copy(alpha = 0.82f * burst),
                            start = Offset(w * (0.05f + p * 0.1f), h * 0.85f),
                            end = Offset(w * (0.95f - p * 0.05f), h * 0.18f),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color(0xFFBDBDBD).copy(alpha = 0.55f * burst),
                            start = Offset(w * 0.12f, h * 0.94f),
                            end = Offset(w * 0.78f, h * 0.34f),
                            strokeWidth = strokeW * 0.65f,
                            cap = StrokeCap.Round,
                        )
                    }

                    2 -> {
                        // Variation 3: Street graffiti vertical paint drips under letters
                        val dripCount = 6
                        for (i in 0 until dripCount) {
                            val x = w * (0.08f + i * 0.165f)
                            val dripLen = (10f + rng.nextFloat() * 20f) * density * (1f - burst * 0.4f)
                            drawLine(
                                color = Color.White.copy(alpha = 0.78f * burst),
                                start = Offset(x, h * 0.72f),
                                end = Offset(x, h * 0.72f + dripLen),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawCircle(
                                Color.White.copy(alpha = 0.85f * burst),
                                radius = 2.1.dp.toPx(),
                                center = Offset(x, h * 0.72f + dripLen),
                            )
                        }
                    }

                    3 -> {
                        // Variation 4: Stencil underline + double accent bar
                        val y1 = h * 0.96f
                        val y2 = h * 1.04f
                        drawLine(
                            Color.White.copy(alpha = 0.85f * burst),
                            Offset(0f, y1),
                            Offset(w * (0.35f + 0.65f * (1f - burst)), y1),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            Color.White.copy(alpha = 0.45f * burst),
                            Offset(w * 0.18f, y2),
                            Offset(w * 0.82f, y2),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    else -> {
                        // Variation 5: Chalk starburst sparks at corners
                        val centers = listOf(Offset(w * 0.04f, h * 0.16f), Offset(w * 0.96f, h * 0.22f), Offset(w * 0.52f, h * 0.08f))
                        centers.forEach { c ->
                            for (a in 0 until 6) {
                                val rad = (a * 60.0) * PI / 180.0
                                val r0 = 3.dp.toPx()
                                val r1 = (9f + (1f - burst) * 7f).dp.toPx()
                                drawLine(
                                    Color.White.copy(alpha = 0.80f * burst),
                                    Offset(c.x + cos(rad).toFloat() * r0, c.y + sin(rad).toFloat() * r0),
                                    Offset(c.x + cos(rad).toFloat() * r1, c.y + sin(rad).toFloat() * r1),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((1.5f * scale).dp),
        ) {
            letters.forEachIndexed { idx, ch ->
                val styleIdx = (cycleTick + idx * 3) % 8
                val transVariant = (cycleTick + idx) % 4
                AnimatedContent(
                    targetState = styleIdx,
                    transitionSpec = {
                        when (transVariant) {
                            0 -> (fadeIn(tween(300)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { -it / 3 }) togetherWith
                                (fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 3 })
                            1 -> (fadeIn(tween(300)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.72f)) togetherWith
                                fadeOut(tween(200))
                            2 -> (fadeIn(tween(300)) + slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { if (idx % 2 == 0) 14 else -14 }) togetherWith
                                (fadeOut(tween(200)) + slideOutHorizontally(tween(220)) { if (idx % 2 == 0) -10 else 10 })
                            else -> (fadeIn(tween(300)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                                (fadeOut(tween(200)) + slideOutVertically(tween(220)) { -it / 3 })
                        }
                    },
                    label = "studiosLetter_$idx",
                ) { mode ->
                    val spec = when (mode) {
                        0 -> LetterStyleSpec(FontFamily.SansSerif, FontWeight.Black, FontStyle.Normal, LetterRenderMode.SOLID)
                        1 -> LetterStyleSpec(FontFamily.Serif, FontWeight.Bold, FontStyle.Italic, LetterRenderMode.SOLID)
                        2 -> LetterStyleSpec(FontFamily.Monospace, FontWeight.ExtraBold, FontStyle.Normal, LetterRenderMode.HOLLOW_TO_FILL)
                        3 -> LetterStyleSpec(FontFamily.SansSerif, FontWeight.Thin, FontStyle.Normal, LetterRenderMode.SOLID)
                        4 -> LetterStyleSpec(FontFamily.Serif, FontWeight.Black, FontStyle.Normal, LetterRenderMode.DOUBLE_OUTLINE)
                        5 -> LetterStyleSpec(FontFamily.SansSerif, FontWeight.ExtraBold, FontStyle.Italic, LetterRenderMode.STENCIL_GHOST, skewX = -4f)
                        6 -> LetterStyleSpec(FontFamily.Monospace, FontWeight.Medium, FontStyle.Italic, LetterRenderMode.HOLLOW_TO_FILL)
                        else -> LetterStyleSpec(FontFamily.Cursive, FontWeight.Bold, FontStyle.Normal, LetterRenderMode.SOLID)
                    }

                    val textStyle = TextStyle(
                        fontFamily = spec.family,
                        fontWeight = spec.weight,
                        fontStyle = spec.style,
                        fontSize = fontSizeSp,
                        lineHeight = (58f * scale).sp,
                        letterSpacing = TitleTracking,
                    )

                    when (spec.renderMode) {
                        LetterRenderMode.SOLID -> {
                            Text(
                                text = ch,
                                color = Color.White,
                                style = textStyle,
                            )
                        }

                        LetterRenderMode.HOLLOW_TO_FILL -> {
                            val hollowFill = remember(mode, cycleTick) { Animatable(0f) }
                            LaunchedEffect(mode, cycleTick) {
                                hollowFill.snapTo(0f)
                                delay(380L)
                                hollowFill.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                            }
                            val layout = remember(ch, textStyle) { measurer.measure(ch, textStyle) }
                            val wDp = with(LocalDensity.current) { layout.size.width.toDp() + 3.dp }
                            val hDp = with(LocalDensity.current) { layout.size.height.toDp() }
                            Canvas(modifier = Modifier.size(wDp, hDp)) {
                                drawText(layout, color = Color.White, drawStyle = Stroke(width = 1.65.dp.toPx()))
                                val f = hollowFill.value
                                if (f > 0.02f) {
                                    drawText(layout, color = Color.White.copy(alpha = f))
                                }
                            }
                        }

                        LetterRenderMode.DOUBLE_OUTLINE -> {
                            val layout = remember(ch, textStyle) { measurer.measure(ch, textStyle) }
                            val wDp = with(LocalDensity.current) { layout.size.width.toDp() + 5.dp }
                            val hDp = with(LocalDensity.current) { layout.size.height.toDp() }
                            Canvas(modifier = Modifier.size(wDp, hDp)) {
                                drawText(
                                    layout,
                                    color = Color.White.copy(alpha = 0.36f),
                                    topLeft = Offset(2.6.dp.toPx(), 2.dp.toPx()),
                                    drawStyle = Stroke(width = 1.2.dp.toPx()),
                                )
                                drawText(layout, color = Color.White, drawStyle = Stroke(width = 1.7.dp.toPx()))
                            }
                        }

                        LetterRenderMode.STENCIL_GHOST -> {
                            val layout = remember(ch, textStyle) { measurer.measure(ch, textStyle) }
                            val wDp = with(LocalDensity.current) { layout.size.width.toDp() + 5.dp }
                            val hDp = with(LocalDensity.current) { layout.size.height.toDp() }
                            Canvas(
                                modifier = Modifier
                                    .size(wDp, hDp)
                                    .graphicsLayer { rotationZ = spec.skewX },
                            ) {
                                drawText(
                                    layout,
                                    color = Color.White.copy(alpha = 0.28f),
                                    topLeft = Offset(3.dp.toPx(), 0f),
                                )
                                drawText(layout, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Gyroscope-coupled interactive dot grid with:
 * - Smooth parallax shifting from phone gyroscope + finger drag
 * - Smooth touch illumination + 3D expanding wave ripples
 * - Simple HOLLOW shapes (Square, Triangle, Circle, X) lit strictly ON/OFF (zero fade!) on the grid dots
 */
@Composable
private fun InteractiveWelcomeDots(
    spacing: Dp,
    seconds: FloatState,
    touchPoint: () -> Offset,
    touchGlow: () -> Float,
    shiftX: () -> Float,
    shiftY: () -> Float,
    waves: List<DotRippleWave>,
    shapes: List<GridHollowShape>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = spacing.toPx()
        val baseRadius = 1.4.dp.toPx()
        val touchRadiusPx = 155.dp.toPx()
        val sx = shiftX()
        val sy = shiftY()
        val tp = touchPoint()
        val glow = touchGlow()
        val t = seconds.floatValue
        val waveSpeed = 290.dp.toPx()
        val waveWidth = 56.dp.toPx()
        val hollowBandPx = step * 0.92f

        // Precompute current drifting centers & radii of the 4 simple hollow shapes
        val shapeCx = FloatArray(shapes.size)
        val shapeCy = FloatArray(shapes.size)
        val shapeR = FloatArray(shapes.size)
        for (i in shapes.indices) {
            val sh = shapes[i]
            shapeCx[i] = size.width * (sh.baseNormX + sin(t * 0.42f + sh.phase) * 0.14f) + sx * 0.7f
            shapeCy[i] = size.height * (sh.baseNormY + cos(t * 0.36f + sh.phase) * 0.08f) + sy * 0.7f
            shapeR[i] = sh.radiusDp.dp.toPx()
        }

        val startX = -step + ((sx % step) + step) % step
        val startY = -step + ((sy % step) + step) % step

        var y = startY
        while (y < size.height + step) {
            var x = startX
            while (x < size.width + step) {
                var radiusScale = 1f
                var brightness = 0f

                // Ambient 3D wave across grid
                val ambient = sin(x * 0.011f + y * 0.008f - t * 1.45f)
                if (ambient > 0.25f) {
                    val aBoost = (ambient - 0.25f) / 0.75f
                    radiusScale += aBoost * 0.34f
                    brightness += aBoost * 0.10f
                }

                // Smooth touch glow
                if (glow > 0.005f && tp != Offset.Unspecified) {
                    val d = hypot(x - tp.x, y - tp.y)
                    if (d < touchRadiusPx) {
                        val norm = 1f - (d / touchRadiusPx)
                        val smooth = norm * norm * (3f - 2f * norm) * glow
                        radiusScale += smooth * 1.35f
                        brightness += smooth * 0.85f
                    }
                }

                // Expanding 3D wave rings from touch
                for (i in waves.indices) {
                    val w = waves[i]
                    val age = t - w.startSec
                    if (age in 0f..2.1f) {
                        val waveR = age * waveSpeed
                        val dist = abs(hypot(x - w.origin.x, y - w.origin.y) - waveR)
                        if (dist < waveWidth) {
                            val crest = exp(-((dist / (waveWidth * 0.48f)) * (dist / (waveWidth * 0.48f))))
                            val lifeFade = (1f - age / 2.1f).coerceIn(0f, 1f)
                            val wBoost = crest * lifeFade
                            radiusScale += wBoost * 1.45f
                            brightness += wBoost * 0.72f
                        }
                    }
                }

                // Check crisp ON/OFF hollow geometric shapes (Square, Triangle, Circle, X — NO fade!)
                var litShapeColor: Color? = null
                for (i in shapes.indices) {
                    val sh = shapes[i]
                    val dx = x - shapeCx[i]
                    val dy = y - shapeCy[i]
                    val r = shapeR[i]
                    val onEdge = when (sh.kind) {
                        GridShapeKind.CIRCLE -> {
                            val dist = hypot(dx, dy)
                            abs(dist - r) <= hollowBandPx
                        }

                        GridShapeKind.SQUARE -> {
                            val ax = abs(dx)
                            val ay = abs(dy)
                            val maxD = max(ax, ay)
                            abs(maxD - r) <= hollowBandPx
                        }

                        GridShapeKind.TRIANGLE -> {
                            // Equilateral upright triangle hollow perimeter check
                            val v0x = 0f
                            val v0y = -r * 1.12f
                            val v1x = -r * 0.98f
                            val v1y = r * 0.68f
                            val v2x = r * 0.98f
                            val v2y = r * 0.68f
                            val dEdge = min(
                                distToSegment(dx, dy, v0x, v0y, v1x, v1y),
                                min(
                                    distToSegment(dx, dy, v1x, v1y, v2x, v2y),
                                    distToSegment(dx, dy, v2x, v2y, v0x, v0y),
                                ),
                            )
                            dEdge <= hollowBandPx
                        }

                        GridShapeKind.CROSS_X -> {
                            // Hollow X outline (two diagonal arms, hollow inside center!)
                            val arm = r * 0.88f
                            val d1 = distToSegment(dx, dy, -arm, -arm, arm, arm)
                            val d2 = distToSegment(dx, dy, -arm, arm, arm, -arm)
                            val minArm = min(d1, d2)
                            val centerHole = hypot(dx, dy) > step * 1.1f
                            minArm <= hollowBandPx * 0.85f && centerHole
                        }
                    }
                    if (onEdge) {
                        litShapeColor = sh.color
                        break
                    }
                }

                if (litShapeColor != null && brightness < 0.35f) {
                    // Pure crisp ON (no fade!)
                    drawCircle(
                        color = litShapeColor,
                        radius = baseRadius * max(1.18f, radiusScale.coerceIn(1f, 3.0f)),
                        center = Offset(x, y),
                    )
                } else {
                    val b = brightness.coerceIn(0f, 1f)
                    val dotColor = Color(
                        red = lerpFloat(SetupPalette.Dot.red, 1f, b),
                        green = lerpFloat(SetupPalette.Dot.green, 1f, b),
                        blue = lerpFloat(SetupPalette.Dot.blue, 1f, b),
                        alpha = lerpFloat(0.68f, 1f, b),
                    )
                    drawCircle(
                        color = dotColor,
                        radius = baseRadius * radiusScale.coerceIn(1f, 3.1f),
                        center = Offset(x, y),
                    )
                }
                x += step
            }
            y += step
        }
    }
}

private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val vx = x2 - x1
    val vy = y2 - y1
    val lenSq = vx * vx + vy * vy
    if (lenSq <= 0.0001f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * vx + (py - y1) * vy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * vx), py - (y1 + t * vy))
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

@Composable
private fun WelcomeWords(
    seconds: FloatState,
    fontSize: Dp,
    firstRowTop: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val resolver = LocalFontFamilyResolver.current
    val layouts by produceState<List<TextLayoutResult>?>(null, fontSize, density) {
        value = withContext(Dispatchers.Default) {
            val measurer = TextMeasurer(resolver, density, LayoutDirection.Ltr, 0)
            val style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { fontSize.toSp() },
                letterSpacing = (-0.02).em,
            )
            WELCOME_WORDS.map { measurer.measure(it, style, TextOverflow.Clip, softWrap = false, maxLines = 1) }
        }
    }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(layouts != null) {
        if (layouts != null) fade.animateTo(1f, tween(700))
    }

    Spacer(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .drawWithCache {
                val list = layouts
                val font = fontSize.toPx()
                val gap = font * 0.45f
                val pitch = font * 0.92f
                val top = firstRowTop.toPx()
                val outline = Stroke(width = 1.dp.toPx())
                val rows = if (list == null) 0 else ceil((size.height - top) / pitch).toInt().coerceAtLeast(1)
                val order = Array(rows) { row -> IntArray(WELCOME_WORDS.size) { (it + row * 7) % WELCOME_WORDS.size } }
                val starts = Array(rows) { FloatArray(WELCOME_WORDS.size) }
                var length = 0f
                if (list != null) {
                    for (row in 0 until rows) {
                        var x = 0f
                        for (i in order[row].indices) {
                            starts[row][i] = x
                            x += list[order[row][i]].size.width + gap
                        }
                        length = x
                    }
                }
                val speed = font * 0.18f
                onDrawBehind {
                    val t = seconds.floatValue
                    if (list == null || length <= 0f) return@onDrawBehind
                    for (row in 0 until rows) {
                        val direction = if (row % 2 == 0) 1f else -1f
                        val shift = ((t * speed * direction + row * length * 0.37f) % length + length) % length
                        val y = top + row * pitch
                        for (i in order[row].indices) {
                            val layout = list[order[row][i]]
                            val w = layout.size.width
                            val home = starts[row][i] - shift
                            for (loop in -1..1) {
                                val x = home + loop * length
                                if (x > size.width || x + w < 0f) continue
                                drawText(layout, color = SetupPalette.OutlineWord, topLeft = Offset(x, y), drawStyle = outline)
                            }
                        }
                    }
                }
            },
    )
}

@Composable
private fun WipeCurtain(progress: () -> Float, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.width * 0.42f).toSp(),
                    letterSpacing = (-0.03).em,
                )
                val word = measurer.measure("STUDIOSSTUDIOSSTUDIOS", style, softWrap = false)
                val outline = Stroke(width = 1.6.dp.toPx())
                onDrawBehind {
                    val p = progress()
                    if (p <= 0f || p >= CurtainTravel) return@onDrawBehind
                    val right = size.width * p
                    val left = right - size.width * CurtainSpan
                    clipRect(left = left.coerceAtLeast(0f), right = right.coerceAtMost(size.width)) {
                        drawRect(SetupPalette.CurtainFill)
                        val drift = p / CurtainTravel * size.height * 0.12f
                        val edge = right - word.size.height - size.width * 0.06f
                        translate(left = edge, top = size.height + word.size.width * 0.04f - drift) {
                            rotate(degrees = -90f, pivot = Offset.Zero) {
                                drawText(word, color = SetupPalette.CurtainOutline, drawStyle = outline)
                            }
                        }
                    }
                }
            },
    )
}

// ---------------------------------------------------------------------------
// Shared Setup Shell & Pills
// ---------------------------------------------------------------------------

@Composable
private fun SetupPageShell(
    badgeIcon: ImageVector,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
    bottomButtons: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SetupPalette.Page)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SetupPalette.Card)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
        } else {
            Spacer(Modifier.height(24.dp))
        }

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(SetupPalette.Badge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = SetupPalette.Page,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = title,
            color = SetupPalette.Title,
            fontSize = 34.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = TitleTracking,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            color = SetupPalette.Subtitle,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = SubtitleTracking,
        )

        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            content()
        }

        Spacer(Modifier.height(14.dp))
        bottomButtons()
    }
}

@Composable
private fun SetupPillButton(
    text: String,
    primary: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .background(
                when {
                    !enabled -> SetupPalette.ButtonSecondary.copy(alpha = 0.55f)
                    primary -> SetupPalette.ButtonPrimary
                    else -> SetupPalette.ButtonSecondary
                },
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) Color.White else SetupPalette.Muted,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.02).em,
        )
    }
}

// ---------------------------------------------------------------------------
// Step 2: Import Ask
// ---------------------------------------------------------------------------

@Composable
private fun ImportAskPage(
    onImportClick: () -> Unit,
    onSkipClick: () -> Unit,
) {
    SetupPageShell(
        badgeIcon = Icons.Rounded.LibraryMusic,
        title = "Bring your\nmusic over?",
        subtitle = "Sync your YouTube Music library or import your Spotify playlists directly into STUDIOS.",
        content = {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SetupPalette.Card)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Seamless sync",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Sign in to YouTube Music for full library, liked songs & playlist sync, or paste any public Spotify playlist link to match it automatically.",
                    color = SetupPalette.Subtitle,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
            }
        },
        bottomButtons = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SetupPillButton(text = "Import music", primary = true, onClick = onImportClick)
                SetupPillButton(text = "Start fresh", primary = false, onClick = onSkipClick)
            }
        },
    )
}

// ---------------------------------------------------------------------------
// Step 3: Providers List
// ---------------------------------------------------------------------------

@Composable
private fun ProvidersSetupPage(
    signedIn: Boolean,
    importedCount: Int,
    onBack: () -> Unit,
    onYouTubeClick: () -> Unit,
    onSpotifyClick: () -> Unit,
    onContinue: () -> Unit,
) {
    SetupPageShell(
        badgeIcon = Icons.Rounded.MusicNote,
        title = "Choose a\nservice",
        subtitle = "Connect your account or paste a playlist link. You can also import more anytime from Library.",
        onBack = onBack,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ImportProviderCardRow(
                    provider = StudiosImportProvider.YOUTUBE_MUSIC,
                    title = "YouTube Music",
                    subtitle = if (signedIn) "Connected · Library syncing" else "Sign in with Google to sync your library",
                    connected = signedIn,
                    onClick = onYouTubeClick,
                )
                ImportProviderCardRow(
                    provider = StudiosImportProvider.SPOTIFY,
                    title = "Spotify Playlist",
                    subtitle = if (importedCount > 0) {
                        "$importedCount playlist${if (importedCount > 1) "s" else ""} imported · Tap to add another"
                    } else {
                        "Paste a Spotify playlist URL to match tracks"
                    },
                    connected = importedCount > 0,
                    onClick = onSpotifyClick,
                )
            }
        },
        bottomButtons = {
            SetupPillButton(
                text = if (signedIn || importedCount > 0) "Continue" else "Skip for now",
                primary = signedIn || importedCount > 0,
                onClick = onContinue,
            )
        },
    )
}

// ---------------------------------------------------------------------------
// Step 4: Profile Page with live ProfileIdCard
// ---------------------------------------------------------------------------

@Composable
private fun ProfileSetupPage(
    username: String,
    cardNumber: String,
    joinedText: String,
    onUsernameChange: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    SetupPageShell(
        badgeIcon = Icons.Rounded.Person,
        title = "Make it\nyours",
        subtitle = "Pick the display name for your STUDIOS member card and Listen Together rooms.",
        onBack = onBack,
        content = {
            StudiosProfileIdCard(
                username = username,
                cardNumber = cardNumber,
                joinedText = joinedText,
                silver = false,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "DISPLAY NAME",
                color = SetupPalette.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.08.em,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SetupPalette.Field)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                if (username.isEmpty()) {
                    Text(
                        text = "Enter your name",
                        color = SetupPalette.Muted,
                        fontSize = 16.sp,
                    )
                }
                BasicTextField(
                    value = username,
                    onValueChange = { if (it.length <= 28) onUsernameChange(it) },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onContinue() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        bottomButtons = {
            SetupPillButton(
                text = "Continue",
                primary = true,
                onClick = onContinue,
            )
        },
    )
}

// ---------------------------------------------------------------------------
// Step 5: HelloCardStep
// ---------------------------------------------------------------------------

@Composable
private fun HelloCardStep(
    card: SetupCardInfo,
    onFinished: () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnFinished by rememberUpdatedState(onFinished)

    var time by remember { mutableFloatStateOf(0f) }
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    val confetti = remember { SetupConfetti.burst(count = 90, seed = card.cardNumber.hashCode()) }

    LaunchedEffect(Unit) {
        var start = 0L
        while (time * 1000f < HelloMomentMillis) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                time = (now - start) / 1_000_000_000f
            }
        }
        currentOnFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF2A2A2A), Color(0xFF0E0E0E)), radius = 1400f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch { tiltX.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
                        scope.launch { tiltY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
                    },
                ) { change, drag ->
                    change.consume()
                    scope.launch { tiltY.snapTo((tiltY.value + drag.x * 0.12f).coerceIn(-35f, 35f)) }
                    scope.launch { tiltX.snapTo((tiltX.value - drag.y * 0.12f).coerceIn(-35f, 35f)) }
                }
            },
    ) {
        val cardWidth = min(maxWidth.value * 0.86f, 420f).dp
        val cardCenterFromTop = 0.42f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        renderEffect = BlurEffect(
                            with(density) { 52.dp.toPx() },
                            with(density) { 52.dp.toPx() },
                            TileMode.Decal,
                        )
                    }
                    alpha = (time / 0.5f).coerceIn(0f, 1f)
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height * cardCenterFromTop)
                for (i in 0 until 4) {
                    val a = time * (0.6f + i * 0.17f) + i * 1.7f
                    drawCircle(
                        color = Color(0xFFD7D9DE).copy(alpha = 0.22f - i * 0.04f),
                        radius = size.width * (0.28f + 0.05f * i),
                        center = c + Offset(cos(a) * size.width * 0.12f, sin(a * 1.3f) * size.width * 0.1f),
                    )
                }
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * cardCenterFromTop)
            val far = hypot(size.width, size.height)
            val p = easeOutCubic((time / 0.9f).coerceIn(0f, 1f))
            if (p < 1f) drawCircle(Color.White.copy(alpha = 0.10f * (1f - p)), radius = far * p, center = c)
            val ring = easeOutCubic(((time - 0.12f) / 1.1f).coerceIn(0f, 1f))
            if (ring in 0.001f..0.999f) {
                drawCircle(
                    Color.White.copy(alpha = 0.35f * (1f - ring)),
                    radius = far * 0.75f * ring,
                    center = c,
                    style = Stroke(width = 3.dp.toPx() * (1f - ring) + 1f),
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            confetti.draw(this, origin = Offset(size.width / 2f, size.height * cardCenterFromTop), time = time - 0.15f)
        }

        StudiosProfileIdCard(
            username = card.username,
            cardNumber = card.cardNumber,
            joinedText = card.joinedText,
            silver = true,
            sheen = { 0.5f + (tiltY.value + cos(time * 1.4f) * 7f) / 45f },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (maxHeight * cardCenterFromTop - (cardWidth / IdCardAspect) / 2).coerceAtLeast(0.dp))
                .width(cardWidth)
                .graphicsLayer {
                    val enter = easeOutBack((time / 0.75f).coerceIn(0f, 1f))
                    val s = 0.6f + 0.4f * enter
                    scaleX = s
                    scaleY = s
                    alpha = (time / 0.25f).coerceIn(0f, 1f)
                    rotationZ = -8f * enter
                    rotationY = (1f - enter) * -55f + tiltY.value + cos(time * 1.4f) * 7f
                    rotationX = tiltX.value + sin(time * 1.1f) * 4f
                    cameraDistance = 14f * this.density
                },
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 28.dp, end = 28.dp, bottom = 40.dp)
                .graphicsLayer {
                    val p = easeOutCubic(((time - 0.35f) / 0.6f).coerceIn(0f, 1f))
                    alpha = p
                    translationY = (1f - p) * 40.dp.toPx()
                },
        ) {
            Text(
                text = "Hello",
                color = Color.White,
                fontSize = 64.sp,
                lineHeight = 66.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-2).sp,
            )
            Text(
                text = "Welcome to STUDIOS",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Step 6: DoneStep
// ---------------------------------------------------------------------------

@Composable
private fun DoneStep(
    card: SetupCardInfo,
    onFinished: () -> Unit,
) {
    var time by remember { mutableFloatStateOf(0f) }
    val currentOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(Unit) {
        var start = 0L
        while (time * 1000f < DoneMomentMillis) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                time = (now - start) / 1_000_000_000f
            }
        }
        currentOnFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SetupPalette.Page),
    ) {
        val cardWidth = min(maxWidth.value * 0.86f, 420f).dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val ring = easeOutCubic(((time - 0.1f) / 1.0f).coerceIn(0f, 1f))
            if (ring in 0.001f..0.999f) {
                drawCircle(
                    Color.White.copy(alpha = 0.22f * (1f - ring)),
                    radius = size.width * 0.9f * ring,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .graphicsLayer {
                        val s = easeOutBack((time / 0.5f).coerceIn(0f, 1f))
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(SetupPalette.Badge),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = SetupPalette.Page,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "All good!",
                color = SetupPalette.Subtitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer { alpha = ((time - 0.2f) / 0.4f).coerceIn(0f, 1f) },
            )
            Spacer(Modifier.height(36.dp))
            StudiosProfileIdCard(
                username = card.username,
                cardNumber = card.cardNumber,
                joinedText = card.joinedText,
                silver = true,
                sheen = { 0.3f + time / 2.5f },
                modifier = Modifier
                    .width(cardWidth)
                    .graphicsLayer {
                        val p = easeOutBack(((time - 0.15f) / 0.8f).coerceIn(0f, 1f))
                        translationY = (1f - p) * size.height * 1.4f
                        alpha = ((time - 0.15f) / 0.3f).coerceIn(0f, 1f)
                        rotationZ = -6f + (1f - p) * 10f
                        rotationY = sin(time * 1.2f) * 6f
                        cameraDistance = 14f * this.density
                    },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Profile ID Card
// ---------------------------------------------------------------------------

@Composable
private fun StudiosProfileIdCard(
    username: String,
    cardNumber: String,
    joinedText: String,
    modifier: Modifier = Modifier,
    silver: Boolean = false,
    sheen: () -> Float = { 0.5f },
) {
    val displayName = username.trim().ifEmpty { "Listener" }
    val initial = displayName.first().uppercaseChar().toString()
    val shape = RoundedCornerShape(24.dp)
    val bodyText = if (silver) Color(0xFF111114) else Color(0xFFE0E0E0)
    val mutedText = if (silver) Color(0xFF3A3A40) else Color(0xFF8A8A8A)
    val cardSurface = Color(0xFF171717)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(IdCardAspect)
            .clip(shape)
            .then(if (silver) Modifier.silverSurface(sheen) else Modifier.background(cardSurface)),
    ) {
        val unit = maxWidth / 332f
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = unit * 20f, top = unit * 15f, end = unit * 10f, bottom = unit * 14f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = mutedText,
                    modifier = Modifier.size(unit * 16f),
                )
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(unit * 78f)
                            .clip(CircleShape)
                            .background(if (silver) Color(0xFF3F3F46) else Color(0xFFD0D0D0)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            color = if (silver) Color.White else Color(0xFF171717),
                            fontSize = (unit.value * 30f).sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(unit * 16f))
                    Column(modifier = Modifier.weight(1f)) {
                        if (silver) {
                            Text(
                                text = "ID CARD OF",
                                color = mutedText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = (unit.value * 9.5f).sp,
                            )
                        }
                        Text(
                            text = displayName,
                            color = bodyText,
                            fontSize = (unit.value * 25f).sp,
                            lineHeight = (unit.value * 27f).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(unit * 2f))
                        Text(
                            text = joinedText,
                            color = mutedText,
                            fontSize = (unit.value * 11f).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = cardNumber,
                    color = mutedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = (unit.value * 10.5f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.End),
                )
            }
            StudiosMarqueeStrip(
                text = "STUDIOS",
                color = if (silver) Color(0xFF2B2B30).copy(alpha = 0.78f) else Color(0xFFDCDCDC),
                background = if (silver) Color.Black.copy(alpha = 0.16f) else Color(0xFF222222),
                modifier = Modifier
                    .width(unit * 42f)
                    .fillMaxHeight(),
                fontSizeSp = unit.value * 15.5f,
            )
        }
    }
}

private const val MarqueePeriodNanos = 5_200_000_000f

@Composable
private fun StudiosMarqueeStrip(
    text: String,
    color: Color,
    background: Color,
    fontSizeSp: Float,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val style = remember(color, fontSizeSp) {
        TextStyle(color = color, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    }
    val layout = remember(text, style) { measurer.measure("$text   ", style) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) progress = (progress + (now - last) / MarqueePeriodNanos) % 1f
                last = now
            }
        }
    }

    Canvas(modifier = modifier.scallopedStripBackground(background)) {
        val step = layout.size.width.toFloat().coerceAtLeast(1f)
        val waveInset = size.width * 0.14f
        val bandCenterX = waveInset + (size.width - waveInset) / 2f
        rotate(-90f, pivot = Offset.Zero) {
            val textTop = bandCenterX - layout.size.height / 2f
            var x = -size.height - step + progress * step
            while (x < step) {
                drawText(layout, topLeft = Offset(x, textTop))
                x += step
            }
        }
    }
}

private fun Modifier.scallopedStripBackground(color: Color): Modifier = drawWithCache {
    val waves = 6
    val waveH = size.height / waves
    val amp = (size.width * 0.16f).coerceAtMost(8f * density)
    val c = waveH * 0.18f
    val path = Path().apply {
        moveTo(amp, 0f)
        for (i in 0 until waves) {
            val y0 = i * waveH
            val yMid = y0 + waveH * 0.5f
            val y1 = (i + 1) * waveH
            cubicTo(amp, y0 + c, 0f, yMid - c, 0f, yMid)
            cubicTo(0f, yMid + c, amp, y1 - c, amp, y1)
        }
        lineTo(size.width, size.height)
        lineTo(size.width, 0f)
        close()
    }
    onDrawBehind {
        drawPath(path, color = color)
    }
}

private fun Modifier.silverSurface(sheen: () -> Float): Modifier = drawWithCache {
    val base = Brush.linearGradient(
        0f to Color(0xFFBFC1C6),
        0.35f to Color(0xFFE9EAEE),
        0.55f to Color(0xFFA9ABB2),
        0.8f to Color(0xFFD7D9DE),
        1f to Color(0xFF9C9EA5),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    val lines = (size.height / 3f).toInt()
    onDrawBehind {
        drawRect(base)
        for (i in 0 until lines) {
            val y = i * 3f
            drawLine(
                Color.White.copy(alpha = if (i % 2 == 0) 0.05f else 0.025f),
                Offset(0f, y),
                Offset(size.width, y),
                strokeWidth = 1f,
            )
        }
        val center = sheen().coerceIn(-0.2f, 1.2f) * size.width
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = 0.55f),
                1f to Color.Transparent,
                start = Offset(center - size.width * 0.35f, 0f),
                end = Offset(center + size.width * 0.15f, size.height),
            ),
            blendMode = BlendMode.Screen,
        )
    }
}

private fun easeOutCubic(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)

private fun easeOutBack(t: Float): Float {
    val c1 = 1.4f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}

private class SetupConfetti private constructor(private val pieces: List<Piece>) {
    private class Piece(
        val vx: Float,
        val vy: Float,
        val spin: Float,
        val flutter: Float,
        val w: Float,
        val h: Float,
        val round: Boolean,
        val color: Color,
    )

    fun draw(scope: DrawScope, origin: Offset, time: Float) = with(scope) {
        if (time <= 0f) return@with
        val unit = size.minDimension / 400f
        val gravity = 900f * unit
        pieces.forEach { p ->
            val x = origin.x + p.vx * unit * time + sin(time * p.flutter) * 10f * unit
            val y = origin.y + p.vy * unit * time + 0.5f * gravity * time * time
            val fade = (1f - ((time - 1.9f) / 0.9f)).coerceIn(0f, 1f)
            if (fade <= 0f || y > size.height + 20f) return@forEach
            val w = p.w * unit
            val h = p.h * unit * (0.35f + 0.65f * abs(cos(time * p.flutter)))
            rotate(degrees = p.spin * time, pivot = Offset(x, y)) {
                if (p.round) {
                    drawCircle(p.color.copy(alpha = p.color.alpha * fade), radius = w / 2f, center = Offset(x, y))
                } else {
                    drawRect(
                        p.color.copy(alpha = p.color.alpha * fade),
                        topLeft = Offset(x - w / 2f, y - h / 2f),
                        size = Size(w, h),
                    )
                }
            }
        }
    }

    companion object {
        private val palette = listOf(
            Color.White,
            Color(0xFFE9EAEE),
            Color(0xFFC4C6CC),
            Color(0xFF9EA1A8),
            Color(0xFFF5F5F7),
            Color(0xFF7D8088),
        )

        fun burst(count: Int, seed: Int): SetupConfetti {
            val random = Random(seed)
            val pieces = List(count) {
                val angle = (-PI / 2 + (random.nextFloat() - 0.5f) * PI * 1.25f).toFloat()
                val speed = 260f + random.nextFloat() * 420f
                Piece(
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    spin = (random.nextFloat() - 0.5f) * 720f,
                    flutter = 4f + random.nextFloat() * 8f,
                    w = 5f + random.nextFloat() * 6f,
                    h = 3f + random.nextFloat() * 4f,
                    round = random.nextFloat() < 0.25f,
                    color = palette[random.nextInt(palette.size)],
                )
            }
            return SetupConfetti(pieces)
        }
    }
}
