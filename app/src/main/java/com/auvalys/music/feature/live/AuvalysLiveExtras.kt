package com.auvalys.music.feature.live

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ExtraSheetBg = Color(0xFF0A0A0C)
private val ExtraSurface = Color(0xFF151518)
private val ExtraSurfaceHigh = Color(0xFF1F1F24)
private val ExtraMuted = Color(0xFF8E8E96)

/**
 * Circular user avatar rendering real profile photo from Auvalys server when present,
 * falling back cleanly to a crisp monochrome initial circle.
 */
@Composable
internal fun MonoAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (highlighted) Color.White else ExtraSurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                fontSize = (size.value * 0.40f).sp,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) Color.Black else Color.White,
            )
        }
    }
}

/**
 * Pullable Full-Screen / Compact Sheet Overlay (used for Global Chat & Active Room):
 * - Dragging up on the top pill handle expands to FULL SCREEN mode.
 * - Dragging the top pill handle DOWN minimizes back to compact mode (or dismisses if already compact).
 * - Back gesture minimizes from full-screen or dismisses cleanly.
 */
@Composable
internal fun MonoPullableSheetOverlay(
    initialFullScreen: Boolean = false,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(isFullScreen: Boolean, toggleFullScreen: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var isFullScreen by remember { mutableStateOf(initialFullScreen) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val enterAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enterAnim.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 360f))
    }

    fun dismissSmooth() {
        scope.launch {
            enterAnim.animateTo(0f, tween(190, easing = FastOutSlowInEasing))
            onDismiss()
        }
    }

    BackHandler {
        if (isFullScreen && !initialFullScreen) {
            isFullScreen = false
        } else {
            dismissSmooth()
        }
    }

    val heightFraction by animateFloatAsState(
        targetValue = if (isFullScreen) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "pullSheetH",
    )
    val topCorner by animateDpAsState(
        targetValue = if (isFullScreen) 0.dp else 28.dp,
        animationSpec = tween(220),
        label = "pullSheetCorner",
    )

    val p = enterAnim.value.coerceIn(0f, 1f)

    Dialog(
        onDismissRequest = { dismissSmooth() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f * p))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (!isFullScreen) dismissSmooth()
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(heightFraction)
                    .graphicsLayer {
                        translationY = (1f - p) * 260f + dragAccum.coerceAtLeast(0f) * 0.45f
                    }
                    .clip(RoundedCornerShape(topStart = topCorner, topEnd = topCorner))
                    .background(ExtraSheetBg)
                    .then(if (isFullScreen) Modifier.statusBarsPadding() else Modifier)
                    .navigationBarsPadding()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
            ) {
                // Dedicated Top Drag Pill Handle:
                // Drag UP -> full-screen mode; Drag DOWN -> minimize (or dismiss if already compact)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(isFullScreen) {
                            detectVerticalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccum += dragAmount
                                },
                                onDragEnd = {
                                    when {
                                        dragAccum < -65f -> isFullScreen = true
                                        dragAccum > 180f -> dismissSmooth()
                                        dragAccum > 65f -> {
                                            if (isFullScreen) isFullScreen = false
                                            else dismissSmooth()
                                        }
                                    }
                                    dragAccum = 0f
                                },
                                onDragCancel = { dragAccum = 0f },
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            isFullScreen = !isFullScreen
                        }
                        .padding(top = 12.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.30f)),
                    )
                }

                content(isFullScreen) { isFullScreen = !isFullScreen }
            }
        }
    }
}

/**
 * Generates a crisp monochrome QR Code bitmap via ZXing for Auvalys room links.
 */
private fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? = runCatching {
    val hints = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
        val rowOffset = y * sizePx
        for (x in 0 until sizePx) {
            pixels[rowOffset + x] = if (matrix.get(x, y)) 0xFF0A0A0C.toInt() else 0xFFFFFFFF.toInt()
        }
    }
    bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    bmp
}.getOrNull()

private fun formatRoomCode(code: String): String {
    val clean = code.trim().uppercase()
    return if (clean.length == 6) "${clean.substring(0, 3)} ${clean.substring(3)}" else clean
}

/**
 * Auvalys-style Share / Invite Popup:
 * Large spaced room code, crisp QR code for `https://srv.auvalys.id/r/<code>`,
 * Share link, Copy code, Copy link, and Share to Public Chat.
 */
@Composable
internal fun MonoRoomShareDialog(
    room: AuvalysLiveRoom,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val link = "https://srv.auvalys.id/r/${room.code}"
    var qrBmp by remember(link) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(link) {
        qrBmp = withContext(Dispatchers.Default) { generateQrBitmap(link, 512) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(ExtraSurface)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Invite to room", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(ExtraSurfaceHigh)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = formatRoomCode(room.code),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = Color.White,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = room.name,
                fontSize = 12.5.sp,
                color = ExtraMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(16.dp))

            // QR Code Card
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = qrBmp
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Room QR Code",
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Color.Black, strokeWidth = 2.dp)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Primary: Share Link
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .clickable {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Listen together in \"${room.name}\": $link (Code: ${room.code})")
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share room").apply {
                                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                        }
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Text("Share link", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }

            Spacer(Modifier.height(9.dp))

            // Copy Code & Copy Link row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ExtraSurfaceHigh)
                        .clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Room Code", room.code))
                            Toast.makeText(context, "Code ${room.code} copied", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy code", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ExtraSurfaceHigh)
                        .clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Room Link", link))
                            Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Link, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy link", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Spacer(Modifier.height(9.dp))

            // Share to Public Chat (Auvalys room invite card!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ExtraSurfaceHigh)
                    .clickable {
                        if (AuvalysLiveClient.sendGlobalRoomInvite()) {
                            Toast.makeText(context, "Room invite posted to Public Chat", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Radio, null, tint = Color.White, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text("Share to Public Chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

/**
 * Monochrome In-Room Add Song / Suggest Song Dialog (searches YouTube Music live).
 */
@Composable
internal fun MonoAddSongDialog(
    canControl: Boolean,
    suggestEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayNow: (AuvalysLiveSong) -> Unit,
    onQueue: (AuvalysLiveSong) -> Unit,
    onSuggest: (AuvalysLiveSong) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Song>>(emptyList()) }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(350L)
        results = withContext(Dispatchers.IO) {
            YtMusicRepository.search(q, SearchFilter.SONGS)
                .getOrDefault(emptyList())
                .filterIsInstance<SearchResult.Track>()
                .map { it.song }
                .take(15)
        }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ExtraSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Text(
                text = if (canControl) "Add song to room" else "Suggest a song",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search songs, artists…", fontSize = 13.sp, color = ExtraMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ExtraMuted, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = ExtraSurfaceHigh,
                        unfocusedContainerColor = ExtraSurfaceHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = if (query.trim().length < 2) "Type a song title or artist to search" else "No songs found",
                        fontSize = 12.5.sp,
                        color = ExtraMuted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                    ) {
                        items(results, key = { it.videoId }) { song ->
                            val liveSong = AuvalysLiveSong(
                                id = song.videoId,
                                title = song.title,
                                artists = listOf(song.artist),
                                thumb = song.thumbnailUrl,
                                durSec = null,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExtraSurfaceHigh)
                                    .clickable {
                                        if (canControl) onPlayNow(liveSong)
                                        else if (suggestEnabled) onSuggest(liveSong)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ExtraSheetBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!song.thumbnailUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = song.thumbnailUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, null, tint = ExtraMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artist, fontSize = 11.5.sp, color = ExtraMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (canControl) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .clickable { onPlayNow(liveSong) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(17.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(ExtraSheetBg)
                                            .clickable { onQueue(liveSong) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Add, "Queue", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                } else if (suggestEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .clickable { onSuggest(liveSong) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text("Suggest", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color.White)
            }
        },
    )
}
