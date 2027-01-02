package com.music.bitchord.ui.screens
import androidx.compose.material.icons.rounded.Refresh
import com.music.bitchord.ui.tr
import androidx.compose.ui.layout.onSizeChanged
import com.music.bitchord.ui.screens.settings.mochySettingsSiblingZoom
import com.music.bitchord.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import com.music.bitchord.ui.components.liquidGlass
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Spring

import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.wear.WatchInstaller
import android.content.Context
import androidx.annotation.StringRes
import android.content.Intent
import android.media.AudioFormat
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import com.music.bitchord.ui.components.materialSharedBounds
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WebAssetOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import com.music.bitchord.data.lyrics.translationLanguageName
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.music.bitchord.ui.components.IosSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.music.bitchord.AppIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.music.bitchord.ui.components.PillSegmentedControl
import com.music.bitchord.ui.components.isGlassSupported
import com.music.bitchord.ui.components.languageDisplayNameRes
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.SearchField
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.performance.resolvePerformanceRefreshRate
import com.music.bitchord.ui.performance.supportedPerformanceRefreshRates
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.NerdStats
import com.music.bitchord.data.SparkStreakStore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import com.music.bitchord.data.scrobbling.LastFM
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.data.settings.OutputPcmMode
import com.music.bitchord.data.settings.BitPerfectMode
import com.music.bitchord.playback.AudioOutputStatus
import com.music.bitchord.playback.audio.bitperfect.BitPerfectOutput
import com.music.bitchord.data.settings.AutomixPerformanceMode
import com.music.bitchord.playback.smart.AutomixModels
import com.music.bitchord.R
import com.music.bitchord.data.sources.DeviceCodecs
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.data.settings.DownloadQuality
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.data.settings.AppFont
import com.music.bitchord.data.settings.PlayerTheme
import com.music.bitchord.data.stats.Backup
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.ui.player.fullBleedArtworkAvailable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.Locale

/**
 * Grouped settings, in the shape phones have taught people to expect: inset
 * cards of rows, a leading glyph per row, the current value on the right, and a
 * plain-language footer under any group whose effect isn't obvious from its
 * title. Anything with more than two choices opens a sheet rather than pushing
 * a row of chips into the layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** The window's width, for the gates that depend on it. */
    windowWidth: Dp,
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAccountScrobbling: () -> Unit,
    onSwitchAccount: () -> Unit = {},
    onEqualizer: () -> Unit,
    onOpenReplay: () -> Unit,
    /** Opens [DriveBackupScreen], under Backup and Restore. */
    onDriveBackup: () -> Unit,
    onLyricsSources: () -> Unit,
    onTranslationLanguage: () -> Unit,
    onSources: () -> Unit,
    onListenTogether: () -> Unit,
    onWearOs: () -> Unit,
    onSpotifyCanvasAuth: () -> Unit,
    onAppLanguage: () -> Unit,
    onEditSignatureApi: () -> Unit,
    /**
     * Asks before [mode] is turned on: it hands volume to the DAC at full
     * scale. Shown in the app's frosted alert, which needs the app's blur.
     */
    onConfirmBitPerfect: (BitPerfectMode) -> Unit,
    /** Asks before a DAC with no settable volume may play at full scale. */
    onConfirmFixedVolume: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /**
     * The category this page is, or null for the main page — which lists the
     * categories rather than their rows, until something is typed into its
     * search field.
     */
    section: SettingsCategory? = null,
    /** Opens one category as a page of its own. */
    onOpenSection: (SettingsCategory) -> Unit = {},
    /** Opens a choice with more options than its row can show, as a page. */
    onOpenChoice: (SettingsChoiceKind) -> Unit = {},
) {
    val context = LocalContext.current

    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val smartFade by AppSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    val automixModels by AutomixModels.state.collectAsStateWithLifecycle()
    val automixPerformance by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
    val skipSilence by AppSettings.skipSilence.collectAsStateWithLifecycle()
    val sleepTimerFadeOut by AppSettings.sleepTimerFadeOut.collectAsStateWithLifecycle()
    val dolbyAtmos by AppSettings.dolbyAtmos.collectAsStateWithLifecycle()
    val directSourceStream by AppSettings.directSourceStream.collectAsStateWithLifecycle()
    // A property of the hardware, so it is read once rather than remembered
    // against a key that can never change — see [DeviceCodecs.playsDolbyAtmos],
    // which caches the codec-list walk for the life of the process.
    val dolbyAtmosSupported = DeviceCodecs.playsDolbyAtmos
    val spatialAudio by AppSettings.spatialAudio.collectAsStateWithLifecycle()
    val nerdStats by AppSettings.showNerdStats.collectAsStateWithLifecycle()
    val bestPart by AppSettings.showBestPart.collectAsStateWithLifecycle()
    val listenTogetherButton by AppSettings.showListenTogetherButton.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val liquidGlassSupported = isGlassSupported()
    val lyricsBlur by AppSettings.lyricsBlur.collectAsStateWithLifecycle()
    val animatedCanvas by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val signatureApiEnabled by AppSettings.signatureApiEnabled.collectAsStateWithLifecycle()
    val signatureApiUrl by AppSettings.signatureApiUrl.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedArtwork.collectAsStateWithLifecycle()
    val fullBleedDetailArtwork by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val showTotalDuration by AppSettings.showTotalDuration.collectAsStateWithLifecycle()
    val playerTheme by AppSettings.playerTheme.collectAsStateWithLifecycle()
    val syncedLyrics by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val hideLyricsPreview by AppSettings.hideLyricsPreview.collectAsStateWithLifecycle()
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val translationLanguage by AppSettings.translationLanguage.collectAsStateWithLifecycle()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val sessionId by AppSettings.audioSessionId.collectAsStateWithLifecycle()
    val outputPcmMode by AppSettings.outputPcmMode.collectAsStateWithLifecycle()
    val preferUsbDac by AppSettings.preferUsbDac.collectAsStateWithLifecycle()
    val bitPerfectMode by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
    val bitPerfectStatus by BitPerfectOutput.status.collectAsStateWithLifecycle()
    val bitPerfectReady by BitPerfectOutput.ready.collectAsStateWithLifecycle()
    val dacVolume by BitPerfectOutput.hardwareVolume.collectAsStateWithLifecycle()
    val usbAllowFixedVolume by AppSettings.usbAllowFixedVolume.collectAsStateWithLifecycle()
    val convertForLimitedDac by AppSettings.convertForLimitedDac.collectAsStateWithLifecycle()
    val loudnessNormalization by AppSettings.loudnessNormalization.collectAsStateWithLifecycle()
    val loudnessOffOnSpeaker by AppSettings.loudnessOffOnSpeaker.collectAsStateWithLifecycle()
    val outputStatus by AudioOutputStatus.current.collectAsStateWithLifecycle()
    val playingFormat by NerdStats.current.collectAsStateWithLifecycle()
    val playingDolbyAtmos = playingFormat?.isDolbyAtmos == true
    val cacheLimitBytes by AppSettings.audioCacheLimitBytes.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val downloadQuality by AppSettings.downloadQuality.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by AppSettings.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val exportDownloads by AppSettings.exportDownloads.collectAsStateWithLifecycle()
    val syncDownloadedPlaylists by AppSettings.syncDownloadedPlaylists.collectAsStateWithLifecycle()
    val downloadLikedSongs by AppSettings.downloadLikedSongs.collectAsStateWithLifecycle()
    val stopOnTaskRemoved by AppSettings.stopOnTaskRemoved.collectAsStateWithLifecycle()
    val hideVolumeBar by AppSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val hideStatusBarInPlayer by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
    val hideSongStatus by AppSettings.hideSongStatus.collectAsStateWithLifecycle()
    val showQueueHistory by AppSettings.showQueueHistory.collectAsStateWithLifecycle()
    val swipeToPlayNext by AppSettings.swipeToPlayNext.collectAsStateWithLifecycle()
    val dontRepeatSuggestions by AppSettings.dontRepeatSuggestions.collectAsStateWithLifecycle()
    val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()
    val squareVideoThumbnails by AppSettings.squareVideoThumbnails.collectAsStateWithLifecycle()
    val hideRecents by AppSettings.hideRecents.collectAsStateWithLifecycle()
    val hideHomeVideos by AppSettings.hideHomeVideos.collectAsStateWithLifecycle()
    val hideTopPicks by AppSettings.hideTopPicks.collectAsStateWithLifecycle()
    val hideHomeMoods by AppSettings.hideHomeMoods.collectAsStateWithLifecycle()
    val smartVersionAlignment by AppSettings.smartVersionAlignment.collectAsStateWithLifecycle()
    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()
    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()
    val highPerformanceMode by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()
    val currentDisplay = LocalView.current.display
    val supportedRefreshRates = remember(currentDisplay) {
        currentDisplay.supportedPerformanceRefreshRates()
    }
    val selectedPerformanceRefreshRate = remember(currentDisplay, performanceRefreshRate) {
        currentDisplay.resolvePerformanceRefreshRate(performanceRefreshRate)
    }

    LaunchedEffect(selectedPerformanceRefreshRate, performanceRefreshRate) {
        if (selectedPerformanceRefreshRate != performanceRefreshRate) {
            AppSettings.setPerformanceRefreshRate(selectedPerformanceRefreshRate)
        }
    }

    // Scrobbling states
    val lastfmEnabled by AppSettings.lastfmEnabled.collectAsStateWithLifecycle()
    val lastfmUsername by AppSettings.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmSessionKey by AppSettings.lastfmSessionKey.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by AppSettings.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val lastfmNowPlayingEnabled by AppSettings.lastfmNowPlaying.collectAsStateWithLifecycle()
    val scrobbleMinDuration by AppSettings.scrobbleMinDuration.collectAsStateWithLifecycle()
    val scrobbleDelayPercent by AppSettings.scrobbleDelayPercent.collectAsStateWithLifecycle()
    val scrobbleDelaySeconds by AppSettings.scrobbleDelaySeconds.collectAsStateWithLifecycle()
    val listenBrainzEnabled by AppSettings.listenBrainzEnabled.collectAsStateWithLifecycle()
    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()

    val replayGenres by AppSettings.replayGenres.collectAsStateWithLifecycle()

    // Read here so the row can reflect live Auvalys Listen Together state,
    // and DirectSourceStream stays aware of any active legacy party sync.
    val party by ListenTogether.state.collectAsStateWithLifecycle()
    val auvalysRoom by com.auvalys.music.feature.live.AuvalysLiveClient.activeRoom.collectAsStateWithLifecycle()
    val auvalysOnline by com.auvalys.music.feature.live.AuvalysLiveClient.onlineCount.collectAsStateWithLifecycle()
    val auvalysConn by com.auvalys.music.feature.live.AuvalysLiveClient.connectionState.collectAsStateWithLifecycle()
    val auvalysAccount by com.auvalys.music.feature.live.AuvalysLiveClient.account.collectAsStateWithLifecycle()

    // Filters the rows below — see [SettingsSearch]. Blank shows everything,
    // exactly as if the field weren't there.
    // Saveable so a search survives a trip into one of the pages it found.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // What the last export or import did, shown on the row that did it rather
    // than as a toast: a backup is the one action here whose outcome nobody can
    // check by looking at the app afterwards. Held per direction, or an import's
    // result reports itself under the word "Export".
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    var confirmClearSongCache by remember { mutableStateOf(false) }
    var confirmDeleteAutomixModel by remember { mutableStateOf(false) }
    var showPerformanceWarning by remember { mutableStateOf(false) }
    var showPerformanceConfirmation by remember { mutableStateOf(false) }
    val backupScope = rememberCoroutineScope()

    val batterySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        showPerformanceConfirmation = true
    }
    val localMusicFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { folder ->
        if (folder == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        AppSettings.setLocalMusicFolderUri(folder.toString())
    }

    /**
     * Both halves go through the system document picker rather than a path of
     * this app's own choosing. That is what puts the file somewhere the user can
     * actually find it — Drive, Files, a folder they already back up — and it
     * means neither direction needs a storage permission, since the grant
     * arrives with the document they picked.
     */
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            exportStatus = Backup.exportTo(context, target).fold(
                onSuccess = { months ->
                    context.getString(R.string.export_succeeded, context.countOfMonths(months))
                },
                onFailure = {
                    context.getString(R.string.export_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { source ->
        if (source == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            importStatus = Backup.importFrom(context, source).fold(
                onSuccess = {
                    context.getString(R.string.import_succeeded, context.countOfMonths(it.months), it.from)
                },
                onFailure = {
                    context.getString(R.string.import_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    var showListenBrainzTokenDialog by remember { mutableStateOf(false) }
    var showLastfmLoginDialog by remember { mutableStateOf(false) }
    val scrobbleScope = rememberCoroutineScope()

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }

    // Made fresh on every pass rather than remembered: it tallies the rows
    // that answered to the query, and that tally has to start from zero each
    // time the query changes.
    //
    // A category page shows all of its rows, so it searches for nothing. The
    // main page searches every category at once: typed into, it lays out the
    // rows that answer from all of them, as the single page Settings once was.
    val search = SettingsSearch(if (section == null) searchQuery else "", inPage = section != null)
    val searching = section == null && searchQuery.isNotBlank()
    fun shows(category: SettingsCategory) = section == category || searching
    val watchAvailable = remember { WatchInstaller.available(context) }

    // What is left after a keystroke is a different list, and the offset the
    // last one was scrolled to means nothing in it.
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    var isFirstSearchComposition by remember { mutableStateOf(true) }
    LaunchedEffect(searchQuery) {
        if (isFirstSearchComposition) {
            // Skip the initial composition — on Activity recreation, and on
            // coming back from a page opened here: rememberSaveable already
            // restored the scroll position and the query it belongs to.
            isFirstSearchComposition = false
        } else {
            isFirstSearchComposition = false
            scrollState.scrollTo(0)
        }
    }

    // Ported from Mochy-Music SearchDesign.kt rememberScrollCollapseProgress + SubSettingsScaffold.kt:
    // Latch-and-settle collapse (24dp enter / 6dp exit, 620ms CubicBezier(0.22, 1, 0.36, 1))
    val density = LocalDensity.current
    val enterPx = with(density) { 24.dp.toPx() }
    val exitPx = with(density) { 6.dp.toPx() }
    val collapseLatch = remember(scrollState) { booleanArrayOf(false) }
    val isHeaderCollapsed by remember(scrollState, enterPx, exitPx) {
        derivedStateOf {
            val offset = scrollState.value.toFloat()
            val next = when {
                offset > enterPx -> true
                offset < exitPx -> false
                else -> collapseLatch[0]
            }
            collapseLatch[0] = next
            next
        }
    }
    val mochyCollapse by animateFloatAsState(
        targetValue = if (isHeaderCollapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 620, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "mochySettingsCollapse",
    )

    val scratchExpanded by SpotifyModState.scratchCardExpanded.collectAsStateWithLifecycle()
    val recapPullController = remember { MochyRecapPullController() }
    val atTopNow by remember(section, searching) {
        derivedStateOf { section == null && !searching && scrollState.value < 44 }
    }
    LaunchedEffect(atTopNow, scratchExpanded) {
        SpotifyModState.settingsAtTop.value = atTopNow || scratchExpanded
    }
    DisposableEffect(Unit) {
        onDispose {
            SpotifyModState.settingsAtTop.value = true
            SpotifyModState.scratchCardExpanded.value = false
        }
    }

    val pullToScratchConnection = remember(section, searching, scrollState, recapPullController) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (section == null && !searching && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                    if (available.y < 0f && recapPullController.pullDelta(available.y)) {
                        return androidx.compose.ui.geometry.Offset(0f, available.y)
                    }
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (section == null && !searching && scrollState.value == 0 &&
                    source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput &&
                    available.y > 0f
                ) {
                    if (recapPullController.pullDelta(available.y)) {
                        return androidx.compose.ui.geometry.Offset(0f, available.y)
                    }
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPreFling(
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                if (section == null && !searching) {
                    recapPullController.release()
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                if (section == null && !searching) {
                    recapPullController.release()
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    val layoutDir = LocalLayoutDirection.current
    val effectivePadding = if (section == null) {
        PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDir),
            end = contentPadding.calculateEndPadding(layoutDir),
            top = 0.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        )
    } else {
        contentPadding
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BerylPage),
    ) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.foundation.LocalOverscrollFactory provides null,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullToScratchConnection)
            .verticalScroll(scrollState, enabled = !scratchExpanded)
            .padding(effectivePadding),
    ) {
        if (section != null) {
            Spacer(Modifier.height(58.dp))
        }
        if (section == null) {
            var audioQualityExpanded by rememberSaveable { mutableStateOf(false) }
            val profileContext = LocalContext.current
            LaunchedEffect(Unit) { BerylProfile.load(profileContext) }
            var editingProfile by remember { mutableStateOf(false) }
            // The name picked here wins over any account's.
            val setupCardName = BerylProfile.name.ifBlank {
                auvalysAccount?.name?.takeIf { it.isNotBlank() }
                    ?: account?.name.orEmpty().ifBlank { tr("Listener", "Pendengar") }
            }
            if (editingProfile) {
                BerylProfileDialog(
                    shownName = setupCardName,
                    accountPhoto = account?.thumbnailUrl?.takeIf { signedIn },
                    onAccount = onAccountScrobbling,
                    onDismiss = { editingProfile = false },
                )
            }
            // Judul sejajar dengan tombol kembali yang melayang.
            Box(
                modifier = Modifier.statusBarsPadding().fillMaxWidth().height(64.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = tr("Settings", "Pengaturan"),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 82.dp),
                )
            }
            if (!searching) {
                BerylProfileRow(
                    name = setupCardName,
                    subtitle = account?.email?.takeIf { it.isNotBlank() }
                        ?: tr("Account and integrations", "Akun dan integrasi"),
                    imageUrl = BerylProfile.photo ?: account?.thumbnailUrl?.takeIf { signedIn },
                    onClick = { editingProfile = true },
                )
                Spacer(Modifier.height(14.dp))
            }
            // Single persistent Mochy SearchField — never unmounts while typing so focus/keyboard never drops!
            SettingsInlineSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(6.dp))

            if (searching) {
            SearchableSettingsGroup(search) {
                val accountTitle = stringResource(R.string.account_integrations)
                // What the row opens is the scrobbling screen, so the services it
                // signs into are worth typing at this field even though none of
                // them is named on the row itself.
                row(accountTitle, "scrobbling", "last.fm", "listenbrainz") {
                    val avatarUrl = account?.thumbnailUrl?.takeIf { signedIn }
                    SettingsRow(
                        icon = SfIcons.Person,
                        iconContent = avatarUrl?.let { url ->
                            {
                                var setAvBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(ICON_SIZE)
                                        .onGloballyPositioned { setAvBounds = it.boundsInRoot() }
                                        .clip(CircleShape)
                                        .clickable {
                                            setAvBounds?.let { r ->
                                                com.music.bitchord.ui.SpotifyModState.launchSharedImageTransition(
                                                    imageUrl = url,
                                                    left = r.left,
                                                    top = r.top,
                                                    width = r.width,
                                                    height = r.height,
                                                    isCircle = true,
                                                    title = account?.name ?: "Account",
                                                    subtitle = account?.email ?: "",
                                                    mode = "LIGHTBOX",
                                                )
                                            }
                                        },
                                )
                            }
                        },
                        title = accountTitle,
                        subtitle = account?.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                        onClick = onAccountScrobbling,
                    )
                }
            if (signedIn) {
                val isSearchId = com.music.bitchord.ui.AppLocale.isIndonesian()
                row(if (isSearchId) "Ganti akun" else "Switch account", "account", "profile", "channel", "switch") {
                    SettingsRow(
                        icon = Icons.Rounded.Person,
                        title = if (isSearchId) "Ganti akun" else "Switch account",
                        subtitle = account?.name?.takeIf { it.isNotBlank() }
                            ?: if (isSearchId) "Ganti atau tambah akun Google" else "Switch or add Google account",
                        onClick = onSwitchAccount,
                    )
                }
            }
                val listenTogetherTitle = stringResource(R.string.listen_together)
                val isLiveId = com.music.bitchord.ui.AppLocale.isIndonesian()
                row(listenTogetherTitle, "jam", "party", "sync", "friends", "auvalys") {
                    val room = auvalysRoom
                    val subtitle = when {
                        room != null -> if (isLiveId) "Di ruang · ${room.code} (${room.members.size} mendengarkan)" else "In room · ${room.code} (${room.members.size} listening)"
                        auvalysConn == "ONLINE" && auvalysOnline > 0 -> "Beryl Live · $auvalysOnline online"
                        else -> "Beryl Live"
                    }
                    SettingsRow(
                        icon = SfIcons.Groups,
                        title = listenTogetherTitle,
                        subtitle = subtitle,
                        badge = room?.members?.size?.takeIf { it > 1 }?.toString(),
                        onClick = {
                            com.music.bitchord.ui.screens.settings.MochySettingsTransition.clear()
                            onListenTogether()
                        },
                    )
                }
            }

            // The row that used to sit at the top of this group was called
            // "Lossless / HQ Audio" and toggled `SourceRegistry.setModuleEnabled` —
            // it switched the *module source* on and off, not lossless. Sources
            // above lists that as the module's own row now. Lossless itself is no
            // longer a setting at all — see
            // [SourceResolver.requestForNow][com.music.bitchord.data.sources.SourceResolver.requestForNow].
            SearchableSettingsGroup(search, header = stringResource(R.string.audio_quality)) {
                val sourceTitle = stringResource(R.string.source)
                val sourceSubtitle = stringResource(R.string.sources_subtitle)
                row(sourceTitle, sourceSubtitle, "addon", "lossless") {
                    SettingsRow(
                        icon = SfIcons.Extension,
                        title = sourceTitle,
                        subtitle = sourceSubtitle,
                        onClick = onSources,
                    )
                }
                // One line on purpose: it qualifies the row above rather than
                // being a setting of its own, so it reads as part of Sources.
                val directSourceTitle = stringResource(R.string.direct_source_stream)
                // Drawn like the animated-cover cellular line: no icon, no divider.
                row(directSourceTitle, "addon", "direct", "prefetch", "read-ahead", divided = false) {
                    // Off for the length of a party: holding every fetch until a
                    // track is about to play would leave this phone behind the
                    // others at each sync — see [DirectSourceGate.isActive].
                    SettingsSubRow(
                        title = directSourceTitle,
                        checked = directSourceStream && !party.inParty,
                        onCheckedChange = AppSettings::setDirectSourceStream,
                        subtitle = stringResource(R.string.direct_source_stream_in_party).takeIf { party.inParty },
                        enabled = !party.inParty,
                    )
                }
                val onWifiTitle = stringResource(R.string.on_wifi)
                row(onWifiTitle, "wi-fi", "streaming quality") {
                    SettingsRow(
                        icon = SfIcons.Wifi,
                        title = onWifiTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == false },
                        value = wifiQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_WIFI) },
                    )
                }
                val onMobileDataTitle = stringResource(R.string.on_mobile_data)
                row(onMobileDataTitle, "cellular", "streaming quality") {
                    SettingsRow(
                        icon = SfIcons.SignalCellularAlt,
                        title = onMobileDataTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == true },
                        value = cellularQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_CELLULAR) },
                    )
                }
                // Sits with the quality ceilings rather than with Playback: it
                // decides which version of a track gets fetched, the same question
                // the two rows above answer, and not how one is played back.
                //
                // Greyed rather than hidden where the device can't decode E-AC-3.
                // A missing row reads as a feature the app doesn't have; a disabled
                // one with a reason under it is the difference between "BitChord
                // has no Atmos" and "this phone has no Dolby decoder", and only the
                // second is true. The stored preference is left untouched either
                // way — see [AppSettings.dolbyAtmos].
                val dolbyAtmosTitle = stringResource(R.string.dolby_atmos)
                row(dolbyAtmosTitle, "surround", "e-ac-3") {
                    BypassedByBitPerfect(bitPerfectReady) {
                        SettingsRow(
                            iconPainter = painterResource(R.drawable.ic_dolby_atmos),
                            title = dolbyAtmosTitle,
                            subtitle = stringResource(
                                if (dolbyAtmosSupported) {
                                    R.string.dolby_atmos_subtitle
                                } else {
                                    R.string.dolby_atmos_unavailable
                                },
                            ),
                            enabled = dolbyAtmosSupported,
                            trailing = {
                                IosSwitch(
                                    checked = dolbyAtmos && dolbyAtmosSupported,
                                    onCheckedChange = AppSettings::setDolbyAtmos,
                                    enabled = dolbyAtmosSupported,
                                )
                            },
                            onClick = { AppSettings.setDolbyAtmos(!dolbyAtmos) },
                        )
                    }
                }
            }

            } // end if (searching)

            // Authentic Mochy-Music Settings Layout (MochySettingsScreen.kt + SettingsGridView.kt)
            if (!searching) {
                SettingsCategoryList(
                    watchAvailable = watchAvailable,
                    onWearOs = onWearOs,
                    onOpen = onOpenSection,
                    onAccountScrobbling = onAccountScrobbling,
                    onListenTogether = onListenTogether,
                    audioQualityExpanded = audioQualityExpanded,
                    onToggleAudioQuality = { audioQualityExpanded = !audioQualityExpanded },
                    audioQualityContent = {
                        AnimatedVisibility(
                            visible = audioQualityExpanded,
                            enter = expandVertically(tween(340, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) +
                                fadeIn(tween(260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))),
                            exit = shrinkVertically(tween(260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) +
                                fadeOut(tween(180)),
                        ) {
                            val isAudioQDark = MaterialTheme.colorScheme.background.let {
                                it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .clip(com.music.bitchord.ui.screens.settings.MochyGroupedCardShape)
                                    .background(if (isAudioQDark) Color(0xFF171718) else Color(0xFFF2F2F7))
                                    .border(0.6.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = if (isAudioQDark) 0.06f else 0.08f), com.music.bitchord.ui.screens.settings.MochyGroupedCardShape),
                            ) {
                                SettingsRow(
                                    icon = SfIcons.Wifi,
                                    title = stringResource(R.string.on_wifi),
                                    badge = stringResource(R.string.in_use).takeIf { metered == false },
                                    value = wifiQuality.localizedLabel(),
                                    onClick = {
                                        com.music.bitchord.ui.screens.settings.MochySettingsTransition.clear()
                                        onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_WIFI)
                                    },
                                )
                                RowDivider()
                                SettingsRow(
                                    icon = SfIcons.SignalCellularAlt,
                                    title = stringResource(R.string.on_mobile_data),
                                    badge = stringResource(R.string.in_use).takeIf { metered == true },
                                    value = cellularQuality.localizedLabel(),
                                    onClick = {
                                        com.music.bitchord.ui.screens.settings.MochySettingsTransition.clear()
                                        onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_CELLULAR)
                                    },
                                )
                                RowDivider()
                                SettingsRow(
                                    icon = SfIcons.Extension,
                                    title = stringResource(R.string.source),
                                    subtitle = stringResource(R.string.sources_subtitle),
                                    onClick = {
                                        com.music.bitchord.ui.screens.settings.MochySettingsTransition.clear()
                                        onSources()
                                    },
                                )
                                RowDivider()
                                SettingsRow(
                                    icon = SfIcons.GraphicEq,
                                    title = tr("Audio Lab & FX", "Audio Lab & Efek"),
                                    subtitle = tr("EQ, Dolby Atmos & Spatial Audio", "EQ, Dolby Atmos & Audio Spasial"),
                                    onClick = {
                                        com.music.bitchord.ui.SpotifyModState.audioLabStartPage.value = 3
                                        com.music.bitchord.ui.SpotifyModState.showAudioLabModal.value = true
                                    },
                                )
                            }
                        }
                    },
                )
                Spacer(Modifier.height(28.dp))
            }
        }

        // Its own group rather than rows bolted onto the two above, because a
        // download is not a third kind of connection. The ceilings answer "what
        // does this minute cost"; these answer "what am I keeping, and when may
        // it be fetched" — and those two questions only make sense read
        // together, which is what puts them side by side here.
        if (shows(SettingsCategory.DOWNLOADS)) SearchableSettingsGroup(search, header = stringResource(R.string.downloads)) {
            val downloadQualityTitle = stringResource(R.string.download_quality)
            row(downloadQualityTitle, "offline", "lossless") {
                SettingsRow(
                    icon = SfIcons.Download,
                    title = downloadQualityTitle,
                    subtitle = stringResource(R.string.download_quality_subtitle, downloadQuality.perTrack),
                    value = downloadQuality.localizedLabel(),
                    onClick = { onOpenChoice(SettingsChoiceKind.DOWNLOAD_QUALITY) },
                )
            }
            // Reads as part of Download quality above it, not as a setting
            // of its own — same treatment as Play animated cover over
            // cellular gets under Animated cover art.
            val downloadWifiOnlyTitle = stringResource(R.string.download_wifi_only)
            row(downloadWifiOnlyTitle, "wi-fi", "cellular", divided = false) {
                SettingsSubRow(
                    title = downloadWifiOnlyTitle,
                    checked = wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                    badge = stringResource(R.string.blocking).takeIf { wifiOnlyDownloads && metered == true },
                )
            }
            val exportDownloadsTitle = stringResource(R.string.export_compatible_downloads)
            row(exportDownloadsTitle, "music folder") {
                SettingsSubRow(
                    title = exportDownloadsTitle,
                    checked = exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                    subtitle = "Music/Beryl".takeIf { exportDownloads },
                )
            }
            val syncPlaylistsTitle = stringResource(R.string.sync_downloaded_playlists)
            row(syncPlaylistsTitle, "playlist", "new songs", "background", "automatic") {
                SettingsSubRow(
                    title = syncPlaylistsTitle,
                    checked = syncDownloadedPlaylists,
                    onCheckedChange = AppSettings::setSyncDownloadedPlaylists,
                    subtitle = stringResource(R.string.sync_downloaded_playlists_subtitle),
                )
            }
            val downloadLikedTitle = stringResource(R.string.download_liked_songs)
            row(downloadLikedTitle, "liked", "favorites", "offline", "automatic") {
                SettingsSubRow(
                    title = downloadLikedTitle,
                    checked = downloadLikedSongs,
                    onCheckedChange = AppSettings::setDownloadLikedSongs,
                    subtitle = stringResource(R.string.download_liked_songs_subtitle),
                )
            }
        }

        if (shows(SettingsCategory.PLAYBACK)) {
            MochyAudioLabSection()
        }
        if (shows(SettingsCategory.PLAYBACK)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.playback),
            footer = stringResource(R.string.bit_perfect_bypassed_footer).takeIf { bitPerfectReady },
        ) {
            val outputPrecisionTitle = stringResource(R.string.output_precision)
            row(outputPrecisionTitle, "pcm", "bit depth", "sample rate", "dac") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = outputPrecisionTitle,
                    subtitle = buildString {
                        append(outputStatus.sink)
                        append(" · ")
                        append(outputStatus.deviceName)
                        (outputStatus.actualSampleRateHz ?: outputStatus.sampleRatesHz.firstOrNull())
                            ?.let { append(" · ${it / 1000.0} kHz") }
                        append(" · ")
                        append(AudioOutputStatus.encodingLabel(outputStatus))
                    },
                )
                SegmentedControl(
                    options = OutputPcmMode.entries.map(OutputPcmMode::label),
                    selectedIndex = OutputPcmMode.entries.indexOf(outputPcmMode),
                    onSelect = { AppSettings.setOutputPcmMode(OutputPcmMode.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val preferUsbDacTitle = stringResource(R.string.prefer_usb_dac)
            row(preferUsbDacTitle, "headphone", "output") {
                SettingsSubRow(
                    title = preferUsbDacTitle,
                    checked = preferUsbDac,
                    onCheckedChange = AppSettings::setPreferUsbDac,
                    badge = stringResource(R.string.connected).takeIf { outputStatus.isUsb },
                )
            }
            val bitPerfectTitle = stringResource(R.string.bit_perfect_output)
            row(bitPerfectTitle, "usb", "dac", "exclusive", "hi-res", "bitperfect") {
                // The mode and the device it names can both be long, so they
                // go under the title rather than beside it, where they left
                // the title and status no room.
                SettingsRow(
                    icon = SfIcons.Usb,
                    title = bitPerfectTitle,
                    subtitleContent = {
                        Column {
                            Text(
                                text = bitPerfectSubtitle(bitPerfectMode, bitPerfectStatus),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = bitPerfectMode.localizedLabel(),
                                modifier = Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = { onOpenChoice(SettingsChoiceKind.BIT_PERFECT) },
                )
            }
            // The DAC's own attenuator: the only volume direct USB has, since
            // nothing upstream may scale a sample. It and the row after it
            // belong to Bit-perfect output, so neither is divided from it.
            dacVolume?.let { volume ->
                val dacVolumeTitle = stringResource(R.string.dac_volume)
                row(dacVolumeTitle, "volume", "usb", "dac", divided = false) {
                    SliderRow(
                        icon = SfIcons.VolumeUp,
                        title = dacVolumeTitle,
                        subtitle = stringResource(R.string.dac_volume_subtitle),
                        value = "%.1f dB".format(volume.currentDb),
                        sliderValue = volume.currentDb.toFloat(),
                        onSliderValue = { BitPerfectOutput.setHardwareVolume(it.toDouble()) },
                        valueRange = volume.minDb.toFloat()..volume.maxDb.toFloat(),
                        steps = 0,
                    )
                }
            }
            if (bitPerfectMode == BitPerfectMode.USB_DIRECT) {
                val fixedVolumeTitle = stringResource(R.string.usb_allow_fixed_volume)
                row(fixedVolumeTitle, "volume", "usb", "dac", divided = false) {
                    SettingsSubRow(
                        title = fixedVolumeTitle,
                        subtitle = stringResource(R.string.usb_allow_fixed_volume_subtitle),
                        checked = usbAllowFixedVolume,
                        onCheckedChange = { on ->
                            if (on) onConfirmFixedVolume() else AppSettings.setUsbAllowFixedVolume(false)
                        },
                    )
                }
            }
            if (bitPerfectMode != BitPerfectMode.OFF && bitPerfectMode.isSupported) {
                val convertTitle = stringResource(R.string.convert_for_limited_dac)
                row(convertTitle, "convert", "resample", "usb", "dac", "bitperfect", divided = false) {
                    SettingsSubRow(
                        title = convertTitle,
                        subtitle = stringResource(R.string.convert_for_limited_dac_subtitle),
                        checked = convertForLimitedDac,
                        onCheckedChange = AppSettings::setConvertForLimitedDac,
                    )
                }
            }
            val loudnessTitle = stringResource(R.string.loudness_normalization)
            row(loudnessTitle, "loudness", "volume", "normalize", "replaygain", "lufs") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.VolumeUp,
                        title = loudnessTitle,
                        subtitle = stringResource(R.string.loudness_normalization_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = loudnessNormalization,
                                onCheckedChange = AppSettings::setLoudnessNormalization,
                            )
                        },
                        onClick = { AppSettings.setLoudnessNormalization(!loudnessNormalization) },
                    )
                }
            }
            val loudnessSpeakerTitle = stringResource(R.string.loudness_off_on_speaker)
            row(loudnessSpeakerTitle, "loudness", "speaker", "normalize") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsSubRow(
                        title = loudnessSpeakerTitle,
                        checked = loudnessOffOnSpeaker,
                        onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                    )
                }
            }
            // Crossfade & Automix are now unified inside Mochy Audio Lab -> Transition.
            // The weights Automix analyses with live outside the APK (see
            // AutomixModels): switching Automix on fetches them by itself,
            // and this row lets them be fetched ahead of time, retried after
            // a failure, or removed to free the space.
            val karaokeTitle = stringResource(R.string.karaoke_setting)
            row(karaokeTitle, "karaoke", "vocal", "stems", "mic", "sing", "vokal") {
                val karaokeFeature by AppSettings.karaokeFeature.collectAsStateWithLifecycle()
                val karaokeUnsupported by com.music.bitchord.playback.karaoke.KaraokeDevice.unsupported.collectAsStateWithLifecycle()
                val karaokeVocalsOnly by com.music.bitchord.playback.karaoke.KaraokeDevice.vocalsOnly.collectAsStateWithLifecycle()
                val karaokeShortfalls by com.music.bitchord.playback.karaoke.KaraokeDevice.shortfalls.collectAsStateWithLifecycle()
                val setKaraoke: (Boolean) -> Unit = { on ->
                    if (on) KaraokeAlert.asking = true else AppSettings.setKaraokeFeature(false)
                }
                SettingsRow(
                    icon = SfIcons.MusicMicrophone,
                    title = karaokeTitle,
                    badge = stringResource(R.string.beta),
                    subtitle = when {
                        karaokeUnsupported -> stringResource(R.string.karaoke_setting_unsupported)
                        automixModels is AutomixModels.State.Downloading -> {
                            val pct = ((automixModels as AutomixModels.State.Downloading).fraction * 100).toInt()
                            if (com.music.bitchord.ui.AppLocale.isIndonesian()) "Mengunduh model Karaoke... $pct%" else "Downloading Karaoke model... $pct%"
                        }
                        karaokeVocalsOnly -> stringResource(R.string.karaoke_setting_vocals_only)
                        else -> stringResource(R.string.karaoke_setting_subtitle)
                    },
                    subtitleContent = if (!karaokeUnsupported && karaokeVocalsOnly && karaokeShortfalls.isNotEmpty()) {
                        {
                            Column {
                                Text(
                                    text = stringResource(R.string.karaoke_setting_vocals_only),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                for (shortfall in karaokeShortfalls) {
                                    Text(
                                        text = "• " + karaokeShortfallText(shortfall),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        null
                    },
                    trailing = { IosSwitch(checked = karaokeFeature, onCheckedChange = setKaraoke) },
                    onClick = { setKaraoke(!karaokeFeature) },
                )
            }
            run {
                val canTryStems by com.music.bitchord.playback.karaoke.KaraokeDevice.canTryStems.collectAsStateWithLifecycle()
                val karaokeFeature by AppSettings.karaokeFeature.collectAsStateWithLifecycle()
                val karaokeUnsupported by com.music.bitchord.playback.karaoke.KaraokeDevice.unsupported.collectAsStateWithLifecycle()
                val preferFastVocals by com.music.bitchord.playback.karaoke.KaraokeDevice.preferFastVocals.collectAsStateWithLifecycle()
                if (canTryStems && karaokeFeature && !karaokeUnsupported) {
                    val fastKaraokeTitle = if (com.music.bitchord.ui.AppLocale.isIndonesian()) {
                        "Mode Karaoke cepat (vokal saja)"
                    } else {
                        "Fast Karaoke mode (vocals only)"
                    }
                    row(fastKaraokeTitle, "karaoke", "fast", "cepat", "vocal", "vokal", "ringan", divided = false) {
                        SettingsSubRow(
                            title = fastKaraokeTitle,
                            subtitle = if (com.music.bitchord.ui.AppLocale.isIndonesian()) {
                                "Pakai model ringan ~9 MB (±0,3 dtk/segmen) daripada SCNet 4-stem (~27 MB)"
                            } else {
                                "Use lightweight ~9 MB model (~0.3s/segment) instead of 4-stem SCNet (~27 MB)"
                            },
                            checked = preferFastVocals,
                            onCheckedChange = com.music.bitchord.playback.karaoke.KaraokeDevice::setPreferFastVocals,
                        )
                    }
                }
            }
            val automixModelTitle = stringResource(R.string.automix_model)
            row(automixModelTitle, "automix", "model", "download", "storage", "free space") {
                val modelMb = (AutomixModels.totalBytes / 1_000_000).toInt()
                when (val model = automixModels) {
                    is AutomixModels.State.Downloading -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitle = stringResource(
                            R.string.automix_models_downloading,
                            modelMb,
                            (model.fraction * 100).toInt(),
                        ),
                    )
                    // The action sits under the description rather than on the
                    // right, where it squeezed the title and the text.
                    AutomixModels.State.Failed -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_models_failed),
                                stringResource(R.string.retry),
                            )
                        },
                        onClick = AutomixModels::download,
                        trailing = {},
                    )
                    AutomixModels.State.Ready -> SettingsRow(
                        icon = SfIcons.Downloaded,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_model_ready, modelMb),
                                stringResource(R.string.delete),
                                actionColor = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = { confirmDeleteAutomixModel = true },
                        trailing = {},
                    )
                    AutomixModels.State.Missing -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_model_missing),
                                stringResource(R.string.automix_model_download, modelMb),
                            )
                        },
                        onClick = AutomixModels::download,
                        trailing = {},
                    )
                }
            }
            val automixPerformanceTitle = stringResource(R.string.automix_performance)
            row(automixPerformanceTitle, "cpu", "battery") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = automixPerformanceTitle,
                        subtitle = stringResource(R.string.automix_performance_subtitle),
                        value = automixPerformance.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUTOMIX_PERFORMANCE) },
                    )
                }
            }
            // Spatial Audio & Equalizer are now unified inside Mochy Audio Lab.
        }

        val isSettingsDark = MaterialTheme.colorScheme.background.let {
            it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
        }
        val isSettingsId = remember {
            val tag = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: Locale.getDefault().language
            tag.equals("id", ignoreCase = true) || tag.equals("in", ignoreCase = true)
        }
        var appPlayerStyleExpanded by rememberSaveable { mutableStateOf(false) }
        var appThemeExpanded by rememberSaveable { mutableStateOf(false) }
        var appFontsExpanded by rememberSaveable { mutableStateOf(false) }
        var appGlassExpanded by rememberSaveable { mutableStateOf(false) }
        var appDisplayExpanded by rememberSaveable { mutableStateOf(false) }
        var appModExpanded by rememberSaveable { mutableStateOf(false) }
        val inAppearancePage = section == SettingsCategory.APPEARANCE && !searching

        if (inAppearancePage) {
            val activePlayerStyle by SpotifyModState.mediaPlayerStyle.collectAsStateWithLifecycle()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(com.music.bitchord.ui.screens.settings.MochySettingsGridGap),
            ) {
                // Row 1 — Hero wide card: Media Player Style
                com.music.bitchord.ui.screens.settings.MochyAppearanceBentoCard(
                    title = if (isSettingsId) "Gaya Pemutar Media" else "Media Player Style",
                    subtitle = if (isSettingsId) "Ketuk untuk pilih atau buka karusel live" else "Tap to pick or launch live carousel",
                    badge = activePlayerStyle.label,
                    icon = SfIcons.GraphicEq,
                    selected = appPlayerStyleExpanded,
                    height = 126.dp,
                    onClick = { appPlayerStyleExpanded = !appPlayerStyleExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    artwork = { com.music.bitchord.ui.screens.settings.MochyAudioQualityArtwork() },
                )
                AnimatedVisibility(
                    visible = appPlayerStyleExpanded,
                    enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
                    exit = shrinkVertically(tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
                ) {
                    val containerBg = if (isSettingsDark) Color(0xFF141418) else MaterialTheme.colorScheme.surfaceVariant
                    val rowBg = if (isSettingsDark) Color(0xFF1E1E24) else MaterialTheme.colorScheme.background
                    val selBg = if (isSettingsDark) Color.White else Color.Black
                    val selFg = if (isSettingsDark) Color.Black else Color.White
                    val unselFg = MaterialTheme.colorScheme.onSurface
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(containerBg)
                            .border(0.8.dp, unselFg.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.music.bitchord.ui.MediaPlayerStyle.entries.forEach { styleOpt ->
                            val selected = styleOpt == activePlayerStyle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) selBg else rowBg)
                                    .clickable {
                                        SpotifyModState.mediaPlayerStyle.value = styleOpt
                                        SpotifyModPrefs.saveAll()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = styleOpt.label,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) selFg else unselFg,
                                        )
                                        Text(
                                            text = if (styleOpt.isMochy) "BERYL" else "DEFAULT",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) selBg else unselFg.copy(alpha = 0.78f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (selected) selFg.copy(alpha = 0.85f) else unselFg.copy(alpha = 0.10f))
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                        )
                                    }
                                    Text(
                                        text = styleOpt.subtitle,
                                        fontSize = 12.sp,
                                        color = if (selected) selFg.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = SfIcons.Check,
                                        contentDescription = "Selected",
                                        tint = selFg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSettingsDark) Color(0xFF25252E) else MaterialTheme.colorScheme.background)
                                .border(0.7.dp, unselFg.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                .clickable {
                                    SpotifyModState.openSelectorLockMode.value = false
                                    SpotifyModState.openNowPlayingTrigger.value = System.currentTimeMillis()
                                    SpotifyModState.playerStyleSelectorOpen.value = true
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = unselFg,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSettingsId) "Buka Karusel Gaya Live (Tahan Pemutar)" else "Open Live Style Carousel (Hold Player)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = unselFg,
                            )
                        }
                    }
                }

                // Row 2 — Asymmetric 2-column pair: Motion & Overlays
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(com.music.bitchord.ui.screens.settings.MochySettingsGridGap),
                ) {
                    com.music.bitchord.ui.screens.settings.MochyAppearanceBentoCard(
                        title = if (isSettingsId) "Gerak & Overlay" else "Motion",
                        subtitle = if (isSettingsId) "Transisi & lirik" else "Scale & overlays",
                        icon = Icons.Rounded.Tune,
                        selected = appModExpanded,
                        height = 110.dp,
                        onClick = {
                            val next = !appModExpanded
                            appModExpanded = next
                        },
                        modifier = Modifier.weight(1f),
                        artwork = { com.music.bitchord.ui.screens.settings.MochyPerformanceArtwork() },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = shows(SettingsCategory.APPEARANCE) && (!inAppearancePage || appModExpanded),
            enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
        SearchableSettingsGroup(search, header = if (isSettingsId) "Gerakan & Overlay" else "Motion & Overlays") {
            val modCtx = LocalContext.current
            val modUiScale by SpotifyModState.globalUiScale.collectAsStateWithLifecycle()
            val modNavLabels by SpotifyModState.navbarShowLabels.collectAsStateWithLifecycle()
            val modAnimOn by SpotifyModState.animationsEnabled.collectAsStateWithLifecycle()
            val modElementBlur by SpotifyModState.elementBlurEnabled.collectAsStateWithLifecycle()
            val modFloatLyrics by SpotifyModState.floatingLyricsEnabled.collectAsStateWithLifecycle()
            val modHyperIsland by SpotifyModState.dynamicIslandLyricsEnabled.collectAsStateWithLifecycle()
            val predictiveBackOn by com.music.bitchord.ui.SpotifyModState.predictiveBackEnabled.collectAsStateWithLifecycle()
            row(if (isSettingsId) "Skala UI" else "UI Scale", "density", "size", "mod") {
                SettingsRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = if (isSettingsId) "Skala UI" else "UI Scale",
                    subtitle = if (isSettingsId) "Skala antarmuka global di semua layar" else "Global interface scale across screens",
                    value = "${(modUiScale * 100).roundToInt()}%",
                )
                Slider(
                    value = modUiScale,
                    onValueChange = { SpotifyModState.globalUiScale.value = it },
                    onValueChangeFinished = { SpotifyModPrefs.saveAll() },
                    valueRange = 0.85f..1.20f,
                    modifier = Modifier.padding(horizontal = ROW_INSET),
                )
            }
            row(if (isSettingsId) "Label Navigasi" else "Navbar Labels", "bottom bar", "tabs", "mod") {
                SettingsRow(
                    icon = Icons.Rounded.Apps,
                    title = if (isSettingsId) "Label Navigasi" else "Navbar Labels",
                    subtitle = if (isSettingsId) "Tampilkan teks di bawah ikon navigasi" else "Show text labels under bottom navigation icons",
                    trailing = {
                        IosSwitch(
                            checked = modNavLabels,
                            onCheckedChange = { SpotifyModState.navbarShowLabels.value = it; SpotifyModPrefs.saveAll() },
                        )
                    },
                    onClick = { SpotifyModState.navbarShowLabels.value = !modNavLabels; SpotifyModPrefs.saveAll() },
                )
            }
            row(if (isSettingsId) "Animasi Gerak" else "Motion Animations", "transitions", "mod") {
                SettingsRow(
                    icon = Icons.Rounded.Animation,
                    title = if (isSettingsId) "Animasi Gerak" else "Motion Animations",
                    subtitle = if (isSettingsId) "Aktifkan transisi halus dan gerak interaktif" else "Enable fluid transitions and interactive motion",
                    trailing = {
                        IosSwitch(
                            checked = modAnimOn,
                            onCheckedChange = { SpotifyModState.animationsEnabled.value = it; SpotifyModPrefs.saveAll() },
                        )
                    },
                    onClick = { SpotifyModState.animationsEnabled.value = !modAnimOn; SpotifyModPrefs.saveAll() },
                )
            }
            if (modAnimOn) {
                row(if (isSettingsId) "Blur Transisi" else "Transition Blur", "blur", "glass", "mod") {
                    SettingsRow(
                        icon = Icons.Rounded.BlurOn,
                        title = if (isSettingsId) "Blur Transisi" else "Transition Blur",
                        subtitle = if (isSettingsId) "Blur halus dinamis saat berpindah layar" else "Soft dynamic blur during screen transitions",
                        trailing = {
                            IosSwitch(
                                checked = modElementBlur,
                                onCheckedChange = { SpotifyModState.elementBlurEnabled.value = it; SpotifyModPrefs.saveAll() },
                            )
                        },
                        onClick = { SpotifyModState.elementBlurEnabled.value = !modElementBlur; SpotifyModPrefs.saveAll() },
                    )
                }
            }
            val sparkOnHome by SparkStreakStore.showStreakOnHome.collectAsStateWithLifecycle()
            row(tr("Streak on Home", "Streak di Beranda"), "spark", "streak", "home") {
                SettingsRow(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = tr("Streak on Home", "Streak di Beranda"),
                    subtitle = tr("Show your daily listening streak card on Home", "Tampilkan kartu streak harian di Beranda"),
                    trailing = {
                        IosSwitch(
                            checked = sparkOnHome,
                            onCheckedChange = { SparkStreakStore.setShowStreakOnHome(modCtx, it) },
                        )
                    },
                    onClick = { SparkStreakStore.setShowStreakOnHome(modCtx, !sparkOnHome) },
                )
            }
            row(if (isSettingsId) "Gestur Kembali Prediktif" else "Predictive Back Gesture", "predictive", "gesture", "back") {
                SettingsRow(
                    icon = Icons.Rounded.Animation,
                    title = if (isSettingsId) "Gestur Kembali Prediktif" else "Predictive Back Gesture",
                    subtitle = if (isSettingsId) "Matikan untuk menonaktifkan animasi kembali sistem Android" else "Disable to turn off Android's system predictive back animation",
                    trailing = {
                        IosSwitch(
                            checked = predictiveBackOn,
                            onCheckedChange = {
                                com.music.bitchord.ui.SpotifyModState.predictiveBackEnabled.value = it
                                com.music.bitchord.data.settings.SpotifyModPrefs.saveAll()
                            },
                        )
                    },
                    onClick = {
                        val next = !predictiveBackOn
                        com.music.bitchord.ui.SpotifyModState.predictiveBackEnabled.value = next
                        com.music.bitchord.data.settings.SpotifyModPrefs.saveAll()
                    },
                )
            }
            row(tr("Hyper Island Live Lyrics", "Lirik di Hyper Island"), "xiaomi", "dynamic island", "overlay", "mod") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = tr("Hyper Island Live Lyrics", "Lirik di Hyper Island"),
                    subtitle = if (isSettingsId) "Tampilkan lirik sinkron di HyperOS / status island" else "Show synced lyrics on HyperOS / status island",
                    trailing = {
                        IosSwitch(
                            checked = modHyperIsland,
                            onCheckedChange = {
                                SpotifyModState.dynamicIslandLyricsEnabled.value = it
                                SpotifyModPrefs.saveAll()
                                if (!it) com.music.bitchord.floating.XiaomiHyperIslandLyrics.cancel(modCtx)
                            },
                        )
                    },
                    onClick = {
                        val next = !modHyperIsland
                        SpotifyModState.dynamicIslandLyricsEnabled.value = next
                        SpotifyModPrefs.saveAll()
                        if (!next) com.music.bitchord.floating.XiaomiHyperIslandLyrics.cancel(modCtx)
                    },
                )
            }
            row(if (isSettingsId) "Lirik Mengambang" else "Floating Lyrics Overlay", "window", "lyrics", "mod") {
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.Notes,
                    title = if (isSettingsId) "Lirik Mengambang" else "Floating Lyrics Overlay",
                    subtitle = if (isSettingsId) "Pil sampul & balon lirik mengambang di atas aplikasi lain" else "Floating cover pill & speech-bubble lyrics over other apps",
                    trailing = {
                        IosSwitch(
                            checked = modFloatLyrics,
                            onCheckedChange = { on ->
                                if (on && !com.music.bitchord.floating.SpotifyFloatingLyricsManager.canDrawOverlays(modCtx)) {
                                    com.music.bitchord.floating.SpotifyFloatingLyricsManager.requestOverlayPermission(modCtx)
                                } else {
                                    SpotifyModState.floatingLyricsEnabled.value = on
                                    SpotifyModPrefs.saveAll()
                                    com.music.bitchord.floating.SpotifyFloatingLyricsManager.syncState(modCtx)
                                }
                            },
                        )
                    },
                    onClick = {
                        val next = !modFloatLyrics
                        if (next && !com.music.bitchord.floating.SpotifyFloatingLyricsManager.canDrawOverlays(modCtx)) {
                            com.music.bitchord.floating.SpotifyFloatingLyricsManager.requestOverlayPermission(modCtx)
                        } else {
                            SpotifyModState.floatingLyricsEnabled.value = next
                            SpotifyModPrefs.saveAll()
                            com.music.bitchord.floating.SpotifyFloatingLyricsManager.syncState(modCtx)
                        }
                    },
                )
            }
            row(if (isSettingsId) "Alat Studio & Poster" else "Poster Maker & Lyrics Chords", "studio", "poster", "chords", "mod") {
                SettingsRow(
                    icon = Icons.Rounded.Draw,
                    title = if (isSettingsId) "Alat Studio & Poster Lanjutan" else "Advanced Studio & Poster Tools",
                    subtitle = if (isSettingsId) "Buka Poster Maker, Chord & penyetelan Overlay" else "Open Poster Maker, Chords & Overlay tuning",
                    onClick = { SpotifyModOverlays.openStudio(0) },
                )
            }
        }
        }
        if (inAppearancePage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(com.music.bitchord.ui.screens.settings.MochySettingsGridGap),
            ) {
                com.music.bitchord.ui.screens.settings.MochyAppearanceBentoCard(
                    title = if (isSettingsId) "Tema" else "Theme",
                    badge = theme.localizedLabel(),
                    icon = Icons.Rounded.Brightness4,
                    selected = appThemeExpanded,
                    height = 112.dp,
                    onClick = {
                        val next = !appThemeExpanded
                        appThemeExpanded = next
                        if (next) appFontsExpanded = false
                    },
                    modifier = Modifier.weight(1f),
                    artwork = { com.music.bitchord.ui.screens.settings.MochyAppearanceArtwork() },
                )
                com.music.bitchord.ui.screens.settings.MochyAppearanceBentoCard(
                    title = if (isSettingsId) "Font" else "Fonts",
                    badge = appFont.localizedLabel(),
                    icon = SfIcons.Font,
                    selected = appFontsExpanded,
                    height = 112.dp,
                    onClick = {
                        val next = !appFontsExpanded
                        appFontsExpanded = next
                        if (next) appThemeExpanded = false
                    },
                    modifier = Modifier.weight(1f),
                    artwork = { com.music.bitchord.ui.screens.settings.MochyCubeArtwork() },
                )
            }
        }
        AnimatedVisibility(
            visible = shows(SettingsCategory.APPEARANCE) && (!inAppearancePage || appThemeExpanded),
            enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
        SearchableSettingsGroup(search, header = if (isSettingsId) "Tema" else "Theme") {
            val themeTitle = stringResource(R.string.theme)
            row(themeTitle, "dark mode", "light mode", "system") {
                SettingsRow(icon = Icons.Rounded.Brightness4, title = themeTitle)
                SegmentedControl(
                    options = ThemeMode.entries.map { it.localizedLabel() },
                    selectedIndex = ThemeMode.entries.indexOf(theme),
                    onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
        }
        }

        AnimatedVisibility(
            visible = shows(SettingsCategory.APPEARANCE) && (!inAppearancePage || appFontsExpanded),
            enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
        SearchableSettingsGroup(search, header = if (isSettingsId) "Font" else "Fonts") {
            val fontTitle = stringResource(R.string.font)
            row(fontTitle, "typeface", "sf pro", "legacy") {
                SettingsRow(
                    icon = SfIcons.Font,
                    title = fontTitle,
                    subtitle = appFont.description(),
                    value = appFont.localizedLabel(),
                    onClick = { onOpenChoice(SettingsChoiceKind.FONT) },
                )
            }
            val iosFontIdx by SparkStreakStore.iosFontStyle.collectAsStateWithLifecycle()
            val iosFontLabel = SparkStreakStore.IOS_FONT_LABELS.getOrElse(iosFontIdx) { "SF Pro Display" }
            row(if (isSettingsId) "Font Sistem iOS" else "iOS system font", "font", "sf pro", "new york", "rounded", "ios") {
                SettingsRow(
                    icon = Icons.Rounded.Draw,
                    title = if (isSettingsId) "Font Sistem iOS" else "iOS system font",
                    subtitle = if (isSettingsId) "Ketuk untuk ganti: SF Pro Display, Heavy, Rounded, New York, Mono" else "Tap to cycle: SF Pro Display, Heavy, Rounded, New York, Mono",
                    trailing = {
                        Text(
                            text = iosFontLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {
                        val next = (iosFontIdx + 1) % SparkStreakStore.IOS_FONT_LABELS.size
                        SparkStreakStore.setIosFontStyle(context, next)
                    },
                )
            }
        }
        }

        if (inAppearancePage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp),
            ) {
                com.music.bitchord.ui.screens.settings.MochyAppearanceBentoCard(
                    title = "Liquid Glass",
                    subtitle = if (isSettingsId) "Refraksi lensa, blur & posisi pil" else "Lens refraction, blur & pill position",
                    badge = if (liquidGlass && liquidGlassSupported) {
                        if (isSettingsId) "AKTIF" else "ON"
                    } else {
                        if (isSettingsId) "MATI" else "OFF"
                    },
                    icon = SfIcons.AutoAwesome,
                    selected = appGlassExpanded,
                    height = 118.dp,
                    onClick = { appGlassExpanded = !appGlassExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    artwork = { com.music.bitchord.ui.screens.settings.MochyNowPlayingArtwork() },
                )
            }
        }
        AnimatedVisibility(
            visible = shows(SettingsCategory.APPEARANCE) && (!inAppearancePage || appGlassExpanded),
            enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
        SearchableSettingsGroup(search, header = "Liquid Glass") {
            val liquidGlassTitle = stringResource(R.string.liquid_glass)
            row(liquidGlassTitle, "glass", "blur") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = liquidGlassTitle,
                    subtitle = stringResource(
                        if (liquidGlassSupported) {
                            R.string.liquid_glass_subtitle
                        } else {
                            R.string.liquid_glass_unavailable
                        },
                    ),
                    enabled = liquidGlassSupported,
                    trailing = {
                        IosSwitch(
                            checked = liquidGlass,
                            onCheckedChange = AppSettings::setLiquidGlass,
                            enabled = liquidGlassSupported,
                        )
                    },
                    onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                )
            }
            if (liquidGlass && liquidGlassSupported) {
                val glassPerformanceTitle = stringResource(R.string.glass_performance)
                row(glassPerformanceTitle, "glass", "performance", "refraction", "frosted", "lag", divided = false) {
                    SettingsSubRow(
                        title = glassPerformanceTitle,
                        checked = glassPerformance,
                        onCheckedChange = AppSettings::setGlassPerformance,
                    )
                }
                val progressiveBlurTitle = stringResource(R.string.progressive_blur)
                row(progressiveBlurTitle, "blur", "status bar", "top", divided = false) {
                    SettingsSubRow(
                        title = progressiveBlurTitle,
                        checked = progressiveBlur,
                        onCheckedChange = AppSettings::setProgressiveBlur,
                    )
                }
                val lgChromatic by SpotifyModState.liquidGlassChromaticAberration.collectAsStateWithLifecycle()
                val lgDepth by SpotifyModState.liquidGlassDepthEffect.collectAsStateWithLifecycle()
                val lgBlur by SpotifyModState.liquidGlassBlurDp.collectAsStateWithLifecycle()
                val lgRefract by SpotifyModState.liquidGlassRefraction.collectAsStateWithLifecycle()
                val lgPillRefract by SpotifyModState.liquidGlassPillRefraction.collectAsStateWithLifecycle()
                val lgPillScale by SpotifyModState.liquidGlassPillLensScale.collectAsStateWithLifecycle()
                val lgVibrancy by SpotifyModState.liquidGlassVibrancy.collectAsStateWithLifecycle()
                val lgTint by SpotifyModState.liquidGlassTintAlpha.collectAsStateWithLifecycle()
                val lgRim by SpotifyModState.liquidGlassRimHighlight.collectAsStateWithLifecycle()

                row(if (isSettingsId) "Aberasi Kromatik" else "Chromatic Aberration", "glass", "prism", "rainbow", "chromatic", divided = false) {
                    SettingsSubRow(
                        title = if (isSettingsId) "Aberasi Kromatik (Prisma Pelangi)" else "Chromatic Aberration (Rainbow Prism)",
                        checked = lgChromatic,
                        onCheckedChange = {
                            SpotifyModState.liquidGlassChromaticAberration.value = it
                            SpotifyModPrefs.saveAll()
                        },
                    )
                }
                row(if (isSettingsId) "Kedalaman Lensa 3D" else "3D Lens Depth", "glass", "lens", "depth", divided = false) {
                    SettingsSubRow(
                        title = if (isSettingsId) "Kelengkungan Lensa 3D" else "3D Lens Depth Curvature",
                        checked = lgDepth,
                        onCheckedChange = {
                            SpotifyModState.liquidGlassDepthEffect.value = it
                            SpotifyModPrefs.saveAll()
                        },
                    )
                }
                var glassTuningExpanded by rememberSaveable { mutableStateOf(false) }
                row(if (isSettingsId) "Setel Halus Liquid Glass" else "Fine-Tune Liquid Glass", "glass", "blur", "refraction", "tint", "vibrancy", "rim", "lens", divided = false) {
                    SettingsRow(
                        icon = Icons.Rounded.Tune,
                        title = if (isSettingsId) "Setel Halus Liquid Glass" else "Fine-Tune Liquid Glass",
                        subtitle = if (glassTuningExpanded) {
                            if (isSettingsId) "Sembunyikan slider blur, refraksi & kilau" else "Hide blur, refraction & specular sliders"
                        } else {
                            if (isSettingsId) "Radius blur, refraksi, vibransi & sorotan tepi" else "Blur radius, refraction, vibrancy & rim sliders"
                        },
                        value = if (glassTuningExpanded) (if (isSettingsId) "Tutup" else "Hide") else (if (isSettingsId) "Ubah" else "Edit"),
                        onClick = { glassTuningExpanded = !glassTuningExpanded },
                    )
                    AnimatedVisibility(visible = glassTuningExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 52.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            @Composable
                            fun GlassTuningSlider(
                                label: String,
                                valueText: String,
                                value: Float,
                                range: ClosedFloatingPointRange<Float>,
                                onChange: (Float) -> Unit,
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = valueText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Slider(
                                        value = value.coerceIn(range.start, range.endInclusive),
                                        onValueChange = onChange,
                                        onValueChangeFinished = { SpotifyModPrefs.saveAll() },
                                        valueRange = range,
                                    )
                                }
                            }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Radius Blur" else "Blur Radius",
                                valueText = "${lgBlur.toInt()} dp",
                                value = lgBlur,
                                range = 4f..40f,
                            ) { SpotifyModState.liquidGlassBlurDp.value = it }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Refraksi Permukaan" else "Surface Refraction",
                                valueText = String.format(java.util.Locale.US, "%.2fx", lgRefract),
                                value = lgRefract,
                                range = 0f..1.5f,
                            ) { SpotifyModState.liquidGlassRefraction.value = it }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Refraksi Lensa Navigasi" else "Navbar Lens Refraction",
                                valueText = String.format(java.util.Locale.US, "%.2fx", lgPillRefract),
                                value = lgPillRefract,
                                range = 0.2f..2.0f,
                            ) { SpotifyModState.liquidGlassPillRefraction.value = it }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Pembesaran Lensa Tahan" else "Navbar Hold Lens Grow",
                                valueText = String.format(java.util.Locale.US, "%.2fx", lgPillScale),
                                value = lgPillScale,
                                range = 1.0f..1.5f,
                            ) { SpotifyModState.liquidGlassPillLensScale.value = it }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Vibransi Warna" else "Color Vibrancy",
                                valueText = String.format(java.util.Locale.US, "%.2fx", lgVibrancy),
                                value = lgVibrancy,
                                range = 0f..1.5f,
                            ) { SpotifyModState.liquidGlassVibrancy.value = it }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Opasitas Tint Permukaan" else "Surface Tint Opacity",
                                valueText = "${(lgTint * 100).toInt()}%",
                                value = lgTint,
                                range = 0.05f..0.65f,
                            ) { SpotifyModState.liquidGlassTintAlpha.value = it }

                            GlassTuningSlider(
                                label = if (isSettingsId) "Sorotan Tepi Spekular" else "Specular Rim Highlight",
                                valueText = "${(lgRim * 100).toInt()}%",
                                value = lgRim,
                                range = 0f..1.5f,
                            ) { SpotifyModState.liquidGlassRimHighlight.value = it }

                            androidx.compose.material3.TextButton(
                                onClick = {
                                    SpotifyModState.liquidGlassBlurDp.value = 6f
                                    SpotifyModState.liquidGlassTintAlpha.value = 0.24f
                                    SpotifyModState.liquidGlassRefraction.value = 0.56f
                                    SpotifyModState.liquidGlassVibrancy.value = 1.0f
                                    SpotifyModState.liquidGlassChromaticAberration.value = true
                                    SpotifyModState.liquidGlassDepthEffect.value = true
                                    SpotifyModState.liquidGlassRimHighlight.value = 0.50f
                                    SpotifyModState.liquidGlassPillRefraction.value = 1.20f
                                    SpotifyModState.liquidGlassPillLensScale.value = 1.15f
                                    SpotifyModPrefs.saveAll()
                                },
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Text(if (isSettingsId) "Reset Default Liquid Glass" else "Reset Liquid Glass Defaults")
                            }
                        }
                    }
                }
                row(if (isSettingsId) "Posisi Pil Liquid Glass" else "Liquid Glass Pill Position", "pill", "hud", "volume", "popup", "position", "top", divided = false) {
                    val hudPos by com.music.bitchord.ui.SpotifyModState.hudPillPosition.collectAsStateWithLifecycle()
                    val hudCtx = LocalContext.current
                    val selBg = if (isSettingsDark) Color.White else Color.Black
                    val selFg = if (isSettingsDark) Color.Black else Color.White
                    val unselBg = if (isSettingsDark) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isSettingsId) "Posisi Pil Liquid Glass" else "Liquid Glass Pill Position",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isSettingsId) {
                                "Pilih posisi munculnya pil volume & status Liquid Glass dengan animasi pegas."
                            } else {
                                "Choose where the Liquid Glass volume & status pill enters with directional spring animation."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        androidx.compose.foundation.layout.FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            com.music.bitchord.ui.HudPillPosition.entries.forEach { pos ->
                                val selected = pos == hudPos
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) selBg else unselBg)
                                        .clickable {
                                            com.music.bitchord.ui.SpotifyModState.hudPillPosition.value = pos
                                            hudCtx.getSharedPreferences("studios_hud_prefs", Context.MODE_PRIVATE)
                                                .edit().putString("hud_pill_position", pos.key).apply()
                                            com.music.bitchord.ui.SpotifyModState.volumeHudEvent.tryEmit(
                                                Triple(0.65f, 1, System.currentTimeMillis()),
                                            )
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = pos.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) selFg else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (inAppearancePage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp),
            ) {
                com.music.bitchord.ui.screens.settings.MochyAppearanceBentoCard(
                    title = if (isSettingsId) "Tampilan & Lirik" else "Display & Lyrics",
                    subtitle = if (isSettingsId) "Sampul penuh, gaya lirik & tata letak layar" else "Full-bleed art, lyrics style & layout",
                    icon = SfIcons.Fullscreen,
                    selected = appDisplayExpanded,
                    height = 104.dp,
                    onClick = { appDisplayExpanded = !appDisplayExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    artwork = { com.music.bitchord.ui.screens.settings.MochyPlaybackArtwork() },
                )
            }
        }
        AnimatedVisibility(
            visible = shows(SettingsCategory.APPEARANCE) && (!inAppearancePage || appDisplayExpanded),
            enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180)),
        ) {
        SearchableSettingsGroup(search, header = if (isSettingsId) "Tampilan & Lirik" else "Display & Lyrics") {
            if (fullBleedArtworkAvailable(windowWidth)) {
                val fullScreenCoverArtTitle = stringResource(R.string.full_screen_cover_art)
                row(fullScreenCoverArtTitle, "artwork", "player") {
                    SettingsRow(
                        icon = SfIcons.Fullscreen,
                        title = fullScreenCoverArtTitle,
                        subtitle = stringResource(R.string.full_screen_cover_art_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = fullBleedArtwork,
                                onCheckedChange = AppSettings::setFullBleedArtwork,
                            )
                        },
                        onClick = { AppSettings.setFullBleedArtwork(!fullBleedArtwork) },
                    )
                }
            }
            val fullScreenDetailCoverTitle = stringResource(R.string.full_screen_detail_cover)
            row(fullScreenDetailCoverTitle, "artwork", "album", "playlist", "cover") {
                SettingsRow(
                    icon = SfIcons.Fullscreen,
                    title = fullScreenDetailCoverTitle,
                    subtitle = stringResource(R.string.full_screen_detail_cover_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = fullBleedDetailArtwork,
                            onCheckedChange = AppSettings::setFullBleedDetailArtwork,
                        )
                    },
                    onClick = { AppSettings.setFullBleedDetailArtwork(!fullBleedDetailArtwork) },
                )
            }
            val showTotalDurationTitle = stringResource(R.string.show_total_duration)
            row(showTotalDurationTitle, "seek bar", "remaining time", "duration", "song length") {
                SettingsRow(
                    icon = SfIcons.Clock,
                    title = showTotalDurationTitle,
                    subtitle = stringResource(R.string.show_total_duration_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showTotalDuration,
                            onCheckedChange = AppSettings::setShowTotalDuration,
                        )
                    },
                    onClick = { AppSettings.setShowTotalDuration(!showTotalDuration) },
                )
            }
            val animatedCoverArtTitle = stringResource(R.string.animated_cover_art)
            row(animatedCoverArtTitle, "canvas", "video", "spotify") {
                SettingsRow(
                    icon = SfIcons.Animation,
                    title = animatedCoverArtTitle,
                    subtitle = stringResource(R.string.animated_cover_art_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = animatedCanvas,
                            onCheckedChange = AppSettings::setAnimatedCanvas,
                        )
                    },
                    onClick = { AppSettings.setAnimatedCanvas(!animatedCanvas) },
                )
            }
            if (animatedCanvas) {
                val coverCellularTitle = stringResource(R.string.animated_cover_cellular)
                row(coverCellularTitle, "canvas", "cellular", divided = false) {
                    SettingsSubRow(
                        title = coverCellularTitle,
                        checked = canvasOverCellular,
                        onCheckedChange = AppSettings::setCanvasOverCellular,
                    )
                }
                val spotifyCanvasTitle = stringResource(R.string.integrate_spotify_canvas)
                row(spotifyCanvasTitle, "spotify", "canvas", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSpotifyCanvasAuth)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = spotifyCanvasTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            val artistSignaturesTitle = stringResource(R.string.artist_signatures)
            row(artistSignaturesTitle, "signature", "artist", "logo") {
                SettingsRow(
                    icon = SfIcons.Draw,
                    title = artistSignaturesTitle,
                    subtitle = stringResource(R.string.artist_signatures_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = signatureApiEnabled,
                            onCheckedChange = AppSettings::setSignatureApiEnabled,
                        )
                    },
                    onClick = { AppSettings.setSignatureApiEnabled(!signatureApiEnabled) },
                )
            }
            if (signatureApiEnabled) {
                val signatureUrlTitle = stringResource(R.string.artist_signatures_url)
                row(signatureUrlTitle, "signature", "api", "url", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditSignatureApi)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = signatureApiUrl.ifBlank {
                                stringResource(R.string.artist_signatures_unconfigured)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            val lyricsHidden = hideLyricsPreview || !syncedLyrics
            val setLyricsHidden: (Boolean) -> Unit = { hide ->
                AppSettings.setHideLyricsPreview(hide)
                if (!hide && !syncedLyrics) AppSettings.setSyncedLyrics(true)
            }
            val hideLyricsTitle = stringResource(R.string.hide_lyrics_preview)
            row(hideLyricsTitle, "lyrics", "hide", "synced", "translation", "lrclib", "musixmatch") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideLyricsTitle,
                    subtitle = stringResource(R.string.hide_lyrics_preview_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lyricsHidden,
                            onCheckedChange = setLyricsHidden,
                        )
                    },
                    onClick = { setLyricsHidden(!lyricsHidden) },
                )
            }
            if (syncedLyrics) {
                val lyricsBlurTitle = stringResource(R.string.blur_unfocused_lyrics)
                row(lyricsBlurTitle, "lyrics", "blur") {
                    SettingsRow(
                        icon = SfIcons.BlurOn,
                        title = lyricsBlurTitle,
                        subtitle = stringResource(R.string.blur_unfocused_lyrics_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = lyricsBlur,
                                onCheckedChange = AppSettings::setLyricsBlur,
                            )
                        },
                        onClick = { AppSettings.setLyricsBlur(!lyricsBlur) },
                    )
                }
                val lyricsSourcesTitle = stringResource(R.string.lyrics_sources)
                row(lyricsSourcesTitle, "lyrics", "lrclib", "musixmatch") {
                    SettingsRow(
                        icon = SfIcons.Language,
                        title = lyricsSourcesTitle,
                        subtitle = lyricsSources
                            .sortedBy { it.ordinal }
                            .joinToString(", ") { it.label }
                            .ifEmpty { stringResource(R.string.no_lyrics_sources_enabled) },
                        trailing = { Chevron() },
                        onClick = onLyricsSources,
                    )
                }
                val translationLanguageTitle = stringResource(R.string.translation_language)
                row(translationLanguageTitle, "lyrics", "translate") {
                    SettingsRow(
                        icon = SfIcons.Translate,
                        title = translationLanguageTitle,
                        subtitle = if (translationLanguage.isBlank()) {
                            stringResource(R.string.translation_language_subtitle)
                        } else {
                            translationLanguageName(
                                translationLanguage,
                                AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault(),
                            )
                        },
                        trailing = { Chevron() },
                        onClick = onTranslationLanguage,
                    )
                }
            }
        }
        }

        if (shows(SettingsCategory.PERFORMANCE)) SearchableSettingsGroup(search, header = stringResource(R.string.performance)) {
            val highPerformanceModeTitle = stringResource(R.string.high_performance_mode)
            row(highPerformanceModeTitle, "frame rate", "refresh rate", "hz", "battery", "smooth") {
                SettingsRow(
                    icon = SfIcons.Performance,
                    title = highPerformanceModeTitle,
                    subtitle = if (highPerformanceMode) {
                        stringResource(R.string.high_performance_active, selectedPerformanceRefreshRate)
                    } else {
                        stringResource(R.string.high_performance_subtitle)
                    },
                    trailing = {
                        IosSwitch(
                            checked = highPerformanceMode,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    showPerformanceWarning = true
                                } else {
                                    AppSettings.setHighPerformanceMode(false)
                                }
                            },
                        )
                    },
                    onClick = {
                        if (highPerformanceMode) {
                            AppSettings.setHighPerformanceMode(false)
                        } else {
                            showPerformanceWarning = true
                        }
                    },
                )
            }
            if (highPerformanceMode) {
                val refreshRateTitle = stringResource(R.string.refresh_rate)
                row(refreshRateTitle, "hz", "frame rate") {
                    SettingsRow(
                        icon = SfIcons.FrameRate,
                        title = refreshRateTitle,
                    )
                    SegmentedControl(
                        options = supportedRefreshRates.map { "$it Hz" },
                        selectedIndex = supportedRefreshRates.indexOf(selectedPerformanceRefreshRate),
                        onSelect = { index ->
                            AppSettings.setPerformanceRefreshRate(supportedRefreshRates[index])
                        },
                        modifier = Modifier.padding(
                            start = TEXT_INSET,
                            end = ROW_INSET,
                            bottom = 14.dp,
                        ),
                    )
                }
            }
        }

        if (shows(SettingsCategory.LOCAL_MUSIC)) SearchableSettingsGroup(search, header = stringResource(R.string.local_music)) {
            val localMusicFolderTitle = stringResource(R.string.local_music_folder)
            row(localMusicFolderTitle, "folder", "offline", "files") {
                SettingsRow(
                    icon = SfIcons.Folder,
                    title = localMusicFolderTitle,
                    subtitle = LocalMediaRepository.selectedFolderLabel(localMusicFolderUri)
                        ?: stringResource(R.string.all_audio_folders),
                    onClick = { localMusicFolderPicker.launch(null) },
                )
            }
            if (localMusicFolderUri.isNotBlank()) {
                val useAllAudioFoldersTitle = stringResource(R.string.use_all_audio_folders)
                row(useAllAudioFoldersTitle, "folder") {
                    SettingsRow(
                        icon = SfIcons.LibraryMusic,
                        title = useAllAudioFoldersTitle,
                        subtitle = stringResource(R.string.use_all_audio_folders_subtitle),
                        onClick = { AppSettings.setLocalMusicFolderUri("") },
                    )
                }
            }
            val filterNonMusicAudioTitle = stringResource(R.string.filter_non_music_audio)
            row(filterNonMusicAudioTitle, "podcast", "recording") {
                SettingsRow(
                    icon = SfIcons.FilterAlt,
                    title = filterNonMusicAudioTitle,
                    subtitle = stringResource(R.string.filter_non_music_audio_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = filterNonMusicAudio,
                            onCheckedChange = AppSettings::setFilterNonMusicAudio,
                        )
                    },
                    onClick = { AppSettings.setFilterNonMusicAudio(!filterNonMusicAudio) },
                )
            }
        }

        val cacheUnlimited = cacheLimitBytes == AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
        // The slider's last stop, one step past the largest fixed size, is
        // "Unlimited" — see [AppSettings.setAudioCacheLimitBytes].
        val cacheLimitMb = if (cacheUnlimited) CACHE_UNLIMITED_STOP_MB else (cacheLimitBytes / (1024 * 1024)).toInt()
        val unlimitedLabel = stringResource(R.string.song_cache_unlimited)
        val cacheLimitLabel = if (cacheUnlimited) unlimitedLabel else formatCacheSize(cacheLimitMb)
        if (shows(SettingsCategory.STORAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.storage)) {
            val showCacheFolderTitle = stringResource(R.string.show_cache_folder)
            row(showCacheFolderTitle, "cache", "cached songs", "library", "folder") {
                SettingsRow(
                    icon = SfIcons.Cached,
                    title = showCacheFolderTitle,
                    subtitle = stringResource(R.string.show_cache_folder_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showCacheFolder,
                            onCheckedChange = AppSettings::setShowCacheFolder,
                        )
                    },
                    onClick = { AppSettings.setShowCacheFolder(!showCacheFolder) },
                )
            }
            val songCacheLimitTitle = stringResource(R.string.song_cache_limit)
            row(songCacheLimitTitle, "cache", "space", "unlimited") {
                SliderRow(
                    icon = SfIcons.Storage,
                    title = songCacheLimitTitle,
                    subtitle = when {
                        cacheUnlimited -> stringResource(R.string.song_cache_unlimited_subtitle)
                        cacheLimitMb > CACHE_WARNING_MB ->
                            stringResource(R.string.song_cache_large_subtitle, cacheLimitLabel)
                        else -> stringResource(R.string.song_cache_limit_subtitle)
                    },
                    value = cacheLimitLabel,
                    sliderValue = cacheLimitMb.toFloat(),
                    onSliderValue = {
                        AppSettings.setAudioCacheLimitBytes(it.roundToInt().toLong() * 1024 * 1024)
                    },
                    valueRange = (AppSettings.DEFAULT_CACHE_LIMIT_BYTES / (1024 * 1024)).toFloat()..
                        CACHE_UNLIMITED_STOP_MB.toFloat(),
                    steps = 19,
                )
            }
            val clearSongCacheTitle = stringResource(R.string.clear_song_cache)
            row(clearSongCacheTitle, "cache", "free space") {
                SettingsRow(
                    icon = SfIcons.DeleteSweep,
                    title = clearSongCacheTitle,
                    subtitle = stringResource(R.string.clear_song_cache_subtitle),
                    onClick = { confirmClearSongCache = true },
                )
            }
            val clearImageCacheTitle = stringResource(R.string.clear_image_cache)
            row(clearImageCacheTitle, "cache", "artwork", "free space") {
                SettingsRow(
                    icon = SfIcons.DeleteSweep,
                    title = clearImageCacheTitle,
                    subtitle = stringResource(R.string.clear_image_cache_subtitle),
                    onClick = {
                        val loader = SingletonImageLoader.get(context)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                        Toast.makeText(context, context.getString(R.string.image_cache_cleared), Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }

        // Only in a build that carries the watch app — see app/build.gradle.kts.
        // On the main page it is listed with the categories; here it answers
        // a search.
        if (searching && watchAvailable) {
            SearchableSettingsGroup(search) {
                row(stringResource(R.string.wear_os_section), "watch", "wear os", "galaxy watch", "pixel watch", "install") {
                    WearOsSettingsRow(onClick = onWearOs)
                }
            }
        }

        if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = stringResource(R.string.your_data)) {
            val replayTitle = stringResource(R.string.replay)
            row(replayTitle, "stats", "history", "wrapped") {
                SettingsRow(
                    icon = SfIcons.BarChart,
                    title = replayTitle,
                    subtitle = stringResource(R.string.replay_subtitle),
                    onClick = onOpenReplay,
                )
            }
            val workOutGenresTitle = stringResource(R.string.work_out_genres)
            if (com.music.bitchord.BuildConfig.LASTFM_API_KEY.isNotBlank()) {
                row(workOutGenresTitle, "genre", "replay") {
                    SettingsRow(
                        icon = SfIcons.LocalOffer,
                        title = workOutGenresTitle,
                        subtitle = if (replayGenres) {
                            stringResource(R.string.replay_genres_enabled_subtitle)
                        } else {
                            stringResource(R.string.replay_genres_disabled_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = replayGenres,
                                onCheckedChange = AppSettings::setReplayGenres,
                            )
                        },
                        onClick = { AppSettings.setReplayGenres(!replayGenres) },
                    )
                }
            }
            val exportDataTitle = stringResource(R.string.export_data)
            row(exportDataTitle, "backup") {
                SettingsRow(
                    icon = SfIcons.FileUpload,
                    title = exportDataTitle,
                    subtitle = exportStatus ?: stringResource(R.string.export_data_subtitle),
                    onClick = { exportPicker.launch(Backup.suggestedName()) },
                )
            }
            val importDataTitle = stringResource(R.string.import_data)
            row(importDataTitle, "backup", "restore") {
                SettingsRow(
                    icon = SfIcons.FileDownload,
                    title = importDataTitle,
                    subtitle = importStatus ?: stringResource(R.string.import_data_subtitle),
                    onClick = { confirmImport = true },
                )
            }
            val driveBackupTitle = stringResource(R.string.drive_backup_title)
            row(driveBackupTitle, "backup", "restore", "google", "drive", "cloud") {
                DriveBackupSettingsRow(title = driveBackupTitle, onClick = onDriveBackup)
            }
        }

        // No footer: it only restated the stop-on-close row's own subtitle,
        // which sits four rows above it and says the same thing in fewer words.
        if (shows(SettingsCategory.MISCELLANEOUS)) SearchableSettingsGroup(search, header = stringResource(R.string.miscellaneous)) {
            val playNextOnSwipeTitle = stringResource(R.string.play_next_on_swipe)
            row(playNextOnSwipeTitle, "swipe", "queue") {
                SettingsRow(
                    icon = SfIcons.PlaylistPlay,
                    title = playNextOnSwipeTitle,
                    subtitle = if (swipeToPlayNext) {
                        stringResource(R.string.swipe_plays_next)
                    } else {
                        stringResource(R.string.swipe_adds_to_queue)
                    },
                    trailing = {
                        IosSwitch(
                            checked = swipeToPlayNext,
                            onCheckedChange = AppSettings::setSwipeToPlayNext,
                        )
                    },
                    onClick = { AppSettings.setSwipeToPlayNext(!swipeToPlayNext) },
                )
            }
            val dontRepeatSongsTitle = stringResource(R.string.dont_repeat_songs)
            row(dontRepeatSongsTitle, "radio", "suggestions") {
                SettingsRow(
                    icon = SfIcons.History,
                    title = dontRepeatSongsTitle,
                    subtitle = stringResource(R.string.dont_repeat_songs_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = dontRepeatSuggestions,
                            onCheckedChange = AppSettings::setDontRepeatSuggestions,
                        )
                    },
                    onClick = { AppSettings.setDontRepeatSuggestions(!dontRepeatSuggestions) },
                )
            }
            val stopMusicOnCloseTitle = stringResource(R.string.stop_music_on_close)
            row(stopMusicOnCloseTitle, "notification", "background") {
                SettingsRow(
                    icon = SfIcons.MusicOff,
                    title = stopMusicOnCloseTitle,
                    subtitle = stringResource(R.string.stop_music_on_close_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = stopOnTaskRemoved,
                            onCheckedChange = AppSettings::setStopOnTaskRemoved,
                        )
                    },
                    onClick = { AppSettings.setStopOnTaskRemoved(!stopOnTaskRemoved) },
                )
            }
            val hideVolumeBarTitle = stringResource(R.string.hide_volume_bar)
            row(hideVolumeBarTitle, "volume", "player") {
                SettingsRow(
                    icon = SfIcons.VolumeOff,
                    title = hideVolumeBarTitle,
                    subtitle = stringResource(R.string.hide_volume_bar_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideVolumeBar,
                            onCheckedChange = AppSettings::setHideVolumeBar,
                        )
                    },
                    onClick = { AppSettings.setHideVolumeBar(!hideVolumeBar) },
                )
            }
            val listenTogetherButtonTitle = stringResource(R.string.show_listen_together_button)
            row(listenTogetherButtonTitle, "party", "jam", "output", "headphones", "player") {
                SettingsRow(
                    icon = SfIcons.Groups,
                    title = listenTogetherButtonTitle,
                    subtitle = stringResource(R.string.show_listen_together_button_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = listenTogetherButton,
                            onCheckedChange = AppSettings::setShowListenTogetherButton,
                        )
                    },
                    onClick = { AppSettings.setShowListenTogetherButton(!listenTogetherButton) },
                )
            }
            val hideStatusBarTitle = stringResource(R.string.hide_status_bar_in_player)
            row(hideStatusBarTitle, "status bar", "immersive", "fullscreen", "player") {
                SettingsRow(
                    icon = SfIcons.WebAssetOff,
                    title = hideStatusBarTitle,
                    subtitle = stringResource(R.string.hide_status_bar_in_player_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideStatusBarInPlayer,
                            onCheckedChange = AppSettings::setHideStatusBarInPlayer,
                        )
                    },
                    onClick = { AppSettings.setHideStatusBarInPlayer(!hideStatusBarInPlayer) },
                )
            }
            val showQueueHistoryTitle = stringResource(R.string.show_queue_history)
            row(showQueueHistoryTitle, "player", "queue", "history", "previously played") {
                SettingsRow(
                    icon = SfIcons.History,
                    title = showQueueHistoryTitle,
                    subtitle = stringResource(R.string.show_queue_history_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showQueueHistory,
                            onCheckedChange = AppSettings::setShowQueueHistory,
                        )
                    },
                    onClick = { AppSettings.setShowQueueHistory(!showQueueHistory) },
                )
            }
            val hideSongStatusTitle = stringResource(R.string.hide_song_status)
            row(hideSongStatusTitle, "player", "playing from", "played by") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideSongStatusTitle,
                    subtitle = stringResource(R.string.hide_song_status_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideSongStatus,
                            onCheckedChange = AppSettings::setHideSongStatus,
                        )
                    },
                    onClick = { AppSettings.setHideSongStatus(!hideSongStatus) },
                )
            }
            val smartAlignmentTitle = stringResource(R.string.smart_version_alignment)
            row(smartAlignmentTitle, "alignment", "sync", "waveform", "video", "audio", "skit", "intro") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = smartAlignmentTitle,
                    subtitle = stringResource(R.string.smart_version_alignment_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = smartVersionAlignment,
                            onCheckedChange = AppSettings::setSmartVersionAlignment,
                        )
                    },
                    onClick = { AppSettings.setSmartVersionAlignment(!smartVersionAlignment) },
                )
            }
            val bestPartTitle = stringResource(R.string.show_best_part)
            row(bestPartTitle, "best part", "chorus", "skip", "replayed", "highlight") {
                SettingsRow(
                    icon = SfIcons.MusicNote,
                    title = bestPartTitle,
                    subtitle = stringResource(R.string.show_best_part_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = bestPart,
                            onCheckedChange = AppSettings::setShowBestPart,
                        )
                    },
                    onClick = { AppSettings.setShowBestPart(!bestPart) },
                )
            }
            val showNerdStatsTitle = stringResource(R.string.show_nerd_stats)
            row(showNerdStatsTitle, "debug", "bitrate", "codec") {
                SettingsRow(
                    icon = SfIcons.BarChart,
                    title = showNerdStatsTitle,
                    subtitle = stringResource(R.string.show_nerd_stats_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = nerdStats,
                            onCheckedChange = AppSettings::setShowNerdStats,
                        )
                    },
                    onClick = { AppSettings.setShowNerdStats(!nerdStats) },
                )
            }
            val appIconTitle = stringResource(R.string.app_icon)
            row(appIconTitle, "icon", "launcher", "logo") {
                var selectedIcon by remember { mutableStateOf(AppIcon.current(context)) }
                SettingsRow(icon = SfIcons.Apps, title = appIconTitle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon.entries.forEach { option ->
                        val selected = option == selectedIcon
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedIcon = option
                                    AppIcon.apply(context, option)
                                }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // A glass foreground holds the finished icon in its own shape on the
                            // central 72 of 108 dp: scaled 1.5× it fills the tile as designed.
                            // Only the default goes through an adaptive mask.
                            val preview = option.previewRes
                            if (preview == null) {
                                AndroidView(
                                    factory = { ctx ->
                                        android.widget.ImageView(ctx).apply { setImageResource(option.iconRes) }
                                    },
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(22.dp)),
                                )
                            } else {
                                Image(
                                    painter = painterResource(preview),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .scale(1.5f),
                                )
                            }
                            Text(
                                text = stringResource(option.labelRes),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        if (shows(SettingsCategory.LOCK_SCREEN)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.lock_screen),
            footer = stringResource(R.string.lock_screen_footer),
        ) {
            val lockCtx = LocalContext.current
            val lockEnabled by AppSettings.lockScreenPlayer.collectAsStateWithLifecycle()
            val lockWhenPaused by AppSettings.lockScreenWhenPaused.collectAsStateWithLifecycle()
            val lockLargeClock by AppSettings.lockScreenLargeClock.collectAsStateWithLifecycle()
            val lockAnimatedArt by AppSettings.lockScreenAnimatedArtwork.collectAsStateWithLifecycle()
            val lockTallArt by AppSettings.lockScreenTallArtwork.collectAsStateWithLifecycle()
            val lockQuickActions by AppSettings.lockScreenQuickActions.collectAsStateWithLifecycle()
            val lockKeepAwake by AppSettings.lockScreenKeepAwake.collectAsStateWithLifecycle()
            var lockGranted by remember {
                mutableStateOf(com.music.bitchord.ui.lockscreen.LockScreenAccess.granted(lockCtx))
            }
            var lockPendingEnable by remember { mutableStateOf(false) }
            androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val nowGranted = com.music.bitchord.ui.lockscreen.LockScreenAccess.granted(lockCtx)
                lockGranted = nowGranted
                if (lockPendingEnable && nowGranted) {
                    lockPendingEnable = false
                    AppSettings.setLockScreenPlayer(true)
                } else if (!nowGranted) {
                    lockPendingEnable = false
                }
            }
            val toggleLockScreen: (Boolean) -> Unit = { next ->
                if (next && !com.music.bitchord.ui.lockscreen.LockScreenAccess.granted(lockCtx)) {
                    lockPendingEnable = true
                    com.music.bitchord.ui.lockscreen.LockScreenAccess.openNextMissing(lockCtx)
                } else {
                    lockPendingEnable = false
                    AppSettings.setLockScreenPlayer(next)
                }
            }
            val lockScreenPlayerTitle = stringResource(R.string.lock_screen_player)
            row(lockScreenPlayerTitle, "lock screen", "lockscreen", "keyguard", "player", "layar kunci") {
                SettingsRow(
                    icon = SfIcons.Lock,
                    title = lockScreenPlayerTitle,
                    subtitle = stringResource(R.string.lock_screen_player_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockEnabled && lockGranted,
                            onCheckedChange = toggleLockScreen,
                        )
                    },
                    onClick = { toggleLockScreen(!(lockEnabled && lockGranted)) },
                )
                if (!lockGranted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                lockPendingEnable = true
                                com.music.bitchord.ui.lockscreen.LockScreenAccess.openNextMissing(lockCtx)
                            }
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.lock_screen_player_permission),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.lock_screen_player_permission_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Chevron()
                    }
                }
            }
            val lockScreenWhenPausedTitle = stringResource(R.string.lock_screen_when_paused)
            row(lockScreenWhenPausedTitle, "paused", "jeda", "lock screen") {
                SettingsRow(
                    icon = SfIcons.PlayCircle,
                    title = lockScreenWhenPausedTitle,
                    subtitle = stringResource(R.string.lock_screen_when_paused_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockWhenPaused,
                            onCheckedChange = AppSettings::setLockScreenWhenPaused,
                            enabled = lockEnabled,
                        )
                    },
                    onClick = { if (lockEnabled) AppSettings.setLockScreenWhenPaused(!lockWhenPaused) },
                )
            }
            val lockScreenClockTitle = stringResource(R.string.lock_screen_clock)
            row(lockScreenClockTitle, "clock", "jam", "time", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Clock,
                    title = lockScreenClockTitle,
                    subtitle = stringResource(R.string.lock_screen_clock_subtitle),
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.lock_screen_clock_large),
                        stringResource(R.string.lock_screen_clock_compact),
                    ),
                    selectedIndex = if (lockLargeClock) 0 else 1,
                    onSelect = { AppSettings.setLockScreenLargeClock(it == 0) },
                    enabled = lockEnabled,
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val lockScreenAnimatedArtworkTitle = stringResource(R.string.lock_screen_animated_artwork)
            row(lockScreenAnimatedArtworkTitle, "canvas", "animated", "video", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Animation,
                    title = lockScreenAnimatedArtworkTitle,
                    subtitle = stringResource(R.string.lock_screen_animated_artwork_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockAnimatedArt,
                            onCheckedChange = AppSettings::setLockScreenAnimatedArtwork,
                            enabled = lockEnabled,
                        )
                    },
                    onClick = { if (lockEnabled) AppSettings.setLockScreenAnimatedArtwork(!lockAnimatedArt) },
                )
            }
            val lockScreenTallArtworkTitle = stringResource(R.string.lock_screen_tall_artwork)
            row(lockScreenTallArtworkTitle, "artwork", "portrait", "cover", "lock screen") {
                SettingsRow(
                    icon = SfIcons.Fullscreen,
                    title = lockScreenTallArtworkTitle,
                    subtitle = stringResource(R.string.lock_screen_tall_artwork_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockTallArt,
                            onCheckedChange = AppSettings::setLockScreenTallArtwork,
                            enabled = lockEnabled,
                        )
                    },
                    onClick = { if (lockEnabled) AppSettings.setLockScreenTallArtwork(!lockTallArt) },
                )
            }
            val lockScreenQuickActionsTitle = stringResource(R.string.lock_screen_quick_actions)
            row(lockScreenQuickActionsTitle, "flashlight", "torch", "senter", "lock screen") {
                SettingsRow(
                    icon = SfIcons.SmartButton,
                    title = lockScreenQuickActionsTitle,
                    subtitle = stringResource(R.string.lock_screen_quick_actions_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockQuickActions,
                            onCheckedChange = AppSettings::setLockScreenQuickActions,
                            enabled = lockEnabled,
                        )
                    },
                    onClick = { if (lockEnabled) AppSettings.setLockScreenQuickActions(!lockQuickActions) },
                )
            }
            val lockScreenKeepAwakeTitle = stringResource(R.string.lock_screen_keep_awake)
            row(lockScreenKeepAwakeTitle, "awake", "screen on", "timeout", "lock screen") {
                SettingsRow(
                    icon = Icons.Rounded.Brightness4,
                    title = lockScreenKeepAwakeTitle,
                    subtitle = stringResource(R.string.lock_screen_keep_awake_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lockKeepAwake,
                            onCheckedChange = AppSettings::setLockScreenKeepAwake,
                            enabled = lockEnabled,
                        )
                    },
                    onClick = { if (lockEnabled) AppSettings.setLockScreenKeepAwake(!lockKeepAwake) },
                )
            }
            row(
                if (isSettingsId) "Atur Cepat di Pemilih Gaya" else "Quick Controls in Style Selector",
                "lock screen",
                "selector",
                divided = false,
            ) {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isSettingsId) "Atur Cepat di Pemilih Gaya" else "Quick Controls in Style Selector",
                    subtitle = if (isSettingsId) {
                        "Buka kontrol layar kunci dari ikon pojok kanan atas pemilih gaya"
                    } else {
                        "Open lock screen controls from the top-right pill in the style selector"
                    },
                    onClick = {
                        SpotifyModState.openSelectorLockMode.value = true
                        SpotifyModState.openNowPlayingTrigger.value = System.currentTimeMillis()
                        SpotifyModState.playerStyleSelectorOpen.value = true
                    },
                )
            }
        }
        if (shows(SettingsCategory.LANGUAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.language)) {
            val appLanguageTitle = stringResource(R.string.app_language)
            row(appLanguageTitle, "locale", "translate") {
                val selectedLanguage = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag()
                    ?: Locale.getDefault().toLanguageTag()
                SettingsRow(
                    icon = SfIcons.Language,
                    title = appLanguageTitle,
                    subtitle = stringResource(languageDisplayNameRes(selectedLanguage)),
                    onClick = onAppLanguage,
                )
            }
        }

        // Read after every group above has had its turn at the query, which is
        // what makes this an accurate "nothing here" rather than a guess.
        if (searching && !search.anyMatch) {
            MessageState(stringResource(R.string.settings_search_empty, searchQuery))
        }

        // The version line is the page's colophon, not a setting: it belongs to
        // the whole list, so it goes when the list is narrowed to a few rows.
        if (section == null && searchQuery.isBlank()) {
        Text(
            text = buildAnnotatedString {
                append("Beryl  •  v$version")
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp),
        )
        }
    } // end scroll Column
    } // end LocalOverscrollFactory(null)

    // Render morphing sub-settings title ON THE SAME LAYER as SettingsSection so it slides seamlessly on back!
    val sectionTitleText = section?.let { stringResource(it.title) }
    if (sectionTitleText != null) {
        val p = mochyCollapse.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            Text(
                text = sectionTitleText,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .graphicsLayer {
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        val sc = androidx.compose.ui.util.lerp(1f, 0.64f, p)
                        scaleX = sc
                        scaleY = sc
                        translationX = androidx.compose.ui.util.lerp(0f, 54.dp.toPx(), p)
                        translationY = androidx.compose.ui.util.lerp(62.dp.toPx(), 12.dp.toPx(), p)
                    },
            )
        }
    }
    } // end outer Box

    // Everything in the Cached songs folder goes with it, so say so first.
    if (confirmClearSongCache) {
        AlertDialog(
            onDismissRequest = { confirmClearSongCache = false },
            title = { Text(stringResource(R.string.clear_song_cache_title)) },
            text = { Text(stringResource(R.string.clear_song_cache_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearSongCache = false
                    AudioCache.clear {
                        Toast.makeText(context, context.getString(R.string.song_cache_cleared), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSongCache = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Deleting also turns Automix off: left on, its next analysis pass would
    // simply download the model again.
    if (confirmDeleteAutomixModel) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAutomixModel = false },
            title = { Text(stringResource(R.string.automix_model_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.automix_model_delete_warning,
                        (AutomixModels.totalBytes / 1_000_000).toInt(),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAutomixModel = false
                    AppSettings.setSmartFadeEnabled(false)
                    AutomixModels.delete()
                }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAutomixModel = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Asked before the picker opens rather than after a file is chosen: the
    // thing being confirmed is that this device's own history is about to be
    // thrown away, and that is true whichever file gets picked.
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.import_backup_title)) },
            text = {
                Text(stringResource(R.string.import_backup_warning))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                }) {
                    Text(stringResource(R.string.choose_file))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceWarning) {
        AlertDialog(
            onDismissRequest = { showPerformanceWarning = false },
            title = { Text(stringResource(R.string.high_performance_before_enabling)) },
            text = { Text(stringResource(R.string.high_performance_battery_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceWarning = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        val settingsIntent = intent.takeIf {
                            it.resolveActivity(context.packageManager) != null
                        } ?: Intent(Settings.ACTION_SETTINGS)
                        batterySettingsLauncher.launch(settingsIntent)
                    },
                ) {
                    Text(stringResource(R.string.open_battery_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceWarning = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceConfirmation) {
        AlertDialog(
            onDismissRequest = { showPerformanceConfirmation = false },
            title = { Text(stringResource(R.string.enable_high_performance_title)) },
            text = { Text(stringResource(R.string.enable_high_performance_confirmation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceConfirmation = false
                        AppSettings.setHighPerformanceMode(true)
                    },
                ) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceConfirmation = false }) {
                    Text(stringResource(R.string.not_yet))
                }
            },
        )
    }

    if (showListenBrainzTokenDialog) {
        var tokenInput by remember { mutableStateOf(listenBrainzToken) }
        AlertDialog(
            onDismissRequest = { showListenBrainzTokenDialog = false },
            title = { Text(stringResource(R.string.listenbrainz_token)) },
            text = {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.api_token)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setListenBrainzToken(tokenInput.trim())
                    showListenBrainzTokenDialog = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showListenBrainzTokenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showLastfmLoginDialog) {
        var usernameInput by remember { mutableStateOf("") }
        var passwordInput by remember { mutableStateOf("") }
        var lastfmError by remember { mutableStateOf<String?>(null) }
        var lastfmLoading by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!lastfmLoading) showLastfmLoginDialog = false },
            title = { Text(stringResource(R.string.lastfm_login)) },
            text = {
                Column {
                    lastfmError?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text(stringResource(R.string.username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text(stringResource(R.string.password)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        lastfmLoading = true
                        lastfmError = null
                        scrobbleScope.launch {
                            try {
                                // Use the credentials supplied for this build.
                                LastFM.initialize(
                                    apiKey = AppSettings.lastfmApiKey.value,
                                    secret = AppSettings.lastfmSecret.value,
                                )
                                LastFM.getMobileSession(usernameInput.trim(), passwordInput)
                                    .onSuccess { auth ->
                                        AppSettings.setLastfmSessionKey(auth.session.key)
                                        AppSettings.setLastfmUsername(auth.session.name)
                                        AppSettings.setLastfmEnabled(true)
                                        showLastfmLoginDialog = false
                                    }
                                    .onFailure { e ->
                                        lastfmError = e.message ?: context.getString(R.string.login_failed)
                                    }
                            } catch (e: Exception) {
                                lastfmError = e.message ?: context.getString(R.string.login_failed)
                            } finally {
                                lastfmLoading = false
                            }
                        }
                    },
                    enabled = !lastfmLoading && usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                ) {
                    Text(stringResource(if (lastfmLoading) R.string.signing_in else R.string.sign_in))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLastfmLoginDialog = false }, enabled = !lastfmLoading) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

}

/** "3 months of listening" — the unit a backup is actually measured in. */
internal fun Context.countOfMonths(months: Int): String = if (months == 0) {
    getString(R.string.no_listening_history)
} else {
    resources.getQuantityString(R.plurals.listening_month_count, months, months)
}

@Composable
private fun AudioQuality.localizedLabel(): String = stringResource(
    when (this) {
        AudioQuality.LOW -> R.string.low
        AudioQuality.MEDIUM -> R.string.medium
        AudioQuality.HIGH -> R.string.high
        AudioQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun DownloadQuality.localizedLabel(): String = stringResource(
    when (this) {
        DownloadQuality.STANDARD -> R.string.standard
        DownloadQuality.HIGH -> R.string.high
        DownloadQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun ThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
    },
)

@Composable
private fun PlayerTheme.localizedLabel(): String = stringResource(
    when (this) {
        PlayerTheme.DEFAULT -> R.string.player_theme_default
        PlayerTheme.LEGACY -> R.string.player_theme_legacy
        PlayerTheme.SIMPLE -> R.string.player_theme_simple
    },
)

@Composable
private fun PlayerTheme.description(): String = stringResource(
    when (this) {
        PlayerTheme.DEFAULT -> R.string.player_theme_default_subtitle
        PlayerTheme.LEGACY -> R.string.player_theme_legacy_subtitle
        PlayerTheme.SIMPLE -> R.string.player_theme_simple_subtitle
    },
)

@Composable
private fun AppFont.localizedLabel(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default
        AppFont.LEGACY -> R.string.font_legacy
    },
)

/** The typeface each [AppFont] sets, named under its label. */
@Composable
private fun AppFont.description(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default_subtitle
        AppFont.LEGACY -> R.string.font_legacy_subtitle
    },
)

@Composable
private fun AutomixPerformanceMode.localizedLabel(): String = stringResource(
    when (this) {
        AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient
        AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced
        AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance
    },
)

/**
 * Hands the device's own effect panel this app's audio session.
 *
 * Shared with [EqualizerScreen], which offers the same escape hatch a second
 * time next to the equaliser it might be an alternative to.
 */
internal fun openEqualizer(context: Context, sessionId: Int) {
    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, context.getString(R.string.no_equalizer), Toast.LENGTH_SHORT).show()
    }
}

/** Above this, the cache limit slider's subtitle warns rather than reassures. */
private const val CACHE_WARNING_MB = 2048

/**
 * Where the cache limit slider's "Unlimited" stop sits: one 512MB step past
 * [AppSettings.MAX_CACHE_LIMIT_BYTES], so the fixed sizes keep their positions.
 */
private const val CACHE_UNLIMITED_STOP_MB = 10 * 1024 + 512

/** "512 MB", "2 GB", "2.5 GB" — whichever reads more naturally at that size. */
private fun formatCacheSize(mb: Int): String {
    if (mb < 1024) return "$mb MB"
    val gb = mb / 1024f
    return if (gb == gb.toInt().toFloat()) "${gb.toInt()} GB" else "%.1f GB".format(Locale.ROOT, gb)
}

/** Who you're signed in as, straight from YouTube Music's account menu. */
@Composable
internal fun AccountCard(
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onClick: (() -> Unit)? = null,
    /** Sits inside a [SettingsGroup] that already supplies the card, so draws none of its own. */
    grouped: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (grouped) {
                    Modifier
                } else {
                    Modifier
                        .padding(horizontal = GROUP_INSET)
                        .clip(GroupShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .then(
                when {
                    signedIn && onClick != null -> Modifier.clickable(onClick = onClick)
                    !signedIn -> Modifier.clickable(onClick = onSignIn)
                    else -> Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account?.thumbnailUrl != null) {
            AsyncImage(
                model = account.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(CircleShape).thumbnailBorder(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    SfIcons.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = account?.name
                    ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = account?.email?.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        if (signedIn) R.string.youtube_music_account else R.string.tap_to_sign_in_google,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!signedIn) {
            Spacer(Modifier.width(8.dp))
            Chevron()
        }
    }
}

/**
 * A setting the bit-perfect output bypasses, faded and closed to touch while
 * that output is ready. With the mode on but its DAC unplugged the setting
 * works, and looks it.
 *
 * Only the touches that would change something are taken, so the page still
 * scrolls when a swipe starts on one of these rows: the press and the
 * release (no ripple, no click, no switch flip) and a sideways drag (no
 * slider). A vertical drag is left alone, and the list's scrolling still
 * starts from a press that was taken, so it scrolls as from any other row.
 */
@Composable
private fun BypassedByBitPerfect(bypassed: Boolean, content: @Composable () -> Unit) {
    val alpha by animateFloatAsState(if (bypassed) 0.38f else 1f, label = "bypassed")
    // A Column, not a Box: a row can be several stacked pieces (a title row
    // and its control), and a Box would draw them over one another.
    Column(
        Modifier
            .alpha(alpha)
            .then(
                if (bypassed) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                            var sideways: Boolean? = null
                            var travel = Offset.Zero
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { change ->
                                    when {
                                        change.changedToUpIgnoreConsumed() -> change.consume()
                                        change.positionChanged() -> {
                                            travel += change.positionChange()
                                            if (sideways == null && travel.getDistance() > viewConfiguration.touchSlop / 2) {
                                                sideways = abs(travel.x) > abs(travel.y)
                                            }
                                            if (sideways == true) change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}

@Composable
private fun BitPerfectMode.localizedLabel(): String = stringResource(
    when (this) {
        BitPerfectMode.OFF -> R.string.off
        BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android
        BitPerfectMode.DAP_EXCLUSIVE -> R.string.bit_perfect_mode_dap_exclusive
        BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct
    },
)

/** Whether this phone can use [this] at all, independent of what is plugged in. */
private val BitPerfectMode.isSupported: Boolean
    get() = when (this) {
        BitPerfectMode.OFF -> true
        BitPerfectMode.USB_ANDROID -> Build.VERSION.SDK_INT >= 34
        BitPerfectMode.DAP_EXCLUSIVE -> Build.VERSION.SDK_INT >= 27
        BitPerfectMode.USB_DIRECT -> true
    }

@Composable
private fun BitPerfectMode.description(): String = stringResource(
    when {
        this == BitPerfectMode.USB_ANDROID && !isSupported -> R.string.bit_perfect_requires_android_14
        this == BitPerfectMode.DAP_EXCLUSIVE && !isSupported -> R.string.bit_perfect_requires_android_8_1
        this == BitPerfectMode.OFF -> R.string.bit_perfect_mode_off_subtitle
        this == BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android_subtitle
        this == BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct_subtitle
        else -> R.string.bit_perfect_mode_dap_exclusive_subtitle
    },
)

/**
 * What the exclusive output is doing now, rather than what was asked of it:
 * a mode can be on while the playing track still goes through the mixer.
 */
@Composable
private fun bitPerfectSubtitle(mode: BitPerfectMode, status: BitPerfectOutput.Status): String = when {
    mode == BitPerfectMode.OFF || !mode.isSupported -> mode.description()
    status.active && status.dacLimited -> stringResource(
        R.string.bit_perfect_status_dac_limited,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.active && !status.exact -> stringResource(
        R.string.bit_perfect_status_inexact,
        status.deviceName.orEmpty(),
    )
    status.active -> stringResource(
        R.string.bit_perfect_status_active,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.fallbackReason != null -> stringResource(R.string.bit_perfect_status_unavailable, status.fallbackReason)
    else -> stringResource(R.string.bit_perfect_status_waiting)
}

// ---- Building blocks --------------------------------------------------------

internal val GroupShape = RoundedCornerShape(14.dp)
internal val GROUP_INSET = 16.dp
internal val ROW_INSET = 16.dp
internal val ICON_SIZE = 22.dp
internal val ICON_GAP = 14.dp

/** Where a row's text starts — dividers are inset to match, as on iOS. */
internal val TEXT_INSET = ROW_INSET + ICON_SIZE + ICON_GAP

/**
 * What is typed into the field under the Settings title, and whether anything
 * on the screen has answered to it.
 *
 * A blank query matches everything, so the screen with the field untouched is
 * the screen as it was before there was a field. Rows ask [matches] as they
 * are composed; the empty state at the foot of the list reads [anyMatch] after
 * every group has had its turn, which is why this is made fresh on each pass
 * rather than remembered.
 */
private class SettingsSearch(
    query: String,
    /** Drawing one category's page rather than the main one: its top bar names it. */
    val inPage: Boolean = false,
) {
    // Trimmed, because a trailing space is a typo rather than a search for
    // something ending in one — and on a phone keyboard it is one keystroke
    // away from every word typed.
    private val needle = query.trim()

    var anyMatch = false
        private set

    fun matches(vararg keywords: String?): Boolean {
        val hit = needle.isEmpty() ||
            keywords.any { it?.contains(needle, ignoreCase = true) == true }
        if (hit) anyMatch = true
        return hit
    }
}

/** Collects the rows of one group that survived the search. */
private class SettingsGroupScope(
    private val search: SettingsSearch,
    private val header: String?,
) {
    class Entry(val divided: Boolean, val content: @Composable () -> Unit)

    val entries = mutableListOf<Entry>()

    /**
     * One searchable setting. [keywords] is everything somebody might type
     * looking for it: its title at least, plus whatever its subtitle or the
     * controls under it say that the title doesn't — "Spotify", say, for the
     * canvas link that lives under Animated cover art.
     *
     * [divided] is false for the rows drawn as part of the row above them
     * rather than as settings in their own right, so they keep hugging their
     * parent when both survive the filter.
     */
    fun row(
        vararg keywords: String?,
        divided: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        // The header counts for every row beneath it: searching "playback"
        // should turn up the playback group entire, not nothing at all.
        if (search.matches(header, *keywords)) entries += Entry(divided, content)
    }
}

/**
 * A [SettingsGroup] whose rows are filtered by the search field, and which
 * takes itself off the screen when none of them are left. Dividers fall
 * between the rows that survived rather than around the gaps left by the ones
 * that didn't, so a filtered card is indistinguishable from a hand-written one.
 *
 * Inline so [content] is not a restartable lambda of its own. It only collects
 * rows into [SettingsGroupScope.entries], and drawing them happens here: as its
 * own recompose scope, a setting it reads — Automix hiding the crossfade
 * slider, say — re-ran it alone, filling a list nothing redrew, and the row
 * only came or went whenever something else recomposed the screen.
 */
@Composable
private inline fun SearchableSettingsGroup(
    search: SettingsSearch,
    header: String? = null,
    footer: String? = null,
    topSpacing: Dp = 26.dp,
    content: @Composable SettingsGroupScope.() -> Unit,
) {
    val scope = SettingsGroupScope(search, header)
    scope.content()
    if (scope.entries.isEmpty()) return
    // A category's page is titled by its large heading; the header over its
    // first card would only say the same word again. The card takes the
    // header's place, straight under the heading, as on Account's page.
    val inPageHeader = header != null && search.inPage
    SettingsGroup(
        header = header.takeUnless { inPageHeader },
        footer = footer,
        topSpacing = if (inPageHeader) 0.dp else topSpacing,
    ) {
        scope.entries.forEachIndexed { index, entry ->
            when {
                index > 0 && entry.divided -> RowDivider()
                // An undivided row is drawn tight to the top because something
                // it belongs to is usually above it. Filtered down to itself it
                // has nothing to sit under, so it is given that room back.
                index == 0 && !entry.divided -> Spacer(Modifier.height(10.dp))
            }
            CompositionLocalProvider(LocalSubRowStandalone provides entry.divided) {
                entry.content()
            }
        }
    }
}

/**
 * The large heading a Settings page leads with, under the bar's own small one —
 * the main page's "Settings", and every page opened from it.
 */
@Composable
internal fun SettingsPageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
    )
}

/**
 * One inset card of rows, with an uppercase header above and an optional
 * plain-language [footer] below. Rows are separated by [RowDivider].
 */
@Composable
internal fun SettingsGroup(
    header: String? = null,
    footer: String? = null,
    /** Room above the card, where there is no [header] to provide it. */
    topSpacing: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    if (header != null) {
        Text(
            text = header,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (MaterialTheme.colorScheme.background.let { it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f }) Color(0xFFAEAEB2) else Color(0xFF6E6E73),
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET,
                top = 22.dp,
                bottom = 10.dp,
            ),
        )
    } else {
        Spacer(Modifier.height(topSpacing))
    }
    val isDark = MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(com.music.bitchord.ui.screens.settings.MochyGroupedCardShape)
            .background(if (isDark) Color(0xFF171718) else Color(0xFFF2F2F7))
            .border(0.6.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.06f else 0.08f), com.music.bitchord.ui.screens.settings.MochyGroupedCardShape),
    ) {
        content()
    }
    if (footer != null) {
        Text(
            text = footer,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET + 4.dp,
                top = 8.dp,
            ),
        )
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = TEXT_INSET),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline,
    )
}

/**
 * A row's description with what tapping the row does set under it in
 * [actionColor] — for rows whose action is too long to sit on the right.
 */
@Composable
private fun SubtitleWithAction(
    subtitle: String,
    action: String,
    actionColor: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 5,
    )
    Text(
        text = action,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = actionColor,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/**
 * The standard row: glyph, title, optional subtitle, and on the right either
 * [trailing] (a switch, say) or the current [value] followed by a chevron.
 *
 * [iconPainter] is for the handful of rows whose glyph is a drawable rather
 * than a Material icon — the Dolby double-D, which is a mark and not something
 * to approximate with the nearest speaker outline. Exactly one of it and [icon]
 * is expected; the painter wins where both are given.
 *
 * [iconContent] takes the glyph's place outright — the account row's avatar —
 * and wins over both.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    value: String? = null,
    badge: String? = null,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    iconContent: (@Composable () -> Unit)? = null,
    animKey: Any? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var tapPulse by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val resolvedAnimKey = animKey ?: value ?: tapPulse
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable {
                        tapPulse++
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconContent != null) {
            iconContent()
        } else if (iconPainter != null) {
            com.music.bitchord.ui.components.AnimatedSettingsIconBadge(
                changeKey = resolvedAnimKey,
                pulseColor = MaterialTheme.colorScheme.onBackground,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE5E5EA)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = iconPainter,
                        contentDescription = null,
                        tint = Color(0xFF1C1C1E),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else if (icon != null) {
            com.music.bitchord.ui.components.AnimatedSettingsIconBadge(
                changeKey = resolvedAnimKey,
                pulseColor = MaterialTheme.colorScheme.onBackground,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE5E5EA)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF1C1C1E),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitleContent != null) {
                subtitleContent()
            } else if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else if (value != null || onClick != null) {
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
            }
            Chevron()
        }
    }
}

/**
 * Whether the [SettingsSubRow] being drawn is a row of its own, under a
 * divider or at the top of its card, rather than hanging off the row above.
 * Set per row by [SearchableSettingsGroup], which knows which rows are divided.
 */
private val LocalSubRowStandalone = staticCompositionLocalOf { false }

/**
 * A toggle that reads as part of the option above it rather than a setting
 * of its own: no icon, no divider, and pulled up close against its parent
 * instead of getting the same breathing room a full [SettingsRow] gets.
 *
 * Also drawn as a plain toggle row of its own, under a divider. There it gets
 * the same gap above its title as below it, or the title sits on the line.
 */
@Composable
internal fun SettingsSubRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    indent: Dp = 0.dp,
    titleMaxLines: Int = 1,
    subtitleEndPadding: Dp = 0.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .alpha(if (enabled) 1f else 0.45f)
            .padding(
                start = ROW_INSET + indent,
                end = ROW_INSET,
                top = if (LocalSubRowStandalone.current) 10.dp else 0.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    modifier = Modifier.padding(end = subtitleEndPadding),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        IosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/** Marks the connection whose ceiling is actually in force right now. */
@Composable
internal fun Badge(text: String) {
    Text(
        text = text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun Chevron() {
    Icon(
        SfIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
    )
}

/** A continuous setting: label and current value on one line, track beneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SliderRow(
    icon: ImageVector,
    title: String,
    value: String,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    subtitle: String? = null,
) {
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
    )
    Column(Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = onSliderValue,
            valueRange = valueRange,
            steps = steps,
            colors = colors,
            // Bare track: the step ticks and the end-stop dot are noise when the
            // value is already spelled out on the line above.
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    colors = colors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                )
            },
            modifier = Modifier.padding(start = ICON_SIZE + ICON_GAP),
        )
    }
}

/** Sign out: centered, accent-coloured, no glyph — the shape of a real one. */
@Composable
internal fun DestructiveRow(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * Sliding pill selector, for the handful of settings with two or three states —
 * and the Search tab's source switcher. See [PillSegmentedControl].
 */
@Composable
internal fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabled: Set<Int> = emptySet(),
) {
    PillSegmentedControl(options, selectedIndex, onSelect, modifier, enabled, disabled)
}

// ---- Pages ------------------------------------------------------------------

/**
 * The groups of Settings that are pages of their own, in the order the main
 * page lists them. Account, Listen Together and Audio quality aren't here:
 * they stay on the main page, where they always were.
 */
enum class SettingsCategory(@param:StringRes val title: Int) {
    DOWNLOADS(R.string.downloads),
    PLAYBACK(R.string.playback),
    CONTENT_PREFERENCES(R.string.content_preferences),
    APPEARANCE(R.string.appearance),
    PERFORMANCE(R.string.performance),
    LOCAL_MUSIC(R.string.local_music),
    STORAGE(R.string.storage),
    YOUR_DATA(R.string.your_data),
    MISCELLANEOUS(R.string.miscellaneous),
    LOCK_SCREEN(R.string.lock_screen),
    LANGUAGE(R.string.language),
    ;

    val icon: ImageVector
        get() = when (this) {
            DOWNLOADS -> SfIcons.Download
            PLAYBACK -> SfIcons.PlayCircle
            CONTENT_PREFERENCES -> SfIcons.Video
            APPEARANCE -> SfIcons.Appearance
            PERFORMANCE -> SfIcons.Performance
            LOCAL_MUSIC -> SfIcons.LibraryMusic
            STORAGE -> SfIcons.Storage
            YOUR_DATA -> SfIcons.YourData
            MISCELLANEOUS -> SfIcons.Miscellaneous
            LOCK_SCREEN -> SfIcons.Lock
            LANGUAGE -> SfIcons.Language
        }
}

/** The settings whose options are a page of their own — see [SettingsChoicePage]. */
enum class SettingsChoiceKind(@param:StringRes val title: Int) {
    AUDIO_QUALITY_WIFI(R.string.on_wifi),
    AUDIO_QUALITY_CELLULAR(R.string.on_mobile_data),
    DOWNLOAD_QUALITY(R.string.download_quality),
    AUTOMIX_PERFORMANCE(R.string.automix_performance),
    BIT_PERFECT(R.string.bit_perfect_output),
    FONT(R.string.font),
}

/**
 * Mochy-Music Settings Layout (ported from MochySettingsScreen.kt & SettingsRecommendations.kt):
 * - RecommendedCard (RoundedCornerShape(24.dp), #1C1C1E) for Spotify Mod Studio quick access
 * - Subtle 0.8.dp horizontal divider
 * - Separate CategoryBubble pills (height = 64.dp, RoundedCornerShape(22.dp), #1C1C1E,
 *   40.dp circular #333338 icon badge, 17.sp SemiBold white title, 12.dp vertical spacing)
 * - About bubble at the very bottom opening Diba's macOS Dark Rounded Window About screen
 */
private val MochyBubbleColor = Color(0xFF171718)
private val MochyIconBgColor = Color(0xFF2C2C30)

@Composable
private fun SettingsCategoryList(
    onOpen: (SettingsCategory) -> Unit,
    onAccountScrobbling: () -> Unit,
    onListenTogether: () -> Unit,
    watchAvailable: Boolean,
    onWearOs: () -> Unit,
    audioQualityExpanded: Boolean,
    onToggleAudioQuality: () -> Unit,
    audioQualityContent: @Composable () -> Unit,
) {
    // Beryl: satu gaya saja, tanpa tombol pengganti kotak/daftar.
    val openCategory: (SettingsCategory) -> Unit = { cat ->
        com.music.bitchord.ui.screens.settings.MochySettingsTransition.clear()
        onOpen(cat)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf(SettingsCategory.PLAYBACK, SettingsCategory.DOWNLOADS).forEach { category ->
                BerylBigCard(
                    icon = category.icon,
                    title = stringResource(category.title),
                    onClick = { openCategory(category) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        BerylSettingsGroup(tr("Sound and display", "Suara dan tampilan")) {
            BerylSettingsRow(SfIcons.GraphicEq, stringResource(R.string.audio_quality), onToggleAudioQuality)
            audioQualityContent()
            listOf(
                SettingsCategory.APPEARANCE,
                SettingsCategory.LANGUAGE,
                SettingsCategory.PERFORMANCE,
                SettingsCategory.LOCK_SCREEN,
                SettingsCategory.CONTENT_PREFERENCES,
            ).forEach { category ->
                BerylSettingsRow(
                    category.icon,
                    stringResource(category.title),
                    { openCategory(category) },
                    divided = category != SettingsCategory.CONTENT_PREFERENCES,
                )
            }
        }

        BerylSettingsGroup(tr("Music and data", "Musik dan data")) {
            BerylSettingsRow(SfIcons.Groups, stringResource(R.string.listen_together), onListenTogether)
            listOf(
                SettingsCategory.LOCAL_MUSIC,
                SettingsCategory.STORAGE,
                SettingsCategory.YOUR_DATA,
                SettingsCategory.MISCELLANEOUS,
            ).forEach { category ->
                BerylSettingsRow(
                    category.icon,
                    stringResource(category.title),
                    { openCategory(category) },
                    divided = category != SettingsCategory.MISCELLANEOUS,
                )
            }
        }

        BerylSettingsGroup(tr("Recap", "Kilas balik")) {
            BerylSettingsRow(
                SfIcons.AutoAwesome,
                "Wrap 2026",
                { com.music.bitchord.ui.SpotifyModState.showRecapModal.value = true },
            )
            BerylSettingsRow(
                Icons.Rounded.Refresh,
                "Rewrap",
                { com.music.bitchord.ui.SpotifyModState.showRewrapModal.value = true },
                divided = false,
            )
        }

        BerylSettingsGroup(tr("App", "Aplikasi")) {
            if (watchAvailable) {
                BerylSettingsRow(SfIcons.Watch, tr("Watch (Wear OS)", "Jam tangan (Wear OS)"), onWearOs)
            }
            BerylSettingsRow(
                Icons.Rounded.Info,
                tr("About", "Tentang"),
                { SpotifyModOverlays.openAbout() },
                divided = false,
            )
        }
    }
}

private val BerylPage = Color(0xFF0E1114)
private val BerylCard = Color(0xFF1A1D21)
private val BerylAccent = Color(0xFF7FE3C4)
private val BerylAccentSoft = Color(0x247FE3C4)
private val BerylSubtle = Color(0xFF969BA2)

@Composable
private fun BerylBigCard(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(BerylCard)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = BerylAccent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BerylSettingsGroup(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        color = BerylSubtle,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BerylCard),
    ) {
        content()
    }
}

/** Baris Pengaturan di dalam kartu kelompok: ikon aksen, judul, dan panah. */
@Composable
private fun BerylSettingsRow(icon: ImageVector, title: String, onClick: () -> Unit, divided: Boolean = true) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = BerylAccent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(text = "\u203A", color = Color(0xFF6B7178), fontSize = 20.sp)
        }
        if (divided) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 50.dp, end = 16.dp)
                    .height(0.8.dp)
                    .background(Color.White.copy(alpha = 0.08f)),
            )
        }
    }
}

@Composable
private fun BerylProfileRow(name: String, subtitle: String, imageUrl: Any?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(BerylCard)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color(0xFF1F4A3F)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = name.take(1).uppercase(), color = BerylAccent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = BerylSubtle, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(text = "\u203A", color = Color(0xFF6E6E74), fontSize = 20.sp)
    }
}

@Composable
private fun MochyGridSectionTitle(
    text: String,
    topPadding: Dp = 20.dp,
) {
    com.music.bitchord.ui.screens.settings.MochyGridSectionHeader(text = text, topPadding = topPadding)
}

@Composable
private fun MochyGridDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(0.8.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
    )
}

@Composable
private fun MochyGridRecommendationItem(
    icon: ImageVector,
    title: String,
    crumb: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.5.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = crumb,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MochyBentoGridCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable BoxScope.() -> Unit = {},
) {
    com.music.bitchord.ui.screens.settings.MochySettingsCard(
        title = title,
        icon = icon,
        selected = selected,
        transformKey = null,
        onClick = onClick,
        modifier = modifier,
        artwork = artwork,
    )
}

@Composable
private fun BoxScope.MochyCardArtworkBars(accent: Color) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithCache {
                val barW = 14.dp.toPx()
                val corner = CornerRadius(barW / 2f, barW / 2f)
                val gap = 20.dp.toPx()
                val baseX = size.width * 0.68f
                val pivot = Offset(size.width * 0.78f, size.height * 0.28f)
                val c1 = accent.copy(alpha = 0.55f)
                val c2 = accent.copy(alpha = 0.85f)
                val c3 = accent.copy(alpha = 0.45f)
                onDrawBehind {
                    rotate(degrees = 18f, pivot = pivot) {
                        drawRoundRect(c1, Offset(baseX - gap, size.height * 0.18f), Size(barW, size.height * 0.52f), corner)
                        drawRoundRect(c2, Offset(baseX, -size.height * 0.06f), Size(barW, size.height * 0.76f), corner)
                        drawRoundRect(c3, Offset(baseX + gap, size.height * 0.08f), Size(barW, size.height * 0.58f), corner)
                    }
                }
            },
    )
}

@Composable
private fun BoxScope.MochyCardArtworkRings(accent: Color) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithCache {
                val center = Offset(size.width * 0.88f, size.height * 0.22f)
                val stroke = Stroke(width = 9.dp.toPx())
                val r1 = 28.dp.toPx()
                val r2 = 50.dp.toPx()
                val c1 = accent.copy(alpha = 0.45f)
                val c2 = accent.copy(alpha = 0.30f)
                onDrawBehind {
                    drawCircle(c1, radius = r1, center = center, style = stroke)
                    drawCircle(c2, radius = r2, center = center, style = stroke)
                }
            },
    )
}

@Composable
private fun BoxScope.MochyCardArtworkWave(accent: Color) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithCache {
                val path = Path().apply {
                    moveTo(size.width * 0.42f, size.height * 0.55f)
                    cubicTo(
                        size.width * 0.58f, size.height * 0.08f,
                        size.width * 0.72f, size.height * 0.82f,
                        size.width * 1.04f, size.height * 0.25f,
                    )
                }
                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                val c = accent.copy(alpha = 0.65f)
                onDrawBehind {
                    drawPath(path = path, color = c, style = stroke)
                }
            },
    )
}

@Composable
private fun BoxScope.MochyCardArtworkDots(accent: Color) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithCache {
                val startX = size.width * 0.64f
                val startY = size.height * 0.16f
                val step = 18.dp.toPx()
                val rad = 5.dp.toPx()
                val cEven = accent.copy(alpha = 0.72f)
                val cOdd = accent.copy(alpha = 0.36f)
                onDrawBehind {
                    for (r in 0..2) {
                        for (c in 0..2) {
                            drawCircle(
                                color = if ((r + c) % 2 == 0) cEven else cOdd,
                                radius = rad,
                                center = Offset(startX + c * step, startY + r * step),
                            )
                        }
                    }
                }
            },
    )
}

@Composable
private fun MochySettingsViewSwitcher(
    isGridView: Boolean,
    onSelectGrid: (Boolean) -> Unit,
) {
    val pillWidth = 132.dp
    val pillHeight = 48.dp
    val innerPad = 4.dp
    val segmentWidth = (pillWidth - innerPad * 2) / 2
    val pillShape = RoundedCornerShape(21.dp)
    val thumbShape = RoundedCornerShape(17.dp)

    val slideFraction by animateFloatAsState(
        targetValue = if (isGridView) 0f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mochySettingsViewPill",
    )

    val isDark = MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    val isId = remember {
        val tag = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: Locale.getDefault().language
        tag.equals("id", ignoreCase = true) || tag.equals("in", ignoreCase = true)
    }
    val fg = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        MochyGridSectionTitle(text = if (isId) "Tampilan Pengaturan" else "Settings View", topPadding = 24.dp)
        Box(
            modifier = Modifier
                .size(width = pillWidth, height = pillHeight)
                .clip(pillShape)
                .background(if (isDark) Color(0xFF232325) else Color(0xFFE5E5EA)),
        ) {
            Box(
                modifier = Modifier
                    .padding(innerPad)
                    .size(width = segmentWidth, height = pillHeight - innerPad * 2)
                    .graphicsLayer {
                        translationX = slideFraction * size.width
                    }
                    .clip(thumbShape)
                    .background(if (isDark) Color(0xFF3E3E42) else Color.White),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .height(16.dp)
                    .background(fg.copy(alpha = 0.22f)),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectGrid(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "Grid View",
                        tint = fg.copy(alpha = if (isGridView) 0.95f else 0.50f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectGrid(false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = "List View",
                        tint = fg.copy(alpha = if (!isGridView) 0.95f else 0.50f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MochyCategoryBubble(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    selected: Boolean = false,
    subtitle: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 480f),
        label = "mochyBubbleScale",
    )
    val isDark = MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    val bubbleBg = when {
        isDark && selected -> Color(0xFF3A3A3E)
        isDark -> MochyBubbleColor
        selected -> Color(0xFFE5E5EA)
        else -> Color(0xFFF2F2F7)
    }
    val badgeBg = if (isDark) MochyIconBgColor else Color(0xFFE2E2E8)
    val fg = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(22.dp))
            .background(bubbleBg)
            .border(0.6.dp, fg.copy(alpha = if (isDark) 0.06f else 0.08f), RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.5.sp,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = fg.copy(alpha = 0.34f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * One of [SettingsChoiceKind]'s settings as a page: its options in a card,
 * the one in force ticked, and what the choice is about in the footer. A pick
 * is saved at once and [onChosen] then leaves the page, as the drawer this
 * replaces closed on one.
 */
@Composable
fun SettingsChoicePage(
    choice: SettingsChoiceKind,
    onChosen: () -> Unit,
    /** Asks before a bit-perfect mode is turned on — see [SettingsScreen]. */
    onConfirmBitPerfect: (BitPerfectMode) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        SettingsPageTitle(stringResource(choice.title))
        when (choice) {
            SettingsChoiceKind.AUDIO_QUALITY_WIFI, SettingsChoiceKind.AUDIO_QUALITY_CELLULAR -> {
                val wifi = choice == SettingsChoiceKind.AUDIO_QUALITY_WIFI
                val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
                val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
                ChoiceGroup(
                    // Best first — the option most people want shouldn't be last.
                    options = AudioQuality.entries.reversed(),
                    selected = if (wifi) wifiQuality else cellularQuality,
                    label = { it.localizedLabel() },
                    detail = { stringResource(R.string.quality_hourly, it.detail, it.hourly) },
                    footer = stringResource(
                        R.string.audio_quality_connection,
                        stringResource(if (wifi) R.string.wifi else R.string.mobile_data).lowercase(Locale.getDefault()),
                    ),
                ) { quality ->
                    // Writes the one ceiling being edited and nothing else —
                    // which sources a rung consults is read per stream off the
                    // connection in force; see [AudioQuality.permits].
                    if (wifi) AppSettings.setAudioQualityWifi(quality) else AppSettings.setAudioQualityCellular(quality)
                    onChosen()
                }
            }

            // Priced per track rather than per hour, unlike the streaming
            // ceilings: a stream is paid for again on every replay, a download
            // once. Same list, different question.
            SettingsChoiceKind.DOWNLOAD_QUALITY -> {
                val selected by AppSettings.downloadQuality.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = DownloadQuality.entries.reversed(),
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { stringResource(R.string.quality_per_track, it.detail, it.perTrack) },
                    footer = stringResource(R.string.download_quality_dialog_subtitle),
                ) { quality ->
                    AppSettings.setDownloadQuality(quality)
                    onChosen()
                }
            }

            SettingsChoiceKind.AUTOMIX_PERFORMANCE -> {
                val selected by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = AutomixPerformanceMode.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = {
                        stringResource(
                            when (it) {
                                AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient_subtitle
                                AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced_subtitle
                                AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance_subtitle
                            },
                        )
                    },
                    footer = stringResource(R.string.automix_performance_warning),
                ) { mode ->
                    AppSettings.setAutomixPerformanceMode(mode)
                    onChosen()
                }
            }

            SettingsChoiceKind.BIT_PERFECT -> {
                val selected by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = BitPerfectMode.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = stringResource(R.string.bit_perfect_sheet_warning),
                    enabled = { it.isSupported },
                ) { mode ->
                    onChosen()
                    // Leaving the mode needs no warning; entering it hands
                    // volume to the DAC, at full scale.
                    if (mode == BitPerfectMode.OFF) AppSettings.setBitPerfectMode(mode) else onConfirmBitPerfect(mode)
                }
            }

            SettingsChoiceKind.FONT -> {
                val selected by AppSettings.appFont.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = AppFont.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = stringResource(R.string.font_footer),
                ) { font ->
                    AppSettings.setAppFont(font)
                    onChosen()
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

/**
 * A card of options, one of them ticked: the body of every choice page. A
 * label and a dimmer line under it per option; [enabled] greys out the ones
 * this device can't take.
 */
@Composable
internal fun <T> ChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    footer: String?,
    detail: (@Composable (T) -> String)? = null,
    enabled: (T) -> Boolean = { true },
    /** Set where the card is one of several on its page rather than the whole of it. */
    header: String? = null,
    onSelect: (T) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    // Every page it is the body of leads with its large heading — see
    // [SettingsPageTitle], whose own bottom padding is all the room it needs.
    SettingsGroup(header = header, footer = footer, topSpacing = 0.dp) {
        options.forEachIndexed { index, option ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = ROW_INSET),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            val available = enabled(option)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = available) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                    .alpha(if (available) 1f else 0.45f)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = ROW_INSET, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    detail?.let {
                        Text(
                            text = it(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (option == selected) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        SfIcons.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsInlineSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = focused || query.isNotBlank()) {
        onQueryChange("")
        focused = false
        focusManager.clearFocus()
    }

    val isDark = MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    val pillBackground by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            isDark && focused -> Color(0xFF1E1E21)
            isDark -> Color(0xFF141416)
            focused -> Color(0xFFE5E5EA)
            else -> Color(0xFFF2F2F7)
        },
        animationSpec = tween(220),
        label = "studiosSettingsSearchBg",
    )
    val textInk = MaterialTheme.colorScheme.onSurface
    val mutedInk = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(pillBackground)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search settings",
            tint = mutedInk,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_search_hint),
                    color = mutedInk.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = textInk, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(textInk),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = { focusManager.clearFocus() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        AnimatedVisibility(
            visible = query.isNotEmpty() || focused,
            enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.8f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.8f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(textInk.copy(alpha = 0.10f))
                        .clickable {
                            onQueryChange("")
                            focused = false
                            focusManager.clearFocus()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = mutedInk,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}


@Composable
private fun karaokeShortfallText(shortfall: com.music.bitchord.playback.karaoke.KaraokeDevice.Shortfall): String {
    val device = com.music.bitchord.playback.karaoke.KaraokeDevice
    return when (shortfall) {
        com.music.bitchord.playback.karaoke.KaraokeDevice.Shortfall.LowRamDevice ->
            stringResource(R.string.karaoke_reason_low_ram)
        is com.music.bitchord.playback.karaoke.KaraokeDevice.Shortfall.Memory ->
            stringResource(R.string.karaoke_reason_memory, "%.1f".format(shortfall.bytes / 1e9), device.REQUIRED_MEMORY_GB)
        is com.music.bitchord.playback.karaoke.KaraokeDevice.Shortfall.Cores ->
            stringResource(R.string.karaoke_reason_cores, shortfall.count, device.REQUIRED_CORES)
        com.music.bitchord.playback.karaoke.KaraokeDevice.Shortfall.Not64Bit ->
            stringResource(R.string.karaoke_reason_32bit)
        is com.music.bitchord.playback.karaoke.KaraokeDevice.Shortfall.TooSlow -> shortfall.speed?.let {
            stringResource(R.string.karaoke_reason_too_slow, "%.2f".format(it), shortfall.threads, "%.1f".format(device.REQUIRED_SPEED))
        } ?: stringResource(R.string.karaoke_reason_too_slow_untimed)
    }
}
