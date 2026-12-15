package com.music.bitchord.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.ui.TimedLyricEntry
import com.music.bitchord.ui.TimedLyricWord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.lang.reflect.Method

/**
 * Standalone background-only multi-engine Xiaomi HyperOS Hyper Island + Android 16 Live Updates publisher.
 *
 * Runs its own lightweight coroutine loop on [Dispatchers.Default] completely independent of Compose
 * lifecycle (since Compose `collectAsStateWithLifecycle` pauses on Activity `onStop`), so minimizing
 * the app to Home immediately starts & maintains live lyrics in Hyper Island!
 * Returning to foreground (`onStart`) or force-closing (`onTaskRemoved` / `onDestroy`) immediately
 * cancels both the loop and the notification.
 */
object XiaomiHyperIslandLyrics {
    private const val CHANNEL_ID = "spotify_live_lyrics_v3"
    private const val NOTIFICATION_ID = 42092
    private const val MIN_IPC_INTERVAL_MS = 110L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var bgJob: Job? = null
    @Volatile private var bgLyricsFetchJob: Job? = null
    @Volatile private var lastBgFetchedId: String = ""
    @Volatile private var currentTrackKey: String = ""
    @Volatile private var trackStartElapsedMs: Long = 0L

    /** Called immediately from PlaybackService.onMediaItemTransition (even when app is in background!). */
    fun onTrackChanged(mediaId: String, title: String, artist: String, durationMs: Long) {
        val key = mediaId.ifBlank { "$title|$artist" }
        if (key.isBlank() || key == currentTrackKey) return
        currentTrackKey = key
        trackStartElapsedMs = SystemClock.elapsedRealtime()
        lastBgFetchedId = ""
        lastPublishedKey = ""
        SpotifyModState.floatingSongId.value = mediaId
        SpotifyModState.floatingSongTitle.value = title
        SpotifyModState.floatingSongArtist.value = artist
        SpotifyModState.floatingDurationMs.value = durationMs
        SpotifyModState.activeLyricsSongId.value = ""
        SpotifyModState.activeLyricsEntries.value = emptyList()
        SpotifyModState.activeLyricsTimed.value = emptyList()
        if (SpotifyModState.isAppInBackground.value && SpotifyModState.dynamicIslandLyricsEnabled.value && mediaId.isNotBlank()) {
            lastBgFetchedId = mediaId
            triggerBackgroundLyricsFetch(mediaId, title, artist, durationMs)
        }
    }

    @Volatile private var lastPublishedKey: String = ""
    @Volatile private var lastLineForBurst: String = ""
    @Volatile private var lastPostElapsedMs: Long = 0L
    @Volatile private var channelCreated = false

    @Volatile private var cachedSpotifyIcon: Icon? = null
    @Volatile private var cachedPendingIntent: PendingIntent? = null

    private val setPromotedMethod: Method? by lazy {
        if (Build.VERSION.SDK_INT >= 36) {
            runCatching {
                Notification.Builder::class.java.getMethod(
                    "setRequestPromotedOngoing",
                    Boolean::class.javaPrimitiveType,
                )
            }.getOrNull()
        } else null
    }
    private val setShortCriticalMethod: Method? by lazy {
        if (Build.VERSION.SDK_INT >= 36) {
            runCatching {
                Notification.Builder::class.java.getMethod("setShortCriticalText", String::class.java)
            }.getOrNull()
        } else null
    }

    /** Called from MainActivity.onStop() when the user minimizes the app to Home. */
    fun startBackgroundSync(context: Context) {
        val appCtx = context.applicationContext
        SpotifyModState.isAppInBackground.value = true
        bgJob?.cancel()
        if (!SpotifyModState.dynamicIslandLyricsEnabled.value) {
            cancel(appCtx)
            return
        }
        bgJob = scope.launch {
            while (isActive && SpotifyModState.isAppInBackground.value) {
                val enabled = SpotifyModState.dynamicIslandLyricsEnabled.value
                // Read LIVE track metadata & playhead DIRECTLY from PlaybackService ExoPlayer first (never stale in background!)
                val snap = runCatching { com.music.bitchord.playback.PlaybackHyperIslandBridge.readSnapshot() }.getOrNull()
                    ?: runCatching { SpotifyModState.liveTrackInfoReader?.invoke() }.getOrNull()
                val playing = snap?.isPlaying ?: SpotifyModState.floatingIsPlaying.value
                val mediaId = snap?.mediaId?.takeIf { it.isNotBlank() } ?: SpotifyModState.floatingSongId.value
                val title = snap?.title?.takeIf { it.isNotBlank() } ?: SpotifyModState.floatingSongTitle.value
                val artist = snap?.artist?.takeIf { it.isNotBlank() } ?: SpotifyModState.floatingSongArtist.value
                val durMs = snap?.durationMs?.takeIf { it > 0L } ?: SpotifyModState.floatingDurationMs.value
                val posMs = snap?.positionMs ?: runCatching { SpotifyModState.livePositionReader?.invoke() ?: 0L }.getOrDefault(0L)

                if (!enabled || !playing || title.isBlank()) {
                    cancel(appCtx)
                    delay(350L)
                    continue
                }

                // Auto-detect track change in background (manual Next / auto-advance / Bluetooth / notification)
                val trackKey = mediaId.ifBlank { "$title|$artist" }
                if (trackKey != currentTrackKey) {
                    currentTrackKey = trackKey
                    trackStartElapsedMs = SystemClock.elapsedRealtime()
                    lastBgFetchedId = ""
                    lastPublishedKey = ""
                    SpotifyModState.floatingSongId.value = mediaId
                    SpotifyModState.floatingSongTitle.value = title
                    SpotifyModState.floatingSongArtist.value = artist
                    SpotifyModState.floatingDurationMs.value = durMs
                    SpotifyModState.activeLyricsSongId.value = ""
                    SpotifyModState.activeLyricsEntries.value = emptyList()
                    SpotifyModState.activeLyricsTimed.value = emptyList()
                }
                if (mediaId.isNotBlank() &&
                    SpotifyModState.activeLyricsSongId.value != mediaId &&
                    lastBgFetchedId != mediaId
                ) {
                    lastBgFetchedId = mediaId
                    triggerBackgroundLyricsFetch(mediaId, title, artist, durMs)
                }

                val offsetMs = SpotifyModState.hyperIslandOffsetMs.value.toLong()
                val syncPosMs = (posMs + offsetMs).coerceAtLeast(0L)
                val mode = SpotifyModState.hyperIslandMode.value
                val maxWords = SpotifyModState.hyperIslandMaxWords.value.coerceIn(1, 4)
                val lyricsMatched = mediaId.isNotBlank() &&
                    SpotifyModState.activeLyricsSongId.value == mediaId &&
                    (SpotifyModState.activeLyricsEntries.value.isNotEmpty() || SpotifyModState.activeLyricsTimed.value.isNotEmpty())
                val (islandText, lineText, isInstrumental) = if (lyricsMatched) {
                    computeActiveIslandText(
                        entries = SpotifyModState.activeLyricsEntries.value,
                        fallbackLines = SpotifyModState.activeLyricsTimed.value,
                        posMs = syncPosMs,
                        mode = mode,
                        maxWords = maxWords,
                        fallbackTitle = title,
                    )
                } else {
                    // Exact No-Lyrics Sequence: 4s Song Title -> 3s Artist Name -> Bold Note (♫) forever until next track
                    val elapsedSinceTrack = (SystemClock.elapsedRealtime() - trackStartElapsedMs).coerceAtLeast(0L)
                    when {
                        elapsedSinceTrack < 4_000L -> Triple(title, title, false)
                        elapsedSinceTrack < 7_000L -> {
                            val art = artist.ifBlank { title }
                            Triple(art, art, false)
                        }
                        else -> Triple("♫", "$title — $artist", true)
                    }
                }
                update(
                    context = appCtx,
                    currentWord = islandText,
                    lyricLine = lineText,
                    title = title,
                    artist = artist,
                    isPlaying = true,
                    positionMs = posMs,
                    durationMs = durMs,
                    isInstrumental = isInstrumental,
                )
                delay(SpotifyModState.hyperIslandPollMs.value.toLong().coerceIn(50L, 200L))
            }
            cancel(appCtx)
        }
    }

    /** Called from MainActivity.onStart(), MainActivity.onDestroy(), and PlaybackService.onTaskRemoved()/onDestroy(). */
    private fun triggerBackgroundLyricsFetch(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
    ) {
        bgLyricsFetchJob?.cancel()
        bgLyricsFetchJob = scope.launch(Dispatchers.IO) {
            val res = runCatching {
                LyricsRepository.lyrics(
                    videoId = videoId,
                    title = title,
                    artist = artist,
                    durationMs = durationMs.coerceAtLeast(180_000L),
                )
            }.getOrNull() ?: return@launch
            if (SpotifyModState.floatingSongId.value != videoId) return@launch
            val raw = res.lines
            val entries = raw.mapIndexed { idx, line ->
                val nextTime = raw.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 4200L)
                val lineEnd = (line.sungUntilMs ?: nextTime).coerceAtLeast(line.timeMs + 400L)
                val wordList = if (line.words.isNotEmpty()) {
                    line.words.map { w -> TimedLyricWord(w.startMs, w.endMs, w.text) }
                } else {
                    val tokens = line.text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                    if (tokens.isEmpty()) emptyList() else {
                        val totalChars = tokens.sumOf { it.length.coerceAtLeast(1) }.coerceAtLeast(1)
                        val span = (lineEnd - line.timeMs).coerceAtLeast(350L)
                        var acc = 0
                        tokens.map { tok ->
                            val wLen = tok.length.coerceAtLeast(1)
                            val sMs = line.timeMs + (span * acc) / totalChars
                            acc += wLen
                            val eMs = line.timeMs + (span * acc) / totalChars
                            TimedLyricWord(sMs, eMs.coerceAtLeast(sMs + 60L), tok)
                        }
                    }
                }
                TimedLyricEntry(
                    timeMs = line.timeMs,
                    endMs = lineEnd,
                    text = line.text,
                    words = wordList,
                    isGap = line.isGap,
                )
            }
            SpotifyModState.activeLyricsTimed.value =
                raw.filter { it.text.isNotBlank() }.map { it.timeMs to it.text }
            SpotifyModState.activeLyricsEntries.value = entries
            SpotifyModState.activeLyricsSongId.value = if (entries.isNotEmpty()) videoId else ""
        }
    }

    fun stopAndCancel(context: Context) {
        SpotifyModState.isAppInBackground.value = false
        bgJob?.cancel()
        bgJob = null
        bgLyricsFetchJob?.cancel()
        bgLyricsFetchJob = null
        lastBgFetchedId = ""
        cancel(context)
    }

    fun canPostPromoted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        if (Build.VERSION.SDK_INT >= 36) {
            return runCatching {
                val m = NotificationManager::class.java.getMethod("canPostPromotedNotifications")
                (m.invoke(nm) as? Boolean) ?: true
            }.getOrDefault(true)
        }
        return nm.areNotificationsEnabled()
    }

    fun openLiveNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 36) {
            Intent("android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS").apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun update(
        context: Context,
        currentWord: String = "",
        lyricLine: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        isInstrumental: Boolean = false,
    ) {
        val enabled = SpotifyModState.dynamicIslandLyricsEnabled.value
        val inBackground = SpotifyModState.isAppInBackground.value
        if (!enabled || !inBackground || !isPlaying || (currentWord.isBlank() && lyricLine.isBlank() && title.isBlank())) {
            cancel(context)
            return
        }

        val notifType = SpotifyModState.hyperIslandNotifType.value
        val showLogo = SpotifyModState.hyperIslandShowLogo.value
        val showFullLine = SpotifyModState.hyperIslandShowFullLine.value
        val showProgress = SpotifyModState.hyperIslandShowProgress.value
        val floatAnim = SpotifyModState.hyperIslandFloatAnim.value

        val cleanLine = lyricLine.trim().ifBlank { title.trim() }.take(76)
        val cleanIsland = currentWord.trim().ifBlank { cleanLine }.take(30)
        val pct = if (durationMs > 0L) ((positionMs * 100L) / durationMs).toInt().coerceIn(0, 100) else 0
        val pctKey = if (notifType == "FOCUS_PROGRESS" && showProgress) pct / 5 else 0
        val activeBrand = SpotifyModState.brandStyle.value
        val cacheKey = "${activeBrand.id}|$notifType|$cleanIsland|$cleanLine|$title|$showLogo|$showFullLine|$showProgress|$pctKey"
        if (cacheKey == lastPublishedKey) return

        val nowElapsed = SystemClock.elapsedRealtime()
        if (lastPublishedKey.isNotEmpty() && (nowElapsed - lastPostElapsedMs) < MIN_IPC_INTERVAL_MS) {
            return
        }
        lastPublishedKey = cacheKey
        lastPostElapsedMs = nowElapsed

        val appCtx = context.applicationContext
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(nm)

        val lineChanged = cleanLine != lastLineForBurst
        lastLineForBurst = cleanLine

        val pi = cachedPendingIntent ?: PendingIntent.getActivity(
            appCtx,
            NOTIFICATION_ID,
            Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ).also { cachedPendingIntent = it }

        val subtitle = if (artist.isNotBlank()) "$title • $artist" else title
        val expandedBody = if (showFullLine && !isInstrumental && cleanLine != cleanIsland) cleanLine else subtitle
        val timeText = formatTime(positionMs)

        val focusJson = if (notifType == "STATUS_TICKER") {
            ""
        } else {
            buildFocusJson(
                notifType = notifType,
                cleanIsland = cleanIsland,
                expandedBody = expandedBody,
                timeText = timeText,
                pct = pct,
                showLogo = showLogo,
                showProgress = showProgress,
                enableFloatBurst = floatAnim && lineChanged,
            )
        }

        val extras = Bundle(6).apply {
            putString("miui.focus.ticker", cleanIsland)
            if (focusJson.isNotEmpty()) {
                putString("miui.focus.param", focusJson)
                putBoolean("miui.focus.enable", true)
            }
            if (notifType != "STATUS_TICKER") {
                putBoolean("android.requestPromotedOngoing", true)
            }
            putString("android.shortCriticalText", cleanIsland)
            val brandNotifIconRes = when (activeBrand) {
                com.music.bitchord.ui.BrandStyle.STUDIOS -> R.drawable.ic_brand_notif_studios
                com.music.bitchord.ui.BrandStyle.SPOTIFY -> R.drawable.ic_spotify_island_white
                com.music.bitchord.ui.BrandStyle.SOUNDCLOUD -> R.drawable.ic_brand_notif_soundcloud
                com.music.bitchord.ui.BrandStyle.APPLE_MUSIC -> R.drawable.ic_brand_notif_apple_music
            }
            if (showLogo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val icon = Icon.createWithResource(appCtx, brandNotifIconRes)
                putBundle("miui.focus.pics", Bundle(1).apply {
                    putParcelable("miui.focus.pic_spotify", icon)
                })
            }
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(appCtx, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(appCtx)
        }

        val category = when (notifType) {
            "MEDIA_CAPSULE", "STATUS_TICKER" -> Notification.CATEGORY_TRANSPORT
            else -> Notification.CATEGORY_PROGRESS
        }

        builder
            .setSmallIcon(
                when (activeBrand) {
                    com.music.bitchord.ui.BrandStyle.STUDIOS -> R.drawable.ic_brand_notif_studios
                    com.music.bitchord.ui.BrandStyle.SPOTIFY -> R.drawable.ic_spotify_island_white
                    com.music.bitchord.ui.BrandStyle.SOUNDCLOUD -> R.drawable.ic_brand_notif_soundcloud
                    com.music.bitchord.ui.BrandStyle.APPLE_MUSIC -> R.drawable.ic_brand_notif_apple_music
                }
            )
            .setContentTitle(cleanIsland)
            .setContentText(expandedBody)
            .setTicker(cleanIsland)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(category)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .addExtras(extras)

        if (notifType == "FOCUS_PROGRESS" && showProgress && durationMs > 0L) {
            builder.setProgress(100, pct, false)
        }

        if (Build.VERSION.SDK_INT >= 36) {
            if (notifType != "STATUS_TICKER") {
                runCatching { setPromotedMethod?.invoke(builder, true) }
            }
            runCatching { setShortCriticalMethod?.invoke(builder, cleanIsland) }
        }

        runCatching {
            val notif = builder.build()
            notif.flags = notif.flags or Notification.FLAG_ONGOING_EVENT
            nm.notify(NOTIFICATION_ID, notif)
        }
    }

    private fun computeActiveIslandText(
        entries: List<TimedLyricEntry>,
        fallbackLines: List<Pair<Long, String>>,
        posMs: Long,
        mode: String,
        maxWords: Int,
        fallbackTitle: String,
    ): Triple<String, String, Boolean> {
        if (entries.isEmpty()) {
            val line = findFallbackLine(fallbackLines, posMs)
            return if (line.isBlank()) Triple(fallbackTitle, fallbackTitle, false) else Triple(line, line, false)
        }

        var lo = 0
        var hi = entries.lastIndex
        var rawIdx = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (entries[mid].timeMs <= posMs) {
                rawIdx = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }

        if (rawIdx < 0) {
            // Only show intro dots if the lyrics actually start with a gap entry, otherwise show song title
            val first = entries.first()
            return if (first.isGap) {
                val prog = (posMs.toFloat() / first.endMs.coerceAtLeast(1000L).toFloat()).coerceIn(0f, 1f)
                val dots = formatFillDots(prog)
                Triple(dots, dots, true)
            } else {
                Triple(fallbackTitle, fallbackTitle, false)
            }
        }

        val activeEntry = entries[rawIdx]
        val trimmedText = activeEntry.text.trim()
        // Show ° ° ° -> • • • ONLY when the lyrics themselves have a gap (isGap) or explicit •••/♪ marker!
        val isLyricGap = activeEntry.isGap ||
            trimmedText.isEmpty() ||
            trimmedText == "•••" || trimmedText == "• • •" || trimmedText == "..." ||
            trimmedText == "♪" || trimmedText == "♫"

        if (isLyricGap) {
            val gapStart = activeEntry.timeMs
            val nextEntryTime = entries.getOrNull(rawIdx + 1)?.timeMs ?: activeEntry.endMs
            val span = (nextEntryTime - gapStart).coerceAtLeast(800L)
            val dots = formatFillDots(((posMs - gapStart).toFloat() / span.toFloat()).coerceIn(0f, 1f))
            return Triple(dots, dots, true)
        }

        if (mode == "FULL_LINE") return Triple(trimmedText, trimmedText, false)
        val words = activeEntry.words
        if (words.isEmpty()) return Triple(trimmedText, trimmedText, false)

        var wLo = 0
        var wHi = words.lastIndex
        var wIdx = 0
        while (wLo <= wHi) {
            val mid = (wLo + wHi) ushr 1
            if (words[mid].startMs <= posMs) {
                wIdx = mid
                wLo = mid + 1
            } else {
                wHi = mid - 1
            }
        }

        if (mode == "SINGLE_WORD") {
            val curWord = words[wIdx].text.trim()
            return Triple(curWord.ifBlank { trimmedText }, trimmedText, false)
        }

        val win = maxWords.coerceIn(1, 4)
        val startIdx = (wIdx - (win - 1)).coerceAtLeast(0)
        val rolling = words.subList(startIdx, (wIdx + 1).coerceAtMost(words.size))
            .joinToString(" ") { it.text.trim() }
            .trim()
        return Triple(rolling.ifBlank { trimmedText }, trimmedText, false)
    }

    // Uniform medium-large aligned circles ○ -> ● (identical baseline & size!)
    private fun formatFillDots(progress: Float): String = when {
        progress < 0.25f -> "○ ○ ○"
        progress < 0.50f -> "● ○ ○"
        progress < 0.75f -> "● ● ○"
        else -> "● ● ●"
    }

    private fun findFallbackLine(timed: List<Pair<Long, String>>, posMs: Long): String {
        if (timed.isEmpty()) return ""
        var lo = 0
        var hi = timed.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (timed[mid].first <= posMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return if (ans >= 0) timed[ans].second else ""
    }

    private fun buildFocusJson(
        notifType: String,
        cleanIsland: String,
        expandedBody: String,
        timeText: String,
        pct: Int,
        showLogo: Boolean,
        showProgress: Boolean,
        enableFloatBurst: Boolean,
    ): String = runCatching {
        val paramV2 = JSONObject().apply {
            put("protocol", 1)
            put("enableFloat", enableFloatBurst)
            put("updatable", true)
            put("ticker", cleanIsland)
            if (showLogo) put("tickerPic", "miui.focus.pic_spotify")
            put("aodTitle", cleanIsland)
            put("baseInfo", JSONObject().apply {
                put("type", if (notifType == "FOCUS_PROGRESS") 2 else 1)
                put("title", cleanIsland)
                put("content", expandedBody)
                put("colorTitle", "#FFFFFF")
                put("colorContent", "#CCFFFFFF")
            })
            if (notifType == "FOCUS_PROGRESS" && showProgress) {
                put("progressInfo", JSONObject().apply {
                    put("progress", pct)
                    put("colorProgress", "#1ED760")
                    put("isCCW", false)
                })
            }
            put("param_island", JSONObject().apply {
                put("islandProperty", if (notifType == "MEDIA_CAPSULE") 2 else 1)
                put("bigIslandArea", JSONObject().apply {
                    put("imageTextInfoLeft", JSONObject().apply {
                        put("type", 1)
                        if (showLogo) {
                            put("picInfo", JSONObject().apply {
                                put("type", 1)
                                put("pic", "miui.focus.pic_spotify")
                            })
                        }
                        put("textInfo", JSONObject().apply {
                            put("title", cleanIsland)
                            put("content", expandedBody)
                        })
                    })
                    if (notifType == "MEDIA_CAPSULE") {
                        put("sameWidthDigitInfo", JSONObject().apply {
                            put("digit", timeText)
                            put("content", "LIVE")
                        })
                    }
                })
                put("smallIslandArea", JSONObject().apply {
                    put("combinePicInfo", JSONObject().apply {
                        if (showLogo) {
                            put("picInfo", JSONObject().apply {
                                put("type", 1)
                                put("pic", "miui.focus.pic_spotify")
                            })
                        }
                        put("title", cleanIsland)
                    })
                })
            })
        }
        JSONObject().apply { put("param_v2", paramV2) }.toString()
    }.getOrDefault("")

    private fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
    }

    fun cancel(context: Context) {
        if (lastPublishedKey.isEmpty() && lastPostElapsedMs == 0L) return
        lastPublishedKey = ""
        lastLineForBurst = ""
        lastPostElapsedMs = 0L
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(NOTIFICATION_ID) }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (channelCreated || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val ch = NotificationChannel(
            CHANNEL_ID,
            "Spotify Live Lyrics (Hyper Island)",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Lightweight Live Updates & Hyper Island synced lyrics"
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        runCatching { nm.createNotificationChannel(ch) }
        channelCreated = true
    }
}
