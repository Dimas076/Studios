package com.auvalys.music.feature.chord

import android.content.Context
import android.os.Process
import android.util.Log
import com.auvalys.engine.chord.ChordAnalysis
import com.auvalys.engine.chord.ChordEdit
import com.auvalys.engine.chord.ChordEdits
import com.auvalys.engine.chord.ChordSegment
import com.auvalys.music.AppGraph
import com.auvalys.music.feature.playback.PlaybackPrefs
import com.auvalys.music.playback.NetworkWatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import com.music.bitchord.data.innertube.StreamResolver
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext

/** Where a song's chords are. */
sealed interface ChordStatus {
    data object Idle : ChordStatus

    /** Online song waiting for the player to load it into its cache ([saver] = data saver is on: no extra loading). */
    data class Waiting(val saver: Boolean) : ChordStatus

    data class Working(val progress: Float) : ChordStatus

    data object Ready : ChordStatus

    /** Online song and the player cache is off. */
    data object NoCache : ChordStatus

    data object Failed : ChordStatus
}

/** One song's chords as the screens follow them. */
class SongChords internal constructor(val songId: String) {
    internal val analysisFlow = MutableStateFlow<ChordAnalysis?>(null)
    internal val userFlow = MutableStateFlow(ChordUser())
    internal val statusFlow = MutableStateFlow<ChordStatus>(ChordStatus.Idle)

    @Volatile internal var loaded = false

    val analysis: StateFlow<ChordAnalysis?> get() = analysisFlow
    val user: StateFlow<ChordUser> get() = userFlow
    val status: StateFlow<ChordStatus> get() = statusFlow

    /** The chords to show: the analysis with the user's edits over it. */
    fun segments(analysis: ChordAnalysis?, user: ChordUser): List<ChordSegment> = ChordEdits.apply(analysis?.segments.orEmpty(), user.edits)
}

/**
 * Runs the chord analysis on demand, one song at a time, on its own thread at background priority (it never competes
 * with playback or drawing). The song on screen goes first: asking for another song stops a run for a song that is
 * no longer wanted. While Chord mode stays open, the next song of the queue is analysed when it is already complete
 * on the phone or in the player's cache.
 */
object ChordEngine {
    private const val TAG = "AuvalysChord"

    private val thread =
        Executors.newSingleThreadExecutor { r ->
            Thread({
                // just above THREAD_PRIORITY_BACKGROUND: as low as background work goes for the scheduler, but not in
                // the throttled background group, where the analysis of a song took longer than half the song
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND + Process.THREAD_PRIORITY_MORE_FAVORABLE)
                r.run()
            }, "chord-analysis").also { it.isDaemon = true }
        }
    private val scope = CoroutineScope(SupervisorJob() + thread.asCoroutineDispatcher())

    private val songs = object : LinkedHashMap<String, SongChords>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SongChords>?): Boolean = size > 12
    }

    /** The playing position (ms), kept current by the chord bar on the main thread; read by the quick look. */
    @Volatile var playingAt: Long = 0L
    @Volatile var lastDiag: String = ""

    private var job: Job? = null
    private var jobSong: String? = null
    private var jobWanted = false

    /** The chords of [songId] (stored ones are read in the background on first use). */
    fun song(context: Context, songId: String): SongChords {
        val s = synchronized(songs) { songs.getOrPut(songId) { SongChords(songId) } }
        if (!s.loaded) {
            s.loaded = true
            val app = context.applicationContext
            scope.launch {
                ChordStore.loadAnalysis(app, songId)?.let { if (s.analysisFlow.value == null) s.analysisFlow.value = it }
                s.userFlow.value = ChordStore.loadUser(app, songId)
                if (s.analysisFlow.value?.version == ChordAnalysis.VERSION && s.statusFlow.value == ChordStatus.Idle) s.statusFlow.value = ChordStatus.Ready
            }
        }
        return s
    }

    /** Data saver applies on the current network (only songs already on the phone or in the cache are analysed). */
    fun dataSaver(graph: AppGraph): Boolean =
        graph.prefs.now(PlaybackPrefs.DataSaver) && (!graph.prefs.now(PlaybackPrefs.DataSaverMobileOnly) || NetworkWatch.metered)

    /**
     * The user has Chord open for [songId] (the playing song): analyse it unless a current analysis is stored. An
     * online song waits until the player has it in its cache.
     */
    @Synchronized
    fun want(context: Context, graph: AppGraph, songId: String, durationMs: Long, positionMs: () -> Long) {
        val s = song(context, songId)
        if (jobSong == songId && job?.isActive == true) {
            jobWanted = true
            return
        }
        stopRunning()
        jobSong = songId
        jobWanted = true
        job = scope.launch { run(context.applicationContext, graph, s, durationMs, positionMs, wanted = true) }
    }

    /** Stops the run in progress; its song goes back to idle (it can be asked for again). */
    private fun stopRunning() {
        val old = jobSong?.let { peek(it) }
        job?.cancel()
        job = null
        old?.statusFlow?.let { if (it.value is ChordStatus.Waiting || it.value is ChordStatus.Working) it.value = ChordStatus.Idle }
    }

    /** Chord mode is open and the playing song is done: the next song may go now, from the phone or the cache only. */
    @Synchronized
    fun prefetch(context: Context, graph: AppGraph, songId: String, durationMs: Long) {
        if (job?.isActive == true) return
        val s = song(context, songId)
        jobSong = songId
        jobWanted = false
        job = scope.launch { run(context.applicationContext, graph, s, durationMs, null, wanted = false) }
    }

    /**
     * Chord mode closed or the song changed: a run for [songId] that is still waiting for the cache stops (one that is
     * decoding finishes; it takes seconds and its result is kept).
     */
    @Synchronized
    fun release(songId: String) {
        val s = peek(songId) ?: return
        if (jobSong == songId && jobWanted && s.statusFlow.value is ChordStatus.Waiting) {
            job?.cancel()
            job = null
            jobSong = null
            s.statusFlow.value = ChordStatus.Idle
        }
    }

    private fun peek(songId: String): SongChords? = synchronized(songs) { songs[songId] }

    /** The user changed transposition, capo, simplification or an edit. */
    fun setUser(context: Context, songId: String, user: ChordUser) {
        val s = song(context, songId)
        s.userFlow.value = user
        val app = context.applicationContext
        scope.launch { ChordStore.saveUser(app, songId, user) }
    }

    fun edit(context: Context, songId: String, edit: ChordEdit) {
        val s = song(context, songId)
        setUser(context, songId, s.userFlow.value.let { it.copy(edits = ChordEdits.add(it.edits, edit)) })
    }

    fun clearEdit(context: Context, songId: String, startMs: Long, endMs: Long) {
        val s = song(context, songId)
        setUser(context, songId, s.userFlow.value.let { it.copy(edits = ChordEdits.remove(it.edits, startMs, endMs)) })
    }

    /**
     * One run. [positionMs] (the song on screen) asks for a quick look at the 40 s around the playing position first,
     * shown at once as a provisional result (kept in memory only) while the whole song is analysed.
     */
    private suspend fun run(app: Context, graph: AppGraph, s: SongChords, durationMs: Long, positionMs: (() -> Long)?, wanted: Boolean) {
        val began = System.nanoTime()
        // the stored analysis first (it may still be loading)
        if (s.analysisFlow.value == null) ChordStore.loadAnalysis(app, s.songId)?.let { s.analysisFlow.value = it }
        if (s.analysisFlow.value?.version == ChordAnalysis.VERSION) {
            s.statusFlow.value = ChordStatus.Ready
            return
        }
        var source: ChordAudio.Source? = null
        var tempFile: File? = null
        var firstMs = -1L
        var shown: ChordAnalysis? = null
        val ctx = coroutineContext

        val tmpDir = File(app.cacheDir, "chord_tmp").apply { mkdirs() }
        val safeId = s.songId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        var usedDirectDownload = false

        // First check Studios' own AudioCache & copy to a real local file (~20ms) so WebmOpus + MediaExtractor work cleanly
        for (attempt in 0 until 10) {
            val cacheFile = File(tmpDir, "${safeId}_cache.bin")
            val copied = runCatching {
                com.music.bitchord.playback.AudioCache.copyCachedToFile(s.songId, cacheFile)
            }.getOrDefault(false)
            if (copied && cacheFile.length() > 1024L) {
                tempFile = cacheFile
                source = ChordAudio.Source.Download(cacheFile.absolutePath)
                lastDiag = "AudioCache file (${cacheFile.length() / 1024}KB)"
                break
            }
            val (src, _) = ChordAudio.sourceOf(graph, s.songId)
            if (src != null) {
                source = src
                lastDiag = "Source hit (${src.javaClass.simpleName})"
                break
            }
            if (!wanted) return
            s.statusFlow.value = ChordStatus.Waiting(false)
            delay(300)
            if (!coroutineContext.isActive) return
        }

        // Resilient stream fetcher: uses BitChord's Http.client, tries StreamResolver -> resolveForDownload -> SourceResolver,
        // and falls back from 512KB Range chunks to plain GET if Range is rejected (403/416).
        suspend fun fetchDirectTempFile(): File? {
            usedDirectDownload = true
            val candidateUrls = mutableListOf<Pair<String, Map<String, String>>>()
            if (s.songId.startsWith("bitchord://source")) {
                runCatching {
                    val srcStream = com.music.bitchord.data.sources.SourceResolver.resolve(android.net.Uri.parse(s.songId))
                    if (srcStream != null && srcStream.url.isNotBlank()) {
                        candidateUrls.add(srcStream.url to srcStream.headers)
                    }
                }
            }
            runCatching {
                val u = StreamResolver.resolve(s.songId)
                if (u.isNotBlank()) candidateUrls.add(u to StreamResolver.mediaHeadersFor(u))
            }
            if (candidateUrls.isEmpty()) {
                runCatching {
                    val dl = StreamResolver.resolveForDownload(s.songId, 160)
                    if (dl.url.isNotBlank()) candidateUrls.add(dl.url to StreamResolver.mediaHeadersFor(dl.url))
                }
            }
            if (candidateUrls.isEmpty()) {
                lastDiag = "Stream resolve failed for ${s.songId}"
                return null
            }

            val fastHttp = com.music.bitchord.data.Http.client.newBuilder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            for ((streamUrl, headers) in candidateUrls) {
                val downloaded = runCatching {
                    s.statusFlow.value = ChordStatus.Working(0.08f)
                    val chunkSize = 512L * 1024L

                    fun buildReq(start: Long?, end: Long?): Request {
                        val rb = Request.Builder().url(streamUrl)
                        headers.forEach { (k, v) -> rb.header(k, v) }
                        if (start != null && end != null) rb.header("Range", "bytes=$start-$end")
                        return rb.build()
                    }

                    var outFile: File? = null
                    var totalLen = -1L
                    var offset = 0L
                    var rangeFailed = false

                    fastHttp.newCall(buildReq(0L, chunkSize - 1L)).execute().use { resp ->
                        if (resp.code == 403 || resp.code == 416 || (!resp.isSuccessful && resp.code != 206)) {
                            rangeFailed = true
                            return@use
                        }
                        val ctype = resp.header("Content-Type").orEmpty().lowercase()
                        val ext = when {
                            ctype.contains("webm") -> ".webm"
                            ctype.contains("mp4") || ctype.contains("m4a") || ctype.contains("aac") -> ".m4a"
                            ctype.contains("ogg") -> ".ogg"
                            ctype.contains("flac") -> ".flac"
                            ctype.contains("mpeg") || ctype.contains("mp3") -> ".mp3"
                            else -> ".webm"
                        }
                        val target = File(tmpDir, "${safeId}_dl$ext")
                        outFile = target
                        val cr = resp.header("Content-Range")
                        totalLen = cr?.substringAfter("/", "")?.toLongOrNull()
                            ?: resp.body?.contentLength()?.takeIf { it > 0L }
                            ?: -1L
                        val body = resp.body ?: error("empty body")
                        FileOutputStream(target).use { fos ->
                            val buf = ByteArray(32 * 1024)
                            body.byteStream().use { input ->
                                while (true) {
                                    if (!ctx.isActive) throw kotlin.coroutines.cancellation.CancellationException("cancelled")
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    fos.write(buf, 0, n)
                                    offset += n
                                }
                            }
                        }
                        if (resp.code == 200) totalLen = offset
                    }

                    // Fallback: plain GET without Range header if server rejected Range
                    if (rangeFailed || outFile == null) {
                        offset = 0L
                        totalLen = -1L
                        fastHttp.newCall(buildReq(null, null)).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val ctype = resp.header("Content-Type").orEmpty().lowercase()
                            val ext = when {
                                ctype.contains("webm") -> ".webm"
                                ctype.contains("mp4") || ctype.contains("m4a") || ctype.contains("aac") -> ".m4a"
                                ctype.contains("ogg") -> ".ogg"
                                ctype.contains("flac") -> ".flac"
                                ctype.contains("mpeg") || ctype.contains("mp3") -> ".mp3"
                                else -> ".webm"
                            }
                            val target = File(tmpDir, "${safeId}_dl$ext")
                            outFile = target
                            totalLen = resp.body?.contentLength()?.takeIf { it > 0L } ?: -1L
                            val body = resp.body ?: error("empty body")
                            FileOutputStream(target).use { fos ->
                                val buf = ByteArray(32 * 1024)
                                body.byteStream().use { input ->
                                    while (true) {
                                        if (!ctx.isActive) throw kotlin.coroutines.cancellation.CancellationException("cancelled")
                                        val n = input.read(buf)
                                        if (n <= 0) break
                                        fos.write(buf, 0, n)
                                        offset += n
                                        if (totalLen > 0L) {
                                            s.statusFlow.value = ChordStatus.Working(0.08f + (offset.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f) * 0.37f)
                                        }
                                    }
                                }
                            }
                            totalLen = offset
                        }
                    }

                    val target = outFile ?: return@runCatching null
                    if (totalLen > 0L) {
                        s.statusFlow.value = ChordStatus.Working(0.08f + (offset.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f) * 0.37f)
                    }

                    if (!rangeFailed && totalLen > offset && offset > 0L) {
                        FileOutputStream(target, true).use { fos ->
                            val buf = ByteArray(32 * 1024)
                            while (offset < totalLen) {
                                if (!ctx.isActive) throw kotlin.coroutines.cancellation.CancellationException("cancelled")
                                val end = minOf(offset + chunkSize - 1L, totalLen - 1L)
                                var chunkOk = false
                                for (retry in 0 until 2) {
                                    try {
                                        fastHttp.newCall(buildReq(offset, end)).execute().use { resp ->
                                            if (!resp.isSuccessful && resp.code != 206) error("HTTP ${resp.code}")
                                            val body = resp.body ?: error("empty body")
                                            body.byteStream().use { input ->
                                                while (true) {
                                                    if (!ctx.isActive) throw kotlin.coroutines.cancellation.CancellationException("cancelled")
                                                    val n = input.read(buf)
                                                    if (n <= 0) break
                                                    fos.write(buf, 0, n)
                                                    offset += n
                                                }
                                            }
                                        }
                                        chunkOk = true
                                        break
                                    } catch (e: Throwable) {
                                        if (e is kotlin.coroutines.cancellation.CancellationException) throw e
                                        if (retry == 1) throw e
                                        delay(150)
                                    }
                                }
                                if (!chunkOk) break
                                val dlFrac = (offset.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f)
                                s.statusFlow.value = ChordStatus.Working(0.08f + dlFrac * 0.37f)
                            }
                        }
                    }
                    if (target.length() > 1024L) target else null
                }.onFailure {
                    if (it is kotlin.coroutines.cancellation.CancellationException) throw it
                    Log.w(TAG, "direct stream fetch for ${s.songId} failed: ${it.message}")
                    lastDiag = "Fetch err: ${it.message}"
                }.getOrNull()
                if (downloaded != null) return downloaded
            }
            return null
        }

        if (source == null) {
            tempFile = fetchDirectTempFile()
            if (tempFile != null) {
                source = ChordAudio.Source.Download(tempFile.absolutePath)
            }
        }
        val src = source ?: run {
            if (lastDiag.isBlank()) lastDiag = "Failed: no audio cache or stream for ${s.songId}"
            s.statusFlow.value = ChordStatus.Failed
            return
        }

        s.statusFlow.value = ChordStatus.Working(if (usedDirectDownload) 0.45f else 0.05f)
        val started = System.nanoTime()
        val waited = (started - began) / 1_000_000
        val times = ChordAudio.Times()

        fun runAnalyse(target: ChordAudio.Source, progressBase: Float): Result<ChordAnalysis> =
            runCatching {
                ChordAudio.analyse(
                    app,
                    target,
                    durationMs,
                    positionMs = runCatching { positionMs?.invoke() ?: -1L }.getOrDefault(-1L),
                    provisional = { quick ->
                        if (s.analysisFlow.value == null) {
                            s.analysisFlow.value = quick
                            shown = quick
                            firstMs = (System.nanoTime() - began) / 1_000_000
                        }
                    },
                    progress = { p ->
                        s.statusFlow.value = ChordStatus.Working((progressBase + p * (1f - progressBase)).coerceIn(0f, 0.99f))
                    },
                    cancelled = { !ctx.isActive },
                    times = times,
                )
            }

        var result = runAnalyse(src, if (usedDirectDownload) 0.45f else 0.05f)
        // If cached/local decode failed for ANY reason, always retry via fresh direct stream download!
        if (result.isFailure && result.exceptionOrNull() !is kotlin.coroutines.cancellation.CancellationException && !usedDirectDownload) {
            runCatching { tempFile?.delete() }
            tempFile = fetchDirectTempFile()
            if (tempFile != null) {
                result = runAnalyse(ChordAudio.Source.Download(tempFile.absolutePath), 0.45f)
            }
        }
        runCatching { tempFile?.delete() }
        val ms = (System.nanoTime() - started) / 1_000_000
        val a = result.getOrNull()
        if (a == null) {
            val e = result.exceptionOrNull()
            if (e is kotlin.coroutines.cancellation.CancellationException) {
                s.statusFlow.value = ChordStatus.Idle
                return
            }
            Log.w(TAG, "analysing ${s.songId} failed", e)
            lastDiag = "Failed: ${result.exceptionOrNull()?.message ?: "no audio source"}"
            s.statusFlow.value = ChordStatus.Failed
            return
        }
        Log.i(TAG, "chords of ${s.songId}: ${a.durationMs / 1000} s analysed in $ms ms (${a.segments.size} chords, key ${a.key?.let { com.auvalys.engine.chord.Music.keyName(it) }}, tuning ${a.tuningCents} cents, ${"%.1f".format(java.util.Locale.ROOT, a.bpm)} BPM, from ${sourceName(src)})")
        Log.i(TAG, "chords of ${s.songId}: waited for the audio $waited ms, first chords on screen after ${if (firstMs >= 0) "$firstMs ms" else "the whole song"}; $times")
        // every chord with its start (s), 80 per log line
        a.segments.chunked(80).forEachIndexed { i, part -> Log.i(TAG, "chords of ${s.songId} [${i + 1}]: " + summary(a, part)) }
        val now = playingAt
        shown?.let { q -> Log.i(TAG, "chords of ${s.songId}: " + agreement(q, a, now)) }
        lastDiag = "OK (${a.segments.size} chords, ${ms}ms, ${sourceName(src)})"
        ChordStore.saveAnalysis(app, s.songId, a)
        // the quick look is on screen: the chord being played stays as it showed it until it ends (a quiet swap)
        val quick = shown
        s.analysisFlow.value = if (quick != null && s.analysisFlow.value === quick) keepPlaying(quick, a, now) else a
        s.statusFlow.value = ChordStatus.Ready
    }

    private fun sourceName(src: ChordAudio.Source): String =
        when (src) {
            is ChordAudio.Source.Local -> "phone file"
            is ChordAudio.Source.Download -> "download"
            is ChordAudio.Source.Cached -> "player cache"
            is ChordAudio.Source.MediaData -> "studios cache (${src.label})"
        }

    /**
     * The whole song with the chords of the quick look kept around [nowMs] (the playing position, read twice a second:
     * up to half a second late), so the chord being played does not change under the user's eyes. Only on screen;
     * the stored analysis is the whole song as it is.
     */
    internal fun keepPlaying(quick: ChordAnalysis, whole: ChordAnalysis, nowMs: Long): ChordAnalysis {
        val keep = quick.segments.filter { it.endMs > nowMs - 100 && it.startMs < nowMs + 700 }
        if (keep.isEmpty()) return whole
        val from = keep.first().startMs
        val to = keep.last().endMs
        val before = whole.segments.filter { it.startMs < from }.map { if (it.endMs > from) it.copy(endMs = from) else it }
        val after = whole.segments.filter { it.endMs > to }.map { if (it.startMs < to) it.copy(startMs = to) else it }
        return whole.copy(segments = before + keep + after)
    }

    /** How far the whole song agrees with the quick look shown before it, over the quick look's part (for the log). */
    private fun agreement(quick: ChordAnalysis, whole: ChordAnalysis, nowMs: Long): String {
        fun at(a: ChordAnalysis, t: Long) = a.segments.firstOrNull { t >= it.startMs && t < it.endMs }?.chord
        fun name(a: ChordAnalysis, t: Long) = at(a, t)?.let { com.auvalys.engine.chord.Music.chordName(it, a.keyAt(t)) } ?: "-"
        val from = quick.segments.firstOrNull()?.startMs ?: 0L
        val to = quick.segments.lastOrNull()?.endMs ?: 0L
        var same = 0
        var all = 0
        var t = from
        while (t < to) {
            all++
            if (at(quick, t) == at(whole, t)) same++
            t += 100
        }
        val keys = "key ${quick.key?.let { com.auvalys.engine.chord.Music.keyName(it) }} -> ${whole.key?.let { com.auvalys.engine.chord.Music.keyName(it) }}"
        return "the whole song agrees with the quick look on ${if (all > 0) same * 100 / all else 0}% of its ${(to - from) / 1000} s ($keys); " +
            "at the playing position ${nowMs / 100 / 10.0} s: ${name(quick, nowMs)} -> ${name(whole, nowMs)}"
    }

    /** Chords of an analysis as text (for the log). */
    private fun summary(a: ChordAnalysis, part: List<ChordSegment>): String =
        part.joinToString(" ") { seg ->
            val name = seg.chord?.let { com.auvalys.engine.chord.Music.chordName(it, a.keyAt(seg.startMs)) } ?: "N"
            "$name@${seg.startMs / 100 / 10.0}"
        }
}
