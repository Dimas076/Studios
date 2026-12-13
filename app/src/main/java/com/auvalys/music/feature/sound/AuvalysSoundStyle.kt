package com.auvalys.music.feature.sound

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Authentic Auvalys Sound Style presets (speed + pitch + ColourStage DSP: reverb, lo-fi, 8D).
 */
enum class AuvalysSoundStyle(
    val label: String,
    val description: String,
    val speed: Float,
    val reverb: Float,
    val lofi: Boolean,
    val pan8d: Boolean,
) {
    NORMAL("Normal", "Original sound", 1.00f, 0f, false, false),
    SPED_UP("Sped up", "Faster and higher", 1.25f, 0f, false, false),
    SLOWED_REVERB("Slowed + reverb", "Slower and lower, with echo", 0.85f, 1.0f, false, false),
    NIGHTCORE("Nightcore", "Much faster and higher", 1.40f, 0f, false, false),
    LOFI("Lo-fi", "Warm, soft, a little slower", 0.94f, 0.45f, true, false),
    EIGHT_D("8D", "Sound circles your head. Use headphones.", 1.00f, 0.35f, false, true),
    CONCERT("Concert", "Sounds like a big hall", 1.00f, 0.75f, false, false),
    ;

    val pitch: Float get() = speed
    val colours: Boolean get() = reverb > 0f || lofi || pan8d
}

object AuvalysSoundStyleStore {
    private const val PREFS = "auvalys_sound_style"
    private const val KEY_STYLE = "style"
    private const val KEY_PITCH = "pitch_semitones"

    val style = MutableStateFlow(AuvalysSoundStyle.NORMAL)
    val pitchSemitones = MutableStateFlow(0)
    val showStyleSheet = MutableStateFlow(false)
    val showTempoPitchSheet = MutableStateFlow(false)

    @Volatile private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = p.getString(KEY_STYLE, AuvalysSoundStyle.NORMAL.name)
        style.value = AuvalysSoundStyle.entries.firstOrNull { it.name == saved } ?: AuvalysSoundStyle.NORMAL
        pitchSemitones.value = p.getInt(KEY_PITCH, 0).coerceIn(-12, 12)
    }

    fun setStyle(context: Context, next: AuvalysSoundStyle) {
        style.value = next
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STYLE, next.name).apply()
    }

    fun setPitchSemitones(context: Context, semitones: Int) {
        val clamped = semitones.coerceIn(-12, 12)
        pitchSemitones.value = clamped
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_PITCH, clamped).apply()
    }


    fun effectiveSpeed(baseSpeed: Float): Float {
        val s = style.value
        return if (s != AuvalysSoundStyle.NORMAL) s.speed else baseSpeed.coerceIn(0.25f, 2.0f)
    }

    fun effectivePitch(): Float {
        val s = style.value
        if (s != AuvalysSoundStyle.NORMAL) return s.pitch
        val semi = pitchSemitones.value
        if (semi == 0) return 1.0f
        return 2.0.pow(semi / 12.0).toFloat().coerceIn(0.5f, 2.0f)
    }

    fun openSystemEqualizer(context: Context): Boolean {
        return runCatching {
            val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuvalysSoundStyleSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val current by AuvalysSoundStyleStore.style.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF101012),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Sound style", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Sped up, slowed + reverb, lo-fi, 8D & more", fontSize = 12.sp, color = Color(0xFF9A9AA2))
                }
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))

            AuvalysSoundStyle.entries.forEach { preset ->
                val selected = preset == current
                val bg by animateColorAsState(
                    targetValue = if (selected) Color.White else Color(0xFF1A1A1E),
                    animationSpec = tween(180),
                    label = "soundStyleBg",
                )
                val titleCol by animateColorAsState(
                    targetValue = if (selected) Color.Black else Color.White,
                    animationSpec = tween(180),
                    label = "soundStyleTitle",
                )
                val descCol by animateColorAsState(
                    targetValue = if (selected) Color.Black.copy(alpha = 0.65f) else Color(0xFF9A9AA2),
                    animationSpec = tween(180),
                    label = "soundStyleDesc",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(bg)
                        .clickable {
                            AuvalysSoundStyleStore.setStyle(context, preset)
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.label, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = titleCol)
                        Text(preset.description, fontSize = 12.sp, color = descCol)
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuvalysTempoPitchSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val speed by AppSettings.playbackSpeed.collectAsStateWithLifecycle()
    val pitch by AuvalysSoundStyleStore.pitchSemitones.collectAsStateWithLifecycle()
    val style by AuvalysSoundStyleStore.style.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF101012),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tempo and pitch", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1C1C20))
                        .clickable {
                            AppSettings.setPlaybackSpeed(1.0f)
                            AuvalysSoundStyleStore.setPitchSemitones(context, 0)
                            if (style != AuvalysSoundStyle.NORMAL) {
                                AuvalysSoundStyleStore.setStyle(context, AuvalysSoundStyle.NORMAL)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Refresh, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                        Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }

            if (style != AuvalysSoundStyle.NORMAL) {
                Text(
                    "Sound style (${style.label}) is active. Adjusting tempo or pitch will switch style to Normal.",
                    fontSize = 12.sp,
                    color = Color(0xFF9A9AA2),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1A1A1E))
                    .padding(16.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tempo", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text("${String.format("%.2f", speed)}x", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Slider(
                    value = speed.coerceIn(0.5f, 2.0f),
                    onValueChange = { next ->
                        if (style != AuvalysSoundStyle.NORMAL) {
                            AuvalysSoundStyleStore.setStyle(context, AuvalysSoundStyle.NORMAL)
                        }
                        AppSettings.setPlaybackSpeed((next * 20f).roundToInt() / 20f)
                    },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                    ),
                )

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pitch", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    val sign = if (pitch > 0) "+" else ""
                    Text("${sign}${pitch} st", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Slider(
                    value = pitch.toFloat(),
                    onValueChange = { next ->
                        if (style != AuvalysSoundStyle.NORMAL) {
                            AuvalysSoundStyleStore.setStyle(context, AuvalysSoundStyle.NORMAL)
                        }
                        AuvalysSoundStyleStore.setPitchSemitones(context, next.roundToInt())
                    },
                    valueRange = -12f..12f,
                    steps = 23,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                    ),
                )
            }
        }
    }
}
