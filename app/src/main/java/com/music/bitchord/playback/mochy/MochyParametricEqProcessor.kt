package com.music.bitchord.playback.mochy

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.music.bitchord.rust.StudiosRustBridge
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class FilterType { PK, LSC, HSC, LPQ, HPQ }

data class ParametricEQBand(
    val frequency: Double,
    val gain: Double,
    val q: Double = 1.41,
    val filterType: FilterType = FilterType.PK,
    val enabled: Boolean = true,
)

data class MochyEqState(
    val enabled: Boolean = false,
    val presetId: String = "flat",
    val bands: List<ParametricEQBand> = DefaultBands,
) {
    companion object {
        val DefaultFrequencies = doubleArrayOf(32.0, 64.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
        val DefaultBands: List<ParametricEQBand> = DefaultFrequencies.mapIndexed { idx, f ->
            val type = when (idx) {
                0 -> FilterType.LSC
                DefaultFrequencies.lastIndex -> FilterType.HSC
                else -> FilterType.PK
            }
            ParametricEQBand(frequency = f, gain = 0.0, q = if (idx == 0 || idx == DefaultFrequencies.lastIndex) 0.71 else 1.41, filterType = type)
        }
    }
}

data class MochyEqPreset(
    val id: String,
    val name: String,
    val gains: DoubleArray,
) {
    fun toBands(): List<ParametricEQBand> = MochyEqState.DefaultBands.mapIndexed { i, b ->
        b.copy(gain = gains.getOrElse(i) { 0.0 })
    }
}

object MochyEqPresets {
    val All: List<MochyEqPreset> = listOf(
        MochyEqPreset("flat", "Flat", doubleArrayOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)),
        MochyEqPreset("bass_boost", "Bass Boost", doubleArrayOf(6.0, 5.0, 3.5, 1.5, 0.0, 0.0, 0.5, 1.0, 1.5, 1.0)),
        MochyEqPreset("vocal", "Vocal", doubleArrayOf(-2.0, -1.5, -0.5, 1.0, 3.0, 4.5, 3.5, 2.0, 0.5, -0.5)),
        MochyEqPreset("studio", "Studio Warm", doubleArrayOf(2.5, 2.0, 1.0, 0.5, 0.0, 0.5, 1.0, 1.5, 2.0, 1.5)),
        MochyEqPreset("pop", "Pop", doubleArrayOf(-1.0, 1.5, 3.0, 3.5, 2.0, 0.0, -1.0, 1.5, 2.5, 3.0)),
        MochyEqPreset("rock", "Rock", doubleArrayOf(4.5, 3.5, 2.0, 0.5, -1.0, -0.5, 1.5, 3.5, 4.5, 4.0)),
        MochyEqPreset("electronic", "Electronic", doubleArrayOf(5.5, 4.5, 2.0, 0.0, -1.5, 1.0, 2.5, 3.5, 4.5, 5.0)),
        MochyEqPreset("acoustic", "Acoustic", doubleArrayOf(2.0, 1.5, 1.0, 0.5, 1.5, 2.0, 2.5, 3.0, 2.5, 1.5)),
        MochyEqPreset("treble", "Treble Boost", doubleArrayOf(-1.0, -0.5, 0.0, 0.0, 0.5, 1.5, 3.0, 4.5, 5.5, 6.0)),
        MochyEqPreset("late_night", "Late Night", doubleArrayOf(3.0, 2.5, 1.0, 0.0, 0.5, 1.0, 0.0, -1.5, -2.5, -3.0)),
    )
}

/** RBJ cookbook biquads shared by the audio thread and Mochy's EQ response graph. */
object MochyBiquad {
    const val Stride = 5

    fun coefficients(band: ParametricEQBand, sampleRate: Int, out: DoubleArray, offset: Int = 0) {
        val nyquistSafe = band.frequency.coerceIn(10.0, sampleRate * 0.49)
        val omega = 2.0 * PI * nyquistSafe / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val q = band.q.coerceIn(0.05, 30.0)
        val alpha = sinW / (2.0 * q)
        val a = 10.0.pow(band.gain / 40.0)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double
        when (band.filterType) {
            FilterType.PK -> {
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosW
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosW
                a2 = 1.0 - alpha / a
            }
            FilterType.LSC -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1) - (a - 1) * cosW + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1) - (a + 1) * cosW)
                b2 = a * ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha)
                a0 = (a + 1) + (a - 1) * cosW + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1) + (a + 1) * cosW)
                a2 = (a + 1) + (a - 1) * cosW - twoSqrtAAlpha
            }
            FilterType.HSC -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1) + (a - 1) * cosW + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1) + (a + 1) * cosW)
                b2 = a * ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha)
                a0 = (a + 1) - (a - 1) * cosW + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1) - (a + 1) * cosW)
                a2 = (a + 1) - (a - 1) * cosW - twoSqrtAAlpha
            }
            FilterType.LPQ -> {
                b0 = (1.0 - cosW) / 2.0
                b1 = 1.0 - cosW
                b2 = (1.0 - cosW) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW
                a2 = 1.0 - alpha
            }
            FilterType.HPQ -> {
                b0 = (1.0 + cosW) / 2.0
                b1 = -(1.0 + cosW)
                b2 = (1.0 + cosW) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW
                a2 = 1.0 - alpha
            }
        }
        out[offset] = b0 / a0
        out[offset + 1] = b1 / a0
        out[offset + 2] = b2 / a0
        out[offset + 3] = a1 / a0
        out[offset + 4] = a2 / a0
    }

    fun magnitudeDb(c: DoubleArray, offset: Int, cos1: Double, cos2: Double): Double {
        val b0 = c[offset]
        val b1 = c[offset + 1]
        val b2 = c[offset + 2]
        val a1 = c[offset + 3]
        val a2 = c[offset + 4]
        val num = b0 * b0 + b1 * b1 + b2 * b2 + 2.0 * (b0 * b1 + b1 * b2) * cos1 + 2.0 * b0 * b2 * cos2
        val den = 1.0 + a1 * a1 + a2 * a2 + 2.0 * (a1 + a1 * a2) * cos1 + 2.0 * a2 * cos2
        return 10.0 * log10(max(num, 1e-20) / max(den, 1e-20))
    }

    fun isAudible(band: ParametricEQBand): Boolean = band.enabled && abs(band.gain) >= 0.05
}

class MochyResponseCurve(val frequencies: DoubleArray, private val sampleRate: Int = 48_000) {
    private val cos1 = DoubleArray(frequencies.size) { cos(2.0 * PI * frequencies[it] / sampleRate) }
    private val cos2 = DoubleArray(frequencies.size) { cos(4.0 * PI * frequencies[it] / sampleRate) }
    private val scratch = DoubleArray(MochyBiquad.Stride)

    fun response(bands: List<ParametricEQBand>, into: DoubleArray = DoubleArray(frequencies.size)): DoubleArray {
        into.fill(0.0)
        bands.forEach { band ->
            if (MochyBiquad.isAudible(band)) {
                MochyBiquad.coefficients(band, sampleRate, scratch)
                for (i in frequencies.indices) into[i] += MochyBiquad.magnitudeDb(scratch, 0, cos1[i], cos2[i])
            }
        }
        return into
    }

    companion object {
        fun logSpaced(count: Int, from: Double = 20.0, to: Double = 20_000.0): DoubleArray {
            val lo = log10(from)
            val hi = log10(to)
            return DoubleArray(count) { 10.0.pow(lo + (hi - lo) * it / (count - 1)) }
        }
    }
}

/**
 * Real-time Mochy Parametric 10-Band Biquad Equalizer AudioProcessor with soft PeakLimiter.
 * Processes 16-bit PCM lock-free directly in ExoPlayer's audio pipeline.
 */
@UnstableApi
class MochyParametricEqProcessor(private val service: AudioFxService) : BaseAudioProcessor() {
    private var sampleRate = 0
    private var channels = 0
    private var builtVersion = -1
    private var coeffs = DoubleArray(0)
    private var bandCount = 0
    private var z1 = DoubleArray(0)
    private var z2 = DoubleArray(0)
    private var pcm = ShortArray(0)
    private var work = DoubleArray(0)
    private var preampLinear = 1.0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount !in 1..8) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        channels = inputAudioFormat.channelCount
        builtVersion = -1
        return inputAudioFormat
    }

    override fun onFlush() {
        z1.fill(0.0)
        z2.fill(0.0)
    }

    override fun onReset() {
        sampleRate = 0
        channels = 0
        builtVersion = -1
        z1 = DoubleArray(0)
        z2 = DoubleArray(0)
        pcm = ShortArray(0)
        work = DoubleArray(0)
    }

    private fun syncEq() {
        val ver = service.eqVersion
        if (ver == builtVersion) return
        builtVersion = ver
        val eq = service.eq
        if (!eq.enabled || sampleRate <= 0 || channels <= 0) {
            bandCount = 0
            return
        }
        val active = eq.bands.filter { MochyBiquad.isAudible(it) }
        bandCount = active.size
        if (bandCount == 0) return
        if (coeffs.size < bandCount * MochyBiquad.Stride) {
            coeffs = DoubleArray(bandCount * MochyBiquad.Stride)
        }
        val stateLen = bandCount * channels
        if (z1.size != stateLen) {
            z1 = DoubleArray(stateLen)
            z2 = DoubleArray(stateLen)
        }
        var maxBoost = 0.0
        active.forEachIndexed { idx, band ->
            MochyBiquad.coefficients(band, sampleRate, coeffs, idx * MochyBiquad.Stride)
            if (band.gain > maxBoost) maxBoost = band.gain
        }
        // Subtle headroom attenuation prevents harsh digital clipping on high boosts
        preampLinear = if (maxBoost > 1.0) 10.0.pow((-maxBoost * 0.45) / 20.0) else 1.0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val bytes = inputBuffer.remaining()
        if (bytes == 0) return
        if (LiveAudioSpectrum.isActive && channels > 0) {
            LiveAudioSpectrum.feedPcm16(inputBuffer, sampleRate, channels)
        }
        syncEq()
        val out = replaceOutputBuffer(bytes)
        if (!service.eq.enabled || bandCount == 0 || channels <= 0) {
            out.put(inputBuffer)
            out.flip()
            return
        }
        val count = bytes / 2
        if (pcm.size < count) {
            pcm = ShortArray(count)
            work = DoubleArray(count)
        }
        inputBuffer.asShortBuffer().get(pcm, 0, count)
        inputBuffer.position(inputBuffer.position() + count * 2)

        if (!StudiosRustBridge.isAvailable ||
            !StudiosRustBridge.mochyEqProcess(pcm, count, channels, bandCount, preampLinear, coeffs, z1, z2)
        ) {
            val inv32768 = 1.0 / 32768.0
            for (i in 0 until count) work[i] = pcm[i] * inv32768 * preampLinear

            val frames = count / channels
            for (b in 0 until bandCount) {
                val co = b * MochyBiquad.Stride
                val b0 = coeffs[co]
                val b1 = coeffs[co + 1]
                val b2 = coeffs[co + 2]
                val a1 = coeffs[co + 3]
                val a2 = coeffs[co + 4]
                val stBase = b * channels
                for (c in 0 until channels) {
                    var s1 = z1[stBase + c]
                    var s2 = z2[stBase + c]
                    var idx = c
                    for (f in 0 until frames) {
                        val x = work[idx]
                        val y = b0 * x + s1
                        s1 = b1 * x - a1 * y + s2
                        s2 = b2 * x - a2 * y
                        work[idx] = y
                        idx += channels
                    }
                    z1[stBase + c] = if (s1.isFinite()) s1 else 0.0
                    z2[stBase + c] = if (s2.isFinite()) s2 else 0.0
                }
            }

            for (i in 0 until count) {
                // Soft-clip limiter at +/-0.98
                val v = work[i]
                val limited = when {
                    v > 0.98 -> 0.98 + 0.02 * kotlin.math.tanh((v - 0.98) * 10.0)
                    v < -0.98 -> -0.98 + 0.02 * kotlin.math.tanh((v + 0.98) * 10.0)
                    else -> v
                }
                pcm[i] = (limited * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort()
            }
        }
        out.asShortBuffer().put(pcm, 0, count)
        out.position(out.position() + count * 2)
        out.flip()
    }
}
