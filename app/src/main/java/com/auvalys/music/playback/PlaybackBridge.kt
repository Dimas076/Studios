package com.auvalys.music.playback

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import com.auvalys.music.AppGraph
import com.auvalys.music.AuvalysStudiosRegistry
import com.auvalys.music.feature.downloads.SongCache
import com.music.bitchord.playback.AudioCache
import java.io.File

object AtomicFiles {
    fun read(file: File): String? =
        runCatching { if (file.isFile) file.readText(Charsets.UTF_8) else null }.getOrNull()

    fun write(file: File, content: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun sweep(dir: File) {
        dir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { it.delete() }
    }
}

object NetworkWatch {
    @Volatile
    var metered: Boolean = false
}

object PlaybackFlags {
    @Volatile
    var wholeSongOnMetered: Boolean = false
}

object SongUris {
    fun cached(songId: String): String = "bitchord://play?v=$songId"

    fun song(songId: String): String {
        val local = AuvalysStudiosRegistry.getLocalUri(songId)
        if (!local.isNullOrBlank()) {
            return if (local.startsWith("/")) Uri.fromFile(File(local)).toString() else local
        }
        return "bitchord://play?v=$songId"
    }
}

@OptIn(UnstableApi::class)
object SongSources {
    fun factory(context: Context, @Suppress("UNUSED_PARAMETER") graph: AppGraph): DataSource.Factory {
        val upstream = DefaultDataSource.Factory(context.applicationContext)
        val cache = AudioCache.rawCacheOrNull() ?: return upstream
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstream)
            .setCacheKeyFactory { spec ->
                val v = spec.uri.getQueryParameter("v")
                if (!v.isNullOrBlank()) SongCache.keyOf(v) else (spec.key ?: spec.uri.toString())
            }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }
}

/** Lightweight wrapper around Studios' current playback position & queue for ChordUi. */
class PlayerConnection(
    val player: Player? = null,
    private val positionProvider: () -> Long = { player?.currentPosition ?: 0L },
    private val durationProvider: () -> Long = { player?.duration?.coerceAtLeast(0L) ?: 0L },
) {
    val currentPosition: Long get() = positionProvider()
    val duration: Long get() = durationProvider()
    val currentMediaItem: MediaItem? get() = player?.currentMediaItem
    val queue: List<MediaItem> get() = emptyList()
    val playOrder: List<Int> get() = emptyList()
    val index: Int get() = -1
    fun positionMs(): Long = positionProvider()
    val durationMs: Long get() = durationProvider()
}
