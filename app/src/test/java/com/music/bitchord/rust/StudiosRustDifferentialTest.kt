package com.music.bitchord.rust

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.auvalys.engine.chord.BeatTracker
import com.auvalys.engine.chord.ChordRecognizer
import com.music.bitchord.playback.EqCurve
import com.music.bitchord.playback.EqLayout
import com.music.bitchord.playback.EqualizerProcessor
import com.music.bitchord.playback.LoudnessProcessor
import com.music.bitchord.playback.SpatialAudioProcessor
import com.music.bitchord.playback.TransitionFilterProcessor
import com.music.bitchord.playback.audio.AudioBlock
import com.music.bitchord.playback.dsd.DstFrameCrc
import com.auvalys.engine.chord.FeatureExtractor
import com.auvalys.music.feature.sound.dsp.ColourStage
import com.music.bitchord.playback.mochy.AudioFxService
import com.music.bitchord.playback.mochy.EightDAudioProcessor
import com.music.bitchord.playback.mochy.EightDParams
import com.music.bitchord.playback.mochy.LoudnessAudioProcessor
import com.music.bitchord.playback.mochy.LoudnessParams
import com.music.bitchord.playback.mochy.MochyEqPresets
import com.music.bitchord.playback.mochy.MochyEqState
import com.music.bitchord.playback.mochy.MochyParametricEqProcessor
import com.music.bitchord.playback.mochy.MochySpatialAudioProcessor
import com.music.bitchord.playback.mochy.PeakLimiter
import com.music.bitchord.playback.mochy.ReverbAudioProcessor
import com.music.bitchord.playback.mochy.ReverbParams
import com.music.bitchord.playback.mochy.SpatialMode
import com.music.bitchord.playback.mochy.SpatialParams
import com.music.bitchord.playback.mochy.TrackLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.auvalys.music.feature.poster.enhance.ArrayPixels
import com.auvalys.music.feature.poster.enhance.EnhanceFilter
import com.auvalys.music.feature.poster.enhance.FilterParams
import com.auvalys.music.feature.share.Gfx
import com.music.bitchord.playback.smart.VersionAudioAligner
import com.music.bitchord.ui.rewarp.boxBlurPixels
import com.music.bitchord.data.lyrics.EmbeddedLyrics
import com.music.bitchord.data.stats.BucketMath
import com.music.bitchord.download.Mp4Sidx
import com.music.bitchord.download.WebmTagger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * rust-anything differential verification & benchmark gate (Wave 1 + Wave 2):
 * Runs identical inputs (edge cases + seeded fuzz) through both the original Kotlin
 * implementation (kill switch OFF) and the Rust JNI port (kill switch ON), asserting
 * bit-exact / 1-LSB PCM parity and reporting measured speedup.
 */
@Suppress("DEPRECATION")
class StudiosRustDifferentialTest {

    private fun requireRustLoaded() {
        assertTrue(
            "libstudios_rust.so must be loaded via -Djava.library.path",
            StudiosRustBridge.loaded,
        )
    }

    private fun toByteBuffer(pcm: ShortArray): ByteBuffer {
        val bb = ByteBuffer.allocateDirect(pcm.size * 2).order(ByteOrder.nativeOrder())
        bb.asShortBuffer().put(pcm)
        bb.position(0)
        bb.limit(pcm.size * 2)
        return bb
    }

    private fun readShorts(bb: ByteBuffer): ShortArray {
        val out = ShortArray(bb.remaining() / 2)
        bb.order(ByteOrder.nativeOrder()).asShortBuffer().get(out)
        return out
    }

    @Test
    fun verifyColourStageParityAndBench() {
        requireRustLoaded()
        val rng = Random(20261214L)
        val rates = intArrayOf(44_100, 48_000)
        val channelCounts = intArrayOf(1, 2)
        var maxDiff = 0.0f
        var cases = 0

        for (rate in rates) {
            for (ch in channelCounts) {
                StudiosRustBridge.enabled = false
                val kt = ColourStage().apply { configure(rate, ch) }
                StudiosRustBridge.enabled = true
                val rs = ColourStage().apply { configure(rate, ch) }

                val configs = arrayOf(
                    Triple(0.0f, false, false),
                    Triple(0.75f, true, true),
                    Triple(1.4f, false, true),
                    Triple(0.0f, true, false),
                )
                for ((rev, lofi, pan) in configs) {
                    StudiosRustBridge.enabled = false
                    kt.setTargets(rev, lofi, pan)
                    StudiosRustBridge.enabled = true
                    rs.setTargets(rev, lofi, pan)

                    for (iter in 0 until 5) {
                        val frames = 512
                        val bufKt = FloatArray(frames * ch) { (rng.nextFloat() * 3.0f - 1.5f) }
                        val bufRs = bufKt.copyOf()

                        StudiosRustBridge.enabled = false
                        kt.process(bufKt, frames)
                        StudiosRustBridge.enabled = true
                        rs.process(bufRs, frames)

                        for (i in bufKt.indices) {
                            val d = abs(bufKt[i] - bufRs[i])
                            if (d > maxDiff) maxDiff = d
                        }
                        cases++
                    }
                }
            }
        }
        println("[rust-anything gate] ColourStage: $cases buffer cases checked, maxAbsDiff=$maxDiff")
        assertTrue("ColourStage maxAbsDiff=$maxDiff exceeded 1e-5", maxDiff < 1e-5f)

        val frames = 48_000 * 10
        val sample = FloatArray(frames * 2) { sin(it * 0.01).toFloat() * 0.9f }

        StudiosRustBridge.enabled = false
        val ktBench = ColourStage().apply { configure(48_000, 2); setTargets(0.7f, true, true) }
        val b1 = sample.copyOf()
        val t0 = System.nanoTime()
        ktBench.process(b1, frames)
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        val rsBench = ColourStage().apply { configure(48_000, 2); setTargets(0.7f, true, true) }
        val b2 = sample.copyOf()
        val t1 = System.nanoTime()
        rsBench.process(b2, frames)
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] ColourStage (10s 48kHz stereo): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyPeakLimiterParityAndBench() {
        requireRustLoaded()
        val rng = Random(42L)
        StudiosRustBridge.enabled = false
        val kt = PeakLimiter().apply { configure(48_000, 2) }
        StudiosRustBridge.enabled = true
        val rs = PeakLimiter().apply { configure(48_000, 2) }

        var maxDiff = 0.0
        for (iter in 0 until 20) {
            val frames = 1024
            val amp = if (iter % 3 == 0) 0.5 else 3.2
            val bufKt = DoubleArray(frames * 2) { (rng.nextDouble() * 2.0 - 1.0) * amp }
            val bufRs = bufKt.copyOf()

            StudiosRustBridge.enabled = false
            kt.process(bufKt, frames)
            StudiosRustBridge.enabled = true
            rs.process(bufRs, frames)

            for (i in bufKt.indices) {
                val d = abs(bufKt[i] - bufRs[i])
                if (d > maxDiff) maxDiff = d
            }
            StudiosRustBridge.enabled = false
            val ktRest = kt.isResting
            StudiosRustBridge.enabled = true
            val rsRest = rs.isResting
            assertEquals("PeakLimiter isResting mismatch at iter $iter", ktRest, rsRest)
        }
        println("[rust-anything gate] PeakLimiter: 20 fuzzed buffers checked, maxAbsDiff=$maxDiff")
        assertTrue("PeakLimiter maxAbsDiff=$maxDiff exceeded 1e-12", maxDiff < 1e-12)

        for (freq in doubleArrayOf(20.0, 250.0, 1000.0, 2000.0, 8000.0, 16000.0)) {
            StudiosRustBridge.enabled = false
            val a = PeakLimiter.boostRoomDb(freq)
            StudiosRustBridge.enabled = true
            val b = PeakLimiter.boostRoomDb(freq)
            assertEquals(a, b, 1e-12)
        }

        val frames = 48_000 * 10
        val src = DoubleArray(frames * 2) { 2.2 * sin(it * 0.03) }
        StudiosRustBridge.enabled = false
        kt.reset()
        val kBuf = src.copyOf()
        val t0 = System.nanoTime()
        kt.process(kBuf, frames)
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        rs.reset()
        val rBuf = src.copyOf()
        val t1 = System.nanoTime()
        rs.process(rBuf, frames)
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] PeakLimiter (10s 48kHz stereo): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyChordFeaturesAndBeatTrackerParityAndBench() {
        requireRustLoaded()
        val sr = 44_100
        val seconds = 8
        val total = sr * seconds
        val audio = FloatArray(total) { i ->
            val t = i.toDouble() / sr
            val pulse = if ((t % 0.5) < 0.06) 0.9 else 0.2
            val wave = sin(2.0 * PI * 261.63 * t) +
                0.7 * sin(2.0 * PI * 329.63 * t) +
                0.6 * sin(2.0 * PI * 392.00 * t) +
                0.5 * sin(2.0 * PI * 65.41 * t)
            (pulse * wave * 0.25).toFloat()
        }

        StudiosRustBridge.enabled = false
        val t0 = System.nanoTime()
        val extKt = FeatureExtractor(sr)
        var off = 0
        while (off < total) {
            val n = minOf(4096, total - off)
            extKt.push(audio.copyOfRange(off, off + n), n)
            off += n
        }
        val featKt = extKt.finish()
        val ktFeatMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        val t1 = System.nanoTime()
        val extRs = FeatureExtractor(sr)
        off = 0
        while (off < total) {
            val n = minOf(4096, total - off)
            extRs.push(audio.copyOfRange(off, off + n), n)
            off += n
        }
        val featRs = extRs.finish()
        val rsFeatMs = (System.nanoTime() - t1) / 1e6

        assertEquals(featKt.onset.size, featRs.onset.size)
        assertEquals(featKt.treble.size, featRs.treble.size)
        assertEquals(featKt.bass.size, featRs.bass.size)
        assertEquals(featKt.energy.size, featRs.energy.size)
        assertEquals(featKt.tuning, featRs.tuning, 1e-4)
        assertEquals(featKt.seconds, featRs.seconds, 1e-9)

        val maxOnsetDiff = featKt.onset.indices.maxOf { abs(featKt.onset[it] - featRs.onset[it]) }
        val maxTrebleDiff = featKt.treble.indices.maxOf { abs(featKt.treble[it] - featRs.treble[it]) }
        val maxBassDiff = featKt.bass.indices.maxOf { abs(featKt.bass[it] - featRs.bass[it]) }
        println("[rust-anything gate] FeatureExtractor (8s 44.1kHz): onsetDiff=$maxOnsetDiff, trebleDiff=$maxTrebleDiff, bassDiff=$maxBassDiff")
        println("[rust-anything bench] FeatureExtractor: Kotlin=${"%.2f".format(ktFeatMs)}ms, Rust=${"%.2f".format(rsFeatMs)}ms, speedup=${"%.2f".format(ktFeatMs / rsFeatMs)}x")
        assertTrue("onset diff too large: $maxOnsetDiff", maxOnsetDiff < 1e-4f)
        assertTrue("treble diff too large: $maxTrebleDiff", maxTrebleDiff < 1e-3f)
        assertTrue("bass diff too large: $maxBassDiff", maxBassDiff < 1e-3f)

        StudiosRustBridge.enabled = false
        val tb0 = System.nanoTime()
        val beatsKt = BeatTracker.track(featKt.onset, featKt.onsetRate, featKt.onsetStart, featKt.seconds)
        val ktBeatMs = (System.nanoTime() - tb0) / 1e6

        StudiosRustBridge.enabled = true
        val tb1 = System.nanoTime()
        val beatsRs = BeatTracker.track(featKt.onset, featKt.onsetRate, featKt.onsetStart, featKt.seconds)
        val rsBeatMs = (System.nanoTime() - tb1) / 1e6

        assertEquals(beatsKt.bpm, beatsRs.bpm, 1e-9)
        assertEquals(beatsKt.confident, beatsRs.confident)
        assertEquals(beatsKt.times.size, beatsRs.times.size)
        val maxBeatDiff = beatsKt.times.indices.maxOf { abs(beatsKt.times[it] - beatsRs.times[it]) }
        println("[rust-anything gate] BeatTracker: bpm=${"%.2f".format(beatsRs.bpm)}, beats=${beatsRs.times.size}, maxBeatDiff=$maxBeatDiff")
        println("[rust-anything bench] BeatTracker: Kotlin=${"%.2f".format(ktBeatMs)}ms, Rust=${"%.2f".format(rsBeatMs)}ms, speedup=${"%.2f".format(ktBeatMs / rsBeatMs)}x")
        assertTrue("beat diff too large: $maxBeatDiff", maxBeatDiff < 1e-9)
    }

    @Test
    fun verifyWave2MochyEqParityAndBench() {
        requireRustLoaded()
        val rng = Random(2201L)
        AudioFxService.eq = MochyEqState(
            enabled = true,
            presetId = "electronic",
            bands = MochyEqPresets.All.first { it.id == "electronic" }.toBands(),
        )
        AudioFxService.eqVersion++
        val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)

        StudiosRustBridge.enabled = false
        val kt = MochyParametricEqProcessor(AudioFxService).apply { configure(fmt); flush() }
        StudiosRustBridge.enabled = true
        val rs = MochyParametricEqProcessor(AudioFxService).apply { configure(fmt); flush() }

        var maxDiff = 0
        for (iter in 0 until 20) {
            val pcm = ShortArray(2048) { (rng.nextInt(65536) - 32768).toShort() }
            StudiosRustBridge.enabled = false
            kt.queueInput(toByteBuffer(pcm))
            val outKt = readShorts(kt.output)
            StudiosRustBridge.enabled = true
            rs.queueInput(toByteBuffer(pcm))
            val outRs = readShorts(rs.output)
            assertEquals(outKt.size, outRs.size)
            for (i in outKt.indices) {
                val d = abs(outKt[i].toInt() - outRs[i].toInt())
                if (d > maxDiff) maxDiff = d
            }
        }
        println("[rust-anything gate] MochyParametricEq (10-band): 20 buffers checked, maxLsbDiff=$maxDiff")
        assertTrue("MochyParametricEq maxLsbDiff=$maxDiff > 1", maxDiff <= 1)

        val benchPcm = ShortArray(48_000 * 10 * 2) { (sin(it * 0.02) * 28000.0).toInt().toShort() }
        StudiosRustBridge.enabled = false
        kt.flush()
        val t0 = System.nanoTime()
        kt.queueInput(toByteBuffer(benchPcm))
        kt.output
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        rs.flush()
        val t1 = System.nanoTime()
        rs.queueInput(toByteBuffer(benchPcm))
        rs.output
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] MochyParametricEq (10s 48kHz stereo, 10-band): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyWave2EightDParityAndBench() {
        requireRustLoaded()
        val rng = Random(2202L)
        AudioFxService.eightD = EightDParams(enabled = true, rotationSpeedHz = 0.22f, depth = 0.9f)
        val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)

        StudiosRustBridge.enabled = false
        val kt = EightDAudioProcessor(AudioFxService).apply { configure(fmt); flush() }
        StudiosRustBridge.enabled = true
        val rs = EightDAudioProcessor(AudioFxService).apply { configure(fmt); flush() }

        var maxDiff = 0
        for (iter in 0 until 20) {
            val pcm = ShortArray(2048) { (rng.nextInt(65536) - 32768).toShort() }
            StudiosRustBridge.enabled = false
            kt.queueInput(toByteBuffer(pcm))
            val outKt = readShorts(kt.output)
            StudiosRustBridge.enabled = true
            rs.queueInput(toByteBuffer(pcm))
            val outRs = readShorts(rs.output)
            assertEquals(outKt.size, outRs.size)
            for (i in outKt.indices) {
                val d = abs(outKt[i].toInt() - outRs[i].toInt())
                if (d > maxDiff) maxDiff = d
            }
        }
        println("[rust-anything gate] EightDAudioProcessor: 20 buffers checked, maxLsbDiff=$maxDiff")
        assertTrue("EightDAudioProcessor maxLsbDiff=$maxDiff > 1", maxDiff <= 1)

        val benchPcm = ShortArray(48_000 * 10 * 2) { (sin(it * 0.015) * 24000.0).toInt().toShort() }
        StudiosRustBridge.enabled = false
        kt.flush()
        val t0 = System.nanoTime()
        kt.queueInput(toByteBuffer(benchPcm))
        kt.output
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        rs.flush()
        val t1 = System.nanoTime()
        rs.queueInput(toByteBuffer(benchPcm))
        rs.output
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] EightDAudioProcessor (10s 48kHz stereo): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyWave2LoudnessParityAndBench() {
        requireRustLoaded()
        val rng = Random(2203L)
        val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)

        // Check both full compressor+limiter mode and pure normalization mode
        for (fullMode in booleanArrayOf(true, false)) {
            AudioFxService.loudness = LoudnessParams(enabled = fullMode, boostDb = 6.0f, compression = 0.55f)
            AudioFxService.normalize = true
            val levelKt = TrackLevel(boostDb = 2.5f)
            val levelRs = TrackLevel(boostDb = 2.5f)

            StudiosRustBridge.enabled = false
            val kt = LoudnessAudioProcessor(AudioFxService, levelKt).apply { configure(fmt); flush() }
            StudiosRustBridge.enabled = true
            val rs = LoudnessAudioProcessor(AudioFxService, levelRs).apply { configure(fmt); flush() }

            var maxDiff = 0
            for (iter in 0 until 15) {
                val pcm = ShortArray(2048) { (rng.nextInt(65536) - 32768).toShort() }
                StudiosRustBridge.enabled = false
                kt.queueInput(toByteBuffer(pcm))
                val outKt = readShorts(kt.output)
                val redKt = AudioFxService.loudnessReductionDb
                StudiosRustBridge.enabled = true
                rs.queueInput(toByteBuffer(pcm))
                val outRs = readShorts(rs.output)
                val redRs = AudioFxService.loudnessReductionDb
                assertEquals(outKt.size, outRs.size)
                for (i in outKt.indices) {
                    val d = abs(outKt[i].toInt() - outRs[i].toInt())
                    if (d > maxDiff) maxDiff = d
                }
                assertEquals("loudnessReductionDb mismatch", redKt, redRs, 1e-3f)
            }
            println("[rust-anything gate] LoudnessAudioProcessor (fullMode=$fullMode): 15 buffers checked, maxLsbDiff=$maxDiff")
            assertTrue("LoudnessAudioProcessor maxLsbDiff=$maxDiff > 1", maxDiff <= 1)
        }

        AudioFxService.loudness = LoudnessParams(enabled = true, boostDb = 6.0f, compression = 0.55f)
        val benchPcm = ShortArray(48_000 * 10 * 2) { (sin(it * 0.025) * 26000.0).toInt().toShort() }
        StudiosRustBridge.enabled = false
        val kt = LoudnessAudioProcessor(AudioFxService, TrackLevel(2.0f)).apply { configure(fmt); flush() }
        val t0 = System.nanoTime()
        kt.queueInput(toByteBuffer(benchPcm))
        kt.output
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        val rs = LoudnessAudioProcessor(AudioFxService, TrackLevel(2.0f)).apply { configure(fmt); flush() }
        val t1 = System.nanoTime()
        rs.queueInput(toByteBuffer(benchPcm))
        rs.output
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] LoudnessAudioProcessor (10s 48kHz stereo): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyWave2ReverbParityAndBench() {
        requireRustLoaded()
        val rng = Random(2204L)
        AudioFxService.reverb = ReverbParams(
            enabled = true,
            mix = 0.55f,
            roomSize = 0.72f,
            damping = 0.42f,
            wet = 0.70f,
            dry = 1.0f,
            width = 0.95f,
            preDelayMs = 18f,
            lowCutHz = 180f,
        )
        val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)

        StudiosRustBridge.enabled = false
        val kt = ReverbAudioProcessor(AudioFxService).apply { configure(fmt); flush() }
        StudiosRustBridge.enabled = true
        val rs = ReverbAudioProcessor(AudioFxService).apply { configure(fmt); flush() }

        var maxDiff = 0
        for (iter in 0 until 20) {
            val pcm = ShortArray(2048) { (rng.nextInt(65536) - 32768).toShort() }
            StudiosRustBridge.enabled = false
            kt.queueInput(toByteBuffer(pcm))
            val outKt = readShorts(kt.output)
            StudiosRustBridge.enabled = true
            rs.queueInput(toByteBuffer(pcm))
            val outRs = readShorts(rs.output)
            assertEquals(outKt.size, outRs.size)
            for (i in outKt.indices) {
                val d = abs(outKt[i].toInt() - outRs[i].toInt())
                if (d > maxDiff) maxDiff = d
            }
        }
        println("[rust-anything gate] ReverbAudioProcessor (Freeverb): 20 buffers checked, maxLsbDiff=$maxDiff")
        assertTrue("ReverbAudioProcessor maxLsbDiff=$maxDiff > 2", maxDiff <= 2)

        val benchPcm = ShortArray(48_000 * 10 * 2) { (sin(it * 0.02) * 20000.0).toInt().toShort() }
        StudiosRustBridge.enabled = false
        kt.flush()
        val t0 = System.nanoTime()
        kt.queueInput(toByteBuffer(benchPcm))
        kt.output
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        rs.flush()
        val t1 = System.nanoTime()
        rs.queueInput(toByteBuffer(benchPcm))
        rs.output
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] ReverbAudioProcessor (10s 48kHz stereo): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyWave2SpatialParityAndBench() {
        requireRustLoaded()
        val rng = Random(2205L)
        AudioFxService.stage = com.music.bitchord.playback.mochy.StageStub(false)

        // 1. Stereo Crossfeed + Virtual Speakers
        val fmt2 = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        for (mode in arrayOf(SpatialMode.Crossfeed, SpatialMode.Speakers)) {
            AudioFxService.spatial = SpatialParams(
                enabled = true,
                mode = mode,
                cutoffHz = 700f,
                feedDb = 4.5f,
                speakerAngle = 30f,
                amount = 0.85f,
                surround = false,
                mono = false,
            )
            StudiosRustBridge.enabled = false
            val kt = MochySpatialAudioProcessor(AudioFxService).apply { configure(fmt2); flush() }
            StudiosRustBridge.enabled = true
            val rs = MochySpatialAudioProcessor(AudioFxService).apply { configure(fmt2); flush() }

            var maxDiff = 0
            for (iter in 0 until 15) {
                val pcm = ShortArray(2048) { (rng.nextInt(65536) - 32768).toShort() }
                StudiosRustBridge.enabled = false
                kt.queueInput(toByteBuffer(pcm))
                val outKt = readShorts(kt.output)
                StudiosRustBridge.enabled = true
                rs.queueInput(toByteBuffer(pcm))
                val outRs = readShorts(rs.output)
                assertEquals(outKt.size, outRs.size)
                for (i in outKt.indices) {
                    val d = abs(outKt[i].toInt() - outRs[i].toInt())
                    if (d > maxDiff) maxDiff = d
                }
            }
            println("[rust-anything gate] MochySpatial ($mode): 15 buffers checked, maxLsbDiff=$maxDiff")
            assertTrue("MochySpatial ($mode) maxLsbDiff=$maxDiff > 1", maxDiff <= 1)
        }

        // 2. 5.1 Surround Atmos fold-down (6ch -> 2ch)
        AudioFxService.spatial = SpatialParams(enabled = true, surround = true, mono = false)
        val fmt6 = AudioProcessor.AudioFormat(48_000, 6, C.ENCODING_PCM_16BIT)
        StudiosRustBridge.enabled = false
        val ktSur = MochySpatialAudioProcessor(AudioFxService).apply { configure(fmt6); flush() }
        StudiosRustBridge.enabled = true
        val rsSur = MochySpatialAudioProcessor(AudioFxService).apply { configure(fmt6); flush() }
        var maxSurDiff = 0
        for (iter in 0 until 10) {
            val pcm6 = ShortArray(1024 * 6) { (rng.nextInt(65536) - 32768).toShort() }
            StudiosRustBridge.enabled = false
            ktSur.queueInput(toByteBuffer(pcm6))
            val outKt = readShorts(ktSur.output)
            StudiosRustBridge.enabled = true
            rsSur.queueInput(toByteBuffer(pcm6))
            val outRs = readShorts(rsSur.output)
            assertEquals(outKt.size, outRs.size)
            for (i in outKt.indices) {
                val d = abs(outKt[i].toInt() - outRs[i].toInt())
                if (d > maxSurDiff) maxSurDiff = d
            }
        }
        println("[rust-anything gate] MochySpatial (5.1 Surround 6ch->2ch): 10 buffers checked, maxLsbDiff=$maxSurDiff")
        assertTrue("MochySpatial (Surround) maxLsbDiff=$maxSurDiff > 1", maxSurDiff <= 1)

        // Benchmark: 10s 48kHz 5.1 Surround Atmos HRTF rendering
        val bench6 = ShortArray(48_000 * 10 * 6) { (sin(it * 0.01) * 18000.0).toInt().toShort() }
        StudiosRustBridge.enabled = false
        ktSur.flush()
        val t0 = System.nanoTime()
        ktSur.queueInput(toByteBuffer(bench6))
        ktSur.output
        val ktMs = (System.nanoTime() - t0) / 1e6

        StudiosRustBridge.enabled = true
        rsSur.flush()
        val t1 = System.nanoTime()
        rsSur.queueInput(toByteBuffer(bench6))
        rsSur.output
        val rsMs = (System.nanoTime() - t1) / 1e6
        println("[rust-anything bench] MochySpatial 5.1 Surround (10s 48kHz 6ch->2ch): Kotlin=${"%.2f".format(ktMs)}ms, Rust=${"%.2f".format(rsMs)}ms, speedup=${"%.2f".format(ktMs / rsMs)}x")
    }

    @Test
    fun verifyWave3MainDspChainParityAndBench() {
        requireRustLoaded()
        val rng = Random(2301L)

        // Unit 10: Main EqualizerProcessor (10-band SVF Float32)
        val curve = EqCurve.of(
            FloatArray(EqLayout.SLOTS) { i -> if (i % 2 == 0) 4.5f else -2.5f },
            FloatArray(EqLayout.SLOTS) { 1.0f },
        )
        StudiosRustBridge.enabled = false
        val eqKt = EqualizerProcessor().apply {
            setTuning(true, curve, 0.15f)
            configure(48_000, 2)
        }
        StudiosRustBridge.enabled = true
        val eqRs = EqualizerProcessor().apply {
            setTuning(true, curve, 0.15f)
            configure(48_000, 2)
        }
        var maxEqDiff = 0f
        for (iter in 0 until 20) {
            val frames = 1024
            val bKt = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                for (i in 0 until frames * 2) samples[i] = rng.nextFloat() * 2f - 1f
            }
            val bRs = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                bKt.samples.copyInto(samples)
            }
            StudiosRustBridge.enabled = false
            eqKt.process(bKt)
            StudiosRustBridge.enabled = true
            eqRs.process(bRs)
            for (i in 0 until frames * 2) {
                val d = abs(bKt.samples[i] - bRs.samples[i])
                if (d > maxEqDiff) maxEqDiff = d
            }
        }
        println("[rust-anything gate] Main EqualizerProcessor (SVF): 20 blocks checked, maxAbsDiff=$maxEqDiff")
        assertTrue("Main EqualizerProcessor diff=$maxEqDiff", maxEqDiff < 1e-5f)

        // Unit 11: Main LoudnessProcessor (Float32 Norm + Blend Trim + Peak Limiter)
        StudiosRustBridge.enabled = false
        val ldKt = LoudnessProcessor().apply {
            gainFor = { 1.8f }
            track("t1", null)
            setBlendTrim(0.85f)
            holdLimiter = true
            configure(48_000, 2)
        }
        StudiosRustBridge.enabled = true
        val ldRs = LoudnessProcessor().apply {
            gainFor = { 1.8f }
            track("t1", null)
            setBlendTrim(0.85f)
            holdLimiter = true
            configure(48_000, 2)
        }
        var maxLdDiff = 0f
        for (iter in 0 until 20) {
            val frames = 1024
            val bKt = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                for (i in 0 until frames * 2) samples[i] = (rng.nextFloat() * 2f - 1f) * 1.4f
            }
            val bRs = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                bKt.samples.copyInto(samples)
            }
            StudiosRustBridge.enabled = false
            ldKt.process(bKt)
            StudiosRustBridge.enabled = true
            ldRs.process(bRs)
            for (i in 0 until frames * 2) {
                val d = abs(bKt.samples[i] - bRs.samples[i])
                if (d > maxLdDiff) maxLdDiff = d
            }
        }
        println("[rust-anything gate] Main LoudnessProcessor: 20 blocks checked, maxAbsDiff=$maxLdDiff")
        assertTrue("Main LoudnessProcessor diff=$maxLdDiff", maxLdDiff < 1e-5f)

        // Bench 10s 48kHz stereo LoudnessProcessor
        val benchFrames = 48_000 * 10
        val ldBenchKt = AudioBlock(2, benchFrames).apply {
            setFrameCount(benchFrames)
            for (i in 0 until benchFrames * 2) samples[i] = sin(i * 0.02).toFloat() * 1.3f
        }
        val ldBenchRs = AudioBlock(2, benchFrames).apply {
            setFrameCount(benchFrames)
            ldBenchKt.samples.copyInto(samples)
        }
        StudiosRustBridge.enabled = false
        ldKt.flush()
        val tl0 = System.nanoTime()
        ldKt.process(ldBenchKt)
        val ldKtMs = (System.nanoTime() - tl0) / 1e6
        StudiosRustBridge.enabled = true
        ldRs.flush()
        val tl1 = System.nanoTime()
        ldRs.process(ldBenchRs)
        val ldRsMs = (System.nanoTime() - tl1) / 1e6
        println("[rust-anything bench] Main LoudnessProcessor (10s 48kHz stereo): Kotlin=${"%.2f".format(ldKtMs)}ms, Rust=${"%.2f".format(ldRsMs)}ms, speedup=${"%.2f".format(ldKtMs / ldRsMs)}x")

        // Unit 12: Main SpatialAudioProcessor (Float32 M/S + Crossfeed)
        StudiosRustBridge.enabled = false
        val spKt = SpatialAudioProcessor().apply { enabled = true; configure(48_000, 2) }
        StudiosRustBridge.enabled = true
        val spRs = SpatialAudioProcessor().apply { enabled = true; configure(48_000, 2) }
        var maxSpDiff = 0f
        for (iter in 0 until 20) {
            val frames = 1024
            val bKt = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                for (i in 0 until frames * 2) samples[i] = rng.nextFloat() * 2f - 1f
            }
            val bRs = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                bKt.samples.copyInto(samples)
            }
            StudiosRustBridge.enabled = false
            spKt.process(bKt)
            StudiosRustBridge.enabled = true
            spRs.process(bRs)
            for (i in 0 until frames * 2) {
                val d = abs(bKt.samples[i] - bRs.samples[i])
                if (d > maxSpDiff) maxSpDiff = d
            }
        }
        println("[rust-anything gate] Main SpatialAudioProcessor: 20 blocks checked, maxAbsDiff=$maxSpDiff")
        assertTrue("Main SpatialAudioProcessor diff=$maxSpDiff", maxSpDiff < 1e-5f)

        // Unit 13: TransitionFilterProcessor (Automix Butterworth SVF + Echo-out)
        StudiosRustBridge.enabled = false
        val tfKt = TransitionFilterProcessor().apply {
            configure(48_000, 2)
            setCutoffs(1_200f, 180f)
            setEcho(0.25f, 0.7f, 0.6f)
        }
        StudiosRustBridge.enabled = true
        val tfRs = TransitionFilterProcessor().apply {
            configure(48_000, 2)
            setCutoffs(1_200f, 180f)
            setEcho(0.25f, 0.7f, 0.6f)
        }
        var maxTfDiff = 0f
        for (iter in 0 until 20) {
            val frames = 1024
            val bKt = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                for (i in 0 until frames * 2) samples[i] = rng.nextFloat() * 2f - 1f
            }
            val bRs = AudioBlock(2, frames).apply {
                setFrameCount(frames)
                bKt.samples.copyInto(samples)
            }
            StudiosRustBridge.enabled = false
            tfKt.process(bKt)
            StudiosRustBridge.enabled = true
            tfRs.process(bRs)
            for (i in 0 until frames * 2) {
                val d = abs(bKt.samples[i] - bRs.samples[i])
                if (d > maxTfDiff) maxTfDiff = d
            }
        }
        println("[rust-anything gate] TransitionFilterProcessor (SVF + Echo): 20 blocks checked, maxAbsDiff=$maxTfDiff")
        assertTrue("TransitionFilterProcessor diff=$maxTfDiff", maxTfDiff < 1e-5f)
    }

    @Test
    fun verifyWave3WaveformViterbiAndDsdCrcParityAndBench() {
        requireRustLoaded()
        val rng = Random(2302L)

        // Unit 14: MixWaveform 3-band crossover accumulator
        val samples = FloatArray(48_000 * 5) { sin(it * 0.03).toFloat() * 0.8f + sin(it * 0.4).toFloat() * 0.3f }
        val bins = 240
        val lowA = (1.0 - kotlin.math.exp(-2.0 * PI * 200.0 / 48_000.0)).toFloat()
        val highA = (1.0 - kotlin.math.exp(-2.0 * PI * 2_500.0 / 48_000.0)).toFloat()
        val binStep = bins.toDouble() / samples.size

        // Kotlin reference
        val loKt = FloatArray(bins); val miKt = FloatArray(bins); val hiKt = FloatArray(bins)
        var l1 = 0f; var l2 = 0f; var h1 = 0f; var h2 = 0f
        val tw0 = System.nanoTime()
        for (index in samples.indices) {
            val x = samples[index]
            l1 += lowA * (x - l1); l2 += lowA * (l1 - l2)
            h1 += highA * (x - h1); h2 += highA * (h1 - h2)
            val bin = (index * binStep).toInt()
            if (bin >= bins) break
            val lo = abs(l2); val mi = abs(h2 - l2); val hi = abs(x - h2)
            if (lo > loKt[bin]) loKt[bin] = lo
            if (mi > miKt[bin]) miKt[bin] = mi
            if (hi > hiKt[bin]) hiKt[bin] = hi
        }
        val wfKtMs = (System.nanoTime() - tw0) / 1e6

        val loRs = FloatArray(bins); val miRs = FloatArray(bins); val hiRs = FloatArray(bins)
        val stRs = FloatArray(4)
        val tw1 = System.nanoTime()
        assertTrue(StudiosRustBridge.mixWaveformAccumulate(samples, lowA, highA, 0.0, binStep, loRs, miRs, hiRs, stRs))
        val wfRsMs = (System.nanoTime() - tw1) / 1e6
        var maxWfDiff = 0f
        for (i in 0 until bins) {
            maxWfDiff = maxOf(maxWfDiff, abs(loKt[i] - loRs[i]), abs(miKt[i] - miRs[i]), abs(hiKt[i] - hiRs[i]))
        }
        println("[rust-anything gate] MixWaveform (3-band): maxAbsDiff=$maxWfDiff")
        println("[rust-anything bench] MixWaveform (5s 48kHz): Kotlin=${"%.2f".format(wfKtMs)}ms, Rust=${"%.2f".format(wfRsMs)}ms, speedup=${"%.2f".format(wfKtMs / wfRsMs)}x")
        assertTrue("MixWaveform diff=$maxWfDiff", maxWfDiff < 1e-6f)

        // Unit 15: ChordRecognizer full recognize() parity (exercises both Viterbi passes)
        val sr = 44_100
        val total = sr * 10
        val audio = FloatArray(total) { i ->
            val t = i.toDouble() / sr
            val pulse = if ((t % 0.5) < 0.06) 0.9 else 0.25
            val f1 = if (t < 5.0) 261.63 else 392.00
            val f2 = if (t < 5.0) 329.63 else 493.88
            val f3 = if (t < 5.0) 392.00 else 587.33
            (pulse * (sin(2.0 * PI * f1 * t) + 0.7 * sin(2.0 * PI * f2 * t) + 0.6 * sin(2.0 * PI * f3 * t)) * 0.25).toFloat()
        }
        val ext = FeatureExtractor(sr)
        ext.push(audio, total)
        val feat = ext.finish()
        val beats = BeatTracker.track(feat.onset, feat.onsetRate, feat.onsetStart, feat.seconds).times

        val rec = ChordRecognizer()
        StudiosRustBridge.enabled = false
        val tc0 = System.nanoTime()
        val resKt = rec.recognize(feat, beats)
        val chKtMs = (System.nanoTime() - tc0) / 1e6

        StudiosRustBridge.enabled = true
        val tc1 = System.nanoTime()
        val resRs = rec.recognize(feat, beats)
        val chRsMs = (System.nanoTime() - tc1) / 1e6

        assertEquals(resKt.key, resRs.key)
        assertEquals(resKt.segments.size, resRs.segments.size)
        for (i in resKt.segments.indices) {
            assertEquals(resKt.segments[i], resRs.segments[i])
        }
        println("[rust-anything gate] ChordRecognizer (Viterbi 2-pass): key=${resRs.key}, segments=${resRs.segments.size}, exactMatch=true")
        println("[rust-anything bench] ChordRecognizer: Kotlin=${"%.2f".format(chKtMs)}ms, Rust=${"%.2f".format(chRsMs)}ms, speedup=${"%.2f".format(chKtMs / chRsMs)}x")

        // Unit 16: DstFrameCrc (SACD DST CRC-32)
        val payload = ByteArray(1024 * 64) { rng.nextInt().toByte() }
        StudiosRustBridge.enabled = false
        val td0 = System.nanoTime()
        val crcKt = DstFrameCrc.calculate(payload)
        val crcKtMs = (System.nanoTime() - td0) / 1e6

        StudiosRustBridge.enabled = true
        val td1 = System.nanoTime()
        val crcRs = DstFrameCrc.calculate(payload)
        val crcRsMs = (System.nanoTime() - td1) / 1e6

        assertEquals("DstFrameCrc mismatch", crcKt, crcRs)
        println("[rust-anything gate] DstFrameCrc (64KB): crc=0x${crcRs.toUInt().toString(16)}, exactMatch=true")
        println("[rust-anything bench] DstFrameCrc (64KB): Kotlin=${"%.3f".format(crcKtMs)}ms, Rust=${"%.3f".format(crcRsMs)}ms, speedup=${"%.2f".format(crcKtMs / crcRsMs)}x")
    }

    @Test
    fun verifyWave4AlignerBlurGradeAndEnhanceParityAndBench() {
        requireRustLoaded()
        val rng = Random(2401L)

        // ---- Unit 17: VersionAudioAligner (RMS envelope + FFT normalized cross-correlation) ----
        val sr = 16_000.0
        val seconds = 20
        val nSamples = (sr * seconds).toInt()
        val srcSamples = FloatArray(nSamples) { i ->
            val t = i / sr
            val burst = if ((t % 1.25) < 0.22) 0.85 else 0.12
            val mod = 0.5 + 0.5 * sin(2.0 * PI * 0.37 * t)
            (burst * mod * sin(2.0 * PI * 220.0 * t)).toFloat()
        }
        val shiftSamples = (sr * 2.35).toInt() // 2.35s offset
        val tgtSamples = FloatArray(nSamples) { i ->
            val srcIdx = i - shiftSamples
            if (srcIdx in 0 until nSamples) srcSamples[srcIdx] * 0.9f else 0.01f
        }

        StudiosRustBridge.enabled = false
        val ta0 = System.nanoTime()
        val envSrcKt = VersionAudioAligner.computeEnergyEnvelope(srcSamples, sr)
        val envTgtKt = VersionAudioAligner.computeEnergyEnvelope(tgtSamples, sr)
        val corrKt = VersionAudioAligner.crossCorrelate(envSrcKt, envTgtKt)
        val alignKtMs = (System.nanoTime() - ta0) / 1e6

        StudiosRustBridge.enabled = true
        val ta1 = System.nanoTime()
        val envSrcRs = VersionAudioAligner.computeEnergyEnvelope(srcSamples, sr)
        val envTgtRs = VersionAudioAligner.computeEnergyEnvelope(tgtSamples, sr)
        val corrRs = VersionAudioAligner.crossCorrelate(envSrcRs, envTgtRs)
        val alignRsMs = (System.nanoTime() - ta1) / 1e6

        assertEquals(envSrcKt.size, envSrcRs.size)
        var maxEnvDiff = 0f
        for (i in envSrcKt.indices) {
            val d = abs(envSrcKt[i] - envSrcRs[i])
            if (d > maxEnvDiff) maxEnvDiff = d
        }
        val corrDiff = abs(corrKt.confidence - corrRs.confidence)
        println("[rust-anything gate] VersionAudioAligner: envMaxDiff=$maxEnvDiff, lagKt=${corrKt.lagFrames}, lagRs=${corrRs.lagFrames}, confDiff=$corrDiff")
        println("[rust-anything bench] VersionAudioAligner (20s 16kHz): Kotlin=${"%.2f".format(alignKtMs)}ms, Rust=${"%.2f".format(alignRsMs)}ms, speedup=${"%.2f".format(alignKtMs / alignRsMs)}x")
        assertTrue("Envelope diff=$maxEnvDiff", maxEnvDiff < 1e-6f)
        assertEquals(corrKt.lagFrames, corrRs.lagFrames)
        assertEquals(corrKt.floor, corrRs.floor)
        assertEquals(corrKt.ceiling, corrRs.ceiling)
        assertTrue("Correlation diff=$corrDiff", corrDiff < 1e-6)

        // ---- Unit 18: BackdropBlurTransformation + Gfx 3-pass ARGB Box Blur ----
        val bw = 256
        val bh = 256
        val basePx = IntArray(bw * bh) { (0xFF shl 24) or (rng.nextInt(256) shl 16) or (rng.nextInt(256) shl 8) or rng.nextInt(256) }

        val pxKt = basePx.copyOf()
        StudiosRustBridge.enabled = false
        val tb0 = System.nanoTime()
        boxBlurPixels(pxKt, bw, bh, 12)
        val blurKtMs = (System.nanoTime() - tb0) / 1e6

        val pxRs = basePx.copyOf()
        StudiosRustBridge.enabled = true
        val tb1 = System.nanoTime()
        boxBlurPixels(pxRs, bw, bh, 12)
        val blurRsMs = (System.nanoTime() - tb1) / 1e6

        var blurDiffPx = 0
        for (i in pxKt.indices) if (pxKt[i] != pxRs[i]) blurDiffPx++
        println("[rust-anything gate] BoxBlur (clamped, 256x256 r=12): diffPixels=$blurDiffPx")
        println("[rust-anything bench] BoxBlur (256x256 r=12): Kotlin=${"%.2f".format(blurKtMs)}ms, Rust=${"%.2f".format(blurRsMs)}ms, speedup=${"%.2f".format(blurKtMs / blurRsMs)}x")
        assertEquals("BackdropBlur bit-exact mismatch", 0, blurDiffPx)

        // Also verify Gfx unclamped variant (r > width/2 edge case)
        val gfxKt = basePx.copyOf()
        val gfxTmp = IntArray(gfxKt.size)
        repeat(3) {
            Gfx.boxH(gfxKt, gfxTmp, bw, bh, 9)
            Gfx.boxV(gfxTmp, gfxKt, bw, bh, 9)
        }
        val gfxRs = basePx.copyOf()
        assertTrue(StudiosRustBridge.boxBlurPixels(gfxRs, bw, bh, 9, false))
        var gfxDiffPx = 0
        for (i in gfxKt.indices) if (gfxKt[i] != gfxRs[i]) gfxDiffPx++
        println("[rust-anything gate] Gfx.blurInPlace (unclamped, 256x256 r=9): diffPixels=$gfxDiffPx")
        assertEquals("Gfx.blurInPlace bit-exact mismatch", 0, gfxDiffPx)

        // ---- Unit 19: Effects.GradeMap.apply (Q12 colour grading + grain + Bayer) ----
        val gw = 320
        val gh = 180
        val gradeBufKt = IntArray(gw * gh) { (0xFF shl 24) or (rng.nextInt(256) shl 16) or (rng.nextInt(256) shl 8) or rng.nextInt(256) }
        val gradeBufRs = gradeBufKt.copyOf()
        val gain = IntArray(gw * gh) { 3072 + (it % 2048) }
        val lr = IntArray(256) { ((it / 255f).let { x -> x + 0.25f * (x * x * (3f - 2f * x) - x) } * 255f * 16f).toInt() }
        val lg = IntArray(256) { (it * 16) }
        val lb = IntArray(256) { ((it / 255f).let { x -> x - 0.10f * x * x } * 255f * 16f).toInt() }
        val bayer256 = intArrayOf(-120, 8, -88, 40, 72, -56, 104, -24, -72, 56, -104, 24, 120, -8, 88, -40)
        val sat = 248
        val amp = 1152
        val gs = 1
        val frame = 17
        val alphaMask = 0xFF shl 24

        val tg0 = System.nanoTime()
        for (ry in 0 until gh) {
            val y = ry
            val brow = (y and 3) * 4
            val off = ry * gw
            for (x in 0 until gw) {
                val c = gradeBufKt[off + x]
                var r = lr[(c shr 16) and 0xFF]
                var g = lg[(c shr 8) and 0xFF]
                var b = lb[c and 0xFF]
                val lum = (54 * r + 183 * g + 19 * b) shr 8
                r = lum + (((r - lum) * sat) shr 8)
                g = lum + (((g - lum) * sat) shr 8)
                b = lum + (((b - lum) * sat) shr 8)
                val m = gain[off + x]
                var d = bayer256[brow + (x and 3)] + 128
                var hsh = (x shr gs) * 374761393 + (y shr gs) * 668265263 + frame * 1013904223
                hsh = (hsh xor (hsh ushr 13)) * 1274126177
                hsh = hsh xor (hsh ushr 16)
                d += (((hsh and 0xFFFF) - 32768) * amp) shr 15
                val ir = ((((r * m) shr 8) + d) shr 8).coerceIn(0, 255)
                val ig = ((((g * m) shr 8) + d) shr 8).coerceIn(0, 255)
                val ib = ((((b * m) shr 8) + d) shr 8).coerceIn(0, 255)
                gradeBufKt[off + x] = (c and alphaMask) or (ir shl 16) or (ig shl 8) or ib
            }
        }
        val gradeKtMs = (System.nanoTime() - tg0) / 1e6

        val tg1 = System.nanoTime()
        assertTrue(StudiosRustBridge.applyGradeMapRows(gradeBufRs, gw, 0, gh, gain, lr, lg, lb, sat, true, amp, gs, frame))
        val gradeRsMs = (System.nanoTime() - tg1) / 1e6

        var gradeDiffPx = 0
        for (i in gradeBufKt.indices) if (gradeBufKt[i] != gradeBufRs[i]) gradeDiffPx++
        println("[rust-anything gate] Effects.GradeMap.apply (320x180): diffPixels=$gradeDiffPx")
        println("[rust-anything bench] Effects.GradeMap.apply (320x180): Kotlin=${"%.2f".format(gradeKtMs)}ms, Rust=${"%.2f".format(gradeRsMs)}ms, speedup=${"%.2f".format(gradeKtMs / gradeRsMs)}x")
        assertEquals("GradeMap bit-exact mismatch", 0, gradeDiffPx)

        // ---- Unit 20: EnhanceFilter (5x5 Lee denoise + Catmull-Rom 4-tap cubic upscale) ----
        val sw = 128
        val sh = 128
        val dw = 256
        val dh = 256
        val srcPixData = IntArray(sw * sh) { (0xFF shl 24) or (rng.nextInt(256) shl 16) or (rng.nextInt(256) shl 8) or rng.nextInt(256) }
        val srcPix = ArrayPixels(sw, sh, srcPixData)
        val params = FilterParams(noise = 14f, sharpen = 0.45f, overshoot = 0.08f, clarity = 0.25f)

        val dstKt = ArrayPixels(dw, dh)
        StudiosRustBridge.enabled = false
        val te0 = System.nanoTime()
        EnhanceFilter(params).run(srcPix, dstKt)
        val enhKtMs = (System.nanoTime() - te0) / 1e6

        val dstRs = ArrayPixels(dw, dh)
        StudiosRustBridge.enabled = true
        val te1 = System.nanoTime()
        EnhanceFilter(params).run(srcPix, dstRs)
        val enhRsMs = (System.nanoTime() - te1) / 1e6

        var maxChannelDiff = 0
        var enhDiffPx = 0
        for (i in dstKt.data.indices) {
            val a = dstKt.data[i]
            val b = dstRs.data[i]
            if (a != b) {
                enhDiffPx++
                val dr = abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF))
                val dg = abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF))
                val db = abs((a and 0xFF) - (b and 0xFF))
                maxChannelDiff = maxOf(maxChannelDiff, dr, dg, db)
            }
        }
        println("[rust-anything gate] EnhanceFilter (128x128 -> 256x256): diffPixels=$enhDiffPx, maxChannelDiff=$maxChannelDiff")
        println("[rust-anything bench] EnhanceFilter (128x128 -> 256x256): Kotlin=${"%.2f".format(enhKtMs)}ms, Rust=${"%.2f".format(enhRsMs)}ms, speedup=${"%.2f".format(enhKtMs / enhRsMs)}x")
        assertTrue("EnhanceFilter maxChannelDiff=$maxChannelDiff", maxChannelDiff <= 1)
    }

    @Test
    fun verifyWave5LogicAndContainersParityAndBench() {
        requireRustLoaded()

        // ---- Unit 23 + Unit 22: WebmTagger & EmbeddedLyrics (WebM round-trip) ----
        val ebmlHeader = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte(), 0x84.toByte(), 0x42, 0x86.toByte(), 0x81.toByte(), 0x01)
        val body = ByteArray(128 * 1024) { (it and 0x7F).toByte() }
        val seg = byteArrayOf(0x18, 0x53, 0x80.toByte(), 0x67, 0x01, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()) + body
        val webm = ebmlHeader + seg
        val cover = ByteArray(16 * 1024) { ((it * 31) and 0xFF).toByte() }
        val lyrics = "[00:01.00] Line one\n[00:04.50] Line two"
        val wordLyrics = "[00:01.00] <00:01.00> Line <00:01.50> one\n[00:04.50] <00:04.50> Line <00:05.00> two"

        StudiosRustBridge.enabled = false
        val tw0 = System.nanoTime()
        val taggedKt = WebmTagger.tag(webm, "Night Drive", "Studios", "Wave 5", lyrics, cover, "image/jpeg", wordLyrics)
        val webmKtMs = (System.nanoTime() - tw0) / 1e6

        StudiosRustBridge.enabled = true
        val tw1 = System.nanoTime()
        val taggedRs = WebmTagger.tag(webm, "Night Drive", "Studios", "Wave 5", lyrics, cover, "image/jpeg", wordLyrics)
        val webmRsMs = (System.nanoTime() - tw1) / 1e6

        assertTrue("WebmTagger byte-exact mismatch", taggedKt.contentEquals(taggedRs))
        println("[rust-anything gate] WebmTagger (144KB): exactByteMatch=true, outBytes=${taggedRs.size}")
        println("[rust-anything bench] WebmTagger (144KB): Kotlin=${"%.2f".format(webmKtMs)}ms, Rust=${"%.2f".format(webmRsMs)}ms, speedup=${"%.2f".format(webmKtMs / webmRsMs)}x")

        StudiosRustBridge.enabled = false
        val tl0 = System.nanoTime()
        val lyrKt = EmbeddedLyrics.fromBytes(taggedRs)
        val lyrKtMs = (System.nanoTime() - tl0) / 1e6

        StudiosRustBridge.enabled = true
        val tl1 = System.nanoTime()
        val lyrRs = EmbeddedLyrics.fromBytes(taggedRs)
        val lyrRsMs = (System.nanoTime() - tl1) / 1e6

        assertEquals(wordLyrics, lyrKt)
        assertEquals(lyrKt, lyrRs)
        println("[rust-anything gate] EmbeddedLyrics (WebM 144KB): exactMatch=true")
        println("[rust-anything bench] EmbeddedLyrics (WebM 144KB): Kotlin=${"%.2f".format(lyrKtMs)}ms, Rust=${"%.2f".format(lyrRsMs)}ms, speedup=${"%.2f".format(lyrKtMs / lyrRsMs)}x")

        // ---- Unit 21: Mp4Sidx (Fragmented MP4 box walker + sidx builder) ----
        fun box(type: String, payload: ByteArray): ByteArray {
            val size = 8 + payload.size
            val out = ByteArray(size)
            out[0] = (size ushr 24).toByte(); out[1] = (size ushr 16).toByte()
            out[2] = (size ushr 8).toByte(); out[3] = size.toByte()
            type.forEachIndexed { i, c -> out[4 + i] = c.code.toByte() }
            payload.copyInto(out, 8)
            return out
        }
        val tkhd = ByteArray(24).apply { this[15] = 1 } // v0 trackId=1
        val mdhd = ByteArray(24).apply { this[14] = 0xBB.toByte(); this[15] = 0x80.toByte() } // timescale=48000
        val trex = ByteArray(24).apply { this[7] = 1; this[14] = 0x04; this[15] = 0x00; this[18] = 0x01; this[19] = 0x00 } // dur=1024, size=256
        val moov = box("moov", box("trak", box("tkhd", tkhd) + box("mdia", box("mdhd", mdhd))) + box("mvex", box("trex", trex)))
        val ftyp = box("ftyp", "isom\u0000\u0000\u0000\u0000isom".toByteArray())
        val tfhd = ByteArray(8).apply { this[7] = 1 } // trackId=1, flags=0
        val trun = ByteArray(8).apply { this[7] = 4 } // sampleCount=4
        val tfdt = ByteArray(8)
        val moof = box("moof", box("traf", box("tfhd", tfhd) + box("tfdt", tfdt) + box("trun", trun)))
        val mdat = box("mdat", ByteArray(4 * 256) { 0x55 })
        var fmp4 = ftyp + moov
        repeat(8) { fmp4 += moof + mdat }

        StudiosRustBridge.enabled = false
        val ts0 = System.nanoTime()
        val sidxKt = Mp4Sidx.ensure(fmp4)
        val sidxKtMs = (System.nanoTime() - ts0) / 1e6

        StudiosRustBridge.enabled = true
        val ts1 = System.nanoTime()
        val sidxRs = Mp4Sidx.ensure(fmp4)
        val sidxRsMs = (System.nanoTime() - ts1) / 1e6

        assertTrue("Mp4Sidx byte-exact mismatch", sidxKt.contentEquals(sidxRs))
        assertTrue("Mp4Sidx should insert sidx box", sidxRs.size > fmp4.size)
        println("[rust-anything gate] Mp4Sidx (8 fragments): exactByteMatch=true, addedBytes=${sidxRs.size - fmp4.size}")
        println("[rust-anything bench] Mp4Sidx (8 fragments): Kotlin=${"%.2f".format(sidxKtMs)}ms, Rust=${"%.2f".format(sidxRsMs)}ms, speedup=${"%.2f".format(sidxKtMs / sidxRsMs)}x")

        // ---- Unit 24: BucketMath.hash (Pure-Rust SHA-256 hex) ----
        val payload = ByteArray(256 * 1024) { ((it * 17 + 3) and 0xFF).toByte() }
        StudiosRustBridge.enabled = false
        val th0 = System.nanoTime()
        val hashKt = BucketMath.hash(payload)
        val hashKtMs = (System.nanoTime() - th0) / 1e6

        StudiosRustBridge.enabled = true
        val th1 = System.nanoTime()
        val hashRs = BucketMath.hash(payload)
        val hashRsMs = (System.nanoTime() - th1) / 1e6

        assertEquals(hashKt, hashRs)
        println("[rust-anything gate] BucketMath.hash (SHA-256 256KB): exactMatch=true, digest=${hashRs.take(16)}...")
        println("[rust-anything bench] BucketMath.hash (SHA-256 256KB): Kotlin=${"%.2f".format(hashKtMs)}ms, Rust=${"%.2f".format(hashRsMs)}ms, speedup=${"%.2f".format(hashKtMs / hashRsMs)}x")
    }
}
