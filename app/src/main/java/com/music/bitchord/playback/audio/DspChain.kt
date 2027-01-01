package com.music.bitchord.playback.audio

import android.util.Log
import com.music.bitchord.BuildConfig
import com.music.bitchord.playback.EqualizerProcessor
import com.music.bitchord.playback.KaraokeProcessor
import com.music.bitchord.playback.LoudnessProcessor
import com.music.bitchord.playback.SpatialAudioProcessor
import com.music.bitchord.playback.TransitionFilterProcessor
import com.auvalys.music.feature.sound.AuvalysSoundStyleStore
import com.auvalys.music.feature.sound.dsp.ColourStage

/**
 * Composite DSP chain executing BitChord's custom audio processors in their canonical sequence:
 *
 * AudioBlock(Float32) -> SpatialAudioProcessor -> EqualizerProcessor
 *   -> TransitionFilterProcessor
 *   -> LoudnessProcessor -> AudioBlock(Float32)
 */
class DspChain(
    val spatial: SpatialAudioProcessor = SpatialAudioProcessor(),
    val equalizer: EqualizerProcessor = EqualizerProcessor(),
    val transition: TransitionFilterProcessor = TransitionFilterProcessor(),
    val loudness: LoudnessProcessor = LoudnessProcessor(),
    val karaoke: KaraokeProcessor = KaraokeProcessor(),
) : FloatAudioProcessor {

    private val colourStage: ColourStage = ColourStage()
    private var currentSampleRate: Int = 0
    private var processCounter: Long = 0L

    override fun configure(sampleRate: Int, channelCount: Int) {
        this.currentSampleRate = sampleRate
        karaoke.configure(sampleRate, channelCount)
        spatial.configure(sampleRate, channelCount)
        equalizer.configure(sampleRate, channelCount)
        transition.configure(sampleRate, channelCount)
        colourStage.configure(sampleRate, channelCount)
        loudness.configure(sampleRate, channelCount)
    }

    /** A new track has begun gaplessly on this sink; see [LoudnessProcessor.onStreamBoundary]. */
    fun onStreamBoundary() {
        karaoke.onStreamBoundary()
        loudness.onStreamBoundary()
    }

    override fun process(block: AudioBlock) {
        if (block.frameCount == 0) return

        if (BuildConfig.DEBUG) {
            processCounter++
            if (processCounter == 1L || processCounter % 500L == 0L) {
                try {
                    val count = processCounter
                    val frames = block.frameCount
                    val sr = currentSampleRate
                    val spatialOn = spatial.enabled
                    val eqOn = equalizer.isEnabled
                    val transitionOn = transition.isFiltering
                    Log.d(
                        TAG,
                        "process() #$count frames=$frames sr=$sr " +
                            "spatial=$spatialOn eq=$eqOn transition=$transitionOn",
                    )
                } catch (_: Throwable) {
                }
            }
        }

        karaoke.process(block)
        spatial.process(block)
        equalizer.process(block)
        val st = AuvalysSoundStyleStore.style.value
        colourStage.setTargets(st.reverb, st.lofi, st.pan8d)
        colourStage.process(block.samples, block.frameCount)
        transition.process(block)
        loudness.holdLimiter = equalizer.isShaping || spatial.enabled || !colourStage.idle
        loudness.process(block)
    }

    @Suppress("DEPRECATION")
    override fun flush() {
        karaoke.flush()
        spatial.flush()
        equalizer.flush()
        transition.flush()
        colourStage.reset()
        loudness.flush()
    }

    override fun reset() {
        processCounter = 0L
        karaoke.reset()
        spatial.reset()
        equalizer.reset()
        transition.reset()
        colourStage.reset()
        loudness.reset()
    }

    companion object {
        private const val TAG = "DspChain"
    }
}
