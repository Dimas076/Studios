package com.music.bitchord.ui.components

import com.music.bitchord.ui.tr
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Tag
import com.music.bitchord.ui.ListeningPillEvent
import com.music.bitchord.ui.LowBatteryPillEvent
import com.music.bitchord.ui.PromoIgPillEvent
import com.music.bitchord.ui.UpdatePopupEvent
import com.music.bitchord.ui.WiredJackPillEvent
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.playback.AudioRouting
import com.music.bitchord.ui.BtConnectBanner
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Crisp Mochy-style Home Top-Left Header rendered ABOVE TopFadeBlur so
 * neither the Spotify mark nor the "Home" title is ever blurred by BitChord's progressive top blur.
 */
@Composable
fun CrispHomeLogoHeader(modifier: Modifier = Modifier) {
    val homeScrolled by SpotifyModState.homeScrolled.collectAsStateWithLifecycle()
    val splashLanded by SpotifyModState.splashLanded.collectAsStateWithLifecycle()
    val pullProg by SpotifyModState.searchPullProgress.collectAsStateWithLifecycle()
    val effectiveScrolled = homeScrolled && splashLanded
    val topBarProgress by animateFloatAsState(
        targetValue = if (effectiveScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "crispHomeTopBarMorph",
    )
    Box(
        modifier = modifier
            .windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets())
            .padding(start = 18.dp, top = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val logoBlurDp = (topBarProgress * 12f).dp
        val activeBrand by SpotifyModState.brandStyle.collectAsStateWithLifecycle()
        val headerLogoRes = when (activeBrand) {
            com.music.bitchord.ui.BrandStyle.STUDIOS -> R.drawable.beryl_logo_header
            com.music.bitchord.ui.BrandStyle.SPOTIFY -> R.drawable.ic_spotify_mark
            com.music.bitchord.ui.BrandStyle.SOUNDCLOUD -> R.drawable.ic_brand_notif_soundcloud
            com.music.bitchord.ui.BrandStyle.APPLE_MUSIC -> R.drawable.ic_brand_notif_apple_music
        }
        androidx.compose.foundation.Image(
            painter = painterResource(id = headerLogoRes),
            contentDescription = activeBrand.displayName,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
            modifier = Modifier
                .size(40.dp)
                .onGloballyPositioned { coords ->
                    val r = coords.boundsInRoot()
                    if (r.width > 0f && r.height > 0f) {
                        SpotifyModState.homeLogoBounds.value =
                            floatArrayOf(r.left, r.top, r.right, r.bottom)
                    }
                }
                .then(if (logoBlurDp > 0.3.dp) Modifier.blur(logoBlurDp) else Modifier)
                .graphicsLayer {
                    val baseAlpha = if (splashLanded) 1f else 0f
                    alpha = baseAlpha * (1f - topBarProgress) * (1f - (pullProg * 0.45f).coerceIn(0f, 0.7f))
                    val scale = 1f - topBarProgress * 0.25f
                    scaleX = scale
                    scaleY = scale
                    translationY = -topBarProgress * 8f
                    transformOrigin = TransformOrigin(0f, 0.5f)
                },
        )
        if (topBarProgress > 0.01f) {
            val homeBlurDp = ((1f - topBarProgress) * 12f).dp
            Text(
                text = "Home",
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                letterSpacing = (-0.04).em,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        SpotifyModState.homeScrollToTopTrigger.value++
                    }
                    .padding(vertical = 2.dp, horizontal = 2.dp)
                    .then(if (homeBlurDp > 0.3.dp) Modifier.blur(homeBlurDp) else Modifier)
                    .graphicsLayer {
                        alpha = topBarProgress
                        val sc = 0.90f + 0.10f * topBarProgress
                        scaleX = sc
                        scaleY = sc
                        translationY = (1f - topBarProgress) * 10f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
            )
        }
    }
}

private val AppleOutEasing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f)
private val AppleInEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun audioDeviceIcon(
    kind: AudioRouting.Kind,
    form: AudioRouting.Form,
    volumeFraction: Float = 0.7f,
): ImageVector = when (kind) {
    AudioRouting.Kind.BLUETOOTH -> when (form) {
        AudioRouting.Form.BUDS -> Icons.Rounded.Earbuds
        AudioRouting.Form.HEADPHONES -> Icons.Rounded.Headphones
        AudioRouting.Form.SPEAKER -> Icons.Rounded.Speaker
        AudioRouting.Form.CAR -> Icons.Rounded.DirectionsCar
        AudioRouting.Form.UNKNOWN -> Icons.Rounded.BluetoothAudio
    }
    AudioRouting.Kind.WIRED -> Icons.Rounded.Headphones
    AudioRouting.Kind.USB -> Icons.Rounded.Usb
    AudioRouting.Kind.HDMI -> Icons.Rounded.Speaker
    else -> when {
        volumeFraction <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
        volumeFraction < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
}

private fun iconForFormString(form: String, isDisconnected: Boolean): ImageVector {
    if (isDisconnected) return Icons.Rounded.BluetoothDisabled
    return when (form) {
        "BUDS" -> Icons.Rounded.Earbuds
        "HEADPHONES", "WIRED" -> Icons.Rounded.Headphones
        "SPEAKER" -> Icons.Rounded.Speaker
        "CAR" -> Icons.Rounded.DirectionsCar
        "USB" -> Icons.Rounded.Usb
        "PHONE" -> Icons.AutoMirrored.Rounded.VolumeUp
        else -> Icons.Rounded.BluetoothAudio
    }
}

/**
 * Unified iOS 26 / macOS Liquid Glass Punch-Hole Pill for:
 * 1. Volume Control (triggered from hardware keys OR Bluetooth AVRCP volume controls, with clickable output switcher)
 * 2. Bluetooth Audio Connected Popup (3.5s idle, iOS Duo circular white battery ring animating 0 -> level around device icon)
 * 3. Bluetooth Audio Disconnected Popup (3.5s idle, crisp white BluetoothDisabled icon)
 */
@Composable
fun MacOsVolumeHudOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val selectedRouteId by AudioRouting.selectedId.collectAsStateWithLifecycle()
    val liveBtBattery by SpotifyModState.activeBtBatteryPct.collectAsStateWithLifecycle()
    val pillPosition by SpotifyModState.hudPillPosition.collectAsStateWithLifecycle()
    LaunchedEffect(context) {
        val savedPos = context.getSharedPreferences("studios_hud_prefs", Context.MODE_PRIVATE)
            .getString("hud_pill_position", null)
        if (savedPos != null) {
            SpotifyModState.hudPillPosition.value = com.music.bitchord.ui.HudPillPosition.fromKey(savedPos)
        }
    }

    val openAnim = remember { Animatable(0f) }
    val nudgeAnim = remember { Animatable(0f) }
    val iconPop = remember { Animatable(1f) }
    val batteryRingAnim = remember { Animatable(0f) }

    var visible by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPing by remember { mutableIntStateOf(0) }
    var eventSeq by remember { mutableIntStateOf(0) }
    var pressCount by remember { mutableIntStateOf(0) }
    var targetVol by remember { mutableFloatStateOf(0.5f) }
    var activeBanner by remember { mutableStateOf<BtConnectBanner?>(null) }
    var activeUpdate by remember { mutableStateOf<UpdatePopupEvent?>(null) }
    var activeListening by remember { mutableStateOf<ListeningPillEvent?>(null) }
    var activePromoIg by remember { mutableStateOf<PromoIgPillEvent?>(null) }
    var activeWiredJack by remember { mutableStateOf<WiredJackPillEvent?>(null) }
    var activeLowBatt by remember { mutableStateOf<LowBatteryPillEvent?>(null) }

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        eventSeq++
    }

    val activeDevice = remember(selectedRouteId, eventSeq, visible) {
        audioManager?.let { am -> AudioRouting.outputs(am).firstOrNull { it.isActive } }
    }

    LaunchedEffect(visible) {
        SpotifyModState.volumeHudVisible.value = visible
    }

    // Animate iOS circular battery ring smoothly from 0 -> level for BOTH BT Connect Pill AND Volume Pill (including delayed Android battery arrival!)
    val effectiveBatteryPct = when {
        liveBtBattery in 0..100 -> liveBtBattery
        activeBanner != null && activeBanner!!.batteryPct in 0..100 -> activeBanner!!.batteryPct
        else -> -1
    }
    LaunchedEffect(visible, activeBanner?.timestampMs, effectiveBatteryPct) {
        val isBtActive = (activeBanner != null && !activeBanner!!.isDisconnected) ||
            (activeBanner == null && activeDevice?.kind == AudioRouting.Kind.BLUETOOTH)
        if (visible && isBtActive && effectiveBatteryPct in 0..100) {
            if (batteryRingAnim.value < 0.01f) {
                delay(100L)
            }
            batteryRingAnim.animateTo(
                targetValue = (effectiveBatteryPct / 100f).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 680, easing = AppleInEasing),
            )
        } else if (!visible) {
            batteryRingAnim.snapTo(0f)
        }
    }

    val showingUpdate = activeUpdate != null
    val showingListening = activeListening != null
    val showingPromoIg = activePromoIg != null
    val showingWiredJack = activeWiredJack != null
    val showingLowBatt = activeLowBatt != null
    val showingBanner = activeBanner != null || showingUpdate || showingListening || showingPromoIg || showingWiredJack || showingLowBatt
    val slimMode = !showingBanner && pressCount >= 2 && !isDragging

    val smoothVol by animateFloatAsState(
        targetValue = targetVol,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
        label = "macOsVolFill",
    )
    val stageWidth by animateDpAsState(
        targetValue = when {
            showingPromoIg -> 178.dp
            showingListening -> 196.dp
            showingWiredJack -> 226.dp
            showingLowBatt -> 260.dp
            showingBanner -> 248.dp
            slimMode -> 164.dp
            else -> 218.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 290f),
        label = "volStageW",
    )
    val stageHeight by animateDpAsState(
        targetValue = when {
            showingPromoIg -> 44.dp
            showingListening -> 44.dp
            showingWiredJack -> 46.dp
            showingLowBatt -> 52.dp
            showingBanner -> 50.dp
            slimMode -> 25.dp
            else -> 42.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 290f),
        label = "volStageH",
    )
    val iconPresence by animateFloatAsState(
        targetValue = if (slimMode) 0f else 1f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "volIconPresence",
    )

    fun applyTouchVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        targetVol = clamped
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val idx = (clamped * max).roundToInt().coerceIn(0, max)
        SpotifyModState.lastInternalVolumeChangeMs = System.currentTimeMillis()
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, idx, 0) }
        dragPing++
    }

    fun switchAudioOutput() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
        val outputs = AudioRouting.outputs(am)
        if (outputs.size < 2) {
            val curName = outputs.firstOrNull()?.name?.ifBlank { "Phone Speaker" } ?: "Phone Speaker"
            activeBanner = BtConnectBanner(
                deviceName = curName,
                form = outputs.firstOrNull()?.let {
                    if (it.kind == AudioRouting.Kind.BLUETOOTH) it.form.name else it.kind.name
                } ?: "PHONE",
                subtitle = "Connected",
            )
            eventSeq++
            return
        }
        val currentIdx = outputs.indexOfFirst { it.isActive }.coerceAtLeast(0)
        val next = outputs[(currentIdx + 1) % outputs.size]
        AudioRouting.select(next.id)
        val label = next.name.ifBlank {
            when (next.kind) {
                AudioRouting.Kind.PHONE -> "Phone Speaker"
                AudioRouting.Kind.BLUETOOTH -> "Bluetooth Audio"
                AudioRouting.Kind.WIRED -> "Wired Headphones"
                AudioRouting.Kind.USB -> "USB Audio"
                else -> "Audio Output"
            }
        }
        val formStr = if (next.kind == AudioRouting.Kind.BLUETOOTH) next.form.name else next.kind.name
        activeBanner = BtConnectBanner(
            deviceName = label,
            form = formStr,
            subtitle = "Connected to $label",
            batteryPct = if (next.kind == AudioRouting.Kind.BLUETOOTH) readConnectedBtBattery(context, label) else -1,
        )
        pressCount = 1
        eventSeq++
    }

    // Collector 1: Hardware volume keys OR Bluetooth AVRCP volume changes
    LaunchedEffect(Unit) {
        SpotifyModState.volumeHudEvent.collect { ev ->
            val (fraction, dir, ts) = ev
            if (System.currentTimeMillis() - ts > 450L) return@collect
            activeBanner = null
            activeUpdate = null
            activeListening = null
            activePromoIg = null
            activeWiredJack = null
            activeLowBatt = null
            targetVol = fraction.coerceIn(0f, 1f)
            eventSeq++
            if (!visible) {
                pressCount = 1
                visible = true
            } else {
                pressCount = (pressCount + 1).coerceAtMost(10)
            }

            launch {
                nudgeAnim.animateTo(
                    targetValue = dir * 2.0f,
                    animationSpec = tween(durationMillis = 100, easing = AppleInEasing),
                )
                nudgeAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 240f),
                )
            }
            launch {
                iconPop.snapTo(1.12f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 300f))
            }
            launch {
                openAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 240f),
                )
            }
        }
    }

    // Collector 2: Bluetooth Audio Connected / Disconnected popup (3.5s idle)
    LaunchedEffect(Unit) {
        SpotifyModState.btConnectEvent.collect { banner ->
            if (System.currentTimeMillis() - banner.timestampMs > 2500L) return@collect
            activeUpdate = null
            activeListening = null
            activeBanner = banner
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.15f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 235f),
                )
            }
        }
    }

    // Collector 3: GitHub Releases Update Notification Pill (5s idle, Download icon + # Update button)
    LaunchedEffect(Unit) {
        SpotifyModState.updatePopupEvents.collect { upd ->
            activeBanner = null
            activeListening = null
            activeUpdate = upd
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.16f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 235f),
                )
            }
        }
    }

    // Collector 4a: Consume pending Listening Pill on mount without cancelling coroutine when clearing StateFlow!
    LaunchedEffect(Unit) {
        SpotifyModState.pendingListeningPill.collect { ev ->
            if (ev == null) return@collect
            SpotifyModState.pendingListeningPill.value = null
            delay(220L)
            activeBanner = null
            activeUpdate = null
            activePromoIg = null
            activeWiredJack = null
            activeLowBatt = null
            activeListening = ev
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.14f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 235f),
                )
            }
        }
    }

    // Collector 4b: Live stream Listening Pill events
    LaunchedEffect(Unit) {
        SpotifyModState.listeningPillEvents.collect { ev ->
            if (SpotifyModState.pendingListeningPill.value == ev) {
                SpotifyModState.pendingListeningPill.value = null
            }
            activeBanner = null
            activeUpdate = null
            activePromoIg = null
            activeWiredJack = null
            activeLowBatt = null
            activeListening = ev
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.14f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 235f),
                )
            }
        }
    }

    // Collector 5: Cold-start Instagram Promo Pill (White IG logo + @f2iba_21, 4.5s, tap opens IG)
    LaunchedEffect(Unit) {
        SpotifyModState.promoIgPillEvents.collect { ev ->
            activeBanner = null
            activeUpdate = null
            activeListening = null
            activeWiredJack = null
            activeLowBatt = null
            activePromoIg = ev
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.16f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 235f))
            }
        }
    }

    // Collector 6: Wired Headphone Jack Connected / Disconnected Pill
    LaunchedEffect(Unit) {
        SpotifyModState.wiredJackPillEvents.collect { ev ->
            activeBanner = null
            activeUpdate = null
            activeListening = null
            activePromoIg = null
            activeLowBatt = null
            activeWiredJack = ev
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.16f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 235f))
            }
        }
    }

    // Collector 7: TWS / Bluetooth Low Battery Warning Pill (<20%)
    LaunchedEffect(Unit) {
        SpotifyModState.lowBatteryPillEvents.collect { ev ->
            activeBanner = null
            activeUpdate = null
            activeListening = null
            activePromoIg = null
            activeWiredJack = null
            activeLowBatt = ev
            pressCount = 1
            visible = true
            eventSeq++
            launch {
                iconPop.snapTo(1.18f)
                iconPop.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 280f))
            }
            launch {
                openAnim.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 235f))
            }
        }
    }

    // Auto-hide timer: 5s Update, 4.5s IG Promo, 4.2s Low Battery, 4s Listening, 3.5s BT/Jack, 1.9s Volume
    LaunchedEffect(eventSeq, dragPing, isDragging, visible, showingBanner, showingUpdate, showingListening, showingPromoIg, showingWiredJack, showingLowBatt) {
        if (!visible || isDragging) return@LaunchedEffect
        val hideMs = when {
            showingUpdate -> 5000L
            showingPromoIg -> 4500L
            showingLowBatt -> 4200L
            showingListening -> 4000L
            showingWiredJack -> 3200L
            showingBanner -> 3500L
            else -> 1900L
        }
        delay(hideMs)
        openAnim.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 340, easing = AppleOutEasing),
        )
        visible = false
        activeBanner = null
        activeUpdate = null
        activeListening = null
        activePromoIg = null
        activeWiredJack = null
        activeLowBatt = null
        pressCount = 0
    }

    if (!visible) return

    val p = openAnim.value.coerceIn(0f, 1.15f)
    val pClamped = p.coerceIn(0f, 1f)
    val inv = (1f - pClamped).coerceIn(0f, 1f)
    val isSidePos = pillPosition == com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER ||
        pillPosition == com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER
    val pillW = lerpDp(32.dp, stageWidth, pClamped)
    val pillH = lerpDp(32.dp, stageHeight, pClamped)
    val yOffsetDp = lerpDp(6.dp, 48.dp, pClamped)

    val boxAlignment = when (pillPosition) {
        com.music.bitchord.ui.HudPillPosition.TOP_CENTER -> Alignment.TopCenter
        com.music.bitchord.ui.HudPillPosition.TOP_RIGHT -> Alignment.TopEnd
        com.music.bitchord.ui.HudPillPosition.TOP_LEFT -> Alignment.TopStart
        com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER -> Alignment.CenterStart
        com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER -> Alignment.CenterEnd
    }
    val topPad = when (pillPosition) {
        com.music.bitchord.ui.HudPillPosition.TOP_CENTER -> yOffsetDp
        com.music.bitchord.ui.HudPillPosition.TOP_RIGHT,
        com.music.bitchord.ui.HudPillPosition.TOP_LEFT -> 46.dp
        com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER,
        com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER -> 0.dp
    }
    val bottomPad = if (isSidePos) 56.dp else 0.dp
    val startPad = when (pillPosition) {
        com.music.bitchord.ui.HudPillPosition.TOP_LEFT -> 14.dp
        com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER -> 12.dp
        else -> 0.dp
    }
    val endPad = when (pillPosition) {
        com.music.bitchord.ui.HudPillPosition.TOP_RIGHT -> 14.dp
        com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER -> 12.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPad, bottom = bottomPad, start = startPad, end = endPad),
        contentAlignment = boxAlignment,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val baseNudge = nudgeAnim.value.dp.toPx()
                val dirTx = when (pillPosition) {
                    com.music.bitchord.ui.HudPillPosition.TOP_CENTER -> 0f
                    com.music.bitchord.ui.HudPillPosition.TOP_RIGHT -> inv * 44.dp.toPx()
                    com.music.bitchord.ui.HudPillPosition.TOP_LEFT -> -inv * 44.dp.toPx()
                    com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER -> -inv * 96.dp.toPx()
                    com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER -> inv * 96.dp.toPx()
                }
                val dirTy = when (pillPosition) {
                    com.music.bitchord.ui.HudPillPosition.TOP_CENTER -> 0f
                    com.music.bitchord.ui.HudPillPosition.TOP_RIGHT,
                    com.music.bitchord.ui.HudPillPosition.TOP_LEFT -> -inv * 22.dp.toPx()
                    com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER,
                    com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER -> -inv * 6.dp.toPx()
                }
                transformOrigin = when (pillPosition) {
                    com.music.bitchord.ui.HudPillPosition.TOP_CENTER -> TransformOrigin(0.5f, 0f)
                    com.music.bitchord.ui.HudPillPosition.TOP_RIGHT -> TransformOrigin(1f, 0f)
                    com.music.bitchord.ui.HudPillPosition.TOP_LEFT -> TransformOrigin(0f, 0f)
                    com.music.bitchord.ui.HudPillPosition.LEFT_SIDE_UPPER -> TransformOrigin(0f, 0.5f)
                    com.music.bitchord.ui.HudPillPosition.RIGHT_SIDE_UPPER -> TransformOrigin(1f, 0.5f)
                }
                translationX = baseNudge + dirTx
                translationY = dirTy
                val sc = 0.70f + 0.30f * p
                scaleX = sc
                scaleY = sc
                alpha = AppleInEasing.transform(pClamped)
            },
        ) {
        Box(
            modifier = Modifier
                .then(
                    if (isSidePos) {
                        Modifier
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    constraints.copy(
                                        minWidth = 0,
                                        minHeight = 0,
                                        maxWidth = constraints.maxHeight,
                                        maxHeight = constraints.maxWidth,
                                    ),
                                )
                                layout(placeable.height, placeable.width) {
                                    placeable.place(
                                        x = (placeable.height - placeable.width) / 2,
                                        y = (placeable.width - placeable.height) / 2,
                                    )
                                }
                            }
                            .graphicsLayer { rotationZ = -90f }
                    } else {
                        Modifier
                    },
                )
                .width(pillW)
                .height(pillH)
                .then(
                    if (isGlassSupported()) {
                        Modifier
                            .liquidGlass(
                                shape = CircleShape,
                                surfaceTint = Color.White.copy(alpha = 0.11f),
                            )
                            .border(0.65.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF282A30).copy(alpha = 0.62f))
                            .border(0.65.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    },
                )
                .then(
                    if (!showingBanner) {
                        Modifier
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    if (size.width > 0 && offset.x > 42.dp.toPx()) {
                                        applyTouchVolume(offset.x / size.width.toFloat())
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { isDragging = true },
                                    onDragEnd = { isDragging = false },
                                    onDragCancel = { isDragging = false },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        if (size.width > 0) {
                                            applyTouchVolume(change.position.x / size.width.toFloat())
                                        }
                                    },
                                )
                            }
                    } else if (showingPromoIg) {
                        Modifier.clickable {
                            val targetUrl = activePromoIg?.url ?: "https://www.instagram.com/zyferon01"
                            runCatching {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(targetUrl),
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                            activePromoIg = null
                            visible = false
                        }
                    } else if (showingWiredJack || showingLowBatt) {
                        Modifier.clickable {
                            activeWiredJack = null
                            activeLowBatt = null
                            visible = false
                        }
                    } else if (showingListening) {
                        Modifier.clickable {
                            activeListening = null
                            visible = false
                            com.music.bitchord.ui.SpotifyModState.openListenTogetherHubTrigger.value = System.nanoTime()
                        }
                    } else if (showingUpdate) {
                        Modifier
                    } else {
                        Modifier.clickable {
                            if (activeBanner?.isDisconnected == false) switchAudioOutput()
                        }
                    },
                )
                .padding(horizontal = if (slimMode) 10.dp else 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (pClamped > 0.30f) {
                val contentAlpha = ((pClamped - 0.30f) / 0.70f).coerceIn(0f, 1f)
                if (activePromoIg != null) {
                    val ig = activePromoIg!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = contentAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        InstagramWhiteGlyph(
                            modifier = Modifier
                                .size(19.dp)
                                .graphicsLayer {
                                    scaleX = iconPop.value
                                    scaleY = iconPop.value
                                },
                        )
                        androidx.compose.foundation.layout.Spacer(Modifier.width(9.dp))
                        Text(
                            text = ig.handle,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else if (activeWiredJack != null) {
                    val jack = activeWiredJack!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = contentAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = "Wired Headphones",
                            tint = Color.White,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconPop.value
                                    scaleY = iconPop.value
                                },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Headphones",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (jack.connected) "Connected" else "Disconnected",
                                color = if (jack.connected) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.60f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (jack.connected) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.35f)),
                        )
                    }
                } else if (activeLowBatt != null) {
                    val lb = activeLowBatt!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = contentAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = "TWS Low Battery",
                            tint = Color.White,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconPop.value
                                    scaleY = iconPop.value
                                },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = tr("Battery Low", "Baterai Lemah"),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                LowBatteryRedPulseDot()
                            }
                            Text(
                                text = lb.deviceName.ifBlank { "Bluetooth Device" },
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LowBatteryAnimatedRing(percent = lb.batteryPct.coerceIn(1, 20))
                    }
                } else if (activeListening != null) {
                    val listening = activeListening!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = contentAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        ListeningWaveIndicator(
                            modifier = Modifier
                                .size(width = 22.dp, height = 16.dp)
                                .graphicsLayer {
                                    scaleX = iconPop.value
                                    scaleY = iconPop.value
                                },
                        )
                        androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Listening • ${listening.memberCount}",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else if (activeUpdate != null) {
                    val upd = activeUpdate!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = contentAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Update available",
                            tint = Color.White,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconPop.value
                                    scaleY = iconPop.value
                                },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update v${upd.version}",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tr("New Beryl release", "Versi Beryl baru"),
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    runCatching {
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse(upd.downloadUrl),
                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                    activeUpdate = null
                                    visible = false
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Update",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else AnimatedContent(
                    targetState = activeBanner,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = AppleInEasing)) +
                            scaleIn(spring(0.78f, 320f), initialScale = 0.90f)) togetherWith
                            (fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.90f))
                    },
                    label = "pillModeMorph",
                ) { banner ->
                    if (banner != null) {
                        val hasBatteryRing = !banner.isDisconnected && effectiveBatteryPct in 0..100
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = contentAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .graphicsLayer {
                                        scaleX = iconPop.value
                                        scaleY = iconPop.value
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (hasBatteryRing) {
                                    // iOS Duo Circular White Battery Ring (0-100% starting at top-center -90 deg, no % text!)
                                    val sweep = batteryRingAnim.value.coerceIn(0f, 1f) * 360f
                                    Canvas(modifier = Modifier.size(34.dp)) {
                                        val strokeW = 2.4.dp.toPx()
                                        val inset = strokeW / 2f
                                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                                        val topLeft = Offset(inset, inset)
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.16f),
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                        )
                                        if (sweep > 0.5f) {
                                            drawArc(
                                                color = Color.White,
                                                startAngle = -90f,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = if (banner.isDisconnected) 0.10f else 0.14f)),
                                    )
                                }
                                Icon(
                                    imageVector = iconForFormString(banner.form, banner.isDisconnected),
                                    contentDescription = banner.deviceName,
                                    tint = if (banner.isDisconnected) Color.White.copy(alpha = 0.88f) else Color.White,
                                    modifier = Modifier.size(16.5.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = banner.deviceName,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = banner.subtitle,
                                    color = Color.White.copy(alpha = if (banner.isDisconnected) 0.62f else 0.74f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = contentAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(
                                if (iconPresence > 0.05f) (10f * iconPresence).dp else 0.dp,
                            ),
                        ) {
                            if (iconPresence > 0.05f) {
                                val devKind = activeDevice?.kind ?: AudioRouting.Kind.PHONE
                                val devForm = activeDevice?.form ?: AudioRouting.Form.UNKNOWN
                                val volTier = when {
                                    smoothVol <= 0.01f -> 0
                                    smoothVol < 0.5f -> 1
                                    else -> 2
                                }
                                val iconKey = "${devKind.name}_${devForm.name}_$volTier"
                                val showVolBtRing = devKind == AudioRouting.Kind.BLUETOOTH && effectiveBatteryPct in 0..100
                                Box(
                                    modifier = Modifier
                                        .size(((if (showVolBtRing) 30f else 24f) * iconPresence).dp)
                                        .clip(CircleShape)
                                        .clickable { switchAudioOutput() }
                                        .graphicsLayer {
                                            alpha = iconPresence
                                            val sc = iconPresence * iconPop.value
                                            scaleX = sc
                                            scaleY = sc
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (showVolBtRing) {
                                        val sweep = batteryRingAnim.value.coerceIn(0f, 1f) * 360f
                                        Canvas(modifier = Modifier.size(30.dp)) {
                                            val strokeW = 2.2.dp.toPx()
                                            val inset = strokeW / 2f
                                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                                            val topLeft = Offset(inset, inset)
                                            drawArc(
                                                color = Color.White.copy(alpha = 0.16f),
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                            )
                                            if (sweep > 0.5f) {
                                                drawArc(
                                                    color = Color.White,
                                                    startAngle = -90f,
                                                    sweepAngle = sweep,
                                                    useCenter = false,
                                                    topLeft = topLeft,
                                                    size = arcSize,
                                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                                )
                                            }
                                        }
                                    }
                                    AnimatedContent(
                                        targetState = iconKey,
                                        transitionSpec = {
                                            (scaleIn(spring(0.70f, 380f), initialScale = 0.62f) +
                                                fadeIn(tween(170))) togetherWith
                                                (scaleOut(tween(130), targetScale = 0.62f) +
                                                    fadeOut(tween(110)))
                                        },
                                        label = "volOutputMorphIcon",
                                    ) {
                                        Icon(
                                            imageVector = audioDeviceIcon(devKind, devForm, smoothVol),
                                            contentDescription = "Switch Audio Output",
                                            tint = Color.White,
                                            modifier = Modifier.size(if (showVolBtRing) 15.dp else 19.dp),
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (slimMode) 6.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.24f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(smoothVol.coerceIn(0f, 1f))
                                        .clip(CircleShape)
                                        .background(Color.White),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * Reads the battery level (0..100, or -1 if unsupported/unavailable) of the connected Bluetooth device
 * using Android's standard BluetoothDevice.getBatteryLevel() API.
 */
@Suppress("MissingPermission", "DEPRECATION")
internal fun readConnectedBtBattery(context: Context, deviceName: String): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
    ) {
        return -1
    }
    return runCatching {
        val adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter() ?: return -1
        val bonded = adapter.bondedDevices ?: return -1
        val method = android.bluetooth.BluetoothDevice::class.java.getMethod("getBatteryLevel")
        // Prefer exact name match, otherwise first connected device with a valid battery reading
        val exact = bonded.firstOrNull { it.name.equals(deviceName, ignoreCase = true) }
        if (exact != null) {
            val lvl = (method.invoke(exact) as? Int) ?: -1
            if (lvl in 0..100) return lvl
        }
        for (dev in bonded) {
            val lvl = (method.invoke(dev) as? Int) ?: -1
            if (lvl in 0..100) return lvl
        }
        -1
    }.getOrDefault(-1)
}

/**
 * Modern minimalist 4-bar rounded audio wave animation for the Liquid Glass Listening Room pill.
 */
@Composable
private fun ListeningWaveIndicator(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "listeningWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "listeningWavePhase",
    )
    Canvas(modifier = modifier) {
        val barCount = 4
        val barW = size.width * 0.16f
        val gap = (size.width - barW * barCount) / (barCount - 1)
        val radius = CornerRadius(barW / 2f, barW / 2f)
        val phaseOffsets = floatArrayOf(0f, 1.35f, 2.7f, 4.05f)
        val baseMins = floatArrayOf(0.28f, 0.36f, 0.32f, 0.24f)
        val baseMaxs = floatArrayOf(0.76f, 1.00f, 0.88f, 0.68f)
        for (i in 0 until barCount) {
            val wave = (kotlin.math.sin((phase + phaseOffsets[i]).toDouble()).toFloat() + 1f) * 0.5f
            val frac = baseMins[i] + (baseMaxs[i] - baseMins[i]) * wave
            val h = (size.height * frac).coerceAtLeast(barW)
            val x = i * (barW + gap)
            val y = (size.height - h) * 0.5f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = radius,
            )
        }
    }
}


@Composable
private fun InstagramWhiteGlyph(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.105f
        val corner = size.minDimension * 0.27f
        val inset = strokeW * 0.6f
        val rectSize = androidx.compose.ui.geometry.Size(size.width - inset * 2f, size.height - inset * 2f)
        drawRoundRect(
            color = Color.White,
            topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
            size = rectSize,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeW),
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.23f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeW),
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.068f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.74f, size.height * 0.26f),
        )
        }
    }

@Composable
private fun LowBatteryRedPulseDot() {
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "lowBattDot")
    val pulse by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "lowBattDotAlpha",
    )
    Box(
        modifier = Modifier
            .size(6.5.dp)
            .clip(CircleShape)
            .background(Color(0xFFFF3B30).copy(alpha = pulse)),
    )
}

@Composable
private fun LowBatteryAnimatedRing(percent: Int) {
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "lowBattRing")
    val glow by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "lowBattGlow",
    )
    val sweepAnim = remember(percent) { Animatable(0f) }
    LaunchedEffect(percent) {
        sweepAnim.animateTo(
            targetValue = (percent / 100f).coerceIn(0.05f, 1f),
            animationSpec = tween(durationMillis = 650, easing = AppleInEasing),
        )
    }
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.8.dp.toPx()
            val pad = stroke / 2f + 1f
            val arcSize = androidx.compose.ui.geometry.Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = androidx.compose.ui.geometry.Offset(pad, pad)
            // Subtle breathing outer red halo
            drawArc(
                color = Color(0xFFFF3B30).copy(alpha = 0.24f * glow),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke + 2.dp.toPx()),
            )
            // Track
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
            )
            // Animated red low-battery progress arc
            drawArc(
                color = Color(0xFFFF3B30),
                startAngle = -90f,
                sweepAngle = 360f * sweepAnim.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                ),
            )
        }
        Text(
            text = "$percent",
            color = Color(0xFFFF6961),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}
