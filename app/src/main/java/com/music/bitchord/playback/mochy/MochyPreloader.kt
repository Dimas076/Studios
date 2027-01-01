package com.music.bitchord.playback.mochy

import android.content.Context
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.data.sources.TrackMatcher
import com.music.bitchord.playback.toSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Always-on port of Mochy-Music's `playback/Preloader.kt`.
 *
 * Preloads the next upcoming track(s) (and artwork for instant next/prev skips) automatically
 * with zero user toggle:
 * - Waits [START_DELAY_MS] (4 s) after play starts so the active song keeps full bandwidth
 * - Yields every [PLAYER_CHECK_MS] (500 ms) while ExoPlayer is buffering (`STATE_READY && !isLoading`)
 * - Automatically pauses on Android / Xiaomi Battery Saver or low battery (<= 15% unplugged)
 * - Adapts depth on metered/cellular & Data Saver (2 tracks on Wi-Fi, 1 on cellular/Data Saver)
 * - Warms high-res artwork via Coil so cover transitions on skip have zero flash
 */
object MochyPreloader {
    const val START_DELAY_MS = 4_000L
    const val PLAYER_CHECK_MS = 500L
    const val LOW_BATTERY_PERCENT = 15

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    @Volatile
    private var lastKey: List<String> = emptyList()

    fun refresh(context: Context, player: ExoPlayer) {
        val nextIndex = player.nextMediaItemIndex
        val prevIndex = player.previousMediaItemIndex
        if (nextIndex == C.INDEX_UNSET && prevIndex == C.INDEX_UNSET) {
            cancel()
            return
        }
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val metered = connectivity?.isActiveNetworkMetered ?: false
        val wifiAhead = if (metered) 1 else 2

        val upcomingSongs = if (nextIndex != C.INDEX_UNSET) {
            val end = (nextIndex + wifiAhead - 1).coerceAtMost(player.mediaItemCount - 1)
            (nextIndex..end).mapNotNull { idx ->
                runCatching { player.getMediaItemAt(idx).toSong() }.getOrNull()
            }
        } else {
            emptyList()
        }
        val prevSong = if (prevIndex != C.INDEX_UNSET && prevIndex < player.mediaItemCount) {
            runCatching { player.getMediaItemAt(prevIndex).toSong() }.getOrNull()
        } else {
            null
        }

        val orderedIds = buildList {
            upcomingSongs.forEach { add(it.videoId) }
            if (prevSong != null && prevSong.videoId !in this) add(prevSong.videoId)
        }
        if (orderedIds.isEmpty() || orderedIds == lastKey) return
        lastKey = orderedIds
        job?.cancel()

        val appContext = context.applicationContext
        job = scope.launch {
            if (isPausedByBattery(appContext)) return@launch
            if (!playerIsPlaying(player)) return@launch

            delay(START_DELAY_MS)
            coroutineContext.ensureActive()

            // Respect Data Saver: keep to 1 upcoming track
            val dataSaver = connectivity?.restrictBackgroundStatus ==
                ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
            val songsToWarm = if (dataSaver) upcomingSongs.take(1) else upcomingSongs

            // Preload artwork immediately once the playing song finishes its opening burst
            waitForPlayer(player)
            val loader = appContext.imageLoader
            (songsToWarm + listOfNotNull(prevSong)).forEach { song ->
                val url = song.thumbnailUrl.orEmpty()
                if (url.isNotBlank()) {
                    val req = ImageRequest.Builder(appContext)
                        .data(url)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build()
                    loader.enqueue(req)
                }
            }

            if (songsToWarm.isEmpty()) return@launch
            waitForPlayer(player)
            coroutineContext.ensureActive()

            // Hand upcoming queue into AudioCache so stream URL + bytes warm with safe pinning
            AudioCache.noteSongs(songsToWarm)
            AudioCache.prefetchQueue(
                songsToWarm.map { song ->
                    AudioCache.Upcoming(
                        mediaId = song.videoId,
                        target = TrackMatcher.targetOf(song),
                    )
                },
            )
        }
    }

    fun cancel() {
        lastKey = emptyList()
        job?.cancel()
        job = null
    }

    private suspend fun playerIsPlaying(player: ExoPlayer): Boolean = withContext(Dispatchers.Main) {
        runCatching { player.isPlaying }.getOrDefault(false)
    }

    private suspend fun waitForPlayer(player: ExoPlayer) {
        while (true) {
            coroutineContext.ensureActive()
            val busy = withContext(Dispatchers.Main) {
                runCatching {
                    player.playbackState != Player.STATE_READY || player.isLoading
                }.getOrDefault(false)
            }
            if (!busy) return
            delay(PLAYER_CHECK_MS)
        }
    }

    private fun isPausedByBattery(context: Context): Boolean {
        val power = context.getSystemService(PowerManager::class.java)
        if (power?.isPowerSaveMode == true) return true
        // Xiaomi HyperOS / MIUI battery saver flag (matches Mochy Preloader.kt)
        val xiaomiSaver = runCatching {
            Settings.System.getInt(context.contentResolver, "POWER_SAVE_MODE_OPEN", 0) == 1
        }.getOrDefault(false)
        if (xiaomiSaver) return true

        val battery = context.getSystemService(BatteryManager::class.java)
        val charging = battery?.isCharging ?: false
        if (!charging) {
            val pct = battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
            if (pct in 1..LOW_BATTERY_PERCENT) return true
        }
        return false
    }
}
