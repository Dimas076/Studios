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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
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
import com.music.bitchord.ui.components.iosMenuColors
import com.music.bitchord.ui.components.iosMenuPanel
import com.music.bitchord.ui.rewarp.BackdropBlurTransformation
import com.music.bitchord.ui.theme.ArtworkPalette
import com.music.bitchord.ui.theme.rememberArtworkPalette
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
                if (!playingRef || isPreview) {
                    snap.coerceIn(0L, durRef)
                } else {
                    val elapsedMs = ((System.nanoTime() - baseNano.longValue) / 1_000_000L).coerceAtLeast(0L)
                    (snap + elapsedMs).coerceIn(0L, durRef)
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
    val w = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val h = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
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
    val w = bitmap.width.coerceAtLeast(1)
    val h = bitmap.height.coerceAtLeast(1)
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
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
            val warpShader = sharedMochyWarpShader

            Box(modifier.background(tones.darkWash)) {
                if (warpShader != null && android.os.Build.VERSION.SDK_INT >= 33) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .mochyDownscaledLayer()
                            .then(
                                Modifier.drawBehind {
                                    val bmp = blurredBitmap ?: return@drawBehind
                                    val rs = warpShader as android.graphics.RuntimeShader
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
                                    rs.setInputShader("image", input)
                                    rs.setFloatUniform("resolution", size.width, size.height)
                                    rs.setFloatUniform("time", step / MochyAmbientStepsPerSec)
                                    rs.setFloatUniform("zoom", MochyWarpZoom)
                                    drawRect(androidx.compose.ui.graphics.ShaderBrush(rs))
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
                                if (size.width <= 0f || size.height <= 0f) return@drawBehind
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
                                val canvas = drawContext.canvas
                                canvas.save()
                                canvas.nativeCanvas.drawBitmapMesh(bmp, MochyWarpMeshCols, MochyWarpMeshRows, verts, 0, null, 0, paint)
                                canvas.restore()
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

            val runtimeShader = sharedMochyAmbientShader
            Spacer(
                modifier = modifier
                    .mochyDownscaledLayer()
                    .then(
                        if (runtimeShader != null && android.os.Build.VERSION.SDK_INT >= 33) {
                            Modifier.drawBehind {
                                val rs = runtimeShader as android.graphics.RuntimeShader
                                val step = floor(timeSec.floatValue * MochyAmbientStepsPerSec) / MochyAmbientStepsPerSec
                                rs.setFloatUniform("resolution", size.width, size.height)
                                rs.setFloatUniform("time", step)
                                rs.setFloatUniform("grid", shownGrid.value)
                                drawRect(androidx.compose.ui.graphics.ShaderBrush(rs))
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
) {
    val corner = when {
        atStart && atBottom -> Alignment.BottomStart
        atStart -> Alignment.TopStart
        atBottom -> Alignment.BottomEnd
        else -> Alignment.TopEnd
    }
    val backdrop = LocalMochyMenuBackdrop.current
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            if (backdrop != null && !backdrop.hasStill) backdrop.capture()
            reveal.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = 360f))
        } else {
            reveal.animateTo(0f, tween(180, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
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
                .drawBehind { drawRect(Color.Black.copy(alpha = 0.28f * reveal.value.coerceIn(0f, 1f))) }
                .pointerInput(Unit) { detectTapGestures { onOpenChange(false) } },
        )

        val rows = buildList {
            add(MochyMenuRow("Lyrics", Icons.Rounded.Subtitles) { onOpenChange(false); actions.onOpenLyrics() })
            add(MochyMenuRow("Queue", Icons.AutoMirrored.Rounded.QueueMusic) { onOpenChange(false); actions.onOpenQueue() })
            add(
                MochyMenuRow("Shuffle", Icons.Rounded.Shuffle, active = session.shuffleEnabled, separatorBefore = true) {
                    actions.onToggleShuffle()
                },
            )
            add(
                MochyMenuRow(
                    label = if (session.repeatMode == Player.REPEAT_MODE_ONE) "Repeat one" else "Repeat",
                    icon = if (session.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    active = session.repeatMode != Player.REPEAT_MODE_OFF,
                ) { actions.onCycleRepeat() },
            )
            add(MochyMenuRow("Output", Icons.Rounded.Speaker) { onOpenChange(false); actions.onOpenAudioOutput() })
            if (style.turnable && !style.isBedside) {
                add(
                    MochyMenuRow(
                        label = if (landscape) "Portrait layout" else "Landscape layout",
                        icon = Icons.Rounded.ScreenRotation,
                        active = landscape,
                        separatorBefore = true,
                    ) {
                        onOpenChange(false)
                        actions.onToggleLandscape()
                    },
                )
            }
            if (style.editable) {
                add(
                    MochyMenuRow(
                        label = tr("Customize ${style.label}", "Atur ${style.label}"),
                        icon = Icons.Rounded.Tune,
                        separatorBefore = !style.turnable || style.isBedside,
                    ) { onOpenChange(false); actions.onOpenCustomize() },
                )
            }
            add(
                MochyMenuRow(
                    label = tr("Switch style", "Ganti gaya"),
                    icon = Icons.Rounded.Palette,
                    separatorBefore = !style.editable && (!style.turnable || style.isBedside),
                ) { onOpenChange(false); actions.onOpenStyleSelector() },
            )
            add(MochyMenuRow("More options", Icons.Rounded.MoreHoriz) { onOpenChange(false); actions.onOpenMenu() })
            add(MochyMenuRow("Close player", Icons.Rounded.KeyboardArrowDown, separatorBefore = true) { onOpenChange(false); actions.onDismissPlayer() })
        }

        val originX = if (atStart) 0.14f else 0.86f
        val originY = if (atBottom) 0.96f else 0.04f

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
                    val p = reveal.value.coerceIn(0f, 1.08f)
                    val s = 0.84f + 0.16f * p
                    scaleX = s
                    scaleY = s
                    alpha = reveal.value.coerceIn(0f, 1f)
                    val dir = if (atBottom) 1f else -1f
                    translationY = (1f - reveal.value) * 10.dp.toPx() * dir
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
                    .verticalScroll(rememberScrollState(), reverseScrolling = atBottom)
                    .padding(vertical = 8.dp),
            ) {
                rows.forEach { row ->
                    if (row.separatorBefore) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 5.dp)
                                .height(0.75.dp)
                                .background(Color.White.copy(alpha = 0.12f)),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (row.active) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable(onClick = row.onClick)
                            .padding(horizontal = 12.dp, vertical = 10.5.dp),
                    ) {
                        Icon(
                            imageVector = row.icon,
                            contentDescription = null,
                            tint = if (row.active) tones.accent else Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = row.label,
                            color = if (row.active) Color.White else Color.White.copy(alpha = 0.90f),
                            fontFamily = MochyInterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = if (row.active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (row.active) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tones.accent),
                            )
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

// ---- Horizontal song swipe helper ---------------------------------------------------------------

@Composable
fun Modifier.mochySongSwipe(
    enabled: Boolean,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
): Modifier {
    val guard = LocalMochyGestureGuard.current
    return if (!enabled) this else this.pointerInput(onNext, onPrevious, guard) {
        var total = 0f
        var blocked = false
        detectHorizontalDragGestures(
            onDragStart = {
                total = 0f
                blocked = guard?.isLocked == true
            },
            onDragCancel = {
                total = 0f
                blocked = false
            },
            onDragEnd = {
                if (!blocked && guard?.isLocked != true) {
                    if (total < -130f) onNext()
                    else if (total > 130f) onPrevious()
                }
                total = 0f
                blocked = false
            },
            onHorizontalDrag = { _, amount ->
                if (!blocked && guard?.isLocked != true) {
                    total += amount
                }
            },
        )
    }
}

// ---- Shared Sheets for ALL Mochy Styles (Lyrics, Queue, Customize) ------------------------------

@Composable
fun MochyLyricsSheetOverlay(
    visible: Boolean,
    session: MochyPlayerSession,
    position: MochyLivePosition,
    tones: StyleTones,
    onSeekTo: (Long) -> Unit,
    onOpenQueue: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(300, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) { it / 6 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 6 },
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val density = LocalDensity.current.density
        val blurredBgReq = remember(session.song.thumbnailUrl, context) {
            session.song.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { url ->
                ImageRequest.Builder(context)
                    .data(url)
                    .size(CoilSize(64, 64))
                    .allowHardware(false)
                    .transformations(BackdropBlurTransformation(radiusPx = 6))
                    .build()
            }
        }
        val lines = remember(session.lyrics) { session.syncedLyrics }
        val offset = session.lyricsOffsetMs.toLong()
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
        val scrollEase = remember { CubicBezierEasing(0.42f, 0f, 0.16f, 1f) }
        LaunchedEffect(activeIndex, visible) {
            if (visible && activeIndex in lines.indices) {
                val info = listState.layoutInfo
                val targetItem = info.visibleItemsInfo.firstOrNull { it.index == activeIndex }
                val anchorY = (info.viewportEndOffset * 0.34f).toInt()
                if (targetItem != null) {
                    val delta = (targetItem.offset - anchorY).toFloat()
                    if (abs(delta) > 4f) {
                        listState.animateScrollBy(delta, tween(650, easing = scrollEase))
                    }
                } else {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }
            }
        }
        val nextTrack = session.queue.getOrNull(session.queueIndex + 1)

        Box(Modifier.fillMaxSize().background(tones.darkWash)) {
            if (blurredBgReq != null) {
                AsyncImage(
                    model = blurredBgReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.55f },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(tones.darkWash.copy(alpha = 0.72f))
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = session.song.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.1f)),
                        )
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
                                color = Color.White.copy(alpha = 0.66f),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        MochyStyleCircle(
                            icon = Icons.Rounded.Close,
                            tones = tones,
                            pill = true,
                            size = 36.dp,
                            onClick = onDismiss,
                        )
                    }
                    when {
                        lines.isEmpty() -> {
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.Subtitles, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(44.dp))
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = if (session.lyricsUnavailable) tr("No lyrics found for this song", "Lirik lagu ini tidak ditemukan") else tr("Loading lyrics…", "Memuat lirik…"),
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }
                        waitingForFirst -> {
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                MochyInterludeDots(
                                    isPlaying = session.isPlaying,
                                    color = Color.White.copy(alpha = 0.88f),
                                    dotSize = 11.dp,
                                    gap = 9.dp,
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 56.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0.00f to Color.Transparent,
                                                0.10f to Color.Black,
                                                0.88f to Color.Black,
                                                1.00f to Color.Transparent,
                                            ),
                                            blendMode = BlendMode.DstIn,
                                        )
                                    },
                            ) {
                                itemsIndexed(lines, key = { i, l -> "${l.timeMs}_$i" }) { index, line ->
                                    val safeActive = activeIndex.coerceAtLeast(0)
                                    val isActive = index == safeActive
                                    val distance = abs(index - safeActive)
                                    val targetBlurPx = when {
                                        isActive -> 0f
                                        distance == 1 -> density * 1.9f
                                        else -> density * 4.2f
                                    }
                                    val blurPx by animateFloatAsState(
                                        targetValue = targetBlurPx,
                                        animationSpec = tween(350),
                                        label = "sheetLyricBlur",
                                    )
                                    val targetScale = when {
                                        isActive -> 1.06f
                                        index > safeActive -> 0.98f
                                        else -> 0.93f
                                    }
                                    val scale by animateFloatAsState(
                                        targetValue = targetScale,
                                        animationSpec = tween(480, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                                        label = "sheetLyricScale",
                                    )
                                    val targetAlpha = when {
                                        isActive -> 1f
                                        index > safeActive -> 0.50f
                                        else -> 0.24f
                                    }
                                    val lineAlpha by animateFloatAsState(
                                        targetValue = targetAlpha,
                                        animationSpec = tween(600),
                                        label = "sheetLyricAlpha",
                                    )
                                    val nextMs = lines.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 3500L)
                                    val lyricStyle = berylLyricStyle(TextStyle(
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = if (isActive) 25.sp else 22.sp,
                                        lineHeight = if (isActive) 32.sp else 28.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    ))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                alpha = lineAlpha
                                                scaleX = scale
                                                scaleY = scale
                                                transformOrigin = TransformOrigin(0f, 0.5f)
                                                if (blurPx > 0.15f) {
                                                    renderEffect = mochyLyricBlurEffect(blurPx)
                                                }
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (line.timeMs >= 0L) onSeekTo((line.timeMs - offset).coerceAtLeast(0L))
                                            }
                                            .padding(vertical = 4.dp),
                                    ) {
                                        if (isActive) {
                                            // Soft glow halo behind active lyric line matching Mochy LyricsGlowLine videos
                                            Text(
                                                text = line.text,
                                                color = tones.accent.copy(alpha = 0.26f),
                                                style = lyricStyle,
                                                modifier = Modifier.graphicsLayer {
                                                    renderEffect = mochyLyricBlurEffect(density * 3.5f)
                                                },
                                            )
                                            MochyProgressiveLyricText(
                                                line = line,
                                                nextLineStartMs = nextMs,
                                                positionMsProvider = { position.positionMs() + offset },
                                                brightColor = Color.White,
                                                dimColor = Color.White.copy(alpha = 0.42f),
                                                style = lyricStyle,
                                                featherDp = 30.dp,
                                            )
                                        } else {
                                            Text(
                                                text = line.text,
                                                color = Color.White,
                                                style = lyricStyle,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (onOpenQueue != null && nextTrack != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                                .clickable { onOpenQueue() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            AsyncImage(
                                model = nextTrack.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.08f)),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = tr("Next Song", "Lagu Berikutnya"),
                                    color = Color.White.copy(alpha = 0.56f),
                                    fontFamily = MochyInterFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${nextTrack.title} · ${nextTrack.artist}",
                                    color = Color.White,
                                    fontFamily = MochyInterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Open queue",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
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
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically(tween(280)) { it / 6 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 6 },
    ) {
        val listState = rememberLazyListState()
        LaunchedEffect(visible, session.queueIndex) {
            if (visible && session.queueIndex in session.queue.indices) {
                listState.scrollToItem((session.queueIndex - 1).coerceAtLeast(0))
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(tones.darkWash.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = tr("Up next", "Berikutnya"),
                            color = Color.White,
                            fontFamily = MochyInterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                        Text(
                            text = tr("${session.queue.size} tracks in queue", "${session.queue.size} lagu dalam antrean"),
                            color = Color.White.copy(alpha = 0.6f),
                            fontFamily = MochyInterFontFamily,
                            fontSize = 12.sp,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MochyStyleCircle(
                            icon = Icons.Rounded.Shuffle,
                            tones = tones,
                            pill = true,
                            active = session.shuffleEnabled,
                            size = 36.dp,
                            onClick = actions.onToggleShuffle,
                        )
                        MochyStyleCircle(
                            icon = if (session.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            tones = tones,
                            pill = true,
                            active = session.repeatMode != Player.REPEAT_MODE_OFF,
                            size = 36.dp,
                            onClick = actions.onCycleRepeat,
                        )
                        MochyStyleCircle(
                            icon = Icons.Rounded.Close,
                            tones = tones,
                            pill = true,
                            size = 36.dp,
                            onClick = onDismiss,
                        )
                    }
                }
                if (session.queue.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr("Queue is empty", "Antrean kosong"),
                                color = Color.White.copy(alpha = 0.65f),
                                fontFamily = MochyInterFontFamily,
                                fontSize = 14.sp,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(session.queue, key = { idx, s -> "${s.videoId}_$idx" }) { idx, item ->
                            val isCurrent = idx == session.queueIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCurrent) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable { actions.onJumpToQueue(idx) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(46.dp)) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color.White.copy(alpha = 0.08f)),
                                    )
                                    if (isCurrent) {
                                        Box(
                                            Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(Color.Black.copy(alpha = 0.42f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.90f),
                                        fontFamily = MochyInterFontFamily,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.artist,
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontFamily = MochyInterFontFamily,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = Color.White.copy(alpha = 0.42f),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { actions.onRemoveFromQueue(idx) }
                                            .padding(7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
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

                when (style) {
                    PlayerStyle.POSTER -> {
                        CustomizeChipRow(
                            title = tr("Rim visualizer bars", "Batang visualizer tepi"),
                            options = listOf("ON" to "On", "OFF" to "Off"),
                            selected = if (posterVis) "ON" else "OFF",
                            onSelect = { SpotifyModState.mochyPosterVisualizer.value = (it == "ON"); SpotifyModPrefs.saveAll() },
                        )
                        CustomizeChipRow(
                            title = tr("Background", "Latar belakang"),
                            options = listOf("AMBIENT" to "Ambient", "COVER_GRADIENT" to "Cover blur", "DARK_GRADIENT" to "Dark", "SOLID" to "Solid"),
                            selected = flagshipBg,
                            onSelect = { SpotifyModState.mochyFlagshipBg.value = it; SpotifyModPrefs.saveAll() },
                        )
                    }
                    PlayerStyle.IPOD -> {
                        CustomizeChipRow(
                            title = tr("iPod chassis theme", "Warna bodi iPod"),
                            options = listOf("SILVER" to "Silver", "BLACK" to "Black", "U2" to "U2 Red", "TRUE_DARK" to "True Dark"),
                            selected = ipodTheme,
                            onSelect = { SpotifyModState.mochyIpodTheme.value = it; SpotifyModPrefs.saveAll() },
                        )
                    }
                    PlayerStyle.BEDSIDE -> {
                        CustomizeChipRow(
                            title = tr("Clock face", "Tampilan jam"),
                            options = listOf("BIG" to "Big", "STACKED" to "Stacked", "ANALOG" to "Analog", "COVER" to "Cover"),
                            selected = bedsideFace,
                            onSelect = { SpotifyModState.mochyBedsideClockFace.value = it; SpotifyModPrefs.saveAll() },
                        )
                        CustomizeChipRow(
                            title = tr("Night tint", "Warna malam"),
                            options = listOf("OFF" to "White", "ORANGE" to "Warm orange", "COVER" to "Cover tint"),
                            selected = bedsideTint,
                            onSelect = { SpotifyModState.mochyBedsideNightTint.value = it; SpotifyModPrefs.saveAll() },
                        )
                        CustomizeChipRow(
                            title = tr("OLED screen saver drift", "Geser pelindung layar OLED"),
                            options = listOf("ON" to "On", "OFF" to "Off"),
                            selected = if (bedsideSaver) "ON" else "OFF",
                            onSelect = { SpotifyModState.mochyBedsideScreenSaver.value = (it == "ON"); SpotifyModPrefs.saveAll() },
                        )
                    }
                    else -> {
                        CustomizeChipRow(
                            title = tr("Background", "Latar belakang"),
                            options = listOf("AMBIENT" to "Ambient", "COVER_GRADIENT" to "Cover blur", "DARK_GRADIENT" to "Dark", "SOLID" to "Solid"),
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
