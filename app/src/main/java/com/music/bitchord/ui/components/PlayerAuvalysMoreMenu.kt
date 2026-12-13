package com.music.bitchord.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.auvalys.music.feature.live.AuvalysLiveClient
import com.auvalys.music.feature.sound.AuvalysSoundStyleStore
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.SleepTimer
import com.music.bitchord.ui.SpotifyModState
import java.util.Locale

private val MenuMuted = Color(0xFFA0A0A8)
private val MenuDivider = Color.White.copy(alpha = 0.08f)
private val CircleBtnBg = Color.White.copy(alpha = 0.10f)

private enum class PlayerMenuPage { MAIN, MORE, TIMER }

/**
 * Auvalys-inspired Media Player three-dots (...) menu matching the dark monochrome
 * reference layout (Main page + More actions page + inline Sleep Timer).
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
    var page by remember(song.videoId) { mutableStateOf(PlayerMenuPage.MAIN) }
    val soundStyle by AuvalysSoundStyleStore.style.collectAsStateWithLifecycle()
    val canvasAutoHide by com.music.bitchord.data.settings.AppSettings.spotifyCanvasAutoHide.collectAsStateWithLifecycle()
    val speed by AppSettings.playbackSpeed.collectAsStateWithLifecycle()
    val sleepTimerDeadline by SleepTimer.deadline.collectAsStateWithLifecycle()
    val chordsOn by SpotifyModState.chordsEnabled.collectAsStateWithLifecycle()
    val liked = likeStatus == LikeStatus.LIKE

    val effectiveSpeed = AuvalysSoundStyleStore.effectiveSpeed(speed)
    val speedLabel = String.format(Locale.US, "%.1f×", effectiveSpeed)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header: Artwork + Title + Artist + Heart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(song.artist)
                        if (!song.durationText.isNullOrBlank()) {
                            append(" • ")
                            append(song.durationText)
                        }
                    },
                    fontSize = 13.sp,
                    color = MenuMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (liked) Color.White else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(23.dp),
                )
            }
        }

        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(200, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        fadeOut(tween(140)) + scaleOut(targetScale = 0.98f, animationSpec = tween(140)),
                    )
            },
            label = "playerMoreMenuPage",
        ) { target ->
            when (target) {
                PlayerMenuPage.MAIN -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 4 Circular Quick Actions: Playlist, Share, Radio, Timer (perfect 1:1 circles)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            MenuCircleAction(
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                label = "Playlist",
                                modifier = Modifier.weight(1f),
                                onClick = onAddToPlaylist,
                            )
                            MenuCircleAction(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                modifier = Modifier.weight(1f),
                                onClick = { onShare?.invoke() ?: onDismiss() },
                            )
                            MenuCircleAction(
                                icon = Icons.Rounded.Sensors,
                                label = "Radio",
                                modifier = Modifier.weight(1f),
                                onClick = onStartRadio,
                            )
                            MenuCircleAction(
                                icon = Icons.Rounded.Timer,
                                label = if (sleepTimerDeadline != null) "Timer •" else "Timer",
                                active = sleepTimerDeadline != null,
                                modifier = Modifier.weight(1f),
                                onClick = { page = PlayerMenuPage.TIMER },
                            )
                        }

                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

                        // Section: Song
                        MenuSectionTitle("Song")
                        MenuActionRow(
                            title = "Copy link",
                            icon = Icons.Rounded.Link,
                            onClick = {
                                val url = "https://music.youtube.com/watch?v=${song.videoId}"
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Song link", url))
                                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            },
                        )
                        MenuActionRow(
                            title = "Make poster",
                            icon = Icons.Rounded.Image,
                            onClick = {
                                onOpenPoster?.invoke()
                            },
                        )
                        MenuActionRow(
                            title = "Listen together",
                            icon = Icons.Rounded.Groups,
                            onClick = {
                                onDismiss()
                                AuvalysLiveClient.showSheet.value = true
                            },
                        )

                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

                        // Section: Sound
                        MenuSectionTitle("Sound")
                        val mainAudioFxCount = com.music.bitchord.playback.mochy.AudioFxService.activeEffectCount()
                        MenuActionRow(
                            title = "Audio Lab",
                            subtitle = "Mochy DSP · EQ, 8D, Reverb, Spatial & Transition",
                            valueText = if (mainAudioFxCount > 0) "$mainAudioFxCount On" else "Open",
                            icon = Icons.Rounded.GraphicEq,
                            onClick = {
                                SpotifyModState.audioLabStartPage.value = 0
                                SpotifyModState.showAudioLabModal.value = true
                                onDismiss()
                            },
                        )
                        MenuActionRow(
                            title = "Equalizer",
                            subtitle = "10-Band Parametric Biquad EQ",
                            icon = Icons.Rounded.Tune,
                            onClick = {
                                SpotifyModState.audioLabStartPage.value = 2
                                SpotifyModState.showAudioLabModal.value = true
                                onDismiss()
                            },
                        )
                        MenuActionRow(
                            title = "Sound style",
                            valueText = soundStyle.label,
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                onDismiss()
                                AuvalysSoundStyleStore.showStyleSheet.value = true
                            },
                        )
                        MenuActionRow(
                            title = "Tempo and pitch",
                            valueText = speedLabel,
                            icon = Icons.Rounded.Speed,
                            onClick = {
                                onDismiss()
                                AuvalysSoundStyleStore.showTempoPitchSheet.value = true
                            },
                        )
                        MenuActionRow(
                            title = "Ambient mode",
                            valueText = if (canvasAutoHide) "On" else "Off",
                            icon = Icons.Rounded.Bedtime,
                            onClick = {
                                val next = !canvasAutoHide
                                com.music.bitchord.data.settings.AppSettings.setSpotifyCanvasAutoHide(next)
                                com.music.bitchord.ui.SpotifyModState.canvasAmbientTrigger.tryEmit(next)
                                onDismiss()
                            },
                        )

                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

                        // More actions -> transitions to Page 2
                        MenuActionRow(
                            title = "More actions",
                            icon = Icons.Rounded.MoreHoriz,
                            onClick = { page = PlayerMenuPage.MORE },
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }

                PlayerMenuPage.MORE -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 3 Circular Quick Actions: Lyrics Sync, Add to playlist, Share
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            MenuCircleAction(
                                icon = Icons.Rounded.GraphicEq,
                                label = "Lyrics Sync",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLyricsOffset?.invoke() ?: onDismiss()
                                },
                            )
                            MenuCircleAction(
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                label = "Add to playlist",
                                modifier = Modifier.weight(1f),
                                onClick = onAddToPlaylist,
                            )
                            MenuCircleAction(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                modifier = Modifier.weight(1f),
                                onClick = { onShare?.invoke() ?: onDismiss() },
                            )
                        }

                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

                        MenuActionRow(
                            title = "Chords",
                            subtitle = "Detect live chords on lyrics",
                            valueText = if (chordsOn) "On" else "Off",
                            icon = Icons.Rounded.MusicNote,
                            onClick = {
                                SpotifyModState.chordsEnabled.value = !chordsOn
                                onDismiss()
                            },
                        )

                        MenuActionRow(
                            title = "Start radio",
                            subtitle = "Songs like this one",
                            icon = Icons.Rounded.Sensors,
                            onClick = onStartRadio,
                        )
                        MenuActionRow(
                            title = "Play next",
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            onClick = onPlayNext,
                        )
                        MenuActionRow(
                            title = "Add to queue",
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            onClick = onAddToQueue,
                        )

                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

                        song.albumId?.let { albumId ->
                            MenuActionRow(
                                title = "Go to album",
                                subtitle = song.albumName,
                                icon = Icons.Rounded.Album,
                                onClick = { onOpenAlbum(albumId) },
                            )
                        }
                        song.artistId?.let { artistId ->
                            MenuActionRow(
                                title = "Go to artist",
                                subtitle = song.artist,
                                icon = Icons.Rounded.Person,
                                onClick = { onOpenArtist(artistId) },
                            )
                        }
                        MenuActionRow(
                            title = "Download",
                            subtitle = "Play without internet",
                            icon = Icons.Rounded.Download,
                            onClick = onDownload,
                        )

                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)

                        MenuActionRow(
                            title = "Details",
                            icon = Icons.Rounded.Info,
                            onClick = onShowDetails,
                        )
                        MenuActionRow(
                            title = "Back",
                            icon = Icons.Rounded.MoreHoriz,
                            onClick = { page = PlayerMenuPage.MAIN },
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }

                PlayerMenuPage.TIMER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        MenuSectionTitle("Sleep timer")
                        val options = listOf(
                            "15 minutes" to 15,
                            "30 minutes" to 30,
                            "45 minutes" to 45,
                            "60 minutes" to 60,
                        )
                        options.forEach { (label, mins) ->
                            MenuActionRow(
                                title = label,
                                icon = Icons.Rounded.Timer,
                                onClick = {
                                    SleepTimer.start(mins)
                                    Toast.makeText(context, "Sleep timer set for $label", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                            )
                        }
                        if (sleepTimerDeadline != null) {
                            MenuActionRow(
                                title = "Turn off timer",
                                icon = Icons.Rounded.Timer,
                                onClick = {
                                    SleepTimer.cancel()
                                    onDismiss()
                                },
                            )
                        }
                        HorizontalDivider(color = MenuDivider, thickness = 0.8.dp)
                        MenuActionRow(
                            title = "Back",
                            icon = Icons.Rounded.MoreHoriz,
                            onClick = { page = PlayerMenuPage.MAIN },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuCircleAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(if (active) Color.White else CircleBtnBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.Black else Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MenuSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = MenuMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun MenuActionRow(
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MenuMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!valueText.isNullOrBlank()) {
            Text(
                text = valueText,
                fontSize = 13.5.sp,
                color = MenuMuted,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.size(21.dp),
        )
    }
}
