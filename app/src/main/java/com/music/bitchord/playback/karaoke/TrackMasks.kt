package com.music.bitchord.playback.karaoke

import com.music.bitchord.playback.KaraokeMaskSource
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * One track's stems, worked out a model segment at a time just ahead of where the sink is
 * asking, and let go of once it has passed them.
 *
 * Window `k` covers [STEP_SECONDS]` * k` for ~7.8 s (the model's fixed segment), so each
 * overlaps the next by ~0.5 s. The edges of a segment are the least trustworthy part of its
 * stems, so a frame reads the earlier window until [EDGE_SECONDS] into the overlap and the
 * later one after.
 *
 * A phone that falls behind (one heating up, or a seek) doesn't chase the playhead through
 * the window it is already in: it starts from the window the playhead will be in by the
 * time one is done, so the cut is back after one gap instead of trailing from then on.
 *
 * [step] does one unit of work (or none) and is driven by [KaraokeMasks] on its single
 * inference thread; [sharesAt] is called from the audio thread.
 */
class TrackMasks(
    private val durationSeconds: Double = 0.0,
    private val maxHeldWindows: Int = 12,
    private val compute: (index: Int) -> Result,
) : KaraokeMaskSource {

    class Window(val startSeconds: Double, val stems: StemSeparator.Stems) {
        val endSeconds: Double get() = startSeconds + stems.frames / MODEL_FPS
    }

    sealed interface Result {
        class Ready(val window: Window) : Result
        /** The audio for it isn't on disk yet. */
        data object NotYet : Result
        data object PastEnd : Result
        data object Failed : Result
    }

    private val windows = ConcurrentHashMap<Int, Window>()
    @Volatile private var wantedSeconds = 0.0
    @Volatile private var lastIndex = Int.MAX_VALUE
    /** How long the last window took to work out, decode included. */
    @Volatile private var computeSeconds = 0.0

    @Volatile var failed = false
        private set

    /** Nothing more to compute: every window to the end of the track is done. */
    val ended: Boolean get() = neededIndices().none { it <= lastIndex && !windows.containsKey(it) }

    /** Where the player is, from the service, so windows are worked out ahead of it before the sink asks. */
    fun playheadAt(seconds: Double) {
        wantedSeconds = seconds
    }

    /** Whether the place the sink is at has its mask. */
    val ready: Boolean get() = windowFor(wantedSeconds) != null

    /** One window computed, or false when there was nothing to do (or nothing yet possible). */
    fun step(): Boolean {
        if (failed) return false
        val playing = indexAt(wantedSeconds)
        // Keep a small rewind cushion; evict older windows only when approaching the RAM cap.
        if (windows.size >= maxHeldWindows) {
            windows.keys.filter { it < playing - 1 }.sorted().forEach { k ->
                if (windows.size >= maxHeldWindows) windows.remove(k)
            }
        }
        val index = neededIndices().firstOrNull { it <= lastIndex && !windows.containsKey(it) } ?: return false
        val began = System.nanoTime()
        return when (val result = compute(index)) {
            is Result.Ready -> {
                windows[index] = result.window
                computeSeconds = (System.nanoTime() - began) / 1e9
                true
            }
            Result.NotYet -> false
            Result.PastEnd -> { lastIndex = index - 1; false }
            Result.Failed -> { failed = true; false }
        }
    }

    override fun sharesAt(trackSample: Long, sampleRate: Int, channel: Int, into: FloatArray): Boolean {
        val seconds = trackSample.toDouble() / sampleRate
        wantedSeconds = seconds
        val window = windowFor(seconds) ?: return false
        val stems = window.stems
        val frame = ((seconds - window.startSeconds) * MODEL_FPS).roundToInt()
        if (frame !in 0 until stems.frames) return false
        // The cut's bins are at the stream's rate, the model's at 44.1 kHz: each takes the
        // model bin nearest its frequency.
        val scale = sampleRate / MODEL_RATE
        val bins = StemSeparator.BINS
        for (bin in 0 until bins) {
            val source = (bin * scale + 0.5).toInt().coerceAtMost(bins - 1)
            for (stem in 0 until StemSeparator.STEMS) {
                into[stem * bins + bin] = stems.share(stem, channel, source, frame) / 255f
            }
        }
        return true
    }

    /**
     * Prioritizes the active playhead window first for immediate Karaoke activation, then
     * preloads the first half of the song (~50% of duration, bounded by [maxHeldWindows]),
     * and once that half is buffered continues forward all the way to the end of the track.
     */
    private fun neededIndices(): IntRange {
        val ahead = if (windowFor(wantedSeconds) != null) 0.0 else computeSeconds
        val first = indexAt(wantedSeconds + ahead)
        val total = if (durationSeconds > 0.0) {
            kotlin.math.ceil(durationSeconds / STEP_SECONDS).toInt().coerceAtLeast(1)
        } else {
            first + maxHeldWindows
        }
        val halfTarget = maxOf(first + 3, (total + 1) / 2)
        val cap = maxOf(1, maxHeldWindows - 1)
        val lastWanted = if (first < halfTarget && (first..minOf(halfTarget, first + cap)).any { it <= lastIndex && !windows.containsKey(it) }) {
            minOf(halfTarget, first + cap, total - 1)
        } else {
            minOf(total - 1, first + cap)
        }
        return first..maxOf(first, lastWanted)
    }

    /** The window a frame at [seconds] reads, by index. */
    private fun indexAt(seconds: Double): Int = floor(seconds / STEP_SECONDS).toInt().let { k ->
        if (k > 0 && seconds - k * STEP_SECONDS < EDGE_SECONDS) k - 1 else k
    }

    private fun windowFor(seconds: Double): Window? {
        val k = floor(seconds / STEP_SECONDS).toInt()
        val own = windows[k]?.takeIf { seconds >= it.startSeconds && seconds < it.endSeconds }
        val earlier = windows[k - 1]?.takeIf { seconds >= it.startSeconds && seconds < it.endSeconds - EDGE_SECONDS }
        return if (own != null && (seconds - own.startSeconds >= EDGE_SECONDS || earlier == null)) own else earlier ?: own
    }

    companion object {
        const val STEP_SECONDS = 7.3
        const val EDGE_SECONDS = 0.25
        const val MODEL_RATE = StemSeparator.RATE
        const val MODEL_FPS = MODEL_RATE / StemSeparator.HOP
    }
}
