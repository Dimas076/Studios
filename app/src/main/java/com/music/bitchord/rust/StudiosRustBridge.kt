package com.music.bitchord.rust

/**
 * JNI front-door bridge to `libstudios_rust.so` (ported from Kotlin DSP hot paths
 * following the `erkamyaman/rust-anything` piece-by-piece verification workflow).
 *
 * Includes a runtime kill switch ([enabled]): if disabled or if the native library
 * cannot be loaded on a given device, all callers transparently fall back to the
 * original Kotlin implementations with identical behavior.
 */
object StudiosRustBridge {
    @Volatile
    var enabled: Boolean = true

    val loaded: Boolean = runCatching {
        System.loadLibrary("studios_rust")
        true
    }.getOrDefault(false)

    val isAvailable: Boolean
        get() = enabled && loaded

    // ---- Unit 1: Auvalys ColourStage DSP (Lo-Fi + Stereo Freeverb + 8D Pan + Soft Limiter) ----
    @JvmStatic external fun colourStageCreate(): Long
    @JvmStatic external fun colourStageDestroy(handle: Long)
    @JvmStatic external fun colourStageConfigure(handle: Long, sampleRate: Int, channels: Int)
    @JvmStatic external fun colourStageReset(handle: Long)
    @JvmStatic external fun colourStageSetTargets(handle: Long, reverbAmount: Float, lofi: Boolean, pan8d: Boolean)
    @JvmStatic external fun colourStageIsIdle(handle: Long): Boolean
    @JvmStatic external fun colourStageProcess(handle: Long, buf: FloatArray, frames: Int)

    // ---- Unit 2: Mochy PeakLimiter (Lookahead Limiter + Boost Room) ----
    @JvmStatic external fun peakLimiterCreate(): Long
    @JvmStatic external fun peakLimiterDestroy(handle: Long)
    @JvmStatic external fun peakLimiterConfigure(handle: Long, sampleRate: Int, channels: Int): Int
    @JvmStatic external fun peakLimiterReset(handle: Long)
    @JvmStatic external fun peakLimiterIsResting(handle: Long): Boolean
    @JvmStatic external fun peakLimiterProcess(handle: Long, buf: DoubleArray, frames: Int)
    @JvmStatic external fun peakLimiterBoostRoomDb(frequency: Double): Double

    // ---- Unit 3: Auvalys BeatTracker (Autocorrelation Tempo + DP Beat Tracking) ----
    @JvmStatic external fun beatTrackerTrack(onset: FloatArray, rate: Double, start: Double, seconds: Double): DoubleArray?

    // ---- Unit 4: Auvalys ChordDsp / FeatureExtractor (Radix-2 FFT + Decimator + 12-bin Chroma) ----
    @JvmStatic external fun fftPower(size: Int, frame: FloatArray, power: FloatArray): Boolean
    @JvmStatic external fun featureExtractorCreate(inputRate: Int): Long
    @JvmStatic external fun featureExtractorDestroy(handle: Long)
    @JvmStatic external fun featureExtractorPush(handle: Long, mono: FloatArray, count: Int)
    @JvmStatic external fun featureExtractorSeconds(handle: Long): Double
    @JvmStatic external fun featureExtractorFinish(handle: Long): Array<Any>?

    // ---- Unit 5 (Wave 2): MochyParametricEqProcessor (10-Band Cascaded Biquad + Soft-Clip) ----
    @JvmStatic external fun mochyEqProcess(
        pcm: ShortArray,
        count: Int,
        channels: Int,
        bandCount: Int,
        preampLinear: Double,
        coeffs: DoubleArray,
        z1: DoubleArray,
        z2: DoubleArray,
    ): Boolean

    // ---- Unit 6 (Wave 2): EightDAudioProcessor (Stereo 8D Rotation Panning) ----
    @JvmStatic external fun eightDProcess(
        pcm: ShortArray,
        frameCount: Int,
        sampleRate: Int,
        targetEnabled: Float,
        targetDepth: Float,
        speedHz: Double,
        state: DoubleArray,
    ): Boolean

    // ---- Unit 7 (Wave 2): LoudnessAudioProcessor (Compressor + Normalization + Peak Limiter) ----
    @JvmStatic external fun loudnessProcess(
        pcm: ShortArray,
        frames: Int,
        channels: Int,
        sampleRate: Int,
        enabled: Boolean,
        boostDb: Float,
        compression: Float,
        targetNormGain: Float,
        attack: Float,
        release: Float,
        limiterRelease: Float,
        state: FloatArray,
    ): Float

    // ---- Unit 8 (Wave 2): ReverbAudioProcessor (Jezar's Freeverb Room) ----
    @JvmStatic external fun reverbCreate(): Long
    @JvmStatic external fun reverbDestroy(handle: Long)
    @JvmStatic external fun reverbConfigure(handle: Long, sampleRate: Int, channels: Int)
    @JvmStatic external fun reverbClear(handle: Long)
    @JvmStatic external fun reverbProcess(
        handle: Long,
        pcm: ShortArray,
        frames: Int,
        channels: Int,
        enabled: Boolean,
        mix: Float,
        roomSize: Float,
        damping: Float,
        wet: Float,
        dry: Float,
        width: Float,
        preDelayMs: Float,
        lowCutHz: Float,
        gains: FloatArray,
    ): Boolean

    // ---- Unit 9 (Wave 2): MochySpatialAudioProcessor (BS2B Crossfeed + Spherical Head HRTF) ----
    @JvmStatic external fun spatialCreate(): Long
    @JvmStatic external fun spatialDestroy(handle: Long)
    @JvmStatic external fun spatialConfigure(handle: Long, sampleRate: Int, inChannels: Int, surround: Boolean)
    @JvmStatic external fun spatialClear(handle: Long)
    @JvmStatic external fun spatialProcessStereo(
        handle: Long,
        pcm: ShortArray,
        frames: Int,
        mode: Int,
        cutoffHz: Float,
        feedDb: Float,
        speakerAngle: Float,
        target: Float,
        monoTarget: Float,
        state: FloatArray,
    ): Boolean
    @JvmStatic external fun spatialProcessSurround(
        handle: Long,
        inPcm: ShortArray,
        outPcm: ShortArray,
        frames: Int,
        inChannels: Int,
        mono: Boolean,
    ): Boolean

    // ---- Unit 10 (Wave 3): Main EqualizerProcessor (10-band Trapezoidal SVF Float32) ----
    @JvmStatic external fun svfEqProcessBlock(
        samples: FloatArray,
        frameOffset: Int,
        subBlock: Int,
        channels: Int,
        slots: Int,
        activeSlots: IntArray,
        activeCount: Int,
        coeffA1: FloatArray,
        coeffA2: FloatArray,
        coeffA3: FloatArray,
        mixInput: FloatArray,
        mixBand: FloatArray,
        mixLow: FloatArray,
        channelGain: FloatArray,
        state: FloatArray,
    ): Boolean

    // ---- Unit 11 (Wave 3): Main LoudnessProcessor (Float32 Norm + Blend Trim + Limiter) ----
    @JvmStatic external fun mainLoudnessProcess(
        samples: FloatArray,
        frames: Int,
        channels: Int,
        targetGain: Float,
        targetTrim: Float,
        glideCoef: Float,
        releaseCoef: Float,
        state: FloatArray,
    ): Boolean

    // ---- Unit 12 (Wave 3): Main SpatialAudioProcessor (Float32 M/S + Crossfeed) ----
    @JvmStatic external fun mainSpatialProcess(
        samples: FloatArray,
        frames: Int,
        delayLeft: FloatArray,
        delayRight: FloatArray,
        state: FloatArray,
    ): Boolean

    // ---- Unit 13 (Wave 3): TransitionFilterProcessor (Automix Butterworth SVF + Echo) ----
    @JvmStatic external fun transitionFilterBlock(
        samples: FloatArray,
        frameOffset: Int,
        subBlock: Int,
        channels: Int,
        lowOn: Boolean,
        highOn: Boolean,
        lowA1: FloatArray,
        lowA2: FloatArray,
        lowA3: FloatArray,
        highA1: FloatArray,
        highA2: FloatArray,
        highA3: FloatArray,
        highK: FloatArray,
        lowState: FloatArray,
        highState: FloatArray,
    ): Boolean

    @JvmStatic external fun transitionEchoProcess(
        samples: FloatArray,
        frameCount: Int,
        channels: Int,
        delay: Int,
        ring: FloatArray,
        echoLow: FloatArray,
        echoHigh: FloatArray,
        lowCoeff: Float,
        highCoeff: Float,
        send: Float,
        targetSend: Float,
        dry: Float,
        targetDry: Float,
        position: Int,
    ): Int

    // ---- Unit 14 (Wave 3): MixWaveform (3-Band 12dB/oct Crossover Peak Envelope) ----
    @JvmStatic external fun mixWaveformAccumulate(
        samples: FloatArray,
        lowA: Float,
        highA: Float,
        firstBin: Double,
        binStep: Double,
        low: FloatArray,
        mid: FloatArray,
        high: FloatArray,
        filterState: FloatArray,
    ): Boolean

    // ---- Unit 15 (Wave 3): ChordRecognizer Viterbi DP Decoder ----
    @JvmStatic external fun chordViterbiDecode(
        n: Int,
        states: Int,
        noState: Int,
        beta: Double,
        defaultStay: Double,
        emFlat: DoubleArray,
        priorsFlat: DoubleArray,
        priorIndices: IntArray,
        stays: DoubleArray,
    ): IntArray?

    // ---- Unit 16 (Wave 3): DstFrameCrc (SACD DST CRC-32 Lookup Table) ----
    @JvmStatic external fun dstFrameCrc(bytes: ByteArray): Int

    // ---- Unit 17 (Wave 4): VersionAudioAligner (RMS envelope + FFT cross-correlation) ----
    @JvmStatic external fun alignComputeEnergyEnvelope(
        samples: FloatArray,
        sampleRate: Double,
        hopMs: Double,
        winMs: Double,
    ): FloatArray?

    @JvmStatic external fun alignCrossCorrelate(
        sourceEnv: FloatArray,
        targetEnv: FloatArray,
        hopMs: Double,
        maxLagSec: Double,
    ): DoubleArray?

    // ---- Unit 18 (Wave 4): BackdropBlurTransformation & Gfx.blurInPlace (3-pass box blur) ----
    @JvmStatic external fun boxBlurPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        clampRadius: Boolean,
    ): Boolean

    // ---- Unit 19 (Wave 4): Effects.GradeMap.apply (Q12 colour grading + grain + Bayer) ----
    @JvmStatic external fun applyGradeMapRows(
        buf: IntArray,
        w: Int,
        y0: Int,
        n: Int,
        gain: IntArray,
        lr: IntArray,
        lg: IntArray,
        lb: IntArray,
        sat: Int,
        curve: Boolean,
        amp: Int,
        gs: Int,
        frame: Int,
    ): Boolean

    // ---- Unit 20 (Wave 4): EnhanceFilter (5x5 Lee denoise + Catmull-Rom 4-tap cubic upscale) ----
    @JvmStatic external fun enhanceDenoiseLee(
        win: IntArray,
        w: Int,
        h: Int,
        noise: Float,
    ): Boolean

    @JvmStatic external fun enhanceUpscaleCubic(
        win: IntArray,
        ww: Int,
        wy0: Int,
        wx0: Int,
        sy0: Int,
        sy1: Int,
        ux0: Int,
        ux1: Int,
        uw: Int,
        uy0: Int,
        uy1: Int,
        hIdx: IntArray,
        hW: IntArray,
        vIdx: IntArray,
        vW: IntArray,
        up: IntArray,
    ): Boolean

    // ---- Unit 21 (Wave 5): Mp4Sidx (Fragmented MP4 sidx segment index builder) ----
    @JvmStatic external fun mp4SidxEnsure(bytes: ByteArray): ByteArray?

    // ---- Unit 22 (Wave 5): EmbeddedLyrics (MP4/FLAC/Matroska/ID3v2 binary parser) ----
    @JvmStatic external fun embeddedLyricsFromBytes(head: ByteArray): String?

    // ---- Unit 23 (Wave 5): WebmTagger (Matroska/WebM EBML binary tagger) ----
    @JvmStatic external fun webmTag(
        bytes: ByteArray,
        title: String,
        artist: String,
        album: String?,
        lyrics: String?,
        cover: ByteArray?,
        coverMime: String,
        wordLyrics: String?,
    ): ByteArray?

    // ---- Unit 24 (Wave 5): BucketMath.hash (Pure-Rust FIPS 180-4 SHA-256 hex) ----
    @JvmStatic external fun sha256Hex(bytes: ByteArray): String?

    // ---- Unit 25: Zero-cache 1024-pt Real-Time Audio Spectrum Analyzer ----
    @JvmStatic external fun liveSpectrumCreate(): Long
    @JvmStatic external fun liveSpectrumDestroy(handle: Long)
    @JvmStatic external fun liveSpectrumReset(handle: Long)
    @JvmStatic external fun liveSpectrumFeedDirect(
        handle: Long,
        buffer: java.nio.ByteBuffer,
        offset: Int,
        length: Int,
        sampleRate: Int,
        channels: Int,
    )
    @JvmStatic external fun liveSpectrumFeedBytes(
        handle: Long,
        bytes: ByteArray,
        length: Int,
        sampleRate: Int,
        channels: Int,
    )
    @JvmStatic external fun liveSpectrumFeedFloat(
        handle: Long,
        samples: FloatArray,
        frames: Int,
        sampleRate: Int,
        channels: Int,
    )
    @JvmStatic external fun liveSpectrumTick(
        handle: Long,
        outBands: FloatArray,
        dtSec: Float,
        playing: Boolean,
    ): Boolean

    // ---- Unit 26: Karaoke Rust DSP Engine (4096-pt FFT, StemCut, SCNet STFT/Shares, Vocal Mask) ----
    @JvmStatic external fun karaokeCutCreate(channels: Int): Long
    @JvmStatic external fun karaokeCutDestroy(handle: Long)
    @JvmStatic external fun karaokeCutReset(handle: Long, startSample: Long, levels: FloatArray)
    @JvmStatic external fun karaokeCutPushUntilHop(
        handle: Long,
        input: FloatArray,
        output: FloatArray,
        inFrameOffset: Int,
        maxFrames: Int,
    ): Long
    @JvmStatic external fun karaokeCutCentreSample(handle: Long): Long
    @JvmStatic external fun karaokeCutProcessHop(
        handle: Long,
        levels: FloatArray,
        leftShares: FloatArray?,
        rightShares: FloatArray?,
    )
    @JvmStatic external fun karaokeSepPrepareInput(
        left: FloatArray,
        right: FloatArray,
        outSpectrumBuffer: java.nio.ByteBuffer,
    ): FloatArray?
    @JvmStatic external fun karaokeSepSharesFromOutput(
        outSpectrumBuffer: java.nio.ByteBuffer,
        mean: Float,
        std: Float,
        frames: Int,
        outBytes: ByteArray,
    ): Boolean
    @JvmStatic external fun karaokeVocalMaskToStems(
        mask: ByteArray,
        maskFrames: Int,
        frames: Int,
        outBytes: ByteArray,
    ): Boolean
}
