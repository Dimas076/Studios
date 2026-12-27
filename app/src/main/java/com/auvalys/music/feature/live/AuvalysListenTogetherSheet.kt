package com.auvalys.music.feature.live

import com.music.bitchord.ui.tr
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlayerState
import com.music.bitchord.playback.playSongs
import com.music.bitchord.playback.toMediaItem
import com.music.bitchord.playback.toSong
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

// Pure Monochrome No-Outline Palette
private val MonoSheetBg = Color(0xFF0A0A0C)
private val MonoSurface = Color(0xFF151518)
private val MonoSurfaceHigh = Color(0xFF1F1F24)
private val MonoSurfaceHover = Color(0xFF28282E)
private val MonoMuted = Color(0xFF8E8E96)
private val MonoSubtle = Color(0xFF686870)

/**
 * Smooth, anti-stutter bidirectional playback sync between Studios' [MediaController]
 * and Auvalys's `srv.auvalys.id` Listen Together rooms, with free user timeline & one-tap Resync.
 */
@Composable
fun AuvalysLivePlaybackSyncEffect(
    controller: MediaController?,
    player: PlayerState,
) {
    val context = LocalContext.current
    val activeRoom by AuvalysLiveClient.activeRoom.collectAsStateWithLifecycle()
    val showSheet by AuvalysLiveClient.showSheet.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AuvalysLiveClient.init(context)
        AuvalysLiveClient.refreshPublicRooms()
    }

    // Auto-sync Google profile photo to srv.auvalys.id when logged in with Google
    val syncAccount by AuvalysLiveClient.account.collectAsStateWithLifecycle()
    LaunchedEffect(syncAccount?.id, syncAccount?.avatar, syncAccount?.isGuest) {
        val acc = syncAccount
        val googlePhoto = AuvalysLiveClient.syncedGoogleAvatar
        if (acc != null && !acc.isGuest && acc.avatar.isNullOrBlank() && !googlePhoto.isNullOrBlank()) {
            AuvalysLiveClient.syncGoogleAvatarToServer(context, googlePhoto)
        }
    }

    // Incoming remote play events -> smooth, anti-stutter playback + queue sync
    LaunchedEffect(controller) {
        if (controller == null) return@LaunchedEffect
        var lastAutoSeekAtMs = 0L
        var lastTrackLoadAtMs = 0L

        AuvalysLiveClient.incomingPlay.collect { play ->
            val roomNow = AuvalysLiveClient.activeRoom.value ?: return@collect
            if (AuvalysLiveClient.isHost() && !roomNow.controlAll) return@collect
            AuvalysLiveClient.lastSyncedPlay.value = play
            AuvalysLiveClient.roomQueue.value = play.queue
            val remoteSong = play.song ?: run {
                AuvalysLiveClient.markRemoteSyncApplied()
                if (controller.playWhenReady) controller.pause()
                return@collect
            }
            val nowMono = SystemClock.elapsedRealtime()
            val targetPos = AuvalysLiveClient.computeSyncedPositionMs(play)
            // Always read live currentMediaItem from controller to prevent stale-state reloads!
            val currentId = controller.currentMediaItem?.mediaId
            val mappedQueue = play.queue.take(20).map { qSong ->
                Song(
                    videoId = qSong.id,
                    title = qSong.title.ifBlank { "Shared Track" },
                    artist = qSong.artists.joinToString(", ").ifBlank { "Artist" },
                    thumbnailUrl = qSong.thumb,
                )
            }
            AuvalysLiveClient.markRemoteSyncApplied()

            if (currentId != remoteSong.id) {
                AuvalysLiveClient.isFreeTimeline.value = false
                lastTrackLoadAtMs = nowMono
                lastAutoSeekAtMs = nowMono
                val mapped = Song(
                    videoId = remoteSong.id,
                    title = remoteSong.title.ifBlank { "Shared Track" },
                    artist = remoteSong.artists.joinToString(", ").ifBlank { "Artist" },
                    thumbnailUrl = remoteSong.thumb,
                )
                runCatching {
                    controller.playSongs(listOf(mapped) + mappedQueue, 0)
                    if (targetPos > 2_000L) controller.seekTo(targetPos)
                    if (!play.playing) controller.pause()
                }
            } else {
                // Keep Media Player upcoming queue synced with room queue even on the same track
                runCatching {
                    val curIdx = controller.currentMediaItemIndex.coerceAtLeast(0)
                    val existingUpcomingIds = ((curIdx + 1) until controller.mediaItemCount)
                        .map { controller.getMediaItemAt(it).mediaId }
                    val remoteUpcomingIds = mappedQueue.map { it.videoId }
                    if (existingUpcomingIds != remoteUpcomingIds) {
                        if (controller.mediaItemCount > curIdx + 1) {
                            controller.removeMediaItems(curIdx + 1, controller.mediaItemCount)
                        }
                        if (mappedQueue.isNotEmpty()) {
                            controller.addMediaItems(mappedQueue.map { it.toMediaItem() })
                        }
                    }
                }
                // If user manually scrubbed timeline, never yank them back until they tap Resync!
                if (!AuvalysLiveClient.isFreeTimeline.value) {
                    val isBuffering = controller.playbackState == Player.STATE_BUFFERING
                    val trackSettled = (nowMono - lastTrackLoadAtMs) > 4_000L
                    val seekCooldownOk = (nowMono - lastAutoSeekAtMs) > 10_000L
                    val curPos = controller.currentPosition.coerceAtLeast(0L)
                    if (!isBuffering && trackSettled && seekCooldownOk && abs(curPos - targetPos) > 4_500L) {
                        lastAutoSeekAtMs = nowMono
                        controller.seekTo(targetPos)
                    }
                    if (play.playing && !controller.playWhenReady) {
                        controller.play()
                    } else if (!play.playing && controller.playWhenReady) {
                        controller.pause()
                    }
                }
            }
        }
    }

    // Handle user manual timeline scrub (if host/controller, broadcast immediately to listeners)
    LaunchedEffect(controller) {
        if (controller == null) return@LaunchedEffect
        AuvalysLiveClient.userSeekRequests.collect { posMs ->
            val target = posMs.coerceAtLeast(0L)
            runCatching { controller.seekTo(target) }
            if (AuvalysLiveClient.canControlPlayback()) {
                val curItem = controller.currentMediaItem
                val s = curItem?.toSong() ?: player.song
                val curIdx = controller.currentMediaItemIndex
                val q = if (curIdx >= 0 && curIdx + 1 < controller.mediaItemCount) {
                    ((curIdx + 1) until controller.mediaItemCount).asSequence()
                        .map { controller.getMediaItemAt(it).toSong() }
                        .take(20)
                        .map { AuvalysLiveSong(it.videoId, it.title, listOf(it.artist), it.thumbnailUrl, null) }
                        .toList()
                } else emptyList()
                val durMs = controller.duration.takeIf { it > 0L } ?: player.durationMs
                AuvalysLiveClient.broadcastPlayState(
                    songId = s?.videoId,
                    title = s?.title.orEmpty(),
                    artist = s?.artist.orEmpty(),
                    thumb = s?.thumbnailUrl,
                    durSec = (durMs / 1000L).toInt().takeIf { it > 0 },
                    posMs = target,
                    playing = controller.playWhenReady,
                    queue = q,
                    force = true,
                )
            }
        }
    }

    // Handle explicit Host "Push Sync" action from Room Settings
    LaunchedEffect(controller) {
        if (controller == null) return@LaunchedEffect
        AuvalysLiveClient.hostForceBroadcastRequests.collect {
            if (!AuvalysLiveClient.canControlPlayback()) return@collect
            val curItem = controller.currentMediaItem
            val s = curItem?.toSong() ?: player.song
            val curIdx = controller.currentMediaItemIndex
            val q = if (curIdx >= 0 && curIdx + 1 < controller.mediaItemCount) {
                ((curIdx + 1) until controller.mediaItemCount).asSequence()
                    .map { controller.getMediaItemAt(it).toSong() }
                    .take(20)
                    .map { AuvalysLiveSong(it.videoId, it.title, listOf(it.artist), it.thumbnailUrl, null) }
                    .toList()
            } else emptyList()
            val durMs = controller.duration.takeIf { it > 0L } ?: player.durationMs
            AuvalysLiveClient.broadcastPlayState(
                songId = s?.videoId,
                title = s?.title.orEmpty(),
                artist = s?.artist.orEmpty(),
                thumb = s?.thumbnailUrl,
                durSec = (durMs / 1000L).toInt().takeIf { it > 0 },
                posMs = controller.currentPosition.coerceAtLeast(0L),
                playing = controller.playWhenReady,
                queue = q,
                force = true,
            )
        }
    }

    // Handle one-tap Resync back to room live timeline
    LaunchedEffect(controller) {
        if (controller == null) return@LaunchedEffect
        AuvalysLiveClient.resyncRequests.collect {
            if (AuvalysLiveClient.activeRoom.value == null) return@collect
            val play = AuvalysLiveClient.lastSyncedPlay.value ?: AuvalysLiveClient.activeRoom.value?.play ?: return@collect
            val targetPos = AuvalysLiveClient.computeSyncedPositionMs(play)
            AuvalysLiveClient.markRemoteSyncApplied()
            runCatching {
                controller.seekTo(targetPos)
                if (play.playing && !controller.playWhenReady) controller.play()
                else if (!play.playing && controller.playWhenReady) controller.pause()
            }
        }
    }

    // Host broadcasts track/play-state & queue changes (up to 20 upcoming tracks)
    val upcomingQueueIds = remember(player.queue, player.song?.videoId) {
        val curId = player.song?.videoId
        val startIdx = if (curId != null) {
            val found = player.queue.indexOfFirst { it.videoId == curId }
            if (found >= 0) found + 1 else 1
        } else 1
        player.queue.drop(startIdx).take(20).map { it.videoId }.joinToString(",")
    }
    LaunchedEffect(activeRoom?.id, player.song?.videoId, player.isPlaying, upcomingQueueIds) {
        if (activeRoom == null || !AuvalysLiveClient.canControlPlayback()) return@LaunchedEffect
        val curItem = controller?.currentMediaItem
        val s = curItem?.toSong() ?: player.song
        val curIdx = controller?.currentMediaItemIndex ?: -1
        val q = if (controller != null && curIdx >= 0 && curIdx + 1 < controller.mediaItemCount) {
            ((curIdx + 1) until controller.mediaItemCount).asSequence()
                .map { controller.getMediaItemAt(it).toSong() }
                .take(20)
                .map { AuvalysLiveSong(it.videoId, it.title, listOf(it.artist), it.thumbnailUrl, null) }
                .toList()
        } else {
            val curId = s?.videoId
            val startIdx = if (curId != null) {
                val found = player.queue.indexOfLast { it.videoId == curId }
                if (found >= 0) found + 1 else 1
            } else 1
            player.queue.drop(startIdx).take(20).map {
                AuvalysLiveSong(it.videoId, it.title, listOf(it.artist), it.thumbnailUrl, null)
            }
        }
        val durMs = controller?.duration?.takeIf { it > 0L } ?: player.durationMs
        val isPlayingNow = controller?.playWhenReady ?: player.isPlaying
        AuvalysLiveClient.roomQueue.value = q
        AuvalysLiveClient.broadcastPlayState(
            songId = s?.videoId,
            title = s?.title.orEmpty(),
            artist = s?.artist.orEmpty(),
            thumb = s?.thumbnailUrl,
            durSec = (durMs / 1000L).toInt().takeIf { it > 0 },
            posMs = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L,
            playing = isPlayingNow,
            queue = q,
            force = true,
        )
    }

    // Gentle periodic host heartbeat (every 10s to minimize jitter)
    LaunchedEffect(activeRoom?.id, controller) {
        if (activeRoom == null || controller == null) return@LaunchedEffect
        while (isActive) {
            delay(10_000L)
            if (AuvalysLiveClient.canControlPlayback()) {
                val curItem = controller.currentMediaItem
                val s = curItem?.toSong() ?: player.song
                val curIdx = controller.currentMediaItemIndex
                val q = if (curIdx >= 0 && curIdx + 1 < controller.mediaItemCount) {
                    ((curIdx + 1) until controller.mediaItemCount).asSequence()
                        .map { controller.getMediaItemAt(it).toSong() }
                        .take(20)
                        .map { AuvalysLiveSong(it.videoId, it.title, listOf(it.artist), it.thumbnailUrl, null) }
                        .toList()
                } else emptyList()
                val durMs = controller.duration.takeIf { it > 0L } ?: player.durationMs
                AuvalysLiveClient.broadcastPlayState(
                    songId = s?.videoId,
                    title = s?.title.orEmpty(),
                    artist = s?.artist.orEmpty(),
                    thumb = s?.thumbnailUrl,
                    durSec = (durMs / 1000L).toInt().takeIf { it > 0 },
                    posMs = controller.currentPosition.coerceAtLeast(0L),
                    playing = controller.playWhenReady,
                    queue = q,
                )
            }
        }
    }

    // Handle Room Queue Viewer actions (play or remove queued item)
    LaunchedEffect(controller) {
        if (controller == null) return@LaunchedEffect
        AuvalysLiveClient.localQueueActionRequests.collect { (action, qIdx) ->
            runCatching {
                val targetIndex = controller.currentMediaItemIndex.coerceAtLeast(0) + 1 + qIdx
                when (action) {
                    "play" -> {
                        if (targetIndex in 0 until controller.mediaItemCount) {
                            controller.seekToDefaultPosition(targetIndex)
                            controller.play()
                        } else {
                            val fallback = AuvalysLiveClient.roomQueue.value.getOrNull(qIdx)
                            if (fallback != null) {
                                val mapped = Song(
                                    videoId = fallback.id,
                                    title = fallback.title.ifBlank { "Shared Track" },
                                    artist = fallback.artists.joinToString(", ").ifBlank { "Artist" },
                                    thumbnailUrl = fallback.thumb,
                                )
                                controller.playSongs(listOf(mapped), 0)
                            }
                        }
                    }
                    "remove" -> {
                        if (targetIndex in 0 until controller.mediaItemCount) {
                            controller.removeMediaItem(targetIndex)
                        }
                    }
                }
            }
        }
    }

    // Show Listening • N Liquid Glass pill ONCE on Home per active room (never when opening Media Player)
    LaunchedEffect(activeRoom?.id) {
        val room = activeRoom ?: return@LaunchedEffect
        if (AuvalysLiveClient.listeningPillShownRoomId.value != room.id &&
            !com.music.bitchord.ui.components.VolumeHud.suppressed
        ) {
            AuvalysLiveClient.listeningPillShownRoomId.value = room.id
            val ev = com.music.bitchord.ui.ListeningPillEvent(
                memberCount = room.members.size.coerceAtLeast(1),
                roomName = room.name,
            )
            SpotifyModState.pendingListeningPill.value = ev
            SpotifyModState.listeningPillEvents.tryEmit(ev)
        }
    }

    // Handle local Add Song / Queue requests from Active Room
    LaunchedEffect(controller) {
        if (controller == null) return@LaunchedEffect
        AuvalysLiveClient.localAddSongRequests.collect { (liveSong, playNow) ->
            val mapped = Song(
                videoId = liveSong.id,
                title = liveSong.title.ifBlank { "Shared Track" },
                artist = liveSong.artists.joinToString(", ").ifBlank { "Artist" },
                thumbnailUrl = liveSong.thumb,
            )
            runCatching {
                if (playNow) {
                    controller.playSongs(listOf(mapped), 0)
                } else {
                    controller.addMediaItem(mapped.toMediaItem())
                }
            }
        }
    }

    val showGlobalModal by AuvalysLiveClient.showGlobalChatModal.collectAsStateWithLifecycle()
    if (showGlobalModal) {
        MonoGlobalChatOverlaySheet(
            onDismiss = { AuvalysLiveClient.showGlobalChatModal.value = false },
        )
    }

    if (showSheet) {
        AuvalysListenTogetherSheet(
            onDismiss = { AuvalysLiveClient.showSheet.value = false },
        )
    }
}

/**
 * Monochrome Auvalys-style Listen Together section pinned at the very top of the Radio page:
 * - Zero green "Live Online" indicator badge
 * - Pure monochrome no-outline surfaces with smooth fade/morph/scale transitions
 * - Rooms | Public chat segmented toggle
 * - Active rooms list with Minimize (3 rooms) / Maximize (5 rooms) + HorizontalPager swipe + dot indicators
 */
@Composable
private fun MochyLiveWaveBars(
    active: Boolean = true,
    color: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "mochyWave")
    val b1 by inf.animateFloat(
        initialValue = 0.28f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by inf.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(tween(430, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by inf.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(610, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(b1, b2, b3).forEach { v ->
            Box(
                modifier = Modifier
                    .width(2.6.dp)
                    .height(14.dp)
                    .graphicsLayer {
                        scaleY = if (active) v else 0.35f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
fun AuvalysRadioListenTogetherSection() {
    val context = LocalContext.current
    val account by AuvalysLiveClient.account.collectAsStateWithLifecycle()
    val activeRoom by AuvalysLiveClient.activeRoom.collectAsStateWithLifecycle()
    val publicRooms by AuvalysLiveClient.publicRooms.collectAsStateWithLifecycle()
    val roomsLoading by AuvalysLiveClient.roomsLoading.collectAsStateWithLifecycle()
    val globalMessages by AuvalysLiveClient.globalMessages.collectAsStateWithLifecycle()
    val onlineCount by AuvalysLiveClient.onlineCount.collectAsStateWithLifecycle()
    val errorBanner by AuvalysLiveClient.errorBanner.collectAsStateWithLifecycle()
    val isV2 = true // Always render elevated STUDIOS monochrome editorial card with live animations

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Rooms, 1 = Public chat
    var isExpanded by remember { mutableStateOf(false) } // false = minimized (3 rooms), true = maximized (5 rooms)
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showGuestDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var pendingConfirmRoom by remember { mutableStateOf<AuvalysPublicRoom?>(null) }

    LaunchedEffect(Unit) {
        AuvalysLiveClient.init(context)
        AuvalysLiveClient.refreshPublicRooms()
        if (AuvalysLiveClient.account.value != null) {
            AuvalysLiveClient.connectIfNeeded(context)
        }
    }

    LaunchedEffect(selectedTab, account?.id) {
        if (selectedTab == 1 && account != null) {
            AuvalysLiveClient.connectIfNeeded(context)
            AuvalysLiveClient.subscribeGlobalChat(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isV2) 14.dp else 20.dp)
            .padding(top = 2.dp, bottom = 22.dp)
            .then(
                if (isV2) {
                    Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF14151B), Color(0xFF0A0B0F)),
                            ),
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f)),
                            ),
                            RoundedCornerShape(28.dp),
                        )
                        .padding(16.dp)
                } else {
                    Modifier
                }
            )
            .animateContentSize(animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Clean Monochrome Header with Profile / Edit Name chip (Mochy V2 animated badge when enabled)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                if (isV2) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        MochyLiveWaveBars(active = true, color = Color.White)
                    }
                }
                Column {
                    Text(
                        text = tr("Listen Together", "Dengar Bareng"),
                        fontSize = if (isV2) 21.sp else 22.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    if (isV2 && onlineCount > 0) {
                        Text(
                            text = tr("$onlineCount live now", "$onlineCount sedang online"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.56f),
                        )
                    }
                }
            }
            account?.let { acc ->
                val myAvatar = AuvalysLiveClient.effectiveMyAvatar(context)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MonoSurface)
                        .clickable { showEditNameDialog = true }
                        .padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    MonoAvatar(name = acc.name, avatarUrl = myAvatar, size = 26.dp, highlighted = false)
                    Text(
                        text = if (acc.isGuest) tr("${acc.name} · Guest", "${acc.name} · Tamu") else acc.name,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 135.dp),
                    )
                    Icon(Icons.Rounded.Edit, "Edit name", tint = MonoMuted, modifier = Modifier.size(14.dp))
                }
            }
        }

        // Segmented Toggle: V1 Monochrome or V2 Mochy Floating Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(if (isV2) CircleShape else RoundedCornerShape(14.dp))
                .background(if (isV2) Color(0xFF0A0B0F) else MonoSurface)
                .then(
                    if (isV2) Modifier.border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape) else Modifier
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("Rooms", "Public chat").forEachIndexed { idx, label ->
                val selected = selectedTab == idx
                val bg by animateColorAsState(
                    targetValue = when {
                        isV2 && selected -> Color.White
                        selected -> MonoSurfaceHover
                        else -> Color.Transparent
                    },
                    animationSpec = tween(220),
                    label = "monoTabBg",
                )
                val fg by animateColorAsState(
                    targetValue = when {
                        isV2 && selected -> Color(0xFF0B0B0E)
                        selected -> Color.White
                        else -> MonoMuted
                    },
                    animationSpec = tween(220),
                    label = "monoTabFg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(if (isV2) CircleShape else RoundedCornerShape(10.dp))
                        .background(bg)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = fg)
                }
            }
        }

        AnimatedVisibility(
            visible = !errorBanner.isNullOrBlank(),
            enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically { -it / 2 },
        ) {
            errorBanner?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoSurfaceHigh)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(err, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.Close,
                        null,
                        tint = MonoMuted,
                        modifier = Modifier.size(16.dp).clickable { AuvalysLiveClient.clearError() },
                    )
                }
            }
        }

        // Smooth Fade + Scale Morph Transition between Rooms & Public chat
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.97f, animationSpec = tween(220, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        fadeOut(tween(150)) + scaleOut(targetScale = 0.98f, animationSpec = tween(150)),
                    )
            },
            label = "radioLiveContent",
        ) { tab ->
            if (tab == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // "Your room" card (matching video 460297.mp4)
                    AnimatedVisibility(
                        visible = activeRoom != null,
                        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.95f),
                        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.95f),
                    ) {
                        activeRoom?.let { room ->
                            MonoSpringButton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MonoSurfaceHigh),
                                onClick = { AuvalysLiveClient.showSheet.value = true },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Radio, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr("Your room", "Ruangmu"), fontSize = 11.5.sp, color = MonoMuted)
                                        Text(
                                            room.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(tr("${room.members.size} listeners", "${room.members.size} pendengar"), fontSize = 12.sp, color = MonoMuted)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.ChevronRight, null, tint = MonoMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Action Pills: Sign in / Guest Mode OR Create / Join (enlarged scale++)
                    if (account == null) {
                        MonoSpringButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White),
                            onClick = { AuvalysLiveClient.startGoogleSignIn(context) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("Sign in with Google", "Masuk dengan Google"), fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                        MonoSpringButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(MonoSurfaceHigh),
                            onClick = { showGuestDialog = true },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Groups, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("Continue as Guest", "Lanjut sebagai tamu"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    } else {
                        MonoSpringButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White),
                            onClick = {
                                if (account?.username.isNullOrBlank()) {
                                    AuvalysLiveClient.showSheet.value = true
                                } else {
                                    showCreateDialog = true
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = Color.Black, modifier = Modifier.size(21.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(tr("Create a room", "Buat ruang"), fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                        MonoSpringButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(MonoSurface),
                            onClick = {
                                if (account?.username.isNullOrBlank()) {
                                    AuvalysLiveClient.showSheet.value = true
                                } else {
                                    showJoinDialog = true
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.5.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.QrCode, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("Join with a code", "Gabung dengan kode"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }

                    // Active Rooms — Paged HorizontalPager (1 room minimized, 7 rooms maximized) + inline toggle
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(tr("Active rooms", "Ruang aktif"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MonoMuted)
                            if (roomsLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = MonoMuted)
                            }
                        }
                        if (publicRooms.size > 1) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MonoSurface)
                                    .clickable { isExpanded = !isExpanded }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (isExpanded) tr("Less", "Ringkas") else tr("More", "Lainnya"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.80f),
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.80f),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }

                    if (publicRooms.isEmpty() && !roomsLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MonoSurface)
                                .padding(vertical = 18.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(tr("No public rooms right now — create one above", "Belum ada ruang publik, buat di atas"), fontSize = 12.5.sp, color = MonoMuted)
                        }
                    } else {
                        val pageSize = if (isExpanded) 7 else 1
                        val roomPages = remember(publicRooms, pageSize) {
                            publicRooms.chunked(pageSize)
                        }
                        val pagerState = rememberPagerState(initialPage = 0) { roomPages.size.coerceAtLeast(1) }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                            pageSpacing = 12.dp,
                            verticalAlignment = Alignment.Top,
                        ) { pageIndex ->
                            val pageRooms = roomPages.getOrNull(pageIndex).orEmpty()
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pageRooms.forEach { room ->
                                    MonoPublicRoomRow(
                                        room = room,
                                        onClick = {
                                            if (account == null) {
                                                showGuestDialog = true
                                            } else if (account?.username.isNullOrBlank()) {
                                                AuvalysLiveClient.showSheet.value = true
                                            } else {
                                                pendingConfirmRoom = room
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        // • Page Dot Indicators ONLY when expanded and multiple pages exist
                        if (isExpanded && roomPages.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                repeat(roomPages.size) { idx ->
                                    val active = pagerState.currentPage == idx
                                    val dotColor by animateColorAsState(
                                        targetValue = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                                        animationSpec = tween(200),
                                        label = "pageDotCol",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.5.dp)
                                            .size(if (active) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Public Chat Tab (matching video 460297.mp4)
                MonoGlobalChatCard(
                    signedIn = account != null && !account?.username.isNullOrBlank(),
                    onlineCount = onlineCount,
                    messages = globalMessages,
                    onSignIn = {
                        if (account == null) showGuestDialog = true
                        else AuvalysLiveClient.showSheet.value = true
                    },
                    onSend = { text, replyId -> AuvalysLiveClient.sendGlobalChat(text, replyId) },
                    onShareRoomInvite = {
                        if (AuvalysLiveClient.sendGlobalRoomInvite()) {
                            Toast.makeText(context, "Room invite shared", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onJoinInvite = { code ->
                        if (account == null) {
                            AuvalysLiveClient.startGoogleSignIn(context)
                        } else if (account?.username.isNullOrBlank()) {
                            AuvalysLiveClient.showSheet.value = true
                        } else {
                            AuvalysLiveClient.connectIfNeeded(context)
                            AuvalysLiveClient.joinRoom(code)
                            AuvalysLiveClient.showSheet.value = true
                        }
                    },
                    onExpandFullScreen = { AuvalysLiveClient.showGlobalChatModal.value = true },
                )
            }
        }
    }

    if (showCreateDialog) {
        MonoCreateRoomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, isPub, ctrlAll ->
                showCreateDialog = false
                AuvalysLiveClient.connectIfNeeded(context)
                AuvalysLiveClient.createRoom(context, name, isPub, ctrlAll)
                AuvalysLiveClient.showSheet.value = true
            },
        )
    }
    if (showJoinDialog) {
        MonoJoinCodeDialog(
            onDismiss = { showJoinDialog = false },
            onJoin = { code ->
                showJoinDialog = false
                AuvalysLiveClient.connectIfNeeded(context)
                AuvalysLiveClient.joinRoom(code)
                AuvalysLiveClient.showSheet.value = true
            },
        )
    }
    pendingConfirmRoom?.let { target ->
        MonoJoinRoomConfirmDialog(
            roomName = target.name,
            subtitle = tr("${target.hostName} • ${target.members} listeners", "${target.hostName} • ${target.members} pendengar"),
            onDismiss = { pendingConfirmRoom = null },
            onConfirmJoin = {
                pendingConfirmRoom = null
                AuvalysLiveClient.connectIfNeeded(context)
                AuvalysLiveClient.joinRoom(target.code)
                AuvalysLiveClient.showSheet.value = true
            },
        )
    }
    if (showGuestDialog) {
        MonoGuestNameDialog(
            onDismiss = { showGuestDialog = false },
            onContinueAsGuest = { chosenName ->
                showGuestDialog = false
                AuvalysLiveClient.signInAsGuest(context, chosenName) { ok ->
                    if (ok) Toast.makeText(context, "Connected as $chosenName", Toast.LENGTH_SHORT).show()
                }
            },
            onSignInGoogle = {
                showGuestDialog = false
                AuvalysLiveClient.startGoogleSignIn(context)
            },
        )
    }
    if (showEditNameDialog && account != null) {
        MonoEditNameDialog(
            currentName = account!!.name,
            isGuest = account!!.isGuest,
            onDismiss = { showEditNameDialog = false },
            onSave = { newName ->
                showEditNameDialog = false
                AuvalysLiveClient.renameDisplayName(context, newName) { ok ->
                    if (ok) Toast.makeText(context, "Name updated to $newName", Toast.LENGTH_SHORT).show()
                }
            },
            onLinkGoogle = if (account!!.isGuest) {
                {
                    showEditNameDialog = false
                    AuvalysLiveClient.startGoogleSignIn(context)
                }
            } else null,
        )
    }
}

@Composable
private fun MonoPublicRoomRow(
    room: AuvalysPublicRoom,
    onClick: () -> Unit,
) {
    val isV2 by SpotifyModState.uiStyleV2.collectAsStateWithLifecycle()
    val cardShape = if (isV2) RoundedCornerShape(22.dp) else RoundedCornerShape(16.dp)
    MonoSpringButton(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(
                if (isV2) {
                    Modifier
                        .background(Brush.horizontalGradient(listOf(Color(0xFF20222C), Color(0xFF15161D))))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), cardShape)
                } else {
                    Modifier.background(MonoSurface)
                }
            ),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(if (isV2) 58.dp else 54.dp)
                    .clip(RoundedCornerShape(if (isV2) 16.dp else 12.dp))
                    .background(MonoSurfaceHigh)
                    .then(if (isV2) Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp)) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (!room.songThumb.isNullOrBlank()) {
                    AsyncImage(
                        model = room.songThumb,
                        contentDescription = room.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(if (isV2) 58.dp else 54.dp),
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, null, tint = MonoMuted, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (isV2) room.hostName else tr("${room.hostName} • ${room.members} listeners", "${room.hostName} • ${room.members} pendengar"),
                    fontSize = 13.sp,
                    color = MonoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isV2) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MochyLiveWaveBars(active = true, color = Color.White)
                    Text(
                        text = "${room.members}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonoGlobalChatCard(
    signedIn: Boolean,
    onlineCount: Int,
    messages: List<AuvalysChatMessage>,
    onSignIn: () -> Unit,
    onSend: (String, String?) -> Unit,
    onShareRoomInvite: () -> Unit,
    onJoinInvite: (String) -> Unit,
    onExpandFullScreen: () -> Unit,
) {
    val isV2 by SpotifyModState.uiStyleV2.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<AuvalysChatMessage?>(null) }
    val chatShape = if (isV2) RoundedCornerShape(24.dp) else RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(chatShape)
            .then(
                if (isV2) {
                    Modifier
                        .background(Brush.verticalGradient(listOf(Color(0xFF1C1E26), Color(0xFF121319))))
                        .border(1.dp, Color.White.copy(alpha = 0.11f), chatShape)
                } else {
                    Modifier.background(MonoSurface)
                }
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (onlineCount > 0) tr("$onlineCount people online", "$onlineCount orang online") else tr("Public chat", "Obrolan publik"),
                fontSize = 12.sp,
                color = MonoMuted,
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MonoSurfaceHigh)
                    .clickable(onClick = onExpandFullScreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.OpenInFull, "Expand Global Chat", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
            }
        }
        SmartChatList(
            messages = messages,
            emptyText = if (signedIn) "Say hi to everyone listening…" else "Sign in to join Public Chat",
            onJoinInvite = onJoinInvite,
            onReplyMessage = if (signedIn) { { replyingTo = it } } else null,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 260.dp),
        )
        if (!signedIn) {
            MonoSpringButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White),
                onClick = onSignIn,
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tr("Sign in to chat", "Masuk untuk mengobrol"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        } else {
            AnimatedVisibility(visible = replyingTo != null) {
                replyingTo?.let { target ->
                    MonoReplyPreviewBar(replyingTo = target, onCancel = { replyingTo = null })
                }
            }
            MonoChatInputBar(
                value = draft,
                onValueChange = { draft = it },
                onPlusClick = onShareRoomInvite,
                onSend = {
                    val t = draft.trim()
                    if (t.isNotEmpty()) {
                        onSend(t, replyingTo?.id)
                        draft = ""
                        replyingTo = null
                    }
                },
            )
        }
    }
}

@Composable
private fun MonoGlobalChatOverlaySheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val account by AuvalysLiveClient.account.collectAsStateWithLifecycle()
    val globalMessages by AuvalysLiveClient.globalMessages.collectAsStateWithLifecycle()
    val onlineCount by AuvalysLiveClient.onlineCount.collectAsStateWithLifecycle()
    val signedIn = account != null && !account?.username.isNullOrBlank()
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<AuvalysChatMessage?>(null) }

    LaunchedEffect(account?.id) {
        if (account != null) {
            AuvalysLiveClient.connectIfNeeded(context)
            AuvalysLiveClient.subscribeGlobalChat(context)
        }
    }

    MonoPullableSheetOverlay(
        initialFullScreen = false,
        onDismiss = onDismiss,
    ) { _, _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 18.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(tr("Public chat", "Obrolan publik"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    if (onlineCount > 0) {
                        Text(tr("$onlineCount people online", "$onlineCount orang online"), fontSize = 12.sp, color = MonoMuted)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MonoSurfaceHigh)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }

            SmartChatList(
                messages = globalMessages,
                emptyText = if (signedIn) "Say hi to everyone listening…" else "Sign in to join Public Chat",
                onReplyMessage = if (signedIn) { { replyingTo = it } } else null,
                onJoinInvite = { code ->
                    onDismiss()
                    if (account == null) {
                        AuvalysLiveClient.startGoogleSignIn(context)
                    } else if (account?.username.isNullOrBlank()) {
                        AuvalysLiveClient.showSheet.value = true
                    } else {
                        AuvalysLiveClient.connectIfNeeded(context)
                        AuvalysLiveClient.joinRoom(code)
                        AuvalysLiveClient.showSheet.value = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            if (!signedIn) {
                MonoSpringButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White),
                    onClick = {
                        onDismiss()
                        AuvalysLiveClient.showSheet.value = true
                    },
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(tr("Sign in to chat", "Masuk untuk mengobrol"), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
            } else {
                AnimatedVisibility(visible = replyingTo != null) {
                    replyingTo?.let { target ->
                        MonoReplyPreviewBar(replyingTo = target, onCancel = { replyingTo = null })
                    }
                }
                MonoChatInputBar(
                    value = draft,
                    onValueChange = { draft = it },
                    onPlusClick = {
                        if (AuvalysLiveClient.sendGlobalRoomInvite()) {
                            Toast.makeText(context, "Room invite shared", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSend = {
                        val t = draft.trim()
                        if (t.isNotEmpty()) {
                            AuvalysLiveClient.sendGlobalChat(t, replyingTo?.id)
                            draft = ""
                            replyingTo = null
                        }
                    },
                )
            }
        }
    }
}

/**
 * Smart Chat List shared by BOTH Public Chat & Room Chat:
 * - Auto-scrolls smoothly to bottom when new messages arrive and user is within 4 lines of bottom.
 * - If user manually scrolled up more than 4 chat lines, preserves scroll position and shows a
 *   monochrome unread indicator + down-arrow button to jump straight to the latest message!
 */
@Composable
private fun SmartChatList(
    messages: List<AuvalysChatMessage>,
    emptyText: String,
    onJoinInvite: ((String) -> Unit)? = null,
    onReplyMessage: ((AuvalysChatMessage) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var prevCount by remember { mutableIntStateOf(messages.size) }
    var unreadBelow by remember { mutableIntStateOf(0) }

    val distanceFromBottom by remember(messages.size) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: (total - 1)
            (total - 1 - lastVisible).coerceAtLeast(0)
        }
    }

    // Clear unread badge once user scrolls back within 7 messages of bottom
    LaunchedEffect(distanceFromBottom) {
        if (distanceFromBottom <= 7) {
            unreadBelow = 0
        }
    }

    // Handle incoming new messages (threshold = 7 messages)
    LaunchedEffect(messages.size) {
        val added = messages.size - prevCount
        if (added > 0 && messages.isNotEmpty()) {
            if (distanceFromBottom <= 7 || prevCount == 0) {
                unreadBelow = 0
                listState.animateScrollToItem(messages.lastIndex)
            } else {
                unreadBelow += added
            }
        }
        prevCount = messages.size
    }

    Box(modifier = modifier) {
        if (messages.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp), contentAlignment = Alignment.Center) {
                Text(emptyText, fontSize = 12.5.sp, color = MonoMuted)
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(messages, key = { it.id }) { msg ->
                    IosMonochromeChatBubble(
                        msg = msg,
                        onJoinInvite = onJoinInvite,
                        onReply = onReplyMessage?.let { cb -> { cb(msg) } },
                    )
                }
            }
        }

        // Floating monochrome "new messages + down arrow" pill when scrolled up > 7 messages
        AnimatedVisibility(
            visible = distanceFromBottom > 7,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 6.dp, end = 4.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        unreadBelow = 0
                        if (messages.isNotEmpty()) {
                            scope.launch { listState.animateScrollToItem(messages.lastIndex) }
                        }
                    }
                    .padding(horizontal = if (unreadBelow > 0) 10.dp else 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (unreadBelow > 0) {
                    Text(
                        text = tr("$unreadBelow new", "$unreadBelow baru"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = "Scroll to bottom",
                    tint = Color.Black,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun MonoChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onPlusClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onPlusClick != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MonoSurfaceHigh)
                    .clickable(onClick = onPlusClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, "Share room invite", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(tr("Write a message", "Tulis pesan"), fontSize = 13.sp, color = MonoMuted) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = MonoSurfaceHigh,
                unfocusedContainerColor = MonoSurfaceHigh,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = Color.White,
            ),
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (value.isNotBlank()) Color.White else MonoSurfaceHigh)
                .clickable(enabled = value.isNotBlank(), onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.ArrowUpward,
                "Send",
                tint = if (value.isNotBlank()) Color.Black else MonoMuted,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuvalysListenTogetherSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val account by AuvalysLiveClient.account.collectAsStateWithLifecycle()
    val authBusy by AuvalysLiveClient.authBusy.collectAsStateWithLifecycle()
    val errorBanner by AuvalysLiveClient.errorBanner.collectAsStateWithLifecycle()
    val activeRoom by AuvalysLiveClient.activeRoom.collectAsStateWithLifecycle()
    val publicRooms by AuvalysLiveClient.publicRooms.collectAsStateWithLifecycle()
    val roomsLoading by AuvalysLiveClient.roomsLoading.collectAsStateWithLifecycle()
    val chatMessages by AuvalysLiveClient.chatMessages.collectAsStateWithLifecycle()
    val pendingCode by AuvalysLiveClient.pendingJoinCode.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AuvalysLiveClient.init(context)
        AuvalysLiveClient.refreshPublicRooms()
        if (AuvalysLiveClient.account.value != null) {
            AuvalysLiveClient.connectIfNeeded(context)
        }
    }

    LaunchedEffect(account?.id, pendingCode) {
        val code = pendingCode
        if (!code.isNullOrBlank() && account != null && !account?.username.isNullOrBlank()) {
            AuvalysLiveClient.pendingJoinCode.value = null
            AuvalysLiveClient.connectIfNeeded(context)
            AuvalysLiveClient.joinRoom(code)
        }
    }

    MonoPullableSheetOverlay(
        initialFullScreen = false,
        onDismiss = onDismiss,
    ) { isFullScreen, _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 18.dp)
                .padding(bottom = 16.dp),
        ) {
            AnimatedVisibility(visible = !errorBanner.isNullOrBlank()) {
                errorBanner?.let { err ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MonoSurfaceHigh)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(err, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Rounded.Close,
                            null,
                            tint = MonoMuted,
                            modifier = Modifier.size(16.dp).clickable { AuvalysLiveClient.clearError() },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    account == null -> MonoSignInSection(
                        busy = authBusy,
                        onSignIn = { AuvalysLiveClient.startGoogleSignIn(context) },
                        onGuestSignIn = { chosenName ->
                            AuvalysLiveClient.signInAsGuest(context, chosenName) { ok ->
                                if (ok) Toast.makeText(context, "Connected as $chosenName", Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                    account!!.username.isNullOrBlank() -> MonoUsernameSetupSection(
                        busy = authBusy,
                        onSave = { AuvalysLiveClient.setUsername(context, it) },
                    )
                    activeRoom != null -> MonoActiveRoomSection(
                        context = context,
                        room = activeRoom!!,
                        myId = account!!.id,
                        messages = chatMessages,
                        isFullScreen = isFullScreen,
                        onBack = onDismiss,
                        onSendChat = { text, replyId -> AuvalysLiveClient.sendChat(text, replyId) },
                        onLeave = { AuvalysLiveClient.leaveRoom() },
                        onCloseRoom = { AuvalysLiveClient.endRoom() },
                    )
                    else -> MonoSheetLobbySection(
                        context = context,
                        account = account!!,
                        rooms = publicRooms,
                        loading = roomsLoading,
                        onRefresh = { AuvalysLiveClient.refreshPublicRooms() },
                        onCreateRoom = { name, isPub, ctrlAll ->
                            AuvalysLiveClient.connectIfNeeded(context)
                            AuvalysLiveClient.createRoom(context, name, isPub, ctrlAll)
                        },
                        onJoinCode = { code ->
                            AuvalysLiveClient.connectIfNeeded(context)
                            AuvalysLiveClient.joinRoom(code)
                        },
                        onSignOut = { AuvalysLiveClient.signOut(context) },
                    )
                }
            }
        }
    }
}

/**
 * Full-page Settings -> Listen Together screen connected to the Auvalys live server
 * (`https://srv.auvalys.id` / `wss://srv.auvalys.id/v1/live`), exposing the same features
 * as the Radio page's Listen Together integration plus full active-room controls.
 */
@Composable
fun AuvalysListenTogetherScreen(
    contentPadding: PaddingValues,
    inviteCode: String? = null,
    onInviteHandled: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val account by AuvalysLiveClient.account.collectAsStateWithLifecycle()
    val authBusy by AuvalysLiveClient.authBusy.collectAsStateWithLifecycle()
    val errorBanner by AuvalysLiveClient.errorBanner.collectAsStateWithLifecycle()
    val activeRoom by AuvalysLiveClient.activeRoom.collectAsStateWithLifecycle()
    val publicRooms by AuvalysLiveClient.publicRooms.collectAsStateWithLifecycle()
    val roomsLoading by AuvalysLiveClient.roomsLoading.collectAsStateWithLifecycle()
    val chatMessages by AuvalysLiveClient.chatMessages.collectAsStateWithLifecycle()
    val globalMessages by AuvalysLiveClient.globalMessages.collectAsStateWithLifecycle()
    val onlineCount by AuvalysLiveClient.onlineCount.collectAsStateWithLifecycle()
    val connectionState by AuvalysLiveClient.connectionState.collectAsStateWithLifecycle()
    val pendingCode by AuvalysLiveClient.pendingJoinCode.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AuvalysLiveClient.init(context)
        AuvalysLiveClient.refreshPublicRooms()
        if (AuvalysLiveClient.account.value != null) {
            AuvalysLiveClient.connectIfNeeded(context)
            AuvalysLiveClient.subscribeGlobalChat(context)
        }
    }

    LaunchedEffect(inviteCode) {
        val code = inviteCode?.trim()?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        AuvalysLiveClient.pendingJoinCode.value = code
        onInviteHandled()
    }

    LaunchedEffect(account?.id, account?.username, pendingCode) {
        val code = pendingCode
        if (!code.isNullOrBlank() && account != null && !account?.username.isNullOrBlank()) {
            AuvalysLiveClient.pendingJoinCode.value = null
            AuvalysLiveClient.connectIfNeeded(context)
            AuvalysLiveClient.joinRoom(code)
        }
    }

    val statusDotColor = when (connectionState) {
        "ONLINE" -> Color(0xFF4ADE80)
        "CONNECTING" -> Color(0xFFFACC15)
        "ERROR" -> Color(0xFFF87171)
        else -> MonoMuted
    }
    val statusLabel = when (connectionState) {
        "ONLINE" -> if (onlineCount > 0) "Online · $onlineCount live" else "Online"
        "CONNECTING" -> "Connecting…"
        "ERROR" -> "Connection error"
        else -> "Standby"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Server status & Global Public Chat header card (Auvalys srv.auvalys.id)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17181E), Color(0xFF101116)),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center,
            ) {
                MochyLiveWaveBars(active = connectionState == "ONLINE", color = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Beryl Live",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusDotColor),
                    )
                    Text(
                        text = "$statusLabel · Beryl Live",
                        fontSize = 11.5.sp,
                        color = MonoMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable {
                        AuvalysLiveClient.refreshPublicRooms()
                        if (account != null) {
                            AuvalysLiveClient.connectIfNeeded(context)
                            AuvalysLiveClient.subscribeGlobalChat(context)
                        }
                        AuvalysLiveClient.showGlobalChatModal.value = true
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (globalMessages.isNotEmpty()) tr("Chat (${globalMessages.size})", "Obrolan (${globalMessages.size})") else tr("Public chat", "Obrolan publik"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }

        AnimatedVisibility(visible = !errorBanner.isNullOrBlank()) {
            errorBanner?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoSurfaceHigh)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(err, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.Close,
                        null,
                        tint = MonoMuted,
                        modifier = Modifier.size(16.dp).clickable { AuvalysLiveClient.clearError() },
                    )
                }
            }
        }

        when {
            account == null -> MonoSignInSection(
                busy = authBusy,
                onSignIn = { AuvalysLiveClient.startGoogleSignIn(context) },
                onGuestSignIn = { chosenName ->
                    AuvalysLiveClient.signInAsGuest(context, chosenName) { ok ->
                        if (ok) Toast.makeText(context, "Connected as $chosenName", Toast.LENGTH_SHORT).show()
                    }
                },
            )
            account!!.username.isNullOrBlank() -> MonoUsernameSetupSection(
                busy = authBusy,
                onSave = { AuvalysLiveClient.setUsername(context, it) },
            )
            activeRoom != null -> MonoActiveRoomSection(
                context = context,
                room = activeRoom!!,
                myId = account!!.id,
                messages = chatMessages,
                isFullScreen = true,
                onBack = onBack,
                onSendChat = { text, replyId -> AuvalysLiveClient.sendChat(text, replyId) },
                onLeave = { AuvalysLiveClient.leaveRoom() },
                onCloseRoom = { AuvalysLiveClient.endRoom() },
            )
            else -> {
                MonoSheetLobbySection(
                    context = context,
                    account = account!!,
                    rooms = publicRooms,
                    loading = roomsLoading,
                    onRefresh = { AuvalysLiveClient.refreshPublicRooms() },
                    onCreateRoom = { name, isPub, ctrlAll ->
                        AuvalysLiveClient.connectIfNeeded(context)
                        AuvalysLiveClient.createRoom(context, name, isPub, ctrlAll)
                    },
                    onJoinCode = { code ->
                        AuvalysLiveClient.connectIfNeeded(context)
                        AuvalysLiveClient.joinRoom(code)
                    },
                    onSignOut = { AuvalysLiveClient.signOut(context) },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}


@Composable
private fun MonoActiveRoomSection(
    context: Context,
    room: AuvalysLiveRoom,
    myId: String,
    messages: List<AuvalysChatMessage>,
    isFullScreen: Boolean = false,
    onBack: () -> Unit,
    onSendChat: (String, String?) -> Unit,
    onLeave: () -> Unit,
    onCloseRoom: () -> Unit,
) {
    val isHost = room.hostId == myId
    val canControl = isHost || room.controlAll
    var chatDraft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<AuvalysChatMessage?>(null) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showAddSongDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showHostSettingsDialog by remember { mutableStateOf(false) }
    var chatMaximized by remember { mutableStateOf(false) }

    val isFreeTimeline by AuvalysLiveClient.isFreeTimeline.collectAsStateWithLifecycle()
    val roomQueue by AuvalysLiveClient.roomQueue.collectAsStateWithLifecycle()
    val roomSuggestions by AuvalysLiveClient.roomSuggestions.collectAsStateWithLifecycle()
    val isV2 by SpotifyModState.uiStyleV2.collectAsStateWithLifecycle()
    val song = room.play?.song
    val durMs = ((song?.durSec ?: 0) * 1000L).coerceAtLeast(1_000L)

    // Live position ticker for the interactive timeline slider
    var livePosMs by remember(song?.id) { mutableLongStateOf(SpotifyModState.livePositionReader?.invoke() ?: 0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(song?.id) {
        while (isActive) {
            if (!dragging) {
                livePosMs = (SpotifyModState.livePositionReader?.invoke() ?: 0L).coerceIn(0L, durMs)
            }
            delay(400L)
        }
    }

    // Header matching video 460297.mp4
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(room.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tr("Code ${room.code} • ${room.members.size} listeners", "Kode ${room.code} • ${room.members.size} pendengar"), fontSize = 13.sp, color = MonoMuted)
        }
        if (isFreeTimeline && !isHost) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { AuvalysLiveClient.requestResync() }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Sync, "Resync", tint = Color.Black, modifier = Modifier.size(14.dp))
                Text(tr("Resync", "Sinkronkan"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
    }

    AnimatedVisibility(visible = !chatMaximized) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Now Playing + Interactive User Timeline Slider (V1 Monochrome / V2 Mochy Frosted Stage)
    val npShape = if (isV2) RoundedCornerShape(26.dp) else RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(npShape)
            .then(
                if (isV2) {
                    Modifier
                        .background(Brush.verticalGradient(listOf(Color(0xFF20222C), Color(0xFF121319))))
                        .border(
                            1.dp,
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f))),
                            npShape,
                        )
                } else {
                    Modifier.background(MonoSurface)
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MonoSurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (!song?.thumb.isNullOrBlank()) {
                    AsyncImage(model = song?.thumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp))
                } else {
                    Icon(Icons.Rounded.MusicNote, null, tint = MonoMuted, modifier = Modifier.size(26.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song?.title ?: "Waiting for track…",
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = song?.artists?.joinToString(", ")?.ifBlank { "Artist" } ?: "Play any song to sync",
                    fontSize = 14.sp,
                    color = MonoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Interactive Timeline Slider
        if (song != null && durMs > 1_000L) {
            val shownPosMs = if (dragging) (dragFraction * durMs).toLong() else livePosMs
            val sliderVal = if (dragging) dragFraction else (livePosMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = sliderVal,
                    onValueChange = {
                        dragging = true
                        dragFraction = it
                    },
                    onValueChangeFinished = {
                        val target = (dragFraction * durMs).toLong()
                        livePosMs = target
                        dragging = false
                        AuvalysLiveClient.userSeekTo(target)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(formatTimeMs(shownPosMs), fontSize = 11.sp, color = MonoMuted)
                    if (isFreeTimeline && !isHost) {
                        Text(
                            "Free timeline · Tap Resync",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.clickable { AuvalysLiveClient.requestResync() },
                        )
                    }
                    Text(formatTimeMs(durMs), fontSize = 11.sp, color = MonoMuted)
                }
            }
        }
    }

    val pickMyAvatar = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            AuvalysLiveClient.updateProfileAvatar(context, uri)
        }
    }
    val myAccount by AuvalysLiveClient.account.collectAsStateWithLifecycle()

    // Clean Member Avatars Row: MAX 5 circular profile avatars + icon-only Show Members button + small count
    val visibleMembers = room.members.take(5)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            visibleMembers.forEach { m ->
                val mIsHost = m.id == room.hostId
                val mIsMe = m.id == myAccount?.id
                val resolvedAvatar = if (mIsMe) AuvalysLiveClient.effectiveMyAvatar(context) ?: m.avatar else m.avatar
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(50.dp).clickable {
                        if (mIsMe) pickMyAvatar.launch("image/*") else showMembersDialog = true
                    },
                ) {
                    MonoAvatar(
                        name = m.name,
                        avatarUrl = resolvedAvatar,
                        size = 50.dp,
                        highlighted = mIsHost,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = m.name,
                        fontSize = 11.5.sp,
                        color = MonoMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // Icon-only Show Members button + small member count number
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MonoSurfaceHigh)
                .clickable { showMembersDialog = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Rounded.Groups, "Show all members", tint = Color.White, modifier = Modifier.size(20.dp))
            Text(
                text = "${room.members.size}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }

    // Circular Monochrome Room Actions: Queue, Add song, Share (QR + Copy code), Resync, End/Leave
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        val totalQueueCount = roomQueue.size + if (isHost) roomSuggestions.size else 0
        MonoRoomCircleAction(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            label = if (totalQueueCount > 0) tr("Queue ($totalQueueCount)", "Antrean ($totalQueueCount)") else tr("Queue", "Antrean"),
            onClick = { showQueueDialog = true },
        )
        if (canControl || room.suggestEnabled) {
            MonoRoomCircleAction(
                icon = Icons.Rounded.Add,
                label = if (canControl) tr("Add song", "Tambah lagu") else tr("Suggest", "Usulkan"),
                onClick = { showAddSongDialog = true },
            )
        }
        MonoRoomCircleAction(
            icon = Icons.Rounded.Share,
            label = tr("Share", "Bagikan"),
            onClick = { showShareDialog = true },
        )
        if (isHost) {
            MonoRoomCircleAction(
                icon = Icons.Rounded.Tune,
                label = tr("Room", "Ruang"),
                onClick = { showHostSettingsDialog = true },
            )
        } else {
            MonoRoomCircleAction(
                icon = Icons.Rounded.Sync,
                label = tr("Resync", "Sinkronkan"),
                onClick = {
                    AuvalysLiveClient.requestResync()
                    Toast.makeText(context, "Synced to room", Toast.LENGTH_SHORT).show()
                },
            )
        }
        MonoRoomCircleAction(
            icon = Icons.AutoMirrored.Rounded.ExitToApp,
            label = if (isHost) "End" else "Leave",
            onClick = { if (isHost) onCloseRoom() else onLeave() },
        )
    }
        }
    }

    // Room Chat — iOS WhatsApp Monochrome Bubbles + Reply + Maximize/Minimize + Smart Auto-Scroll
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MonoSurface)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(tr("Room chat", "Obrolan ruang"), fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(tr("Tap message to reply", "Ketuk pesan untuk membalas"), fontSize = 11.5.sp, color = MonoSubtle)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MonoSurfaceHigh)
                    .clickable { chatMaximized = !chatMaximized },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (chatMaximized) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                    contentDescription = if (chatMaximized) "Minimize chat" else "Maximize chat",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        SmartChatList(
            messages = messages,
            emptyText = "No messages yet — say hi!",
            onReplyMessage = { replyingTo = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(
                    min = when {
                        chatMaximized -> 390.dp
                        isFullScreen -> 280.dp
                        else -> 175.dp
                    },
                    max = when {
                        chatMaximized -> 580.dp
                        isFullScreen -> 460.dp
                        else -> 290.dp
                    },
                ),
        )
        AnimatedVisibility(visible = replyingTo != null) {
            replyingTo?.let { target ->
                MonoReplyPreviewBar(replyingTo = target, onCancel = { replyingTo = null })
            }
        }
        MonoChatInputBar(
            value = chatDraft,
            onValueChange = { chatDraft = it },
            onSend = {
                val text = chatDraft.trim()
                if (text.isNotEmpty()) {
                    onSendChat(text, replyingTo?.id)
                    chatDraft = ""
                    replyingTo = null
                }
            },
        )
    }

    if (showMembersDialog) {
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            containerColor = MonoSurface,
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Members", "Anggota"), fontWeight = FontWeight.Bold)
                    Text(tr("${room.members.size} listeners", "${room.members.size} pendengar"), fontSize = 12.sp, color = MonoMuted)
                }
            },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                ) {
                    items(room.members, key = { it.id }) { m ->
                        val mIsHost = m.id == room.hostId
                        val isMe = m.id == myId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MonoAvatar(
                                name = m.name,
                                avatarUrl = m.avatar,
                                size = 36.dp,
                                highlighted = mIsHost,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isMe) "${m.name} (you)" else m.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (mIsHost) Text("Host", fontSize = 11.5.sp, color = MonoMuted)
                            }
                            if (isHost && !isMe && !mIsHost) {
                                IconButton(
                                    onClick = {
                                        if (AuvalysLiveClient.transferHost(m.id)) {
                                            Toast.makeText(context, "Transferred host to ${m.name}", Toast.LENGTH_SHORT).show()
                                            showMembersDialog = false
                                        }
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.Star, "Make host", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (AuvalysLiveClient.kickMember(m.id)) {
                                            Toast.makeText(context, "Removed ${m.name}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.PersonRemove, "Kick member", tint = Color(0xFFFF6B6B), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMembersDialog = false }) {
                    Text(tr("Close", "Tutup"), color = Color.White)
                }
            },
        )
    }

    if (showShareDialog) {
        MonoRoomShareDialog(
            room = room,
            onDismiss = { showShareDialog = false },
        )
    }

    if (showAddSongDialog) {
        MonoAddSongDialog(
            canControl = canControl,
            suggestEnabled = room.suggestEnabled,
            onDismiss = { showAddSongDialog = false },
            onPlayNow = { liveSong ->
                showAddSongDialog = false
                AuvalysLiveClient.localAddSongRequests.tryEmit(liveSong to true)
                Toast.makeText(context, "Playing ${liveSong.title}", Toast.LENGTH_SHORT).show()
            },
            onQueue = { liveSong ->
                AuvalysLiveClient.localAddSongRequests.tryEmit(liveSong to false)
                Toast.makeText(context, "Added ${liveSong.title} to queue", Toast.LENGTH_SHORT).show()
            },
            onSuggest = { liveSong ->
                showAddSongDialog = false
                if (AuvalysLiveClient.suggestSong(liveSong)) {
                    Toast.makeText(context, "Suggested ${liveSong.title}", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }

    if (showQueueDialog) {
        MonoRoomQueueDialog(
            nowPlaying = song,
            queue = roomQueue,
            suggestions = if (isHost) roomSuggestions else emptyList(),
            canControl = canControl,
            canAdd = canControl || room.suggestEnabled,
            onDismiss = { showQueueDialog = false },
            onAddSong = {
                showQueueDialog = false
                showAddSongDialog = true
            },
            onPlayQueued = { idx ->
                AuvalysLiveClient.localQueueActionRequests.tryEmit("play" to idx)
                showQueueDialog = false
            },
            onRemoveQueued = { idx ->
                AuvalysLiveClient.localQueueActionRequests.tryEmit("remove" to idx)
            },
            onAcceptSuggestion = { sug, playNow ->
                AuvalysLiveClient.dismissSuggestion(sug.id)
                AuvalysLiveClient.localAddSongRequests.tryEmit(sug.song to playNow)
                Toast.makeText(
                    context,
                    if (playNow) "Playing ${sug.song.title}" else "Queued ${sug.song.title}",
                    Toast.LENGTH_SHORT,
                ).show()
                if (playNow) showQueueDialog = false
            },
            onDismissSuggestion = { sug ->
                AuvalysLiveClient.dismissSuggestion(sug.id)
            },
        )
    }

    if (showHostSettingsDialog && isHost) {
        MonoHostSettingsDialog(
            room = room,
            onDismiss = { showHostSettingsDialog = false },
            onUpdate = { pub, ctrlAll, allowSug ->
                AuvalysLiveClient.updateRoomSettings(pub, ctrlAll, allowSug)
            },
            onInviteGlobalChat = {
                if (AuvalysLiveClient.sendGlobalRoomInvite()) {
                    Toast.makeText(context, "Room invite posted to Global Chat", Toast.LENGTH_SHORT).show()
                }
            },
            onPushSync = {
                AuvalysLiveClient.requestHostBroadcast()
                Toast.makeText(context, "Pushed live track to listeners", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun MonoRoomCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MonoSurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = MonoMuted)
    }
}

@Composable
private fun MonoSignInSection(
    busy: Boolean,
    onSignIn: () -> Unit,
    onGuestSignIn: (String) -> Unit,
) {
    var showGuestDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MonoSurface)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(CircleShape).background(MonoSurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Groups, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(tr("Listen Together", "Dengar Bareng"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(
            "Sign in with Google to sync your profile photo, or continue as a Guest with any display name.",
            fontSize = 14.sp,
            color = MonoMuted,
            lineHeight = 20.sp,
        )
        MonoSpringButton(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White),
            onClick = { if (!busy) onSignIn() },
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(19.dp), strokeWidth = 2.dp, color = Color.Black)
                } else {
                    Text(tr("Sign in with Google", "Masuk dengan Google"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        }
        MonoSpringButton(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MonoSurfaceHigh),
            onClick = { if (!busy) showGuestDialog = true },
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tr("Continue as Guest", "Lanjut sebagai tamu"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
    if (showGuestDialog) {
        MonoGuestNameDialog(
            onDismiss = { showGuestDialog = false },
            onContinueAsGuest = { chosenName ->
                showGuestDialog = false
                onGuestSignIn(chosenName)
            },
            onSignInGoogle = {
                showGuestDialog = false
                onSignIn()
            },
        )
    }
}

@Composable
private fun MonoUsernameSetupSection(
    busy: Boolean,
    onSave: (String) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MonoSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(tr("Choose a username", "Pilih nama pengguna"), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(tr("3–20 lowercase letters, numbers, dots, or underscores.", "3–20 huruf kecil, angka, titik, atau garis bawah."), fontSize = 12.5.sp, color = MonoMuted)
        OutlinedTextField(
            value = username,
            onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '.' || c == '_' } },
            placeholder = { Text("username", color = MonoMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = MonoSurfaceHigh,
                unfocusedContainerColor = MonoSurfaceHigh,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        MonoSpringButton(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White),
            onClick = { if (!busy && username.length >= 3) onSave(username) },
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                else Text(tr("Continue", "Lanjut"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
    }
}

@Composable
private fun MonoSheetLobbySection(
    context: Context,
    account: AuvalysAccount,
    rooms: List<AuvalysPublicRoom>,
    loading: Boolean,
    onRefresh: () -> Unit,
    onCreateRoom: (String, Boolean, Boolean) -> Unit,
    onJoinCode: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
    var showEditName by remember { mutableStateOf(false) }
    var pendingConfirmRoom by remember { mutableStateOf<AuvalysPublicRoom?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.clickable { showEditName = true },
        ) {
            Text(tr("Listen Together", "Dengar Bareng"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = if (account.isGuest) "${account.name} · Guest" else "${account.name} (@${account.username ?: account.name})",
                    fontSize = 13.sp,
                    color = MonoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Rounded.Edit, "Edit name", tint = MonoMuted, modifier = Modifier.size(13.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MonoSurface)
                    .clickable(onClick = onRefresh)
                    .padding(8.dp),
            ) {
                Icon(Icons.Rounded.Refresh, "Refresh", tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MonoSurface)
                    .clickable(onClick = onSignOut)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(tr("Sign out", "Keluar"), fontSize = 11.5.sp, color = MonoMuted)
            }
        }
    }

    MonoSpringButton(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White),
        onClick = { showCreate = true },
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Add, null, tint = Color.Black, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Create a room", "Buat ruang"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        }
    }

    MonoSpringButton(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MonoSurface),
        onClick = { showJoin = true },
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.QrCode, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Join with a code", "Gabung dengan kode"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }

    Text(tr("Active rooms", "Ruang aktif"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MonoMuted)
    if (rooms.isEmpty() && !loading) {
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MonoSurface).padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(tr("No public rooms right now", "Belum ada ruang publik"), fontSize = 12.5.sp, color = MonoMuted)
        }
    } else {
        rooms.take(10).forEach { r ->
            MonoPublicRoomRow(room = r, onClick = { pendingConfirmRoom = r })
        }
    }

    if (showCreate) {
        MonoCreateRoomDialog(onDismiss = { showCreate = false }, onCreate = { n, pub, ctrl ->
            showCreate = false
            onCreateRoom(n, pub, ctrl)
        })
    }
    if (showJoin) {
        MonoJoinCodeDialog(onDismiss = { showJoin = false }, onJoin = { c ->
            showJoin = false
            onJoinCode(c)
        })
    }
    pendingConfirmRoom?.let { target ->
        MonoJoinRoomConfirmDialog(
            roomName = target.name,
            subtitle = tr("${target.hostName} • ${target.members} listeners", "${target.hostName} • ${target.members} pendengar"),
            onDismiss = { pendingConfirmRoom = null },
            onConfirmJoin = {
                pendingConfirmRoom = null
                onJoinCode(target.code)
            },
        )
    }
    if (showEditName) {
        MonoEditNameDialog(
            currentName = account.name,
            isGuest = account.isGuest,
            onDismiss = { showEditName = false },
            onSave = { newName ->
                showEditName = false
                AuvalysLiveClient.renameDisplayName(context, newName) { ok ->
                    if (ok) Toast.makeText(context, "Name updated to $newName", Toast.LENGTH_SHORT).show()
                }
            },
            onLinkGoogle = if (account.isGuest) {
                {
                    showEditName = false
                    AuvalysLiveClient.startGoogleSignIn(context)
                }
            } else null,
        )
    }
}

@Composable
private fun MonoCreateRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Boolean, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("Chill Session") }
    var isPublic by remember { mutableStateOf(true) }
    var controlAll by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text(tr("Create a room", "Buat ruang"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    placeholder = { Text(tr("Room name", "Nama ruang"), color = MonoMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = MonoSurfaceHigh,
                        unfocusedContainerColor = MonoSurfaceHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Public room", "Ruang publik"), fontSize = 14.sp, color = Color.White)
                    Switch(
                        checked = isPublic,
                        onCheckedChange = { isPublic = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Everyone controls playback", "Semua bisa mengatur pemutaran"), fontSize = 14.sp, color = Color.White)
                    Switch(
                        checked = controlAll,
                        onCheckedChange = { controlAll = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name.trim().ifBlank { "Listening Room" }, isPublic, controlAll) }) {
                Text(tr("Create", "Buat"), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Batal"), color = MonoMuted)
            }
        },
    )
}

@Composable
private fun MonoJoinCodeDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text(tr("Join with a code", "Gabung dengan kode"), fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10) },
                placeholder = { Text(tr("Room code", "Kode ruang"), color = MonoMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = MonoSurfaceHigh,
                    unfocusedContainerColor = MonoSurfaceHigh,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { if (code.isNotBlank()) onJoin(code) }) {
                Text(tr("Join", "Gabung"), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Batal"), color = MonoMuted)
            }
        },
    )
}

@Composable
private fun MonoSpringButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "monoBtnScale",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        content()
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}


@Composable
private fun IosMonochromeChatBubble(
    msg: AuvalysChatMessage,
    onJoinInvite: ((String) -> Unit)? = null,
    onReply: (() -> Unit)? = null,
) {
    var entered by remember(msg.id) { mutableStateOf(false) }
    LaunchedEffect(msg.id) { entered = true }

    val animAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "chatInAlpha",
    )
    val animScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.93f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "chatInScale",
    )
    val animOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else 18f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "chatInOffsetY",
    )

    val isMine = msg.isMine
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    }
    // iOS WhatsApp Monochrome: deep black for others, frosted semi-transparent white for me
    val bubbleBg = if (isMine) Color.White.copy(alpha = 0.22f) else Color(0xFF060608)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = animAlpha
                scaleX = animScale
                scaleY = animScale
                translationY = animOffsetY
            },
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isMine) {
            MonoAvatar(
                name = msg.senderName,
                avatarUrl = msg.senderAvatar,
                size = 36.dp,
                highlighted = false,
            )
            Spacer(Modifier.width(9.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 296.dp),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!isMine) {
                Text(
                    text = msg.senderName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MonoMuted,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            if (msg.text.isNotBlank() || msg.reply != null) {
                Column(
                    modifier = Modifier
                        .clip(bubbleShape)
                        .background(bubbleBg)
                        .then(if (onReply != null) Modifier.clickable(onClick = onReply) else Modifier)
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    msg.reply?.let { rep ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isMine) Color.Black.copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.08f),
                                )
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.78f)),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = rep.senderName,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = rep.text,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.70f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (msg.text.isNotBlank()) {
                        Text(
                            text = msg.text,
                            fontSize = 15.5.sp,
                            color = Color.White,
                            lineHeight = 21.sp,
                        )
                    }
                }
            }

            msg.invite?.let { inv ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isMine) Color.White.copy(alpha = 0.18f) else Color(0xFF060608))
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MonoSurfaceHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!inv.songThumb.isNullOrBlank()) {
                            AsyncImage(
                                model = inv.songThumb,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(42.dp),
                            )
                        } else {
                            Icon(Icons.Rounded.Radio, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = inv.songTitle ?: "${inv.hostName} • ${inv.members} listening",
                            fontSize = 12.sp,
                            color = MonoMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (onJoinInvite != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { onJoinInvite(inv.code) }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(tr("Join", "Gabung"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoReplyPreviewBar(
    replyingTo: AuvalysChatMessage,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MonoSurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Reply,
            contentDescription = "Replying",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("Replying to ${replyingTo.senderName}", "Membalas ${replyingTo.senderName}"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = replyingTo.text.ifBlank { replyingTo.invite?.name ?: "Message" },
                fontSize = 12.sp,
                color = MonoMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onCancel, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.Close, "Cancel reply", tint = MonoMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun MonoJoinRoomConfirmDialog(
    roomName: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onConfirmJoin: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = tr("Join room?", "Gabung ke ruang?"),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = roomName,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MonoMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tr("Your playback will sync with this listening room.", "Pemutaranmu akan diselaraskan dengan ruang ini."),
                    fontSize = 12.5.sp,
                    color = MonoSubtle,
                )
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onConfirmJoin)
                    .padding(horizontal = 20.dp, vertical = 9.dp),
            ) {
                Text(tr("Join", "Gabung"), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        },
        dismissButton = {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MonoSurfaceHigh)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(tr("Cancel", "Batal"), fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        },
    )
}

@Composable
private fun MonoRoomQueueDialog(
    nowPlaying: AuvalysLiveSong?,
    queue: List<AuvalysLiveSong>,
    suggestions: List<AuvalysSuggestedSong> = emptyList(),
    canControl: Boolean,
    canAdd: Boolean,
    onDismiss: () -> Unit,
    onAddSong: () -> Unit,
    onPlayQueued: (Int) -> Unit,
    onRemoveQueued: (Int) -> Unit,
    onAcceptSuggestion: (AuvalysSuggestedSong, Boolean) -> Unit = { _, _ -> },
    onDismissSuggestion: (AuvalysSuggestedSong) -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("Room Queue", "Antrean Ruang"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(tr("${queue.size} up next", "${queue.size} berikutnya"), fontSize = 12.5.sp, color = MonoMuted)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (nowPlaying != null) {
                    Text(tr("Now playing", "Sedang diputar"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MonoMuted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MonoSurfaceHigh)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(9.dp)).background(MonoSurface),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!nowPlaying.thumb.isNullOrBlank()) {
                                AsyncImage(
                                    model = nowPlaying.thumb,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.MusicNote, null, tint = MonoMuted, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nowPlaying.title.ifBlank { "Shared Track" }, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(nowPlaying.artists.joinToString(", ").ifBlank { "Artist" }, fontSize = 12.5.sp, color = MonoMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (suggestions.isNotEmpty()) {
                    Text(
                        "Song suggestions (${suggestions.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggestions.take(4).forEach { sug ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MonoSurfaceHigh)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        sug.song.title.ifBlank { "Suggested Track" },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "by ${sug.byName}",
                                        fontSize = 11.5.sp,
                                        color = MonoMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onAcceptSuggestion(sug, true) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, "Play now", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onAcceptSuggestion(sug, false) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, "Queue", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDismissSuggestion(sug) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, "Dismiss", tint = MonoMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Text(tr("Up next", "Berikutnya"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MonoMuted)
                if (queue.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MonoSurfaceHigh)
                            .padding(vertical = 22.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("Queue is empty — add songs to sync with the room.", "Antrean kosong, tambahkan lagu untuk ruang ini."), fontSize = 13.sp, color = MonoMuted)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    ) {
                        items(queue.indices.toList(), key = { idx -> "${queue[idx].id}_$idx" }) { idx ->
                            val item = queue[idx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MonoSurfaceHigh)
                                    .then(if (canControl) Modifier.clickable { onPlayQueued(idx) } else Modifier)
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)).background(MonoSurface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!item.thumb.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.thumb,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(42.dp),
                                        )
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, null, tint = MonoMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title.ifBlank { "Shared Track" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.artists.joinToString(", ").ifBlank { "Artist" }, fontSize = 12.sp, color = MonoMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (canControl) {
                                    IconButton(onClick = { onPlayQueued(idx) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.PlayArrow, "Play now", tint = Color.White, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { onRemoveQueued(idx) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.Close, "Remove", tint = MonoMuted, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canAdd) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onAddSong)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(tr("Add song", "Tambah lagu"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close", "Tutup"), color = Color.White)
            }
        },
    )
}

@Composable
private fun MonoGuestNameDialog(
    onDismiss: () -> Unit,
    onContinueAsGuest: (String) -> Unit,
    onSignInGoogle: () -> Unit,
) {
    var displayName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(tr("Continue as Guest", "Lanjut sebagai tamu"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pick any display name to join rooms and chat live in Beryl right away.",
                    fontSize = 13.5.sp,
                    color = MonoMuted,
                    lineHeight = 19.sp,
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(30) },
                    placeholder = { Text(tr("Your display name", "Nama tampilanmu"), color = MonoMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = MonoSurfaceHigh,
                        unfocusedContainerColor = MonoSurfaceHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onSignInGoogle, modifier = Modifier.align(Alignment.Start)) {
                    Text(tr("Or sign in with Google instead", "Atau masuk dengan Google"), fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.78f))
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (displayName.isNotBlank()) Color.White else MonoSurfaceHigh)
                    .clickable(enabled = displayName.isNotBlank()) { onContinueAsGuest(displayName.trim()) }
                    .padding(horizontal = 20.dp, vertical = 9.dp),
            ) {
                Text(
                    tr("Continue", "Lanjut"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (displayName.isNotBlank()) Color.Black else MonoMuted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Batal"), color = MonoMuted)
            }
        },
    )
}

@Composable
private fun MonoEditNameDialog(
    currentName: String,
    isGuest: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onLinkGoogle: (() -> Unit)? = null,
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(tr("Edit Display Name", "Ubah nama tampilan"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Your updated name syncs directly to the live server and appears across rooms and chat.",
                    fontSize = 13.sp,
                    color = MonoMuted,
                    lineHeight = 18.sp,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    placeholder = { Text(tr("Display name", "Nama tampilan"), color = MonoMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = MonoSurfaceHigh,
                        unfocusedContainerColor = MonoSurfaceHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isGuest && onLinkGoogle != null) {
                    MonoSpringButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MonoSurfaceHigh),
                        onClick = onLinkGoogle,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(tr("Link Google Account & Photo", "Hubungkan akun & foto Google"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (name.isNotBlank()) Color.White else MonoSurfaceHigh)
                    .clickable(enabled = name.isNotBlank()) { onSave(name.trim()) }
                    .padding(horizontal = 20.dp, vertical = 9.dp),
            ) {
                Text(
                    "Save",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (name.isNotBlank()) Color.Black else MonoMuted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Batal"), color = MonoMuted)
            }
        },
    )
}


@Composable
private fun MonoHostSettingsDialog(
    room: AuvalysLiveRoom,
    onDismiss: () -> Unit,
    onUpdate: (isPublic: Boolean, controlAll: Boolean, allowSuggest: Boolean) -> Unit,
    onInviteGlobalChat: () -> Unit,
    onPushSync: () -> Unit,
) {
    var isPublic by remember(room.id, room.isPublic) { mutableStateOf(room.isPublic) }
    var controlAll by remember(room.id, room.controlAll) { mutableStateOf(room.controlAll) }
    var allowSuggest by remember(room.id, room.suggestEnabled) { mutableStateOf(room.suggestEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoSurface,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(tr("Host Controls", "Kontrol Tuan Rumah"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(tr("Code ${room.code} • ${room.members.size} listeners", "Kode ${room.code} • ${room.members.size} pendengar"), fontSize = 12.sp, color = MonoMuted)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(tr("Public room", "Ruang publik"), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(tr("Visible in Beryl Live Rooms list", "Tampil di daftar ruang Beryl Live"), fontSize = 12.sp, color = MonoMuted)
                    }
                    Switch(
                        checked = isPublic,
                        onCheckedChange = {
                            isPublic = it
                            onUpdate(isPublic, controlAll, allowSuggest)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White,
                            uncheckedThumbColor = MonoMuted,
                            uncheckedTrackColor = MonoSurfaceHigh,
                        ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(tr("Everyone can control", "Semua bisa mengatur"), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(tr("Off = only you control tracks & seek", "Mati = hanya kamu yang mengatur lagu"), fontSize = 12.sp, color = MonoMuted)
                    }
                    Switch(
                        checked = controlAll,
                        onCheckedChange = {
                            controlAll = it
                            onUpdate(isPublic, controlAll, allowSuggest)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White,
                            uncheckedThumbColor = MonoMuted,
                            uncheckedTrackColor = MonoSurfaceHigh,
                        ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(tr("Allow song suggestions", "Izinkan usulan lagu"), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(tr("Listeners can suggest songs into Queue", "Pendengar bisa mengusulkan lagu ke antrean"), fontSize = 12.sp, color = MonoMuted)
                    }
                    Switch(
                        checked = allowSuggest,
                        onCheckedChange = {
                            allowSuggest = it
                            onUpdate(isPublic, controlAll, allowSuggest)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = Color.White,
                            uncheckedThumbColor = MonoMuted,
                            uncheckedTrackColor = MonoSurfaceHigh,
                        ),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MonoSurfaceHigh)
                        .clickable { onInviteGlobalChat() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Radio, null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Post invite to Global Chat", "Kirim undangan ke obrolan umum"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(tr("Let Beryl listeners join with 1 tap", "Pendengar Beryl bisa gabung sekali ketuk"), fontSize = 11.5.sp, color = MonoMuted)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MonoSurfaceHigh)
                        .clickable { onPushSync() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Push current track to listeners", "Kirim lagu ini ke pendengar"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(tr("Re-broadcast your live song & position", "Siarkan ulang lagu dan posisinya"), fontSize = 11.5.sp, color = MonoMuted)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Done", "Selesai"), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
    )
}
