package com.auvalys.music.feature.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.media3.common.MediaItem
import com.auvalys.engine.lyrics.LyricsDoc
import com.auvalys.engine.lyrics.LyricsTimeline
import com.auvalys.music.playback.PlayerConnection

internal interface LineMarks {
    fun DrawScope.drawMarks(line: Int, layout: TextLayoutResult, active: Boolean)
    fun longPress(line: Int, layout: TextLayoutResult, offset: Offset): Boolean
    fun gapHeight(fromMs: Long, toMs: Long, kind: Int, width: Float): Int
    fun DrawScope.drawGapMarks(fromMs: Long, toMs: Long, kind: Int, width: Float, align: TextAlign, near: Boolean)
}

internal object GapKind {
    const val BETWEEN = 0
    const val INTRO = 1
    const val OUTRO = 2
}

class LyricsTicker {
    var time by mutableLongStateOf(0L)
    var frame by mutableLongStateOf(0L)
    var seeks by mutableLongStateOf(0L)
    var nowNanos = 0L
    var offsetUsed = 0L
}

data class SongLyrics(
    val songId: String,
    val doc: LyricsDoc,
    val timeline: LyricsTimeline = LyricsTimeline(doc),
)

data class LyricsLook(
    val ink: Color = Color.White,
    val fontFamily: FontFamily = FontFamily.SansSerif,
    val animations: Boolean = true,
    val align: TextAlign = TextAlign.Start,
)

@Composable
internal fun rememberLyricsLook(ink: Color = Color.White): LyricsLook = LyricsLook(ink = ink)

object PlayerHub {
    @Volatile
    var player: androidx.media3.common.Player? = null
}

data class LyricsRow(
    val gap: Boolean = false,
    val kind: Int = GapKind.BETWEEN,
    val gapFrom: Long = 0L,
    val gapTo: Long = 0L,
    val align: TextAlign = TextAlign.Start,
)

internal class LyricsBodyModel(
    val lyrics: SongLyrics,
    val look: LyricsLook,
    val ticker: LyricsTicker,
    val measurer: TextMeasurer,
    val rows: List<LyricsRow> = emptyList(),
) {
    val timeline: LyricsTimeline get() = lyrics.timeline
    var marks: LineMarks? = null
}

internal interface LyricsChords {
    @Composable
    fun on(): Boolean

    val markSpace: Float

    @Composable
    fun Marks(model: LyricsBodyModel, offsetMs: Long)

    @Composable
    fun Bar(player: PlayerConnection, item: MediaItem, ink: Color, modifier: Modifier)

    @Composable
    fun Panel(item: MediaItem, ticker: LyricsTicker, ink: Color, modifier: Modifier)

    companion object {
        @Volatile
        var hook: LyricsChords? = null
    }
}
