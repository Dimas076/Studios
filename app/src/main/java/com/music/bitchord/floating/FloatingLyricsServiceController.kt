package com.music.bitchord.floating

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.music.bitchord.MainActivity
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean-room Service-hosted Floating Lyrics Controller owned by [com.music.bitchord.playback.PlaybackService].
 *
 * Visibility gate (ALL must be true):
 * 1. Feature toggle enabled (`SpotifyModState.floatingLyricsEnabled`)
 * 2. Overlay permission granted (`Settings.canDrawOverlays`)
 * 3. App is in background (`SpotifyModState.isAppInBackground`)
 * 4. Active track exists (`SpotifyModState.floatingSongTitle.isNotBlank()`)
 * 5. Screen is ON (`ACTION_SCREEN_ON/OFF` + `PowerManager.isInteractive`)
 * 6. Not dismissed for current background session (`floatingLyricsDismissed == false`; reset on app open)
 *
 * Zero periodic work runs when hidden. Safely tears down all receivers, coroutines, and
 * WindowManager overlays on `onTaskRemoved` / `onDestroy` or if permission is revoked.
 */
object FloatingLyricsServiceController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var serviceContext: Context? = null
    private var scope: CoroutineScope? = null
    private var observerJob: Job? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var configCallback: ComponentCallbacks? = null

    private val screenOnState = kotlinx.coroutines.flow.MutableStateFlow(true)
    @Volatile private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val appCtx = context.applicationContext
        serviceContext = appCtx

        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        screenOnState.value = pm?.isInteractive ?: true

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_ON -> screenOnState.value = true
                    Intent.ACTION_SCREEN_OFF -> screenOnState.value = false
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                appCtx,
                receiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        screenReceiver = receiver

        val cfgCb = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                mainHandler.post { mochyWindow?.clampToScreen() }
            }
            override fun onLowMemory() = Unit
        }
        runCatching { appCtx.registerComponentCallbacks(cfgCb) }
        configCallback = cfgCb

        val cs = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = cs
        observerJob = cs.launch {
            combine(
                SpotifyModState.floatingLyricsEnabled,
                SpotifyModState.isAppInBackground,
                SpotifyModState.floatingSongTitle,
                screenOnState,
                SpotifyModState.floatingLyricsDismissed,
            ) { enabled, inBg, title, screenOn, dismissed ->
                // Reset session close flag whenever user returns to app foreground
                if (!inBg && dismissed) {
                    SpotifyModState.floatingLyricsDismissed.value = false
                }
                val hasPerm = canDrawOverlays(appCtx)
                if (enabled && !hasPerm) {
                    // Permission revoked at runtime -> turn switch off cleanly without crashing
                    SpotifyModState.floatingLyricsEnabled.value = false
                }
                enabled && hasPerm && inBg && title.isNotBlank() && screenOn && !dismissed
            }.collect { shouldShow ->
                if (shouldShow) showOverlay(appCtx) else hideOverlay()
            }
        }
    }

    fun stop() {
        started = false
        observerJob?.cancel()
        observerJob = null
        scope?.cancel()
        scope = null
        val ctx = serviceContext
        screenReceiver?.let { r -> runCatching { ctx?.unregisterReceiver(r) } }
        screenReceiver = null
        configCallback?.let { cb -> runCatching { ctx?.unregisterComponentCallbacks(cb) } }
        configCallback = null
        mainHandler.post { hideOverlay() }
        serviceContext = null
    }

    fun canDrawOverlays(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    private var mochyWindow: com.music.bitchord.floating.mochy.MochyPillWindow? = null
    private var mochyPollJob: Job? = null
    private var lastAccentUrl: String? = null
    private val mochyState = com.music.bitchord.floating.mochy.MochyPillState()

    private fun showOverlay(context: Context) {
        if (mochyWindow != null) return
        if (!canDrawOverlays(context)) return
        val listener = object : com.music.bitchord.floating.mochy.MochyPillWindowListener {
            override fun onDocked(end: Boolean) {
                mochyState.dockEnd = end
                SpotifyModState.floatingLyricsDockRight.value = end
            }

            override fun onDragStarted() {
                mochyState.expanded = false
                mochyState.tucked = true
                mochyState.lifted = true
            }

            override fun onSettling() {
                mochyState.tucked = false
                mochyState.lifted = false
            }

            override fun onMoved(x: Int, y: Int) {
                SpotifyModState.floatingLyricsPosX.value = x
                SpotifyModState.floatingLyricsPosY.value = y
                SpotifyModPrefs.saveAll()
            }

            override fun onDropped(drop: com.music.bitchord.floating.mochy.MochyPillDrop) {
                SpotifyModState.floatingLyricsDismissed.value = true
                if (drop == com.music.bitchord.floating.mochy.MochyPillDrop.NEVER) {
                    SpotifyModState.floatingLyricsEnabled.value = false
                    SpotifyModPrefs.saveAll()
                    android.widget.Toast.makeText(
                        context,
                        com.music.bitchord.ui.trNow("Floating lyrics turned off", "Lirik mengambang dimatikan"),
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
                hideOverlay()
            }

            override fun onTouched() {
                if (mochyState.expanded) mochyState.touchTick++
            }

            override fun onTouchedOutside() {
                mochyState.expanded = false
            }
        }
        val savedX = SpotifyModState.floatingLyricsPosX.value.takeIf { it > 0 }
        val savedY = SpotifyModState.floatingLyricsPosY.value.takeIf { it > 0 }
        val win = com.music.bitchord.floating.mochy.MochyPillWindow(context, savedX, savedY, listener)
        val host = object : com.music.bitchord.floating.mochy.MochyPillHost {
            override fun reserveFrame(shape: com.music.bitchord.floating.mochy.MochyPillShape) = win.reserveFrame(shape)
            override fun fitFrame(shape: com.music.bitchord.floating.mochy.MochyPillShape) = win.fitFrame(shape)
            override fun openApp() {
                mochyState.expanded = false
                val open = Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                runCatching { context.startActivity(open) }
            }
            override fun togglePlay() = com.music.bitchord.playback.PlaybackHyperIslandBridge.togglePlayPause()
            override fun seekTo(positionMs: Long) = com.music.bitchord.playback.PlaybackHyperIslandBridge.seekTo(positionMs)
        }
        if (!win.show { com.music.bitchord.floating.mochy.MochyFloatingPill(mochyState, win.metrics, host) }) return
        mochyWindow = win
        mochyPollJob?.cancel()
        mochyPollJob = scope?.launch {
            while (true) {
                val snap = com.music.bitchord.playback.PlaybackHyperIslandBridge.readLockScreenSnapshot()
                val nowUptime = android.os.SystemClock.elapsedRealtime()
                if (snap != null) {
                    mochyState.title = snap.title.ifBlank { SpotifyModState.floatingSongTitle.value }
                    mochyState.artist = snap.artist.ifBlank { SpotifyModState.floatingSongArtist.value }
                    mochyState.artworkUrl = snap.artworkUrl ?: SpotifyModState.floatingArtworkUrl.value
                    mochyState.durationMs = snap.durationMs
                    mochyState.positionMs = snap.positionMs
                    mochyState.positionAnchorUptimeMs = nowUptime
                    mochyState.playing = snap.isPlaying
                    mochyState.lyrics = snap.lyrics
                    mochyState.currentLineFallback = SpotifyModState.floatingCurrentLine.value
                } else {
                    mochyState.title = SpotifyModState.floatingSongTitle.value
                    mochyState.artist = SpotifyModState.floatingSongArtist.value
                    mochyState.artworkUrl = SpotifyModState.floatingArtworkUrl.value
                    mochyState.positionMs = SpotifyModState.livePositionReader?.invoke() ?: mochyState.positionMs
                    mochyState.positionAnchorUptimeMs = nowUptime
                    mochyState.playing = SpotifyModState.floatingIsPlaying.value
                    mochyState.currentLineFallback = SpotifyModState.floatingCurrentLine.value
                }
                val url = mochyState.artworkUrl
                if (!url.isNullOrBlank() && url != lastAccentUrl) {
                    lastAccentUrl = url
                    launch {
                        com.music.bitchord.floating.mochy.extractMochyCoverAccent(context, url)?.let { c ->
                            mochyState.accent = c
                        }
                    }
                }
                delay(if (mochyState.playing) 220L else 500L)
            }
        }
    }

    private fun hideOverlay() {
        mochyPollJob?.cancel()
        mochyPollJob = null
        mochyWindow?.remove()
        mochyWindow = null
        mochyState.expanded = false
        mochyState.tucked = false
        mochyState.lifted = false
    }
}


