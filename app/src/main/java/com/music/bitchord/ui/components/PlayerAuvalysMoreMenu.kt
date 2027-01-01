package com.music.bitchord.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.auvalys.music.feature.live.AuvalysLiveClient
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.floating.SpotifyFloatingLyricsManager
import com.music.bitchord.playback.SleepTimer
import com.music.bitchord.ui.SpotifyModState
import kotlin.math.abs

private val IosMuted = Color(0xFFA8A8B2)
private val IosDivider = Color.White.copy(alpha = 0.09f)
private val IosPillBg = Color.White.copy(alpha = 0.08f)
private val IosEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Compact iOS 26 Liquid Glass 3-Page Context Pop-up for the Media Player three-dots (...) button.
 * Organized into 3 swipeable / tappable pages (Track · Audio · Studio) so actions never stack or clutter.
 */
@Composable
fun PlayerAuvalysMoreMenu(
    song: Song,
    likeStatus: LikeStatus,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: (() -> Unit)?,
    onStartRadio: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownload: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPoster: (() -> Unit)?,
    onOpenEqualizer: (() -> Unit)?,
    onLyricsOffset: (() -> Unit)?,
    onShowDetails: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var pageIndex by remember(song.videoId) { mutableIntStateOf(0) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val speed by AppSettings.playbackSpeed.collectAsStateWithLifecycle()
    val sleepTimerDeadline by SleepTimer.deadline.collectAsStateWithLifecycle()
    val chordsOn by SpotifyModState.chordsEnabled.collectAsStateWithLifecycle()
    val floatingLyricsOn by SpotifyModState.floatingLyricsEnabled.collectAsStateWithLifecycle()
    val liked = likeStatus == LikeStatus.LIKE

    val isId = com.music.bitchord.ui.AppLocale.isIndonesian()
    val tabs = remember(isId) {
        if (isId) listOf("Lagu", "Audio", "Studio") else listOf("Track", "Audio", "Studio")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (abs(dragAccum) > 48f) {
                            val next = if (dragAccum < 0f) (pageIndex + 1).coerceAtMost(2) else (pageIndex - 1).coerceAtLeast(0)
                            if (next != pageIndex) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pageIndex = next
                            }
                        }
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, delta -> dragAccum += delta },
                )
            },
    ) {
        // Compact iOS Track Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(IosPillBg),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    fontSize = 11.5.sp,
                    color = IosMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLike()
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (liked) Color.White else Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // iOS 3-Page Segmented Pill Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.5.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = pageIndex == idx
                val bg by animateColorAsState(
                    targetValue = if (active) Color.White else Color.Transparent,
                    animationSpec = tween(220, easing = IosEase),
                    label = "iosMenuTabBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (active) Color(0xFF101012) else Color.White.copy(alpha = 0.76f),
                    animationSpec = tween(220, easing = IosEase),
                    label = "iosMenuTabFg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable {
                            if (pageIndex != idx) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pageIndex = idx
                            }
                        }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = IosDivider, thickness = 0.6.dp)

        // Smooth iOS horizontal slide between the 3 compact pages
        AnimatedContent(
            targetState = pageIndex,
            transitionSpec = {
                val forward = targetState > initialState
                val transform = (slideInHorizontally(tween(240, easing = IosEase)) { if (forward) it / 3 else -it / 3 } +
                    fadeIn(tween(200, easing = IosEase))) togetherWith
                    (slideOutHorizontally(tween(190, easing = IosEase)) { if (forward) -it / 4 else it / 4 } +
                        fadeOut(tween(140)))
                transform using androidx.compose.animation.SizeTransform(
                    clip = true,
                    sizeAnimationSpec = { _, _ -> tween(220, easing = IosEase) },
                )
            },
            modifier = Modifier.fillMaxWidth(),
            label = "iosMoreMenu3Pages",
        ) { activePage ->
            when (activePage) {
                // PAGE 1: Track & Queue
                0 -> Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        IosQuickPillAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", onAddToPlaylist)
                        IosQuickPillAction(Icons.Rounded.Download, if (isId) "Simpan" else "Save", onDownload)
                        IosQuickPillAction(Icons.Rounded.Sensors, "Radio", onStartRadio)
                        IosQuickPillAction(Icons.Rounded.Share, if (isId) "Bagikan" else "Share") { onShare?.invoke() ?: onDismiss() }
                    }
                    HorizontalDivider(color = IosDivider, thickness = 0.6.dp)
                    IosCompactRow(Icons.AutoMirrored.Rounded.PlaylistPlay, if (isId) "Putar Berikutnya" else "Play Next", onClick = onPlayNext)
                    IosCompactRow(Icons.AutoMirrored.Rounded.QueueMusic, if (isId) "Tambah ke Antrean" else "Add to Queue", onClick = onAddToQueue)
                    val artistId = song.artistId
                    if (!artistId.isNullOrBlank()) {
                        IosCompactRow(Icons.Rounded.Person, if (isId) "Lihat Artis" else "Go to Artist") { onOpenArtist(artistId) }
                    }
                    val albumId = song.albumId
                    if (!albumId.isNullOrBlank()) {
                        IosCompactRow(Icons.Rounded.Album, if (isId) "Lihat Album" else "Go to Album") { onOpenAlbum(albumId) }
                    }
                }

                // PAGE 2: Audio & Timer
                1 -> Column(modifier = Modifier.fillMaxWidth()) {
                    IosCompactRow(
                        icon = Icons.Rounded.Equalizer,
                        label = "Audio Lab & EQ",
                        trailing = if (isId) "Pemutaran" else "Playback",
                        onClick = {
                            onDismiss()
                            SpotifyModState.openPlaybackSettingsTrigger.value = System.currentTimeMillis()
                        },
                    )
                    HorizontalDivider(color = IosDivider, thickness = 0.6.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isId) "Kecepatan Putar" else "Playback Speed",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            listOf(0.8f to "0.8×", 1.0f to "1.0×", 1.25f to "1.25×", 1.5f to "1.5×").forEach { (v, txt) ->
                                val sel = abs(speed - v) < 0.05f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (sel) Color.White else IosPillBg)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            AppSettings.setPlaybackSpeed(v)
                                        }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = txt,
                                        fontSize = 11.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sel) Color(0xFF101012) else Color.White,
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = IosDivider, thickness = 0.6.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Bedtime, null, tint = IosMuted, modifier = Modifier.size(13.dp))
                                Text(if (isId) "Pengatur Waktu Tidur" else "Sleep Timer", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = IosMuted)
                            }
                            if (sleepTimerDeadline != null) {
                                Text(
                                    text = if (isId) "Mati" else "Off",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF8A80),
                                    modifier = Modifier.clickable { SleepTimer.cancel() },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            listOf(15, 30, 45, 60).forEach { mins ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(IosPillBg)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            SleepTimer.start(mins)
                                            Toast.makeText(
                                                context,
                                                if (isId) "Timer tidur disetel ${mins} mnt" else "Sleep timer set for ${mins}m",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                            onDismiss()
                                        }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(if (isId) "${mins}mnt" else "${mins}m", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = IosDivider, thickness = 0.6.dp)
                    IosCompactRow(Icons.Rounded.Info, if (isId) "Info Lagu" else "Song Info", onClick = onShowDetails)
                }

                // PAGE 3: Studio & Extras
                else -> Column(modifier = Modifier.fillMaxWidth()) {
                    IosCompactRow(
                        icon = Icons.Rounded.MusicNote,
                        label = if (isId) "Akord Langsung" else "Live Chords",
                        trailing = if (chordsOn) (if (isId) "Nyala" else "On") else (if (isId) "Mati" else "Off"),
                        highlightTrailing = chordsOn,
                        onClick = {
                            SpotifyModState.chordsEnabled.value = !chordsOn
                            SpotifyModPrefs.saveAll()
                        },
                    )
                    val activeStyle by SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle()
                    IosCompactRow(
                        icon = Icons.Rounded.AutoAwesome,
                        label = if (isId) "Gaya Pemutar" else "Player Style",
                        trailing = activeStyle.label,
                        highlightTrailing = activeStyle != com.music.bitchord.ui.PlayerStyle.ORIGINAL,
                        onClick = {
                            onDismiss()
                            SpotifyModState.playerStyleSelectorOpen.value = true
                        },
                    )
                    IosCompactRow(
                        icon = Icons.Rounded.Subtitles,
                        label = if (isId) "Lirik Mengambang" else "Floating Lyrics",
                        trailing = if (floatingLyricsOn) (if (isId) "Nyala" else "On") else (if (isId) "Mati" else "Off"),
                        highlightTrailing = floatingLyricsOn,
                        onClick = {
                            val next = !floatingLyricsOn
                            if (next && !SpotifyFloatingLyricsManager.canDrawOverlays(context)) {
                                SpotifyFloatingLyricsManager.requestOverlayPermission(context)
                            } else {
                                SpotifyModState.floatingLyricsEnabled.value = next
                                SpotifyModPrefs.saveAll()
                                SpotifyFloatingLyricsManager.syncState(context)
                            }
                            onDismiss()
                        },
                    )
                    run {
                        val karaokeOn by com.music.bitchord.data.settings.AppSettings.karaokeEnabled.collectAsStateWithLifecycle()
                        val karaokeStatus by com.music.bitchord.data.settings.AppSettings.karaokeStatus.collectAsStateWithLifecycle()
                        val karaokeMix by com.music.bitchord.data.settings.AppSettings.karaokeMix.collectAsStateWithLifecycle()
                        val karaokeUnsupported by com.music.bitchord.playback.karaoke.KaraokeDevice.unsupported.collectAsStateWithLifecycle()
                        val karaokeVocalsOnly by com.music.bitchord.playback.karaoke.KaraokeDevice.vocalsOnly.collectAsStateWithLifecycle()
                        val karaokeModelState by com.music.bitchord.playback.smart.AutomixModels.state.collectAsStateWithLifecycle()
                        val trailingText = when {
                            karaokeUnsupported -> if (isId) "Tdk dukung" else "N/A"
                            karaokeModelState is com.music.bitchord.playback.smart.AutomixModels.State.Downloading && karaokeOn ->
                                "${((karaokeModelState as com.music.bitchord.playback.smart.AutomixModels.State.Downloading).fraction * 100).toInt()}%"
                            karaokeOn && karaokeStatus == com.music.bitchord.ui.player.KaraokeStatus.Singing ->
                                if (isId) "Nyala" else "On"
                            karaokeOn && karaokeStatus == com.music.bitchord.ui.player.KaraokeStatus.Failed ->
                                if (isId) "Gagal" else "Failed"
                            karaokeOn && karaokeStatus == com.music.bitchord.ui.player.KaraokeStatus.NotOnThisOutput ->
                                if (isId) "Output" else "Output"
                            karaokeOn -> if (isId) "Siap.." else "Prep.."
                            else -> if (isId) "Mati" else "Off"
                        }
                        IosCompactRow(
                            icon = Icons.Rounded.GraphicEq,
                            label = "Karaoke",
                            trailing = trailingText,
                            highlightTrailing = karaokeOn && !karaokeUnsupported,
                            onClick = {
                                if (karaokeUnsupported) {
                                    Toast.makeText(
                                        context,
                                        if (isId) "Perangkat ini tidak mendukung Karaoke" else "This device doesn't support Karaoke",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    val next = !karaokeOn
                                    if (next && !com.music.bitchord.data.settings.AppSettings.karaokeFeature.value) {
                                        com.music.bitchord.data.settings.AppSettings.setKaraokeFeature(true)
                                    }
                                    com.music.bitchord.data.settings.AppSettings.karaokeEnabled.value = next
                                    if (next) {
                                        com.music.bitchord.playback.karaoke.KaraokeDevice.install(context)
                                        com.music.bitchord.playback.smart.AutomixModels.install(context)
                                        com.music.bitchord.playback.smart.AutomixModels.downloadKaraoke()
                                    }
                                }
                            },
                        )
                        if (karaokeOn && !karaokeUnsupported) {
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
                                            fontSize = 11.5.sp,
                                            modifier = Modifier.width(64.dp),
                                        )
                                        androidx.compose.material3.Slider(
                                            value = level,
                                            onValueChange = { com.music.bitchord.data.settings.AppSettings.setKaraokeLevel(stem, it) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${(level * 100).toInt()}%",
                                            color = Color.White.copy(alpha = 0.68f),
                                            fontSize = 10.5.sp,
                                            modifier = Modifier.width(32.dp),
                                        )
                                    }
                                }
                                val canTryStems by com.music.bitchord.playback.karaoke.KaraokeDevice.canTryStems.collectAsStateWithLifecycle()
                                val preferFast by com.music.bitchord.playback.karaoke.KaraokeDevice.preferFastVocals.collectAsStateWithLifecycle()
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
                                            fontSize = 11.sp,
                                        )
                                        Text(
                                            text = if (preferFast) {
                                                if (isId) "Vokal (~0.3d)" else "Vocals (~0.3s)"
                                            } else {
                                                "4-Stem"
                                            },
                                            color = if (preferFast) Color(0xFF8BE07A) else Color.White.copy(alpha = 0.68f),
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (onOpenPoster != null) {
                        IosCompactRow(Icons.Rounded.Image, if (isId) "Poster Lagu" else "Song Poster", onClick = onOpenPoster)
                    }
                    IosCompactRow(Icons.Rounded.Groups, if (isId) "Ruang Live" else "Live Room") {
                        onDismiss()
                        SpotifyModState.openListenTogetherHubTrigger.value = System.nanoTime()
                    }
                    if (onLyricsOffset != null) {
                        IosCompactRow(Icons.Rounded.Timer, if (isId) "Waktu Lirik" else "Lyrics Timing", onClick = onLyricsOffset)
                    }
                    IosCompactRow(Icons.Rounded.Link, if (isId) "Salin Tautan" else "Copy Link") {
                        val url = "https://music.youtube.com/watch?v=${song.videoId}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Track Link", url))
                        Toast.makeText(context, if (isId) "Tautan disalin" else "Link copied", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                }
            }
        }

        // Subtle iOS page dots indicator at bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { idx ->
                val active = idx == pageIndex
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (active) 14.dp else 5.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.28f)),
                )
            }
        }
    }
}

@Composable
private fun IosQuickPillAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(IosPillBg)
                .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}

@Composable
private fun IosCompactRow(
    icon: ImageVector,
    label: String,
    trailing: String? = null,
    highlightTrailing: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (highlightTrailing) Color(0xFF7BE89A) else IosMuted,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(17.dp),
        )
    }
}
