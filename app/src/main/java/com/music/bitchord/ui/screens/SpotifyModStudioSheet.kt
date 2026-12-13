package com.music.bitchord.ui.screens

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auvalys.music.feature.chord.AuvalysStudiosBridgeState
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.floating.SpotifyFloatingLyricsManager
import com.music.bitchord.floating.XiaomiHyperIslandLyrics
import com.music.bitchord.playback.AudioRouting
import com.music.bitchord.ui.BtConnectBanner
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.components.PosterRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

private val SpotifyGreen = Color(0xFF1ED760)
private val SheetBg = Color(0xFF0E0E11)
private val CardBg = Color(0xFF18181D)
private val CardBorder = Color.White.copy(alpha = 0.08f)
private val MutedText = Color(0xFFA1A1AA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyModStudioSheet(
    initialTab: Int = 0,
    onOpenPosterStudio: () -> Unit,
    onOpenSpotifyConnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var activeHelpTopic by remember { mutableStateOf<StudioHelpTopic?>(null) }
    val tabs = listOf("Display", "Lyrics & Chords", "Overlays")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
        ) {
            // Sleek Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Spotify Mod Studio", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${SpotifyModState.brandStyle.collectAsStateWithLifecycle().value.studioTitle} v2.0.0  ·  Tap (?) for help", fontSize = 11.5.sp, color = MutedText)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardBg)
                        .border(1.dp, CardBorder, RoundedCornerShape(50))
                        .clickable {
                            SpotifyModState.resetUiScaleDefaults(); SpotifyModState.resetPlayerLyricsDefaults()
                            SpotifyModPrefs.saveAll()
                            XiaomiHyperIslandLyrics.cancel(context)
                            SpotifyFloatingLyricsManager.syncState(context)
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Refresh, null, tint = MutedText, modifier = Modifier.size(14.dp))
                        Text("Reset", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Native Segmented Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardBg)
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.Black else MutedText,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    0 -> StudioMainTab(
                        onOpenPosterStudio = {
                            onDismiss()
                            onOpenPosterStudio()
                        },
                        onOpenSpotifyConnect = {
                            onDismiss()
                            onOpenSpotifyConnect()
                        },
                        onOpenAbout = {
                            onDismiss()
                            SpotifyModOverlays.showAbout.value = true
                        },
                        onShowHelp = { activeHelpTopic = it },
                    )
                    1 -> LyricsAndChordsTab(
                        onOpenAuvalysChordSheet = {
                            onDismiss()
                            AuvalysStudiosBridgeState.showAuvalysChordSheet.value = true
                        },
                        onShowHelp = { activeHelpTopic = it },
                    )
                    else -> OverlayAndLiveTab(
                        context = context,
                        onShowHelp = { activeHelpTopic = it },
                    )
                }
            }
        }
    }

    activeHelpTopic?.let { topic ->
        StudioHelpVisualDialog(
            topic = topic,
            onDismiss = { activeHelpTopic = null },
        )
    }
}

@Composable
private fun StudioMainTab(
    onOpenPosterStudio: () -> Unit,
    onOpenSpotifyConnect: () -> Unit,
    onOpenAbout: () -> Unit,
    onShowHelp: (StudioHelpTopic) -> Unit,
) {
    val uiScale by SpotifyModState.globalUiScale.collectAsStateWithLifecycle()
    val showNavLabels by SpotifyModState.navbarShowLabels.collectAsStateWithLifecycle()
    val animEnabled by SpotifyModState.animationsEnabled.collectAsStateWithLifecycle()
    val animSpeed by SpotifyModState.animationSpeed.collectAsStateWithLifecycle()
    val elementBlur by SpotifyModState.elementBlurEnabled.collectAsStateWithLifecycle()

    StudioActionTile(
        icon = Icons.Rounded.AutoAwesome,
        iconTint = Color.White,
        title = "Poster Maker",
        subtitle = "3D glass cards & watermarks",
        onHelp = { onShowHelp(StudioHelpTopic.POSTER_MAKER) },
        onClick = onOpenPosterStudio,
    )

    StudioSectionCard(
        title = "Interface",
        onHelp = { onShowHelp(StudioHelpTopic.UI_SCALE) },
    ) {
        StudioPillSelector(
            label = "Density",
            options = listOf("Compact" to 0.90f, "Balanced" to 1.00f, "Large" to 1.12f),
            isSelected = { kotlin.math.abs(uiScale - it) < 0.04f },
            onSelect = { SpotifyModState.globalUiScale.value = it; SpotifyModPrefs.saveAll() },
        )
        StudioSliderRow(
            title = "UI Scale",
            valueLabel = "${(uiScale * 100).roundToInt()}%",
            value = uiScale,
            range = 0.85f..1.20f,
            onChange = { SpotifyModState.globalUiScale.value = it; SpotifyModPrefs.saveAll() },
        )
        StudioToggleRow(
            title = "Navbar Labels",
            checked = showNavLabels,
            onCheckedChange = { SpotifyModState.navbarShowLabels.value = it; SpotifyModPrefs.saveAll() },
        )
    }

    StudioSectionCard(
        title = "Motion",
        onHelp = { onShowHelp(StudioHelpTopic.MOTION_ENGINE) },
    ) {
        StudioToggleRow(
            title = "Animations",
            checked = animEnabled,
            onCheckedChange = { SpotifyModState.animationsEnabled.value = it; SpotifyModPrefs.saveAll() },
        )
        if (animEnabled) {
            StudioPillSelector(
                label = "Speed",
                options = listOf("Snappy" to 0.75f, "Normal" to 0.95f, "Smooth" to 1.15f),
                isSelected = { kotlin.math.abs(animSpeed - it) < 0.08f },
                onSelect = { SpotifyModState.animationSpeed.value = it; SpotifyModPrefs.saveAll() },
            )
            StudioToggleRow(
                title = "Transition Blur",
                checked = elementBlur,
                onCheckedChange = { SpotifyModState.elementBlurEnabled.value = it; SpotifyModPrefs.saveAll() },
            )
        }
    }

    // Compact Utilities Row
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg)
                .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenSpotifyConnect)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CastConnected, null, tint = SpotifyGreen, modifier = Modifier.size(18.dp))
                Text("Spotify Connect", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg)
                .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenAbout)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("About", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

@Composable
private fun LyricsAndChordsTab(
    onOpenAuvalysChordSheet: () -> Unit,
    onShowHelp: (StudioHelpTopic) -> Unit,
) {
    val chordsOn by SpotifyModState.chordsEnabled.collectAsStateWithLifecycle()
    val chordAccent by SpotifyModState.chordAccent.collectAsStateWithLifecycle()
    val chordScale by SpotifyModState.chordTextScale.collectAsStateWithLifecycle()
    val chordLayout by SpotifyModState.chordLayoutMode.collectAsStateWithLifecycle()
    val auvalysStatus by AuvalysStudiosBridgeState.statusText.collectAsStateWithLifecycle()

    val lyricsScale by SpotifyModState.lyricsFontSizeScale.collectAsStateWithLifecycle()
    val lyricsSpacing by SpotifyModState.lyricsLineSpacingScale.collectAsStateWithLifecycle()
    val activePos by SpotifyModState.lyricsActiveLinePosition.collectAsStateWithLifecycle()
    val boldLyrics by SpotifyModState.lyricsBoldWeight.collectAsStateWithLifecycle()

    StudioSectionCard(
        title = "Chords",
        onHelp = { onShowHelp(StudioHelpTopic.AUVALYS_CHORDS) },
    ) {
        StudioToggleRow(
            title = "Inline Chords",
            subtitle = auvalysStatus.ifBlank { "Auvalys chord engine" },
            checked = chordsOn,
            onCheckedChange = {
                SpotifyModState.chordsEnabled.value = it; SpotifyModPrefs.saveAll()
                if (!it) {
                    SpotifyModState.liveDetectedChord.value = ""
                    SpotifyModState.liveChordTimeline.value = emptyList()
                }
            },
        )
        if (chordsOn) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SpotifyGreen.copy(alpha = 0.16f))
                    .border(1.dp, SpotifyGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenAuvalysChordSheet)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.MusicNote, null, tint = SpotifyGreen, modifier = Modifier.size(17.dp))
                        Text("Transpose & Diagrams", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = SpotifyGreen, modifier = Modifier.size(18.dp))
                }
            }
            StudioPillSelector(
                label = "Position Style",
                options = listOf("Inline Lyrics" to "SPECIFIC_LYRIC", "Classic Row" to "CLASSIC_ROW"),
                isSelected = {
                    if (it == "SPECIFIC_LYRIC") chordLayout == "SPECIFIC_LYRIC" || chordLayout == "INLINE_LYRICS"
                    else chordLayout == "CLASSIC_ROW"
                },
                onSelect = { SpotifyModState.chordLayoutMode.value = it; SpotifyModPrefs.saveAll() },
            )
            StudioPillSelector(
                label = "Highlight",
                options = listOf("White" to "WHITE", "Green" to "SPOTIFY_GREEN", "Gold" to "WARM_GOLD"),
                isSelected = { chordAccent == it },
                onSelect = { SpotifyModState.chordAccent.value = it; SpotifyModPrefs.saveAll() },
            )
            StudioSliderRow(
                title = "Chord Size",
                valueLabel = "${(chordScale * 100).roundToInt()}%",
                value = chordScale,
                range = 0.80f..1.35f,
                onChange = { SpotifyModState.chordTextScale.value = it; SpotifyModPrefs.saveAll() },
            )
        }
    }

    StudioSectionCard(
        title = "Lyrics",
        onHelp = { onShowHelp(StudioHelpTopic.LYRICS_STYLE) },
    ) {
        StudioPillSelector(
            label = "Active Line",
            options = listOf("Top" to 1, "Balanced" to 2, "Center" to 3),
            isSelected = { activePos == it },
            onSelect = { SpotifyModState.lyricsActiveLinePosition.value = it; SpotifyModPrefs.saveAll() },
        )
        StudioSliderRow(
            title = "Font Size",
            valueLabel = "${(lyricsScale * 100).roundToInt()}%",
            value = lyricsScale,
            range = 0.80f..1.35f,
            onChange = { SpotifyModState.lyricsFontSizeScale.value = it; SpotifyModPrefs.saveAll() },
        )
        StudioSliderRow(
            title = "Line Spacing",
            valueLabel = "${(lyricsSpacing * 100).roundToInt()}%",
            value = lyricsSpacing,
            range = 0.75f..1.40f,
            onChange = { SpotifyModState.lyricsLineSpacingScale.value = it; SpotifyModPrefs.saveAll() },
        )
        StudioToggleRow(
            title = "Bold Text",
            checked = boldLyrics,
            onCheckedChange = { SpotifyModState.lyricsBoldWeight.value = it; SpotifyModPrefs.saveAll() },
        )
    }
}

@Composable
private fun OverlayAndLiveTab(
    context: Context,
    onShowHelp: (StudioHelpTopic) -> Unit,
) {
    val islandOn by SpotifyModState.dynamicIslandLyricsEnabled.collectAsStateWithLifecycle()
    val islandMode by SpotifyModState.hyperIslandMode.collectAsStateWithLifecycle()
    val islandMaxWords by SpotifyModState.hyperIslandMaxWords.collectAsStateWithLifecycle()
    val islandOffset by SpotifyModState.hyperIslandOffsetMs.collectAsStateWithLifecycle()
    val islandLogo by SpotifyModState.hyperIslandShowLogo.collectAsStateWithLifecycle()
    val islandProgress by SpotifyModState.hyperIslandShowProgress.collectAsStateWithLifecycle()

    val floatOn by SpotifyModState.floatingLyricsEnabled.collectAsStateWithLifecycle()
    val floatTheme by SpotifyModState.floatingLyricsTheme.collectAsStateWithLifecycle()
    val floatSize by SpotifyModState.floatingLyricsFontSizeSp.collectAsStateWithLifecycle()
    val floatOpacity by SpotifyModState.floatingLyricsOpacity.collectAsStateWithLifecycle()

    val notifPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            android.widget.Toast.makeText(
                context,
                "Notification permission is required for Hyper Island Lyrics.",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    StudioSectionCard(
        title = "Hyper Island",
        onHelp = { onShowHelp(StudioHelpTopic.HYPER_ISLAND) },
    ) {
        StudioToggleRow(
            title = "Hyper Island",
            checked = islandOn,
            onCheckedChange = { enabled ->
                SpotifyModState.dynamicIslandLyricsEnabled.value = enabled; SpotifyModPrefs.saveAll()
                if (enabled) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else if (!androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                        runCatching {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    }
                } else {
                    XiaomiHyperIslandLyrics.cancel(context)
                }
            },
        )
        if (islandOn) {
            StudioPillSelector(
                label = "Mode",
                options = listOf("Rolling" to "ROLLING", "Full Line" to "FULL_LINE"),
                isSelected = { islandMode == it },
                onSelect = { SpotifyModState.hyperIslandMode.value = it; SpotifyModPrefs.saveAll() },
            )
            if (islandMode == "ROLLING") {
                StudioPillSelector(
                    label = "Words",
                    options = listOf("1" to 1, "2" to 2, "3" to 3),
                    isSelected = { islandMaxWords == it },
                    onSelect = { SpotifyModState.hyperIslandMaxWords.value = it; SpotifyModPrefs.saveAll() },
                )
            }
            StudioSliderRow(
                title = "Sync Offset",
                valueLabel = "${if (islandOffset >= 0) "+" else ""}${islandOffset} ms",
                value = islandOffset.toFloat(),
                range = -600f..800f,
                onChange = { SpotifyModState.hyperIslandOffsetMs.value = it.roundToInt(); SpotifyModPrefs.saveAll() },
            )
            StudioToggleRow(
                title = "Music Icon",
                checked = islandLogo,
                onCheckedChange = { SpotifyModState.hyperIslandShowLogo.value = it; SpotifyModPrefs.saveAll() },
            )
            StudioToggleRow(
                title = "Progress Bar",
                checked = islandProgress,
                onCheckedChange = { SpotifyModState.hyperIslandShowProgress.value = it; SpotifyModPrefs.saveAll() },
            )
        }
    }

    StudioSectionCard(
        title = "Floating Lyrics",
        onHelp = { onShowHelp(StudioHelpTopic.FLOATING_LYRICS) },
    ) {
        StudioToggleRow(
            title = "Floating Lyrics",
            checked = floatOn,
            onCheckedChange = { on ->
                if (on && !SpotifyFloatingLyricsManager.canDrawOverlays(context)) {
                    SpotifyFloatingLyricsManager.requestOverlayPermission(context)
                } else {
                    SpotifyModState.floatingLyricsEnabled.value = on; SpotifyModPrefs.saveAll()
                    SpotifyFloatingLyricsManager.syncState(context)
                }
            },
        )
        if (floatOn) {
            StudioPillSelector(
                label = "Style",
                options = listOf("Glass" to "GLASS_DARK", "AMOLED" to "AMOLED", "Frosted" to "FROSTED"),
                isSelected = { floatTheme == it },
                onSelect = {
                    SpotifyModState.floatingLyricsTheme.value = it; SpotifyModPrefs.saveAll()
                    SpotifyFloatingLyricsManager.updateContent()
                },
            )
            StudioSliderRow(
                title = "Text Size",
                valueLabel = "${floatSize.roundToInt()} sp",
                value = floatSize,
                range = 12f..22f,
                onChange = {
                    SpotifyModState.floatingLyricsFontSizeSp.value = it; SpotifyModPrefs.saveAll()
                    SpotifyFloatingLyricsManager.updateContent()
                },
            )
            StudioSliderRow(
                title = "Opacity",
                valueLabel = "${(floatOpacity * 100).roundToInt()}%",
                value = floatOpacity,
                range = 0.25f..1.0f,
                onChange = {
                    SpotifyModState.floatingLyricsOpacity.value = it; SpotifyModPrefs.saveAll()
                    SpotifyFloatingLyricsManager.updateContent()
                },
            )
        }
    }
}

// ---- Reusable Native-Style Studio Components ----

@Composable
private fun StudioActionTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    onHelp: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                StudioHelpBadge(onClick = onHelp)
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SpotifyGreen.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(badge, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = SpotifyGreen)
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.5.sp, color = MutedText, lineHeight = 15.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MutedText, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    onHelp: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (onHelp != null) StudioHelpBadge(onClick = onHelp)
        }
        content()
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 11.sp, color = MutedText, lineHeight = 14.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = SpotifyGreen,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
    }
}

@Composable
private fun StudioSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f))
            Text(valueLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SpotifyGreen)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = SpotifyGreen,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
    }
}

@Composable
private fun <T> StudioPillSelector(
    label: String,
    options: List<Pair<String, T>>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MutedText)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (text, value) ->
                val selected = isSelected(value)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.07f))
                        .clickable { onSelect(value) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.Black else Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

object SpotifyModOverlays {
    val studioTab = MutableStateFlow<Int?>(null)
    val posterRequest = MutableStateFlow<PosterRequest?>(null)
    val showSpotifyConnect = MutableStateFlow(false)
    val showAbout = MutableStateFlow(false)
    @Volatile var onSpotifySearchAndPlay: ((String) -> Unit)? = null

    fun openStudio(tab: Int = 0) {
        studioTab.value = tab
    }

    fun openPoster(req: PosterRequest) {
        posterRequest.value = req
    }

    fun openSpotifyConnect() {
        showSpotifyConnect.value = true
    }

    fun openAbout() {
        showAbout.value = true
    }
}

/**
 * Lightweight root overlay host for Mod Studio, Poster Studio, Spotify Connect,
 * Recap ID Story, Bluetooth Audio Connect detector, and the real-time Hyper Island Lyrics ticker.
 */
@Composable
fun SpotifyModRootOverlay() {
    val context = LocalContext.current
    val studioTab by SpotifyModOverlays.studioTab.collectAsStateWithLifecycle()
    val posterReq by SpotifyModOverlays.posterRequest.collectAsStateWithLifecycle()
    val showConnect by SpotifyModOverlays.showSpotifyConnect.collectAsStateWithLifecycle()
    val showAbout by SpotifyModOverlays.showAbout.collectAsStateWithLifecycle()
    val showRewrap by SpotifyModState.showRewrapModal.collectAsStateWithLifecycle()
    val showSoundStyle by com.auvalys.music.feature.sound.AuvalysSoundStyleStore.showStyleSheet.collectAsStateWithLifecycle()
    val showTempoPitch by com.auvalys.music.feature.sound.AuvalysSoundStyleStore.showTempoPitchSheet.collectAsStateWithLifecycle()
    val showInternalPreview by SpotifyModState.showInternalPreview.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        com.auvalys.music.feature.sound.AuvalysSoundStyleStore.init(context)
    }

    val floatOn by SpotifyModState.floatingLyricsEnabled.collectAsStateWithLifecycle()
    val islandOn by SpotifyModState.dynamicIslandLyricsEnabled.collectAsStateWithLifecycle()
    val inBackground by SpotifyModState.isAppInBackground.collectAsStateWithLifecycle()
    val curTitle by SpotifyModState.floatingSongTitle.collectAsStateWithLifecycle()
    val curArtist by SpotifyModState.floatingSongArtist.collectAsStateWithLifecycle()
    val curPlaying by SpotifyModState.floatingIsPlaying.collectAsStateWithLifecycle()
    val timedLyrics by SpotifyModState.activeLyricsTimed.collectAsStateWithLifecycle()
    val timedEntries by SpotifyModState.activeLyricsEntries.collectAsStateWithLifecycle()

    // Zero-overhead Bluetooth Audio Connect & Disconnect Listener + Bluetooth AVRCP Volume Receiver
    DisposableEffect(context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mainHandler = Handler(Looper.getMainLooper())
        var initialized = false
        val knownBtInfo = HashMap<Int, Pair<String, String>>() // id -> (name, form)

        var lowBattWarnedDevice: String? = null
        var lastWiredJackState: Int = -1
        fun pollBatteryWithRetry(deviceName: String) {
            val delays = longArrayOf(0L, 450L, 1100L, 2100L, 3400L)
            for (d in delays) {
                mainHandler.postDelayed({
                    val lvl = com.music.bitchord.ui.components.readConnectedBtBattery(context, deviceName)
                    if (lvl in 0..100) {
                        SpotifyModState.activeBtBatteryPct.value = lvl
                        if (lvl in 1..19 && lowBattWarnedDevice != deviceName) {
                            lowBattWarnedDevice = deviceName
                            SpotifyModState.lowBatteryPillEvents.tryEmit(
                                com.music.bitchord.ui.LowBatteryPillEvent(
                                    deviceName = deviceName.ifBlank { "Bluetooth Device" },
                                    batteryPct = lvl,
                                ),
                            )
                        } else if (lvl >= 25 && lowBattWarnedDevice == deviceName) {
                            lowBattWarnedDevice = null
                        }
                    }
                }, d)
            }
        }

        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                val manager = am ?: return
                val btOutputs = AudioRouting.outputs(manager).filter { it.kind == AudioRouting.Kind.BLUETOOTH }
                if (!initialized) {
                    initialized = true
                    btOutputs.forEach {
                        val nm = it.name.ifBlank { "Bluetooth Audio" }
                        knownBtInfo[it.id] = nm to it.form.name
                    }
                    btOutputs.firstOrNull()?.let { pollBatteryWithRetry(it.name) }
                    return
                }
                for (dev in btOutputs) {
                    if (!knownBtInfo.containsKey(dev.id)) {
                        val name = dev.name.ifBlank { "Bluetooth Audio" }
                        knownBtInfo[dev.id] = name to dev.form.name
                        val batt = com.music.bitchord.ui.components.readConnectedBtBattery(context, name)
                        if (batt in 0..100) SpotifyModState.activeBtBatteryPct.value = batt
                        pollBatteryWithRetry(name)
                        SpotifyModState.btConnectEvent.tryEmit(
                            BtConnectBanner(
                                deviceName = name,
                                form = dev.form.name,
                                subtitle = "Connected",
                                isDisconnected = false,
                                batteryPct = batt,
                                timestampMs = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                for (d in removedDevices) {
                    val info = knownBtInfo.remove(d.id) ?: continue
                    if (lowBattWarnedDevice == info.first) lowBattWarnedDevice = null
                    if (knownBtInfo.isEmpty()) {
                        SpotifyModState.activeBtBatteryPct.value = -1
                        lowBattWarnedDevice = null
                    }
                    SpotifyModState.btConnectEvent.tryEmit(
                        BtConnectBanner(
                            deviceName = info.first,
                            form = info.second,
                            subtitle = "Disconnected",
                            isDisconnected = true,
                            batteryPct = -1,
                            timestampMs = System.currentTimeMillis(),
                        ),
                    )
                }
            }
        }
        runCatching { am?.registerAudioDeviceCallback(cb, mainHandler) }

        // Listen for BOTH Bluetooth AVRCP volume changes AND Android Bluetooth battery level broadcasts!
        val volReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: android.content.Intent?) {
                when (intent?.action) {
                    "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                        val lvl = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                        if (lvl in 0..100) {
                            SpotifyModState.activeBtBatteryPct.value = lvl
                            val devName = knownBtInfo.values.firstOrNull()?.first ?: "Bluetooth Device"
                            if (lvl in 1..19 && lowBattWarnedDevice != devName) {
                                lowBattWarnedDevice = devName
                                SpotifyModState.lowBatteryPillEvents.tryEmit(
                                    com.music.bitchord.ui.LowBatteryPillEvent(
                                        deviceName = devName,
                                        batteryPct = lvl,
                                    ),
                                )
                            } else if (lvl >= 25 && lowBattWarnedDevice == devName) {
                                lowBattWarnedDevice = null
                            }
                        }
                    }
                    android.content.Intent.ACTION_HEADSET_PLUG -> {
                        val state = intent.getIntExtra("state", -1)
                        if (state == 0 || state == 1) {
                            if (lastWiredJackState == -1) {
                                // Ignore initial sticky broadcast on launch
                                lastWiredJackState = state
                            } else if (state != lastWiredJackState) {
                                lastWiredJackState = state
                                SpotifyModState.wiredJackPillEvents.tryEmit(
                                    com.music.bitchord.ui.WiredJackPillEvent(connected = state == 1),
                                )
                            }
                        }
                    }
                    "android.media.VOLUME_CHANGED_ACTION" -> {
                        val stream = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                        if (stream != AudioManager.STREAM_MUSIC) return
                        val now = System.currentTimeMillis()
                        if (now - SpotifyModState.lastInternalVolumeChangeMs < 220L) return
                        val newVal = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
                        val oldVal = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
                        if (newVal < 0 || newVal == oldVal) return
                        val max = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                        val dir = if (newVal >= oldVal) 1 else -1
                        SpotifyModState.volumeHudEvent.tryEmit(
                            Triple((newVal.toFloat() / max.toFloat()).coerceIn(0f, 1f), dir, now),
                        )
                    }
                }
            }
        }
        val filter = android.content.IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            addAction(android.content.Intent.ACTION_HEADSET_PLUG)
        }
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(volReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(volReceiver, filter)
            }
        }

        onDispose {
            runCatching { am?.unregisterAudioDeviceCallback(cb) }
            runCatching { context.unregisterReceiver(volReceiver) }
        }
    }

    // Cold-start Instagram Promo Liquid Glass Pill: ONLY triggers once user is on Home screen, once per cold launch, skipped if music is playing
    val isOnHomeScreen by SpotifyModState.isOnMainTab.collectAsStateWithLifecycle()
    LaunchedEffect(isOnHomeScreen) {
        if (!isOnHomeScreen) return@LaunchedEffect
        if (SpotifyModState.coldStartIgShown.compareAndSet(false, true)) {
            kotlinx.coroutines.delay(850L)
            if (SpotifyModState.isOnMainTab.value && !SpotifyModState.floatingIsPlaying.value) {
                SpotifyModState.promoIgPillEvents.tryEmit(
                    com.music.bitchord.ui.PromoIgPillEvent(
                        handle = "@f2iba_21",
                        url = "https://www.instagram.com/f2iba_21?gwpx=anByNmtidzB5aWdq",
                    ),
                )
            }
        }
    }

    // Floating Lyrics foreground ticker (Hyper Island runs in its own background-safe coroutine inside XiaomiHyperIslandLyrics!)
    LaunchedEffect(floatOn, curPlaying, timedEntries, timedLyrics, curTitle) {
        if (!floatOn) return@LaunchedEffect
        SpotifyFloatingLyricsManager.syncState(context)
        if (!curPlaying) return@LaunchedEffect
        while (true) {
            val posMs = SpotifyModState.livePositionReader?.invoke() ?: 0L
            val offsetMs = SpotifyModState.hyperIslandOffsetMs.value.toLong()
            val syncPosMs = (posMs + offsetMs).coerceAtLeast(0L)
            val (islandText, lineText, isInstrumental) = findActiveIslandText(
                entries = timedEntries,
                fallbackLines = timedLyrics,
                posMs = syncPosMs,
                mode = "FULL_LINE",
                maxWords = 2,
            )
            val floatLine = if (isInstrumental) islandText else lineText
            if (floatLine != SpotifyModState.floatingCurrentLine.value) {
                SpotifyModState.floatingCurrentLine.value = floatLine
                SpotifyFloatingLyricsManager.updateContent()
            }
            delay(120L)
        }
    }

    studioTab?.let { tab ->
        SpotifyModStudioSheet(
            initialTab = tab,
            onOpenPosterStudio = {
                SpotifyModOverlays.openPoster(
                    PosterRequest(
                        title = SpotifyModState.floatingSongTitle.value.ifBlank { "My Spotify Poster" },
                        subtitle = SpotifyModState.floatingSongArtist.value.ifBlank { "Spotify Mod Studio" },
                        artworkUrl = SpotifyModState.floatingArtworkUrl.value,
                    ),
                )
            },
            onOpenSpotifyConnect = { SpotifyModOverlays.openSpotifyConnect() },
            onDismiss = { SpotifyModOverlays.studioTab.value = null },
        )
    }

    LaunchedEffect(posterReq) {
        val req = posterReq ?: return@LaunchedEffect
        com.auvalys.music.feature.chord.launchAuvalysPoster(
            context = context,
            title = req.title,
            subtitle = req.subtitle,
            artworkUrl = req.artworkUrl,
            songs = req.songs,
        )
        SpotifyModOverlays.posterRequest.value = null
    }

    com.auvalys.music.feature.chord.AuvalysChordStudiosEffect()

    if (showConnect) {
        SpotifyConnectSheet(
            onSearchAndPlay = { query ->
                SpotifyModOverlays.showSpotifyConnect.value = false
                SpotifyModOverlays.onSpotifySearchAndPlay?.invoke(query)
            },
            onDismiss = { SpotifyModOverlays.showSpotifyConnect.value = false },
        )
    }

    if (showAbout) {
        SpotifyAboutOverlay(
            onDismiss = { SpotifyModOverlays.showAbout.value = false },
        )
    }

    if (showRewrap) {
        SpotifyRewarpOverlay(
            onDismiss = { SpotifyModState.showRewrapModal.value = false },
        )
    }
    if (showSoundStyle) {
        com.auvalys.music.feature.sound.AuvalysSoundStyleSheet(
            onDismiss = { com.auvalys.music.feature.sound.AuvalysSoundStyleStore.showStyleSheet.value = false },
        )
    }
    if (showTempoPitch) {
        com.auvalys.music.feature.sound.AuvalysTempoPitchSheet(
            onDismiss = { com.auvalys.music.feature.sound.AuvalysSoundStyleStore.showTempoPitchSheet.value = false },
        )
    }
    if (showInternalPreview) {
        InternalPreviewOverlay(
            onDismiss = { SpotifyModState.showInternalPreview.value = false },
        )
    }



}

private fun findActiveIslandText(
    entries: List<com.music.bitchord.ui.TimedLyricEntry>,
    fallbackLines: List<Pair<Long, String>>,
    posMs: Long,
    mode: String,
    maxWords: Int,
): Triple<String, String, Boolean> {
    if (entries.isEmpty()) {
        val line = findActiveLyricLine(fallbackLines, posMs)
        if (line.isBlank()) {
            val dots = formatFillDots(((posMs % 3200L) / 3200f))
            return Triple(dots, dots, true)
        }
        return Triple(line, line, false)
    }

    var lo = 0
    var hi = entries.lastIndex
    var rawIdx = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (entries[mid].timeMs <= posMs) {
            rawIdx = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }

    // 1. Intro before first lyric line starts -> progressive ° ° ° -> • • •
    if (rawIdx < 0) {
        val firstTime = entries.first().timeMs.coerceAtLeast(1000L)
        val prog = (posMs.toFloat() / firstTime.toFloat()).coerceIn(0f, 1f)
        val dots = formatFillDots(prog)
        return Triple(dots, dots, true)
    }

    val activeEntry = entries[rawIdx]
    val trimmedText = activeEntry.text.trim()
    val isExplicitGap = trimmedText.isEmpty() ||
        trimmedText == "♪" || trimmedText == "♫" || trimmedText == "..." ||
        trimmedText.equals("instrumental", ignoreCase = true)

    // 2. Explicit instrumental gap line or post-line fill / outro gap -> progressive ° ° ° -> • • •
    val lastWordEnd = activeEntry.words.lastOrNull()?.endMs ?: activeEntry.endMs
    val effectiveEnd = minOf(activeEntry.endMs, lastWordEnd).coerceAtLeast(activeEntry.timeMs + 800L)
    val nextEntryTime = entries.getOrNull(rawIdx + 1)?.timeMs
    val inFillGap = (nextEntryTime != null && posMs > effectiveEnd + 500L && nextEntryTime - posMs > 400L) ||
        (nextEntryTime == null && posMs > effectiveEnd + 900L)

    if (isExplicitGap || inFillGap) {
        val gapStart = if (isExplicitGap) activeEntry.timeMs else (effectiveEnd + 500L)
        val gapEnd = nextEntryTime ?: (gapStart + 4000L)
        val span = (gapEnd - gapStart).coerceAtLeast(800L)
        val prog = ((posMs - gapStart).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val dots = formatFillDots(prog)
        return Triple(dots, dots, true)
    }

    if (mode == "FULL_LINE") {
        return Triple(trimmedText, trimmedText, false)
    }
    val words = activeEntry.words
    if (words.isEmpty()) return Triple(trimmedText, trimmedText, false)

    var wLo = 0
    var wHi = words.lastIndex
    var wIdx = 0
    while (wLo <= wHi) {
        val mid = (wLo + wHi) ushr 1
        if (words[mid].startMs <= posMs) {
            wIdx = mid
            wLo = mid + 1
        } else {
            wHi = mid - 1
        }
    }

    if (mode == "SINGLE_WORD") {
        val curWord = words[wIdx].text.trim()
        return Triple(curWord.ifBlank { trimmedText }, trimmedText, false)
    }

    val win = maxWords.coerceIn(1, 4)
    val startIdx = (wIdx - (win - 1)).coerceAtLeast(0)
    val rolling = words.subList(startIdx, (wIdx + 1).coerceAtMost(words.size))
        .joinToString(" ") { it.text.trim() }
        .trim()
    return Triple(rolling.ifBlank { trimmedText }, trimmedText, false)
}

/** Progressive instrumental/fill indicator stepping smoothly ° ° ° -> • ° ° -> • • ° -> • • • */
private fun formatFillDots(progress: Float): String = when {
    progress < 0.25f -> "° ° °"
    progress < 0.50f -> "• ° °"
    progress < 0.75f -> "• • °"
    else -> "• • •"
}

private fun findActiveLyricLine(timed: List<Pair<Long, String>>, posMs: Long): String {
    if (timed.isEmpty()) return ""
    var lo = 0
    var hi = timed.lastIndex
    var ans = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (timed[mid].first <= posMs) {
            ans = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return if (ans >= 0) timed[ans].second else ""
}
