package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

enum class StudioHelpTopic(
    val title: String,
    val description: String,
    val tip: String,
) {
    LISTEN_TOGETHER(
        title = "Listen Together (Auvalys Live)",
        description = "Create or join real-time synced listening rooms powered by Auvalys's live server (srv.auvalys.id). Rooms created in Studios can be joined directly from Auvalys, and vice versa.",
        tip = "Sign in with Google once, pick a @username, then share your invite link or join any public room.",
    ),
    POSTER_MAKER(
        title = "Auvalys Poster Maker",
        description = "Turn your currently playing or recent songs into high-resolution 3D glass posters. Toggle the bottom watermark On/Off and switch between Spotify, Apple Music, SoundCloud, Auvalys, or Custom text styles in the Export tab.",
        tip = "Watermark is OFF by default — open the Export tab inside Poster Maker to customize it.",
    ),
    UI_SCALE(
        title = "Display Scale & Floating Navbar",
        description = "Adjust the overall density of text, cards, and spacing across Studios. The Floating Liquid Glass Navbar adds a subtle 1.045x breathing lens animation when you press and hold tabs.",
        tip = "Fine-tune glass blur, refraction, and rainbow rim highlights anytime in Appearance settings.",
    ),
    MOTION_ENGINE(
        title = "Motion & Blur Transitions",
        description = "Controls spring animation speed and subtle element blur when navigating between Home, Explore, Library, and Now Playing.",
        tip = "Choose Snappy (0.75x) for ultra-fast switching or Smooth (1.15x) for relaxed motion.",
    ),
    AUVALYS_CHORDS(
        title = "Auvalys Inline Chords Engine",
        description = "Analyzes the full audio track using Auvalys's open-source chord engine and places synchronized guitar chords directly above every lyric line.",
        tip = "Tap any chord or the top Chords pill in Lyrics to open Transpose, Capo, Easy/Key C, and Guitar Chord Diagrams.",
    ),
    LYRICS_STYLE(
        title = "Lyrics Layout & Focus",
        description = "Customize where the active sung line sits on screen, scale lyric typography, and blur surrounding inactive lines for cleaner focus.",
        tip = "Center position pairs best with Blur Inactive Lines enabled.",
    ),
    HYPER_ISLAND(
        title = "Xiaomi Hyper Island Lyrics",
        description = "Streams real-time synced lyrics into Xiaomi HyperOS Dynamic Island / Live Notifications while Studios runs in the background. Tracks without lyrics display Title (4s) → Artist (3s) → Bold Note icon.",
        tip = "Use Sync Offset (+ms / -ms) if your Bluetooth earbuds add slight audio latency.",
    ),
    FLOATING_LYRICS(
        title = "Floating Lyrics Overlay",
        description = "Displays a draggable translucent lyrics bar over other apps so you can sing along while messaging or browsing.",
        tip = "Requires Android's 'Display over other apps' permission the first time you turn it on.",
    ),
}

private val HelpSurface = Color(0xFF141417)
private val HelpPreviewBg = Color(0xFF0A0A0C)
private val HelpBorder = Color.White.copy(alpha = 0.11f)
private val HelpAccent = Color(0xFF1ED760)
private val HelpMuted = Color(0xFFA1A1AA)

/** Subtle circular `(?)` button placed next to setting titles. */
@Composable
fun StudioHelpBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(19.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "?",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.85f),
            lineHeight = 11.sp,
        )
    }
}

@Composable
fun StudioHelpVisualDialog(
    topic: StudioHelpTopic,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(HelpSurface)
                .border(1.dp, HelpBorder, RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            Text(
                text = topic.title,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.height(12.dp))

            // Visual Example Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(HelpPreviewBg)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (topic) {
                    StudioHelpTopic.AUVALYS_CHORDS -> ChordsVisualExample()
                    StudioHelpTopic.LISTEN_TOGETHER -> ListenTogetherVisualExample()
                    StudioHelpTopic.POSTER_MAKER -> PosterVisualExample()
                    StudioHelpTopic.UI_SCALE -> NavbarVisualExample()
                    StudioHelpTopic.HYPER_ISLAND -> HyperIslandVisualExample()
                    StudioHelpTopic.FLOATING_LYRICS -> FloatingLyricsVisualExample()
                    StudioHelpTopic.LYRICS_STYLE -> LyricsStyleVisualExample()
                    StudioHelpTopic.MOTION_ENGINE -> MotionVisualExample()
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = topic.description,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.88f),
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tip: ${topic.tip}",
                fontSize = 11.5.sp,
                color = HelpMuted,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Got it", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
    }
}

@Composable
private fun ChordsVisualExample() {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("C", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(HelpAccent.copy(alpha = 0.22f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text("Am7", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = HelpAccent)
            }
            Text("F", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
            Text("G", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
        }
        Text("Wait for the chorus to light up…", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(2.dp))
        Text("Dm   G   C", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.35f))
        Text("Next line waits softly below", fontSize = 13.sp, color = Color.White.copy(alpha = 0.38f))
    }
}

@Composable
private fun ListenTogetherVisualExample() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(HelpAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = HelpAccent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text("Studios", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.SyncAlt, null, tint = HelpAccent, modifier = Modifier.size(22.dp))
            Text("srv.auvalys.id", fontSize = 10.sp, color = HelpMuted)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Headphones, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text("Auvalys", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun PosterVisualExample() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 62.dp, height = 84.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF0F172A))))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                .padding(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(7.dp))
                    .background(HelpAccent.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                com.music.bitchord.ui.SpotifyModState.brandStyle.value.displayName,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Watermark Styles", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Spotify · Apple Music · SoundCloud · Auvalys · Custom", fontSize = 11.sp, color = HelpMuted, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun NavbarVisualExample() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("Home", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Text("Explore", fontSize = 11.sp, color = HelpMuted)
            Text("Library", fontSize = 11.sp, color = HelpMuted)
        }
        Text("Liquid Glass Pill · 1.045x Hold Lens", fontSize = 10.5.sp, color = HelpMuted)
    }
}

@Composable
private fun HyperIslandVisualExample() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.MusicNote, null, tint = HelpAccent, modifier = Modifier.size(14.dp))
            Text("Rolling lyrics…", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Text("No lyrics: Title (4s) → Artist (3s) → ♪", fontSize = 10.5.sp, color = HelpMuted)
    }
}

@Composable
private fun FloatingLyricsVisualExample() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.11f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            "♫ Draggable over any app",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LyricsStyleVisualExample() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Previous line softly blurred", fontSize = 11.sp, color = Color.White.copy(alpha = 0.3f))
        Text("Active line crisp & bright", fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text("Upcoming line below", fontSize = 11.sp, color = Color.White.copy(alpha = 0.3f))
    }
}

@Composable
private fun MotionVisualExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = HelpAccent, modifier = Modifier.size(20.dp))
        Column {
            Text("0.75x Snappy  ·  1.0x Normal  ·  1.2x Smooth", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text("Spring curves + subtle blur transitions", fontSize = 10.5.sp, color = HelpMuted)
        }
    }
}
