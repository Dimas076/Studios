package com.music.bitchord.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auvalys.music.feature.chord.ChordEngine
import com.auvalys.music.feature.sound.AuvalysSoundStyleStore
import com.music.bitchord.ui.BtConnectBanner
import com.music.bitchord.ui.ListeningPillEvent
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.UpdatePopupEvent

@Composable
fun InternalPreviewOverlay(
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }
    val chordStatus by SpotifyModState.auvalysChordStatus.collectAsStateWithLifecycle()
    val liveChord by SpotifyModState.liveDetectedChord.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF08080A))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("UI Sandbox", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Preview overlays and live status", fontSize = 12.5.sp, color = Color(0xFF8E8E96))
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C20))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(4.dp))
        Text("Onboarding & Intro", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E96))
        PreviewActionTile(
            icon = Icons.Rounded.PlayCircle,
            title = "Test Video Onboarding",
            subtitle = "Launch first-install video intro (00:13 pause, audio loop & slow fade)",
            onClick = {
                onDismiss()
                SpotifyModState.testVideoOnboardingTrigger.value = true
            },
        )
        Spacer(Modifier.height(4.dp))
        Text("Liquid Glass Popups", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E96))

        PreviewActionTile(
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            title = "Volume Pill",
            subtitle = "Trigger Liquid Glass volume slider pill",
            onClick = {
                SpotifyModState.volumeHudEvent.tryEmit(
                    Triple(0.68f, 1, System.currentTimeMillis()),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.GraphicEq,
            title = "Listening Room Pill",
            subtitle = "Preview Listening • 12 wave popup (4s)",
            onClick = {
                SpotifyModState.listeningPillEvents.tryEmit(
                    ListeningPillEvent(memberCount = 12, roomName = "Preview Room"),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.Download,
            title = "App Update Pill",
            subtitle = "Preview Liquid Glass update notification (5s)",
            onClick = {
                SpotifyModState.updatePopupEvents.tryEmit(
                    UpdatePopupEvent(
                        version = "1.7.0",
                        downloadUrl = "https://github.com/Fadiba21/Studios/releases",
                        releasePageUrl = "https://github.com/Fadiba21/Studios/releases",
                    ),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.BluetoothAudio,
            title = "Bluetooth Connected Pill",
            subtitle = "Preview device banner with 85% battery ring",
            onClick = {
                SpotifyModState.activeBtBatteryPct.value = 85
                SpotifyModState.btConnectEvent.tryEmit(
                    BtConnectBanner(
                        deviceName = "AirPods Pro",
                        form = "BUDS",
                        subtitle = "Connected",
                        isDisconnected = false,
                        batteryPct = 85,
                    ),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.BluetoothDisabled,
            title = "Bluetooth Disconnected Pill",
            subtitle = "Preview disconnected status pill",
            onClick = {
                SpotifyModState.btConnectEvent.tryEmit(
                    BtConnectBanner(
                        deviceName = "AirPods Pro",
                        form = "BUDS",
                        subtitle = "Disconnected",
                        isDisconnected = true,
                        batteryPct = -1,
                    ),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.MusicNote,
            title = "Instagram Cold-Start Pill",
            subtitle = "Preview white IG logo + @f2iba_21 (4.5s)",
            onClick = {
                SpotifyModState.promoIgPillEvents.tryEmit(
                    com.music.bitchord.ui.PromoIgPillEvent(
                        handle = "@f2iba_21",
                        url = "https://www.instagram.com/f2iba_21?gwpx=anByNmtidzB5aWdq",
                    ),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.BluetoothAudio,
            title = "Wired Jack Connected Pill",
            subtitle = "Preview wired headphones plugged-in pill",
            onClick = {
                SpotifyModState.wiredJackPillEvents.tryEmit(
                    com.music.bitchord.ui.WiredJackPillEvent(connected = true),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.BluetoothDisabled,
            title = "Wired Jack Disconnected Pill",
            subtitle = "Preview wired headphones unplugged pill",
            onClick = {
                SpotifyModState.wiredJackPillEvents.tryEmit(
                    com.music.bitchord.ui.WiredJackPillEvent(connected = false),
                )
            },
        )
        PreviewActionTile(
            icon = Icons.Rounded.BluetoothAudio,
            title = "TWS Low Battery (<20%) Pill",
            subtitle = "Preview animated red low-battery ring warning",
            onClick = {
                SpotifyModState.lowBatteryPillEvents.tryEmit(
                    com.music.bitchord.ui.LowBatteryPillEvent(
                        deviceName = "AirPods Pro",
                        batteryPct = 14,
                    ),
                )
            },
        )

        Spacer(Modifier.height(4.dp))
        Text("Screens & Diagnostics", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E96))

        PreviewActionTile(
            icon = Icons.Rounded.Bedtime,
            title = "Ambient Mode",
            subtitle = "Open full-screen Ambient Mode preview",
            onClick = {
                onDismiss()
                val next = !com.music.bitchord.data.settings.AppSettings.spotifyCanvasAutoHide.value
                com.music.bitchord.data.settings.AppSettings.setSpotifyCanvasAutoHide(next)
                com.music.bitchord.ui.SpotifyModState.canvasAmbientTrigger.tryEmit(next)
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF151518))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Chords Engine Status", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Text(
                text = "State: ${chordStatus.ifBlank { "Idle" }} | Current: ${liveChord.ifBlank { "—" }}",
                fontSize = 12.sp,
                color = Color(0xFFA0A0A8),
            )
            Text(
                text = "Diag: ${ChordEngine.lastDiag.ifBlank { "No run yet" }}",
                fontSize = 11.5.sp,
                color = Color(0xFF7A7A84),
            )
        }
    }
    com.music.bitchord.ui.components.MacOsVolumeHudOverlay(
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}

@Composable
private fun PreviewActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF151518))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFF222228)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, fontSize = 12.sp, color = Color(0xFF8E8E96))
        }
    }
}
