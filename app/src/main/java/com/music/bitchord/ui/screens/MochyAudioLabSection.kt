@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.music.bitchord.ui.screens

import android.content.Context
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.playback.mochy.AudioFxService
import com.music.bitchord.playback.mochy.EightDParams
import com.music.bitchord.playback.mochy.LoudnessParams
import com.music.bitchord.playback.mochy.MochyEqPresets
import com.music.bitchord.playback.mochy.MochyEqState
import com.music.bitchord.playback.mochy.MochyResponseCurve
import com.music.bitchord.playback.mochy.ReverbParams
import com.music.bitchord.playback.mochy.SpatialMode
import com.music.bitchord.playback.mochy.SpatialParams
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.components.LocalAnimatedVisibilityScope
import com.music.bitchord.ui.components.LocalSharedTransitionScope
import com.music.bitchord.ui.components.MacOsVolumeHudOverlay
import com.music.bitchord.ui.components.MaterialContainerBoundsTransform
import com.music.bitchord.ui.components.MaterialEmphasizedEasing
import com.music.bitchord.ui.components.materialSharedBounds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// Authentic Mochy Music Audio Lab Design System
// ─────────────────────────────────────────────────────────────────────────────

private object MochyLabColors {
    val PageBackdrop = Color(0xFF141416)
    val SheetColor = Color.Black
    val HubCard = Color(0xFF1C1C1E)
    val Card = Color(0xFF1C1C1E)
    val Stage = Color(0xFF0E0E10)
    val StageLine = Color(0xFF2E2E32)
    val Row = Color(0xFF26262A)
    val Chip = Color(0xFF232327)
    val Primary = Color.White
    val Secondary = Color(0xFF9A9AA0)
    val Faint = Color(0xFF5C5C63)
    val Sketch = Color(0xFF6A6A70)
    val CardFrame = Color(0xFF1C1C1F)
    val CardEdge = Color(0xFF36363C)
    val CardPanel = Color(0xFF141416)
    val CardBars = Color(0xFF5A5A60)
    val CardInk = Color(0xFF7E7E84)
    val ActiveDot = Color(0xFF8BE07A)
    val Nodes = listOf(
        Color(0xFFF28BA8), Color(0xFFF2A46B), Color(0xFFF2D46B), Color(0xFF8FD98B),
        Color(0xFF6BD9C4), Color(0xFF6BBAF2), Color(0xFF8C9EF2), Color(0xFFB98CF2),
        Color(0xFFE08CF2), Color(0xFFF26B6B),
    )
    fun node(index: Int) = Nodes[index.mod(Nodes.size)]
}

private val SheetCorner = 40.dp
private val SheetShape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner)
private val ContentMaxWidth = 680.dp
private val SideMargin = 22.dp
private val LabCardWidth = 126.dp
private val LabCardHeight = 182.dp
private val LabCardStart = 20.dp
private val LabCardBottom = 16.dp
private val LabArtOverhang = 62.dp

private class MochyLabTitle(
    val first: String,
    val second: String,
    val firstSize: TextUnit = 46.sp,
    val secondSize: TextUnit = 46.sp,
    val firstDim: Boolean = false,
)

private data class ActiveFxItem(val key: String, val label: String)

private fun activeFxList(
    reverb: ReverbParams,
    loudness: LoudnessParams,
    spatial: SpatialParams,
    eightD: EightDParams,
): List<ActiveFxItem> = buildList {
    if (reverb.enabled) add(ActiveFxItem("reverb", "Reverb"))
    if (eightD.enabled) add(ActiveFxItem("eight_d", "8D Audio"))
    if (loudness.enabled) add(ActiveFxItem("loudness", "Loudness"))
    if (spatial.enabled) add(ActiveFxItem("spatial", "Spatial"))
    if (spatial.surround) add(ActiveFxItem("surround", "Atmos"))
    if (spatial.mono) add(ActiveFxItem("mono", "Mono"))
}

private fun fxStatusSummary(effects: List<ActiveFxItem>): String {
    val names = effects.map { it.label.uppercase() }
    return when {
        names.isEmpty() -> "ALL OFF"
        names.size <= 2 -> names.joinToString(", ")
        else -> "${names.take(2).joinToString(", ")} +${names.size - 2} MORE"
    }
}

private fun eqStatusSummary(eq: MochyEqState): String {
    if (!eq.enabled) return "OFF"
    val presetName = MochyEqPresets.All.firstOrNull { it.id == eq.presetId }?.name ?: "Custom"
    return presetName.uppercase()
}

private fun eqBandMean(eq: MochyEqState, fromHz: Double, toHz: Double): Float {
    if (!eq.enabled) return 0f
    val matching = eq.bands.filter { it.enabled && it.frequency >= fromHz && it.frequency < toHz }
    if (matching.isEmpty()) return 0f
    return (matching.sumOf { it.gain } / matching.size).toFloat()
}

private fun pct(v: Float) = "${(v * 100).roundToInt()}%"

private fun formatHz(hz: Double): String =
    if (hz >= 1000.0) "${(hz / 1000.0).roundToInt()}k" else "${hz.roundToInt()}"

@Composable
private fun rememberLabClock(running: Boolean = true): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = -1L
        while (isActive) {
            withFrameNanos { now ->
                if (last >= 0L) {
                    t.floatValue += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                last = now
            }
        }
    }
    return t
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. Settings Embedded Mochy Audio Lab Hub (Replaces Duplicate Built-In Audio Controls)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MochyAudioLabSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AudioFxService.init(context) }

    val eq by AudioFxService.eqFlow.collectAsState()
    val eightD by AudioFxService.eightDFlow.collectAsState()
    val reverb by AudioFxService.reverbFlow.collectAsState()
    val spatial by AudioFxService.spatialFlow.collectAsState()
    val loudness by AudioFxService.loudnessFlow.collectAsState()
    val wifiQuality by AppSettings.audioQualityWifi.collectAsState()
    val crossfade by AppSettings.crossfadeSeconds.collectAsState()
    val smartFade by AppSettings.smartFadeEnabled.collectAsState()
    val bitPerfectMode by AppSettings.bitPerfectMode.collectAsState()
    val preferUsbDac by AppSettings.preferUsbDac.collectAsState()
    val effects = activeFxList(reverb, loudness, spatial, eightD)
    val isId = remember {
        val tag = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().get(0)?.language
            ?: java.util.Locale.getDefault().language
        tag.equals("id", ignoreCase = true) || tag.equals("in", ignoreCase = true)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "AUDIO LAB",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )

        // 1. Equalizer BigHubCard
        MochyBigHubCard(
            title = if (isId) "Ekualiser" else "Equalizer",
            status = eqStatusSummary(eq),
            on = eq.enabled,
            onClick = {
                SpotifyModState.audioLabStartPage.value = 2
                SpotifyModState.showAudioLabModal.value = true
            },
        ) {
            MochyEqualizerSketch(
                enabled = eq.enabled,
                low = eqBandMean(eq, 0.0, 250.0),
                mid = eqBandMean(eq, 250.0, 4000.0),
                high = eqBandMean(eq, 4000.0, 30_000.0),
            )
        }

        // 2. Audio Effect BigHubCard
        MochyBigHubCard(
            title = if (isId) "Efek Audio" else "Audio Effect",
            status = fxStatusSummary(effects),
            on = effects.isNotEmpty(),
            onClick = {
                SpotifyModState.audioLabStartPage.value = 1
                SpotifyModState.showAudioLabModal.value = true
            },
        ) {
            MochyFxSketch(active = effects.isNotEmpty())
        }

        // 3. Audio Quality SmallHubCard
        MochySmallHubCard(
            title = if (isId) "Kualitas Audio" else "Audio Quality",
            status = "WI-FI · ${wifiQuality.name}",
            onClick = {
                SpotifyModState.audioLabStartPage.value = 3
                SpotifyModState.showAudioLabModal.value = true
            },
        ) {
            MochyQualitySketch(active = wifiQuality == AudioQuality.HIGH || wifiQuality == AudioQuality.LOSSLESS)
        }

        // 4. Transition / Crossfade SmallHubCard
        MochySmallHubCard(
            title = if (isId) "Transisi" else "Transition",
            status = when {
                smartFade -> "AUTOMIX SMART MIX"
                crossfade > 0 -> "CROSSFADE · ${crossfade}S"
                else -> if (isId) "MATI" else "OFF"
            },
            onClick = {
                SpotifyModState.audioLabStartPage.value = 4
                SpotifyModState.showAudioLabModal.value = true
            },
        ) {
            MochyTransitionSketch(active = smartFade || crossfade > 0)
        }

        // 5. Audio Pass (Mochy AudioLabScreen direct path card)
        MochySmallHubCard(
            title = if (isId) "Jalur Audio" else "Audio Pass",
            status = when {
                bitPerfectMode != com.music.bitchord.data.settings.BitPerfectMode.OFF -> bitPerfectMode.name.replace('_', ' ')
                preferUsbDac -> if (isId) "PRIORITAS USB DAC" else "USB DAC PRIORITY"
                else -> if (isId) "RUST DSP · AKTIF" else "RUST DSP · ACTIVE"
            },
            onClick = {
                SpotifyModState.audioLabStartPage.value = 0
                SpotifyModState.showAudioLabModal.value = true
            },
        ) {
            MochyQualitySketch(active = bitPerfectMode != com.music.bitchord.data.settings.BitPerfectMode.OFF || preferUsbDac)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. Top-Level Edge-to-Edge Dialog Modal (ALWAYS opens ABOVE Media Player!)
//    with Real Jetpack Compose SharedTransitionLayout Container Transform
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MochyAudioLabModal() {
    val visible by SpotifyModState.showAudioLabModal.collectAsState()
    val startPage by SpotifyModState.audioLabStartPage.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(visible) {
        if (visible) AudioFxService.init(context)
    }

    if (!visible) return

    Dialog(
        onDismissRequest = { SpotifyModState.showAudioLabModal.value = false },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        // 0 = Hub, 1 = Audio FX, 2 = Equalizer, 3 = Audio Quality, 4 = Transition
        var page by remember(startPage) { mutableIntStateOf(startPage) }

        BackHandler(enabled = true) {
            if (page != 0 && startPage == 0) {
                page = 0
            } else {
                SpotifyModState.showAudioLabModal.value = false
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        (scaleIn(
                            initialScale = if (targetState > initialState) 0.94f else 1.04f,
                            animationSpec = tween(360, easing = MaterialEmphasizedEasing),
                        ) + fadeIn(tween(260, easing = MaterialEmphasizedEasing))) togetherWith
                            (scaleOut(
                                targetScale = if (targetState > initialState) 1.04f else 0.94f,
                                animationSpec = tween(240, easing = MaterialEmphasizedEasing),
                            ) + fadeOut(tween(180)))
                    },
                    label = "mochyAudioLabContainerTransform",
                ) { currentPage ->
                    CompositionLocalProvider(
                        LocalSharedTransitionScope provides this@SharedTransitionLayout,
                        LocalAnimatedVisibilityScope provides this@AnimatedContent,
                    ) {
                        when (currentPage) {
                            0 -> MochyAudioLabHubScreen(
                                onBack = { SpotifyModState.showAudioLabModal.value = false },
                                onNavigate = { page = it },
                            )
                            1 -> MochyAudioFxScreen(
                                onBack = { if (startPage == 0) page = 0 else SpotifyModState.showAudioLabModal.value = false },
                            )
                            2 -> MochyEqualizerScreen(
                                onBack = { if (startPage == 0) page = 0 else SpotifyModState.showAudioLabModal.value = false },
                            )
                            3 -> MochyAudioQualityScreen(
                                onBack = { if (startPage == 0) page = 0 else SpotifyModState.showAudioLabModal.value = false },
                            )
                            else -> MochyTransitionScreen(
                                onBack = { if (startPage == 0) page = 0 else SpotifyModState.showAudioLabModal.value = false },
                            )
                        }
                    }
                }
            }

            // Liquid Glass Pills ALWAYS float on top even inside Audio Lab Dialog!
            MacOsVolumeHudOverlay(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(999f),
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. Mochy AudioLabScreen (Hub with SharedBounds Container Transform Cards)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MochyAudioLabHubScreen(
    onBack: () -> Unit,
    onNavigate: (Int) -> Unit,
) {
    val eq by AudioFxService.eqFlow.collectAsState()
    val eightD by AudioFxService.eightDFlow.collectAsState()
    val reverb by AudioFxService.reverbFlow.collectAsState()
    val spatial by AudioFxService.spatialFlow.collectAsState()
    val loudness by AudioFxService.loudnessFlow.collectAsState()
    val wifiQuality by AppSettings.audioQualityWifi.collectAsState()
    val crossfade by AppSettings.crossfadeSeconds.collectAsState()
    val smartFade by AppSettings.smartFadeEnabled.collectAsState()
    val effects = activeFxList(reverb, loudness, spatial, eightD)

    MochyAudioLabPage(
        title = MochyLabTitle("Audio", "Lab"),
        onBack = onBack,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MochyBigHubCard(
                title = "Equalizer",
                status = eqStatusSummary(eq),
                on = eq.enabled,
                onClick = { onNavigate(2) },
                modifier = Modifier.materialSharedBounds("lab_card_eq", MaterialContainerBoundsTransform),
            ) {
                MochyEqualizerSketch(
                    enabled = eq.enabled,
                    low = eqBandMean(eq, 0.0, 250.0),
                    mid = eqBandMean(eq, 250.0, 4000.0),
                    high = eqBandMean(eq, 4000.0, 30_000.0),
                )
            }

            MochyBigHubCard(
                title = "Audio Effect",
                status = fxStatusSummary(effects),
                on = effects.isNotEmpty(),
                onClick = { onNavigate(1) },
                modifier = Modifier.materialSharedBounds("lab_card_fx", MaterialContainerBoundsTransform),
            ) {
                MochyFxSketch(active = effects.isNotEmpty())
            }

            MochySmallHubCard(
                title = "Audio Quality",
                status = "WI-FI · ${wifiQuality.name}",
                onClick = { onNavigate(3) },
                modifier = Modifier.materialSharedBounds("lab_card_quality", MaterialContainerBoundsTransform),
            ) {
                MochyQualitySketch(active = wifiQuality == AudioQuality.HIGH || wifiQuality == AudioQuality.LOSSLESS)
            }

            MochySmallHubCard(
                title = "Transition",
                status = when {
                    smartFade -> "AUTOMIX SMART MIX"
                    crossfade > 0 -> "CROSSFADE · ${crossfade}S"
                    else -> "OFF"
                },
                onClick = { onNavigate(4) },
                modifier = Modifier.materialSharedBounds("lab_card_transition", MaterialContainerBoundsTransform),
            ) {
                MochyTransitionSketch(active = smartFade || crossfade > 0)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. Mochy Equalizer Screen (Real 10-Band RBJ Biquad Curve + Nodes + Presets)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MochyEqualizerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val eq by AudioFxService.eqFlow.collectAsState()
    val curveCalc = remember { MochyResponseCurve(MochyResponseCurve.logSpaced(140, 20.0, 20_000.0)) }

    MochyAudioLabPage(
        title = MochyLabTitle("Parametric", "Equalizer", firstSize = 34.sp, secondSize = 48.sp, firstDim = true),
        onBack = onBack,
        sheetModifier = Modifier.materialSharedBounds("lab_card_eq", MaterialContainerBoundsTransform),
    ) {
        // Live RBJ Biquad Frequency Response Graph
        MochyLabCard(padding = 14.dp) {
            MochyLabStage(height = 176.dp) {
                MochyEqCurveCanvas(eq = eq, curveCalc = curveCalc)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("10-Band Parametric EQ", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = MochyLabColors.Primary)
                    Text(
                        if (eq.enabled) "Active · RBJ Biquad 32-bit DSP" else "Bypassed",
                        fontSize = 12.sp,
                        color = MochyLabColors.Secondary,
                    )
                }
                IconButton(
                    onClick = { AudioFxService.updateEq(context, MochyEqState(enabled = eq.enabled, presetId = "flat")) },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset EQ", tint = MochyLabColors.Secondary, modifier = Modifier.size(19.dp))
                }
                Switch(
                    checked = eq.enabled,
                    onCheckedChange = { AudioFxService.updateEq(context, eq.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = Color.White,
                        uncheckedThumbColor = Color(0xFF9A9AA0),
                        uncheckedTrackColor = Color(0xFF2C2C30),
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        MochyLabSectionLabel("PRESETS")
        MochyLabChips(
            chips = MochyEqPresets.All.map { MochyLabChip(it.id, it.name) },
            selectedKey = eq.presetId,
            onSelect = { id ->
                MochyEqPresets.All.firstOrNull { it.id == id }?.let { preset ->
                    AudioFxService.updateEq(
                        context,
                        eq.copy(enabled = true, presetId = preset.id, bands = preset.toBands()),
                    )
                }
            },
        )

        Spacer(Modifier.height(18.dp))
        MochyLabSectionLabel("BANDS (20 HZ – 16 KHZ)")
        MochyLabCard(padding = 14.dp) {
            MochyLabPanel {
                eq.bands.forEachIndexed { idx, band ->
                    val sign = if (band.gain > 0.05) "+" else ""
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (eq.enabled) MochyLabColors.node(idx) else MochyLabColors.Faint),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            MochyLabSlider(
                                label = "${formatHz(band.frequency)} Hz",
                                valueText = "$sign${String.format("%.1f", band.gain)} dB",
                                value = band.gain.toFloat(),
                                onValueChange = { v ->
                                    val snapped = (v * 2f).roundToInt() / 2.0
                                    val updated = eq.bands.toMutableList()
                                    updated[idx] = band.copy(gain = snapped)
                                    AudioFxService.updateEq(context, eq.copy(enabled = true, presetId = "custom", bands = updated))
                                },
                                valueRange = -12f..12f,
                                enabled = eq.enabled,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MochyEqCurveCanvas(eq: MochyEqState, curveCalc: MochyResponseCurve) {
    val on by animateFloatAsState(if (eq.enabled) 1f else 0.25f, tween(320), label = "eqCurveOn")
    val response = remember(eq.bands, eq.enabled) {
        if (eq.enabled) curveCalc.response(eq.bands) else DoubleArray(curveCalc.frequencies.size)
    }

    Canvas(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp)) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val maxDb = 13.5f

        // Grid lines (-6, 0, +6 dB)
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, midY), Offset(w, midY), 1.dp.toPx(), pathEffect = dash)
        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, h * 0.25f), Offset(w, h * 0.25f), 1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), 1.dp.toPx())

        val lo = log10(20.0)
        val hi = log10(20_000.0)
        fun xOf(freq: Double): Float = (((log10(freq.coerceIn(20.0, 20_000.0)) - lo) / (hi - lo)) * w).toFloat()
        fun yOf(db: Double): Float = (midY - (db.toFloat() / maxDb) * (h * 0.45f)).coerceIn(4f, h - 4f)

        val linePath = Path()
        val fillPath = Path().apply { moveTo(0f, midY) }
        for (i in curveCalc.frequencies.indices) {
            val px = xOf(curveCalc.frequencies[i])
            val py = yOf(response[i])
            if (i == 0) linePath.moveTo(px, py) else linePath.lineTo(px, py)
            fillPath.lineTo(px, py)
        }
        fillPath.lineTo(w, midY)
        fillPath.close()

        drawPath(
            fillPath,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f * on), Color.Transparent)),
        )
        drawPath(
            linePath,
            Color.White.copy(alpha = 0.92f * on),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
        )

        // Colored Mochy EQ nodes
        eq.bands.forEachIndexed { idx, band ->
            val cx = xOf(band.frequency)
            val cy = yOf(if (eq.enabled) band.gain else 0.0)
            val col = MochyLabColors.node(idx)
            drawCircle(col.copy(alpha = 0.28f * on), 9.dp.toPx(), Offset(cx, cy))
            drawCircle(col.copy(alpha = on), 4.2.dp.toPx(), Offset(cx, cy))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. Mochy Audio Quality Screen (Wired directly to AppSettings)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MochyAudioQualityScreen(onBack: () -> Unit) {
    val wifiQuality by AppSettings.audioQualityWifi.collectAsState()
    val cellQuality by AppSettings.audioQualityCellular.collectAsState()
    val levels = listOf(AudioQuality.LOW, AudioQuality.MEDIUM, AudioQuality.HIGH, AudioQuality.LOSSLESS)

    MochyAudioLabPage(
        title = MochyLabTitle("Audio", "Quality", firstSize = 38.sp, secondSize = 54.sp, firstDim = true),
        onBack = onBack,
        sheetModifier = Modifier.materialSharedBounds("lab_card_quality", MaterialContainerBoundsTransform),
    ) {
        MochyLabCard(padding = 14.dp) {
            MochyLabStage(height = 124.dp) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val res = when (wifiQuality) {
                        AudioQuality.LOW -> 0.22f
                        AudioQuality.MEDIUM -> 0.50f
                        AudioQuality.HIGH -> 0.78f
                        AudioQuality.LOSSLESS -> 1.0f
                    }
                    val animRes by animateFloatAsState(res, tween(450), label = "qWaveRes")
                    Canvas(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        val step = (6.5f - 4.4f * animRes).dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            val p = x / size.width
                            val env = sin(p * PI.toFloat())
                            val a = (0.35f + 0.35f * sin(p * 26f) + 0.25f * sin(p * 62f + 1.1f)).coerceIn(0.08f, 1f) * env
                            val barH = a * size.height * 0.84f
                            drawLine(
                                Color.White.copy(alpha = 0.4f + 0.55f * animRes),
                                Offset(x, (size.height - barH) / 2f),
                                Offset(x, (size.height + barH) / 2f),
                                1.8.dp.toPx(),
                                StrokeCap.Round,
                            )
                            x += step
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            MochyLabSectionLabel("STREAMING ON WI-FI")
            MochyLabChips(
                chips = levels.map { MochyLabChip(it.name, it.name.lowercase().replaceFirstChar(Char::uppercase)) },
                selectedKey = wifiQuality.name,
                onSelect = { key -> levels.firstOrNull { it.name == key }?.let(AppSettings::setAudioQualityWifi) },
            )
            Spacer(Modifier.height(16.dp))
            MochyLabSectionLabel("STREAMING ON MOBILE DATA")
            MochyLabChips(
                chips = levels.map { MochyLabChip(it.name, it.name.lowercase().replaceFirstChar(Char::uppercase)) },
                selectedKey = cellQuality.name,
                onSelect = { key -> levels.firstOrNull { it.name == key }?.let(AppSettings::setAudioQualityCellular) },
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 6. Mochy Transition / Crossfade Screen (Wired directly to AppSettings)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MochyTransitionScreen(onBack: () -> Unit) {
    val crossfade by AppSettings.crossfadeSeconds.collectAsState()
    val smartFade by AppSettings.smartFadeEnabled.collectAsState()
    val modeIdx = when {
        smartFade -> 2
        crossfade > 0 -> 1
        else -> 0
    }

    MochyAudioLabPage(
        title = MochyLabTitle("Track", "Transition", firstSize = 36.sp, secondSize = 48.sp, firstDim = true),
        onBack = onBack,
        sheetModifier = Modifier.materialSharedBounds("lab_card_transition", MaterialContainerBoundsTransform),
    ) {
        MochyLabCard(padding = 14.dp) {
            MochyLabStage(height = 132.dp) {
                val overlap by animateFloatAsState(
                    targetValue = when {
                        smartFade -> 0.85f
                        crossfade > 0 -> (crossfade / 12f).coerceIn(0.18f, 1f)
                        else -> 0f
                    },
                    animationSpec = spring(0.8f, 180f),
                    label = "xfOverlap",
                )
                Canvas(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
                    val w = size.width
                    val h = size.height
                    val span = w * (0.14f + 0.56f * overlap)
                    val cx = w / 2f
                    val left = cx - span / 2f
                    val right = cx + span / 2f

                    val outPath = Path().apply {
                        moveTo(0f, h * 0.22f)
                        lineTo(left, h * 0.22f)
                        cubicTo(cx, h * 0.22f, cx, h * 0.82f, right, h * 0.82f)
                    }
                    val inPath = Path().apply {
                        moveTo(left, h * 0.82f)
                        cubicTo(cx, h * 0.82f, cx, h * 0.22f, right, h * 0.22f)
                        lineTo(w, h * 0.22f)
                    }
                    drawPath(outPath, Color(0xFF6BBAF2).copy(alpha = 0.88f), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(inPath, Color(0xFFF28BA8).copy(alpha = 0.88f), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            Spacer(Modifier.height(14.dp))
            MochyLabSegmented(
                options = listOf("Off", "Crossfade", "Automix"),
                selectedIndex = modeIdx,
                onSelect = { idx ->
                    when (idx) {
                        0 -> {
                            AppSettings.setSmartFadeEnabled(false)
                            AppSettings.setCrossfadeSeconds(0)
                        }
                        1 -> {
                            AppSettings.setSmartFadeEnabled(false)
                            if (crossfade <= 0) AppSettings.setCrossfadeSeconds(5)
                        }
                        else -> {
                            AppSettings.setSmartFadeEnabled(true)
                        }
                    }
                },
            )
            AnimatedVisibility(visible = modeIdx == 1) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    MochyLabPanel {
                        MochyLabSlider(
                            label = "Crossfade Duration",
                            valueText = "${crossfade}s",
                            value = crossfade.toFloat().coerceIn(1f, 12f),
                            onValueChange = { AppSettings.setCrossfadeSeconds(it.roundToInt().coerceIn(1, 12)) },
                            valueRange = 1f..12f,
                            steps = 10,
                        )
                    }
                }
            }
            AnimatedVisibility(visible = modeIdx == 2) {
                Text(
                    text = "Automix analyzes tempo and energy curves to blend songs seamlessly like a DJ mix.",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MochyLabColors.Secondary,
                    modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 7. Mochy AudioFxScreen (Full DSP Controls + Live Canvas Pictures + FxCardStack)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MochyAudioFxScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val eightD by AudioFxService.eightDFlow.collectAsState()
    val reverb by AudioFxService.reverbFlow.collectAsState()
    val spatial by AudioFxService.spatialFlow.collectAsState()
    val loudness by AudioFxService.loudnessFlow.collectAsState()
    val activePreset by AudioFxService.activePresetId.collectAsState()
    val effects = activeFxList(reverb, loudness, spatial, eightD)

    MochyAudioLabPage(
        title = MochyLabTitle("Audio", "FX", firstSize = 38.sp, secondSize = 80.sp, firstDim = true),
        onBack = onBack,
        sheetModifier = Modifier.materialSharedBounds("lab_card_fx", MaterialContainerBoundsTransform),
        art = { hidden -> MochyFxCardStack(effects, hidden) },
    ) {
        MochyLabSectionLabel("PRESETS")
        MochyLabChips(
            chips = AudioFxService.presets.map { MochyLabChip(it.id, it.name) },
            selectedKey = activePreset,
            onSelect = { id ->
                AudioFxService.presets.firstOrNull { it.id == id }?.let { preset ->
                    AudioFxService.applyPreset(context, preset)
                }
            },
        )

        Spacer(Modifier.height(22.dp))
        MochyReverbCard(reverb = reverb, onUpdate = { AudioFxService.updateReverb(context, it) })
        Spacer(Modifier.height(14.dp))
        MochyEightDAudioCard(settings = eightD, onUpdate = { AudioFxService.updateEightD(context, it) })
        Spacer(Modifier.height(14.dp))
        MochyLoudnessCard(loudness = loudness, onUpdate = { AudioFxService.updateLoudness(context, it) })
        Spacer(Modifier.height(14.dp))
        MochySpatialCard(spatial = spatial, onUpdate = { AudioFxService.updateSpatial(context, it) })
        Spacer(Modifier.height(14.dp))
        MochyLabCard(padding = 10.dp) {
            MochyLabToggleRow(
                title = "Mono Audio",
                checked = spatial.mono,
                onCheckedChange = { on -> AudioFxService.updateSpatial(context, spatial.copy(mono = on)) },
                leadingDot = true,
            )
        }
        Spacer(Modifier.height(14.dp))
        MochyAtmosCard(spatial = spatial, onUpdate = { AudioFxService.updateSpatial(context, it) })
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 8. Mochy AudioLabPage (Dotted Backdrop + Giant Title + Fanned Art + Black Sheet)
// ─────────────────────────────────────────────────────────────────────────────

private val BackdropShapes = Array(61) { step -> RoundedCornerShape((step * 0.5f).dp) }

@Composable
private fun MochyAudioLabPage(
    title: MochyLabTitle,
    onBack: () -> Unit,
    sheetModifier: Modifier = Modifier,
    art: (@Composable BoxScope.(hidden: State<Boolean>) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val wide = maxWidth > ContentMaxWidth + SideMargin * 2
        val inset = if (wide) (maxWidth - ContentMaxWidth) / 2 + SideMargin else SideMargin
        val titleScale = (maxWidth / 400.dp).coerceIn(0.95f, 1.45f)
        val viewport = maxHeight

        SubcomposeLayout(Modifier.fillMaxSize()) { constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
            val headerHeight = subcompose("measure") {
                MochyLabHeader(title, inset, statusTop, titleScale)
            }.maxOfOrNull { it.measure(loose).height } ?: 0
            val headerDp = headerHeight.toDp()

            val backdrop = subcompose("backdrop") {
                MochyLabBackdrop(scroll, headerHeight) {
                    if (art != null) {
                        val hidden = remember(headerHeight) {
                            derivedStateOf { scroll.value >= headerHeight * 0.6f }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .fillMaxWidth(if (wide) 0.4f else 0.5f)
                                .height(headerDp + LabArtOverhang)
                                .padding(top = statusTop + 20.dp),
                        ) { art(hidden) }
                    }
                    MochyLabHeader(title, inset, statusTop, titleScale)
                }
            }.map { it.measure(constraints) }

            val body = subcompose("body") {
                Box(Modifier.fillMaxSize().graphicsLayer()) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                        Spacer(Modifier.height(headerDp))
                        Column(
                            modifier = sheetModifier
                                .fillMaxWidth()
                                .heightIn(min = viewport - headerDp + SheetCorner)
                                .background(MochyLabColors.SheetColor, SheetShape),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = ContentMaxWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = SideMargin)
                                    .padding(top = 28.dp, bottom = navBottom + 36.dp),
                                content = content,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(start = inset, top = statusTop + 14.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF222226).copy(alpha = 0.9f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }.map { it.measure(constraints) }

            layout(constraints.maxWidth, constraints.maxHeight) {
                backdrop.forEach { it.place(0, 0) }
                body.forEach { it.place(0, 0) }
            }
        }
    }
}

@Composable
private fun MochyLabHeader(title: MochyLabTitle, inset: Dp, statusTop: Dp, scale: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = inset, end = inset, top = statusTop + 72.dp, bottom = 26.dp),
    ) {
        Text(
            text = title.first,
            fontWeight = FontWeight.Bold,
            fontSize = title.firstSize * scale,
            lineHeight = title.firstSize * scale * 0.98f,
            letterSpacing = (-0.03).em,
            color = if (title.firstDim) Color(0xFF7A7A82) else Color.White,
        )
        Text(
            text = title.second,
            fontWeight = FontWeight.Bold,
            fontSize = title.secondSize * scale,
            lineHeight = title.secondSize * scale * 0.92f,
            letterSpacing = (-0.04).em,
            color = Color.White,
        )
    }
}

@Composable
private fun MochyLabBackdrop(scroll: ScrollState, headerHeight: Int, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val covered = (scroll.value / headerHeight.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                val sc = 1f - 0.07f * covered
                scaleX = sc
                scaleY = sc
                transformOrigin = TransformOrigin(0.5f, 0f)
                alpha = 1f - 0.4f * covered
                shape = BackdropShapes[(covered * 60 + 0.5f).toInt().coerceIn(0, 60)]
                clip = covered > 0f
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && covered > 0.02f) {
                    val r = (18.dp.toPx() * covered).coerceAtLeast(0.5f)
                    renderEffect = AndroidRenderEffect
                        .createBlurEffect(r, r, Shader.TileMode.DECAL)
                        .asComposeRenderEffect()
                }
            }
            .background(MochyLabColors.PageBackdrop)
            .drawWithCache {
                val spacing = 14.dp.toPx()
                val dotRadius = 1.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.065f)
                onDrawBehind {
                    var y = spacing
                    while (y < size.height * 0.48f) {
                        var x = spacing
                        while (x < size.width) {
                            drawCircle(dotColor, dotRadius, Offset(x, y))
                            x += spacing
                        }
                        y += spacing
                    }
                }
            },
        content = content,
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 9. Mochy FxCardStack (Fanned Tilted Active-Effect Cards)
// ─────────────────────────────────────────────────────────────────────────────

private class StackCardModel(val key: String, val label: String?) {
    var leaving by mutableStateOf(false)
    var lastDepth = 0
}

@Composable
private fun BoxScope.MochyFxCardStack(effects: List<ActiveFxItem>, hidden: State<Boolean>) {
    val cards = remember { mutableStateListOf<StackCardModel>() }
    val wanted = if (effects.isEmpty()) listOf("idle") else effects.map { it.key }
    LaunchedEffect(wanted) {
        val labels = effects.associate { it.key to it.label }
        val staying = wanted.map { k ->
            cards.firstOrNull { it.key == k }?.also { it.leaving = false } ?: StackCardModel(k, labels[k])
        }
        val going = cards.filter { it.key !in wanted }.onEach { it.leaving = true }
        cards.clear()
        cards.addAll(staying + going)
    }
    val staying = cards.filterNot { it.leaving }
    val count = staying.size
    var front by remember { mutableIntStateOf(0) }
    LaunchedEffect(count) {
        while (count > 1) {
            delay(3200L)
            snapshotFlow { hidden.value }.first { !it }
            front++
        }
    }
    val clock = rememberLabClock(running = !hidden.value)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = count > 1) { front++ },
    ) {
        cards.forEach { card ->
            key(card.key) {
                val index = staying.indexOf(card)
                val depth = if (index >= 0) (index - front).mod(count) else card.lastDepth
                card.lastDepth = depth
                MochyStackedHeaderCard(card, depth, index + 1, count, clock) { cards.remove(card) }
            }
        }
    }
}

@Composable
private fun BoxScope.MochyStackedHeaderCard(
    card: StackCardModel,
    depth: Int,
    position: Int,
    count: Int,
    clock: State<Float>,
    onGone: () -> Unit,
) {
    val place by animateFloatAsState(depth.toFloat(), spring(0.82f, 170f), label = "fan")
    val rise = remember { Animatable(1f) }
    LaunchedEffect(card.leaving) {
        rise.animateTo(if (card.leaving) 1f else 0f, spring(0.86f, 120f))
        if (card.leaving) onGone()
    }
    val cardShape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = LabCardStart, bottom = LabCardBottom)
            .size(LabCardWidth, LabCardHeight)
            .zIndex(-place)
            .graphicsLayer {
                translationX = 20.dp.toPx() * place
                translationY = -10.dp.toPx() * place + rise.value * (LabCardHeight + 80.dp).toPx()
                rotationZ = -10f + 5f * place
                val sc = 1f - 0.04f * place
                scaleX = sc
                scaleY = sc
                alpha = (3f - place).coerceIn(0f, 1f)
            }
            .clip(cardShape)
            .background(MochyLabColors.CardFrame)
            .border(1.5.dp, MochyLabColors.CardEdge, cardShape),
    ) {
        if (depth >= 3 && place >= 2.99f) return@Box
        val label = card.label
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .graphicsLayer { alpha = 1f - place.coerceIn(0f, 1f) },
        ) {
            if (label != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    Text("ON", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MochyLabColors.CardInk)
                    Spacer(Modifier.weight(1f))
                    Text("$position/$count", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MochyLabColors.CardInk)
                }
                Text(
                    text = label.uppercase(),
                    fontWeight = FontWeight.Medium,
                    fontSize = (19f * (7f / label.length).coerceAtMost(1f)).coerceAtLeast(12f).sp,
                    color = Color(0xFFA2A2A8),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MochyLabColors.CardPanel),
            ) {
                Canvas(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 10.dp)) {
                    val bars = 10
                    val gap = 3.dp.toPx()
                    val bw = (size.width - gap * (bars - 1)) / bars
                    val t = clock.value
                    for (i in 0 until bars) {
                        val hFrac = (0.28f + 0.52f * abs(sin(t * 2.2f + i * 0.7f))).coerceIn(0.15f, 0.95f)
                        val bh = size.height * hFrac
                        drawRoundRect(
                            color = MochyLabColors.CardBars,
                            topLeft = Offset(i * (bw + gap), size.height - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(bw / 2f),
                        )
                    }
                }
            }
        }
        if (label != null) {
            Text(
                text = label.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.08.em,
                color = MochyLabColors.CardInk,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 6.dp)
                    .graphicsLayer { alpha = place.coerceIn(0f, 1f) }
                    .mochyReadingDown(),
            )
        }
    }
}

private fun Modifier.mochyReadingDown(): Modifier = layout { measurable, _ ->
    val text = measurable.measure(Constraints())
    layout(text.height, text.width) {
        text.placeWithLayer(
            x = -(text.width - text.height) / 2,
            y = (text.width - text.height) / 2,
        ) { rotationZ = 90f }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 10. Hub Cards, Sketches & Shared Controls
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MochyBigHubCard(
    title: String,
    status: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable BoxScope.() -> Unit,
) {
    val isDark = androidx.compose.material3.MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    val cardBg = if (isDark) MochyLabColors.HubCard else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val fg = if (isDark) Color.White else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, fg.copy(alpha = if (isDark) 0.06f else 0.09f), shape)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.matchParentSize()) { sketch() }
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 18.dp)) {
            MochyStatusLine(status, on, Modifier.fillMaxWidth(0.68f))
            Spacer(Modifier.height(28.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 29.sp, letterSpacing = (-0.03).em, color = fg)
        }
    }
}

@Composable
private fun MochySmallHubCard(
    title: String,
    status: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sketch: @Composable BoxScope.() -> Unit,
) {
    val isDark = androidx.compose.material3.MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    val cardBg = if (isDark) MochyLabColors.HubCard else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val fg = if (isDark) Color.White else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clip(shape)
            .background(cardBg)
            .border(1.dp, fg.copy(alpha = if (isDark) 0.05f else 0.08f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.matchParentSize()) { sketch() }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(0.64f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = fg)
            Text(
                text = status.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MochyStatusLine(status: String, on: Boolean, modifier: Modifier = Modifier) {
    val dot by animateColorAsState(if (on) MochyLabColors.ActiveDot else MochyLabColors.Faint, tween(300), label = "dot")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        Text(status, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = Color(0xFF8A8A8E), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BoxScope.MochyFxSketch(active: Boolean) {
    val measurer = rememberTextMeasurer()
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(500), label = "fxGlow")
    val time = rememberLabClock(running = active)
    Canvas(Modifier.fillMaxSize()) {
        val style = TextStyle(
            fontWeight = FontWeight.Light,
            fontStyle = FontStyle.Italic,
            fontSize = (size.height / density * 1.02f).sp,
            drawStyle = Stroke(width = 1.6.dp.toPx()),
        )
        val layout = measurer.measure("FX", style)
        val topLeft = Offset(size.width - layout.size.width * 0.86f, (size.height - layout.size.height) / 2f + size.height * 0.06f)
        drawText(layout, color = MochyLabColors.Sketch, topLeft = topLeft)
        if (glow > 0.01f) {
            val sweep = (time.value * 0.35f) % 1f
            val x = topLeft.x + layout.size.width * (sweep * 1.6f - 0.3f)
            drawText(
                layout,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.85f * glow), Color.Transparent),
                    startX = x - 60.dp.toPx(),
                    endX = x + 60.dp.toPx(),
                ),
                topLeft = topLeft,
            )
        }
    }
}

@Composable
private fun BoxScope.MochyEqualizerSketch(enabled: Boolean, low: Float, mid: Float, high: Float) {
    val aLow by animateFloatAsState(low, spring(0.6f, 140f), label = "eqLow")
    val aMid by animateFloatAsState(mid, spring(0.6f, 140f), label = "eqMid")
    val aHigh by animateFloatAsState(high, spring(0.6f, 140f), label = "eqHigh")
    val time = rememberLabClock(running = enabled)
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        val panel = size.height * 1.04f
        val origin = Offset(size.width - panel * 0.78f, size.height * 0.05f)
        rotate(-14f, Offset(origin.x + panel / 2, origin.y + panel / 2)) {
            drawRoundRect(MochyLabColors.Sketch, origin, Size(panel, panel), CornerRadius(panel * 0.2f), style = Stroke(3.2.dp.toPx()))
            listOf(aLow, aMid, aHigh).forEachIndexed { i, gain ->
                val x = origin.x + panel * (0.25f + i * 0.22f)
                val top = origin.y + panel * 0.16f
                val bottom = origin.y + panel * 0.84f
                drawLine(MochyLabColors.Sketch, Offset(x, top), Offset(x, bottom), 3.6.dp.toPx(), StrokeCap.Round)
                val bob = if (enabled) 2.5.dp.toPx() * sin(t * 4.5f + i * 1.8f) else 0f
                val y = (top + bottom) / 2 - (gain / 12f) * (bottom - top) / 2 + bob
                drawCircle(MochyLabColors.HubCard, 10.dp.toPx(), Offset(x, y))
                drawCircle(if (enabled) Color(0xFF9A9AA0) else MochyLabColors.Sketch, 10.dp.toPx(), Offset(x, y), style = Stroke(3.6.dp.toPx()))
            }
        }
    }
}

@Composable
private fun BoxScope.MochyQualitySketch(active: Boolean) {
    val res by animateFloatAsState(if (active) 0.9f else 0.45f, tween(500), label = "qRes")
    Canvas(Modifier.fillMaxHeight().width(116.dp).align(Alignment.CenterEnd).padding(end = 14.dp)) {
        val step = (5f - 3.2f * res).dp.toPx()
        var x = 0f
        while (x < size.width) {
            val p = x / size.width
            val a = (0.35f + 0.35f * sin(p * 23f) + 0.28f * sin(p * 57f + 1f)).coerceIn(0f, 1f) * (1f - p * 0.55f)
            val h = a * size.height * 0.72f
            drawLine(
                color = if (active) Color(0xFF9A9AA2) else MochyLabColors.Sketch,
                start = Offset(x, (size.height - h) / 2f),
                end = Offset(x, (size.height + h) / 2f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            x += step
        }
    }
}

@Composable
private fun BoxScope.MochyTransitionSketch(active: Boolean) {
    Canvas(Modifier.fillMaxHeight().width(110.dp).align(Alignment.CenterEnd).padding(end = 14.dp)) {
        val cy = size.height / 2f
        val p1 = Path().apply {
            moveTo(0f, cy + 10.dp.toPx())
            cubicTo(size.width * 0.35f, cy + 10.dp.toPx(), size.width * 0.65f, cy - 10.dp.toPx(), size.width, cy - 10.dp.toPx())
        }
        val p2 = Path().apply {
            moveTo(0f, cy - 10.dp.toPx())
            cubicTo(size.width * 0.35f, cy - 10.dp.toPx(), size.width * 0.65f, cy + 10.dp.toPx(), size.width, cy + 10.dp.toPx())
        }
        drawPath(p1, if (active) Color(0xFF9A9AA2) else MochyLabColors.Sketch, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(p2, MochyLabColors.Sketch.copy(alpha = 0.6f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun MochyLabCard(modifier: Modifier = Modifier, padding: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MochyLabColors.Card)
            .border(1.dp, Color.White.copy(alpha = 0.05f), shape)
            .padding(padding),
        content = content,
    )
}

@Composable
private fun MochyLabStage(modifier: Modifier = Modifier, height: Dp = 132.dp, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(MochyLabColors.Stage)
            .border(1.dp, MochyLabColors.StageLine, shape),
        content = content,
    )
}

@Composable
private fun MochyEffectCard(
    picture: @Composable BoxScope.() -> Unit,
    header: @Composable () -> Unit,
    expanded: Boolean,
    options: @Composable ColumnScope.() -> Unit,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    MochyLabCard(padding = 14.dp) {
        MochyLabStage(height = 132.dp) { picture() }
        Spacer(Modifier.height(10.dp))
        header()
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(0.9f, Spring.StiffnessMediumLow)) + fadeIn(tween(220, 50)),
            exit = shrinkVertically(spring(1f, Spring.StiffnessMedium)) + fadeOut(tween(140)),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(10.dp))
                options()
            }
        }
        footer?.invoke(this)
    }
}

@Composable
private fun MochyLabToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leadingDot: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingDot) {
            val dot by animateColorAsState(if (checked) Color.White else Color(0xFF5C5C63), tween(200), label = "mDot")
            Box(Modifier.size(16.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MochyLabColors.Primary)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, lineHeight = 15.sp, color = MochyLabColors.Secondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color.White,
                uncheckedThumbColor = Color(0xFF9A9AA0),
                uncheckedTrackColor = Color(0xFF2C2C30),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun MochyLabPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MochyLabColors.Row)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun MochyLabSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    steps: Int = 0,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (enabled) MochyLabColors.Primary else MochyLabColors.Faint, modifier = Modifier.weight(1f))
            Text(valueText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (enabled) MochyLabColors.Primary else MochyLabColors.Faint)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                disabledThumbColor = MochyLabColors.Faint,
                disabledActiveTrackColor = MochyLabColors.Faint,
            ),
        )
    }
}

private data class MochyLabChip(val key: String, val label: String)

@Composable
private fun MochyLabChips(chips: List<MochyLabChip>, selectedKey: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { chip ->
            val selected = chip.key == selectedKey
            val bg by animateColorAsState(if (selected) Color.White else MochyLabColors.Chip, tween(180), label = "cBg")
            val fg by animateColorAsState(if (selected) Color.Black else Color.White, tween(180), label = "cFg")
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .clickable { onSelect(chip.key) }
                    .padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(chip.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = fg, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MochyLabSegmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(MochyLabColors.Row)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(if (selected) Color.White else Color.Transparent, tween(180), label = "segBg")
            val fg by animateColorAsState(if (selected) Color.Black else Color.White, tween(180), label = "segFg")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = fg, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MochyLabSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 1.4.sp,
        color = MochyLabColors.Secondary,
        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 11. Authentic Mochy FX Cards (Reverb, 8D, Loudness, Spatial, Atmos)
// ─────────────────────────────────────────────────────────────────────────────

private data class ReverbPresetItem(val id: String, val name: String, val mix: Float, val roomSize: Float, val damping: Float, val wet: Float, val width: Float, val preDelayMs: Float)

private val MochyReverbPresets = listOf(
    ReverbPresetItem("room", "Room", 0.25f, 0.35f, 0.55f, 0.45f, 0.85f, 8f),
    ReverbPresetItem("studio", "Studio", 0.30f, 0.48f, 0.50f, 0.52f, 0.90f, 12f),
    ReverbPresetItem("plate", "Plate", 0.42f, 0.62f, 0.32f, 0.68f, 1.0f, 16f),
    ReverbPresetItem("hall", "Hall", 0.52f, 0.78f, 0.38f, 0.72f, 1.0f, 26f),
    ReverbPresetItem("cathedral", "Cathedral", 0.65f, 0.92f, 0.25f, 0.85f, 1.0f, 40f),
    ReverbPresetItem("dream", "Dream", 0.72f, 0.96f, 0.18f, 0.90f, 1.0f, 52f),
)

@Composable
private fun MochyReverbCard(reverb: ReverbParams, onUpdate: (ReverbParams) -> Unit) {
    MochyEffectCard(
        picture = { MochyReverbPicture(reverb) },
        header = { MochyLabToggleRow("Reverb", checked = reverb.enabled, onCheckedChange = { onUpdate(reverb.copy(enabled = it)) }) },
        expanded = reverb.enabled,
        options = {
            val matchedPreset = MochyReverbPresets.firstOrNull { abs(it.roomSize - reverb.roomSize) < 0.03f && abs(it.mix - reverb.mix) < 0.03f }?.id
            MochyLabChips(
                chips = MochyReverbPresets.map { MochyLabChip(it.id, it.name) },
                selectedKey = matchedPreset,
                onSelect = { id ->
                    MochyReverbPresets.firstOrNull { it.id == id }?.let { p ->
                        onUpdate(reverb.copy(enabled = true, mix = p.mix, roomSize = p.roomSize, damping = p.damping, wet = p.wet, width = p.width, preDelayMs = p.preDelayMs))
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            MochyLabPanel {
                MochyLabSlider("Mix", pct(reverb.mix), reverb.mix, { onUpdate(reverb.copy(mix = it)) }, 0f..1f)
                MochyLabSlider("Room Size", pct(reverb.roomSize), reverb.roomSize, { onUpdate(reverb.copy(roomSize = it)) }, 0f..1f)
                MochyLabSlider("Damping", pct(reverb.damping), reverb.damping, { onUpdate(reverb.copy(damping = it)) }, 0f..1f)
                MochyLabSlider("Wet", pct(reverb.wet), reverb.wet, { onUpdate(reverb.copy(wet = it)) }, 0f..1f)
                MochyLabSlider("Width", pct(reverb.width), reverb.width, { onUpdate(reverb.copy(width = it)) }, 0f..1f)
                MochyLabSlider("Pre-Delay", "${reverb.preDelayMs.roundToInt()} ms", reverb.preDelayMs, { onUpdate(reverb.copy(preDelayMs = it.roundToInt().toFloat())) }, 0f..120f)
                MochyLabSlider("Low Cut", "${reverb.lowCutHz.roundToInt()} Hz", log10(reverb.lowCutHz.coerceIn(20f, 1000f)), { onUpdate(reverb.copy(lowCutHz = 10f.pow(it).roundToInt().toFloat())) }, log10(20f)..log10(1000f))
            }
        },
    )
}

private class RoomWavePool {
    val born = FloatArray(12) { -100f }
    var next = 0
    var nextEmit = 0f
    fun emit(t: Float) { born[next] = t; next = (next + 1) % born.size }
}

@Composable
private fun MochyReverbPicture(settings: ReverbParams) {
    val room by animateFloatAsState(settings.roomSize, spring(0.8f, 120f), label = "rvRoom")
    val on by animateFloatAsState(if (settings.enabled) 1f else 0f, tween(400), label = "rvOn")
    val waves = remember { RoomWavePool() }
    val clock = rememberLabClock(running = true)
    Canvas(Modifier.fillMaxSize()) {
        val t = clock.value; val w = size.width; val h = size.height; val cy = h / 2f
        val speakerX = w * 0.15f; val backX = w * 0.05f; val wallX = w * (0.52f + 0.4f * room); val speed = w * 0.42f
        if (t >= waves.nextEmit) { waves.emit(t); waves.nextEmit = t + 1.15f }
        val reflectivity = (0.35f + 0.55f * settings.roomSize) * (1f - 0.55f * settings.damping)
        val echoAlpha = on * (0.35f + 0.65f * settings.wet) * (0.4f + 0.6f * settings.mix)
        var flash = 0f
        val span = (wallX - backX).coerceAtLeast(1f)
        for (i in waves.born.indices) {
            val age = t - waves.born[i]
            if (age < 0f || age > 7f) continue
            val d = age * speed; val first = wallX - speakerX
            if (d <= first || on < 0.01f) {
                val x = speakerX + d
                if (x > w + 20f) continue
                drawReverbWave(x, cy, h, d, 0.8f * exp(-d / (w * 1.6f)) * (if (d > first) 1f - on else 1f), true, 0f)
                continue
            }
            val past = d - first; val bounces = 1 + (past / span).toInt(); val inLeg = past % span; val rightward = bounces % 2 == 0
            val x = if (rightward) backX + inLeg else wallX - inLeg
            val a = 0.8f * reflectivity.pow(bounces) * exp(-d / (w * 2.2f)) * echoAlpha
            if (a < 0.02f) continue
            if (inLeg < span * 0.08f && !rightward) flash = max(flash, a * (1f - inLeg / (span * 0.08f)))
            drawReverbWave(x, cy, h, d, a, rightward, settings.damping)
        }
        val wallH = h * 0.62f
        drawRoundRect(Color.White.copy(alpha = (0.18f + 0.55f * on + 0.6f * flash).coerceAtMost(1f)), Offset(wallX, cy - wallH / 2), Size(5.dp.toPx(), wallH), CornerRadius(3.dp.toPx()))
        drawMiniSpeaker(Offset(speakerX, cy))
    }
}

private fun DrawScope.drawReverbWave(x: Float, cy: Float, h: Float, travelled: Float, alpha: Float, rightward: Boolean, softness: Float) {
    if (alpha <= 0.005f) return
    val reach = min(h * 0.42f, 14.dp.toPx() + travelled * 0.18f)
    val bulge = reach * 0.42f * if (rightward) 1f else -1f
    val path = Path().apply { moveTo(x - bulge * 0.2f, cy - reach); quadraticTo(x + bulge, cy, x - bulge * 0.2f, cy + reach) }
    if (softness > 0.15f) drawPath(path, Color.White.copy(alpha = alpha * 0.25f * softness), style = Stroke(7.dp.toPx() * softness, cap = StrokeCap.Round))
    drawPath(path, Color.White.copy(alpha = alpha.coerceAtMost(1f)), style = Stroke((2.2f - softness).dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawMiniSpeaker(center: Offset) {
    val s = 9.dp.toPx()
    val body = Path().apply {
        moveTo(center.x - s * 1.1f, center.y - s * 0.45f); lineTo(center.x - s * 0.4f, center.y - s * 0.45f)
        lineTo(center.x + s * 0.5f, center.y - s * 1.1f); lineTo(center.x + s * 0.5f, center.y + s * 1.1f)
        lineTo(center.x - s * 0.4f, center.y + s * 0.45f); lineTo(center.x - s * 1.1f, center.y + s * 0.45f); close()
    }
    drawPath(body, Color.White.copy(alpha = 0.9f))
}

@Composable
private fun MochyEightDAudioCard(settings: EightDParams, onUpdate: (EightDParams) -> Unit) {
    val chill = EightDParams(enabled = true, rotationSpeedHz = 0.08f, depth = 0.65f, reverbLevel = 0.30f)
    val balanced = EightDParams(enabled = true, rotationSpeedHz = 0.15f, depth = 0.85f, reverbLevel = 0.42f)
    val extreme = EightDParams(enabled = true, rotationSpeedHz = 0.35f, depth = 1.0f, reverbLevel = 0.68f)
    MochyLabCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("8D Audio", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = MochyLabColors.Primary)
                Spacer(Modifier.height(2.dp))
                Text("Rotates sound in 360° binaural orbit around your head", fontSize = 12.sp, lineHeight = 15.sp, color = MochyLabColors.Secondary)
            }
            IconButton(onClick = { onUpdate(EightDParams()) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = MochyLabColors.Secondary, modifier = Modifier.size(19.dp))
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = { onUpdate(settings.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White, uncheckedThumbColor = Color(0xFF9A9AA0), uncheckedTrackColor = Color(0xFF2C2C30), uncheckedBorderColor = Color.Transparent),
            )
        }
        Spacer(Modifier.height(10.dp))
        MochyLabStage(height = 144.dp) { MochyOrbitIndicator(settings) }
        AnimatedVisibility(visible = settings.enabled, enter = expandVertically(spring(0.9f, Spring.StiffnessMediumLow)) + fadeIn(tween(220)), exit = shrinkVertically(spring(1f, Spring.StiffnessMedium)) + fadeOut(tween(140))) {
            Column {
                Spacer(Modifier.height(10.dp))
                val selectedKey = when {
                    abs(settings.rotationSpeedHz - chill.rotationSpeedHz) < 0.02f -> "chill"
                    abs(settings.rotationSpeedHz - balanced.rotationSpeedHz) < 0.02f -> "balanced"
                    abs(settings.rotationSpeedHz - extreme.rotationSpeedHz) < 0.03f -> "extreme"
                    else -> null
                }
                MochyLabChips(listOf(MochyLabChip("chill", "Chill"), MochyLabChip("balanced", "Balanced"), MochyLabChip("extreme", "Extreme")), selectedKey) { key ->
                    when (key) { "chill" -> onUpdate(chill); "extreme" -> onUpdate(extreme); else -> onUpdate(balanced) }
                }
                Spacer(Modifier.height(10.dp))
                MochyLabPanel {
                    val period = if (settings.rotationSpeedHz > 0.01f) 1f / settings.rotationSpeedHz else 0f
                    MochyLabSlider("Rotation Speed", "${String.format("%.2f", settings.rotationSpeedHz)} Hz (${String.format("%.1f", period)}s)", settings.rotationSpeedHz, { onUpdate(settings.copy(rotationSpeedHz = it)) }, 0.05f..0.5f, steps = 8)
                    MochyLabSlider("Spatial Depth", pct(settings.depth), settings.depth, { onUpdate(settings.copy(depth = it)) }, 0f..1f)
                    val spaceLabel = when { settings.reverbLevel < 0.4f -> "Small"; settings.reverbLevel < 0.75f -> "Medium"; else -> "Large" }
                    MochyLabSlider("Room Reverb", "${pct(settings.reverbLevel)} · $spaceLabel", settings.reverbLevel, { onUpdate(settings.copy(reverbLevel = it)) }, 0f..1f)
                }
            }
        }
    }
}

@Composable
private fun MochyOrbitIndicator(settings: EightDParams) {
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(settings.enabled, settings.rotationSpeedHz) {
        if (!settings.enabled) { angle.floatValue = 0f; return@LaunchedEffect }
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last != 0L) angle.floatValue = (angle.floatValue + (now - last) / 1e9f * 360f * settings.rotationSpeedHz) % 360f
                last = now
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minOf(size.width * 0.34f, size.height * 0.41f)
        repeat(3) { index -> drawCircle(MochyLabColors.StageLine, radius * (index + 1) / 3f, center, style = Stroke(1.dp.toPx())) }
        drawCircle(Color.White.copy(alpha = 0.85f), 8.dp.toPx(), center, style = Stroke(1.6.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.25f), 3.dp.toPx(), center)
        val orbitR = radius * (0.45f + 0.55f * settings.depth)
        val rad = Math.toRadians(angle.floatValue.toDouble() - 90.0)
        val orb = Offset(center.x + (cos(rad) * orbitR).toFloat(), center.y + (sin(rad) * orbitR).toFloat())
        if (settings.enabled) {
            drawArc(Color.White.copy(alpha = 0.35f), angle.floatValue - 140f, 50f, false, Offset(center.x - orbitR, center.y - orbitR), Size(orbitR * 2f, orbitR * 2f), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Color(0xFF6BBAF2).copy(alpha = 0.35f), 12.dp.toPx(), orb)
            drawCircle(Color.White, 5.5.dp.toPx(), orb)
        } else {
            drawCircle(MochyLabColors.Faint, 5.dp.toPx(), Offset(center.x, center.y - orbitR))
        }
    }
}

@Composable
private fun MochyLoudnessCard(loudness: LoudnessParams, onUpdate: (LoudnessParams) -> Unit) {
    MochyEffectCard(
        picture = { MochyLoudnessPicture(loudness) },
        header = { MochyLabToggleRow("Loudness & Limiter", checked = loudness.enabled, onCheckedChange = { onUpdate(loudness.copy(enabled = it)) }) },
        expanded = loudness.enabled,
        options = {
            val selected = when {
                loudness.boostDb == 2f && loudness.compression == 0.15f -> "gentle"
                loudness.boostDb == 4f && loudness.compression == 0.3f -> "punchy"
                loudness.boostDb == 3f && loudness.compression == 0.85f -> "night"
                loudness.boostDb == 9f && loudness.compression == 0.5f -> "max"
                else -> null
            }
            MochyLabChips(listOf(MochyLabChip("gentle", "Gentle"), MochyLabChip("punchy", "Punchy"), MochyLabChip("night", "Night"), MochyLabChip("max", "Max")), selected) { key ->
                val (boost, comp) = when (key) { "gentle" -> 2f to 0.15f; "night" -> 3f to 0.85f; "max" -> 9f to 0.5f; else -> 4f to 0.3f }
                onUpdate(loudness.copy(boostDb = boost, compression = comp))
            }
            Spacer(Modifier.height(10.dp))
            MochyLabPanel {
                MochyLabSlider("Boost", "+${String.format("%.1f", loudness.boostDb)} dB", loudness.boostDb, { onUpdate(loudness.copy(boostDb = (it * 2).roundToInt() / 2f)) }, 0f..12f)
                MochyLabSlider("Compression", pct(loudness.compression), loudness.compression, { onUpdate(loudness.copy(compression = (it * 100).roundToInt() / 100f)) }, 0f..1f)
            }
        },
    )
}

@Composable
private fun MochyLoudnessPicture(settings: LoudnessParams) {
    val on by animateFloatAsState(if (settings.enabled) 1f else 0f, tween(400), label = "ldOn")
    val clock = rememberLabClock(running = true)
    Canvas(Modifier.fillMaxSize()) {
        val t = clock.value; val w = size.width; val h = size.height; val top = 16.dp.toPx(); val bottom = h - 14.dp.toPx()
        fun yOf(db: Float) = bottom - ((db + 42f) / 42f).coerceIn(0f, 1f) * (bottom - top)
        val ceiling = yOf(-0.5f); val compression = settings.compression; val threshold = -10f - 24f * compression
        val slope = 1f - 1f / (1f + 3f * compression); val makeup = if (compression > 0f) -threshold * slope * 0.5f else 0f
        val n = 48; val barW = (w - 24.dp.toPx()) / n; val mid = (top + bottom) / 2f
        for (k in 0 until n) {
            val phase = t * 2.1f + k * 0.24f
            val v = (0.18f + 0.13f * sin(phase) + 0.1f * sin(phase * 2.3f + 1f) + 0.06f * sin(phase * 4.7f)).coerceIn(0.01f, 1.2f)
            val inDb = 20f * log10(max(v, 1e-4f))
            val reduced = if (inDb > threshold) (threshold - inDb) * slope else 0f
            val outDb = (inDb + (settings.boostDb + makeup + reduced) * on).coerceAtMost(-0.5f)
            val x = 12.dp.toPx() + k * barW
            val inHalf = (bottom - yOf(min(inDb, 0f))) / 2f; val outHalf = (bottom - yOf(outDb)) / 2f
            drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(x, mid - inHalf), Size(barW * 0.62f, inHalf * 2), CornerRadius(barW * 0.3f))
            drawRoundRect(if (on > 0.5f && outDb >= -0.6f) Color.White else Color.White.copy(alpha = 0.72f), Offset(x, mid - outHalf), Size(barW * 0.62f, outHalf * 2), CornerRadius(barW * 0.3f))
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())); val half = (bottom - ceiling) / 2f
        drawLine(Color.White.copy(alpha = 0.3f * on + 0.08f), Offset(10.dp.toPx(), mid - half), Offset(w - 10.dp.toPx(), mid - half), 1.dp.toPx(), pathEffect = dash)
        drawLine(Color.White.copy(alpha = 0.3f * on + 0.08f), Offset(10.dp.toPx(), mid + half), Offset(w - 10.dp.toPx(), mid + half), 1.dp.toPx(), pathEffect = dash)
    }
}

@Composable
private fun MochySpatialCard(spatial: SpatialParams, onUpdate: (SpatialParams) -> Unit) {
    MochyEffectCard(
        picture = { MochySpatialPicture(spatial) },
        header = { MochyLabToggleRow("Spatial Audio", checked = spatial.enabled, onCheckedChange = { onUpdate(spatial.copy(enabled = it)) }) },
        expanded = spatial.enabled,
        options = {
            MochyLabSegmented(listOf("Crossfeed", "Virtual Speakers"), if (spatial.mode == SpatialMode.Crossfeed) 0 else 1) { idx ->
                onUpdate(spatial.copy(mode = if (idx == 0) SpatialMode.Crossfeed else SpatialMode.Speakers))
            }
            Spacer(Modifier.height(10.dp))
            if (spatial.mode == SpatialMode.Crossfeed) {
                val sel = when { spatial.cutoffHz == 700f && spatial.feedDb == 4.5f -> "light"; spatial.cutoffHz == 700f && spatial.feedDb == 6f -> "natural"; spatial.cutoffHz == 650f && spatial.feedDb == 9.5f -> "strong"; else -> null }
                MochyLabChips(listOf(MochyLabChip("light", "Light"), MochyLabChip("natural", "Natural"), MochyLabChip("strong", "Strong")), sel) { key ->
                    when (key) { "light" -> onUpdate(spatial.copy(cutoffHz = 700f, feedDb = 4.5f)); "strong" -> onUpdate(spatial.copy(cutoffHz = 650f, feedDb = 9.5f)); else -> onUpdate(spatial.copy(cutoffHz = 700f, feedDb = 6f)) }
                }
                Spacer(Modifier.height(10.dp))
                MochyLabPanel {
                    MochyLabSlider("Head Shadow", "${spatial.cutoffHz.roundToInt()} Hz", spatial.cutoffHz, { onUpdate(spatial.copy(cutoffHz = (it / 10).roundToInt() * 10f)) }, 300f..1500f)
                    MochyLabSlider("Crossfeed", "−${String.format("%.1f", spatial.feedDb)} dB", 16f - spatial.feedDb, { onUpdate(spatial.copy(feedDb = ((16f - it) * 2).roundToInt() / 2f)) }, 1f..15f)
                    MochyLabSlider("Amount", pct(spatial.amount), spatial.amount, { onUpdate(spatial.copy(amount = it)) }, 0f..1f)
                }
            } else {
                MochyLabPanel {
                    MochyLabSlider("Speaker Angle", "±${spatial.speakerAngle.roundToInt()}°", spatial.speakerAngle, { onUpdate(spatial.copy(speakerAngle = it.roundToInt().toFloat())) }, 10f..90f)
                    MochyLabSlider("Amount", pct(spatial.amount), spatial.amount, { onUpdate(spatial.copy(amount = it)) }, 0f..1f)
                }
            }
        },
    )
}

@Composable
private fun MochySpatialPicture(settings: SpatialParams) {
    val on by animateFloatAsState(if (settings.enabled) settings.amount else 0f, tween(400), label = "spOn")
    val speakers by animateFloatAsState(if (settings.mode == SpatialMode.Speakers) 1f else 0f, tween(500), label = "spMode")
    val angle by animateFloatAsState(settings.speakerAngle, spring(0.8f, 140f), label = "spAng")
    val feed by animateFloatAsState(settings.feedDb, tween(300), label = "spFeed")
    val clock = rememberLabClock(running = true)
    Canvas(Modifier.fillMaxSize()) {
        val t = clock.value; val w = size.width; val h = size.height; val head = Offset(w / 2f, h * 0.66f); val r = 17.dp.toPx()
        val earL = Offset(head.x - r, head.y); val earR = Offset(head.x + r, head.y)
        drawCircle(Color.White.copy(alpha = 0.9f), r, head, style = Stroke(1.6.dp.toPx()))
        drawPath(Path().apply { moveTo(head.x - 4.dp.toPx(), head.y - r + 1.dp.toPx()); lineTo(head.x, head.y - r - 6.dp.toPx()); lineTo(head.x + 4.dp.toPx(), head.y - r + 1.dp.toPx()) }, Color.White.copy(alpha = 0.9f), style = Stroke(1.6.dp.toPx()))
        drawCircle(Color.White, 3.dp.toPx(), earL); drawCircle(Color.White, 3.dp.toPx(), earR)
        val inside = 1f - on
        if (inside > 0.01f) {
            drawCircle(Color(0xFF6BBAF2).copy(alpha = 0.7f * inside), 5.dp.toPx(), Offset(head.x - r * 0.45f, head.y))
            drawCircle(Color(0xFFF28BA8).copy(alpha = 0.7f * inside), 5.dp.toPx(), Offset(head.x + r * 0.45f, head.y))
        }
        val ring = min(w * 0.36f, h * 0.55f); val crossfeedAmount = on * (1f - speakers); val speakerAmount = on * speakers
        val rad = Math.toRadians(angle.toDouble())
        val spL = Offset(head.x - (sin(rad) * ring).toFloat(), head.y - (cos(rad) * ring).toFloat())
        val spR = Offset(head.x + (sin(rad) * ring).toFloat(), head.y - (cos(rad) * ring).toFloat())
        if (speakerAmount > 0.01f) {
            listOf(spL to Color(0xFF6BBAF2), spR to Color(0xFFF28BA8)).forEachIndexed { side, (sp, color) ->
                drawFlowDots(sp, if (side == 0) earL else earR, color.copy(alpha = 0.8f * speakerAmount), t, 1f)
                drawFlowDots(sp, if (side == 0) earR else earL, color.copy(alpha = 0.32f * speakerAmount), t - 0.08f, 0.6f)
                drawRoundRect(color.copy(alpha = speakerAmount), Offset(sp.x - 6.dp.toPx(), sp.y - 8.dp.toPx()), Size(12.dp.toPx(), 16.dp.toPx()), CornerRadius(3.dp.toPx()))
            }
        }
        if (crossfeedAmount > 0.01f) {
            val strength = (1f - (feed - 1f) / 14f).coerceIn(0.2f, 1f); val lift = r * 2.4f
            listOf(earL to earR to Color(0xFF6BBAF2), earR to earL to Color(0xFFF28BA8)).forEach { (pair, color) ->
                val (from, to) = pair
                val path = Path().apply { moveTo(from.x, from.y - 4.dp.toPx()); cubicTo(from.x, from.y - lift, to.x, to.y - lift, to.x, to.y - 4.dp.toPx()) }
                drawPath(path, color.copy(alpha = 0.55f * crossfeedAmount * strength), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()), -t * 40.dp.toPx())))
            }
            drawCircle(Color(0xFF6BBAF2).copy(alpha = 0.8f * crossfeedAmount), 5.dp.toPx(), Offset(earL.x - 10.dp.toPx(), earL.y))
            drawCircle(Color(0xFFF28BA8).copy(alpha = 0.8f * crossfeedAmount), 5.dp.toPx(), Offset(earR.x + 10.dp.toPx(), earR.y))
        }
    }
}

private fun DrawScope.drawFlowDots(from: Offset, to: Offset, color: Color, t: Float, weight: Float) {
    drawLine(color.copy(alpha = color.alpha * 0.35f), from, to, 1.2.dp.toPx() * weight)
    for (k in 0 until 3) {
        val p = ((t * 0.9f + k / 3f) % 1f)
        drawCircle(color, 2.2.dp.toPx() * weight, Offset(from.x + (to.x - from.x) * p, from.y + (to.y - from.y) * p))
    }
}

@Composable
private fun MochyAtmosCard(spatial: SpatialParams, onUpdate: (SpatialParams) -> Unit) {
    val context = LocalContext.current
    val spatializerLabel = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                when { !am.spatializer.isAvailable -> "Unavailable"; am.spatializer.isEnabled -> "Active"; else -> "Off" }
            }.getOrDefault("Unknown")
        } else "Android 12L+"
    }
    MochyEffectCard(
        picture = { MochyAtmosPicture(enabled = spatial.surround) },
        header = { MochyLabToggleRow("Dolby Atmos Surround", checked = spatial.surround, onCheckedChange = { onUpdate(spatial.copy(surround = it)) }) },
        expanded = false,
        options = {},
        footer = {
            Text("Renders 5.1 / 7.1 surround channels directly to headphones through Beryl spatial binaural engine.", fontSize = 12.sp, lineHeight = 16.sp, color = MochyLabColors.Secondary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp))
            Spacer(Modifier.height(6.dp))
            Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column {
                    Text("DSP ENGINE", fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.sp, color = MochyLabColors.Faint)
                    Text("Beryl 32-bit", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MochyLabColors.Secondary)
                }
                Column {
                    Text("SPATIALIZER", fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.sp, color = MochyLabColors.Faint)
                    Text(spatializerLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MochyLabColors.Secondary)
                }
            }
        },
    )
}

@Composable
private fun MochyAtmosPicture(enabled: Boolean) {
    val on by animateFloatAsState(if (enabled) 1f else 0f, tween(500), label = "atOn")
    val clock = rememberLabClock(running = true)
    Canvas(Modifier.fillMaxSize()) {
        val t = clock.value; val w = size.width; val h = size.height; val c = Offset(w / 2f, h * 0.74f)
        val rx = w * 0.36f; val ry = h * 0.2f; val dome = h * 0.56f; val line = Color.White.copy(alpha = 0.12f + 0.2f * on)
        drawOval(line, Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2), style = Stroke(1.dp.toPx()))
        val domePath = Path().apply { moveTo(c.x - rx, c.y); cubicTo(c.x - rx, c.y - dome * 1.3f, c.x + rx, c.y - dome * 1.3f, c.x + rx, c.y) }
        drawPath(domePath, line.copy(alpha = line.alpha * on), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))))
        listOf(-30f, 30f, 0f, -110f, 110f, -150f, 150f).forEach { az ->
            val a = Math.toRadians(az.toDouble() - 90)
            drawCircle(Color.White.copy(alpha = 0.25f + 0.45f * on), 2.6.dp.toPx(), Offset(c.x + (cos(a) * rx).toFloat(), c.y + (sin(a) * ry).toFloat()))
        }
        if (on > 0.01f) {
            listOf(-45f, 45f, -135f, 135f).forEach { az ->
                val a = Math.toRadians(az.toDouble() - 90)
                drawCircle(Color.White.copy(alpha = 0.55f * on), 2.6.dp.toPx(), Offset(c.x + (cos(a) * rx * 0.62f).toFloat(), c.y + (sin(a) * ry * 0.62f).toFloat() - dome * 0.72f))
            }
        }
        drawCircle(Color.White.copy(alpha = 0.9f), 9.dp.toPx(), Offset(c.x, c.y - 4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
        listOf(Color(0xFF6BBAF2), Color(0xFFF28BA8), Color(0xFF8FD98B)).forEachIndexed { k, color ->
            val speed = 0.35f + k * 0.17f; val phase = t * speed + k * 2.1f
            val height = (0.25f + 0.5f * (0.5f + 0.5f * sin(phase * 1.3f + k))) * dome * on
            val x = c.x + cos(phase) * rx * 0.82f * (0.35f + 0.65f * on); val depth = sin(phase)
            val y = c.y + depth * ry * 0.82f * on - height - 4.dp.toPx() * (1f - on); val scale = 1f + 0.35f * depth * on
            drawCircle(color.copy(alpha = 0.28f), 9.dp.toPx() * scale, Offset(x, y))
            drawCircle(color, 4.dp.toPx() * scale, Offset(x, y))
            if (on > 0.01f) drawLine(color.copy(alpha = 0.35f * on), Offset(x, y), Offset(c.x, c.y - 4.dp.toPx()), 1.dp.toPx())
        }
    }
}
