package com.music.bitchord.playback.mochy

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class TrackLevel(
    @Volatile var boostDb: Float = 0f,
)

data class StageStub(
    val enabled: Boolean = false,
)

data class MochyFxPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val eightD: EightDParams = EightDParams(),
    val reverb: ReverbParams = ReverbParams(),
    val spatial: SpatialParams = SpatialParams(),
    val loudness: LoudnessParams = LoudnessParams(),
)

/**
 * Ported Mochy Music Audio Lab DSP engine state & service facade.
 * Feeds live lock-free volatile params directly into EightDAudioProcessor,
 * MochySpatialAudioProcessor, ReverbAudioProcessor, and LoudnessAudioProcessor.
 */
object AudioFxService {
    private const val PREFS = "mochy_audio_lab_v1"

    @Volatile var eq: MochyEqState = MochyEqState()
    @Volatile var eqVersion: Int = 0
    @Volatile var eightD: EightDParams = EightDParams()
    @Volatile var reverb: ReverbParams = ReverbParams()
    @Volatile var spatial: SpatialParams = SpatialParams()
    @Volatile var loudness: LoudnessParams = LoudnessParams()
    @Volatile var normalize: Boolean = false
    @Volatile var loudnessReductionDb: Float = 0f
    @Volatile var stage: StageStub = StageStub(false)

    private val _eqFlow = MutableStateFlow(eq)
    val eqFlow = _eqFlow.asStateFlow()

    private val _eightDFlow = MutableStateFlow(eightD)
    val eightDFlow = _eightDFlow.asStateFlow()

    private val _reverbFlow = MutableStateFlow(reverb)
    val reverbFlow = _reverbFlow.asStateFlow()

    private val _spatialFlow = MutableStateFlow(spatial)
    val spatialFlow = _spatialFlow.asStateFlow()

    private val _loudnessFlow = MutableStateFlow(loudness)
    val loudnessFlow = _loudnessFlow.asStateFlow()

    private val _activePresetId = MutableStateFlow("flat")
    val activePresetId = _activePresetId.asStateFlow()

    val presets: List<MochyFxPreset> = listOf(
        MochyFxPreset(
            id = "flat",
            name = "Flat",
            subtitle = "Pure bypass",
        ),
        MochyFxPreset(
            id = "studio_warm",
            name = "Studio Warm",
            subtitle = "Subtle room & crossfeed",
            reverb = ReverbParams(enabled = true, mix = 0.22f, roomSize = 0.42f, damping = 0.58f, wet = 0.42f, width = 0.85f, preDelayMs = 14f),
            spatial = SpatialParams(enabled = true, mode = SpatialMode.Crossfeed, cutoffHz = 700f, feedDb = 4.5f, amount = 0.55f),
            loudness = LoudnessParams(enabled = true, boostDb = 2.0f, compression = 0.18f),
        ),
        MochyFxPreset(
            id = "concert_hall",
            name = "Concert Hall",
            subtitle = "Wide lush acoustic space",
            reverb = ReverbParams(enabled = true, mix = 0.52f, roomSize = 0.78f, damping = 0.35f, wet = 0.72f, width = 1.0f, preDelayMs = 26f),
            spatial = SpatialParams(enabled = true, mode = SpatialMode.Speakers, amount = 0.65f),
        ),
        MochyFxPreset(
            id = "8d_immersive",
            name = "8D Immersive",
            subtitle = "360° binaural orbit",
            eightD = EightDParams(enabled = true, rotationSpeedHz = 0.16f, depth = 0.88f, reverbLevel = 0.42f),
            reverb = ReverbParams(enabled = true, mix = 0.28f, roomSize = 0.55f, damping = 0.48f, wet = 0.50f, width = 1.0f, preDelayMs = 10f),
        ),
        MochyFxPreset(
            id = "headphone_crossfeed",
            name = "Crossfeed",
            subtitle = "Natural headphone imaging",
            spatial = SpatialParams(enabled = true, mode = SpatialMode.Crossfeed, cutoffHz = 750f, feedDb = 5.0f, amount = 0.82f),
        ),
        MochyFxPreset(
            id = "3d_speakers",
            name = "3D Speakers",
            subtitle = "Wide out-of-head stage",
            spatial = SpatialParams(enabled = true, mode = SpatialMode.Speakers, amount = 0.90f),
            loudness = LoudnessParams(enabled = true, boostDb = 1.8f, compression = 0.15f),
        ),
        MochyFxPreset(
            id = "club_loudness",
            name = "Loudness+",
            subtitle = "Punchy dynamics & limiter",
            loudness = LoudnessParams(enabled = true, boostDb = 5.5f, compression = 0.48f),
            reverb = ReverbParams(enabled = true, mix = 0.14f, roomSize = 0.32f, damping = 0.62f, wet = 0.35f, width = 0.9f, preDelayMs = 8f),
        ),
    )

    @Volatile private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        eightD = EightDParams(
            enabled = sp.getBoolean("8d_en", false),
            rotationSpeedHz = sp.getFloat("8d_spd", 0.15f),
            depth = sp.getFloat("8d_dep", 0.85f),
            reverbLevel = sp.getFloat("8d_rev", 0.40f),
        )
        reverb = ReverbParams(
            enabled = sp.getBoolean("rev_en", false),
            mix = sp.getFloat("rev_mix", 0.50f),
            roomSize = sp.getFloat("rev_room", 0.55f),
            damping = sp.getFloat("rev_damp", 0.45f),
            wet = sp.getFloat("rev_wet", 0.60f),
            width = sp.getFloat("rev_wid", 1.0f),
            preDelayMs = sp.getFloat("rev_pre", 12f),
        )
        spatial = SpatialParams(
            enabled = sp.getBoolean("sp_en", false),
            mode = if (sp.getString("sp_mode", "Crossfeed") == "Speakers") SpatialMode.Speakers else SpatialMode.Crossfeed,
            cutoffHz = sp.getFloat("sp_cut", 700f),
            feedDb = sp.getFloat("sp_feed", 4.5f),
            amount = sp.getFloat("sp_amt", 0.70f),
        )
        loudness = LoudnessParams(
            enabled = sp.getBoolean("ld_en", false),
            boostDb = sp.getFloat("ld_db", 4.0f),
            compression = sp.getFloat("ld_cmp", 0.30f),
        )
        _activePresetId.value = sp.getString("preset", "flat") ?: "flat"
        val eqEn = sp.getBoolean("eq_en", false)
        val eqPreset = sp.getString("eq_preset", "flat") ?: "flat"
        val loadedBands = MochyEqState.DefaultBands.mapIndexed { idx, b ->
            b.copy(gain = sp.getFloat("eq_g_$idx", 0f).toDouble())
        }
        eq = MochyEqState(enabled = eqEn, presetId = eqPreset, bands = loadedBands)
        eqVersion++
        _eqFlow.value = eq
        _eightDFlow.value = eightD
        _reverbFlow.value = reverb
        _spatialFlow.value = spatial
        _loudnessFlow.value = loudness
    }

    fun updateEq(context: Context, state: MochyEqState) {
        eq = state
        eqVersion++
        _eqFlow.value = state
        val ed = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("eq_en", state.enabled)
            .putString("eq_preset", state.presetId)
        state.bands.forEachIndexed { idx, b -> ed.putFloat("eq_g_$idx", b.gain.toFloat()) }
        ed.apply()
    }

    fun updateEightD(context: Context, p: EightDParams) {
        eightD = p
        _eightDFlow.value = p
        _activePresetId.value = "custom"
        persist(context)
    }

    fun updateReverb(context: Context, p: ReverbParams) {
        reverb = p
        _reverbFlow.value = p
        _activePresetId.value = "custom"
        persist(context)
    }

    fun updateSpatial(context: Context, p: SpatialParams) {
        spatial = p
        _spatialFlow.value = p
        _activePresetId.value = "custom"
        persist(context)
    }

    fun updateLoudness(context: Context, p: LoudnessParams) {
        loudness = p
        _loudnessFlow.value = p
        _activePresetId.value = "custom"
        persist(context)
    }

    fun applyPreset(context: Context, preset: MochyFxPreset) {
        eightD = preset.eightD
        reverb = preset.reverb
        spatial = preset.spatial
        loudness = preset.loudness
        _eightDFlow.value = eightD
        _reverbFlow.value = reverb
        _spatialFlow.value = spatial
        _loudnessFlow.value = loudness
        _activePresetId.value = preset.id
        persist(context)
    }

    fun activeEffectCount(): Int {
        var c = 0
        if (eightD.enabled) c++
        if (spatial.enabled) c++
        if (reverb.enabled) c++
        if (loudness.enabled) c++
        return c
    }

    private fun persist(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("8d_en", eightD.enabled)
            .putFloat("8d_spd", eightD.rotationSpeedHz)
            .putFloat("8d_dep", eightD.depth)
            .putFloat("8d_rev", eightD.reverbLevel)
            .putBoolean("rev_en", reverb.enabled)
            .putFloat("rev_mix", reverb.mix)
            .putFloat("rev_room", reverb.roomSize)
            .putFloat("rev_damp", reverb.damping)
            .putFloat("rev_wet", reverb.wet)
            .putFloat("rev_wid", reverb.width)
            .putFloat("rev_pre", reverb.preDelayMs)
            .putBoolean("sp_en", spatial.enabled)
            .putString("sp_mode", spatial.mode.name)
            .putFloat("sp_cut", spatial.cutoffHz)
            .putFloat("sp_feed", spatial.feedDb)
            .putFloat("sp_amt", spatial.amount)
            .putBoolean("ld_en", loudness.enabled)
            .putFloat("ld_db", loudness.boostDb)
            .putFloat("ld_cmp", loudness.compression)
            .putString("preset", _activePresetId.value)
            .apply()
    }
}
