package com.music.bitchord.ui.screens.settings

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.music.bitchord.ui.components.LocalAnimatedVisibilityScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Exact Mochy-Music Settings constants (SettingsGridView.kt, ContainerTransform.kt, AppSwitch.kt)
internal val MochySettingsCardCornerRadius = 20.dp
internal val MochySettingsCardHeight = 108.dp
internal val MochySettingsGridGap = 10.dp
internal val MochyGroupedCardShape = RoundedCornerShape(28.dp)
internal val MochyClusterPillShape = RoundedCornerShape(22.dp)

const val MochyContainerOpenDamping = 0.88f
const val MochyContainerOpenStiffness = 150f
const val MochyContainerCloseMillis = 600
val MochyContainerCloseEasing = CubicBezierEasing(0.26f, 0.04f, 0.0f, 1.0f)

/**
 * Lightweight shared-element source bounds registry ported from Mochy's ContainerTransform.kt.
 * Records the exact tapped Bento card rect so opening/closing any Settings sub-page performs
 * Mochy's smooth card-to-screen container morph with zero full-tree SharedTransitionLayout cost.
 */
object MochySettingsTransition {
    var pendingKey: String? by mutableStateOf(null)
    var lastCardBounds: Rect? = null
    var isFromGridCard: Boolean by mutableStateOf(false)
    var hostOffsetRoot: Offset = Offset.Zero
    private val cardBoundsByKey = HashMap<String, Rect>()

    fun recordHostBounds(bounds: Rect) {
        hostOffsetRoot = bounds.topLeft
    }

    fun recordBounds(key: String, bounds: Rect) {
        if (bounds.width > 1f && bounds.height > 1f) {
            cardBoundsByKey[key] = bounds
        }
    }

    fun localCardBounds(): Rect? {
        val r = lastCardBounds ?: return null
        return r.translate(-hostOffsetRoot)
    }

    fun arm(key: String) {
        pendingKey = key
        lastCardBounds = cardBoundsByKey[key]
        isFromGridCard = lastCardBounds != null
    }

    fun clear() {
        pendingKey = null
        lastCardBounds = null
        isFromGridCard = false
    }
}

/**
 * GPU-only zoom-out & fade applied strictly to non-tapped Settings siblings while a Bento
 * grid card morphs open/closed via sharedBounds, keeping the tapped card unscaled & unclipped.
 */
@Composable
internal fun Modifier.mochySettingsSiblingZoom(
    keepUnscaled: Boolean = false,
): Modifier {
    val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this
    val shouldZoom = !keepUnscaled && MochySettingsTransition.isFromGridCard
    val progress = visibilityScope.transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                tween(durationMillis = MochyContainerCloseMillis, easing = MochyContainerCloseEasing)
            } else {
                spring(dampingRatio = MochyContainerOpenDamping, stiffness = MochyContainerOpenStiffness)
            }
        },
        label = "mochySiblingZoom",
    ) { state ->
        if (shouldZoom && state != EnterExitState.Visible) 1f else 0f
    }
    return this.graphicsLayer {
        val p = progress.value.coerceIn(0f, 1f)
        if (p > 0.001f) {
            val s = lerp(1f, 0.87f, p)
            scaleX = s
            scaleY = s
            alpha = lerp(1f, 0.22f, p)
        }
    }
}

@Composable
internal fun isMochySettingsDark(): Boolean {
    val bg = MaterialTheme.colorScheme.background
    return bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f < 0.5f
}

/**
 * Exact Mochy AppSwitch.kt (52×32 dp track, 24 dp thumb, 150 ms draw-only lerp, zero recomposition).
 */
@Composable
fun MochyAppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val isDark = isMochySettingsDark()
    val haptics = LocalHapticFeedback.current
    val alpha = if (enabled) 1f else 0.38f
    val grey = if (isDark) Color(0xFF8E8E93) else Color(0xFFAEAEB2)
    val progress = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(150),
        label = "mochyAppSwitch",
    )

    val trackOff = grey.copy(alpha = if (isDark) 0f else 0.18f)
    val trackOn = if (isDark) grey.copy(alpha = alpha) else Color(0xFF1C1C1E).copy(alpha = alpha)
    val borderOff = grey.copy(alpha = 0.45f * alpha)
    val borderOn = if (!enabled) grey.copy(alpha = 0f) else if (isDark) grey.copy(alpha = 0.45f * alpha) else Color(0xFF1C1C1E).copy(alpha = 0.45f * alpha)
    val thumbOff = if (isDark) grey.copy(alpha = alpha) else Color.White.copy(alpha = alpha)
    val thumbOn = Color.White.copy(alpha = alpha)

    Box(
        modifier = modifier
            .size(52.dp, 32.dp)
            .drawBehind {
                val t = progress.value.coerceIn(0f, 1f)
                val trackRadius = size.height / 2f
                val corner = CornerRadius(trackRadius, trackRadius)
                val trackColor = lerpColor(trackOff, trackOn, t)
                if (trackColor.alpha > 0.002f) {
                    drawRoundRect(color = trackColor, cornerRadius = corner)
                }
                val borderColor = lerpColor(borderOff, borderOn, t)
                if (borderColor.alpha > 0.002f) {
                    val strokePx = 1.dp.toPx()
                    val half = strokePx / 2f
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(half, half),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius((trackRadius - half).coerceAtLeast(0f)),
                        style = Stroke(strokePx),
                    )
                }
                val thumbPx = 24.dp.toPx()
                val insetPx = (size.height - thumbPx) / 2f
                val thumbLeft = lerp(insetPx, size.width - thumbPx - insetPx, t)
                drawCircle(
                    color = lerpColor(thumbOff, thumbOn, t),
                    radius = thumbPx / 2f,
                    center = Offset(thumbLeft + thumbPx / 2f, size.height / 2f),
                )
            }
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(
                        value = checked,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = { next ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(next)
                        },
                    )
                } else {
                    Modifier
                },
            ),
    )
}

@Composable
internal fun MochyGridSectionHeader(
    text: String,
    topPadding: Dp = 22.dp,
) {
    val isDark = isMochySettingsDark()
    Text(
        text = text,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = if (isDark) Color(0xFFAEAEB2) else Color(0xFF6E6E73),
        modifier = Modifier
            .mochySettingsSiblingZoom()
            .padding(top = topPadding, bottom = 10.dp),
    )
}

/**
 * Exact Mochy SettingsGridCard (108.dp height, 20.dp radius, #171718 / #F2F2F7,
 * 19.dp icon + 7.dp spacer + 14.5.sp Medium title bottom-start, plus bounds tracking).
 */
@Composable
internal fun MochySettingsCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    transformKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable BoxScope.() -> Unit = {},
) {
    val isDark = isMochySettingsDark()
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale = animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "mochyCardPress",
    )
    val bgColor = when {
        isDark && selected -> Color(0xFF2B2B2F)
        isDark -> Color(0xFF171718)
        selected -> Color(0xFFE5E5EA)
        else -> Color(0xFFF2F2F7)
    }
    val fgColor = MaterialTheme.colorScheme.onSurface
    val isMorphing = com.music.bitchord.ui.components.LocalSharedTransitionScope.current?.isTransitionActive == true
    val isTappedCard = transformKey != null && transformKey == MochySettingsTransition.pendingKey
    val shape = remember { RoundedCornerShape(MochySettingsCardCornerRadius) }

    Box(
        modifier = modifier
            .height(MochySettingsCardHeight)
            .mochySettingsSiblingZoom(keepUnscaled = isTappedCard)
            .mochyCardTransformSource(
                key = transformKey,
                cornerRadius = MochySettingsCardCornerRadius,
            )
            .graphicsLayer {
                val s = if (isMorphing || isTappedCard) 1f else pressScale.value
                scaleX = s
                scaleY = s
            }
            .onGloballyPositioned { coords ->
                if (transformKey != null && coords.isAttached) {
                    MochySettingsTransition.recordBounds(transformKey, coords.boundsInRoot())
                }
            }
            .clip(shape)
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier.border(1.dp, fgColor.copy(alpha = 0.14f), shape)
                } else {
                    Modifier.border(0.6.dp, fgColor.copy(alpha = if (isDark) 0.05f else 0.07f), shape)
                },
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (transformKey != null) MochySettingsTransition.arm(transformKey) else MochySettingsTransition.clear()
                onClick()
            },
    ) {
        artwork()
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 15.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 14.5.sp,
                lineHeight = 18.sp,
                color = fgColor.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Dynamic aesthetic Bento card for Appearance sub-sections (variable height, optional top-end status pill,
 * optional short subtitle, press-scale spring, Light/Dark adaptive surface, cached vector artwork).
 */
@Composable
internal fun MochyAppearanceBentoCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 112.dp,
    badge: String? = null,
    subtitle: String? = null,
    artwork: @Composable BoxScope.() -> Unit = {},
) {
    val isDark = isMochySettingsDark()
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale = animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "mochyAppBentoPress",
    )
    val bgColor = when {
        isDark && selected -> Color(0xFF28282E)
        isDark -> Color(0xFF171718)
        selected -> Color(0xFFE3E3E9)
        else -> Color(0xFFF2F2F7)
    }
    val fgColor = MaterialTheme.colorScheme.onSurface
    val shape = remember { RoundedCornerShape(22.dp) }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                val s = pressScale.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (selected) 1.15.dp else 0.6.dp,
                color = fgColor.copy(alpha = if (selected) 0.22f else if (isDark) 0.06f else 0.08f),
                shape = shape,
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        artwork()
        if (!badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) fgColor else fgColor.copy(alpha = if (isDark) 0.14f else 0.09f),
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) bgColor else fgColor.copy(alpha = 0.86f),
                    maxLines = 1,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 15.dp, end = 15.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                lineHeight = 17.5.sp,
                color = fgColor.copy(alpha = 0.96f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 13.5.sp,
                    color = fgColor.copy(alpha = 0.56f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Exact Mochy SettingsViewSwitcher pill (116×42 dp, Grid ↔ List sliding thumb).
 */
@Composable
internal fun MochySettingsViewToggle(
    label: String,
    gridDesc: String,
    listDesc: String,
    isGridView: Boolean,
    onSelectGrid: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isMochySettingsDark()
    val haptics = LocalHapticFeedback.current
    val pillWidth = 116.dp
    val pillHeight = 42.dp
    val innerPad = 4.dp
    val segmentWidth = (pillWidth - innerPad * 2) / 2
    val pillShape = remember { RoundedCornerShape(21.dp) }
    val thumbShape = remember { RoundedCornerShape(17.dp) }
    val fg = MaterialTheme.colorScheme.onSurface

    val slideFraction = animateFloatAsState(
        targetValue = if (isGridView) 0f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mochyViewPill",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        MochyGridSectionHeader(text = label, topPadding = 24.dp)
        Box(
            modifier = Modifier
                .size(width = pillWidth, height = pillHeight)
                .clip(pillShape)
                .background(if (isDark) Color(0xFF232325) else Color(0xFFE5E5EA)),
        ) {
            Box(
                modifier = Modifier
                    .padding(innerPad)
                    .size(width = segmentWidth, height = pillHeight - innerPad * 2)
                    .graphicsLayer { translationX = slideFraction.value * size.width }
                    .clip(thumbShape)
                    .background(if (isDark) Color(0xFF3E3E42) else Color.White),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .height(16.dp)
                    .background(fg.copy(alpha = 0.22f)),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = gridDesc
                            selected = isGridView
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (!isGridView) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectGrid(true)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = fg.copy(alpha = if (isGridView) 0.95f else 0.52f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = listDesc
                            selected = !isGridView
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (isGridView) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectGrid(false)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = null,
                        tint = fg.copy(alpha = if (!isGridView) 0.95f else 0.52f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

// --- Exact Mochy decorative vector artworks (cached zero per-frame allocations) ---

@Composable
internal fun MochyAudioLabArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val barColor = if (isDark) Color(0xFF42623B) else Color(0xFF6DA162).copy(alpha = 0.36f)
            val barW = 16.dp.toPx()
            val corner = CornerRadius(barW / 2f, barW / 2f)
            val gap = 22.dp.toPx()
            val baseX = size.width * 0.72f
            val pivot = Offset(size.width * 0.78f, size.height * 0.28f)
            onDrawBehind {
                rotate(degrees = 20f, pivot = pivot) {
                    drawRoundRect(barColor, Offset(baseX - gap, -22.dp.toPx()), Size(barW, 72.dp.toPx()), corner)
                    drawRoundRect(barColor, Offset(baseX, -24.dp.toPx()), Size(barW, 102.dp.toPx()), corner)
                    drawRoundRect(barColor, Offset(baseX + gap, -18.dp.toPx()), Size(barW, 74.dp.toPx()), corner)
                }
            }
        },
    )
}

@Composable
internal fun MochyAudioQualityArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val accent = if (isDark) Color(0xFF334957) else Color(0xFF4E7894).copy(alpha = 0.34f)
            val muted = if (isDark) Color(0xFF263540) else Color(0xFF4E7894).copy(alpha = 0.20f)
            val barW = 7.dp.toPx()
            val gap = 12.dp.toPx()
            val corner = CornerRadius(barW / 2f, barW / 2f)
            val heights = floatArrayOf(0.26f, 0.48f, 0.72f, 0.42f, 0.86f, 0.62f, 0.34f, 0.56f, 0.30f)
            val startX = size.width - (heights.size * gap) - 18.dp.toPx()
            val midY = size.height * 0.5f
            onDrawBehind {
                heights.forEachIndexed { index, frac ->
                    val h = size.height * frac
                    drawRoundRect(
                        color = if (index % 2 == 0) accent else muted,
                        topLeft = Offset(startX + index * gap, midY - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = corner,
                    )
                }
            }
        },
    )
}

@Composable
internal fun MochyPlaybackArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val color = if (isDark) Color(0xFF342E42) else Color(0xFF6B5C92).copy(alpha = 0.28f)
            val w = size.width
            val h = size.height
            val path = roundedTrianglePath(
                Offset(w * 0.62f, h * 0.30f),
                Offset(w * 1.10f, h * 0.34f),
                Offset(w * 0.80f, h * 1.12f),
                radius = 14.dp.toPx(),
            )
            onDrawBehind { drawPath(path, color = color) }
        },
    )
}

@Composable
internal fun MochyAppearanceArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val discColor = if (isDark) Color(0xFF23252C) else Color(0xFFD5D7E0).copy(alpha = 0.65f)
            val topWash = if (isDark) Color(0xFF243B27) else Color(0xFF5FA068).copy(alpha = 0.24f)
            val redDot = if (isDark) Color(0xFF7B4145) else Color(0xFFD16970).copy(alpha = 0.65f)
            val greenDot = if (isDark) Color(0xFF396C3B) else Color(0xFF5EA861).copy(alpha = 0.65f)
            val blueDot = if (isDark) Color(0xFF34357A) else Color(0xFF5B5DC4).copy(alpha = 0.65f)
            val w = size.width
            val h = size.height
            val dotR = 11.5.dp.toPx()
            onDrawBehind {
                drawCircle(discColor, h * 0.86f, Offset(w * 0.84f, h * 0.34f))
                drawCircle(topWash, h * 0.42f, Offset(w * 0.90f, h * 0.06f))
                drawCircle(redDot, dotR, Offset(w * 0.72f, h * 0.35f))
                drawCircle(greenDot, dotR, Offset(w * 0.80f, h * 0.62f))
                drawCircle(blueDot, dotR, Offset(w * 0.91f, h * 0.65f))
            }
        },
    )
}

@Composable
internal fun MochyNowPlayingArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val color = if (isDark) Color(0xFF1A5056) else Color(0xFF2B8D99).copy(alpha = 0.28f)
            val boxSize = 84.dp.toPx()
            val radius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
            val topLeft = Offset(size.width * 0.62f, -20.dp.toPx())
            val pivot = Offset(topLeft.x + boxSize / 2f, topLeft.y + boxSize / 2f)
            onDrawBehind {
                rotate(12f, pivot) {
                    drawRoundRect(color, topLeft, Size(boxSize, boxSize), radius)
                }
            }
        },
    )
}

@Composable
internal fun MochyPerformanceArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val color = if (isDark) Color(0xFF1F5424) else Color(0xFF3E9448).copy(alpha = 0.30f)
            val stroke = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.78f, -10.dp.toPx())
                lineTo(w * 0.70f, h * 0.32f)
                lineTo(w * 1.06f, h * 0.44f)
                moveTo(w * 0.72f, h * 0.30f)
                lineTo(w * 1.08f, -6.dp.toPx())
            }
            onDrawBehind { drawPath(path, color = color, style = stroke) }
        },
    )
}

@Composable
internal fun MochyBehaviourArtwork() {
    val isDark = isMochySettingsDark()
    val cardCutout = if (isDark) Color(0xFF171718) else Color(0xFFF2F2F7)
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val color = if (isDark) Color(0xFF33394E) else Color(0xFF5D6A8F).copy(alpha = 0.28f)
            val center = Offset(size.width * 0.88f, size.height * 0.16f)
            val outerR = 46.dp.toPx()
            val innerR = 35.dp.toPx()
            val holeR = 16.dp.toPx()
            val teeth = 8
            val gearPath = Path().apply {
                val step = (2.0 * PI / teeth).toFloat()
                for (i in 0 until teeth) {
                    val a0 = i * step
                    val a1 = a0 + step * 0.18f
                    val a2 = a0 + step * 0.48f
                    val a3 = a0 + step * 0.66f
                    val p0 = Offset(center.x + innerR * cos(a0), center.y + innerR * sin(a0))
                    val p1 = Offset(center.x + outerR * cos(a1), center.y + outerR * sin(a1))
                    val p2 = Offset(center.x + outerR * cos(a2), center.y + outerR * sin(a2))
                    val p3 = Offset(center.x + innerR * cos(a3), center.y + innerR * sin(a3))
                    if (i == 0) moveTo(p0.x, p0.y) else lineTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                }
                close()
            }
            onDrawBehind {
                drawPath(gearPath, color = color)
                drawCircle(color = cardCutout, radius = holeR, center = center)
            }
        },
    )
}

@Composable
internal fun MochyShieldArtwork() {
    val isDark = isMochySettingsDark()
    val cardCutout = if (isDark) Color(0xFF171718) else Color(0xFFF2F2F7)
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val shieldColor = if (isDark) Color(0xFF5A3F21) else Color(0xFFB57C3A).copy(alpha = 0.30f)
            val cx = size.width * 0.84f
            val cy = size.height * 0.72f
            val sw = 44.dp.toPx()
            val sh = 50.dp.toPx()
            val shieldPath = Path().apply {
                moveTo(cx, cy - sh)
                cubicTo(cx + sw * 0.55f, cy - sh * 0.85f, cx + sw, cy - sh * 0.68f, cx + sw, cy - sh * 0.52f)
                lineTo(cx + sw, cy + sh * 0.10f)
                cubicTo(cx + sw, cy + sh * 0.62f, cx + sw * 0.45f, cy + sh * 0.90f, cx, cy + sh * 1.06f)
                cubicTo(cx - sw * 0.45f, cy + sh * 0.90f, cx - sw, cy + sh * 0.62f, cx - sw, cy + sh * 0.10f)
                lineTo(cx - sw, cy - sh * 0.52f)
                cubicTo(cx - sw, cy - sh * 0.68f, cx - sw * 0.55f, cy - sh * 0.85f, cx, cy - sh)
                close()
            }
            val lockW = 28.dp.toPx()
            val lockH = 22.dp.toPx()
            val lockTL = Offset(cx - lockW / 2f, cy - 3.dp.toPx())
            onDrawBehind {
                rotate(-12f, Offset(cx, cy)) {
                    drawPath(shieldPath, color = shieldColor)
                    drawRoundRect(cardCutout, lockTL, Size(lockW, lockH), CornerRadius(5.dp.toPx()))
                    drawCircle(shieldColor, 2.8.dp.toPx(), Offset(cx, lockTL.y + lockH * 0.48f))
                }
            }
        },
    )
}

@Composable
internal fun MochyIntegrationsArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val color = if (isDark) Color(0xFF414E34) else Color(0xFF729152).copy(alpha = 0.34f)
            val stroke = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val cx = size.width * 0.78f
            val cy = size.height * 0.25f
            val ringR = 20.dp.toPx()
            val stemPath = Path().apply {
                moveTo(cx, cy - ringR)
                lineTo(cx + 3.dp.toPx(), -14.dp.toPx())
                moveTo(cx - 14.dp.toPx(), -6.dp.toPx())
                lineTo(cx - 14.dp.toPx(), 12.dp.toPx())
                moveTo(cx + ringR, cy - 3.dp.toPx())
                lineTo(size.width + 12.dp.toPx(), cy - 10.dp.toPx())
            }
            onDrawBehind {
                drawCircle(color, ringR, Offset(cx, cy), style = stroke)
                drawCircle(color, 7.dp.toPx(), Offset(cx, cy))
                drawPath(stemPath, color, style = stroke)
            }
        },
    )
}

@Composable
internal fun MochyCubeArtwork() {
    val isDark = isMochySettingsDark()
    val cardCutout = if (isDark) Color(0xFF171718) else Color(0xFFF2F2F7)
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val color = if (isDark) Color(0xFF474952) else Color(0xFF6B7080).copy(alpha = 0.30f)
            val cx = size.width * 0.74f
            val cy = size.height * 0.26f
            val r = 21.dp.toPx()
            val dx = r * 0.88f
            val dy = r * 0.50f
            val cube = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + dx, cy - dy)
                lineTo(cx + dx, cy + dy)
                lineTo(cx, cy + r)
                lineTo(cx - dx, cy + dy)
                lineTo(cx - dx, cy - dy)
                close()
            }
            val seam = 2.6.dp.toPx()
            onDrawBehind {
                drawPath(cube, color)
                drawLine(cardCutout, Offset(cx - dx, cy - dy), Offset(cx, cy), strokeWidth = seam)
                drawLine(cardCutout, Offset(cx + dx, cy - dy), Offset(cx, cy), strokeWidth = seam)
                drawLine(cardCutout, Offset(cx, cy), Offset(cx, cy + r), strokeWidth = seam)
            }
        },
    )
}

@Composable
internal fun MochyDevicesArtwork() {
    val isDark = isMochySettingsDark()
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val frameFill = if (isDark) Color(0xFF1E1E21) else Color(0xFFD9DCE2).copy(alpha = 0.65f)
            val frameBorder = if (isDark) Color(0xFF39393E) else Color(0xFF9EA4B0).copy(alpha = 0.55f)
            val frontFill = if (isDark) Color(0xFF3D3D42) else Color(0xFF8C92A0).copy(alpha = 0.42f)
            val w = size.width
            val h = size.height
            val radius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            val backTL = Offset(w * 0.54f, -14.dp.toPx())
            val backSz = Size(w * 0.28f, h * 0.66f)
            onDrawBehind {
                drawRoundRect(frameFill, backTL, backSz, radius)
                drawRoundRect(frameBorder, backTL, backSz, radius, style = Stroke(1.6.dp.toPx()))
                drawRoundRect(frontFill, Offset(w * 0.85f, h * 0.34f), Size(w * 0.22f, h * 0.82f), radius)
            }
        },
    )
}

@Composable
internal fun MochyStorageArtwork() {
    val isDark = isMochySettingsDark()
    val cardCutout = if (isDark) Color(0xFF171718) else Color(0xFFF2F2F7)
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val slabColor = if (isDark) Color(0xFF617188) else Color(0xFF5D7FA8).copy(alpha = 0.34f)
            val topColor = if (isDark) Color(0xFF56657A) else Color(0xFF5D7FA8).copy(alpha = 0.24f)
            val w = size.width
            val h = size.height
            val slabW = 104.dp.toPx()
            val slabH = 18.dp.toPx()
            val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            val startX = w - 76.dp.toPx()
            val pivot = Offset(w * 0.86f, h * 0.50f)
            onDrawBehind {
                rotate(12f, pivot) {
                    drawRoundRect(topColor, Offset(startX + 4.dp.toPx(), -10.dp.toPx()), Size(slabW, 24.dp.toPx()), corner)
                    for (i in 0..2) {
                        val y = 20.dp.toPx() + i * 24.dp.toPx()
                        drawRoundRect(slabColor, Offset(startX, y), Size(slabW, slabH), corner)
                        drawCircle(cardCutout, 2.4.dp.toPx(), Offset(startX + 64.dp.toPx(), y + slabH / 2f))
                    }
                }
            }
        },
    )
}

private fun roundedTrianglePath(a: Offset, b: Offset, c: Offset, radius: Float): Path {
    val pts = listOf(a, b, c)
    return Path().apply {
        for (i in 0..2) {
            val prev = pts[(i + 2) % 3]
            val curr = pts[i]
            val next = pts[(i + 1) % 3]
            val toPrev = (prev - curr).normalized()
            val toNext = (next - curr).normalized()
            val start = curr + toPrev * radius
            val end = curr + toNext * radius
            if (i == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
            quadraticTo(curr.x, curr.y, end.x, end.y)
        }
        close()
    }
}

private fun Offset.normalized(): Offset {
    val len = hypot(x.toDouble(), y.toDouble()).toFloat()
    return if (len > 0.001f) Offset(x / len, y / len) else Offset.Zero
}
