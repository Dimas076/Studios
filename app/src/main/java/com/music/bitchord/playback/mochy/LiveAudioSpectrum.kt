package com.music.bitchord.playback.mochy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import java.nio.ByteBuffer
import java.util.Arrays
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Direct port of Mochy-Music's `playback/audio/AudioSpectrum.kt` + `BarLevels` (`CoverRing.kt`).
 *
 * - 2048-point Hann-windowed radix-2 FFT with 1024-sample hop
 * - 40 log-spaced bands from 45 Hz to 15 kHz with +3.5 dB/octave tilt around 1 kHz
 * - Dynamic range -62 dB.. -6 dB
 * - 160-frame timestamped ring buffer keyed to song presentation time (`presentationTimeUs - streamOffsetUs`)
 * - Lazy zero-overhead gate: skips all FFT math when no visualizer requested frames within `1.5s`
 * - Adaptive loudness ceiling + smoothstep + asymmetric easing (`rise = 0.045s`, `fall = 0.17s`)
 */
object LiveAudioSpectrum {
    const val BAND_COUNT = 40
    private const val FFT_SIZE = 2048
    private const val HOP = 1024
    private const val HISTORY = 160
    private const val LISTEN_WINDOW_NS = 1_500_000_000L
    private const val STALE_MS = 250L
    private const val LOW_HZ = 45f
    private const val HIGH_HZ = 15_000f
    private const val FLOOR_DB = -62f
    private const val CEILING_DB = -6f
    const val BAND_RANGE_DB = CEILING_DB - FLOOR_DB

    private val activeConsumers = AtomicInteger(0)

    @Volatile
    private var lastAskedNs = 0L

    @Volatile
    private var lastReadPositionMs = 0L

    @Volatile
    private var configuredSampleRate = 0

    // Pending mono float window and its starting song timestamp (µs)
    private val pending = FloatArray(FFT_SIZE)
    private var filled = 0
    private var pendingStartUs = Long.MIN_VALUE

    // Radix-2 FFT scratch tables (zero per-frame allocations)
    private val re = FloatArray(FFT_SIZE)
    private val im = FloatArray(FFT_SIZE)
    private val hann = FloatArray(FFT_SIZE) { i ->
        (0.5 - 0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))).toFloat()
    }
    private val cosTable = FloatArray(FFT_SIZE / 2) { i -> cos(2.0 * PI * i / FFT_SIZE).toFloat() }
    private val sinTable = FloatArray(FFT_SIZE / 2) { i -> sin(2.0 * PI * i / FFT_SIZE).toFloat() }
    private val reversed = IntArray(FFT_SIZE).also { table ->
        val bits = log2(FFT_SIZE.toDouble()).toInt()
        for (i in table.indices) table[i] = Integer.reverse(i) ushr (32 - bits)
    }

    // Band boundaries & tilt for active sample rate
    private var bandsFor = 0
    private val bandLo = FloatArray(BAND_COUNT)
    private val bandHi = FloatArray(BAND_COUNT)
    private val bandTilt = FloatArray(BAND_COUNT)

    // Timestamped ring of analysed FFT frames
    private val lock = Any()
    private val pendingLock = Any()
    private val times = LongArray(HISTORY) { Long.MIN_VALUE }
    private val frames = Array(HISTORY) { FloatArray(BAND_COUNT) }
    private var head = 0

    val isActive: Boolean
        get() = activeConsumers.get() > 0 || (System.nanoTime() - lastAskedNs <= LISTEN_WINDOW_NS)

    fun acquire() {
        lastAskedNs = System.nanoTime()
        activeConsumers.incrementAndGet()
    }

    fun release() {
        if (activeConsumers.decrementAndGet() <= 0) {
            activeConsumers.set(0)
        }
    }

    fun configure(sampleRate: Int) {
        if (sampleRate <= 0) return
        synchronized(pendingLock) {
            if (configuredSampleRate != sampleRate) {
                configuredSampleRate = sampleRate
                synchronized(lock) { clearLocked() }
                placeBands(sampleRate)
            }
        }
    }

    fun flush() {
        synchronized(pendingLock) {
            synchronized(lock) { clearLocked() }
        }
    }

    private fun clearLocked() {
        Arrays.fill(times, Long.MIN_VALUE)
        head = 0
        filled = 0
        pendingStartUs = Long.MIN_VALUE
    }

    /**
     * Feeds interleaved PCM16 from Media3 processor path when PrecisionAudioSink isn't active.
     * Stamps frames relative to the latest known playback position.
     */
    fun feedPcm16(buffer: ByteBuffer, sampleRate: Int, channels: Int) {
        if (!isActive || sampleRate <= 0 || channels <= 0) {
            synchronized(pendingLock) {
                filled = 0
                pendingStartUs = Long.MIN_VALUE
            }
            return
        }
        val rem = buffer.remaining()
        val frameBytes = channels * 2
        val frameCount = rem / frameBytes
        if (frameCount <= 0) return
        synchronized(pendingLock) {
            if (bandsFor != sampleRate) placeBands(sampleRate)
            val startUs = if (pendingStartUs != Long.MIN_VALUE) {
                pendingStartUs + filled * 1_000_000L / sampleRate
            } else {
                lastReadPositionMs * 1_000L
            }
            if (pendingStartUs == Long.MIN_VALUE) pendingStartUs = startUs
            val base = buffer.position()
            for (f in 0 until frameCount) {
                var sum = 0f
                val at = base + f * frameBytes
                for (c in 0 until channels) {
                    sum += buffer.getShort(at + c * 2) / 32768f
                }
                if (filled >= FFT_SIZE) filled = 0
                pending[filled++] = sum / channels
                if (filled == FFT_SIZE) {
                    analyse(pendingStartUs + (FFT_SIZE / 2) * 1_000_000L / sampleRate)
                    System.arraycopy(pending, HOP, pending, 0, FFT_SIZE - HOP)
                    filled = FFT_SIZE - HOP
                    pendingStartUs += HOP * 1_000_000L / sampleRate
                }
            }
        }
    }

    /**
     * Non-destructive read-only tap of interleaved Float32 PCM inside PrecisionAudioSink,
     * carrying the stream-relative presentation timestamp (`presentationTimeUs - streamOffsetUs`).
     */
    fun feedFloat32(
        samples: FloatArray,
        framesCount: Int,
        sampleRate: Int,
        channels: Int,
        presentationTimeUs: Long = Long.MIN_VALUE,
    ) {
        if (!isActive || framesCount <= 0 || channels <= 0 || sampleRate <= 0) {
            synchronized(pendingLock) {
                filled = 0
                pendingStartUs = Long.MIN_VALUE
            }
            return
        }
        synchronized(pendingLock) {
            if (bandsFor != sampleRate) placeBands(sampleRate)

            val startUs = if (presentationTimeUs != Long.MIN_VALUE && presentationTimeUs >= 0L) {
                presentationTimeUs
            } else if (pendingStartUs != Long.MIN_VALUE) {
                pendingStartUs + filled * 1_000_000L / sampleRate
            } else {
                lastReadPositionMs * 1_000L
            }

            val expected = if (pendingStartUs == Long.MIN_VALUE) {
                Long.MIN_VALUE
            } else {
                pendingStartUs + filled * 1_000_000L / sampleRate
            }
            // Gap or seek jump (>80 ms): restart window cleanly (matches Mochy AudioSpectrum.kt)
            if (expected == Long.MIN_VALUE || abs(startUs - expected) > 80_000L) {
                filled = 0
                pendingStartUs = startUs
            }

            val available = minOf(framesCount, samples.size / channels)
            for (f in 0 until available) {
                var sum = 0f
                val base = f * channels
                for (c in 0 until channels) {
                    sum += samples[base + c]
                }
                if (filled >= FFT_SIZE) filled = 0
                pending[filled++] = sum / channels
                if (filled == FFT_SIZE) {
                    analyse(pendingStartUs + (FFT_SIZE / 2) * 1_000_000L / sampleRate)
                    System.arraycopy(pending, HOP, pending, 0, FFT_SIZE - HOP)
                    filled = FFT_SIZE - HOP
                    pendingStartUs += HOP * 1_000_000L / sampleRate
                }
            }
        }
    }

    /**
     * Exact Mochy `AudioSpectrum.read(positionMs, out)`: linearly interpolates between the
     * two FFT frames surrounding [positionMs], then spreads the 40 bands across [out].
     */
    fun read(positionMs: Long, out: FloatArray): Boolean {
        lastAskedNs = System.nanoTime()
        lastReadPositionMs = positionMs
        Arrays.fill(out, 0f)
        synchronized(lock) {
            var before = -1
            var after = -1
            for (i in 0 until HISTORY) {
                val t = times[i]
                if (t == Long.MIN_VALUE) continue
                if (t <= positionMs && (before < 0 || t > times[before])) before = i
                if (t >= positionMs && (after < 0 || t < times[after])) after = i
            }
            var a = if (before >= 0) before else after
            var b = if (after >= 0) after else before
            if (a < 0 || b < 0) return false
            // If positionMs drifted beyond StaleMs (e.g. fallback path or offset mismatch),
            // check the freshest timestamped frame only when it arrived very recently.
            if (positionMs - times[a] > STALE_MS && times[b] - positionMs > STALE_MS) {
                var newest = -1
                for (i in 0 until HISTORY) {
                    val t = times[i]
                    if (t != Long.MIN_VALUE && (newest < 0 || t > times[newest])) newest = i
                }
                if (newest < 0) return false
                a = newest
                b = newest
            }
            val span = (times[b] - times[a]).toFloat()
            val t = if (span > 0f) ((positionMs - times[a]) / span).coerceIn(0f, 1f) else 0f
            val fa = frames[a]
            val fb = frames[b]
            for (k in out.indices) {
                val x = if (out.size == 1) 0f else k * (BAND_COUNT - 1f) / (out.size - 1f)
                val i0 = x.toInt().coerceAtMost(BAND_COUNT - 1)
                val i1 = (i0 + 1).coerceAtMost(BAND_COUNT - 1)
                val u = x - i0
                val va = fa[i0] + (fa[i1] - fa[i0]) * u
                val vb = fb[i0] + (fb[i1] - fb[i0]) * u
                out[k] = va + (vb - va) * t
            }
            return true
        }
    }

    private fun placeBands(rate: Int) {
        bandsFor = rate
        val binHz = rate.toFloat() / FFT_SIZE
        val high = minOf(HIGH_HZ, rate / 2f * 0.95f)
        val ratio = (high / LOW_HZ).toDouble()
        for (b in 0 until BAND_COUNT) {
            val lo = LOW_HZ * ratio.pow(b.toDouble() / BAND_COUNT).toFloat()
            val hi = LOW_HZ * ratio.pow((b + 1.0) / BAND_COUNT).toFloat()
            bandLo[b] = lo / binHz
            bandHi[b] = hi / binHz
            val centre = sqrt(lo * hi)
            bandTilt[b] = 3.5f * (ln(centre / 1000f) / ln(2f))
        }
    }

    private fun analyse(centreUs: Long) {
        for (i in 0 until FFT_SIZE) {
            val j = reversed[i]
            re[j] = pending[i] * hann[i]
            im[j] = 0f
        }
        fft()
        val frame: FloatArray
        synchronized(lock) {
            times[head] = Long.MIN_VALUE
            frame = frames[head]
        }
        val scale = 4f / FFT_SIZE
        for (b in 0 until BAND_COUNT) {
            val lo = bandLo[b]
            val hi = bandHi[b]
            var peak = 0f
            if (hi - lo < 1f) {
                val x = (lo + hi) / 2f
                val i0 = x.toInt().coerceIn(1, FFT_SIZE / 2 - 2)
                val u = x - i0
                peak = magnitude(i0) * (1f - u) + magnitude(i0 + 1) * u
            } else {
                val from = lo.toInt().coerceIn(1, FFT_SIZE / 2 - 1)
                val to = hi.toInt().coerceIn(from, FFT_SIZE / 2 - 1)
                for (i in from..to) peak = maxOf(peak, magnitude(i))
            }
            val db = 20f * log10((peak * scale).coerceAtLeast(1e-6f)) + bandTilt[b]
            frame[b] = ((db - FLOOR_DB) / (CEILING_DB - FLOOR_DB)).coerceIn(0f, 1f)
        }
        synchronized(lock) {
            times[head] = centreUs / 1000L
            head = (head + 1) % HISTORY
        }
    }

    private fun magnitude(i: Int): Float = sqrt(re[i] * re[i] + im[i] * im[i])

    private fun fft() {
        var size = 2
        while (size <= FFT_SIZE) {
            val half = size / 2
            val step = FFT_SIZE / size
            var start = 0
            while (start < FFT_SIZE) {
                var k = 0
                for (j in start until start + half) {
                    val c = cosTable[k]
                    val s = -sinTable[k]
                    val l = j + half
                    val tr = re[l] * c - im[l] * s
                    val ti = re[l] * s + im[l] * c
                    re[l] = re[j] - tr
                    im[l] = im[j] - ti
                    re[j] += tr
                    im[j] += ti
                    k += step
                }
                start += size
            }
            size *= 2
        }
    }
}

/**
 * Exact port of Mochy-Music's `BarLevels` (`CoverRing.kt`).
 * Adaptive loudness ceiling + smoothstep shaping + asymmetric exponential smoothing.
 */
@Stable
class MochyBarLevels(initialCount: Int = 28) {
    var count = initialCount
        private set
    private var targets = FloatArray(count)
    var shown = FloatArray(count)
        private set
    private var ceiling = 0.6f

    fun resize(n: Int) {
        if (n <= 0 || n == count) return
        count = n
        targets = FloatArray(n)
        shown = FloatArray(n)
    }

    fun target(n: Int): FloatArray {
        resize(n)
        return targets
    }

    fun silence() = Arrays.fill(targets, 0f)

    fun clear() {
        silence()
        Arrays.fill(shown, 0f)
    }

    fun settled(): Boolean = shown.all { it < 0.002f }

    fun ease(dt: Float) {
        var loudest = 0f
        for (v in targets) loudest = maxOf(loudest, v)
        ceiling = if (loudest > ceiling) loudest else maxOf(0.35f, ceiling - dt * 0.12f)
        val floor = ceiling - RANGE
        val rise = 1f - exp(-dt / 0.045f)
        val fall = 1f - exp(-dt / 0.17f)
        for (i in 0 until count) {
            val level = ((targets[i] - floor) / RANGE).coerceIn(0f, 1f)
            val shaped = level * level * (3f - 2f * level)
            val current = shown[i]
            shown[i] = current + (shaped - current) * (if (shaped > current) rise else fall)
        }
    }

    private companion object {
        const val RANGE = 0.62f
    }
}

@Stable
class SmoothedAudioSpectrum {
    private val bars = MochyBarLevels(LiveAudioSpectrum.BAND_COUNT)
    val bands: FloatArray get() = bars.shown
    val frame = mutableLongStateOf(0L)
    var hasSignal = false
        private set

    fun sample(count: Int, index: Int): Float {
        val b = bars.shown
        if (b.isEmpty()) return 0f
        if (count <= 1) return b[0]
        val from = index * b.size / count
        val to = ((index + 1) * b.size / count).coerceAtLeast(from + 1).coerceAtMost(b.size)
        var sum = 0f
        for (i in from until to) sum += b[i]
        return sum / (to - from)
    }

    internal fun tick(playing: Boolean, positionMs: Long, dt: Float) {
        val heard = playing && LiveAudioSpectrum.read(positionMs, bars.target(LiveAudioSpectrum.BAND_COUNT))
        hasSignal = heard
        if (!heard) bars.silence()
        bars.ease(dt)
    }

    fun isSettled(): Boolean = !hasSignal && bars.settled()
}

/**
 * Exact Mochy `SkinVisualizer.drawWave` helper (cubic Bezier wave + 18% soft fill).
 */
fun DrawScope.drawMochySpectrumWave(levels: FloatArray, color: Color, path: Path) {
    if (levels.isEmpty()) return
    val stroke = 2.5.dp.toPx()
    val usable = size.height - stroke
    fun y(i: Int) = size.height - stroke / 2f - levels[i].coerceIn(0f, 1f) * usable
    val step = size.width / (levels.size - 1).coerceAtLeast(1)
    path.reset()
    path.moveTo(0f, y(0))
    for (i in 1 until levels.size) {
        val x0 = (i - 1) * step
        val x1 = i * step
        val mid = (x0 + x1) / 2f
        path.cubicTo(mid, y(i - 1), mid, y(i), x1, y(i))
    }
    drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
    path.lineTo(size.width, size.height)
    path.lineTo(0f, size.height)
    path.close()
    drawPath(path, color.copy(alpha = color.alpha * 0.18f))
}

/**
 * Acquires Mochy's presentation-timestamped `AudioSpectrum` while visible & playing.
 * Runs cleanly on display vsync (`dt` capped at `0.1f`) and rests immediately once paused and settled.
 */
@Composable
fun rememberLiveAudioSpectrum(
    active: Boolean,
    positionMsProvider: (() -> Long)? = null,
): SmoothedAudioSpectrum {
    val state = remember { SmoothedAudioSpectrum() }
    val latestPos by androidx.compose.runtime.rememberUpdatedState(positionMsProvider)
    DisposableEffect(active) {
        if (active) LiveAudioSpectrum.acquire()
        onDispose {
            if (active) LiveAudioSpectrum.release()
        }
    }
    LaunchedEffect(active) {
        if (!active) {
            var last = 0L
            while (!state.isSettled()) {
                val now = withFrameNanos { it }
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.1f)
                last = now
                state.tick(playing = false, positionMs = latestPos?.invoke() ?: 0L, dt = dt)
                state.frame.longValue = now
            }
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.1f)
            last = now
            state.tick(playing = true, positionMs = latestPos?.invoke() ?: 0L, dt = dt)
            state.frame.longValue = now
        }
    }
    return state
}
