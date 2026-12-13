package com.auvalys.music.feature.chord

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auvalys.engine.chord.Music
import com.auvalys.music.AuvalysStudiosRegistry
import com.auvalys.music.feature.poster.PosterActivity
import com.auvalys.music.graph
import com.auvalys.music.ui.theme.AuvalysTheme
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.TimedChordEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive

object AuvalysStudiosBridgeState {
    val showAuvalysChordSheet = MutableStateFlow(false)
    val statusText = MutableStateFlow("")
}

/**
 * Pure Auvalys open-source [ChordEngine] bridge for Studios.
 * Populates [SpotifyModState.liveChordTimeline] and current chord/key state directly from
 * Auvalys's full-track [ChordView] (with Auvalys's own Transpose, Capo, Easy/Key C/Original & Diagrams).
 */
@Composable
fun AuvalysChordStudiosEffect() {
    val context = LocalContext.current
    val chordsOn by SpotifyModState.chordsEnabled.collectAsStateWithLifecycle()
    val songId by AuvalysStudiosRegistry.activeSongId.collectAsStateWithLifecycle()
    val durationMs by AuvalysStudiosRegistry.activeDurationMs.collectAsStateWithLifecycle()
    val transpose by SpotifyModState.chordTranspose.collectAsStateWithLifecycle()
    val capo by SpotifyModState.chordCapo.collectAsStateWithLifecycle()
    val showSheet by AuvalysStudiosBridgeState.showAuvalysChordSheet.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        SpotifyModState.onOpenAuvalysChordSheet = {
            AuvalysStudiosBridgeState.showAuvalysChordSheet.value = true
            val curId = AuvalysStudiosRegistry.activeSongId.value
            if (curId.isNotBlank()) {
                val sc = ChordEngine.song(context, curId)
                if (sc.status.value is ChordStatus.Failed || sc.status.value is ChordStatus.Idle) {
                    ChordEngine.want(
                        context = context,
                        graph = context.graph,
                        songId = curId,
                        durationMs = AuvalysStudiosRegistry.activeDurationMs.value.coerceAtLeast(180_000L),
                        positionMs = { ChordEngine.playingAt },
                    )
                }
            }
        }
        onDispose {
            SpotifyModState.onOpenAuvalysChordSheet = null
        }
    }

    // Clear stale chords immediately when switching songs or turning chords off
    LaunchedEffect(songId, chordsOn) {
        SpotifyModState.liveChordTimeline.value = emptyList()
        SpotifyModState.liveDetectedChord.value = ""
        SpotifyModState.livePrevChord.value = ""
        SpotifyModState.liveNextChord.value = ""
        SpotifyModState.liveDetectedKey.value = ""
        SpotifyModState.liveChordProgress.value = 0f
        SpotifyModState.liveActiveChordStartMs.value = -1L
        if (!chordsOn) {
            AuvalysStudiosBridgeState.statusText.value = ""
            SpotifyModState.auvalysChordStatus.value = ""
        }
    }

    val song = remember(songId) {
        if (songId.isNotBlank()) ChordEngine.song(context, songId) else null
    }

    // Keep ChordEngine.playingAt updated strictly on the Main thread (MediaController throws if read from background threads)
    LaunchedEffect(chordsOn, songId) {
        if (!chordsOn || songId.isBlank()) return@LaunchedEffect
        while (isActive) {
            ChordEngine.playingAt = runCatching { SpotifyModState.livePositionReader?.invoke() ?: 0L }.getOrDefault(0L)
            delay(250L)
        }
    }

    // Trigger Auvalys ChordEngine full-track + quick-look analysis when chords are enabled
    DisposableEffect(chordsOn, songId, durationMs) {
        if (chordsOn && songId.isNotBlank()) {
            ChordEngine.want(
                context = context,
                graph = context.graph,
                songId = songId,
                durationMs = durationMs.coerceAtLeast(180_000L),
                positionMs = { ChordEngine.playingAt },
            )
        }
        onDispose {
            if (songId.isNotBlank()) ChordEngine.release(songId)
        }
    }

    if (song != null) {
        val analysis by song.analysis.collectAsState()
        val user by song.user.collectAsState()
        val status by song.status.collectAsState()

        LaunchedEffect(status, analysis, chordsOn) {
            if (!chordsOn) return@LaunchedEffect
            val st = status
            val msg = when (st) {
                is ChordStatus.Ready -> "Ready (${analysis?.segments?.size ?: 0} chords)"
                is ChordStatus.Working -> "Analyzing ${(st.progress * 100).toInt()}%…"
                is ChordStatus.Waiting -> "Buffering audio…"
                is ChordStatus.NoCache -> "Audio cache required"
                is ChordStatus.Failed -> "Chord analysis unavailable"
                ChordStatus.Idle -> ""
            }
            AuvalysStudiosBridgeState.statusText.value = msg
            SpotifyModState.auvalysChordStatus.value = msg
        }

        // Sync Studio Sheet transpose/capo sliders into Auvalys ChordUser
        LaunchedEffect(songId, transpose, capo) {
            if (chordsOn && (user.transpose != transpose || (capo > 0 && user.capo != capo))) {
                ChordEngine.setUser(
                    context,
                    songId,
                    user.copy(
                        transpose = transpose.coerceIn(-6, 6),
                        capo = capo.coerceIn(0, 7),
                        capoManual = capo > 0,
                    ),
                )
            }
        }

        val view = remember(analysis, user) { analysis?.let { ChordView(it, user) } }

        // Publish Auvalys ChordView segments into SpotifyModState timeline (already transposed/capo-adjusted by Auvalys)
        LaunchedEffect(chordsOn, view) {
            if (!chordsOn || view == null) return@LaunchedEffect
            val timeline = view.segments.mapIndexedNotNull { idx, seg ->
                val name = view.shapeNames.getOrNull(idx).orEmpty()
                if (name.isBlank()) null else TimedChordEntry(seg.startMs, seg.endMs, name)
            }
            SpotifyModState.liveChordTimeline.value = timeline
            view.key?.let { k ->
                val capoTag = if (view.capo > 0) " · Capo ${view.capo}" else ""
                SpotifyModState.liveDetectedKey.value = Music.keyName(k) + capoTag
            }
        }

        // Real-time chord ticker from Auvalys ChordView
        LaunchedEffect(chordsOn, view) {
            if (!chordsOn || view == null || view.segments.isEmpty()) return@LaunchedEffect
            while (isActive) {
                val posMs = SpotifyModState.livePositionReader?.invoke() ?: 0L
                ChordEngine.playingAt = posMs
                val idx = view.segments.indexOfFirst { posMs >= it.startMs && posMs < it.endMs }
                if (idx >= 0) {
                    val cur = view.shapeNames.getOrNull(idx).orEmpty()
                    val prev = (idx - 1 downTo 0).firstNotNullOfOrNull { i ->
                        view.shapeNames.getOrNull(i)?.takeIf { it.isNotBlank() && it != cur }
                    }.orEmpty()
                    val next = (idx + 1 until view.segments.size).firstNotNullOfOrNull { i ->
                        view.shapeNames.getOrNull(i)?.takeIf { it.isNotBlank() && it != cur }
                    }.orEmpty()
                    val seg = view.segments[idx]
                    val span = (seg.endMs - seg.startMs).coerceAtLeast(100L)
                    val prog = ((posMs - seg.startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                    if (cur.isNotBlank()) {
                        SpotifyModState.liveDetectedChord.value = cur
                        SpotifyModState.livePrevChord.value = prev
                        SpotifyModState.liveNextChord.value = next
                        SpotifyModState.liveChordProgress.value = prog
                        SpotifyModState.liveActiveChordStartMs.value = seg.startMs
                    }
                } else {
                    SpotifyModState.liveChordProgress.value = 0f
                    SpotifyModState.liveActiveChordStartMs.value = -1L
                }
                delay(33L)
            }
        }

        // Authentic Auvalys ChordControls Sheet (Transpose, Capo, Easy/Key C/Original, Guitar Chord Diagrams)
        if (showSheet) {
            AuvalysTheme {
                ChordControls(
                    song = song,
                    view = view,
                    user = user,
                    onDismiss = { AuvalysStudiosBridgeState.showAuvalysChordSheet.value = false },
                )
            }
        }
    }
}

/** Launches Auvalys's authentic open-source [PosterActivity] pre-loaded with Studios' active & recent songs. */
fun launchAuvalysPoster(
    context: Context,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    songs: List<com.music.bitchord.data.model.Song> = emptyList(),
) {
    val ids = LinkedHashSet<String>()
    if (songs.isNotEmpty()) {
        AuvalysStudiosRegistry.registerAll(songs)
        songs.forEach { s ->
            if (s.videoId.isNotBlank()) ids.add(s.videoId)
        }
    } else {
        val activeId = AuvalysStudiosRegistry.activeSongId.value
        if (activeId.isNotBlank() && AuvalysStudiosRegistry.getSong(activeId) != null) {
            ids.add(activeId)
        } else if (title.isNotBlank()) {
            val syntheticId = "studios_poster_${title.hashCode()}"
            AuvalysStudiosRegistry.registerManual(
                id = syntheticId,
                title = title,
                artist = subtitle,
                thumbnailUrl = artworkUrl,
                durationSec = (AuvalysStudiosRegistry.activeDurationMs.value / 1000L).toInt().coerceAtLeast(180),
            )
            ids.add(syntheticId)
        }
        ids.addAll(AuvalysStudiosRegistry.recentSongIds())
    }
    val intent = PosterActivity.intent(context, ids.toList()).apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
