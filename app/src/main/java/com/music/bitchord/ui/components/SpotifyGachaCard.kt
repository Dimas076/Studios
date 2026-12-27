package com.music.bitchord.ui.components

import com.music.bitchord.ui.tr
import android.content.Context
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

data class GachaTrack(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
)

private val YtmSizeRegex = Regex("=w\\d+-h\\d+[^&]*")
private val GoogleSizeRegex = Regex("=s\\d+[^&]*")

/** Upscale YTM/Google thumbnail URLs to razor-sharp 1200x1200 HD just like Mochy-Music's `url.resize(1200, 1200)`. */
private fun String?.toHeroHdUrl(): String? {
    if (this.isNullOrBlank()) return null
    return when {
        YtmSizeRegex.containsMatchIn(this) -> YtmSizeRegex.replace(this, "=w1200-h1200-l90-rj")
        GoogleSizeRegex.containsMatchIn(this) -> GoogleSizeRegex.replace(this, "=s1200")
        else -> this
    }
}

private class MochyGachaSounds(private val context: Context) {
    private var pool: SoundPool? = null
    private var tickSound = 0
    private var winSound = 0
    private var lastTick = 0L

    fun prepare() {
        if (pool != null) return
        runCatching {
            val created = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .build()
            tickSound = created.load(context, R.raw.gacha_tick, 1)
            winSound = created.load(context, R.raw.gacha_win, 1)
            pool = created
        }
    }

    fun tick() {
        val now = SystemClock.uptimeMillis()
        if (now - lastTick < 28L) return
        lastTick = now
        pool?.play(tickSound, 0.5f, 0.5f, 1, 0, 0.94f + Random.nextFloat() * 0.12f)
    }

    fun win() {
        pool?.play(winSound, 0.75f, 0.75f, 2, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
    }
}

private val HeroSlideEasing = CubicBezierEasing(0.32f, 0f, 0.15f, 1f)
private val GachaRollEasing = CubicBezierEasing(0.10f, 0.88f, 0.16f, 1.0f)

private sealed interface MochyHeroPage {
    data object NowPlaying : MochyHeroPage
    data class Spotlight(
        val label: String,
        val track: GachaTrack,
        val seedCoverUrl: String? = null,
        val seedSubject: String? = null,
        val roundSeed: Boolean = false,
        val pillText: String = "▶  Play",
    ) : MochyHeroPage
    data object Gacha : MochyHeroPage
    data object SpeedDial : MochyHeroPage
    data object ListenTogether : MochyHeroPage
    data object Recap : MochyHeroPage
    data object Rewrap : MochyHeroPage
}

/**
 * Full-bleed edge-to-edge Mochy-Music `HeroCarousel`:
 * - 1200x1200 HD upscaled artwork (`toHeroHdUrl`) so covers are crystal sharp
 * - Unlimited infinite horizontal swiping (`Int.MAX_VALUE`)
 * - Mochy `PageWipe` curved wipe + 18dp blur + `pageMediaDrift` + `pageTextDrift`
 * - Mochy scroll-down blur/dim/scale animation (`scrollProgress`) matching video `452222.mp4`
 */
@Composable
fun SpotifyHomeMochyHero(
    candidates: List<GachaTrack>,
    scrollProgress: () -> Float = { 0f },
    onPlayTrack: (GachaTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pool = remember(candidates) {
        candidates.distinctBy { it.id }.take(18).map { it.copy(artworkUrl = it.artworkUrl.toHeroHdUrl()) }
    }
    if (pool.size < 2) return

    val pages = remember(pool) {
        buildList<MochyHeroPage> {
            // 1. Live Now Playing card (replaces Continue -> opens Media Player directly)
            add(MochyHeroPage.NowPlaying)
            // 2. Existing Speed Dial card (preserved)
            add(MochyHeroPage.SpeedDial)
            // 3. Existing Listen Together card (14s hold + Live Global Chat + Idle Video, preserved)
            add(MochyHeroPage.ListenTogether)
            // 4. NEW Mochy Sequel: "Because you like [tiny cover] Song"
            if (pool.size > 1) {
                val seed = pool[0]
                add(
                    MochyHeroPage.Spotlight(
                        label = tr("Because you like", "Karena kamu suka"),
                        track = pool[1],
                        seedCoverUrl = seed.artworkUrl,
                        seedSubject = seed.title,
                    ),
                )
            }
            // 5. Existing On repeat card (preserved)
            if (pool.size > 2) add(MochyHeroPage.Spotlight(tr("On repeat", "Diputar terus"), pool[2]))
            // 6. Existing Gacha card (preserved)
            add(MochyHeroPage.Gacha)
            // 7. NEW Mochy Sequel: "More from [round cover] Artist"
            if (pool.size > 3) {
                val seed = pool[2]
                add(
                    MochyHeroPage.Spotlight(
                        label = tr("More from", "Lainnya dari"),
                        track = pool[3],
                        seedCoverUrl = seed.artworkUrl,
                        seedSubject = seed.artist.ifBlank { seed.title },
                        roundSeed = true,
                    ),
                )
            }
            // 8. Existing Recap card (preserved)
            add(MochyHeroPage.Recap)
            // 9. NEW Mochy Sequel: "Back in rotation"
            if (pool.size > 4) add(MochyHeroPage.Spotlight(tr("Back in rotation", "Diputar lagi"), pool[4]))
            // 10. NEW Mochy Sequel: "Inspired by [tiny cover] Song"
            if (pool.size > 5) {
                val seed = pool[1]
                add(
                    MochyHeroPage.Spotlight(
                        label = tr("Inspired by", "Terinspirasi dari"),
                        track = pool[5],
                        seedCoverUrl = seed.artworkUrl,
                        seedSubject = seed.title,
                    ),
                )
            }
            // 11. Existing Because you listen to card (preserved)
            if (pool.size > 6) {
                add(
                    MochyHeroPage.Spotlight(
                        label = tr("Because you listen to", "Karena kamu mendengarkan"),
                        track = pool[6],
                        seedCoverUrl = pool[6].artworkUrl,
                        seedSubject = pool[6].artist.ifBlank { pool[6].title },
                        roundSeed = true,
                    ),
                )
            }
            // 12. NEW Mochy Sequel: "You may also like"
            if (pool.size > 7) add(MochyHeroPage.Spotlight("You may also like", pool[7]))
            // 13. Existing Animated Rewrap card (preserved)
            add(MochyHeroPage.Rewrap)
        }
    }

    val startPage = remember(pages.size) {
        val mid = Int.MAX_VALUE / 2
        mid - mid.mod(pages.size)
    }
    val pagerState = rememberPagerState(initialPage = startPage) { Int.MAX_VALUE }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var gachaRolling by remember { mutableStateOf(false) }
    var showSpeedDial by remember { mutableStateOf(false) }

    var userSwipe by remember { mutableStateOf(false) }
    LaunchedEffect(isDragged) { if (isDragged) userSwipe = true }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collect { if (!it) userSwipe = false }
    }
    val wipeCurve by animateFloatAsState(if (userSwipe) 1f else 0f, tween(260), label = "heroWipeCurve")
    val edgeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // Quantized scroll-down blur cache (Mochy-Music Home scroll-away blur)
    val scrollBlurCache = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (1..8).associateWith { step ->
                val r = step * 1.75f
                AndroidRenderEffect
                    .createBlurEffect(r, r, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            emptyMap<Int, RenderEffect>()
        }
    }

    val isOnMainTab by SpotifyModState.isOnMainTab.collectAsState()
    val isInBackground by SpotifyModState.isAppInBackground.collectAsState()
    LaunchedEffect(pagerState.settledPage, isDragged, gachaRolling, pages.size, isOnMainTab, isInBackground) {
        if (isDragged || gachaRolling || isInBackground || !isOnMainTab) return@LaunchedEffect
        val settled = pagerState.settledPage
        val curHeroPage = pages[settled.mod(pages.size)]
        val holdMs = when (curHeroPage) {
            is MochyHeroPage.ListenTogether -> 14_000L
            is MochyHeroPage.Gacha -> 9_500L
            else -> 5_500L
        }
        delay(holdMs)
        if (!isDragged && !gachaRolling && !isInBackground && isOnMainTab &&
            pagerState.settledPage == settled && scrollProgress() < 0.35f
        ) {
            pagerState.animateScrollToPage(
                settled + 1,
                animationSpec = tween(820, easing = HeroSlideEasing),
            )
        }
    }

    val isV2 by SpotifyModState.uiStyleV2.collectAsState()
    val v2CardShape = remember { RoundedCornerShape(30.dp) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isV2) 446.dp else 456.dp)
            .padding(
                start = if (isV2) 14.dp else 0.dp,
                end = if (isV2) 14.dp else 0.dp,
                top = if (isV2) 6.dp else 0.dp,
                bottom = if (isV2) 12.dp else 8.dp,
            )
            .graphicsLayer {
                val p = scrollProgress().coerceIn(0f, 1f)
                if (p > 0.005f) {
                    val sc = 1f - 0.06f * p
                    scaleX = sc
                    scaleY = sc
                    alpha = (1f - 0.78f * p).coerceIn(0.18f, 1f)
                    translationY = p * size.height * 0.22f
                    renderEffect = if (p < 0.95f && scrollBlurCache.isNotEmpty()) {
                        val step = (p * scrollBlurCache.size).roundToInt().coerceIn(0, scrollBlurCache.size)
                        scrollBlurCache[step]
                    } else {
                        null
                    }
                } else {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                    translationY = 0f
                    renderEffect = null
                }
            }
            .then(
                if (isV2) {
                    Modifier
                        .clip(v2CardShape)
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f)),
                            ),
                            v2CardShape,
                        )
                } else {
                    Modifier
                }
            ),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !gachaRolling,
            modifier = Modifier.fillMaxSize(),
        ) { pageIdx ->
            val pageOffset: () -> Float = {
                (pageIdx - pagerState.currentPage) - pagerState.currentPageOffsetFraction
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isV2) {
                            val off = pageOffset().coerceIn(-1.2f, 1.2f)
                            val absOff = kotlin.math.abs(off)
                            val sc = 1f - absOff * 0.055f
                            scaleX = sc
                            scaleY = sc
                            rotationY = (-off * 5.5f).coerceIn(-7f, 7f)
                            cameraDistance = 16f * density
                        }
                    },
            ) {
            when (val item = pages[pageIdx.mod(pages.size)]) {
                MochyHeroPage.NowPlaying -> {
                    val liveTitle by SpotifyModState.floatingSongTitle.collectAsState()
                    val liveArtist by SpotifyModState.floatingSongArtist.collectAsState()
                    val liveArt by SpotifyModState.floatingArtworkUrl.collectAsState()
                    val livePlaying by SpotifyModState.floatingIsPlaying.collectAsState()
                    val hasLiveTrack = liveTitle.isNotBlank()
                    val activeTrack = if (hasLiveTrack) {
                        GachaTrack(
                            id = "now_playing_live",
                            title = liveTitle,
                            artist = liveArtist,
                            artworkUrl = liveArt.toHeroHdUrl() ?: pool[0].artworkUrl,
                        )
                    } else {
                        pool[0]
                    }
                    MochySpotlightHeroPage(
                        label = tr("Now playing", "Sedang diputar"),
                        track = activeTrack,
                        isLiveNowPlaying = hasLiveTrack && livePlaying,
                        pillText = if (hasLiveTrack) tr("♪  Open Player", "♪  Buka Pemutar") else tr("▶  Now Playing", "▶  Sedang Diputar"),
                        pageOffset = pageOffset,
                        wipeCurve = { wipeCurve },
                        edgeBlur = edgeBlur,
                        onPlay = {
                            if (hasLiveTrack) {
                                SpotifyModState.openNowPlayingTrigger.value = System.nanoTime()
                            } else {
                                onPlayTrack(pool[0])
                                SpotifyModState.openNowPlayingTrigger.value = System.nanoTime()
                            }
                        },
                    )
                }
                is MochyHeroPage.Spotlight -> MochySpotlightHeroPage(
                    label = item.label,
                    track = item.track,
                    seedCoverUrl = item.seedCoverUrl,
                    seedSubject = item.seedSubject,
                    roundSeed = item.roundSeed,
                    pillText = item.pillText,
                    pageOffset = pageOffset,
                    wipeCurve = { wipeCurve },
                    edgeBlur = edgeBlur,
                    onPlay = { onPlayTrack(item.track) },
                )
                MochyHeroPage.SpeedDial -> MochySpeedDialHeroPage(
                    covers = pool.mapNotNull { it.artworkUrl }.distinct().take(16),
                    pageOffset = pageOffset,
                    wipeCurve = { wipeCurve },
                    edgeBlur = edgeBlur,
                    onSummon = { showSpeedDial = true },
                )
                MochyHeroPage.Gacha -> MochyFullGachaHeroPage(
                    pool = pool,
                    pageOffset = pageOffset,
                    wipeCurve = { wipeCurve },
                    edgeBlur = edgeBlur,
                    onRollingChanged = { gachaRolling = it },
                    onPlayTrack = onPlayTrack,
                )
                MochyHeroPage.Rewrap -> MochyAnimatedRewrapHeroPage(
                    covers = pool.mapNotNull { it.artworkUrl }.distinct().take(4),
                    isCurrentPage = (pageIdx == pagerState.currentPage) && !isDragged && scrollProgress() < 0.35f,
                    pageOffset = pageOffset,
                    wipeCurve = { wipeCurve },
                    edgeBlur = edgeBlur,
                    onOpenRewrap = { SpotifyModState.showRewrapModal.value = true },
                )
                MochyHeroPage.ListenTogether -> MochyListenTogetherHeroPage(
                    isActivePage = (pageIdx == pagerState.currentPage) && scrollProgress() < 0.45f,
                    pageOffset = pageOffset,
                    wipeCurve = { wipeCurve },
                    edgeBlur = edgeBlur,
                    onOpen = { com.auvalys.music.feature.live.AuvalysLiveClient.showSheet.value = true },
                )
                MochyHeroPage.Recap -> MochyRecapHeroPage(
                    artworkUrl = pool.firstOrNull()?.artworkUrl,
                    pageOffset = pageOffset,
                    wipeCurve = { wipeCurve },
                    edgeBlur = edgeBlur,
                    onOpenRecap = { SpotifyModState.showRecapModal.value = true },
                )
            }
            }
        }
        if (isV2) {
            val activeIdx = pagerState.currentPage.mod(pages.size) + 1
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp, end = 16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.46f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "${activeIdx.toString().padStart(2, '0')} / ${pages.size.toString().padStart(2, '0')}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.90f),
                )
            }
        }
    }
    if (showSpeedDial) {
        MochySpeedDialSheet(
            tracks = pool,
            onPlayTrack = onPlayTrack,
            onDismiss = { showSpeedDial = false },
        )
    }
}

/**
 * Authentic animated Mochy-Music `RewrapHeroPage` ported 1:1 from RewrapHero.kt:
 * Drifting teal-to-peach liquid wash, giant breathing 2-digit year, staggered floating 4-cover staircase,
 * and zero-cost clock that pauses automatically when off-screen or scrolled away.
 */
@Composable
private fun MochyAnimatedRewrapHeroPage(
    covers: List<String>,
    isCurrentPage: Boolean,
    pageOffset: () -> Float,
    wipeCurve: () -> Float,
    edgeBlur: Boolean,
    onOpenRewrap: () -> Unit,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val yearShort = remember {
        (java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) % 100).toString().padStart(2, '0')
    }
    val clockSec = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val onMainTab by SpotifyModState.isOnMainTab.collectAsState()
    val inBg by SpotifyModState.isAppInBackground.collectAsState()
    LaunchedEffect(isCurrentPage, onMainTab, inBg) {
        if (!isCurrentPage || !onMainTab || inBg) return@LaunchedEffect
        var lastMs = android.os.SystemClock.uptimeMillis()
        while (true) {
            kotlinx.coroutines.delay(50L) // ~20fps smooth ambient drift; 6x fewer backdrop invalidations
            val nowMs = android.os.SystemClock.uptimeMillis()
            val dt = ((nowMs - lastMs) / 1000f).coerceIn(0f, 0.08f)
            lastMs = nowMs
            clockSec.floatValue += dt
        }
    }
    val stairSteps = remember {
        arrayOf(
            floatArrayOf(0.84f, 0.20f),
            floatArrayOf(0.68f, 0.31f),
            floatArrayOf(0.50f, 0.43f),
            floatArrayOf(0.34f, 0.56f),
        )
    }
    val yearBrush = remember {
        Brush.linearGradient(
            listOf(Color(0xFFA9E1E6).copy(alpha = 0.92f), Color(0xFFE6B07A).copy(alpha = 0.78f)),
        )
    }
    val bgBrush = remember {
        Brush.linearGradient(
            0f to Color(0xFF2E6168),
            0.45f to Color(0xFF1A2A32),
            0.78f to Color(0xFF6A4630),
            1f to Color(0xFF12191C),
        )
    }

    PageWipe(pageOffset = pageOffset, curve = wipeCurve, blur = edgeBlur) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = onOpenRewrap)
                .background(bgBrush),
        ) {
            val w = maxWidth
            val h = maxHeight
            val orbBrush = remember(w, h, density) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFFD69A62).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(with(density) { (w * 0.85f).toPx() }, with(density) { (h * 0.18f).toPx() }),
                    radius = with(density) { (w * 0.8f).toPx() },
                )
            }

            // Drifting ambient peach & teal glow orbs (deferred draw-phase read!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = clockSec.floatValue
                        translationX = kotlin.math.sin(t * 0.45f) * 24.dp.toPx()
                        translationY = kotlin.math.cos(t * 0.35f) * 18.dp.toPx()
                    }
                    .background(orbBrush),
            )

            // Giant breathing 2-digit year typography (deferred draw-phase read!)
            androidx.compose.foundation.text.BasicText(
                text = yearShort,
                style = androidx.compose.ui.text.TextStyle(
                    fontWeight = FontWeight.Black,
                    fontSize = with(density) { (w * 0.72f).toSp() },
                    letterSpacing = (-4).sp,
                    brush = yearBrush,
                ),
                softWrap = false,
                overflow = TextOverflow.Visible,
                modifier = Modifier
                    .offset(x = -w * 0.05f, y = h * 0.14f)
                    .graphicsLayer {
                        val t = clockSec.floatValue
                        translationX = kotlin.math.sin(t * 0.32f) * 8.dp.toPx()
                        alpha = 0.88f
                    },
            )

            // Animated 4-cover staircase stepping down to the left (deferred draw-phase read!)
            val stair = w * 0.48f
            val shape = remember(stair) { RoundedCornerShape(stair * 0.13f) }
            stairSteps.forEachIndexed { k, step ->
                val url = covers.getOrNull(k % covers.size.coerceAtLeast(1))
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .offset(x = w * step[0] - stair * 0.35f, y = h * step[1])
                        .size(stair)
                        .graphicsLayer {
                            val t = clockSec.floatValue
                            translationY = kotlin.math.sin(t * 0.85f + k * 1.15f) * 4.dp.toPx()
                            rotationZ = -4f + k * 1.5f
                        }
                        .clip(shape)
                        .background(Color(0xFF282C34)),
                )
            }

            // Hero scrims
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.92f),
                        ),
                    ),
            )

            // Title & View pill
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, end = 20.dp, bottom = 26.dp),
            ) {
                Text(
                    text = SpotifyModState.brandStyle.collectAsState().value.rewrapLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA9E1E6),
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Your yearly rewrap\nis here",
                    fontSize = 32.sp,
                    lineHeight = 35.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable(onClick = onOpenRewrap)
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "View",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MochySpotlightHeroPage(
    label: String,
    track: GachaTrack,
    seedCoverUrl: String? = null,
    seedSubject: String? = null,
    roundSeed: Boolean = false,
    isLiveNowPlaying: Boolean = false,
    pillText: String = "▶  Play",
    pageOffset: () -> Float,
    wipeCurve: () -> Float,
    edgeBlur: Boolean,
    onPlay: () -> Unit,
) {
    val isV2 by SpotifyModState.uiStyleV2.collectAsState()
    var heroBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val pillInteraction = remember { MutableInteractionSource() }
    val pillPressed by pillInteraction.collectIsPressedAsState()
    val pillScale by animateFloatAsState(
        targetValue = if (pillPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 550f),
        label = "heroPillBounce",
    )

    fun triggerAction() {
        onPlay()
    }

    PageWipe(pageOffset = pageOffset, curve = wipeCurve, blur = edgeBlur) {
        AsyncImage(
            model = track.artworkUrl,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { heroBounds = it.boundsInRoot() }
                .pageMediaDrift(pageOffset)
                .background(Color(0xFF141418))
                .clickable(onClick = ::triggerAction),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.52f),
                        0.26f to Color.Transparent,
                        0.60f to Color.Black.copy(alpha = 0.65f),
                        0.86f to Color.Black.copy(alpha = 0.92f),
                        1.0f to Color.Black,
                    ),
                ),
        )
        Box(modifier = Modifier.matchParentSize().pageTextDrift(pageOffset)) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.92f)
                    .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            ) {
                // Clean frameless HeroLabelLine (zero outline, zero text background box)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier,
                ) {
                    if (isLiveNowPlaying) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1ED760)),
                        )
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.72f),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    if (!seedCoverUrl.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        AsyncImage(
                            model = seedCoverUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(if (roundSeed) CircleShape else RoundedCornerShape(5.dp))
                                .background(Color(0xFF282830)),
                        )
                    }
                    if (!seedSubject.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = seedSubject,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.90f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val fullTitle = if (track.artist.isNotBlank()) "${track.title} - ${track.artist}" else track.title
                AnimatedContent(
                    targetState = fullTitle,
                    transitionSpec = {
                        (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 420f)) { it / 3 } + fadeIn(tween(220)))
                            .togetherWith(slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(140)))
                            .using(SizeTransform(clip = false))
                    },
                    label = "mochyHeroTitleSwap",
                ) { text ->
                    Text(
                        text = text,
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
                        letterSpacing = (-0.5).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(14.dp))
                // Mochy sequel pressBounce light frosted HeroPill (V2 uses crisp elevated pure white + specular rim)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(CircleShape)
                        .background(if (isV2) Color.White.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.68f))
                        .then(if (isV2) Modifier.border(1.dp, Color.White, CircleShape) else Modifier)
                        .clickable(
                            interactionSource = pillInteraction,
                            indication = null,
                            onClick = ::triggerAction,
                        )
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    AnimatedContent(
                        targetState = pillText,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.65f, animationSpec = spring(0.55f, 650f)) + fadeIn(tween(130)))
                                .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = tween(110)) + fadeOut(tween(90)))
                                .using(SizeTransform(clip = false) { _, _ -> spring(0.75f, 520f) })
                        },
                        label = "mochyHeroPillSwap",
                    ) { labelStr ->
                        Text(
                            text = labelStr,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F1F22),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MochyFullGachaHeroPage(
    pool: List<GachaTrack>,
    pageOffset: () -> Float,
    wipeCurve: () -> Float,
    edgeBlur: Boolean,
    onRollingChanged: (Boolean) -> Unit,
    onPlayTrack: (GachaTrack) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val sounds = remember(context) { MochyGachaSounds(context.applicationContext) }

    LaunchedEffect(sounds) { sounds.prepare() }
    DisposableEffect(sounds) { onDispose { sounds.release() } }

    val reel = remember { Animatable(0f) }
    val pointerKick = remember { Animatable(0f) }
    val landPop = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    val dieSpin = remember { Animatable(0f) }

    var isRolling by remember { mutableStateOf(false) }
    var landedTrack by remember { mutableStateOf<GachaTrack?>(null) }
    var lastTickIndex by remember { mutableIntStateOf(0) }

    PageWipe(pageOffset = pageOffset, curve = wipeCurve, blur = edgeBlur) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pageMediaDrift(pageOffset)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF2B352D), Color(0xFF171A19), Color.Black),
                    ),
                ),
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 28.dp, top = 20.dp)
                    .size(72.dp)
                    .graphicsLayer {
                        rotationZ = -pointerKick.value * 14f
                        scaleX = 1f + pointerKick.value * 0.1f
                        scaleY = 1f + pointerKick.value * 0.1f
                    },
            ) {
                val p = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.12f)
                    lineTo(size.width * 0.90f, size.height * 0.50f)
                    lineTo(size.width * 0.14f, size.height * 0.88f)
                    close()
                }
                drawPath(p, color = Color(0xFFFF7A7A).copy(alpha = 0.88f))
            }

            val currentPos = reel.value
            val baseIdx = currentPos.roundToInt()
            if (isRolling && baseIdx != lastTickIndex) {
                lastTickIndex = baseIdx
                sounds.tick()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    pointerKick.snapTo(1f)
                    pointerKick.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .width(184.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                if (burst.value > 0f && burst.value < 1f) {
                    Canvas(modifier = Modifier.size(174.dp)) {
                        val b = burst.value
                        drawCircle(
                            color = Color(0xFF1ED760).copy(alpha = (1f - b) * 0.72f),
                            radius = size.minDimension * (0.44f + 0.34f * b),
                            style = Stroke(width = (8f * (1f - b) + 2f)),
                        )
                    }
                }
                for (offsetSlot in -1..1) {
                    val idx = ((baseIdx + offsetSlot) % pool.size + pool.size) % pool.size
                    val item = pool[idx]
                    val dist = offsetSlot - (currentPos - baseIdx)
                    val yShiftDp = dist * 176f
                    val focusScale = (1f - abs(dist) * 0.16f).coerceIn(0.76f, 1.0f) *
                        if (offsetSlot == 0) landPop.value else 1f
                    AsyncImage(
                        model = item.artworkUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset { IntOffset(0, (yShiftDp * density).roundToInt()) }
                            .graphicsLayer {
                                scaleX = focusScale
                                scaleY = focusScale
                                alpha = (1f - abs(dist) * 0.38f).coerceIn(0.4f, 1f)
                            }
                            .size(166.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xFF282830)),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black))),
            )
        }

        Box(modifier = Modifier.matchParentSize().pageTextDrift(pageOffset)) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.62f)
                    .padding(start = 20.dp, bottom = 22.dp),
            ) {
                Text(
                    text = if (landedTrack != null && !isRolling) "You got" else "Gacha here!",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (landedTrack != null && !isRolling) {
                        "${landedTrack!!.title} - ${landedTrack!!.artist}"
                    } else {
                        "Random plays"
                    },
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f))
                        .clickable(enabled = !isRolling) {
                            scope.launch {
                                isRolling = true
                                onRollingChanged(true)
                                val spins = Random.nextInt(16, 26)
                                val target = reel.value.roundToInt() + spins
                                val duration = Random.nextInt(1850, 2400)
                                launch {
                                    dieSpin.snapTo(0f)
                                    dieSpin.animateTo(720f, tween(duration, easing = GachaRollEasing))
                                }
                                reel.animateTo(
                                    targetValue = target.toFloat(),
                                    animationSpec = tween(durationMillis = duration, easing = GachaRollEasing),
                                )
                                val winnerIdx = ((target % pool.size) + pool.size) % pool.size
                                val winner = pool[winnerIdx]
                                landedTrack = winner
                                isRolling = false
                                onRollingChanged(false)
                                sounds.win()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                launch {
                                    landPop.snapTo(1.14f)
                                    landPop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                }
                                launch {
                                    burst.snapTo(0f)
                                    burst.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                }
                                onPlayTrack(winner)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = dieSpin.value },
                    ) {
                        drawRoundRect(
                            color = Color.White,
                            cornerRadius = CornerRadius(3.5.dp.toPx()),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        val r = 1.4.dp.toPx()
                        drawCircle(Color.White, r, Offset(size.width * 0.32f, size.height * 0.32f))
                        drawCircle(Color.White, r, Offset(size.width * 0.68f, size.height * 0.32f))
                        drawCircle(Color.White, r, Offset(size.width * 0.50f, size.height * 0.50f))
                        drawCircle(Color.White, r, Offset(size.width * 0.32f, size.height * 0.68f))
                        drawCircle(Color.White, r, Offset(size.width * 0.68f, size.height * 0.68f))
                    }
                    Text(
                        text = if (isRolling) "rolling!!" else "roll!!",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun MochyRecapHeroPage(
    artworkUrl: String?,
    pageOffset: () -> Float,
    wipeCurve: () -> Float,
    edgeBlur: Boolean,
    onOpenRecap: () -> Unit,
) {
    PageWipe(pageOffset = pageOffset, curve = wipeCurve, blur = edgeBlur) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pageMediaDrift(pageOffset)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0E3A24), Color(0xFF101815), Color.Black),
                    ),
                )
                .clickable(onClick = onOpenRecap),
        ) {
            if (artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 22.dp, top = 28.dp)
                        .size(156.dp)
                        .clip(RoundedCornerShape(24.dp)),
                )
            }
        }
        Box(modifier = Modifier.matchParentSize().pageTextDrift(pageOffset)) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.72f)
                    .padding(start = 20.dp, bottom = 22.dp),
            ) {
                val brandStyle = SpotifyModState.brandStyle.collectAsState().value
                Text(
                    text = brandStyle.recapLabel,
                    fontSize = 13.sp,
                    color = Color(brandStyle.accentHex),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("Scratch ID Card & View Receipt", "Gosok Kartu & Lihat Struk"),
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(brandStyle.accentHex))
                        .clickable(onClick = onOpenRecap)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "Open Recap →",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                    )
                }
            }
        }
    }
}

private val HERO_IDLE_APHORISMS = listOf(
    "Ephemeral cadence outlives the silence.",
    "In quietude, resonance becomes ineffable.",
    "Stillness is merely an unplucked chord.",
    "Every lacuna harbors an incipient nocturne.",
    "Euphony lingers where clamor subsides.",
    "A quiescent pulse awaits its crescendo.",
    "Solitude distills the architecture of sound.",
    "Beneath inertia sleeps an untempered fugue.",
    "Liminal hush precedes every luminous refrain.",
    "Subtlety endures beyond ephemeral tumult.",
    "Silence is the obsidian frame of melody.",
    "Where echoes wane, lucidity crystallizes.",
)

@Composable
private fun MochyListenTogetherHeroPage(
    isActivePage: Boolean,
    pageOffset: () -> Float,
    wipeCurve: () -> Float,
    edgeBlur: Boolean,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val account by com.auvalys.music.feature.live.AuvalysLiveClient.account.collectAsState()
    val activeRoom by com.auvalys.music.feature.live.AuvalysLiveClient.activeRoom.collectAsState()
    val roomMessages by com.auvalys.music.feature.live.AuvalysLiveClient.chatMessages.collectAsState()
    val globalMessages by com.auvalys.music.feature.live.AuvalysLiveClient.globalMessages.collectAsState()
    val onlineCount by com.auvalys.music.feature.live.AuvalysLiveClient.onlineCount.collectAsState()
    val publicRooms by com.auvalys.music.feature.live.AuvalysLiveClient.publicRooms.collectAsState()

    val isPlaying by com.music.bitchord.ui.SpotifyModState.floatingIsPlaying.collectAsState()
    val artworkUrl by com.music.bitchord.ui.SpotifyModState.floatingArtworkUrl.collectAsState()

    // Mode selection:
    // 0 = In Listen Together room -> live room chat highlight stack (5 rows)
    // 1 = Not in room & playing music -> live global chat highlight stack (5 rows, same style)
    // 2 = Not in room & paused/idle -> looping 720p 30fps minimal video + rotating elevated English aphorism
    val mode = when {
        activeRoom != null -> 0
        isPlaying -> 1
        else -> 2
    }

    // Auto-subscribe to Global Chat when Mode 1 is visible and user has an account (Google or Guest)
    LaunchedEffect(mode, isActivePage, account?.id) {
        if (mode == 1 && isActivePage && account != null) {
            com.auvalys.music.feature.live.AuvalysLiveClient.connectIfNeeded(context)
            com.auvalys.music.feature.live.AuvalysLiveClient.subscribeGlobalChat(context)
        }
    }

    // Rotate elevated aphorism each time Mode 2 appears
    var quoteIndex by remember { mutableIntStateOf((0 until HERO_IDLE_APHORISMS.size).random()) }
    LaunchedEffect(isActivePage, mode) {
        if (isActivePage && mode == 2) {
            val next = (0 until HERO_IDLE_APHORISMS.size).filter { it != quoteIndex }.random()
            quoteIndex = next
        }
    }

    val coverUrl = when (mode) {
        0 -> activeRoom?.play?.song?.thumb ?: publicRooms.firstOrNull()?.songThumb
        1 -> artworkUrl ?: publicRooms.firstOrNull()?.songThumb
        else -> null
    }
    val previewMsgs = remember(mode, activeRoom?.id, roomMessages, globalMessages) {
        val srcList = when (mode) {
            0 -> if (roomMessages.isNotEmpty()) roomMessages else globalMessages
            1 -> globalMessages
            else -> emptyList()
        }
        srcList.takeLast(5)
    }

    val onCardClick: () -> Unit = {
        if (mode == 0) {
            onOpen()
        } else if (mode == 1) {
            com.auvalys.music.feature.live.AuvalysLiveClient.showGlobalChatModal.value = true
        }
    }

    PageWipe(pageOffset = pageOffset, curve = wipeCurve, blur = edgeBlur) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pageMediaDrift(pageOffset)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF111216), Color(0xFF09090C), Color(0xFF050507)),
                    ),
                )

                .then(if (mode == 0 || mode == 1) Modifier.clickable(onClick = onCardClick) else Modifier),
        ) {
            when (mode) {
                0, 1 -> {
                    // MODE 0 (Live Room Chat) & MODE 1 (Live Global Chat): identical 5-row monochrome highlight stack
                    if (!coverUrl.isNullOrBlank()) {
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        val lowResCover = remember(coverUrl, ctx) {
                            coil3.request.ImageRequest.Builder(ctx)
                                .data(coverUrl)
                                .size(160)
                                .build()
                        }
                        AsyncImage(
                            model = lowResCover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(22.dp)
                                .graphicsLayer { alpha = 0.24f },
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0C0C0E).copy(alpha = 0.55f), Color(0xFF060607).copy(alpha = 0.94f)),
                                    ),
                                ),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 66.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (previewMsgs.isNotEmpty()) {
                            previewMsgs.forEachIndexed { idx, msg ->
                                val offsetFromBottom = (previewMsgs.lastIndex - idx).coerceIn(0, 4)
                                androidx.compose.runtime.key(msg.id) {
                                    HeroHighlightChatRow(
                                        msg = msg,
                                        offsetFromBottom = offsetFromBottom,
                                        animate = isActivePage,
                                    )
                                }
                            }
                        } else if (mode == 1) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = if (account != null) "Waiting for live public chat messages…" else "Tap to join Global Chat as Guest or Google",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.78f),
                                )
                            }
                        }
                    }
                }

                else -> {
                    // MODE 2: Paused / Idle (not in room) -> Looping 720p 30fps video (center-cropped, strict off-screen stop) + elevated aphorism
                    HeroIdleLoopVideo(
                        active = isActivePage,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f),
                                    ),
                                ),
                            ),
                    )
                    Text(
                        text = HERO_IDLE_APHORISMS[quoteIndex % HERO_IDLE_APHORISMS.size],
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.4).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.92f)
                            .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
                    )
                }
            }
        }

        // Bottom title & CTA for Live Room Chat (Mode 0) and Live Global Chat (Mode 1)
        if (mode == 0 || mode == 1) {
            Box(modifier = Modifier.matchParentSize().pageTextDrift(pageOffset)) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(0.84f)
                        .padding(start = 20.dp, bottom = 22.dp),
                ) {
                    Text(
                        text = if (mode == 0) "Listen Together" else "Live Global Chat",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.62f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (mode == 0) {
                            activeRoom?.name ?: "Sync Music & Chat Live"
                        } else {
                            "Public Chat"
                        },
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
                        letterSpacing = (-0.5).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (mode == 0) {
                            "${activeRoom?.members?.size ?: 0} listeners in room"
                        } else if (onlineCount > 0) {
                            "$onlineCount people online"
                        } else {
                            "Chat live with listeners worldwide"
                        },
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.58f),
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onCardClick)
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = if (mode == 0) "Open Room →" else "Open Chat →",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroIdleLoopVideo(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var lifecycleResumed by remember { mutableStateOf(true) }
    val playerHolder = remember { arrayOfNulls<android.media.MediaPlayer>(1) }
    val shouldPlay = active && lifecycleResumed

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> lifecycleResumed = true
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> lifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                playerHolder[0]?.stop()
                playerHolder[0]?.release()
            }
            playerHolder[0] = null
        }
    }

    LaunchedEffect(shouldPlay) {
        val mp = playerHolder[0] ?: return@LaunchedEffect
        runCatching {
            if (shouldPlay) {
                if (!mp.isPlaying) mp.start()
            } else {
                if (mp.isPlaying) mp.pause()
            }
        }
    }

    androidx.compose.ui.viewinterop.AndroidView(
        modifier = modifier,
        factory = { ctx ->
            android.view.TextureView(ctx).apply {
                isOpaque = false
                fun applyCenterCrop(viewW: Int, viewH: Int, videoW: Int, videoH: Int) {
                    if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
                    val viewRatio = viewW.toFloat() / viewH.toFloat()
                    val videoRatio = videoW.toFloat() / videoH.toFloat()
                    var scaleX = 1f
                    var scaleY = 1f
                    if (videoRatio > viewRatio) {
                        scaleX = videoRatio / viewRatio
                    } else {
                        scaleY = viewRatio / videoRatio
                    }
                    val matrix = android.graphics.Matrix()
                    matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
                    setTransform(matrix)
                }

                surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                    private var surface: android.view.Surface? = null
                    private var vidW = 720
                    private var vidH = 1600

                    override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                        val surf = android.view.Surface(st)
                        surface = surf
                        runCatching {
                            val afd = context.resources.openRawResourceFd(com.music.bitchord.R.raw.hero_idle_loop)
                            val mp = android.media.MediaPlayer()
                            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                            mp.setSurface(surf)
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                if (vw > 0 && vh > 0) {
                                    vidW = vw
                                    vidH = vh
                                    applyCenterCrop(width, height, vw, vh)
                                }
                            }
                            mp.setOnPreparedListener { ready ->
                                applyCenterCrop(width, height, ready.videoWidth.takeIf { it > 0 } ?: vidW, ready.videoHeight.takeIf { it > 0 } ?: vidH)
                                if (shouldPlay) ready.start()
                            }
                            mp.prepareAsync()
                            playerHolder[0] = mp
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                        applyCenterCrop(w, h, vidW, vidH)
                    }

                    override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                        runCatching {
                            playerHolder[0]?.stop()
                            playerHolder[0]?.release()
                        }
                        playerHolder[0] = null
                        runCatching { surface?.release() }
                        surface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) = Unit
                }
            }
        },
        update = { _ ->
            val mp = playerHolder[0]
            if (mp != null) {
                runCatching {
                    if (shouldPlay && !mp.isPlaying) mp.start()
                    else if (!shouldPlay && mp.isPlaying) mp.pause()
                }
            }
        },
    )
}

@Composable
private fun HeroHighlightChatRow(
    msg: com.auvalys.music.feature.live.AuvalysChatMessage,
    offsetFromBottom: Int,
    animate: Boolean,
) {
    val isNewest = offsetFromBottom == 0
    val targetScale = when (offsetFromBottom) {
        0 -> 1.05f
        1 -> 0.96f
        2 -> 0.91f
        3 -> 0.87f
        else -> 0.84f
    }
    val targetAlpha = when (offsetFromBottom) {
        0 -> 1.00f
        1 -> 0.78f
        2 -> 0.56f
        3 -> 0.36f
        else -> 0.22f
    }
    val targetBlur = when (offsetFromBottom) {
        0 -> 0f
        1 -> 1.1f
        2 -> 2.3f
        3 -> 3.6f
        else -> 5.0f
    }

    val enterAnim = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(msg.id) {
        if (enterAnim.value < 1f) {
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            )
        }
    }

    val smoothScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "heroChatScale",
    )
    val smoothAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "heroChatAlpha",
    )
    val smoothBlur by animateFloatAsState(
        targetValue = targetBlur,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "heroChatBlur",
    )

    val ep = enterAnim.value.coerceIn(0f, 1f)
    val displayText = msg.text.ifBlank { msg.invite?.let { "Invited to ${it.name}" }.orEmpty() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val sc = smoothScale * (0.94f + 0.06f * ep)
                scaleX = sc
                scaleY = sc
                alpha = smoothAlpha * ep
                translationY = (1f - ep) * 18f
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            }
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = if (isNewest) 0.13f else 0.07f))
            .padding(horizontal = 10.dp, vertical = if (isNewest) 8.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (isNewest) 24.dp else 21.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isNewest) 0.22f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!msg.senderAvatar.isNullOrBlank()) {
                AsyncImage(
                    model = msg.senderAvatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            } else {
                Text(
                    text = msg.senderName.take(1).uppercase(),
                    fontSize = if (isNewest) 10.5.sp else 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
        Text(
            text = "${msg.senderName}: $displayText",
            fontSize = if (isNewest) 12.5.sp else 11.5.sp,
            fontWeight = if (isNewest) FontWeight.SemiBold else FontWeight.Normal,
            color = Color.White.copy(alpha = if (isNewest) 0.96f else 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
