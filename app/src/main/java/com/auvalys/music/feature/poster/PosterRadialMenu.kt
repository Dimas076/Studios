package com.auvalys.music.feature.poster

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class RadialSubOption(
    val id: String,
    val label: String,
    val tab: PosterTab? = null,
    val shape: PosterShape? = null,
    val isShuffle: Boolean = false,
)

internal data class RadialCategoryDef(
    val id: String,
    val label: String,
    val badge: String,
    val directTab: PosterTab? = null,
    val subOptions: List<RadialSubOption> = emptyList(),
)

internal val PosterRadialCategories = listOf(
    RadialCategoryDef(
        id = "photo",
        label = "Photo",
        badge = "IMG",
        directTab = PosterTab.PHOTO,
        subOptions = listOf(
            RadialSubOption("photo_edit", "Photo Panel", tab = PosterTab.PHOTO),
            RadialSubOption("ratio_9_16", "9:16 TikTok", shape = PosterShape.R9x16),
            RadialSubOption("ratio_4_5", "4:5 IG", shape = PosterShape.R4x5),
            RadialSubOption("ratio_1_1", "1:1 Square", shape = PosterShape.R1x1),
            RadialSubOption("ratio_16_9", "16:9 Wide", shape = PosterShape.R16x9),
        ),
    ),
    RadialCategoryDef(
        id = "card",
        label = "Card",
        badge = "CRD",
        directTab = PosterTab.CARD,
        subOptions = listOf(
            RadialSubOption("card_panel", "Card Layout", tab = PosterTab.CARD),
            RadialSubOption("songs_panel", "Song List", tab = PosterTab.SONGS),
            RadialSubOption("shuffle_now", "Shuffle", isShuffle = true),
        ),
    ),
    RadialCategoryDef(
        id = "style",
        label = "Style",
        badge = "STY",
        directTab = PosterTab.STYLE,
        subOptions = listOf(
            RadialSubOption("style_panel", "Style Theme", tab = PosterTab.STYLE),
            RadialSubOption("bg_panel", "Backdrop", tab = PosterTab.BACKGROUND),
            RadialSubOption("fx_panel", "Effects", tab = PosterTab.EFFECTS),
        ),
    ),
    RadialCategoryDef(
        id = "backdrop",
        label = "Backdrop",
        badge = "BG",
        directTab = PosterTab.BACKGROUND,
    ),
    RadialCategoryDef(
        id = "effects",
        label = "Effects",
        badge = "FX",
        directTab = PosterTab.EFFECTS,
    ),
    RadialCategoryDef(
        id = "more",
        label = "More",
        badge = "EXT",
        subOptions = listOf(
            RadialSubOption("text_panel", "Text", tab = PosterTab.TEXT),
            RadialSubOption("stickers_panel", "Stickers", tab = PosterTab.STICKERS),
            RadialSubOption("songs_panel", "Songs", tab = PosterTab.SONGS),
            RadialSubOption("export_panel", "Export", tab = PosterTab.EXPORT),
            RadialSubOption("shuffle_now", "Shuffle", isShuffle = true),
        ),
    ),
)

/**
 * Immersive HUD (ComboRadialScreen) inspired Minecraft + macOS Monochrome Radial Menu:
 * - Hold anywhere on screen for 3 seconds in Fullscreen mode (with circular hold progress ring + haptic ticks)
 *   to bloom the Radial Menu in the center of the screen.
 * - Authentic ComboRadialScreen open/close animation (morphScale + subtle spinOffset on in/out).
 * - Tap-to-navigate sectors with Sub-Radial morphing pills (`subMorph`) & active dot indicators.
 */
@Composable
internal fun PosterImmersiveRadialOverlay(
    activeTab: PosterTab,
    activeShape: PosterShape,
    radialVisible: Boolean,
    onSetRadialVisible: (Boolean) -> Unit,
    onOpenTab: (PosterTab) -> Unit,
    onSelectShape: (PosterShape) -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // 3-second hold detector anywhere on screen while radial is closed
    var holdingPos by remember { mutableStateOf<Offset?>(null) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    // ComboRadialScreen morph animations (in/out scale + spin + sub-radial morph)
    val morphScale = remember { Animatable(0f) }
    val spinOffset = remember { Animatable(-28f) }
    val subMorph = remember { Animatable(0f) }

    var activeCategoryIdx by remember { mutableIntStateOf(-1) }
    var renderedVisible by remember { mutableStateOf(false) }

    fun closeRadialAnimated() {
        scope.launch {
            if (activeCategoryIdx >= 0) {
                subMorph.animateTo(0f, tween(130, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
                activeCategoryIdx = -1
            }
            launch { spinOffset.animateTo(22f, tween(210, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))) }
            morphScale.animateTo(0f, tween(210, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
            renderedVisible = false
            onSetRadialVisible(false)
        }
    }

    LaunchedEffect(radialVisible) {
        if (radialVisible) {
            renderedVisible = true
            activeCategoryIdx = -1
            subMorph.snapTo(0f)
            morphScale.snapTo(0f)
            spinOffset.snapTo(-28f)
            launch {
                spinOffset.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 340f))
            }
            morphScale.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 340f))
        } else if (renderedVisible) {
            closeRadialAnimated()
        }
    }

    LaunchedEffect(activeCategoryIdx) {
        if (activeCategoryIdx >= 0) {
            subMorph.snapTo(0f)
            subMorph.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 380f))
        } else {
            subMorph.animateTo(0f, tween(140))
        }
    }

    val moveSlopPx = with(density) { 26.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Passive 3-second hold observer anywhere on the fullscreen canvas (does NOT steal normal poster drag/pinch!)
            .pointerInput(renderedVisible) {
                if (renderedVisible) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val start = down.position
                    var cancelled = false
                    var lastTick = 0
                    val holdJob = scope.launch {
                        // Brief 280ms grace period before showing ring so quick taps/drags stay completely clean
                        delay(280L)
                        if (cancelled) return@launch
                        holdingPos = start
                        val totalMs = 2720L // 280 + 2720 = 3000ms exact 3-second hold
                        val t0 = android.os.SystemClock.uptimeMillis()
                        while (!cancelled) {
                            val elapsed = android.os.SystemClock.uptimeMillis() - t0
                            val p = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                            holdProgress = p
                            val stage = (p * 3f).toInt()
                            if (stage > lastTick && stage in 1..2) {
                                lastTick = stage
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (p >= 1f) {
                                holdingPos = null
                                holdProgress = 0f
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetRadialVisible(true)
                                break
                            }
                            delay(16L)
                        }
                    }
                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (ev.changes.size > 1) {
                                cancelled = true
                                break
                            }
                            val ch = ev.changes.firstOrNull() ?: break
                            val dist = hypot(ch.position.x - start.x, ch.position.y - start.y)
                            if (!ch.pressed || dist > moveSlopPx) {
                                cancelled = true
                                break
                            }
                        }
                    } finally {
                        cancelled = true
                        holdJob.cancel()
                        holdingPos = null
                        holdProgress = 0f
                    }
                }
            },
    ) {
        // Minimalist macOS circular 3-second hold indicator around finger
        holdingPos?.let { pos ->
            val p = holdProgress
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = 34.dp.toPx()
                drawCircle(
                    color = Color(0xCC0D0E12),
                    radius = r,
                    center = pos,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = r,
                    center = pos,
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * p,
                    useCenter = false,
                    topLeft = Offset(pos.x - r, pos.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Centered Immersive HUD Minecraft + macOS Radial Menu (tap-to-navigate + sub-radial + indicators)
        if (renderedVisible && morphScale.value > 0.005f) {
            val p = morphScale.value.coerceIn(0f, 1f)
            val spin = spinOffset.value
            val subP = subMorph.value.coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f * p))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { closeRadialAnimated() },
                contentAlignment = Alignment.Center,
            ) {
                val wheelSize = 292.dp
                Box(
                    modifier = Modifier
                        .size(wheelSize)
                        .graphicsLayer {
                            val sc = 0.62f + 0.38f * p
                            scaleX = sc
                            scaleY = sc
                            rotationZ = spin
                            alpha = p
                        }
                        .pointerInput(activeCategoryIdx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull() ?: break
                                    ch.consume()
                                    if (!ch.pressed) {
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val dx = ch.position.x - cx
                                        val dy = ch.position.y - cy
                                        val dist = hypot(dx, dy)
                                        val innerR = size.width * 0.21f
                                        val outerR = size.width * 0.50f
                                        if (dist < innerR) {
                                            // Center hub tap: back from sub-radial OR close radial
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (activeCategoryIdx >= 0) {
                                                activeCategoryIdx = -1
                                            } else {
                                                closeRadialAnimated()
                                            }
                                        } else if (dist <= outerR) {
                                            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                            if (deg < 0f) deg += 360f
                                            val count = PosterRadialCategories.size
                                            val step = 360f / count
                                            val idx = (((deg + step / 2f) % 360f) / step).toInt().coerceIn(0, count - 1)
                                            val cat = PosterRadialCategories[idx]
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (cat.subOptions.isNotEmpty()) {
                                                activeCategoryIdx = if (activeCategoryIdx == idx) -1 else idx
                                            } else if (cat.directTab != null) {
                                                onOpenTab(cat.directTab)
                                                closeRadialAnimated()
                                            }
                                        }
                                        break
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Minecraft + macOS Obsidian Glass Radial Wheel with Sector Indicators
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val count = PosterRadialCategories.size
                        val sweep = 360f / count
                        val outerR = size.minDimension * 0.48f
                        val innerR = size.minDimension * 0.21f
                        val midR = (outerR + innerR) / 2f
                        val ringStroke = outerR - innerR

                        // Obsidian dark macOS frosted disc + crisp outer bevel
                        drawCircle(color = Color(0xF0101115), radius = outerR)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f),
                            radius = outerR,
                            style = Stroke(width = 1.4.dp.toPx()),
                        )

                        PosterRadialCategories.forEachIndexed { idx, cat ->
                            val startAngle = -90f + idx * sweep - sweep / 2f
                            val isSelectedCat = idx == activeCategoryIdx
                            val isActiveTab = cat.directTab == activeTab || cat.subOptions.any { it.tab == activeTab }

                            if (isSelectedCat || isActiveTab) {
                                drawArc(
                                    color = if (isSelectedCat) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f),
                                    startAngle = startAngle + 2f,
                                    sweepAngle = sweep - 4f,
                                    useCenter = false,
                                    topLeft = Offset(center.x - midR, center.y - midR),
                                    size = Size(midR * 2f, midR * 2f),
                                    style = Stroke(width = ringStroke - 4.dp.toPx(), cap = StrokeCap.Butt),
                                )
                                // Crisp outer glowing indicator arc (Immersive HUD signature!)
                                drawArc(
                                    color = if (isSelectedCat) Color.White else Color.White.copy(alpha = 0.65f),
                                    startAngle = startAngle + 4f,
                                    sweepAngle = sweep - 8f,
                                    useCenter = false,
                                    topLeft = Offset(center.x - outerR + 2.dp.toPx(), center.y - outerR + 2.dp.toPx()),
                                    size = Size((outerR - 2.dp.toPx()) * 2f, (outerR - 2.dp.toPx()) * 2f),
                                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }

                            // Crisp Minecraft-geometric sector divider lines
                            val divRad = Math.toRadians(startAngle.toDouble())
                            drawLine(
                                color = Color.White.copy(alpha = 0.12f),
                                start = Offset(center.x + innerR * cos(divRad).toFloat(), center.y + innerR * sin(divRad).toFloat()),
                                end = Offset(center.x + outerR * cos(divRad).toFloat(), center.y + outerR * sin(divRad).toFloat()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // Center macOS Hub
                        drawCircle(color = Color(0xF8090A0D), radius = innerR)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.24f),
                            radius = innerR,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }

                    // Sector Labels + Sub-Radial Dot Indicators
                    val labelRadius = 99.dp
                    PosterRadialCategories.forEachIndexed { idx, cat ->
                        val ang = Math.toRadians(-90.0 + idx * (360.0 / PosterRadialCategories.size))
                        val ox = (labelRadius.value * cos(ang)).dp
                        val oy = (labelRadius.value * sin(ang)).dp
                        val isSelectedCat = idx == activeCategoryIdx
                        val isActiveTab = cat.directTab == activeTab || cat.subOptions.any { it.tab == activeTab }
                        Column(
                            modifier = Modifier.graphicsLayer {
                                translationX = ox.toPx()
                                translationY = oy.toPx()
                                val sc = if (isSelectedCat) 1.12f else 1f
                                scaleX = sc
                                scaleY = sc
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = cat.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelectedCat || isActiveTab) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelectedCat || isActiveTab) Color.White else Color.White.copy(alpha = 0.70f),
                            )
                            // Indicator dot: white solid if active tab, crisp small ring/dot if has sub-radial
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isActiveTab) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White))
                                }
                                if (cat.subOptions.isNotEmpty()) {
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White.copy(alpha = if (isSelectedCat) 0.95f else 0.42f)))
                                }
                            }
                        }
                    }

                    // Center Hub Label (shows current tab or Back indicator)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val activeCat = PosterRadialCategories.getOrNull(activeCategoryIdx)
                        Text(
                            text = activeCat?.label ?: "POSTER",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = if (activeCat != null) "Tap Back" else "Tap Close",
                            fontSize = 9.5.sp,
                            color = Color.White.copy(alpha = 0.54f),
                        )
                    }
                }

                // Sub-Radial Floating macOS Pill Stack (Immersive HUD `subMorph` style!) right below the radial wheel
                val activeCat = PosterRadialCategories.getOrNull(activeCategoryIdx)
                if (activeCat != null && activeCat.subOptions.isNotEmpty() && subP > 0.01f) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 52.dp, start = 20.dp, end = 20.dp)
                            .graphicsLayer {
                                translationY = (1f - subP) * 28.dp.toPx()
                                val sc = 0.86f + 0.14f * subP
                                scaleX = sc
                                scaleY = sc
                                alpha = subP
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xF2111216))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${activeCat.label.uppercase()}  ·  SUB-RADIAL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.56f),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            activeCat.subOptions.take(3).forEach { opt ->
                                SubRadialPill(
                                    opt = opt,
                                    selected = (opt.tab != null && opt.tab == activeTab) || (opt.shape != null && opt.shape == activeShape),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        when {
                                            opt.isShuffle -> onShuffle()
                                            opt.shape != null -> onSelectShape(opt.shape)
                                            opt.tab != null -> onOpenTab(opt.tab)
                                        }
                                        closeRadialAnimated()
                                    },
                                )
                            }
                        }
                        if (activeCat.subOptions.size > 3) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                activeCat.subOptions.drop(3).forEach { opt ->
                                    SubRadialPill(
                                        opt = opt,
                                        selected = (opt.tab != null && opt.tab == activeTab) || (opt.shape != null && opt.shape == activeShape),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            when {
                                                opt.isShuffle -> onShuffle()
                                                opt.shape != null -> onSelectShape(opt.shape)
                                                opt.tab != null -> onOpenTab(opt.tab)
                                            }
                                            closeRadialAnimated()
                                        },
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

@Composable
private fun SubRadialPill(
    opt: RadialSubOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.11f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFF0A0A0D) else Color.White.copy(alpha = 0.45f)),
        )
        Text(
            text = opt.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFF0A0A0D) else Color.White,
        )
    }
}
