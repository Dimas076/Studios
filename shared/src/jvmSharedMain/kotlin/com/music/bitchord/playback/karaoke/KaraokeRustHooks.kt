package com.music.bitchord.playback.karaoke

import java.nio.ByteBuffer

/**
 * KMP-clean hook interface letting `:shared` Karaoke DSP classes delegate hot FFT, STFT/ISTFT
 * overlap-add masking, SCNet normalization/share quantization, and vocal mask expansion to
 * Android's native Rust library (`libstudios_rust.so`) without importing Android modules.
 */
object KaraokeRustHooks {
    interface Backend {
        fun cutCreate(channels: Int): Long
        fun cutDestroy(handle: Long)
        fun cutReset(handle: Long, startSample: Long, levels: FloatArray)
        fun cutPushUntilHop(
            handle: Long,
            input: FloatArray,
            output: FloatArray,
            inFrameOffset: Int,
            maxFrames: Int,
        ): Long
        fun cutCentreSample(handle: Long): Long
        fun cutProcessHop(
            handle: Long,
            levels: FloatArray,
            leftShares: FloatArray?,
            rightShares: FloatArray?,
        )
        fun sepPrepareInput(left: FloatArray, right: FloatArray, outSpectrumBuffer: ByteBuffer): FloatArray?
        fun sepSharesFromOutput(
            outSpectrumBuffer: ByteBuffer,
            mean: Float,
            std: Float,
            frames: Int,
            outBytes: ByteArray,
        ): Boolean
        fun vocalMaskToStems(mask: ByteArray, maskFrames: Int, frames: Int, outBytes: ByteArray): Boolean
    }

    @Volatile
    var backend: Backend? = null
}
