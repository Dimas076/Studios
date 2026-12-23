package com.music.bitchord.auth

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.music.bitchord.R
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.spotify.SpotifyImportTrack
import com.music.bitchord.data.spotify.SpotifyImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

internal val SignInSheetSurface = Color(0xFF1C1C1C)
internal val SignInCardSurface = Color(0xFF2C2C2C)
internal val SignInButtonPrimary = Color(0xFF5E5E5E)
internal val SignInButtonSecondary = Color(0xFF353535)
internal val SignInSubtitle = Color(0xFFBDBDBD)
internal val SignInMuted = Color(0xFF8C8C8C)
internal val SignInError = Color(0xFFFF8A80)

enum class StudiosImportProvider(val label: String) {
    YOUTUBE_MUSIC("YouTube Music"),
    SPOTIFY("Spotify"),
    LINK("Playlist Link"),
}

/** Continuous-corner squircle (superellipse n = 5), matching app icon geometry. */
val StudiosSquircleShape = GenericShape { size, _ -> addPath(buildSquirclePath(size)) }

private fun buildSquirclePath(size: Size): Path {
    val path = Path()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.width / 2f
    val ry = size.height / 2f
    val n = 5.0
    val steps = 64
    for (i in 0..steps) {
        val t = 2.0 * Math.PI * i / steps
        val c = cos(t)
        val s = sin(t)
        val x = cx + rx * sign(c) * abs(c).pow(2.0 / n)
        val y = cy + ry * sign(s) * abs(s).pow(2.0 / n)
        if (i == 0) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat())
    }
    path.close()
    return path
}

@Composable
fun StudiosProviderSquircle(
    provider: StudiosImportProvider,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val bg: Brush = when (provider) {
        StudiosImportProvider.YOUTUBE_MUSIC -> SolidColor(Color(0xFFFF0000))
        StudiosImportProvider.SPOTIFY -> SolidColor(Color(0xFF191414))
        StudiosImportProvider.LINK -> Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF262626)))
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(StudiosSquircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        when (provider) {
            StudiosImportProvider.YOUTUBE_MUSIC -> {
                Box(
                    modifier = Modifier
                        .size(size * 0.62f)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = provider.label,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.44f),
                    )
                }
            }

            StudiosImportProvider.SPOTIFY -> {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = provider.label,
                    tint = Color(0xFF1DB954),
                    modifier = Modifier.size(size * 0.56f),
                )
            }

            StudiosImportProvider.LINK -> {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = provider.label,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
    }
}

@Composable
fun StudiosBrowserSheetBar(
    icon: @Composable () -> Unit,
    title: String,
    url: String,
    onClose: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val displayUrl = remember(url) {
        runCatching {
            val uri = Uri.parse(url)
            val host = uri.host.orEmpty().removePrefix("www.")
            if (host.isNotBlank()) host else url
        }.getOrDefault(url)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.025).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = displayUrl,
                color = SignInMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingAction != null) {
            Spacer(Modifier.width(8.dp))
            trailingAction()
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(SignInCardSurface)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.close),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Full-bleed bottom sheet for Google / YouTube Music Sign-In & Sync.
 * Replaces the legacy login dialog everywhere in STUDIOS.
 */
@Composable
fun StudiosYouTubeSignInSheet(
    mode: WebSessionMode,
    initialCookie: String?,
    onCaptured: (CapturedSession, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    var captureRequest by remember(mode) { mutableIntStateOf(0) }
    var captureFailed by remember(mode) { mutableStateOf(false) }
    var pageReady by remember(mode) { mutableStateOf(false) }
    var confirming by remember(mode) { mutableStateOf(false) }
    var loadProgress by remember(mode) { mutableFloatStateOf(0.08f) }
    var currentUrl by remember(mode) {
        mutableStateOf(
            if (mode == WebSessionMode.SIGN_IN) "https://accounts.google.com"
            else "https://music.youtube.com",
        )
    }

    val pageHeight = (LocalConfiguration.current.screenHeightDp * 0.80f).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(650f)
            .background(Color.Black.copy(alpha = 0.66f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 2 } +
                fadeIn(tween(260)),
            exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 } +
                fadeOut(tween(200)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SignInSheetSurface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding(),
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                )

                StudiosBrowserSheetBar(
                    icon = { StudiosProviderSquircle(StudiosImportProvider.YOUTUBE_MUSIC, size = 38.dp) },
                    title = when (mode) {
                        WebSessionMode.SIGN_IN -> "Sign in to YouTube Music"
                        WebSessionMode.SWITCH_CHANNEL -> stringResource(R.string.choose_profile)
                    },
                    url = if (captureFailed) "Unable to confirm profile — try again" else currentUrl,
                    onClose = onDismiss,
                    trailingAction = if (pageReady) {
                        {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable(enabled = !confirming) {
                                        captureFailed = false
                                        confirming = true
                                        captureRequest++
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = if (confirming) "Syncing…" else "Sync",
                                    color = Color(0xFF141414),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else null,
                )

                Spacer(Modifier.height(10.dp))

                if (loadProgress < 0.99f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color.White.copy(alpha = 0.08f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(loadProgress.coerceIn(0.08f, 1f))
                                .background(Color.White),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.07f)),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pageHeight),
                ) {
                    YtMusicLoginScreen(
                        mode = mode,
                        modifier = Modifier.fillMaxSize(),
                        initialCookie = initialCookie,
                        captureRequest = captureRequest,
                        onLoadProgress = { loadProgress = it },
                        onUrlChange = { currentUrl = it },
                        onPageReady = { pageReady = it },
                        onCaptureUnavailable = {
                            confirming = false
                            captureFailed = true
                        },
                        onCaptured = { session ->
                            confirming = true
                            onCaptured(session) { accepted ->
                                confirming = false
                                if (!accepted) captureFailed = true
                            }
                        },
                    )
                    if (loadProgress < 0.30f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(SignInSheetSurface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "Opening Google Sign-In…",
                                    color = SignInSubtitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val IMPORT_LANGUAGES = listOf(
    "No Preference",
    "English",
    "Indonesian",
    "Japanese",
    "Korean",
    "Hindi",
    "Multilingual",
)

private enum class ImportSheetStep { PROVIDERS, SPOTIFY_LINK }

/**
 * Unified Import & Sync Bottom Sheet ported from the new design system.
 * Supports YouTube Music account sync and Spotify playlist link matching.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudiosImportProvidersSheet(
    signedIn: Boolean,
    onSignInYouTube: () -> Unit,
    onImported: (title: String, privacy: PlaylistPrivacy, songs: List<Song>) -> Unit,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableStateOf(ImportSheetStep.PROVIDERS) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    BackHandler {
        if (step == ImportSheetStep.SPOTIFY_LINK) step = ImportSheetStep.PROVIDERS
        else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(620f)
            .background(Color.Black.copy(alpha = 0.66f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(240)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(180)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SignInSheetSurface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                )
                Spacer(Modifier.height(16.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        val slideIn = slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) {
                            if (forward) it / 4 else -it / 4
                        } + fadeIn(tween(240))
                        val slideOut = slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                            if (forward) -it / 5 else it / 5
                        } + fadeOut(tween(180))
                        slideIn togetherWith slideOut
                    },
                    label = "importSheetStep",
                ) { activeStep ->
                    when (activeStep) {
                        ImportSheetStep.PROVIDERS -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "Import & Sync",
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.035).em,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Bring your playlists and library into STUDIOS.",
                                            color = SignInSubtitle,
                                            fontSize = 13.5.sp,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(SignInCardSurface)
                                            .clickable(onClick = onDismiss),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.close),
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(20.dp))

                                Text(
                                    text = "SYNC ACCOUNT",
                                    color = SignInMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.08.em,
                                )
                                Spacer(Modifier.height(8.dp))

                                ImportProviderCardRow(
                                    provider = StudiosImportProvider.YOUTUBE_MUSIC,
                                    title = "YouTube Music",
                                    subtitle = if (signedIn) "Connected · Tap to switch or re-sync" else "Sign in with Google to sync library",
                                    connected = signedIn,
                                    onClick = {
                                        onDismiss()
                                        onSignInYouTube()
                                    },
                                )

                                Spacer(Modifier.height(18.dp))

                                Text(
                                    text = "IMPORT BY PLAYLIST LINK",
                                    color = SignInMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.08.em,
                                )
                                Spacer(Modifier.height(8.dp))

                                ImportProviderCardRow(
                                    provider = StudiosImportProvider.SPOTIFY,
                                    title = "Spotify Playlist",
                                    subtitle = "Paste any public Spotify playlist URL",
                                    connected = false,
                                    onClick = { step = ImportSheetStep.SPOTIFY_LINK },
                                )

                                Spacer(Modifier.height(12.dp))
                            }
                        }

                        ImportSheetStep.SPOTIFY_LINK -> {
                            SpotifyLinkImportBody(
                                signedIn = signedIn,
                                onBack = { step = ImportSheetStep.PROVIDERS },
                                onImported = onImported,
                                onDone = onDismiss,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ImportProviderCardRow(
    provider: StudiosImportProvider,
    title: String,
    subtitle: String,
    connected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SignInCardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StudiosProviderSquircle(provider = provider, size = 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.02).em,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = if (connected) Color(0xFF7BE89A) else SignInMuted,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (connected) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF284732)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF7BE89A),
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SignInMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpotifyLinkImportBody(
    signedIn: Boolean,
    onBack: () -> Unit,
    onImported: (title: String, privacy: PlaylistPrivacy, songs: List<Song>) -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(PlaylistPrivacy.PRIVATE) }
    var selectedLanguage by remember { mutableStateOf("No Preference") }
    var working by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var unmatched by remember { mutableStateOf<List<SpotifyImportTrack>?>(null) }

    fun startImport() {
        val id = SpotifyImporter.extractPlaylistId(link)
        if (id == null) {
            status = context.getString(R.string.spotify_import_invalid)
            failed = true
            return
        }
        working = true
        failed = false
        progress = 0.08f
        status = context.getString(R.string.spotify_import_fetching)
        scope.launch {
            try {
                val (name, tracks) = SpotifyImporter.fetchPlaylistTracks(id)
                val (songs, missed) = SpotifyImporter.resolveToSongs(tracks, selectedLanguage) { done, total ->
                    progress = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0.1f, 1f) else 0.5f
                    status = context.getString(R.string.spotify_import_matching, done, total)
                }
                if (songs.isEmpty()) error(context.getString(R.string.spotify_import_none))
                onImported(name, privacy, songs)
                if (missed.isEmpty()) onDone() else unmatched = missed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = context.getString(R.string.spotify_import_failed, e.message.orEmpty())
                failed = true
            }
            working = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SignInCardSurface)
                    .clickable(enabled = !working, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            StudiosProviderSquircle(StudiosImportProvider.SPOTIFY, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Import Spotify Playlist",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em,
            )
        }

        Spacer(Modifier.height(14.dp))

        val missed = unmatched
        if (missed != null) {
            Text(
                text = stringResource(R.string.spotify_import_unmatched, missed.size),
                color = SignInSubtitle,
                fontSize = 13.5.sp,
            )
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SignInCardSurface)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                missed.forEach { track ->
                    Text(
                        text = if (track.artist.isBlank()) track.title else "${track.title} · ${track.artist}",
                        color = SignInMuted,
                        fontSize = 12.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(SignInButtonPrimary)
                    .clickable(onClick = onDone),
                contentAlignment = Alignment.Center,
            ) {
                Text("Done", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Text(
                text = status ?: if (signedIn) {
                    "Paste a public Spotify playlist link and STUDIOS will match and sync it to your library."
                } else {
                    "Paste a public Spotify playlist link and STUDIOS will match and save it on this device."
                },
                color = when {
                    failed -> SignInError
                    working -> Color.White
                    else -> SignInSubtitle
                },
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SignInCardSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (link.isEmpty()) {
                    Text(
                        text = "https://open.spotify.com/playlist/...",
                        color = SignInMuted,
                        fontSize = 14.5.sp,
                    )
                }
                BasicTextField(
                    value = link,
                    onValueChange = {
                        link = it
                        if (failed) {
                            failed = false
                            status = null
                        }
                    },
                    enabled = !working,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = {
                        if (link.isNotBlank() && !working) startImport()
                    }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (working) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(SignInCardSurface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "MATCH LANGUAGE",
                color = SignInMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.08.em,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IMPORT_LANGUAGES.forEach { lang ->
                    val selected = selectedLanguage == lang
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) Color.White else SignInCardSurface)
                            .clickable(enabled = !working) { selectedLanguage = lang }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = lang,
                            color = if (selected) Color(0xFF141414) else SignInSubtitle,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (signedIn) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "PLAYLIST PRIVACY",
                    color = SignInMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.08.em,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        PlaylistPrivacy.PRIVATE to "Private",
                        PlaylistPrivacy.UNLISTED to "Unlisted",
                        PlaylistPrivacy.PUBLIC to "Public",
                    ).forEach { (option, label) ->
                        val selected = privacy == option
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White else SignInCardSurface)
                                .clickable(enabled = !working) { privacy = option }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF141414) else SignInSubtitle,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(if (link.isNotBlank() && !working) SignInButtonPrimary else SignInButtonSecondary)
                    .clickable(enabled = link.isNotBlank() && !working) { startImport() },
                contentAlignment = Alignment.Center,
            ) {
                if (working) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = "Import playlist",
                        color = if (link.isNotBlank()) Color.White else SignInMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
