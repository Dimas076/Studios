package com.music.bitchord.ui.player.mochy

import com.music.bitchord.ui.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Size as CoilSize
import coil3.toBitmap
import com.music.bitchord.R
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.PlayerStyle
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.components.IosMenuShape
import com.music.bitchord.ui.components.IosMenuWidth
import com.music.bitchord.ui.components.backdrop.backdrops.SnapshotBackdrop
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshotFlow
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.LocalLiquidGlassIntensity
import com.music.bitchord.ui.components.iosMenuColors
import com.music.bitchord.ui.components.iosMenuPanel
import com.music.bitchord.ui.rewarp.BackdropBlurTransformation
import com.music.bitchord.ui.theme.ArtworkPalette
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

// ---- Typography (Mochy Inter) -------------------------------------------------------------------

val MochyInterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_extrabold, FontWeight.Black),
)

internal fun mochyPosterType(size: TextUnit, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontFamily = MochyInterFontFamily,
    fontSize = size,
    lineHeight = size * 0.96f,
    fontWeight = weight,
    letterSpacing = (-0.035).em,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

internal fun formatMochyTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

// ---- Unified Session & Action Contract ----------------------------------------------------------

@Immutable
data class MochyPlayerSession(
    val song: Song,
    val queue: List<Song>,
    val queueIndex: Int,
    val isPlaying: Boolean,
    val likeStatus: LikeStatus,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val autoplayEnabled: Boolean,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    val durationMs: Long,
    val lyrics: List<LyricLine>,
    val lyricsUnavailable: Boolean,
    val lyricsOffsetMs: Int,
    val outputFormatSummary: String,
    val positionProvider: () -> Long,
    val isPreview: Boolean = false,
) {
    val safeDurationMs: Long get() = durationMs.coerceAtLeast(1L)
    val syncedLyrics: List<LyricLine>
        get() = lyrics.filter { !it.isGap && it.text.isNotBlank() }
    /** Preserves instrumental gap markers (`isGap`) so Original SyncedLyricsPanel renders 3-dot breaks. */
    val lyricsWithGaps: List<LyricLine>
        get() = lyrics.filter { it.isGap || it.text.isNotBlank() }
    val hasSyncedLyrics: Boolean
        get() = syncedLyrics.size >= 2 && syncedLyrics.any { it.timeMs > 0L }
    val liked: Boolean get() = likeStatus == LikeStatus.LIKE
}

@Immutable
data class MochyPlayerActions(
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onSeekBy: (Long) -> Unit,
    val onToggleLike: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onToggleAutoplay: () -> Unit,
    val onJumpToQueue: (Int) -> Unit,
    val onRemoveFromQueue: (Int) -> Unit,
    val onOpenMenu: () -> Unit,
    val onOpenLyrics: () -> Unit,
    val onOpenQueue: () -> Unit,
    val onOpenAudioOutput: () -> Unit,
    val onOpenCustomize: () -> Unit,
    val onOpenStyleSelector: () -> Unit,
    val onToggleLandscape: () -> Unit,
    val onOpenAlbum: ((String) -> Unit)? = null,
    val onOpenArtist: ((String?, String) -> Unit)? = null,
    val onDismissPlayer: () -> Unit,
)

// ---- Mochy StyleTones (derived from cover hue, identical to Mochy StyleKit.kt) ------------------

@Immutable
data class StyleTones(
    val played: Color,
    val remaining: Color,
    val ink: Color,
    val inkSoft: Color,
    val chip: Color,
    val accent: Color,
    val darkWash: Color,
)

@Composable
fun rememberMochyStyleTones(artworkUrl: String?): StyleTones {
    val palette: ArtworkPalette = rememberArtworkPalette(imageUrl = artworkUrl, dark = true)
    val seed = palette.accent
    return remember(seed, palette.background) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seed.toArgb(), hsl)
        val saturation = (hsl[1] * 0.42f).coerceIn(0.08f, 0.28f)
        fun tone(lightness: Float) = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], saturation, lightness)))
        val darkWash = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 0.55f).coerceIn(0.10f, 0.36f), 0.13f)))
        StyleTones(
            played = tone(0.45f),
            remaining = tone(0.28f),
            ink = Color(0xFFF1ECEC),
            inkSoft = Color(0xFFF1ECEC).copy(alpha = 0.64f),
            chip = Color.White.copy(alpha = 0.20f),
            accent = seed,
            darkWash = darkWash,
        )
    }
}

fun Modifier.shadedTone(color: Color, light: Offset = Offset(0.15f, 0.05f)): Modifier = drawBehind {
    drawRect(color)
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.11f), Color.Transparent),
            center = Offset(size.width * light.x, size.height * light.y),
            radius = size.maxDimension * 0.9f,
        ),
    )
    drawRect(
        Brush.verticalGradient(
            0.55f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.18f),
        ),
    )
}

fun DrawScope.drawMochySplit(tones: StyleTones, vertical: Boolean, boundary: Float) {
    val b = boundary.coerceIn(0f, 1f)
    if (vertical) {
        val y = size.height * b
        drawRect(tones.played, Offset.Zero, Size(size.width, y))
        drawRect(tones.remaining, Offset(0f, y), Size(size.width, size.height - y))
        // Subtle light highlight across the top & dark floor
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.05f),
                radius = size.maxDimension * 0.9f,
            ),
        )
        drawRect(Color.White.copy(alpha = 0.34f), Offset(0f, y - 1.dp.toPx() / 2f), Size(size.width, 1.dp.toPx()))
    } else {
        val x = size.width * b
        drawRect(tones.played, Offset.Zero, Size(x, size.height))
        drawRect(tones.remaining, Offset(x, 0f), Size(size.width - x, size.height))
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(size.width * 0.08f, size.height * 0.12f),
                radius = size.maxDimension * 0.9f,
            ),
        )
        drawRect(Color.White.copy(alpha = 0.34f), Offset(x - 1.dp.toPx() / 2f, 0f), Size(1.dp.toPx(), size.height))
    }
}

// ---- Smooth Frame-Synced Position Clock ---------------------------------------------------------

@Stable
class MochyLivePosition(private val read: () -> Long, private val tick: () -> Long) {
    fun positionMs(): Long {
        tick()
        return read()
    }
}

@Composable
fun rememberMochyLivePosition(
    songId: String,
    isPlaying: Boolean,
    isPreview: Boolean,
    durationMs: Long,
    fallbackReader: () -> Long,
): MochyLivePosition {
    val frameTick = remember { mutableLongStateOf(0L) }
    val basePos = remember(songId) { mutableLongStateOf(fallbackReader()) }
    val baseNano = remember(songId) { mutableLongStateOf(System.nanoTime()) }
    val playingRef by rememberUpdatedState(isPlaying)
    val readerRef by rememberUpdatedState(fallbackReader)
    val durRef by rememberUpdatedState(durationMs.coerceAtLeast(1L))

    LaunchedEffect(songId, isPlaying, isPreview) {
        val snap = readerRef()
        basePos.longValue = snap
        baseNano.longValue = System.nanoTime()
        frameTick.longValue++
        if (isPreview || !isPlaying) return@LaunchedEffect
        var lastPollNano = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                if (now - lastPollNano >= 250_000_000L) {
                    val live = readerRef()
                    basePos.longValue = live
                    baseNano.longValue = now
                    lastPollNano = now
                }
                frameTick.longValue = now
            }
        }
    }

    return remember(songId) {
        MochyLivePosition(
            read = {
                val snap = basePos.longValue
                val maxDur = durRef.coerceAtLeast(0L)
                if (!playingRef || isPreview) {
                    snap.coerceIn(0L, maxDur)
                } else {
                    val elapsedMs = ((System.nanoTime() - baseNano.longValue) / 1_000_000L).coerceAtLeast(0L)
                    (snap + elapsedMs).coerceIn(0L, maxDur)
                }
            },
            tick = { frameTick.longValue },
        )
    }
}

@Composable
fun rememberPlayedSeconds(position: MochyLivePosition): Long {
    val s by remember(position) { derivedStateOf { position.positionMs() / 1000L } }
    return s
}

// ---- Mochy Ambient & Cover-Gradient Backdrop (1/4-res AGSL 4x4 liquid warp @ 30 Hz) -------------

private const val MochyAmbientLoopSeconds = 100f
private const val MochyAmbientDownscale = 4
private const val MochyAmbientStepsPerSec = 30f

private const val MochyAmbientShaderSource = """
uniform float2 resolution;
uniform float time;
uniform float4 grid[16];

const float TAU = 6.2831853;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float t = time * TAU / 100.0;
    float2 c = uv - 0.5;
    c.x *= resolution.x / max(resolution.y, 1.0);
    float a = 0.32 * sin(t) + 0.12 * sin(t * 3.0 + 1.1);
    float s = 1.0 + 0.07 * sin(t * 2.0 + 0.6);
    c = float2(c.x * cos(a) - c.y * sin(a), c.x * sin(a) + c.y * cos(a)) / s;
    c += 0.06 * float2(sin(c.y * 4.5 + t * 2.0), cos(c.x * 4.0 - t * 3.0));
    c += 0.035 * float2(sin((c.x + c.y) * 7.0 - t * 4.0), cos((c.x - c.y) * 6.0 + t * 5.0));
    float2 g = (c + 0.5) * 4.0 - 0.5;
    float3 col = float3(0.0);
    float sum = 0.0001;
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float row = floor(fi / 4.0);
        float2 d = g - float2(fi - row * 4.0, row);
        float w = exp(-dot(d, d) * 1.25);
        col += grid[i].rgb * w;
        sum += w;
    }
    col /= sum;
    col *= 1.0 - 0.16 * smoothstep(0.6, 1.0, uv.y);
    float grain = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
    col += (grain - 0.5) / 255.0;
    return half4(half3(col), 1.0);
}
"""

private val sharedMochyAmbientShader: Any? by lazy {
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        runCatching { android.graphics.RuntimeShader(MochyAmbientShaderSource) }.getOrNull()
    } else null
}

/** Draws content at 1/4 resolution scaled back up (1/16th the pixel work, identical soft look). */
fun Modifier.mochyDownscaledLayer(): Modifier = layout { measurable, constraints ->
    val w = (if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth).coerceAtLeast(0)
    val h = (if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight).coerceAtLeast(0)
    val small = measurable.measure(
        androidx.compose.ui.unit.Constraints.fixed(
            ((w + MochyAmbientDownscale - 1) / MochyAmbientDownscale).coerceAtLeast(1),
            ((h + MochyAmbientDownscale - 1) / MochyAmbientDownscale).coerceAtLeast(1),
        ),
    )
    layout(w, h) {
        small.placeWithLayer(0, 0) {
            scaleX = MochyAmbientDownscale.toFloat()
            scaleY = MochyAmbientDownscale.toFloat()
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        }
    }
}

private const val MochyWarpZoom = 1.6f
private const val MochyWarpMeshCols = 10
private const val MochyWarpMeshRows = 16
private const val MochyWarpMeshVerts = (MochyWarpMeshCols + 1) * (MochyWarpMeshRows + 1)

private const val MochyDirectWarpShaderSource = """
uniform float2 resolution;
uniform float time;
uniform float zoom;
uniform shader image;

half4 main(float2 fragCoord) {
    float2 centre = resolution * 0.5;
    float2 p = centre + (fragCoord - centre) / zoom;
    float2 uv = p / resolution;
    float t = time * 0.5;
    float2 warpOffset = float2(
        sin(uv.y * 3.0 + t) * 0.05 + cos(uv.x * 2.0 - t * 0.6) * 0.04,
        cos(uv.x * 3.0 + t * 0.7) * 0.05 + sin(uv.y * 2.5 + t * 0.9) * 0.04
    );
    return image.eval(p + warpOffset * resolution);
}
"""

private val sharedMochyWarpShader: Any? by lazy {
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        runCatching { android.graphics.RuntimeShader(MochyDirectWarpShaderSource) }.getOrNull()
    } else null
}

private val mochyAmbientGridCache = android.util.LruCache<String, FloatArray>(16)

private fun mochyVividToneRgb(rAvg: Float, gAvg: Float, bAvg: Float): FloatArray {
    val hsl = FloatArray(3)
    val argb = android.graphics.Color.rgb(
        (rAvg.coerceIn(0f, 255f)).toInt(),
        (gAvg.coerceIn(0f, 255f)).toInt(),
        (bAvg.coerceIn(0f, 255f)).toInt(),
    )
    ColorUtils.colorToHSL(argb, hsl)
    val colourful = ((hsl[1] - 0.06f) / 0.2f).coerceIn(0f, 1f)
    hsl[1] = (hsl[1] * (1f + 0.45f * colourful) + 0.08f * colourful).coerceAtMost(0.9f)
    hsl[2] = 0.1f + 0.42f * hsl[2]
    val out = ColorUtils.HSLToColor(hsl)
    return floatArrayOf(
        ((out shr 16) and 0xFF) / 255f,
        ((out shr 8) and 0xFF) / 255f,
        (out and 0xFF) / 255f,
    )
}

/** Exact 4x4 spatial cover grid from Mochy AmbientColors.kt (32x32 bitmap, vividTone per cell). */
private fun extractMochyAmbientGridFromBitmap(bitmap: android.graphics.Bitmap): FloatArray {
    if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return FloatArray(16 * 4)
    val readable = if (bitmap.config == android.graphics.Bitmap.Config.HARDWARE) {
        bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, false) ?: return FloatArray(16 * 4)
    } else {
        bitmap
    }
    val w = readable.width.coerceAtLeast(1)
    val h = readable.height.coerceAtLeast(1)
    val pixels = IntArray(w * h)
    readable.getPixels(pixels, 0, w, 0, 0, w, h)
    if (readable !== bitmap) readable.recycle()
    val out = FloatArray(16 * 4)
    val step = if (w * h > 4_000) 3 else 1
    for (cell in 0 until 16) {
        val col = cell % 4
        val row = cell / 4
        val x0 = w * col / 4
        val x1 = max(w * (col + 1) / 4, x0 + 1).coerceAtMost(w)
        val y0 = h * row / 4
        val y1 = max(h * (row + 1) / 4, y0 + 1).coerceAtMost(h)
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        var y = y0
        while (y < y1) {
            val rowOff = y * w
            var x = x0
            while (x < x1) {
                val c = pixels[rowOff + x]
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
                n++
                x += step
            }
            y += step
        }
        val rgb = if (n > 0) {
            mochyVividToneRgb(r.toFloat() / n, g.toFloat() / n, b.toFloat() / n)
        } else {
            floatArrayOf(0.16f, 0.16f, 0.18f)
        }
        out[cell * 4 + 0] = rgb[0]
        out[cell * 4 + 1] = rgb[1]
        out[cell * 4 + 2] = rgb[2]
        out[cell * 4 + 3] = 1f
    }
    return out
}

private fun mochyFallbackAmbientGrid(base: Color, played: Color, accent: Color, rem: Color): FloatArray {
    val out = FloatArray(16 * 4)
    val palette = arrayOf(base, played, accent, rem)
    for (i in 0 until 16) {
        val row = i / 4
        val col = i % 4
        val c = palette[(row + col) % 4]
        val darken = if (row >= 3) 0.58f else if (row == 2) 0.78f else 0.94f
        out[i * 4 + 0] = (c.red * darken).coerceIn(0f, 1f)
        out[i * 4 + 1] = (c.green * darken).coerceIn(0f, 1f)
        out[i * 4 + 2] = (c.blue * darken).coerceIn(0f, 1f)
        out[i * 4 + 3] = 1f
    }
    return out
}

@Composable
fun MochyBackdrop(
    artworkUrl: String?,
    tones: StyleTones,
    styleKey: String,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    when (styleKey) {
        "SOLID" -> {
            val solid by animateColorAsState(tones.darkWash, tween(600), label = "mochySolidBg")
            Box(modifier.background(solid))
        }
        "DARK_GRADIENT" -> {
            val brush = remember {
                Brush.verticalGradient(
                    0f to Color(0xFF2A2A2E),
                    0.55f to Color(0xFF1A1A1D),
                    1f to Color(0xFF0E0E10),
                )
            }
            Box(modifier.background(brush))
        }
        "COVER_GRADIENT" -> {
            // Authentic Mochy CoverGradientBackdrop: 48x48 + Rust box blur (r=4) + 1/4-res AGSL liquid warp (or 10x16 mesh <API 33) + 0.22 black veil
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val blurredBitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, artworkUrl, ctx) {
                if (artworkUrl.isNullOrBlank()) {
                    value = null
                    return@produceState
                }
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val req = ImageRequest.Builder(ctx)
                            .data(artworkUrl)
                            .allowHardware(false)
                            .transformations(BackdropBlurTransformation(radiusPx = 4))
                            .crossfade(false)
                            .size(CoilSize(48, 48))
                            .build()
                        val loader = SingletonImageLoader.get(ctx)
                        loader.execute(req).image?.toBitmap()
                    }.getOrNull()
                }
            }
            val timeSec = remember { mutableFloatStateOf(0f) }
            LaunchedEffect(animate) {
                if (!animate) return@LaunchedEffect
                while (true) {
                    withFrameNanos { nanos ->
                        timeSec.floatValue = ((nanos / 1_000_000f) * (100f / 100_000f)).mod(100f)
                    }
                    kotlinx.coroutines.delay(30L)
                }
            }
            val step by remember { derivedStateOf { floor(timeSec.floatValue * MochyAmbientStepsPerSec) } }
            val warpShader = remember {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    runCatching { android.graphics.RuntimeShader(MochyDirectWarpShaderSource) }.getOrNull()
                } else null
            }

            Box(modifier.background(tones.darkWash)) {
                if (warpShader != null && android.os.Build.VERSION.SDK_INT >= 33) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .mochyDownscaledLayer()
                            .then(
                                Modifier.drawBehind {
                                    val bmp = blurredBitmap ?: return@drawBehind
                                    if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0 || size.width <= 1f || size.height <= 1f) return@drawBehind
                                    if (bmp.config == android.graphics.Bitmap.Config.HARDWARE) return@drawBehind
                                    runCatching {
                                        val input = android.graphics.BitmapShader(
                                            bmp,
                                            android.graphics.Shader.TileMode.CLAMP,
                                            android.graphics.Shader.TileMode.CLAMP,
                                        ).apply {
                                            filterMode = android.graphics.BitmapShader.FILTER_MODE_LINEAR
                                            setLocalMatrix(
                                                android.graphics.Matrix().apply {
                                                    setScale(size.width / bmp.width.coerceAtLeast(1), size.height / bmp.height.coerceAtLeast(1))
                                                },
                                            )
                                        }
                                        warpShader.setInputShader("image", input)
                                        warpShader.setFloatUniform("resolution", size.width, size.height)
                                        warpShader.setFloatUniform("time", step / MochyAmbientStepsPerSec)
                                        warpShader.setFloatUniform("zoom", MochyWarpZoom)
                                        drawRect(androidx.compose.ui.graphics.ShaderBrush(warpShader))
                                    }
                                },
                            ),
                    )
                } else {
                    val verts = remember { FloatArray(MochyWarpMeshVerts * 2) }
                    val paint = remember { android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG) }
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val bmp = blurredBitmap ?: return@drawBehind
                                if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0 || size.width <= 1f || size.height <= 1f) return@drawBehind
                                val t = (step / MochyAmbientStepsPerSec) * 0.5f
                                val w = size.width
                                val h = size.height
                                val cx = w * 0.5f
                                val cy = h * 0.5f
                                var idx = 0
                                for (row in 0..MochyWarpMeshRows) {
                                    val v = row.toFloat() / MochyWarpMeshRows
                                    for (col in 0..MochyWarpMeshCols) {
                                        val u = col.toFloat() / MochyWarpMeshCols
                                        val wx = (sin(v * 3.0f + t) * 0.05f + cos(u * 2.0f - t * 0.6f) * 0.04f)
                                        val wy = (cos(u * 3.0f + t * 0.7f) * 0.05f + sin(v * 2.5f + t * 0.9f) * 0.04f)
                                        verts[idx++] = cx + ((u - wx) - 0.5f) * w * MochyWarpZoom
                                        verts[idx++] = cy + ((v - wy) - 0.5f) * h * MochyWarpZoom
                                    }
                                }
                                runCatching {
                                    val canvas = drawContext.canvas
                                    canvas.save()
                                    canvas.nativeCanvas.drawBitmapMesh(bmp, MochyWarpMeshCols, MochyWarpMeshRows, verts, 0, null, 0, paint)
                                    canvas.restore()
                                }
                            },
                    )
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
            }
        }
        else -> {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val cAccent by animateColorAsState(tones.accent, tween(700), label = "ambAcc")
            val cPlayed by animateColorAsState(tones.played, tween(700), label = "ambPlay")
            val cRem by animateColorAsState(tones.remaining, tween(700), label = "ambRem")
            val cBase by animateColorAsState(tones.darkWash, tween(700), label = "ambBase")

            // Real 4x4 spatial cover color grid (exact Mochy AmbientColors.kt) eased smoothly over 1400ms @ 30 Hz
            val shownGrid = remember {
                mutableStateOf(mochyFallbackAmbientGrid(tones.darkWash, tones.played, tones.accent, tones.remaining))
            }
            LaunchedEffect(artworkUrl) {
                val targetGrid: FloatArray = if (artworkUrl.isNullOrBlank()) {
                    mochyFallbackAmbientGrid(tones.darkWash, tones.played, tones.accent, tones.remaining)
                } else {
                    mochyAmbientGridCache.get(artworkUrl) ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            val req = ImageRequest.Builder(ctx)
                                .data(artworkUrl)
                                .allowHardware(false)
                                .crossfade(false)
                                .size(CoilSize(32, 32))
                                .build()
                            val loader = SingletonImageLoader.get(ctx)
                            val bmp = loader.execute(req).image?.toBitmap()
                            if (bmp != null) {
                                extractMochyAmbientGridFromBitmap(bmp).also {
                                    mochyAmbientGridCache.put(artworkUrl, it)
                                }
                            } else null
                        }.getOrNull()
                    } ?: mochyFallbackAmbientGrid(tones.darkWash, tones.played, tones.accent, tones.remaining)
                }
                val from = shownGrid.value.copyOf()
                if (!animate) {
                    shownGrid.value = targetGrid.copyOf()
                    return@LaunchedEffect
                }
                val startMs = android.os.SystemClock.uptimeMillis()
                var lastPublish = startMs
                while (true) {
                    val now = withFrameNanos { it / 1_000_000L }
                    val elapsed = (android.os.SystemClock.uptimeMillis() - startMs).coerceAtLeast(0L)
                    val t = (elapsed.toFloat() / 1400f).coerceIn(0f, 1f)
                    if (t >= 1f) break
                    if (now - lastPublish >= 33L) {
                        lastPublish = now
                        val k = androidx.compose.animation.core.FastOutSlowInEasing.transform(t)
                        val next = FloatArray(16 * 4)
                        for (i in next.indices) {
                            next[i] = from[i] + (targetGrid[i] - from[i]) * k
                        }
                        shownGrid.value = next
                    }
                }
                shownGrid.value = targetGrid.copyOf()
            }

            // 30 Hz paced ambient clock (stops completely when paused or previewing)
            val timeSec = remember { mutableFloatStateOf(0f) }
            LaunchedEffect(animate) {
                if (!animate) return@LaunchedEffect
                while (true) {
                    val nanos = withFrameNanos { it }
                    timeSec.floatValue = ((nanos / 1_000_000L) % (MochyAmbientLoopSeconds * 1000f).toLong()) / 1000f
                    kotlinx.coroutines.delay(30L)
                }
            }

            val runtimeShader = remember {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    runCatching { android.graphics.RuntimeShader(MochyAmbientShaderSource) }.getOrNull()
                } else null
            }
            Spacer(
                modifier = modifier
                    .mochyDownscaledLayer()
                    .then(
                        if (runtimeShader != null && android.os.Build.VERSION.SDK_INT >= 33) {
                            Modifier.drawBehind {
                                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                                val grid = shownGrid.value
                                if (grid.size < 64) return@drawBehind
                                val step = floor(timeSec.floatValue * MochyAmbientStepsPerSec) / MochyAmbientStepsPerSec
                                runCatching {
                                    runtimeShader.setFloatUniform("resolution", size.width, size.height)
                                    runtimeShader.setFloatUniform("time", step)
                                    runtimeShader.setFloatUniform("grid", grid)
                                    drawRect(androidx.compose.ui.graphics.ShaderBrush(runtimeShader))
                                }
                            }
                        } else {
                            Modifier.drawBehind {
                                drawRect(cBase)
                                val maxD = max(size.width, size.height)
                                val p = (timeSec.floatValue / MochyAmbientLoopSeconds) * (2.0 * PI).toFloat()
                                val cx1 = size.width * (0.28f + 0.18f * cos(p * 3f))
                                val cy1 = size.height * (0.22f + 0.14f * sin(p * 2f))
                                drawCircle(
                                    Brush.radialGradient(listOf(cAccent.copy(alpha = 0.65f), Color.Transparent), Offset(cx1, cy1), maxD * 0.75f),
                                    radius = maxD * 0.75f,
                                    center = Offset(cx1, cy1),
                                )
                                val cx2 = size.width * (0.76f + 0.15f * sin(p * 2f))
                                val cy2 = size.height * (0.58f + 0.16f * cos(p * 3f))
                                drawCircle(
                                    Brush.radialGradient(listOf(cPlayed.copy(alpha = 0.85f), Color.Transparent), Offset(cx2, cy2), maxD * 0.70f),
                                    radius = maxD * 0.70f,
                                    center = Offset(cx2, cy2),
                                )
                                val cx3 = size.width * (0.52f + 0.14f * cos(p * 2f + 1.4f))
                                val cy3 = size.height * (0.80f + 0.10f * sin(p * 3f + 0.8f))
                                drawCircle(
                                    Brush.radialGradient(listOf(cRem.copy(alpha = 0.60f), Color.Transparent), Offset(cx3, cy3), maxD * 0.65f),
                                    radius = maxD * 0.65f,
                                    center = Offset(cx3, cy3),
                                )
                                drawRect(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.08f),
                                        0.65f to Color.Black.copy(alpha = 0.28f),
                                        1f to Color.Black.copy(alpha = 0.56f),
                                    ),
                                )
                            }
                        },
                    ),
            )
        }
    }
}


// ---- Exact Mochy Vector Transport Glyphs --------------------------------------------------------

@Immutable
internal class MochyTransportShapes(
    val play: Path,
    val playSize: Size,
    val skip: Path,
    val skipSize: Size,
    val skipStep: Float,
    val pairWidth: Float,
    val playShift: Float,
)

@Composable
internal fun rememberMochyTransportShapes(small: Boolean = false): MochyTransportShapes {
    val play = ImageVector.vectorResource(if (small) R.drawable.transport_play_small else R.drawable.transport_play)
    val skip = ImageVector.vectorResource(if (small) R.drawable.transport_skip_small else R.drawable.transport_skip)
    return remember(play, skip, small) {
        MochyTransportShapes(
            play = play.toFlatPath(),
            playSize = Size(play.viewportWidth, play.viewportHeight),
            skip = skip.toFlatPath(),
            skipSize = Size(skip.viewportWidth, skip.viewportHeight),
            skipStep = if (small) 45f else 61f,
            pairWidth = if (small) 116.22f else 157.32f,
            playShift = if (small) 9.05f else 12.88f,
        )
    }
}

private fun ImageVector.toFlatPath(): Path {
    val out = Path()
    fun walk(group: VectorGroup, dx: Float, dy: Float) {
        for (i in 0 until group.size) {
            when (val node = group[i]) {
                is VectorGroup -> walk(node, dx + node.translationX, dy + node.translationY)
                is VectorPath -> out.addPath(node.pathData.toPath(), Offset(dx, dy))
            }
        }
    }
    walk(root, 0f, 0f)
    return out
}

@Stable
internal class MochyPlayGlyphState(playing: Boolean) {
    val squash = Animatable(1f)
    var showsPause by mutableStateOf(playing)
        private set

    suspend fun swapTo(playing: Boolean) {
        if (playing == showsPause && squash.value == 1f) return
        squash.animateTo(0.5f, tween(110, easing = FastOutLinearInEasing))
        showsPause = playing
        squash.animateTo(1f, spring(dampingRatio = 0.34f, stiffness = 420f))
    }
}

@Stable
internal class MochySkipCycleState {
    val position = Animatable(0f)
    var target by mutableIntStateOf(0)
        private set

    suspend fun step() {
        target += 1
        position.animateTo(target.toFloat(), spring(dampingRatio = 0.6f, stiffness = 320f))
    }

    fun phase(): Float {
        val f = position.value - (target - 1)
        return if (f >= 0f) f else position.value - floor(position.value)
    }
}

@Composable
internal fun MochyAnimatedPlayGlyph(
    playing: Boolean,
    color: Color,
    height: Dp,
    small: Boolean = false,
) {
    val shapes = rememberMochyTransportShapes(small = small)
    val state = remember { MochyPlayGlyphState(playing) }
    LaunchedEffect(playing) { state.swapTo(playing) }
    Canvas(modifier = Modifier.size(height * 1.1f, height)) {
        val unit = size.height / shapes.playSize.height
        val s = state.squash.value
        val cx = size.width / 2f
        val cy = size.height / 2f
        withTransform({ scale(s, s, Offset(cx, cy)) }) {
            if (state.showsPause) {
                val ph = shapes.playSize.height * unit
                val barW = ph * 0.29f
                val barH = ph * 0.86f
                val gap = ph * 0.145f
                val r = CornerRadius(barW / 2f)
                drawRoundRect(color, Offset(cx - gap / 2f - barW, cy - barH / 2f), Size(barW, barH), r)
                drawRoundRect(color, Offset(cx + gap / 2f, cy - barH / 2f), Size(barW, barH), r)
            } else {
                val w = shapes.playSize.width * unit
                val h = shapes.playSize.height * unit
                withTransform({
                    translate(cx + shapes.playShift * unit - w / 2f, cy - h / 2f)
                    scale(unit, unit, Offset.Zero)
                }) {
                    drawPath(shapes.play, color)
                }
            }
        }
    }
}

@Composable
internal fun MochyAnimatedSkipGlyph(
    cycle: MochySkipCycleState,
    backwards: Boolean,
    color: Color,
    width: Dp,
    small: Boolean = false,
) {
    val shapes = rememberMochyTransportShapes(small = small)
    val height = width * (shapes.skipSize.height / shapes.pairWidth)
    Canvas(modifier = Modifier.size(width, height)) {
        val unit = size.width / shapes.pairWidth
        val w = shapes.skipSize.width * unit
        val h = shapes.skipSize.height * unit
        val step = shapes.skipStep * unit
        val left = size.width / 2f - shapes.pairWidth * unit / 2f
        val top = size.height / 2f - h / 2f
        val f = cycle.phase().coerceAtLeast(0f)
        val gone = f.coerceAtMost(1f)
        withTransform({ if (backwards) scale(-1f, 1f, Offset(size.width / 2f, size.height / 2f)) }) {
            // New triangle growing in at rear
            drawSkipTri(shapes, left, top, w, h, unit, f, (f * 2.5f).coerceIn(0f, 1f), color)
            // Rear triangle sliding into front
            drawSkipTri(shapes, left + step * f, top, w, h, unit, 1f, 1f, color)
            // Front triangle running off
            if (gone < 1f) {
                drawSkipTri(shapes, left + step + step * 0.8f * gone, top, w, h, unit, 1f - gone, 1f - gone, color)
            }
        }
    }
}

private fun DrawScope.drawSkipTri(
    shapes: MochyTransportShapes,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    unit: Float,
    scale: Float,
    alpha: Float,
    color: Color,
) {
    if (scale <= 0.001f || alpha <= 0.001f) return
    withTransform({
        translate(x + w / 2f, y + h / 2f)
        scale(scale, scale, Offset.Zero)
        translate(-w / 2f, -h / 2f)
        scale(unit, unit, Offset.Zero)
    }) {
        drawPath(shapes.skip, color.copy(alpha = color.alpha * alpha))
    }
}

// ---- Mochy StyleCircle, TransportCircles & Chevron StyleMenu ------------------------------------

@Composable
fun MochyStyleCircle(
    icon: ImageVector? = null,
    tones: StyleTones,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    enabled: Boolean = true,
    pill: Boolean = false,
    active: Boolean = false,
    glyph: (@Composable (Color) -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        scale.animateTo(
            if (pressed) 0.86f else 1f,
            spring(dampingRatio = if (pressed) 0.6f else 0.45f, stiffness = if (pressed) 900f else 500f),
        )
    }
    val bg = when {
        active -> Color.White.copy(alpha = 0.32f)
        pill -> Color.White.copy(alpha = 0.10f)
        else -> tones.chip
    }
    val tint = when {
        active -> Color.White
        pill -> Color.White.copy(alpha = 0.92f)
        else -> tones.ink
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                alpha = if (enabled) 1f else 0.4f
            }
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (glyph != null) {
            glyph(tint)
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(if (pill) size * 0.48f else size * 0.52f),
            )
        }
    }
}

@Composable
fun MochyTransportCircles(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    tones: StyleTones,
    size: Dp = 36.dp,
    vertical: Boolean = false,
    spacing: Dp = 8.dp,
    pill: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val prev = remember { MochySkipCycleState() }
    val next = remember { MochySkipCycleState() }
    val buttons: @Composable () -> Unit = {
        MochyStyleCircle(
            tones = tones,
            size = size,
            pill = pill,
            enabled = session.hasPrevious || true,
            onClick = {
                scope.launch { prev.step() }
                actions.onPrevious()
            },
            glyph = { tint -> MochyAnimatedSkipGlyph(prev, backwards = true, color = tint, width = size * 0.48f, small = true) },
        )
        MochyStyleCircle(
            tones = tones,
            size = size,
            pill = pill,
            onClick = actions.onPlayPause,
            glyph = { tint -> MochyAnimatedPlayGlyph(session.isPlaying, color = tint, height = size * 0.44f, small = true) },
        )
        MochyStyleCircle(
            tones = tones,
            size = size,
            pill = pill,
            enabled = session.hasNext || true,
            onClick = {
                scope.launch { next.step() }
                actions.onNext()
            },
            glyph = { tint -> MochyAnimatedSkipGlyph(next, backwards = false, color = tint, width = size * 0.48f, small = true) },
        )
    }
    if (vertical) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) { buttons() }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) { buttons() }
    }
}

val LocalMochyMenuBackdrop = compositionLocalOf<SnapshotBackdrop?> { null }

private data class MochyMenuRow(
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val separatorBefore: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun BoxScope.MochyStyleMenu(
    style: PlayerStyle,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    tones: StyleTones,
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    atBottom: Boolean = false,
    atStart: Boolean = false,
    edge: Dp = 18.dp,
    end: Dp = 20.dp,
    buttonSize: Dp = 38.dp,
    pill: Boolean = true,
    showButton: Boolean = true,
    buttonIconRes: Int? = null,
    hideLyricsItem: Boolean = false,
    hideQueueItem: Boolean = false,
    hideLandscapeItem: Boolean = false,
) {
    val corner = when {
        atStart && atBottom -> Alignment.BottomStart
        atStart -> Alignment.TopStart
        atBottom -> Alignment.BottomEnd
        else -> Alignment.TopEnd
    }
    val backdrop = LocalMochyMenuBackdrop.current
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reveal = remember { Animatable(0f) }
    var pageIndex by remember(session.song.videoId, open) { mutableIntStateOf(0) }
    LaunchedEffect(open, reduceDynamicBlur) {
        if (open) {
            if (backdrop != null && !reduceDynamicBlur && !backdrop.hasStill) {
                backdrop.capture()
                withTimeoutOrNull(90L) {
                    snapshotFlow { backdrop.hasStill }.first { it }
                }
            }
            reveal.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = 360f))
        } else {
            reveal.animateTo(0f, tween(185, easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)))
            backdrop?.release()
        }
    }
    val visible by remember { derivedStateOf { reveal.value > 0.001f } }
    val landscape by SpotifyModState.mochyStyleLandscape.collectAsStateWithLifecycle()
    val menuColors = iosMenuColors()

    if (visible) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color.Black.copy(alpha = 0.24f * reveal.value.coerceIn(0f, 1f))) }
                .pointerInput(Unit) { detectTapGestures { onOpenChange(false) } },
        )

        val showRotate = style.turnable && !style.isBedside && !hideLandscapeItem
        val styleRows = buildList {
            if (!hideLyricsItem) {
                add(MochyMenuRow("Lyrics", Icons.Rounded.Subtitles) { onOpenChange(false); actions.onOpenLyrics() })
            }
            if (!hideQueueItem) {
                add(MochyMenuRow("Queue", Icons.AutoMirrored.Rounded.QueueMusic) { onOpenChange(false); actions.onOpenQueue() })
            }
            if (showRotate) {
                add(
                    MochyMenuRow(
                        label = if (com.music.bitchord.ui.AppLocale.isIndonesianNow()) {
                            if (landscape) "Tata letak potret" else "Tata letak lanskap"
                        } else {
                            if (landscape) "Portrait layout" else "Landscape layout"
                        },
                        icon = Icons.Rounded.ScreenRotation,
                        active = landscape,
                    ) {
                        onOpenChange(false)
                        actions.onToggleLandscape()
                    },
                )
            }
            if (style.editable) {
                add(
                    MochyMenuRow(
                        if (com.music.bitchord.ui.AppLocale.isIndonesianNow()) "Sesuaikan ${style.label}" else "Customize ${style.label}",
                        Icons.Rounded.Tune,
                    ) {
                        onOpenChange(false)
                        actions.onOpenCustomize()
                    },
                )
            }
            add(
                MochyMenuRow(
                    if (com.music.bitchord.ui.AppLocale.isIndonesianNow()) "Ganti gaya" else "Switch style",
                    Icons.Rounded.Palette,
                ) { onOpenChange(false); actions.onOpenStyleSelector() },
            )
        }

        val isMenuId = com.music.bitchord.ui.AppLocale.isIndonesian()
        val playbackRows = buildList {
            add(
                MochyMenuRow(if (isMenuId) "Acak" else "Shuffle", Icons.Rounded.Shuffle, active = session.shuffleEnabled) {
                    actions.onToggleShuffle()
                },
            )
            add(
                MochyMenuRow(
                    label = if (session.repeatMode == Player.REPEAT_MODE_ONE) {
                        if (isMenuId) "Ulang satu" else "Repeat one"
                    } else {
                        if (isMenuId) "Ulangi" else "Repeat"
                    },
                    icon = if (session.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    active = session.repeatMode != Player.REPEAT_MODE_OFF,
                ) { actions.onCycleRepeat() },
            )
            add(
                MochyMenuRow(if (isMenuId) "Putar otomatis" else "Autoplay", Icons.Rounded.AutoAwesome, active = session.autoplayEnabled) {
                    actions.onToggleAutoplay()
                },
            )
            add(MochyMenuRow(if (isMenuId) "Output audio" else "Audio output", Icons.Rounded.Speaker) { onOpenChange(false); actions.onOpenAudioOutput() })
            add(
                MochyMenuRow("Audio Lab", Icons.Rounded.GraphicEq) {
                    onOpenChange(false)
                    SpotifyModState.openPlaybackSettingsTrigger.value = System.currentTimeMillis()
                },
            )
        }

        val songRows = buildList {
            val albumId = session.song.albumId
            val albumOpen = actions.onOpenAlbum
            if (!albumId.isNullOrBlank() && albumOpen != null) {
                add(MochyMenuRow(if (isMenuId) "Lihat album" else "Go to album", Icons.Rounded.Album) { onOpenChange(false); albumOpen(albumId) })
            }
            val artistOpen = actions.onOpenArtist
            if (artistOpen != null && session.song.artist.isNotBlank()) {
                add(
                    MochyMenuRow(if (isMenuId) "Lihat artis" else "Go to artist", Icons.Rounded.Person) {
                        onOpenChange(false)
                        artistOpen(session.song.artistId, session.song.artist)
                    },
                )
            }
            add(MochyMenuRow(if (isMenuId) "Playlist & bagikan" else "Playlist & share", Icons.Rounded.MoreHoriz) { onOpenChange(false); actions.onOpenMenu() })
            add(
                MochyMenuRow(if (isMenuId) "Tutup pemutar" else "Close player", Icons.Rounded.KeyboardArrowDown, separatorBefore = true) {
                    onOpenChange(false)
                    actions.onDismissPlayer()
                },
            )
        }

        val tabs = remember(isMenuId) {
            if (isMenuId) listOf("Gaya", "Audio", "Lagu") else listOf("Style", "Audio", "Track")
        }
        val originX = if (atStart) 0.14f else 0.86f
        val originY = if (atBottom) 0.96f else 0.04f

        CompositionLocalProvider(LocalLiquidGlassIntensity provides { 1f }) {
            Box(
                modifier = Modifier
                    .align(corner)
                    .then(if (atBottom) Modifier.navigationBarsPadding() else Modifier.statusBarsPadding())
                    .padding(
                        start = if (atStart) end else 16.dp,
                        end = if (atStart) 16.dp else end,
                        top = if (atBottom) 16.dp else edge + buttonSize + 10.dp,
                        bottom = if (atBottom) edge + buttonSize + 10.dp else 16.dp,
                    )
                    .graphicsLayer {
                        val p = reveal.value.coerceIn(0f, 1.06f)
                        val s = 0.88f + 0.12f * p
                        scaleX = s
                        scaleY = s
                        alpha = reveal.value.coerceIn(0f, 1f)
                        val dir = if (atBottom) 1f else -1f
                        translationY = (1f - reveal.value) * 12.dp.toPx() * dir
                        transformOrigin = TransformOrigin(originX, originY)
                    },
            ) {
                Column(
                    modifier = Modifier
                        .width(IosMenuWidth)
                        .iosMenuPanel(
                            colors = menuColors,
                            translucent = true,
                            backdrop = backdrop,
                        )
                        .pointerInput(Unit) {
                            var dragAccum = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onDragEnd = {
                                    if (abs(dragAccum) > 48f) {
                                        val next = if (dragAccum < 0f) (pageIndex + 1).coerceAtMost(2) else (pageIndex - 1).coerceAtLeast(0)
                                        if (next != pageIndex) pageIndex = next
                                    }
                                    dragAccum = 0f
                                },
                                onHorizontalDrag = { _, delta -> dragAccum += delta },
                            )
                        }
                        .padding(bottom = 8.dp),
                ) {
                    // Compact Track Header matching Original PlayerAuvalysMoreMenu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = session.song.artworkAt(ROW_ART_PX),
                            contentDescription = session.song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = session.song.title,
                                color = Color.White,
                                fontFamily = MochyInterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = session.song.artist,
                                color = Color(0xFFA8A8B2),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { actions.onToggleLike() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (session.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (session.liked) tones.accent else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    // Compact 3-tab Liquid Glass pill switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val selected = idx == pageIndex
                            val pillAlpha by animateFloatAsState(
                                targetValue = if (selected) 0.18f else 0f,
                                animationSpec = tween(180),
                                label = "mochyMenuTabPill",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color.White.copy(alpha = pillAlpha))
                                    .clickable { pageIndex = idx }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                                    fontFamily = MochyInterFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .height(0.6.dp)
                            .background(Color.White.copy(alpha = 0.10f)),
                    )
                    Spacer(Modifier.height(4.dp))

                    // Animated compact tab body (zero duplicate actions, fits portrait & landscape Bedside)
                    AnimatedContent(
                        targetState = pageIndex,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(180)) + slideInHorizontally(tween(200, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) { dir * (it / 6) }) togetherWith
                                (fadeOut(tween(130)) + slideOutHorizontally(tween(150)) { -dir * (it / 8) })
                        },
                        label = "mochyMenuPage",
                    ) { tab ->
                        val rows = when (tab) {
                            0 -> styleRows
                            1 -> playbackRows
                            else -> songRows
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            rows.forEach { row ->
                                if (row.separatorBefore) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 5.dp)
                                            .height(0.65.dp)
                                            .background(Color.White.copy(alpha = 0.11f)),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (row.active) Color.White.copy(alpha = 0.15f) else Color.Transparent)
                                        .clickable(onClick = row.onClick)
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                ) {
                                    Icon(
                                        imageVector = row.icon,
                                        contentDescription = null,
                                        tint = if (row.active) tones.accent else Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = row.label,
                                        color = if (row.active) Color.White else Color.White.copy(alpha = 0.90f),
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = if (row.active) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (row.active) {
                                        Box(
                                            Modifier
                                                .size(6.5.dp)
                                                .clip(CircleShape)
                                                .background(tones.accent),
                                        )
                                    }
                                }
                            }
                            if (tab == 1) {
                                MochyKaraokeSection(isId = isMenuId, accent = tones.accent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showButton) {
        val turn = remember { Animatable(if (open) 1f else 0f) }
        LaunchedEffect(open) {
            turn.animateTo(if (open) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 360f))
        }
        Box(
            modifier = Modifier
                .align(corner)
                .then(if (atBottom) Modifier.navigationBarsPadding() else Modifier.statusBarsPadding())
                .padding(
                    start = if (atStart) end else 0.dp,
                    end = if (atStart) 0.dp else end,
                    top = if (atBottom) 0.dp else edge,
                    bottom = if (atBottom) edge else 0.dp,
                ),
        ) {
            if (buttonIconRes != null) {
                MochyDrawableCircle(
                    iconRes = buttonIconRes,
                    onClick = {
                        if (!open) backdrop?.capture()
                        onOpenChange(!open)
                    },
                    size = buttonSize,
                    iconSize = buttonSize * 0.56f,
                    fill = Color.White.copy(alpha = if (open) 0.24f else 0.14f),
                    tint = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.graphicsLayer {
                        if (buttonIconRes == com.music.bitchord.R.drawable.expand_less || buttonIconRes == com.music.bitchord.R.drawable.expand_more) {
                            rotationZ = turn.value * 180f
                        }
                    },
                )
            } else {
                MochyStyleCircle(
                    icon = Icons.Rounded.ExpandLess,
                    tones = tones,
                    size = buttonSize,
                    pill = pill,
                    active = open,
                    onClick = {
                        if (!open) backdrop?.capture()
                        onOpenChange(!open)
                    },
                    modifier = Modifier.graphicsLayer {
                        rotationZ = (if (!atBottom) 180f else 0f) + turn.value * 180f
                    },
                )
            }
        }
    }
}

@Composable
private fun MochyKaraokeSection(
    isId: Boolean,
    accent: Color,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val karaokeOn by AppSettings.karaokeEnabled.collectAsStateWithLifecycle()
    val karaokeStatus by AppSettings.karaokeStatus.collectAsStateWithLifecycle()
    val karaokeMix by AppSettings.karaokeMix.collectAsStateWithLifecycle()
    val karaokeUnsupported by com.music.bitchord.playback.karaoke.KaraokeDevice.unsupported.collectAsStateWithLifecycle()
    val karaokeVocalsOnly by com.music.bitchord.playback.karaoke.KaraokeDevice.vocalsOnly.collectAsStateWithLifecycle()
    val karaokeModelState by com.music.bitchord.playback.smart.AutomixModels.state.collectAsStateWithLifecycle()
    val canTryStems by com.music.bitchord.playback.karaoke.KaraokeDevice.canTryStems.collectAsStateWithLifecycle()
    val preferFast by com.music.bitchord.playback.karaoke.KaraokeDevice.preferFastVocals.collectAsStateWithLifecycle()

    val active = karaokeOn && !karaokeUnsupported
    val highlight = Color(0xFF8BE07A)
    val trailingText = when {
        karaokeUnsupported -> if (isId) "Tdk dukung" else "N/A"
        karaokeModelState is com.music.bitchord.playback.smart.AutomixModels.State.Downloading && karaokeOn ->
            "${((karaokeModelState as com.music.bitchord.playback.smart.AutomixModels.State.Downloading).fraction * 100).toInt()}%"
        karaokeOn && karaokeStatus == com.music.bitchord.ui.player.KaraokeStatus.Singing ->
            if (isId) "Nyala" else "On"
        karaokeOn && karaokeStatus == com.music.bitchord.ui.player.KaraokeStatus.Failed ->
            if (isId) "Gagal" else "Failed"
        karaokeOn && karaokeStatus == com.music.bitchord.ui.player.KaraokeStatus.NotOnThisOutput ->
            "Output"
        karaokeOn -> if (isId) "Siap.." else "Prep.."
        else -> if (isId) "Mati" else "Off"
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .height(0.65.dp)
            .background(Color.White.copy(alpha = 0.11f)),
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (active) Color.White.copy(alpha = 0.15f) else Color.Transparent)
            .clickable {
                if (karaokeUnsupported) {
                    android.widget.Toast.makeText(
                        context,
                        if (isId) "Perangkat ini tidak mendukung Karaoke" else "This device doesn't support Karaoke",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    val next = !karaokeOn
                    if (next && !AppSettings.karaokeFeature.value) {
                        AppSettings.setKaraokeFeature(true)
                    }
                    AppSettings.karaokeEnabled.value = next
                    if (next) {
                        com.music.bitchord.playback.karaoke.KaraokeDevice.install(context)
                        com.music.bitchord.playback.smart.AutomixModels.install(context)
                        com.music.bitchord.playback.smart.AutomixModels.downloadKaraoke()
                    }
                }
            }
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Icon(
            imageVector = com.music.bitchord.ui.icons.SfIcons.MusicMicrophone,
            contentDescription = null,
            tint = if (active) highlight else Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "Karaoke",
            color = if (active) Color.White else Color.White.copy(alpha = 0.90f),
            fontFamily = MochyInterFontFamily,
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = trailingText,
            color = if (active) highlight else Color.White.copy(alpha = 0.60f),
            fontFamily = MochyInterFontFamily,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }

    if (active) {
        val stems = if (karaokeVocalsOnly) {
            listOf(com.music.bitchord.ui.player.KaraokeStem.Vocals)
        } else {
            com.music.bitchord.ui.player.KaraokeStem.entries
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            stems.forEach { stem ->
                val stemLabel = when (stem) {
                    com.music.bitchord.ui.player.KaraokeStem.Vocals -> if (isId) "Vokal" else "Vocals"
                    com.music.bitchord.ui.player.KaraokeStem.Drums -> "Drum"
                    com.music.bitchord.ui.player.KaraokeStem.Bass -> if (isId) "Bas" else "Bass"
                    com.music.bitchord.ui.player.KaraokeStem.Other -> if (isId) "Instrumen" else "Instr."
                }
                val level = karaokeMix[stem]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stemLabel,
                        color = Color.White.copy(alpha = 0.86f),
                        fontFamily = MochyInterFontFamily,
                        fontSize = 11.5.sp,
                        modifier = Modifier.width(64.dp),
                    )
                    androidx.compose.material3.Slider(
                        value = level,
                        onValueChange = { AppSettings.setKaraokeLevel(stem, it) },
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = highlight,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${(level * 100).toInt()}%",
                        color = Color.White.copy(alpha = 0.68f),
                        fontFamily = MochyInterFontFamily,
                        fontSize = 10.5.sp,
                        modifier = Modifier.width(32.dp),
                    )
                }
            }
            if (canTryStems) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            com.music.bitchord.playback.karaoke.KaraokeDevice.setPreferFastVocals(!preferFast)
                        }
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isId) "Mode Cepat" else "Fast Mode",
                        color = Color.White.copy(alpha = 0.78f),
                        fontFamily = MochyInterFontFamily,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = if (preferFast) {
                            if (isId) "Vokal (~0.3d)" else "Vocals (~0.3s)"
                        } else {
                            "4-Stem"
                        },
                        color = if (preferFast) highlight else accent.copy(alpha = 0.82f),
                        fontFamily = MochyInterFontFamily,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }
    }
}

// ---- Horizontal song swipe helper ---------------------------------------------------------------

@Composable
fun Modifier.mochySongSwipe(
    enabled: Boolean,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
): Modifier {
    val guard = LocalMochyGestureGuard.current
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnNext by rememberUpdatedState(onNext)
    val latestOnPrevious by rememberUpdatedState(onPrevious)
    return this.pointerInput(guard) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!latestEnabled || guard?.isLocked == true) return@awaitEachGesture
            var totalX = 0f
            var totalY = 0f
            var lockedHorizontal = false
            while (true) {
                val ev = awaitPointerEvent()
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if (!latestEnabled || guard?.isLocked == true || ch.isConsumed) return@awaitEachGesture
                if (!ch.pressed) break
                val dx = ch.position.x - ch.previousPosition.x
                val dy = ch.position.y - ch.previousPosition.y
                totalX += dx
                totalY += dy
                if (!lockedHorizontal) {
                    if (kotlin.math.hypot(totalX, totalY) < slop) continue
                    if (kotlin.math.abs(totalX) <= kotlin.math.abs(totalY) * 1.25f) return@awaitEachGesture
                    lockedHorizontal = true
                }
                ch.consume()
            }
            if (lockedHorizontal && latestEnabled && guard?.isLocked != true) {
                if (totalX < -130f) latestOnNext()
                else if (totalX > 130f) latestOnPrevious()
            }
        }
    }
}

// ---- Shared Mochy Lyrics Engine (Stagger, Depth-of-Field Blur, Glow, Inline Intro Dots) ----------

private const val MochyStaggerLagPerRowMs = 55f
private const val MochyStaggerMaxRows = 9
private val MochyLyricsBlurStages = floatArrayOf(0f, 5f, 12f)
private val MochyRecenterEasing = CubicBezierEasing(0.42f, 0f, 0.16f, 1f)

/** Exact Mochy LyricsStagger critically-damped spring follow-through; zero idle coroutines when rows rest. */
@Stable
internal class MochyLyricsStagger(rowCount: Int) {
    private val lags = FloatArray(rowCount)
    private val velocities = FloatArray(rowCount)
    private val version = mutableIntStateOf(0)
    var anchorRow = -1

    fun lagOf(row: Int): Float {
        version.intValue
        return if (row in lags.indices) lags[row] else 0f
    }

    fun holdBack(row: Int, px: Float) {
        if (row !in lags.indices) return
        lags[row] = (lags[row] + px).coerceIn(-240f, 240f)
        version.intValue++
    }

    suspend fun settle() {
        var lastNanos = 0L
        while (true) {
            val active = withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.064f)
                lastNanos = now
                var any = false
                for (row in lags.indices) {
                    val lag = lags[row]
                    val v = velocities[row]
                    if (lag == 0f && v == 0f) continue
                    val k = (row - anchorRow).coerceIn(1, MochyStaggerMaxRows)
                    val omega = 1000f / (MochyStaggerLagPerRowMs * k)
                    val e = kotlin.math.exp(-omega * dt)
                    val tmp = (v + omega * lag) * dt
                    val nextLag = (lag + tmp) * e
                    val nextV = (v - omega * tmp) * e
                    if (abs(nextLag) < 0.3f && abs(nextV) < 4f) {
                        lags[row] = 0f
                        velocities[row] = 0f
                    } else {
                        lags[row] = nextLag
                        velocities[row] = nextV
                        any = true
                    }
                }
                version.intValue++
                any
            }
            if (!active) return
        }
    }
}

@Composable
fun MochySyncedLyricsList(
    session: MochyPlayerSession,
    position: MochyLivePosition,
    textColor: Color = Color.White,
    accentColor: Color = Color.White,
    activeFontSize: TextUnit = 26.sp,
    inactiveFontSize: TextUnit = 23.sp,
    lineHeightRatio: Float = 1.25f,
    contentPadding: PaddingValues = PaddingValues(start = 26.dp, end = 40.dp, top = 18.dp, bottom = 120.dp),
    verticalSpacing: Dp = 20.dp,
    topAnchorFraction: Float = 0.24f,
    showGlow: Boolean = true,
    interactive: Boolean = true,
    onSeekTo: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lines = remember(session.lyrics) { session.syncedLyrics }
    val offset = session.lyricsOffsetMs.toLong()
    val density = LocalDensity.current.density
    val activeIndex by remember(lines, position, offset) {
        derivedStateOf {
            if (lines.isEmpty()) -1
            else {
                val ms = position.positionMs() + offset
                lines.indexOfLast { it.timeMs <= ms }
            }
        }
    }
    val waitingForFirst = lines.isNotEmpty() && activeIndex < 0
    val listState = rememberLazyListState()
    val stagger = remember(lines.size) { MochyLyricsStagger(lines.size + 1) }

    LaunchedEffect(activeIndex, lines.size) {
        if (lines.isEmpty()) return@LaunchedEffect
        val targetRow = if (waitingForFirst) 0 else (activeIndex + 1).coerceIn(0, lines.size)
        val info = listState.layoutInfo
        val targetItem = info.visibleItemsInfo.firstOrNull { it.index == targetRow }
        val anchorY = (info.viewportEndOffset * topAnchorFraction).toInt().coerceAtLeast(18)
        if (targetItem != null) {
            val delta = (targetItem.offset - anchorY).toFloat()
            if (abs(delta) > 4f) {
                stagger.anchorRow = targetRow
                val firstVis = info.visibleItemsInfo.firstOrNull()?.index ?: targetRow
                val lastVis = info.visibleItemsInfo.lastOrNull()?.index ?: targetRow
                for (r in (targetRow + 1)..lastVis) {
                    val dist = (r - targetRow).coerceIn(1, MochyStaggerMaxRows)
                    stagger.holdBack(r, (delta * 0.16f * dist).coerceIn(-120f, 120f))
                }
                if (firstVis > targetRow) {
                    stagger.holdBack(targetRow, 0f)
                }
                launch {
                    listState.animateScrollBy(delta, tween(950, easing = MochyRecenterEasing))
                }
                launch {
                    stagger.settle()
                }
            }
        } else if (activeIndex >= 0) {
            listState.animateScrollToItem((targetRow - 1).coerceAtLeast(0))
        }
    }

    if (lines.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Subtitles, null, tint = textColor.copy(alpha = 0.35f), modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (session.lyricsUnavailable) "No lyrics found for this song" else "Loading lyrics…",
                    color = textColor.copy(alpha = 0.65f),
                    fontFamily = MochyInterFontFamily,
                    fontSize = 14.sp,
                )
            }
        }
        return
    }

    val safeActive = activeIndex.coerceAtLeast(-1)
    LazyColumn(
        state = listState,
        userScrollEnabled = interactive,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.08f to Color.Black,
                        0.62f to Color.Black,
                        1.00f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        // Inline intro interlude dots row (exact Mochy Photo 1: dots sit ABOVE upcoming blurred lyrics!)
        item(key = "intro_dots") {
            AnimatedVisibility(
                visible = waitingForFirst,
                enter = fadeIn(tween(240)),
                exit = fadeOut(tween(280)),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp)) {
                    MochyInterludeDots(
                        isPlaying = session.isPlaying,
                        color = textColor.copy(alpha = 0.62f),
                        dotSize = 10.dp,
                        gap = 8.dp,
                    )
                }
            }
        }
        itemsIndexed(lines, key = { i, l -> "${l.timeMs}_$i" }) { index, line ->
            val rowIdx = index + 1
            val isActive = index == safeActive
            val isUpcoming = index > safeActive
            val distance = when {
                safeActive < 0 -> index.coerceIn(0, 2)
                else -> abs(index - safeActive)
            }
            val blurStage = when {
                isActive -> 0
                safeActive < 0 -> (if (index == 0) 1 else 2)
                distance == 1 -> 1
                else -> 2
            }
            val targetBlurPx = (MochyLyricsBlurStages[blurStage] / 2.6f) * density
            val blurPx by animateFloatAsState(
                targetValue = targetBlurPx,
                animationSpec = tween(350),
                label = "mochyLineBlur",
            )
            val inactiveScale = (inactiveFontSize.value / activeFontSize.value).coerceIn(0.84f, 0.96f)
            val targetScale = when {
                isActive -> 1.00f
                isUpcoming -> inactiveScale
                else -> (inactiveScale - 0.03f).coerceAtLeast(0.82f)
            }
            val scale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = tween(560, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                label = "mochyLineScale",
            )
            val targetAlpha = when {
                isActive -> 1f
                safeActive < 0 -> when (index) {
                    0 -> 0.50f
                    1 -> 0.36f
                    2 -> 0.24f
                    else -> 0.14f
                }
                isUpcoming -> 0.52f
                else -> 0.26f
            }
            val lineAlpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = tween(520, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                label = "mochyLineAlpha",
            )
            val riseDropPx by animateFloatAsState(
                targetValue = if (isActive) 0f else 3f * density,
                animationSpec = spring(dampingRatio = 1f, stiffness = 120f),
                label = "mochyLineRise",
            )
            val nextMs = lines.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 3500L)
            // Keep one constant fontSize/fontWeight for ALL lines and animate ONLY GPU scale — zero line reflow / zero jedug!
            val lyricStyle = TextStyle(
                fontFamily = MochyInterFontFamily,
                fontSize = activeFontSize,
                lineHeight = activeFontSize * lineHeightRatio,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.02).em,
                textMotion = androidx.compose.ui.text.style.TextMotion.Animated,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = lineAlpha
                        scaleX = scale
                        scaleY = scale
                        translationY = riseDropPx + stagger.lagOf(rowIdx)
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        if (blurPx > 0.15f) {
                            renderEffect = mochyLyricBlurEffect(blurPx)
                        }
                    }
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (onSeekTo != null) {
                            Modifier.clickable {
                                if (line.timeMs >= 0L) onSeekTo((line.timeMs - offset).coerceAtLeast(0L))
                            }
                        } else Modifier,
                    )
                    .padding(vertical = 2.dp),
            ) {
                if (isActive) {
                    if (showGlow) {
                        Text(
                            text = line.text,
                            color = accentColor.copy(alpha = 0.28f),
                            style = lyricStyle,
                            modifier = Modifier.graphicsLayer {
                                renderEffect = mochyLyricBlurEffect(density * 3.5f)
                            },
                        )
                    }
                    MochyProgressiveLyricText(
                        line = line,
                        nextLineStartMs = nextMs,
                        positionMsProvider = { position.positionMs() + offset },
                        brightColor = textColor,
                        dimColor = textColor.copy(alpha = 0.44f),
                        style = lyricStyle,
                        featherDp = 28.dp,
                    )
                } else {
                    Text(
                        text = line.text,
                        color = textColor,
                        style = lyricStyle,
                    )
                }
            }
        }
    }
}

// ---- Shared Mochy Photo 1 / Photo 3 Scrubber & Big Transport ------------------------------------

@Composable
internal fun MochyTransportScrubber(
    position: MochyLivePosition,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val guard = LocalMochyGestureGuard.current
    val dur = durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val curMs by remember(position) { derivedStateOf { position.positionMs() } }
    val frac = (if (dragging) dragFrac else (curMs.toFloat() / dur)).coerceIn(0f, 1f)
    val shownMs = if (dragging) (dragFrac * dur).toLong() else (curMs / 1000L) * 1000L

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .then(
                    if (!interactive) Modifier else Modifier
                        .let { m -> if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) m.systemGestureExclusion() else m }
                        .pointerInput(dur, guard) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                guard?.begin()
                                dragging = true
                                try {
                                    down.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    dragFrac = (down.position.x / w).coerceIn(0f, 1f)
                                    while (true) {
                                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        ch.consume()
                                        if (!ch.pressed) break
                                        dragFrac = (ch.position.x / w).coerceIn(0f, 1f)
                                    }
                                    onSeekTo((dragFrac * dur).toLong())
                                } finally {
                                    dragging = false
                                    guard?.end()
                                }
                            }
                        },
                ),
        ) {
            val trackH = if (dragging) 5.5.dp else 4.dp
            val thumbSize = if (dragging) 13.dp else 9.dp
            Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                val cy = size.height / 2f
                val h = trackH.toPx()
                val r = CornerRadius(h / 2f, h / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(0f, cy - h / 2f),
                    size = Size(size.width, h),
                    cornerRadius = r,
                )
                val fillW = (size.width * frac).coerceIn(0f, size.width)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.96f),
                    topLeft = Offset(0f, cy - h / 2f),
                    size = Size(fillW.coerceAtLeast(h), h),
                    cornerRadius = r,
                )
                val halfThumb = (thumbSize.toPx() / 2f).coerceAtMost(size.width / 2f)
                drawCircle(
                    color = Color.White,
                    radius = thumbSize.toPx() / 2f,
                    center = Offset(fillW.coerceIn(halfThumb, (size.width - halfThumb).coerceAtLeast(halfThumb)), cy),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = formatMochyTime(shownMs),
                color = Color.White.copy(alpha = 0.85f),
                fontFamily = MochyInterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatMochyTime(dur),
                color = Color.White.copy(alpha = 0.85f),
                fontFamily = MochyInterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun MochyBigTransportRow(
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val prevCycle = remember { MochySkipCycleState() }
    val nextCycle = remember { MochySkipCycleState() }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .clickable(enabled = !session.isPreview) {
                    scope.launch { prevCycle.step() }
                    actions.onPrevious()
                },
        ) {
            MochyAnimatedSkipGlyph(prevCycle, backwards = true, color = Color.White, width = 44.dp, small = false)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .clickable(enabled = !session.isPreview) { actions.onPlayPause() },
        ) {
            MochyAnimatedPlayGlyph(session.isPlaying, color = Color.White, height = 42.dp, small = false)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .clickable(enabled = !session.isPreview) {
                    scope.launch { nextCycle.step() }
                    actions.onNext()
                },
        ) {
            MochyAnimatedSkipGlyph(nextCycle, backwards = false, color = Color.White, width = 44.dp, small = false)
        }
    }
}

@Composable
private fun MochySheetHandle(onDismiss: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp)
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total > 90f) onDismiss()
                        total = 0f
                    },
                    onVerticalDrag = { _, dy -> if (dy > 0f) total += dy },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Box(
            Modifier
                .width(64.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.78f)),
        )
    }
}

// ---- Shared Sheets for ALL Mochy Styles (Lyrics Photo 1, Queue Photo 3, Customize) --------------

@Composable
fun MochyLyricsSheetOverlay(
    visible: Boolean,
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    onSeekTo: (Long) -> Unit,
    actions: MochyPlayerActions? = null,
    onOpenQueue: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) { it / 5 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 5 },
    ) {
        val bgKey by SpotifyModState.mochyFlagshipBg.collectAsStateWithLifecycle()
        val nextTrack = session.queue.getOrNull(session.queueIndex + 1)
        var menuOpen by remember { mutableStateOf(false) }

        Box(Modifier.fillMaxSize()) {
            MochyBackdrop(
                artworkUrl = session.song.thumbnailUrl,
                tones = tones,
                styleKey = bgKey,
                animate = session.isPlaying,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                MochySheetHandle(onDismiss = onDismiss)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = session.song.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(onClick = onDismiss),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = session.song.title,
                            color = Color.White,
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = session.song.artist,
                            color = Color.White.copy(alpha = 0.72f),
                            fontFamily = MochyInterFontFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    MochySyncedLyricsList(
                        session = session,
                        position = position,
                        textColor = Color.White,
                        accentColor = tones.accent,
                        activeFontSize = 27.sp,
                        inactiveFontSize = 24.sp,
                        lineHeightRatio = 1.24f,
                        contentPadding = PaddingValues(start = 26.dp, end = 64.dp, top = 12.dp, bottom = 110.dp),
                        verticalSpacing = 22.dp,
                        topAnchorFraction = 0.22f,
                        showGlow = true,
                        interactive = true,
                        onSeekTo = onSeekTo,
                    )
                    if (actions != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 24.dp, bottom = 4.dp),
                        ) {
                            MochyDrawableCircle(
                                iconRes = R.drawable.expand_less,
                                onClick = { menuOpen = !menuOpen },
                                size = 38.dp,
                                iconSize = 18.dp,
                                fill = Color.White.copy(alpha = 0.14f),
                                tint = Color.White.copy(alpha = 0.92f),
                            )
                            MochyDrawableCircle(
                                iconRes = if (session.liked) R.drawable.ic_untitled_heart else R.drawable.ic_untitled_heart_unfill,
                                onClick = actions.onToggleLike,
                                size = 38.dp,
                                iconSize = 18.dp,
                                fill = Color.White.copy(alpha = if (session.liked) 0.24f else 0.14f),
                                tint = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }

                if (actions != null) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(top = 2.dp, bottom = 6.dp),
                    ) {
                        MochyTransportScrubber(
                            position = position,
                            durationMs = session.safeDurationMs,
                            onSeekTo = onSeekTo,
                            interactive = !session.isPreview,
                        )
                        Spacer(Modifier.height(10.dp))
                        MochyBigTransportRow(session = session, actions = actions)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Bottom peeking "Next Song" card matching Mochy Photo 1
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(Color.White.copy(alpha = 0.03f))
                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .clickable(enabled = onOpenQueue != null) { onOpenQueue?.invoke() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = nextTrack?.thumbnailUrl ?: session.song.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Next Song",
                                color = Color.White.copy(alpha = 0.56f),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (nextTrack != null) "${nextTrack.title} - ${nextTrack.artist}" else "Up Next · ${session.queue.size} songs",
                                color = Color.White,
                                fontFamily = MochyInterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (actions != null) {
                MochyStyleMenu(
                    style = SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle().value,
                    open = menuOpen,
                    onOpenChange = { menuOpen = it },
                    tones = tones,
                    session = session,
                    actions = actions,
                    atBottom = true,
                    atStart = false,
                    edge = 175.dp,
                    end = 24.dp,
                    buttonSize = 38.dp,
                    pill = true,
                    showButton = false,
                    hideLyricsItem = true,
                )
            }
        }
    }
}

@Composable
fun MochyQueueSheetOverlay(
    visible: Boolean,
    session: MochyPlayerSession,
    actions: MochyPlayerActions,
    tones: StyleTones,
    position: MochyLivePosition? = null,
    onOpenLyrics: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) { it / 5 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 5 },
    ) {
        val bgKey by SpotifyModState.mochyFlagshipBg.collectAsStateWithLifecycle()
        val listState = rememberLazyListState()
        val upcoming = remember(session.queue, session.queueIndex) {
            if (session.queueIndex in session.queue.indices) {
                session.queue.subList(session.queueIndex + 1, session.queue.size).mapIndexed { offsetIdx, s ->
                    (session.queueIndex + 1 + offsetIdx) to s
                }
            } else {
                session.queue.mapIndexed { idx, s -> idx to s }
            }
        }
        var menuOpen by remember { mutableStateOf(false) }

        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val isWideLandscape = maxWidth > maxHeight
            MochyBackdrop(
                artworkUrl = session.song.thumbnailUrl,
                tones = tones,
                styleKey = bgKey,
                animate = session.isPlaying,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                MochySheetHandle(onDismiss = onDismiss)
                // Header: mini cover + title/artist + close/like circle
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = if (isWideLandscape) 6.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = session.song.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (isWideLandscape) 40.dp else 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(onClick = onDismiss),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isWideLandscape) "Queue · ${session.song.title}" else session.song.title,
                            color = Color.White,
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = session.song.artist,
                            color = Color.White.copy(alpha = 0.72f),
                            fontFamily = MochyInterFontFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isWideLandscape) {
                        MochyStyleCircle(
                            icon = Icons.Rounded.Close,
                            tones = tones,
                            pill = true,
                            active = false,
                            size = 38.dp,
                            onClick = onDismiss,
                        )
                    } else {
                        MochyDrawableCircle(
                            iconRes = if (session.liked) R.drawable.ic_untitled_heart else R.drawable.ic_untitled_heart_unfill,
                            onClick = actions.onToggleLike,
                            size = 40.dp,
                            iconSize = 19.dp,
                            fill = Color.White.copy(alpha = if (session.liked) 0.24f else 0.14f),
                            tint = Color.White.copy(alpha = 0.92f),
                        )
                    }
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 8.dp,
                            bottom = if (isWideLandscape) 28.dp else 128.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isWideLandscape) Modifier.navigationBarsPadding() else Modifier)
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.00f to Color.Transparent,
                                        0.04f to Color.Black,
                                        (if (isWideLandscape) 0.92f else 0.76f) to Color.Black,
                                        1.00f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    ) {
                        item(key = "header_now_playing") {
                            Text(
                                text = "Now Playing",
                                color = Color.White,
                                fontFamily = MochyInterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        item(key = "card_now_playing") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(46.dp)) {
                                    AsyncImage(
                                        model = session.song.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = 0.08f)),
                                    )
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.34f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = session.song.title,
                                        color = Color.White,
                                        fontFamily = MochyInterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = session.song.artist,
                                        color = Color.White.copy(alpha = 0.64f),
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        item(key = "header_continue") {
                            Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 6.dp)) {
                                Text(
                                    text = "Continue Playing",
                                    color = Color.White,
                                    fontFamily = MochyInterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                )
                                Text(
                                    text = if (upcoming.isNotEmpty()) "${upcoming.size} songs in queue" else "Queue is empty",
                                    color = Color.White.copy(alpha = 0.56f),
                                    fontFamily = MochyInterFontFamily,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }
                        itemsIndexed(upcoming, key = { _, pair -> "${pair.second.videoId}_${pair.first}" }) { _, (origIdx, item) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { actions.onJumpToQueue(origIdx) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.08f)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White.copy(alpha = 0.94f),
                                        fontFamily = MochyInterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.artist,
                                        color = Color.White.copy(alpha = 0.58f),
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "Remove from queue",
                                    tint = Color.White.copy(alpha = 0.48f),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { actions.onRemoveFromQueue(origIdx) }
                                        .padding(7.dp),
                                )
                            }
                        }
                    }

                    // Portrait-only floating right action stack (hidden in landscape Bedside so queue list stays completely clear)
                    if (!isWideLandscape) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 24.dp, bottom = 4.dp),
                        ) {
                            MochyDrawableCircle(
                                iconRes = R.drawable.expand_less,
                                onClick = { menuOpen = !menuOpen },
                                size = 38.dp,
                                iconSize = 18.dp,
                                fill = Color.White.copy(alpha = 0.14f),
                                tint = Color.White.copy(alpha = 0.92f),
                            )
                            MochyStyleCircle(
                                icon = Icons.Rounded.Shuffle,
                                tones = tones,
                                pill = true,
                                active = session.shuffleEnabled,
                                size = 38.dp,
                                onClick = actions.onToggleShuffle,
                            )
                            MochyStyleCircle(
                                icon = Icons.Rounded.AllInclusive,
                                tones = tones,
                                pill = true,
                                active = session.autoplayEnabled,
                                size = 38.dp,
                                onClick = actions.onToggleAutoplay,
                            )
                        }
                    }
                }

                if (!isWideLandscape) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(top = 2.dp, bottom = 6.dp),
                    ) {
                        if (position != null) {
                            MochyTransportScrubber(
                                position = position,
                                durationMs = session.safeDurationMs,
                                onSeekTo = actions.onSeekTo,
                                interactive = !session.isPreview,
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        MochyBigTransportRow(session = session, actions = actions)
                    }
                    Spacer(Modifier.height(12.dp))

                    // Bottom peeking lyrics card matching Photo 3
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                            .background(Color.White.copy(alpha = 0.03f))
                            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                            .clickable(enabled = onOpenLyrics != null) { onOpenLyrics?.invoke() }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        MochyInterludeDots(
                            isPlaying = session.isPlaying,
                            color = Color.White.copy(alpha = 0.62f),
                            dotSize = 6.dp,
                            gap = 5.dp,
                        )
                    }
                }
            }

            if (!isWideLandscape) {
                MochyStyleMenu(
                    style = SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle().value,
                    open = menuOpen,
                    onOpenChange = { menuOpen = it },
                    tones = tones,
                    session = session,
                    actions = actions,
                    atBottom = true,
                    atStart = false,
                    edge = 175.dp,
                    end = 24.dp,
                    buttonSize = 38.dp,
                    pill = true,
                    showButton = false,
                    hideQueueItem = true,
                )
            }
        }
    }
}

@Composable
fun MochyStyleCustomizeSheetOverlay(
    visible: Boolean,
    style: PlayerStyle,
    tones: StyleTones,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { it / 5 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 5 },
    ) {
        val flagshipLayout by SpotifyModState.mochyFlagshipLayout.collectAsStateWithLifecycle()
        val flagshipBg by SpotifyModState.mochyFlagshipBg.collectAsStateWithLifecycle()
        val posterVis by SpotifyModState.mochyPosterVisualizer.collectAsStateWithLifecycle()
        val ipodTheme by SpotifyModState.mochyIpodTheme.collectAsStateWithLifecycle()
        val bedsideFace by SpotifyModState.mochyBedsideClockFace.collectAsStateWithLifecycle()
        val bedsideTint by SpotifyModState.mochyBedsideNightTint.collectAsStateWithLifecycle()
        val bedsideSaver by SpotifyModState.mochyBedsideScreenSaver.collectAsStateWithLifecycle()

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF16161B))
                    .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = tr("Customize ${style.label}", "Atur ${style.label}"),
                            color = Color.White,
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = style.subtitle,
                            color = Color.White.copy(alpha = 0.60f),
                            fontFamily = MochyInterFontFamily,
                            fontSize = 12.sp,
                        )
                    }
                    MochyStyleCircle(Icons.Rounded.Close, tones, onDismiss, pill = true, size = 34.dp)
                }

                val isTuneId = com.music.bitchord.ui.AppLocale.isIndonesian()
                when (style) {
                    PlayerStyle.POSTER -> {
                        CustomizeChipRow(
                            title = if (isTuneId) "Batang visualizer melingkar" else "Rim visualizer bars",
                            options = if (isTuneId) listOf("ON" to "Nyala", "OFF" to "Mati") else listOf("ON" to "On", "OFF" to "Off"),
                            selected = if (posterVis) "ON" else "OFF",
                            onSelect = { SpotifyModState.mochyPosterVisualizer.value = (it == "ON"); SpotifyModPrefs.saveAll() },
                        )
                        CustomizeChipRow(
                            title = if (isTuneId) "Latar belakang" else "Background",
                            options = if (isTuneId) listOf("AMBIENT" to "Ambien", "COVER_GRADIENT" to "Blur sampul", "DARK_GRADIENT" to "Gelap", "SOLID" to "Solid") else listOf("AMBIENT" to "Ambient", "COVER_GRADIENT" to "Cover blur", "DARK_GRADIENT" to "Dark", "SOLID" to "Solid"),
                            selected = flagshipBg,
                            onSelect = { SpotifyModState.mochyFlagshipBg.value = it; SpotifyModPrefs.saveAll() },
                        )
                    }
                    PlayerStyle.IPOD -> {
                        CustomizeChipRow(
                            title = if (isTuneId) "Tema bodi iPod" else "iPod chassis theme",
                            options = if (isTuneId) listOf("SILVER" to "Perak", "BLACK" to "Hitam", "U2" to "U2 Merah", "TRUE_DARK" to "Gelap Pekat") else listOf("SILVER" to "Silver", "BLACK" to "Black", "U2" to "U2 Red", "TRUE_DARK" to "True Dark"),
                            selected = ipodTheme,
                            onSelect = { SpotifyModState.mochyIpodTheme.value = it; SpotifyModPrefs.saveAll() },
                        )
                    }
                    PlayerStyle.BEDSIDE -> {
                        CustomizeChipRow(
                            title = if (isTuneId) "Tampilan jam" else "Clock face",
                            options = if (isTuneId) listOf("BIG" to "Besar", "STACKED" to "Tumpuk", "ANALOG" to "Analog", "COVER" to "Sampul") else listOf("BIG" to "Big", "STACKED" to "Stacked", "ANALOG" to "Analog", "COVER" to "Cover"),
                            selected = bedsideFace,
                            onSelect = { SpotifyModState.mochyBedsideClockFace.value = it; SpotifyModPrefs.saveAll() },
                        )
                        CustomizeChipRow(
                            title = if (isTuneId) "Nuansa malam" else "Night tint",
                            options = if (isTuneId) listOf("OFF" to "Putih", "ORANGE" to "Oranye hangat", "COVER" to "Warna sampul") else listOf("OFF" to "White", "ORANGE" to "Warm orange", "COVER" to "Cover tint"),
                            selected = bedsideTint,
                            onSelect = { SpotifyModState.mochyBedsideNightTint.value = it; SpotifyModPrefs.saveAll() },
                        )
                        CustomizeChipRow(
                            title = if (isTuneId) "Pergeseran OLED screen saver" else "OLED screen saver drift",
                            options = if (isTuneId) listOf("ON" to "Nyala", "OFF" to "Mati") else listOf("ON" to "On", "OFF" to "Off"),
                            selected = if (bedsideSaver) "ON" else "OFF",
                            onSelect = { SpotifyModState.mochyBedsideScreenSaver.value = (it == "ON"); SpotifyModPrefs.saveAll() },
                        )
                    }
                    else -> {
                        CustomizeChipRow(
                            title = if (isTuneId) "Latar belakang" else "Background",
                            options = if (isTuneId) listOf("AMBIENT" to "Ambien", "COVER_GRADIENT" to "Blur sampul", "DARK_GRADIENT" to "Gelap", "SOLID" to "Solid") else listOf("AMBIENT" to "Ambient", "COVER_GRADIENT" to "Cover blur", "DARK_GRADIENT" to "Dark", "SOLID" to "Solid"),
                            selected = flagshipBg,
                            onSelect = { SpotifyModState.mochyFlagshipBg.value = it; SpotifyModPrefs.saveAll() },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun CustomizeChipRow(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.72f),
            fontFamily = MochyInterFontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEach { (key, label) ->
                val isSel = key == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) Color.White else Color.White.copy(alpha = 0.09f))
                        .clickable { onSelect(key) }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (isSel) Color.Black else Color.White.copy(alpha = 0.9f),
                        fontFamily = MochyInterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Coordinates interactive child gestures (Turntable tonearm/record scrub, Poster CoverRing scrub,
 * Bedside timeline scrub, iPod ClickWheel press/spin) with parent overlay gestures (long-press to
 * style selector, top-edge pull-to-dismiss, horizontal song swipe) so they never fight each other.
 */
@Stable
class MochyGestureGuard {
    @Volatile
    private var activeCount: Int = 0

    val isLocked: Boolean
        get() = activeCount > 0

    fun begin() {
        activeCount++
    }

    fun end() {
        if (activeCount > 0) activeCount--
    }
}

val LocalMochyGestureGuard = androidx.compose.runtime.compositionLocalOf<MochyGestureGuard?> { null }
