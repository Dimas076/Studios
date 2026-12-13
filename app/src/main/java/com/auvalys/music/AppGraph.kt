package com.auvalys.music

import android.content.Context
import com.auvalys.music.core.db.AuvalysDatabase
import com.auvalys.music.core.db.SongEntity
import com.auvalys.music.core.settings.Prefs
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Runtime registry bridging Studios' live Song objects, local URIs, and queue into
 * Auvalys's verbatim Poster & Chord features.
 */
object AuvalysStudiosRegistry {
    private val songs = ConcurrentHashMap<String, SongEntity>()
    private val localUris = ConcurrentHashMap<String, String>()
    private val orderedIds = ArrayList<String>()

    val activeSongId = MutableStateFlow("")
    val activeDurationMs = MutableStateFlow(0L)

    fun register(song: Song) {
        val id = song.videoId.ifBlank { return }
        songs[id] = SongEntity(
            id = id,
            title = song.title,
            artistNames = song.artist,
            thumbnailUrl = song.thumbnailUrl,
            durationSec = parseDurationSec(song.durationText),
        )
        song.localUri?.takeIf { it.isNotBlank() }?.let { localUris[id] = it }
        synchronized(orderedIds) {
            orderedIds.remove(id)
            orderedIds.add(0, id)
            while (orderedIds.size > 40) orderedIds.removeAt(orderedIds.lastIndex)
        }
    }

    fun registerManual(id: String, title: String, artist: String, thumbnailUrl: String?, durationSec: Int = 180) {
        if (id.isBlank()) return
        songs[id] = SongEntity(id, title, artist, thumbnailUrl, durationSec)
        synchronized(orderedIds) {
            orderedIds.remove(id)
            orderedIds.add(0, id)
            while (orderedIds.size > 40) orderedIds.removeAt(orderedIds.lastIndex)
        }
    }

    fun registerAll(list: List<Song>) {
        list.forEach { register(it) }
    }

    private fun parseDurationSec(text: String?): Int {
        if (text.isNullOrBlank()) return 180
        val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 180
        }
    }

    fun getSong(id: String): SongEntity? = songs[id]

    fun getLocalUri(id: String): String? = localUris[id]

    fun recentSongIds(): List<String> = synchronized(orderedIds) { orderedIds.toList() }
}

class AppGraph(context: Context) {
    val appContext: Context = context.applicationContext
    val db: AuvalysDatabase = AuvalysDatabase()
    val prefs: Prefs = Prefs(appContext)
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
}

@Volatile
private var sharedGraph: AppGraph? = null

val Context.graph: AppGraph
    get() = sharedGraph ?: synchronized(AppGraph::class.java) {
        sharedGraph ?: AppGraph(applicationContext).also { sharedGraph = it }
    }
