package com.music.bitchord.ui.player.mochy

import com.music.bitchord.ui.tr
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Matrix
import android.media.AudioManager
import android.os.BatteryManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.music.bitchord.R
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// Exact Mochy-Music iPod Classic implementation (vid1_021442.mp4 + ipod/*.kt)

private const val ScreenLeft = 43f / 572f
private const val ScreenWidth = 486f / 572f
private const val ScreenAspect = 367f / 486f
private const val WheelShare = 375f / 572f
private const val BodyAspect = 1248f / 572f
private const val BezelShare = 6f / 486f
private const val ScreenCornerShare = 0.045f
private const val CenterRatio = 0.467f
private const val DeadZone = 0.22f
private const val Notch = (2 * PI / 24).toFloat()
private const val HoldMs = 450L
private const val MenuHoldMoreMs = 450L
private const val ScanRepeatMs = 180L
private const val StreakGapMs = 160L
private const val SlideMs = 300
private const val MockScreenWidth = 474f
private const val MockHeader = 28f
private const val MockRow = 46.6f
private const val MockArtRow = 60f
private const val TiltTop = 0.055f
private const val TiltBottom = 0.945f
private const val ReflectionStrength = 0.62f

@Immutable
private class IpodBodyColors(val top: Color, val bottom: Color, val chevron: Color, val bezel: Color, val light: Boolean)

@Immutable
private class IpodWheelColors(val face: Color, val edge: Color, val ink: Color, val center: Color, val centerPressed: Color, val pressGlow: Color)

@Immutable
private class IpodScreenColors(
    val background: Color,
    val ink: Color,
    val softInk: Color,
    val quietInk: Color,
    val header: Brush,
    val headerLine: Color,
    val track: Brush,
    val trackLine: Color,
    val scrollTrack: Brush,
    val artBlank: Color,
)

@Immutable
private class IpodLook(
    val body: IpodBodyColors,
    val wheel: IpodWheelColors,
    val screen: IpodScreenColors,
    val shadow: Boolean = true,
)

private val SilverBody = IpodBodyColors(Color(0xFFF6F6F6), Color(0xFFDCDCDC), Color(0xFF424242), Color(0xFF3E3E3E), light = true)
private val BlackBody = IpodBodyColors(Color(0xFF7D7C7D), Color(0xFF1E1E1E), Color(0xFFE0E0E0), Color(0xFF0E0E0E), light = false)
private val DarkBody = IpodBodyColors(Color.Black, Color.Black, Color(0xFF5E5E5E), Color(0xFF1C1C1C), light = false)

private val WhiteWheel = IpodWheelColors(Color.White, Color(0xFFB9B9B9), Color(0xFFAFAFAF), Color(0xFFE6E6E6), Color(0xFFD4D4D4), Color(0x14000000))
private val BlackWheel = IpodWheelColors(Color(0xFF2A2A2A), Color(0xFF1A1A1A), Color.White, Color(0xFF7D7C7D), Color(0xFF656465), Color(0x1FFFFFFF))
private val RedWheel = IpodWheelColors(Color(0xFFDE2029), Color(0xFF1A1A1A), Color.White, Color(0xFF5D5C5D), Color(0xFF4A494A), Color(0x24FFFFFF))
private val DarkWheel = IpodWheelColors(Color(0xFF121212), Color(0xFF242424), Color(0xFF8A8A8A), Color(0xFF050505), Color(0xFF1C1C1C), Color(0x14FFFFFF))

private val LightScreen = IpodScreenColors(
    background = Color.White,
    ink = Color.Black,
    softInk = Color(0xFF6F6F6F),
    quietInk = Color(0xFF8A8A8A),
    header = Brush.verticalGradient(listOf(Color(0xFFFDFDFD), Color(0xFFE2E4E6), Color(0xFFA9AEB3))),
    headerLine = Color(0xFF8C8C8C),
    track = Brush.verticalGradient(listOf(Color(0xFFFDFDFD), Color(0xFFE6E6E6), Color(0xFFD4D4D4), Color(0xFFF2F2F2))),
    trackLine = Color(0xFFC4C4C4),
    scrollTrack = Brush.horizontalGradient(listOf(Color(0xFFDADADA), Color(0xFFF6F6F6), Color(0xFFDADADA))),
    artBlank = Color(0xFFD9D9D9),
)

private val DarkScreen = IpodScreenColors(
    background = Color(0xFF0B0B0B),
    ink = Color(0xFFF2F2F2),
    softInk = Color(0xFF9C9C9C),
    quietInk = Color(0xFF6A6A6A),
    header = Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF242424), Color(0xFF151515))),
    headerLine = Color(0xFF2E2E2E),
    track = Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF262626), Color(0xFF1C1C1C), Color(0xFF2E2E2E))),
    trackLine = Color(0xFF444444),
    scrollTrack = Brush.horizontalGradient(listOf(Color(0xFF1E1E1E), Color(0xFF2E2E2E), Color(0xFF1E1E1E))),
    artBlank = Color(0xFF222222),
)

private fun ipodLookOf(themeKey: String): IpodLook = when (themeKey) {
    "BLACK" -> IpodLook(BlackBody, BlackWheel, LightScreen)
    "U2" -> IpodLook(BlackBody, RedWheel, LightScreen)
    "TRUE_DARK" -> IpodLook(DarkBody, DarkWheel, DarkScreen, shadow = false)
    else -> IpodLook(SilverBody, WhiteWheel, LightScreen)
}

private val PlayBrush = Brush.verticalGradient(listOf(Color(0xFF9AD6FF), Color(0xFF2A8BDD)))
private val BatteryShell = Color(0xFF6E6E6E)
private val BatteryFull = Brush.verticalGradient(listOf(Color(0xFFD9F5B6), Color(0xFF9BD563), Color(0xFF6DAE34)))
private val BatteryLow = Brush.verticalGradient(listOf(Color(0xFFFFC2B8), Color(0xFFF0624D), Color(0xFFC9311F)))
private val SelectionBrush = Brush.verticalGradient(listOf(Color(0xFF61B1FF), Color(0xFF3A91EB), Color(0xFF176FD3)))
private val FillBrush = Brush.verticalGradient(listOf(Color(0xFF83C7FF), Color(0xFF3D96EB), Color(0xFF1C75CE)))
private val SidebarShadowBrush = Brush.horizontalGradient(listOf(Color(0x36000000), Color(0x14000000), Color.Transparent))
private val SlideEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val FlowGlideSpring = spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)

@Immutable
private class IpodGeometry(
    val body: Rect,
    val corner: Float,
    val unit: Float,
    val chevron: Offset,
    val screen: Rect,
    val wheel: Rect,
) {
    val bezel: Float get() = screen.width * BezelShare
    val screenCorner: Float get() = screen.width * ScreenCornerShare
}

private fun ipodPhoneGeometry(w: Float, h: Float, top: Float, bottom: Float): IpodGeometry {
    val chevron = Offset(w / 2f, top + w * 0.064f)
    val floor = h - bottom
    val screenTop = chevron.y + w * 0.091f
    val screen = Rect(w * ScreenLeft, screenTop, w * (ScreenLeft + ScreenWidth), screenTop + w * ScreenWidth * ScreenAspect)
    val diameter = minOf(w * WheelShare, (floor - screen.bottom) * 0.84f).coerceAtLeast(1f)
    val cy = (screen.bottom + (h - screen.bottom) * 0.548f).coerceAtMost(floor - diameter / 2f - w * 0.04f)
    return IpodGeometry(Rect(0f, 0f, w, h), 0f, w, chevron, screen, Rect(Offset(w / 2f, cy), diameter / 2f))
}

private fun ipodDeviceGeometry(w: Float, h: Float, top: Float, bottom: Float): IpodGeometry {
    val room = (h - top - bottom).coerceAtLeast(1f)
    val bodyW = minOf(w * 0.88f, room * 0.94f / BodyAspect).coerceAtLeast(1f)
    val bodyH = bodyW * BodyAspect
    val body = Rect(Offset((w - bodyW) / 2f, top + (room - bodyH) / 2f), Size(bodyW, bodyH))
    val screenTop = body.top + bodyW * 0.1976f
    val screenLeft = body.left + bodyW * ScreenLeft
    val wheel = Rect(Offset(body.center.x, body.top + bodyW * 1.5752f), bodyW * WheelShare / 2f)
    val screenBottom = screenTop + bodyW * ScreenWidth * ScreenAspect
    return IpodGeometry(body, bodyW * 0.1224f, bodyW, Offset(body.center.x, body.top + bodyW * 0.1066f), Rect(screenLeft, screenTop, screenLeft + bodyW * ScreenWidth, screenBottom), wheel)
}

@Immutable
private class IpodScale(val width: Dp, val height: Dp, private val fontScale: Float) {
    fun dp(mock: Float): Dp = width * (mock / MockScreenWidth)
    fun sp(mock: Float): TextUnit = (dp(mock).value / fontScale.coerceAtLeast(0.5f)).sp
    val header: Dp get() = dp(MockHeader)
    val content: Dp get() = (height - header).coerceAtLeast(1.dp)
    fun rows(art: Boolean): Int = (content / dp(if (art) MockArtRow else MockRow)).roundToInt().coerceAtLeast(3)
    fun rowHeight(art: Boolean): Dp = content / rows(art)
}

private fun Modifier.placeIpodRect(rect: Rect, density: Density): Modifier = with(density) {
    offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
        .size(rect.width.toDp(), rect.height.toDp())
}

// Menu model
private sealed class IpodPage(val title: String) {
    data object Main : IpodPage("Beryl")
    data object Music : IpodPage("Music")
    data object NowPlaying : IpodPage("Now Playing")
    data object CoverFlow : IpodPage("Cover Flow")
    data object Playlists : IpodPage("Queue")
    data object Artists : IpodPage("Artists")
    data object Albums : IpodPage("Albums")
    data object Songs : IpodPage("Songs")
    data object LikedSongs : IpodPage("Liked Songs")
    data class AlbumTracks(val name: String, val tracks: List<Pair<Int, Song>>) : IpodPage(name)
    data class ArtistTracks(val name: String, val tracks: List<Pair<Int, Song>>) : IpodPage(name)
    val isSidebar: Boolean get() = this == Main || this == Music
}

private sealed interface IpodPick {
    class Open(val page: IpodPage) : IpodPick
    class Play(val queueIndex: Int) : IpodPick
    data object Shuffle : IpodPick
}

@Immutable
private data class IpodRow(
    val key: String,
    val title: String,
    val pick: IpodPick?,
    val subtitle: String? = null,
    val art: String? = null,
) {
    val opensPage: Boolean get() = pick is IpodPick.Open
}

@Stable
private class IpodMenuEntry(val page: IpodPage, val id: Long, initialRows: List<IpodRow> = emptyList(), val artRows: Boolean = false) {
    var rows by mutableStateOf(initialRows)
    var selected by mutableIntStateOf(0)
    var first by mutableIntStateOf(0)
    var visibleRows = 7
    fun move(steps: Int): Boolean {
        val count = rows.size
        if (count == 0) return false
        val target = (selected + steps).coerceIn(0, count - 1)
        if (target == selected) return false
        selected = target
        clamp()
        return true
    }
    fun clamp() {
        val last = (rows.size - 1).coerceAtLeast(0)
        if (selected > last) selected = last
        val maxFirst = (rows.size - visibleRows).coerceAtLeast(0)
        val hi = minOf(selected, maxFirst)
        val lo = (selected - visibleRows + 1).coerceIn(0, hi)
        first = first.coerceIn(lo, hi)
    }
}

private val IpodMainRows = listOf(
    IpodRow("coverflow", "Cover Flow", IpodPick.Open(IpodPage.CoverFlow)),
    IpodRow("music", "Music", IpodPick.Open(IpodPage.Music)),
    IpodRow("now", "Now Playing", IpodPick.Open(IpodPage.NowPlaying)),
)

private val IpodMusicRows = listOf(
    IpodRow("playlists", "Queue", IpodPick.Open(IpodPage.Playlists)),
    IpodRow("artists", "Artists", IpodPick.Open(IpodPage.Artists)),
    IpodRow("albums", "Albums", IpodPick.Open(IpodPage.Albums)),
    IpodRow("songs", "Songs", IpodPick.Open(IpodPage.Songs)),
    IpodRow("liked", "Liked Songs", IpodPick.Open(IpodPage.LikedSongs)),
    IpodRow("shuffle", "Shuffle Songs", IpodPick.Shuffle),
    IpodRow("coverflow", "Cover Flow", IpodPick.Open(IpodPage.CoverFlow)),
)

private enum class IpodBar { PROGRESS, VOLUME, SCRUB }

@Stable
private class IpodNowPlayingState {
    var bar by mutableStateOf(IpodBar.PROGRESS)
    var volume by mutableFloatStateOf(0.6f)
    var scrubMs by mutableLongStateOf(-1L)
    var touchedAt by mutableLongStateOf(0L)
}

@Stable
private class IpodNavigator(private val scope: CoroutineScope) {
    private var nextId = 0L
    val stack = mutableStateListOf(
        IpodMenuEntry(IpodPage.Main, nextId++, IpodMainRows),
        IpodMenuEntry(IpodPage.NowPlaying, nextId++),
    )
    var leaving by mutableStateOf<IpodMenuEntry?>(null)
        private set
    var forward by mutableStateOf(true)
        private set
    val slide = Animatable(1f)
    val top: IpodMenuEntry get() = stack.last()

    fun push(page: IpodPage, rows: List<IpodRow> = emptyList(), artRows: Boolean = false): IpodMenuEntry {
        val e = IpodMenuEntry(page, nextId++, rows, artRows)
        leaving = top
        stack.add(e)
        forward = true
        playSlide()
        return e
    }
    fun back(): Boolean {
        if (stack.size <= 1) return false
        leaving = stack.removeAt(stack.lastIndex)
        forward = false
        playSlide()
        return true
    }
    fun backToMain() {
        if (stack.size <= 1) return
        leaving = top
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        forward = false
        playSlide()
    }
    fun showNowPlaying() {
        if (top.page != IpodPage.NowPlaying) push(IpodPage.NowPlaying)
    }
    private fun playSlide() {
        scope.launch {
            slide.snapTo(0f)
            withFrameNanos { }
            slide.animateTo(1f, tween(SlideMs, easing = SlideEasing))
            leaving = null
        }
    }
}

private data class IpodAlbumItem(val id: String, val title: String, val artist: String, val cover: String?, val tracks: List<Pair<Int, Song>>)

@Composable
fun MochyIpodStyle(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    actions: MochyPlayerActions,
    modifier: Modifier = Modifier,
) {
    val themeKey by SpotifyModState.mochyIpodTheme.collectAsStateWithLifecycle()
    val look = remember(themeKey) { ipodLookOf(themeKey) }
    val density = LocalDensity.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val bars = WindowInsets.systemBars
    val topInset = bars.getTop(density)
    val bottomInset = bars.getBottom(density)
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    val nav = remember(scope) { IpodNavigator(scope) }
    val npState = remember { IpodNowPlayingState() }
    val batteryLevel by rememberIpodBatteryLevel(live = !session.isPreview)
    var menuOpen by remember { mutableStateOf(false) }

    // Cover Flow state
    val flowPos = remember { Animatable(0f) }
    val flowFlip = remember { Animatable(0f) }
    var flowIndex by remember { mutableIntStateOf(0) }
    var flowFlipped by remember { mutableStateOf(false) }
    val flowBackEntry = remember { IpodMenuEntry(IpodPage.CoverFlow, -1L) }

    // Build dynamic album/artist/song lists from live queue
    val queueList = remember(session.queue, session.song) {
        if (session.queue.isNotEmpty()) session.queue else listOf(session.song)
    }
    val albums = remember(queueList) {
        val grouped = queueList.mapIndexed { idx, s -> idx to s }.groupBy { (_, s) ->
            s.albumName?.takeIf { it.isNotBlank() } ?: s.title
        }
        grouped.entries.map { (name, list) ->
            val first = list.first().second
            IpodAlbumItem(name, name, first.artist, first.thumbnailUrl, list)
        }
    }
    val artists = remember(queueList) {
        queueList.mapIndexed { idx, s -> idx to s }.groupBy { (_, s) -> s.artist.ifBlank { "Unknown" } }
    }

    // Timeout to revert VOLUME / SCRUB bar back to PROGRESS
    LaunchedEffect(npState.bar, npState.touchedAt) {
        if (npState.bar != IpodBar.PROGRESS) {
            delay(2200L)
            if (npState.bar == IpodBar.SCRUB && npState.scrubMs >= 0L) {
                actions.onSeekTo(npState.scrubMs)
            }
            npState.bar = IpodBar.PROGRESS
            npState.scrubMs = -1L
        }
    }

    fun rowsForPage(page: IpodPage): Pair<List<IpodRow>, Boolean> = when (page) {
        IpodPage.Main -> IpodMainRows to false
        IpodPage.Music -> IpodMusicRows to false
        IpodPage.Playlists, IpodPage.Songs -> queueList.mapIndexed { i, s ->
            IpodRow("song_$i", s.title, IpodPick.Play(i), s.artist, s.thumbnailUrl)
        } to true
        IpodPage.LikedSongs -> {
            val liked = if (session.liked) listOf(session.queueIndex.coerceAtLeast(0) to session.song) else emptyList()
            if (liked.isEmpty()) listOf(IpodRow("empty", "No liked songs yet", null)) to false
            else liked.map { (i, s) -> IpodRow("liked_$i", s.title, IpodPick.Play(i), s.artist, s.thumbnailUrl) } to true
        }
        IpodPage.Albums -> albums.map { a ->
            IpodRow("alb_${a.id}", a.title, IpodPick.Open(IpodPage.AlbumTracks(a.title, a.tracks)), a.artist, a.cover)
        } to true
        IpodPage.Artists -> artists.entries.map { (name, list) ->
            IpodRow("art_$name", name, IpodPick.Open(IpodPage.ArtistTracks(name, list)), "${list.size} songs", list.first().second.thumbnailUrl)
        } to true
        is IpodPage.AlbumTracks -> page.tracks.map { (i, s) ->
            IpodRow("at_$i", s.title, IpodPick.Play(i), s.artist, s.thumbnailUrl)
        } to false
        is IpodPage.ArtistTracks -> page.tracks.map { (i, s) ->
            IpodRow("ar_$i", s.title, IpodPick.Play(i), s.albumName ?: s.artist, s.thumbnailUrl)
        } to false
        else -> emptyList<IpodRow>() to false
    }

    fun executePick(pick: IpodPick?) {
        when (pick) {
            is IpodPick.Open -> {
                if (pick.page == IpodPage.CoverFlow) {
                    flowFlipped = false
                    scope.launch { flowFlip.snapTo(0f) }
                    nav.push(IpodPage.CoverFlow)
                } else if (pick.page == IpodPage.NowPlaying) {
                    nav.showNowPlaying()
                } else {
                    val (rows, art) = rowsForPage(pick.page)
                    nav.push(pick.page, rows, art)
                }
            }
            is IpodPick.Play -> {
                actions.onJumpToQueue(pick.queueIndex)
                nav.showNowPlaying()
            }
            IpodPick.Shuffle -> {
                if (!session.shuffleEnabled) actions.onToggleShuffle()
                nav.showNowPlaying()
            }
            null -> Unit
        }
    }

    fun onWheelNotch(steps: Int) {
        val top = nav.top
        when (top.page) {
            IpodPage.NowPlaying -> {
                val now = android.os.SystemClock.uptimeMillis()
                npState.touchedAt = now
                if (npState.bar == IpodBar.SCRUB) {
                    val dur = session.safeDurationMs
                    val cur = if (npState.scrubMs >= 0L) npState.scrubMs else position.positionMs()
                    val stepMs = (dur / 60L).coerceIn(2_000L, 12_000L)
                    npState.scrubMs = (cur + steps * stepMs).coerceIn(0L, dur)
                } else {
                    audioManager?.let { am ->
                        runCatching {
                            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val nextVol = (curVol + steps.coerceIn(-1, 1)).coerceIn(0, maxVol)
                            val appliedVol = if (runCatching {
                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                }.isSuccess
                            ) {
                                nextVol
                            } else {
                                curVol
                            }
                            npState.volume = appliedVol.toFloat() / maxVol.toFloat()
                            npState.bar = IpodBar.VOLUME
                        }
                    }
                }
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            IpodPage.CoverFlow -> {
                if (flowFlipped) {
                    if (flowBackEntry.move(steps)) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (albums.isNotEmpty()) {
                    val next = (flowIndex + steps).coerceIn(0, albums.lastIndex)
                    if (next != flowIndex) {
                        flowIndex = next
                        scope.launch { flowPos.animateTo(next.toFloat(), FlowGlideSpring) }
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            else -> {
                if (top.move(steps)) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun onWheelCenter() {
        val top = nav.top
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        when (top.page) {
            IpodPage.NowPlaying -> {
                npState.touchedAt = android.os.SystemClock.uptimeMillis()
                npState.bar = if (npState.bar == IpodBar.SCRUB) {
                    if (npState.scrubMs >= 0L) actions.onSeekTo(npState.scrubMs)
                    npState.scrubMs = -1L
                    IpodBar.PROGRESS
                } else {
                    npState.scrubMs = position.positionMs()
                    IpodBar.SCRUB
                }
            }
            IpodPage.CoverFlow -> {
                if (flowFlipped) {
                    val row = flowBackEntry.rows.getOrNull(flowBackEntry.selected)
                    executePick(row?.pick)
                } else {
                    val alb = albums.getOrNull(flowIndex) ?: return
                    flowBackEntry.rows = alb.tracks.map { (i, s) -> IpodRow("cf_$i", s.title, IpodPick.Play(i), s.artist, s.thumbnailUrl) }
                    flowBackEntry.selected = 0
                    flowBackEntry.first = 0
                    flowFlipped = true
                    scope.launch { flowFlip.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 240f)) }
                }
            }
            else -> {
                val row = top.rows.getOrNull(top.selected)
                executePick(row?.pick)
            }
        }
    }

    fun onWheelMenu() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (nav.top.page == IpodPage.CoverFlow && flowFlipped) {
            flowFlipped = false
            scope.launch { flowFlip.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 240f)) }
            return
        }
        if (!nav.back()) {
            menuOpen = !menuOpen
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val wholeDevice = minOf(maxWidth, maxHeight) >= 600.dp || maxWidth > maxHeight * 0.62f
        val geometry = remember(w, h, topInset, bottomInset, wholeDevice) {
            if (wholeDevice) ipodDeviceGeometry(w, h, topInset.toFloat(), bottomInset.toFloat())
            else ipodPhoneGeometry(w, h, topInset.toFloat(), bottomInset.toFloat())
        }

        // Metallic aluminum chassis with soft edge shading
        Box(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val body = geometry.body
                    val corner = CornerRadius(geometry.corner)
                    val fill = Brush.verticalGradient(listOf(look.body.top, look.body.bottom), startY = body.top, endY = body.bottom)
                    val shadeDown = if (look.shadow) Brush.verticalGradient(
                        0f to Color(0x0D000000), 0.03f to Color.Transparent, 0.86f to Color.Transparent, 1f to Color(0x3A000000),
                        startY = body.top, endY = body.bottom,
                    ) else null
                    val shadeSides = if (look.shadow) Brush.horizontalGradient(
                        0f to Color(0x1C000000), 0.045f to Color.Transparent, 0.955f to Color.Transparent, 1f to Color(0x1C000000),
                        startX = body.left, endX = body.right,
                    ) else null
                    onDrawBehind {
                        if (wholeDevice) drawRect(Color.Black)
                        drawRoundRect(fill, body.topLeft, body.size, corner)
                        shadeDown?.let { drawRoundRect(it, body.topLeft, body.size, corner) }
                        shadeSides?.let { drawRoundRect(it, body.topLeft, body.size, corner) }
                    }
                },
        )

        // Top dismiss chevron (exact Mochy vid1!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset {
                    IntOffset((geometry.chevron.x - 24.dp.toPx()).roundToInt(), (geometry.chevron.y - 18.dp.toPx()).roundToInt())
                }
                .size(48.dp, 36.dp)
                .clickable(enabled = !session.isPreview) { actions.onDismissPlayer() },
        ) {
            Image(
                painter = painterResource(R.drawable.expand_more),
                contentDescription = "Close",
                colorFilter = ColorFilter.tint(look.body.chevron),
                modifier = Modifier.size(with(density) { (geometry.unit * 0.072f).toDp() }),
            )
        }

        // Recessed LCD screen frame
        val bezel = geometry.bezel
        val glass = Rect(
            geometry.screen.left + bezel,
            geometry.screen.top + bezel,
            geometry.screen.right - bezel,
            geometry.screen.bottom - bezel,
        )
        Box(
            Modifier
                .placeIpodRect(geometry.screen, density)
                .clip(RoundedCornerShape(with(density) { geometry.screenCorner.toDp() }))
                .background(look.body.bezel),
        )
        val glassW = with(density) { glass.width.toDp() }
        val glassH = with(density) { glass.height.toDp() }
        val ipodScale = remember(glassW, glassH, density.fontScale) { IpodScale(glassW, glassH, density.fontScale) }

        Box(
            Modifier
                .placeIpodRect(glass, density)
                .clip(RoundedCornerShape(with(density) { (geometry.screenCorner - bezel * 0.6f).coerceAtLeast(1f).toDp() }))
                .background(look.screen.background),
        ) {
            Column(Modifier.fillMaxSize()) {
                IpodHeaderBar(
                    title = nav.top.page.title,
                    isPlaying = session.isPlaying,
                    batteryLevel = batteryLevel,
                    look = look.screen,
                    scale = ipodScale,
                )
                IpodPagesHost(
                    nav = nav,
                    background = look.screen.background,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) { entry ->
                    when (entry.page) {
                        IpodPage.Main, IpodPage.Music -> {
                            Row(Modifier.fillMaxSize()) {
                                IpodMenuListPane(
                                    entry = entry,
                                    look = look.screen,
                                    scale = ipodScale,
                                    interactive = !session.isPreview,
                                    onTapRow = { idx ->
                                        entry.selected = idx
                                        executePick(entry.rows.getOrNull(idx)?.pick)
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                Box(Modifier.weight(1f).fillMaxHeight().background(look.screen.artBlank)) {
                                    val previewArt = when (entry.page) {
                                        IpodPage.Main -> session.song.thumbnailUrl
                                        else -> albums.getOrNull(entry.selected % albums.size.coerceAtLeast(1))?.cover ?: session.song.thumbnailUrl
                                    }
                                    AsyncImage(
                                        model = previewArt,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        Modifier
                                            .align(Alignment.CenterStart)
                                            .fillMaxHeight()
                                            .width(ipodScale.dp(16f))
                                            .drawBehind {
                                                drawRect(SidebarShadowBrush)
                                                drawRect(look.screen.headerLine, size = Size(1.dp.toPx(), size.height))
                                            },
                                    )
                                }
                            }
                        }
                        IpodPage.CoverFlow -> {
                            IpodCoverFlowPane(
                                albums = albums,
                                position = flowPos,
                                flip = flowFlip,
                                index = flowIndex,
                                flipped = flowFlipped,
                                backEntry = flowBackEntry,
                                look = look.screen,
                                scale = ipodScale,
                                interactive = !session.isPreview,
                                onTapSide = { dir ->
                                    if (dir == 0) onWheelCenter()
                                    else onWheelNotch(dir)
                                },
                                onTapTrack = { idx ->
                                    flowBackEntry.selected = idx
                                    executePick(flowBackEntry.rows.getOrNull(idx)?.pick)
                                },
                            )
                        }
                        IpodPage.NowPlaying -> {
                            IpodNowPlayingPane(
                                session = session,
                                position = position,
                                state = npState,
                                look = look.screen,
                                scale = ipodScale,
                                onSeekTo = actions.onSeekTo,
                                onOpenArtist = actions.onOpenArtist,
                            )
                        }
                        else -> {
                            IpodMenuListPane(
                                entry = entry,
                                look = look.screen,
                                scale = ipodScale,
                                interactive = !session.isPreview,
                                onTapRow = { idx ->
                                    entry.selected = idx
                                    executePick(entry.rows.getOrNull(idx)?.pick)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }

        // Exact Mochy Click Wheel with quadrant press glow & haptics
        ExactIpodClickWheel(
            wheel = look.wheel,
            interactive = !session.isPreview,
            onNotch = ::onWheelNotch,
            onCenter = ::onWheelCenter,
            onMenu = ::onWheelMenu,
            onMenuHold = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                nav.backToMain()
            },
            onNext = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                actions.onNext()
            },
            onPrevious = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                actions.onPrevious()
            },
            onPlayPause = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                actions.onPlayPause()
            },
            onScanStep = { dir -> actions.onSeekBy(dir * 5_000L) },
            modifier = Modifier.placeIpodRect(geometry.wheel, density),
        )

        if (!session.isPreview) {
            MochyStyleMenu(
                style = PlayerStyle.IPOD,
                open = menuOpen,
                onOpenChange = { menuOpen = it },
                tones = tones,
                session = session,
                actions = actions,
                atBottom = false,
                edge = 14.dp,
                end = 18.dp,
                buttonSize = 36.dp,
                pill = true,
                showButton = menuOpen,
            )
        }
    }
}

@Composable
private fun IpodHeaderBar(
    title: String,
    isPlaying: Boolean,
    batteryLevel: Float,
    look: IpodScreenColors,
    scale: IpodScale,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(scale.header)
            .drawBehind {
                drawRect(look.header)
                drawRect(look.headerLine, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = Size(size.width, 1.dp.toPx()))
            },
    ) {
        Text(
            text = title,
            color = look.ink,
            fontFamily = MochyInterFontFamily,
            fontSize = scale.sp(18f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = scale.dp(9f), end = scale.dp(84f)),
        )
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = scale.dp(10f))
                .size(scale.dp(60f), scale.dp(16f)),
        ) {
            val u = size.height / 16f
            val h = 14f * u
            val top = (size.height - h) / 2f
            if (isPlaying) {
                val tri = Path().apply {
                    moveTo(0f, top)
                    lineTo(13f * u, top + h / 2f)
                    lineTo(0f, top + h)
                    close()
                }
                drawPath(tri, PlayBrush)
            } else {
                drawRect(PlayBrush, Offset(0f, top), Size(4.5f * u, h))
                drawRect(PlayBrush, Offset(7.5f * u, top), Size(4.5f * u, h))
            }
            val bw = 36f * u
            val bh = 15f * u
            val left = size.width - bw
            val bTop = (size.height - bh) / 2f
            val nub = 2.5f * u
            val bodyW = bw - nub
            drawRoundRect(BatteryShell, Offset(left, bTop), Size(bodyW, bh), CornerRadius(2f * u))
            drawRect(BatteryShell, Offset(left + bodyW, bTop + bh * 0.3f), Size(nub, bh * 0.4f))
            val inset = 1.5f * u
            val innerW = bodyW - inset * 2f
            drawRect(Color.White, Offset(left + inset, bTop + inset), Size(innerW, bh - inset * 2f))
            drawRect(
                brush = if (batteryLevel < 0.2f) BatteryLow else BatteryFull,
                topLeft = Offset(left + inset, bTop + inset),
                size = Size(innerW * batteryLevel.coerceIn(0.06f, 1f), bh - inset * 2f),
            )
        }
    }
}

@Composable
private fun IpodPagesHost(
    nav: IpodNavigator,
    background: Color,
    modifier: Modifier = Modifier,
    page: @Composable (IpodMenuEntry) -> Unit,
) {
    Box(modifier.clipToBounds()) {
        val shown = nav.top
        val leaving = nav.leaving
        val moving = leaving != null
        val order = listOfNotNull(leaving, shown)
        order.forEach { entry ->
            key(entry.id) {
                val arriving = entry === shown
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(background)
                        .graphicsLayer {
                            if (moving) {
                                val t = nav.slide.value
                                val x = when {
                                    nav.forward -> if (arriving) 1f - t else -t
                                    else -> if (arriving) t - 1f else t
                                }
                                translationX = size.width * x
                            }
                        },
                ) {
                    page(entry)
                }
            }
        }
    }
}

@Composable
private fun IpodMenuListPane(
    entry: IpodMenuEntry,
    look: IpodScreenColors,
    scale: IpodScale,
    interactive: Boolean,
    onTapRow: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = scale.rows(entry.artRows)
    val rowH = scale.rowHeight(entry.artRows)
    LaunchedEffect(visible, entry.rows.size) {
        entry.visibleRows = visible
        entry.clamp()
    }
    Column(modifier.fillMaxSize()) {
        val slice = entry.rows.drop(entry.first).take(visible)
        slice.forEachIndexed { offsetIdx, row ->
            val realIdx = entry.first + offsetIdx
            val selected = realIdx == entry.selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowH)
                    .then(if (selected) Modifier.background(SelectionBrush) else Modifier)
                    .clickable(enabled = interactive && row.pick != null) { onTapRow(realIdx) }
                    .padding(horizontal = scale.dp(10f)),
            ) {
                if (entry.artRows && row.art != null) {
                    AsyncImage(
                        model = row.art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(rowH - scale.dp(8f))
                            .background(look.artBlank),
                    )
                    Spacer(Modifier.width(scale.dp(8f)))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = row.title,
                        color = if (selected) Color.White else look.ink,
                        fontFamily = MochyInterFontFamily,
                        fontSize = scale.sp(18f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!row.subtitle.isNullOrBlank()) {
                        Text(
                            text = row.subtitle,
                            color = if (selected) Color.White.copy(alpha = 0.85f) else look.softInk,
                            fontFamily = MochyInterFontFamily,
                            fontSize = scale.sp(13f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (row.opensPage || selected) {
                    Text(
                        text = ">",
                        color = if (selected) Color.White else look.quietInk,
                        fontFamily = MochyInterFontFamily,
                        fontSize = scale.sp(18f),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun IpodNowPlayingPane(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    state: IpodNowPlayingState,
    look: IpodScreenColors,
    scale: IpodScale,
    onSeekTo: (Long) -> Unit = {},
    onOpenArtist: ((String?, String) -> Unit)? = null,
) {
    val left = scale.dp(28f)
    val coverW = scale.dp(174f)
    val coverH = scale.dp(205f)
    val top = ((scale.content - scale.dp(45f) - coverH) / 2f).coerceAtLeast(scale.dp(20f))
    val sidePx = with(LocalDensity.current) { coverH.roundToPx().coerceAtLeast(1) }
    val painter = rememberIpodCoverPainter(session.song.thumbnailUrl, sidePx)
    val matrix = remember { Matrix() }
    val dur = session.safeDurationMs
    val playedSec by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    val shownMs = if (state.scrubMs >= 0L) state.scrubMs else playedSec * 1000L
    val gestureGuard = LocalMochyGestureGuard.current

    Box(Modifier.fillMaxSize()) {
        // Tilted cover + glossy mirror reflection (exact IpodNowPlaying.kt!)
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            val l = left.toPx()
            val t = top.toPx()
            val w = coverW.toPx()
            val h = coverH.toPx()
            val corners = floatArrayOf(l, t, l + w, t + h * TiltTop, l + w, t + h * TiltBottom, l, t + h)
            drawIpodCoverQuad(painter, sidePx.toFloat(), corners, look.artBlank, look.background, 0.17f, matrix)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(scale.dp(1f)),
            modifier = Modifier
                .offset(scale.dp(248f), top)
                .width(scale.dp(MockScreenWidth - 248f - 14f))
                .height(coverH)
                .padding(top = scale.dp(44f)),
        ) {
            Text(
                text = session.song.title,
                color = look.ink,
                fontFamily = MochyInterFontFamily,
                fontSize = scale.sp(20f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.graphicsLayer().basicMarquee(iterations = Int.MAX_VALUE),
            )
            Text(
                text = session.song.artist,
                color = look.softInk,
                fontFamily = MochyInterFontFamily,
                fontSize = scale.sp(16.5f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (!session.isPreview && onOpenArtist != null && session.song.artist.isNotBlank()) {
                    Modifier.clickable { onOpenArtist(session.song.artistId, session.song.artist) }
                } else {
                    Modifier
                },
            )
            val album = session.song.albumName
            if (!album.isNullOrBlank()) {
                Text(
                    text = album,
                    color = look.softInk,
                    fontFamily = MochyInterFontFamily,
                    fontSize = scale.sp(16f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Bottom bar crossfading smoothly between Progress/Scrub and Volume (vid1 00:16–00:22!)
        Crossfade(
            targetState = state.bar == IpodBar.VOLUME,
            animationSpec = tween(160),
            modifier = Modifier
                .offset(y = scale.content - scale.dp(45f))
                .fillMaxWidth()
                .height(scale.dp(34f)),
            label = "ipodBar",
        ) { showVol ->
            if (showVol) {
                Box(Modifier.fillMaxSize()) {
                    Canvas(Modifier.align(Alignment.CenterStart).padding(start = scale.dp(48f)).size(scale.dp(36f), scale.dp(22f))) {
                        drawIpodSpeaker(loud = false, ink = look.ink)
                    }
                    Canvas(Modifier.align(Alignment.CenterStart).padding(start = scale.dp(101f)).size(scale.dp(268f), scale.dp(24f))) {
                        drawIpodTrack(look)
                        drawIpodFill(state.volume)
                    }
                    Canvas(Modifier.align(Alignment.CenterEnd).padding(end = scale.dp(48f)).size(scale.dp(36f), scale.dp(22f))) {
                        drawIpodSpeaker(loud = true, ink = look.ink)
                    }
                }
            } else {
                val scrubbing = state.bar == IpodBar.SCRUB
                Box(Modifier.fillMaxSize()) {
                    Text(
                        text = ipodClock(shownMs),
                        color = look.ink,
                        fontFamily = MochyInterFontFamily,
                        fontSize = scale.sp(16.5f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = scale.dp(30f)),
                    )
                    val currentDur by androidx.compose.runtime.rememberUpdatedState(dur)
                    val currentOnSeekTo by androidx.compose.runtime.rememberUpdatedState(onSeekTo)
                    val scrubScope = rememberCoroutineScope()
                    var pendingScrubMs by remember { mutableStateOf(-1L) }
                    Canvas(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = scale.dp(95f))
                            .size(scale.dp(280f), maxOf(scale.dp(56f), 54.dp))
                            .then(if (!session.isPreview) Modifier.systemGestureExclusion() else Modifier)
                            .then(
                                if (session.isPreview) Modifier else Modifier.pointerInput(gestureGuard) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial,
                                        )
                                        gestureGuard?.begin()
                                        try {
                                            down.consume()
                                            pendingScrubMs = -1L
                                            state.bar = IpodBar.SCRUB
                                            state.touchedAt = android.os.SystemClock.uptimeMillis()
                                            val pad = 6.dp.toPx()
                                            val usable = (size.width.toFloat() - pad * 2f).coerceAtLeast(1f)
                                            state.scrubMs = (((down.position.x - pad) / usable).coerceIn(0f, 1f) * currentDur).toLong()
                                            while (true) {
                                                val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                ch.consume()
                                                if (!ch.pressed) break
                                                state.touchedAt = android.os.SystemClock.uptimeMillis()
                                                state.scrubMs = (((ch.position.x - pad) / usable).coerceIn(0f, 1f) * currentDur).toLong()
                                            }
                                            val finalMs = state.scrubMs
                                            if (finalMs >= 0L) {
                                                pendingScrubMs = finalMs
                                                currentOnSeekTo(finalMs)
                                                scrubScope.launch {
                                                    delay(420L)
                                                    if (pendingScrubMs == finalMs) pendingScrubMs = -1L
                                                }
                                            }
                                            state.scrubMs = -1L
                                            state.bar = IpodBar.PROGRESS
                                        } finally {
                                            gestureGuard?.end()
                                        }
                                    }
                                },
                            )
                            .graphicsLayer(),
                    ) {
                        val ms = when {
                            state.scrubMs >= 0L -> state.scrubMs
                            pendingScrubMs >= 0L -> pendingScrubMs
                            else -> position.positionMs()
                        }
                        val frac = (ms.toFloat() / dur).coerceIn(0f, 1f)
                        drawIpodTrack(look)
                        drawIpodFill(frac)
                        if (scrubbing || pendingScrubMs >= 0L) drawIpodDiamond(frac)
                    }
                    Text(
                        text = "-" + ipodClock((dur - shownMs).coerceAtLeast(0L)),
                        color = look.ink,
                        fontFamily = MochyInterFontFamily,
                        fontSize = scale.sp(16.5f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = scale.dp(30f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun IpodCoverFlowPane(
    albums: List<IpodAlbumItem>,
    position: Animatable<Float, *>,
    flip: Animatable<Float, *>,
    index: Int,
    flipped: Boolean,
    backEntry: IpodMenuEntry,
    look: IpodScreenColors,
    scale: IpodScale,
    interactive: Boolean,
    onTapSide: (Int) -> Unit,
    onTapTrack: (Int) -> Unit,
) {
    val density = LocalDensity.current
    val side = minOf(scale.width * 0.50f, scale.content * 0.64f)
    val sidePx = with(density) { side.toPx().coerceAtLeast(1f) }
    val contentHeightPx = with(density) { scale.content.toPx().coerceAtLeast(1f) }
    val matrix = remember { Matrix() }

    Box(
        Modifier
            .fillMaxSize()
            .background(look.background)
            .pointerInput(interactive, flipped) {
                if (!interactive || flipped) return@pointerInput
                detectTapGestures { at ->
                    val third = size.width / 3f
                    onTapSide(if (at.x < third) -1 else if (at.x > third * 2f) 1 else 0)
                }
            },
    ) {
        if (albums.isEmpty()) {
            Text(tr("No albums", "Belum ada album"), color = look.quietInk, fontFamily = MochyInterFontFamily, fontSize = scale.sp(18f), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
            return@Box
        }
        val center = position.value.roundToInt()
        val window = (center - 3..center + 3).filter { it in albums.indices }
        val painters = window.map { i -> i to rememberIpodCoverPainter(albums[i].cover, sidePx.roundToInt()) }
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            val cx = size.width / 2f
            val cy = contentHeightPx * 0.44f
            val pos = position.value
            val fl = flip.value.coerceIn(0f, 1f)
            painters.sortedByDescending { abs(it.first - pos) }.forEach { (i, p) ->
                val d = i - pos
                val front = i == index
                if (front && fl >= 0.5f) return@forEach
                val wHalf = sidePx / 2f
                val hHalf = sidePx / 2f
                val shiftX = d * sidePx * 0.72f
                val yaw = (d.coerceIn(-1f, 1f) * 58.0) * (PI / 180.0)
                val perspectiveW = wHalf * cos(yaw).toFloat().coerceAtLeast(0.28f)
                val tilt = sin(yaw).toFloat() * hHalf * 0.16f
                val corners = floatArrayOf(
                    cx + shiftX - perspectiveW, cy - hHalf + tilt,
                    cx + shiftX + perspectiveW, cy - hHalf - tilt,
                    cx + shiftX + perspectiveW, cy + hHalf + tilt,
                    cx + shiftX - perspectiveW, cy + hHalf - tilt,
                )
                drawIpodCoverQuad(p, sidePx, corners, look.artBlank, look.background, 0.24f * (1f - fl), matrix)
            }
        }
        if (flipped && flip.value > 0.35f) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.84f)
                    .fillMaxHeight(0.82f)
                    .background(look.background)
                    .graphicsLayer { alpha = ((flip.value - 0.35f) / 0.65f).coerceIn(0f, 1f) },
            ) {
                IpodMenuListPane(backEntry, look, scale, interactive, onTapTrack)
            }
        }
        albums.getOrNull(index)?.let { alb ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = scale.content - scale.dp(54f))
                    .padding(horizontal = scale.dp(16f))
                    .graphicsLayer { alpha = (1f - flip.value * 1.4f).coerceIn(0f, 1f) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(alb.title, color = look.ink, fontFamily = MochyInterFontFamily, fontSize = scale.sp(17f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(alb.artist, color = look.softInk, fontFamily = MochyInterFontFamily, fontSize = scale.sp(15f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}

private enum class WheelZone { MENU, NEXT, PLAY, PREVIOUS }
private enum class WheelStart { Tap, Spin, Cancel }

@Composable
private fun ExactIpodClickWheel(
    wheel: IpodWheelColors,
    interactive: Boolean,
    onNotch: (Int) -> Unit,
    onCenter: () -> Unit,
    onMenu: () -> Unit,
    onMenuHold: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onScanStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val glow = remember { Animatable(0f) }
    var glowZone by remember { mutableStateOf<WheelZone?>(null) }
    val curNotch by rememberUpdatedState(onNotch)
    val curCenter by rememberUpdatedState(onCenter)
    val curMenu by rememberUpdatedState(onMenu)
    val curMenuHold by rememberUpdatedState(onMenuHold)
    val curNext by rememberUpdatedState(onNext)
    val curPrev by rememberUpdatedState(onPrevious)
    val curPlay by rememberUpdatedState(onPlayPause)
    val curScan by rememberUpdatedState(onScanStep)

    fun light(zone: WheelZone?) {
        glowZone = zone
        scope.launch { glow.snapTo(1f) }
    }
    fun dim() {
        scope.launch { glow.animateTo(0f, tween(260)) }
    }

    val gestureGuard = LocalMochyGestureGuard.current
    Box(
        modifier = modifier
            .then(if (interactive) Modifier.systemGestureExclusion() else Modifier)
            .pointerInput(interactive, touchSlop, gestureGuard) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    val outer = minOf(size.width, size.height) / 2f
                    val from = down.position - middle
                    val dist = from.getDistance()
                    if (dist > outer) return@awaitEachGesture
                    down.consume()
                    gestureGuard?.begin()
                    try {
                        if (dist <= outer * CenterRatio) {
                            light(null)
                            val lifted = awaitWheelLift(down.id)
                            dim()
                            if (lifted) curCenter()
                            return@awaitEachGesture
                        }

                        val zone = wheelZoneOf(from)
                        light(zone)
                        var heldFired = false
                        val outcome = withTimeoutOrNull(HoldMs) {
                            awaitWheelStart(down.id, down.position, touchSlop)
                        }
                        when (outcome) {
                            WheelStart.Tap -> {
                                dim()
                                when (zone) {
                                    WheelZone.MENU -> curMenu()
                                    WheelZone.NEXT -> curNext()
                                    WheelZone.PLAY -> curPlay()
                                    WheelZone.PREVIOUS -> curPrev()
                                }
                            }
                            WheelStart.Spin -> {
                                dim()
                                spinWheel(down.id, middle, outer, down.position) { dir, at ->
                                    curNotch(dir)
                                }
                            }
                            null -> {
                                if (zone == WheelZone.MENU) {
                                    val lifted = withTimeoutOrNull(MenuHoldMoreMs) { awaitWheelLift(down.id) }
                                    if (lifted == null) {
                                        heldFired = true
                                        curMenuHold()
                                        awaitWheelLift(down.id)
                                    }
                                } else if (zone == WheelZone.NEXT || zone == WheelZone.PREVIOUS) {
                                    val dir = if (zone == WheelZone.NEXT) 1 else -1
                                    while (true) {
                                        curScan(dir)
                                        if (withTimeoutOrNull(ScanRepeatMs) { awaitWheelLift(down.id) } != null) break
                                    }
                                } else {
                                    awaitWheelLift(down.id)
                                }
                                dim()
                                if (!heldFired && zone == WheelZone.MENU) curMenu()
                            }
                            WheelStart.Cancel -> dim()
                        }
                    } finally {
                        gestureGuard?.end()
                    }
                }
            }
            .drawWithCache {
                val middle = Offset(size.width / 2f, size.height / 2f)
                val r = minOf(size.width, size.height) / 2f
                val label = measurer.measure(
                    "MENU",
                    TextStyle(
                        color = wheel.ink,
                        fontFamily = MochyInterFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (r * 0.088f).toSp(),
                        letterSpacing = (r * 0.005f).toSp(),
                    ),
                )
                val labelAt = Offset(middle.x - label.size.width / 2f, middle.y - r * 0.82f - label.size.height / 2f)
                val iconH = r * 0.085f
                val nextPath = ipodSkipIcon(Offset(middle.x + r * 0.80f, middle.y), iconH, forward = true)
                val prevPath = ipodSkipIcon(Offset(middle.x - r * 0.80f, middle.y), iconH, forward = false)
                val playPath = ipodPlayPauseIcon(Offset(middle.x, middle.y + r * 0.80f), iconH * 1.05f)
                val hairline = Stroke(width = 1.2f)
                val sectors = WheelZone.entries.associateWith { wheelSector(it, middle, r, r * CenterRatio) }
                onDrawBehind {
                    drawCircle(wheel.face, r, middle)
                    drawCircle(wheel.edge, r - 0.6f, middle, style = hairline)
                    val lit = glow.value
                    val zone = glowZone
                    if (lit > 0.001f && zone != null) {
                        drawPath(sectors.getValue(zone), wheel.pressGlow.copy(alpha = wheel.pressGlow.alpha * lit))
                    }
                    drawText(label, topLeft = labelAt)
                    drawPath(nextPath, wheel.ink)
                    drawPath(prevPath, wheel.ink)
                    drawPath(playPath, wheel.ink)
                    val centerLit = if (zone == null) lit else 0f
                    drawCircle(lerp(wheel.center, wheel.centerPressed, centerLit), r * CenterRatio, middle)
                    drawCircle(wheel.edge, r * CenterRatio - 0.6f, middle, style = hairline)
                }
            },
    )
}

private fun wheelZoneOf(from: Offset): WheelZone {
    val deg = (Math.toDegrees(atan2(from.y.toDouble(), from.x.toDouble())) + 90.0 + 360.0) % 360.0
    return when {
        deg < 45.0 || deg >= 315.0 -> WheelZone.MENU
        deg < 135.0 -> WheelZone.NEXT
        deg < 225.0 -> WheelZone.PLAY
        else -> WheelZone.PREVIOUS
    }
}

private fun wheelSector(zone: WheelZone, middle: Offset, outer: Float, inner: Float): Path {
    val start = when (zone) {
        WheelZone.MENU -> -135f
        WheelZone.NEXT -> -45f
        WheelZone.PLAY -> 45f
        WheelZone.PREVIOUS -> 135f
    }
    return Path().apply {
        arcTo(Rect(middle, outer), start, 90f, forceMoveTo = true)
        arcTo(Rect(middle, inner), start + 90f, -90f, forceMoveTo = false)
        close()
    }
}

private fun ipodSkipIcon(center: Offset, height: Float, forward: Boolean): Path {
    val u = height / 16f
    val w = 33f * u
    val l = center.x - w / 2f
    val t = center.y - height / 2f
    fun x(v: Float) = if (forward) l + v * u else l + w - v * u
    fun y(v: Float) = t + v * u
    return Path().apply {
        moveTo(x(4f), y(1.07f)); lineTo(x(16f), y(8f)); lineTo(x(4f), y(14.93f)); close()
        moveTo(x(17f), y(1.07f)); lineTo(x(29f), y(8f)); lineTo(x(17f), y(14.93f)); close()
        moveTo(x(29f), y(0.5f)); lineTo(x(33f), y(0.5f)); lineTo(x(33f), y(15.5f)); lineTo(x(29f), y(15.5f)); close()
    }
}

private fun ipodPlayPauseIcon(center: Offset, height: Float): Path {
    val u = height / 18f
    val l = center.x - 39f * u / 2f
    val t = center.y - height / 2f
    fun x(v: Float) = l + v * u
    fun y(v: Float) = t + v * u
    return Path().apply {
        moveTo(x(4.5f), y(1.2f)); lineTo(x(18f), y(9f)); lineTo(x(4.5f), y(16.8f)); close()
        moveTo(x(26f), y(1f)); lineTo(x(30f), y(1f)); lineTo(x(30f), y(17f)); lineTo(x(26f), y(17f)); close()
        moveTo(x(35f), y(1f)); lineTo(x(39f), y(1f)); lineTo(x(39f), y(17f)); lineTo(x(35f), y(17f)); close()
    }
}

private suspend fun AwaitPointerEventScope.awaitWheelStart(id: PointerId, from: Offset, slop: Float): WheelStart {
    while (true) {
        val e = awaitPointerEvent()
        val c = e.changes.firstOrNull { it.id == id } ?: return WheelStart.Cancel
        e.changes.forEach { it.consume() }
        if (!c.pressed) return WheelStart.Tap
        if ((c.position - from).getDistance() > slop) return WheelStart.Spin
    }
}

private suspend fun AwaitPointerEventScope.awaitWheelLift(id: PointerId): Boolean {
    while (true) {
        val e = awaitPointerEvent()
        val c = e.changes.firstOrNull { it.id == id } ?: return false
        e.changes.forEach { it.consume() }
        if (!c.pressed) return true
    }
}

private suspend fun AwaitPointerEventScope.spinWheel(
    id: PointerId,
    middle: Offset,
    outer: Float,
    start: Offset,
    onNotch: (Int, Long) -> Unit,
) {
    var last: Float? = (start - middle).let { atan2(it.y, it.x) }
    var travelled = 0f
    while (true) {
        val e = awaitPointerEvent()
        val c = e.changes.firstOrNull { it.id == id } ?: return
        e.changes.forEach { it.consume() }
        if (!c.pressed) return
        val p = c.position - middle
        if (p.getDistance() < outer * DeadZone) {
            last = null
            continue
        }
        val ang = atan2(p.y, p.x)
        val prev = last
        last = ang
        if (prev == null) continue
        var diff = ang - prev
        while (diff > PI) diff -= (2 * PI).toFloat()
        while (diff < -PI) diff += (2 * PI).toFloat()
        travelled += diff
        while (travelled >= Notch) { travelled -= Notch; onNotch(1, c.uptimeMillis) }
        while (travelled <= -Notch) { travelled += Notch; onNotch(-1, c.uptimeMillis) }
    }
}

@Composable
private fun rememberIpodCoverPainter(url: String?, sizePx: Int): Painter {
    val context = LocalContext.current
    val req = remember(url, sizePx, context) {
        ImageRequest.Builder(context)
            .data(url)
            .size(sizePx.coerceAtLeast(64))
            .crossfade(220)
            .build()
    }
    return rememberAsyncImagePainter(req)
}

private fun DrawScope.drawIpodCoverQuad(
    painter: Painter,
    side: Float,
    corners: FloatArray,
    blank: Color,
    background: Color,
    reflect: Float,
    matrix: Matrix,
) {
    val canvas = drawContext.canvas.nativeCanvas
    matrix.setPolyToPoly(floatArrayOf(0f, 0f, side, 0f, side, side, 0f, side), 0, corners, 0, 4)
    canvas.save()
    canvas.concat(matrix)
    drawIpodCoverSquare(painter, side, blank)
    canvas.restore()
    if (reflect <= 0f) return
    val mirrored = floatArrayOf(
        corners[6] + (corners[6] - corners[0]), corners[7] + (corners[7] - corners[1]),
        corners[4] + (corners[4] - corners[2]), corners[5] + (corners[5] - corners[3]),
        corners[4], corners[5],
        corners[6], corners[7],
    )
    matrix.setPolyToPoly(floatArrayOf(0f, 0f, side, 0f, side, side, 0f, side), 0, mirrored, 0, 4)
    canvas.save()
    canvas.concat(matrix)
    drawIpodCoverSquare(painter, side, blank)
    drawRect(
        Brush.verticalGradient(
            0f to background,
            (1f - reflect).coerceIn(0f, 1f) to background,
            1f to background.copy(alpha = ReflectionStrength),
            startY = 0f,
            endY = side,
        ),
        size = Size(side, side),
    )
    canvas.restore()
}

private fun DrawScope.drawIpodCoverSquare(painter: Painter, side: Float, blank: Color) {
    drawRect(blank, size = Size(side, side))
    val intrinsic = painter.intrinsicSize
    if (intrinsic == Size.Unspecified || intrinsic.width <= 0f || intrinsic.height <= 0f || intrinsic.width.isInfinite() || intrinsic.height.isInfinite()) {
        with(painter) { draw(Size(side, side)) }
        return
    }
    val fill = max(side / intrinsic.width, side / intrinsic.height)
    val w = intrinsic.width * fill
    val h = intrinsic.height * fill
    clipRect(0f, 0f, side, side) {
        translate((side - w) / 2f, (side - h) / 2f) {
            with(painter) { draw(Size(w, h)) }
        }
    }
}

private fun DrawScope.drawIpodTrack(look: IpodScreenColors) {
    val stroke = 1.dp.toPx()
    drawRect(look.track, size = size)
    drawRect(look.trackLine, topLeft = Offset(stroke / 2f, stroke / 2f), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
}

private fun DrawScope.drawIpodFill(fraction: Float) {
    val w = size.width * fraction.coerceIn(0f, 1f)
    if (w > 0.5f) drawRect(FillBrush, size = Size(w, size.height))
}

private fun DrawScope.drawIpodDiamond(fraction: Float) {
    val cx = size.width * fraction.coerceIn(0f, 1f)
    val cy = size.height / 2f
    val r = size.height * 0.44f
    val d = Path().apply {
        moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
    }
    drawPath(d, FillBrush)
    drawPath(d, Color.White.copy(alpha = 0.85f), style = Stroke(1.2.dp.toPx()))
}

private fun DrawScope.drawIpodSpeaker(loud: Boolean, ink: Color) {
    val cy = size.height / 2f
    val p = Path().apply {
        moveTo(0f, cy - 3.5.dp.toPx())
        lineTo(4.dp.toPx(), cy - 3.5.dp.toPx())
        lineTo(9.dp.toPx(), cy - 7.dp.toPx())
        lineTo(9.dp.toPx(), cy + 7.dp.toPx())
        lineTo(4.dp.toPx(), cy + 3.5.dp.toPx())
        lineTo(0f, cy + 3.5.dp.toPx())
        close()
    }
    drawPath(p, ink)
    if (loud) {
        for (i in 1..2) {
            val r = (3.5f + i * 3.5f).dp.toPx()
            drawArc(ink, -45f, 90f, false, Offset(9.dp.toPx() - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(1.5.dp.toPx()))
        }
    }
}

private fun ipodClock(ms: Long): String {
    val sec = (ms.coerceAtLeast(0L) / 1000L)
    return "%02d:%02d".format(sec / 60L, sec % 60L)
}

@Composable
private fun rememberIpodBatteryLevel(live: Boolean = true): State<Float> {
    val context = LocalContext.current
    val level = remember { mutableFloatStateOf(0.88f) }
    if (live) {
        DisposableEffect(context) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val sc = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (lvl >= 0 && sc > 0) level.floatValue = (lvl.toFloat() / sc).coerceIn(0f, 1f)
                }
            }
            val sticky = ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
            sticky?.let {
                val lvl = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val sc = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (lvl >= 0 && sc > 0) level.floatValue = (lvl.toFloat() / sc).coerceIn(0f, 1f)
            }
            onDispose { runCatching { context.unregisterReceiver(receiver) } }
        }
    }
    return level
}
