package com.auvalys.music.feature.downloads

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import com.auvalys.music.AppGraph
import com.auvalys.music.AuvalysStudiosRegistry
import com.music.bitchord.playback.AudioCache

data class DoneDownload(val path: String, val size: Long)

object DownloadEngine {
    fun doneFile(songId: String): DoneDownload? {
        val local = AuvalysStudiosRegistry.getLocalUri(songId) ?: return null
        if (local.startsWith("/")) {
            val f = java.io.File(local)
            if (f.isFile && f.length() > 0L) return DoneDownload(f.absolutePath, f.length())
        }
        return null
    }
}

object DownloadsPlugin {
    fun localUriOf(@Suppress("UNUSED_PARAMETER") graph: AppGraph, songId: String): String =
        AuvalysStudiosRegistry.getLocalUri(songId).orEmpty()
}

@OptIn(UnstableApi::class)
object SongCache {
    val active: Boolean
        get() = AudioCache.rawCacheOrNull() != null

    fun get(@Suppress("UNUSED_PARAMETER") context: Context): SimpleCache =
        AudioCache.rawCacheOrNull()
            ?: throw IllegalStateException("Studios AudioCache is not initialized")

    fun keyOf(songId: String): String =
        AudioCache.findCachedEntry(songId)?.first
            ?: AudioCache.findPartialCacheKey(songId)
            ?: songId

    fun fullyCached(songId: String): Long? =
        AudioCache.findCachedEntry(songId)?.second
}
