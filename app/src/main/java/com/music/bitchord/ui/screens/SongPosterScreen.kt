package com.music.bitchord.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import kotlin.math.roundToInt

/**
 * Auralys-style 9:16 Song Poster studio with custom photo background, Dark/Blur/Card light
 * sliders, 3D-tilted glass music card with corner sparkles, Spotify watermark, Save & Share.
 */
@Composable
fun SongPosterScreen(
    song: Song,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Photo, 1=Cards, 2=Card style, 3=Effects
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var darkAmount by remember { mutableFloatStateOf(0.22f) }
    var blurAmount by remember { mutableFloatStateOf(0.0f) }
    var cardLight by remember { mutableFloatStateOf(0.35f) }
    var cardTilt by remember { mutableFloatStateOf(-6f) }
    var cardStyle by remember { mutableIntStateOf(0) } // 0=Dark Glass, 1=Frosted Light, 2=OLED Solid
    var showSparkles by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) photoUri = uri
    }

    val tabs = listOf("Photo", "Cards", "Card style", "Effects")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top toolbar matching Auralys Song poster
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Song poster",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W700),
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    photoUri = null
                    darkAmount = 0.22f
                    blurAmount = 0f
                    cardLight = 0.35f
                    cardTilt = -6f
                    cardStyle = 0
                    showSparkles = true
                },
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White.copy(alpha = 0.8f))
            }
            IconButton(
                enabled = !saving,
                onClick = {
                    scope.launch {
                        saving = true
                        val bmp = renderSongPosterBitmap(context, song, photoUri, darkAmount, cardLight, cardTilt, cardStyle, showSparkles)
                        sharePosterBitmap(context, bmp)
                        saving = false
                    }
                },
            ) {
                Icon(Icons.Rounded.IosShare, contentDescription = "Share", tint = Color.White)
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .clickable(enabled = !saving) {
                        scope.launch {
                            saving = true
                            val bmp = renderSongPosterBitmap(context, song, photoUri, darkAmount, cardLight, cardTilt, cardStyle, showSparkles)
                            val ok = savePosterToGallery(context, bmp, song.title)
                            Toast.makeText(
                                context,
                                if (ok) "Poster saved to Pictures/Spotify" else "Couldn't save poster",
                                Toast.LENGTH_SHORT,
                            ).show()
                            saving = false
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (saving) "Saving…" else "Save",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W700),
                    color = Color.Black,
                )
            }
        }

        // Live 9:16 Poster Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 24.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF3E291F), Color(0xFF281B15), Color(0xFF140E0C)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (blurAmount > 0.01f) Modifier.blur((blurAmount * 24f).dp) else Modifier),
                    )
                }
                // Dark overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = darkAmount.coerceIn(0f, 0.85f))),
                )

                // Floating 3D-tilted music card
                val cardBg = when (cardStyle) {
                    1 -> Color.White.copy(alpha = (0.16f + cardLight * 0.28f).coerceIn(0.16f, 0.45f))
                    2 -> Color(0xFF101216).copy(alpha = 0.92f)
                    else -> Color(0xFF16181D).copy(alpha = (0.72f - cardLight * 0.18f).coerceIn(0.45f, 0.85f))
                }
                val cardTextColor = Color.White
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.70f)
                        .graphicsLayer {
                            rotationZ = cardTilt
                            cameraDistance = 14f * density
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardBg)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.25f + cardLight * 0.45f),
                                        Color.White.copy(alpha = 0.06f),
                                        Color.White.copy(alpha = 0.20f + cardLight * 0.35f),
                                    ),
                                ),
                                shape = RoundedCornerShape(22.dp),
                            )
                            .padding(14.dp),
                    ) {
                        AsyncImage(
                            model = song.artworkAt(600),
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W800),
                                    color = cardTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cardTextColor.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = cardTextColor.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        // Scrubber bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.38f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Corner sparkle lens flares matching Auralys poster
                    if (showSparkles) {
                        ComposeCanvas(modifier = Modifier.matchParentSize()) {
                            val flareAlpha = (0.45f + cardLight * 0.55f).coerceIn(0.35f, 1f)
                            val points = listOf(
                                Offset(size.width * 0.94f, size.height * 0.04f),
                                Offset(size.width * 0.06f, size.height * 0.92f),
                            )
                            points.forEach { pt ->
                                val r = 18.dp.toPx()
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color.White.copy(alpha = flareAlpha), Color.Transparent),
                                        center = pt,
                                        radius = r,
                                    ),
                                    radius = r,
                                    center = pt,
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = flareAlpha),
                                    start = Offset(pt.x - r, pt.y),
                                    end = Offset(pt.x + r, pt.y),
                                    strokeWidth = 2.2f,
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = flareAlpha),
                                    start = Offset(pt.x, pt.y - r),
                                    end = Offset(pt.x, pt.y + r),
                                    strokeWidth = 2.2f,
                                )
                            }
                        }
                    }
                }

                // Bottom Spotify badge
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1DB954)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = com.music.bitchord.ui.SpotifyModState.brandStyle.value.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700),
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // Category pills (Photo, Cards, Card style, Effects)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (active) Color.White else Color(0xFF181A1F))
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W700),
                        color = if (active) Color.Black else Color.White,
                    )
                }
            }
        }

        // Controls panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Image, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Choose photo", color = Color.Black, fontWeight = FontWeight.W700, fontSize = 14.sp)
                    }
                    PosterSlider("Dark", darkAmount) { darkAmount = it }
                    PosterSlider("Blur", blurAmount) { blurAmount = it }
                    PosterSlider("Card light", cardLight) { cardLight = it }
                }
                1 -> {
                    PosterSlider(
                        label = "Card tilt (${cardTilt.roundToInt()}°)",
                        value = (cardTilt + 15f) / 30f,
                        onValueChange = { cardTilt = it * 30f - 15f },
                    )
                }
                2 -> {
                    val styles = listOf("Dark Glass", "Frosted Light", "OLED Solid")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        styles.forEachIndexed { idx, name ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (cardStyle == idx) Color.White else Color(0xFF181A1F))
                                    .clickable { cardStyle = idx }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(name, color = if (cardStyle == idx) Color.Black else Color.White, fontWeight = FontWeight.W600)
                            }
                        }
                    }
                    PosterSlider("Card light", cardLight) { cardLight = it }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF14161A))
                            .clickable { showSparkles = !showSparkles }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Corner sparkles", color = Color.White, fontWeight = FontWeight.W600)
                        }
                        Text(
                            text = if (showSparkles) "ON" else "OFF",
                            color = if (showSparkles) Color(0xFF1DB954) else Color.Gray,
                            fontWeight = FontWeight.W700,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.W600)
            Text("${(value * 100).roundToInt()}%", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0xFF26282E),
            ),
        )
    }
}

private suspend fun renderSongPosterBitmap(
    context: Context,
    song: Song,
    photoUri: Uri?,
    darkAmount: Float,
    cardLight: Float,
    cardTilt: Float,
    cardStyle: Int,
    showSparkles: Boolean,
): Bitmap = withContext(Dispatchers.IO) {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    // 1. Background gradient or chosen photo
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    bgPaint.shader = LinearGradient(
        0f, 0f, 0f, h.toFloat(),
        intArrayOf(0xFF3E291F.toInt(), 0xFF281B15.toInt(), 0xFF140E0C.toInt()),
        null, Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    if (photoUri != null) {
        runCatching {
            context.contentResolver.openInputStream(photoUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.let { photo ->
                    val scale = maxOf(w.toFloat() / photo.width, h.toFloat() / photo.height)
                    val dw = photo.width * scale
                    val dh = photo.height * scale
                    canvas.drawBitmap(photo, null, RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
                    photo.recycle()
                }
            }
        }
    }

    // Dark scrim
    val scrim = Paint().apply { color = android.graphics.Color.argb((darkAmount.coerceIn(0f, 0.85f) * 255).toInt(), 0, 0, 0) }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrim)

    // Load album art
    val artBmp: Bitmap? = runCatching {
        val url = song.artworkAt(600) ?: return@runCatching null
        URL(url).openStream().use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    // 2. Tilted floating card
    canvas.save()
    canvas.rotate(cardTilt, w / 2f, h / 2f)
    val cardW = 740f
    val cardH = 960f
    val left = (w - cardW) / 2f
    val top = (h - cardH) / 2f - 40f
    val cardRect = RectF(left, top, left + cardW, top + cardH)

    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = when (cardStyle) {
            1 -> android.graphics.Color.argb(((0.16f + cardLight * 0.28f) * 255).toInt(), 255, 255, 255)
            2 -> 0xEB101216.toInt()
            else -> android.graphics.Color.argb(((0.72f - cardLight * 0.18f) * 255).toInt(), 22, 24, 29)
        }
    }
    canvas.drawRoundRect(cardRect, 56f, 56f, cardFill)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = android.graphics.Color.argb(((0.25f + cardLight * 0.45f) * 255).toInt(), 255, 255, 255)
    }
    canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

    // Album art inside card
    val artPad = 42f
    val artSize = cardW - artPad * 2
    val artRect = RectF(left + artPad, top + artPad, left + artPad + artSize, top + artPad + artSize)
    if (artBmp != null) {
        val clipPath = Path().apply { addRoundRect(artRect, 36f, 36f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(artBmp, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        artBmp.recycle()
    }

    // Title & artist
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 44f
        isFakeBoldText = true
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB8FFFFFF.toInt()
        textSize = 32f
    }
    val titleText = if (song.title.length > 26) song.title.take(25) + "…" else song.title
    val artistText = if (song.artist.length > 32) song.artist.take(31) + "…" else song.artist
    canvas.drawText(titleText, left + artPad, artRect.bottom + 66f, titlePaint)
    canvas.drawText(artistText, left + artPad, artRect.bottom + 114f, artistPaint)

    // Scrubber
    val barY = artRect.bottom + 156f
    val trackBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFFFFF }
    val trackFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    canvas.drawRoundRect(RectF(left + artPad, barY, left + cardW - artPad, barY + 10f), 5f, 5f, trackBg)
    canvas.drawRoundRect(RectF(left + artPad, barY, left + artPad + artSize * 0.38f, barY + 10f), 5f, 5f, trackFg)

    // Corner sparkles
    if (showSparkles) {
        val spPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            strokeWidth = 6f
        }
        val pts = listOf(left + cardW - 22f to top + 22f, left + 22f to top + cardH - 22f)
        pts.forEach { (sx, sy) ->
            canvas.drawLine(sx - 44f, sy, sx + 44f, sy, spPaint)
            canvas.drawLine(sx, sy - 44f, sx, sy + 44f, spPaint)
        }
    }
    canvas.restore()

    // Bottom Spotify badge
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1DB954.toInt() }
    val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xD9FFFFFF.toInt()
        textSize = 34f
        isFakeBoldText = true
    }
    canvas.drawCircle(w / 2f - 62f, h - 82f, 14f, dotPaint)
    val bName = com.music.bitchord.ui.SpotifyModState.brandStyle.value.displayName; canvas.drawText(bName, w / 2f - wmPaint.measureText(bName) / 2f, h - 70f, wmPaint)

    bmp
}

private suspend fun savePosterToGallery(context: Context, bmp: Bitmap, title: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val safe = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(30).ifBlank { "track" }
            val filename = "Spotify_Poster_${safe}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Spotify")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

private suspend fun sharePosterBitmap(context: Context, bmp: Bitmap) = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.cacheDir, "posters").apply { mkdirs() }
        val file = File(dir, "spotify_poster.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(Intent.createChooser(intent, "Share Song Poster"))
        }
    }
}
