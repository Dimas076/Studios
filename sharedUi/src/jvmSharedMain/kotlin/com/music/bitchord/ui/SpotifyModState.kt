package com.music.bitchord.ui

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

data class TimedLyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class TimedLyricEntry(
    val timeMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<TimedLyricWord> = emptyList(),
    val isGap: Boolean = false,
)

data class BackgroundTrackSnapshot(
    val mediaId: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
)

data class BtConnectBanner(
    val deviceName: String,
    val form: String, // BUDS, HEADPHONES, SPEAKER, CAR, WIRED, USB, PHONE, UNKNOWN
    val subtitle: String = "Connected",
    val isDisconnected: Boolean = false,
    val batteryPct: Int = -1, // 0..100, or -1 if unavailable
    val timestampMs: Long = System.currentTimeMillis(),
)

/**
 * Shared reactive state for Spotify Mod Studio customizations, accessible from
 * both sharedUi (PlayerLyrics, NowPlayingScreen) and app (MainActivity, GlassNavBar,
 * SettingsSheet, FloatingLyrics, PosterStudio, SpotifyConnect).
 */
data class ListeningPillEvent(
    val memberCount: Int,
    val roomName: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
)

data class UpdatePopupEvent(
    val version: String,
    val downloadUrl: String,
    val releasePageUrl: String,
)

data class PromoIgPillEvent(
    val handle: String = "@f2iba_21",
    val url: String = "https://www.instagram.com/f2iba_21?gwpx=anByNmtidzB5aWdq",
    val timestampMs: Long = System.currentTimeMillis(),
)

data class WiredJackPillEvent(
    val connected: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class LowBatteryPillEvent(
    val deviceName: String,
    val batteryPct: Int,
    val form: String = "BUDS",
    val timestampMs: Long = System.currentTimeMillis(),
)

data class TimedChordEntry(
    val startMs: Long,
    val endMs: Long,
    val chord: String,
)


data class SharedImageTransitionRequest(
    val id: Long = System.nanoTime(),
    val imageUrl: String?,
    val title: String = "",
    val subtitle: String = "",
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val cornerDp: Float = 12f,
    val isCircle: Boolean = false,
    /** "FLY_TO_FULLSCREEN" (auto-fades into destination page/player) or "LIGHTBOX" (stays fullscreen until tapped/back). */
    val mode: String = "FLY_TO_FULLSCREEN",
)

enum class HudPillPosition(val key: String, val label: String) {
    TOP_CENTER("TOP_CENTER", "Top Center"),
    TOP_RIGHT("TOP_RIGHT", "Top Right"),
    TOP_LEFT("TOP_LEFT", "Top Left"),
    LEFT_SIDE_UPPER("LEFT_SIDE_UPPER", "Left Upper"),
    RIGHT_SIDE_UPPER("RIGHT_SIDE_UPPER", "Right Upper");

    companion object {
        fun fromKey(k: String?): HudPillPosition = entries.firstOrNull { it.key == k } ?: TOP_CENTER
    }
}


enum class PlayerStyle(
    val key: String,
    val label: String,
    val subtitle: String,
    val isMochy: Boolean = true,
    val turnable: Boolean = false,
    val editable: Boolean = false,
    val isBedside: Boolean = false,
) {
    ORIGINAL(
        key = "original",
        label = "Original",
        subtitle = "Default Beryl player with Liquid Glass controls",
        isMochy = false,
    ),
    TURNTABLE(
        key = "turntable",
        label = "Turntable",
        subtitle = "Spinning vinyl disc with interactive metallic tonearm seek bar",
        turnable = true,
        editable = true,
    ),
    IPOD(
        key = "ipod",
        label = "iPod",
        subtitle = "iPod Classic with recessed LCD & working Click Wheel",
        editable = true,
    ),
    BEDSIDE(
        key = "bedside",
        label = "Bedside",
        subtitle = "OLED nightstand clock with 4 faces, night tint & song swipe",
        turnable = true,
        editable = true,
        isBedside = true,
    ),
    POSTER(
        key = "poster",
        label = "Poster",
        subtitle = "Circular corner cover, rim seek ring & bold expressive typography",
        turnable = true,
        editable = true,
    );

    companion object {
        fun fromKey(k: String?): PlayerStyle = when (k?.lowercase()) {
            "vinyl" -> TURNTABLE
            "bedside_tiles", "bedside_clock" -> BEDSIDE
            else -> entries.firstOrNull { it.key.equals(k, ignoreCase = true) } ?: ORIGINAL
        }
    }
}

typealias MediaPlayerStyle = PlayerStyle

/** Server backend selected in the unified Listen Together hub. */
enum class ListenTogetherServerMode(val key: String) {
    UNSET("unset"),
    AUVALYS("auvalys"),
    BITCHORD("bitchord"),
    CUSTOM("custom");

    companion object {
        fun fromKey(k: String?): ListenTogetherServerMode =
            entries.firstOrNull { it.key.equals(k, ignoreCase = true) || it.name.equals(k, ignoreCase = true) } ?: UNSET
    }
}

object SpotifyModState {
    // Global & Per-Element UI Scale
    val globalUiScale = MutableStateFlow(1.05f)
    val globalFontScale = MutableStateFlow(1.07f)
    val homeCardScale = MutableStateFlow(1.0f)
    val libraryScale = MutableStateFlow(1.0f)
    val playerUiScale = MutableStateFlow(1.0f)

    // Navigation Bar Customization
    val navbarScale = MutableStateFlow(1.0f)
    val navbarHorizontalPaddingDp = MutableStateFlow(22f)
    val navbarVerticalHeightDp = MutableStateFlow(62f)
    val navbarBottomOffsetDp = MutableStateFlow(18f)
    val navbarCornerPercent = MutableStateFlow(50)
    val navbarShowLabels = MutableStateFlow(true)

    // Liquid Glass Customization
    val liquidGlassBlurDp = MutableStateFlow(6f)
    val liquidGlassTintAlpha = MutableStateFlow(0.24f)
    val liquidGlassRefraction = MutableStateFlow(0.56f)
    val liquidGlassVibrancy = MutableStateFlow(1.0f)
    val liquidGlassChromaticAberration = MutableStateFlow(true)
    val liquidGlassDepthEffect = MutableStateFlow(true)
    val liquidGlassRimHighlight = MutableStateFlow(0.50f)
    val liquidGlassPillRefraction = MutableStateFlow(1.20f)
    val liquidGlassPillLensScale = MutableStateFlow(1.15f)
    val hudPillPosition = MutableStateFlow(HudPillPosition.TOP_CENTER)
    val menuDragPointerWindow = MutableStateFlow<Pair<Float, Float>?>(null)
    val menuDragReleaseWindow = MutableStateFlow<Pair<Float, Float>?>(null)

    // Real-time synced lyrics list (line-level & word-level) for Xiaomi Hyper Island & Floating Lyrics
    val activeLyricsTimed = MutableStateFlow<List<Pair<Long, String>>>(emptyList())
    val activeLyricsEntries = MutableStateFlow<List<TimedLyricEntry>>(emptyList())
    val floatingSongId = MutableStateFlow("")
    val activeLyricsSongId = MutableStateFlow("")
    @Volatile var livePositionReader: (() -> Long)? = null
    @Volatile var liveTrackInfoReader: (() -> BackgroundTrackSnapshot?)? = null

    // App foreground/background state: Hyper Island live notification is ONLY active when minimized!
    val isAppInBackground = MutableStateFlow(false)
    // Timestamp of last internal volume adjustment (prevents double-trigger with Bluetooth VOLUME_CHANGED_ACTION)
    @Volatile var lastInternalVolumeChangeMs: Long = 0L

    // Full Xiaomi Hyper Island Lyrics Settings (defaults matched to user's screenshot!)
    val hyperIslandNotifType = MutableStateFlow("LIVE_UPDATE")
    val hyperIslandMode = MutableStateFlow("ROLLING")
    val hyperIslandMaxWords = MutableStateFlow(2)
    val hyperIslandOffsetMs = MutableStateFlow(240)
    val hyperIslandPollMs = MutableStateFlow(60)
    val hyperIslandShowLogo = MutableStateFlow(true)
    val hyperIslandShowFullLine = MutableStateFlow(false)
    val hyperIslandShowProgress = MutableStateFlow(true)
    val hyperIslandFloatAnim = MutableStateFlow(false)

    // Local Real-Time Audio DSP Chords (works offline on both streaming & local audio!)
    val chordsEnabled = MutableStateFlow(false)
    val liveDetectedChord = MutableStateFlow("")
    val livePrevChord = MutableStateFlow("")
    val liveNextChord = MutableStateFlow("")
    val liveDetectedKey = MutableStateFlow("")
    val liveChordHistory = MutableStateFlow<List<String>>(emptyList())
    // Chord UI Styles: "BOLD_3ROW" (Horizontal 3-Slot Left-Center-Right default), "MINIMAL_GLOW", "GLASS_PILL", "STAGE_MONO"
    val chordStyle = MutableStateFlow("BOLD_3ROW")
    val chordLayoutMode = MutableStateFlow("INLINE_LYRICS") // Pure Auvalys inline over lyrics
    val chordTranspose = MutableStateFlow(0) // -6..+6 semitones
    val chordCapo = MutableStateFlow(0) // 0..7 frets
    val liveChordTimeline = MutableStateFlow<List<TimedChordEntry>>(emptyList())
    val liveChordProgress = MutableStateFlow(0f)
    val liveActiveChordStartMs = MutableStateFlow(-1L)
    val livePlaybackPositionMs = MutableStateFlow(0L)
    val chordAccent = MutableStateFlow("WHITE")
    val chordTextScale = MutableStateFlow(1.0f)
    val chordSensitivity = MutableStateFlow("BALANCED")
    // Chord Position & Layout Customization
    val chordPosition = MutableStateFlow("TOP_CENTER") // TOP_CENTER, TOP_START, TOP_END, BOTTOM_CENTER
    val chordVerticalOffsetDp = MutableStateFlow(6f) // 0..64 dp
    val chordSpacingDp = MutableStateFlow(18f) // 8..36 dp
    val auvalysChordStatus = MutableStateFlow("")
    @Volatile var onOpenAuvalysChordSheet: (() -> Unit)? = null

    // Mochy-Music AppMotion & Smooth UI Transitions
    val animationsEnabled = MutableStateFlow(true)
    val animationSpeed = MutableStateFlow(0.80f)
    val elementBlurEnabled = MutableStateFlow(true)
    val transitionStyle = MutableStateFlow("SHARED_AXIS")

    // Floating Lyrics
    val floatingLyricsEnabled = MutableStateFlow(false)
    val dynamicIslandLyricsEnabled = MutableStateFlow(true)
    val floatingLyricsFontSizeSp = MutableStateFlow(15f)
    val floatingLyricsOpacity = MutableStateFlow(0.72f)
    val floatingLyricsTheme = MutableStateFlow("GLASS_DARK")
    val floatingDurationMs = MutableStateFlow(0L)
    val showRecapModal = MutableStateFlow(false)
    val homeLogoBounds = MutableStateFlow<FloatArray?>(null)
    val splashLanded = MutableStateFlow(false)
    val homeScrolled = MutableStateFlow(false)
    val settingsAtTop = MutableStateFlow(true)
    val scratchCardExpanded = MutableStateFlow(false)
    val mediaPlayerStyle = MutableStateFlow(PlayerStyle.ORIGINAL)
    val playerStyleSelectorOpen = MutableStateFlow(false)
    val homeScrollToTopTrigger = MutableStateFlow(0)
    val searchPullProgress = MutableStateFlow(0f)
    val showRewrapModal = MutableStateFlow(false)
    val searchPillCollapsed = MutableStateFlow(false)
    val searchPillTabBounceTrigger = MutableStateFlow(0L)
    val searchMorphFromPull = MutableStateFlow(false)
    val predictiveBackEnabled = MutableStateFlow(false)

    // Non-replay SharedFlows for Volume Pill & Bluetooth Connect/Disconnect Pill
    val volumeHudEvent = MutableSharedFlow<Triple<Float, Int, Long>>(extraBufferCapacity = 4)
    val btConnectEvent = MutableSharedFlow<BtConnectBanner>(extraBufferCapacity = 4)
    val updatePopupEvents = MutableSharedFlow<UpdatePopupEvent>(extraBufferCapacity = 2)
    val listeningPillEvents = MutableSharedFlow<ListeningPillEvent>(extraBufferCapacity = 4)
    val pendingListeningPill = MutableStateFlow<ListeningPillEvent?>(null)
    val brandStyle = MutableStateFlow(BrandStyle.STUDIOS)
    val uiStyleV2 = MutableStateFlow(false)
    val promoIgPillEvents = MutableSharedFlow<PromoIgPillEvent>(extraBufferCapacity = 4)
    val wiredJackPillEvents = MutableSharedFlow<WiredJackPillEvent>(extraBufferCapacity = 4)
    val lowBatteryPillEvents = MutableSharedFlow<LowBatteryPillEvent>(extraBufferCapacity = 4)
    val coldStartIgShown = java.util.concurrent.atomic.AtomicBoolean(false)
    val isOnMainTab = MutableStateFlow(false)
    val showInternalPreview = MutableStateFlow(false)
    val testVideoOnboardingTrigger = MutableStateFlow(false)
    val onboardingBlurBridgeTrigger = MutableStateFlow(0L)
    val showAudioLabModal = MutableStateFlow(false)
    val audioLabStartPage = MutableStateFlow(0) // 0 = Audio Lab Hub, 1 = Audio FX
    val openNowPlayingTrigger = MutableStateFlow(0L)
    val openPlaybackSettingsTrigger = MutableStateFlow(0L)
    val openListenTogetherHubTrigger = MutableStateFlow(0L)
    val listenTogetherServerMode = MutableStateFlow(ListenTogetherServerMode.UNSET)
    val sharedImageTransition = MutableStateFlow<SharedImageTransitionRequest?>(null)

    fun launchSharedImageTransition(
        imageUrl: String?,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cornerDp: Float = 12f,
        isCircle: Boolean = false,
        title: String = "",
        subtitle: String = "",
        mode: String = "FLY_TO_FULLSCREEN",
    ) {
        if (imageUrl.isNullOrBlank() || width <= 2f || height <= 2f) return
        sharedImageTransition.value = SharedImageTransitionRequest(
            id = System.nanoTime(),
            imageUrl = imageUrl,
            title = title,
            subtitle = subtitle,
            left = left,
            top = top,
            width = width,
            height = height,
            cornerDp = cornerDp,
            isCircle = isCircle,
            mode = mode,
        )
    }
    /** Emits true to immediately collapse Spotify Canvas player controls (Ambient Mode), false to restore. */
    val canvasAmbientTrigger = MutableSharedFlow<Boolean>(extraBufferCapacity = 4)
    val volumeHudVisible = MutableStateFlow(false)
    val activeBtBatteryPct = MutableStateFlow(-1)
    val recapTracks = MutableStateFlow<List<Triple<String, String, String?>>>(emptyList())

    val floatingLyricsPosX = MutableStateFlow(40)
    val floatingLyricsPosY = MutableStateFlow(220)
    val floatingLyricsDockRight = MutableStateFlow(false)
    val floatingLyricsDismissed = MutableStateFlow(false)
    val activeLyricsUnsynced = MutableStateFlow(false)
    val floatingCurrentLine = MutableStateFlow("")
    val floatingSongTitle = MutableStateFlow("")
    val floatingSongArtist = MutableStateFlow("")
    val floatingArtworkUrl = MutableStateFlow<String?>(null)
    val floatingIsPlaying = MutableStateFlow(false)

    // Media Player Customization
    val playerArtworkCornerDp = MutableStateFlow(14f)
    val playerMeshIntensity = MutableStateFlow(1.0f)
    val playerScrubberHeightDp = MutableStateFlow(12f)
    val playerShowVolumeBar = MutableStateFlow(true)
    val playerControlScale = MutableStateFlow(1.0f)

    // Mochy-Music Style Customization
    val mochyFlagshipLayout = MutableStateFlow("THREE") // THREE, TEN_SECONDS, QUEUE_REPEAT
    val mochyFlagshipBg = MutableStateFlow("AMBIENT") // AMBIENT, COVER_GRADIENT, DARK_GRADIENT, SOLID
    val mochyPosterVisualizer = MutableStateFlow(true)
    val mochyIpodTheme = MutableStateFlow("SILVER") // SILVER, BLACK, U2, TRUE_DARK
    val mochyBedsideClockFace = MutableStateFlow("BIG") // BIG, STACKED, ANALOG, COVER
    val mochyBedsideNightTint = MutableStateFlow("OFF") // OFF, ORANGE, COVER
    val mochyBedsideScreenSaver = MutableStateFlow(false)
    val mochyStyleLandscape = MutableStateFlow(false)

    // Shortcut to open the Style Selector directly on the BitChord v1.12 Lock Screen controls
    val openSelectorLockMode = MutableStateFlow(false)

    // Lyrics Customization
    val lyricsActiveLinePosition = MutableStateFlow(2)
    val lyricsFontSizeScale = MutableStateFlow(1.0f)
    val lyricsLineSpacingScale = MutableStateFlow(1.0f)
    val lyricsInactiveAlpha = MutableStateFlow(0.38f)
    val lyricsTextAlign = MutableStateFlow(0)
    val lyricsBoldWeight = MutableStateFlow(true)
    val lyricsStyle = MutableStateFlow("APPLE_GLOW")

    // Spotify Connect
    val spotifyConnected = MutableStateFlow(false)
    val spotifyDisplayName = MutableStateFlow("")
    val spotifySpDcCookie = MutableStateFlow("")

    fun resetUiScaleDefaults() {
        globalUiScale.value = 1.05f
        globalFontScale.value = 1.07f
        homeCardScale.value = 1.0f
        libraryScale.value = 1.0f
        playerUiScale.value = 1.0f
        navbarScale.value = 1.05f
        navbarHorizontalPaddingDp.value = 30f
        navbarVerticalHeightDp.value = 62f
        navbarBottomOffsetDp.value = 18f
        navbarCornerPercent.value = 50
        navbarShowLabels.value = true
        liquidGlassBlurDp.value = 6f
        liquidGlassTintAlpha.value = 0.24f
        liquidGlassRefraction.value = 0.56f
        liquidGlassVibrancy.value = 1.0f
        liquidGlassChromaticAberration.value = true
        liquidGlassDepthEffect.value = true
        liquidGlassRimHighlight.value = 0.50f
        liquidGlassPillRefraction.value = 1.20f
        liquidGlassPillLensScale.value = 1.15f
    }

    fun resetPlayerLyricsDefaults() {
        playerArtworkCornerDp.value = 14f
        playerMeshIntensity.value = 1.0f
        playerScrubberHeightDp.value = 12f
        playerShowVolumeBar.value = true
        playerControlScale.value = 1.0f
        lyricsActiveLinePosition.value = 2
        lyricsFontSizeScale.value = 1.0f
        lyricsLineSpacingScale.value = 1.0f
        lyricsInactiveAlpha.value = 0.38f
        lyricsTextAlign.value = 0
        lyricsBoldWeight.value = true
        lyricsStyle.value = "APPLE_GLOW"
        chordStyle.value = "BOLD_3ROW"
        chordLayoutMode.value = "CAROUSEL"
        chordTranspose.value = 0
        chordCapo.value = 0
        chordAccent.value = "WHITE"
        chordTextScale.value = 1.0f
        chordSensitivity.value = "BALANCED"
        chordPosition.value = "TOP_CENTER"
        chordVerticalOffsetDp.value = 6f
        chordSpacingDp.value = 18f
    }

    private val CHORD_ROOTS = arrayOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
    private val ROOT_TO_PC = mapOf(
        "C" to 0, "C#" to 1, "Db" to 1, "D" to 2, "D#" to 3, "Eb" to 3,
        "E" to 4, "F" to 5, "F#" to 6, "Gb" to 6, "G" to 7, "G#" to 8,
        "Ab" to 8, "A" to 9, "A#" to 10, "Bb" to 10, "B" to 11,
    )

    fun transposeChordLabel(chord: String, semitones: Int): String {
        if (chord.isBlank() || chord == "—" || semitones == 0) return chord
        val rootLen = if (chord.length >= 2 && (chord[1] == '#' || chord[1] == 'b')) 2 else 1
        val root = chord.substring(0, rootLen)
        val suffix = chord.substring(rootLen)
        val pc = ROOT_TO_PC[root] ?: return chord
        val newPc = ((pc + semitones) % 12 + 12) % 12
        return CHORD_ROOTS[newPc] + suffix
    }
}
