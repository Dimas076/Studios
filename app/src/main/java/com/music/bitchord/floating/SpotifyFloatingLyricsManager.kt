package com.music.bitchord.floating

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.music.bitchord.MainActivity
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.SpotifyModState
import java.net.URL
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Authentic Mochy-style Floating Lyrics Pill:
 * - Circular 62dp album cover on the left (lifts to 1.08x while dragging)
 * - Speech-bubble lyrics pill (18dp rounded + pointed tail toward cover) popping out with 90ms stagger
 * - Bubble tucks smoothly behind the circular cover while dragging, then pops back out on release
 * - Tap opens sleek expanded Play/Pause + live progress bar, auto-collapsing after 4.5s
 * - Long-press opens STUDIOS
 */
object SpotifyFloatingLyricsManager {
    @Volatile private var mochyOverlay: MochyFloatingPillOverlay? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgExecutor = Executors.newSingleThreadExecutor()
    private val lineInterpolator = DecelerateInterpolator(2.1f)
    private val popInterpolator = OvershootInterpolator(1.5f)

    private var windowManager: WindowManager? = null
    private var rootFrame: FrameLayout? = null
    private var coverView: ImageView? = null
    private var bubbleFrame: LinearLayout? = null
    private var lyricText: TextView? = null
    private var subText: TextView? = null
    private var controlsRow: LinearLayout? = null
    private var playPauseBtn: TextView? = null
    private var progressFill: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var onPlayPauseCallback: (() -> Unit)? = null
    private var appContext: Context? = null
    private var lastAnimatedLyric: String = ""
    private var lastAppliedThemeKey: String = ""
    private var lastLoadedArtUrl: String = ""
    private var isExpanded: Boolean = false
    private var isTucked: Boolean = false

    private val autoCollapseRunnable = Runnable { setExpanded(false) }

    data class FloatingTheme(
        val id: String,
        val label: String,
        val bgColor: Int,
        val strokeColor: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val dotColor: Int,
    )

    val themes: List<FloatingTheme> = listOf(
        FloatingTheme(
            id = "PEARL_BUBBLE",
            label = "Pearl Bubble",
            bgColor = Color.rgb(232, 238, 241),
            strokeColor = Color.argb(30, 0, 0, 0),
            primaryText = Color.rgb(13, 13, 14),
            secondaryText = Color.argb(118, 13, 13, 14),
            dotColor = Color.rgb(13, 13, 14),
        ),
        FloatingTheme(
            id = "GLASS_DARK",
            label = "Obsidian Bubble",
            bgColor = Color.rgb(24, 24, 28),
            strokeColor = Color.argb(46, 255, 255, 255),
            primaryText = Color.WHITE,
            secondaryText = Color.argb(122, 255, 255, 255),
            dotColor = Color.WHITE,
        ),
        FloatingTheme(
            id = "AMOLED",
            label = "Pure Black",
            bgColor = Color.rgb(0, 0, 0),
            strokeColor = Color.argb(42, 255, 255, 255),
            primaryText = Color.WHITE,
            secondaryText = Color.argb(122, 235, 235, 240),
            dotColor = Color.WHITE,
        ),
        FloatingTheme(
            id = "FROSTED_LIGHT",
            label = "Frosted Light",
            bgColor = Color.rgb(245, 245, 248),
            strokeColor = Color.argb(36, 0, 0, 0),
            primaryText = Color.rgb(18, 18, 22),
            secondaryText = Color.argb(132, 20, 20, 28),
            dotColor = Color.rgb(24, 24, 28),
        ),
        FloatingTheme(
            id = "WARM_SUNSET",
            label = "Warm Vinyl",
            bgColor = Color.rgb(38, 24, 20),
            strokeColor = Color.argb(85, 255, 195, 130),
            primaryText = Color.rgb(255, 245, 234),
            secondaryText = Color.argb(148, 255, 206, 158),
            dotColor = Color.rgb(255, 178, 92),
        ),
    )

    private fun currentTheme(): FloatingTheme {
        val id = SpotifyModState.floatingLyricsTheme.value
        return themes.firstOrNull { it.id == id } ?: themes.first()
    }

    fun canDrawOverlays(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    fun requestOverlayPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun attachPlayPauseHandler(handler: () -> Unit) {
        onPlayPauseCallback = handler
    }

    fun syncState(context: Context) {
        appContext = context.applicationContext
        mainHandler.post {
            if (SpotifyModState.floatingLyricsEnabled.value && canDrawOverlays(context)) {
                FloatingLyricsServiceController.start(context.applicationContext)
            } else {
                hide()
            }
            if (SpotifyModState.dynamicIslandLyricsEnabled.value) {
                XiaomiHyperIslandLyrics.update(
                    context = context,
                    lyricLine = SpotifyModState.floatingCurrentLine.value,
                    title = SpotifyModState.floatingSongTitle.value,
                    artist = SpotifyModState.floatingSongArtist.value,
                    isPlaying = SpotifyModState.floatingIsPlaying.value,
                    positionMs = SpotifyModState.livePositionReader?.invoke() ?: 0L,
                    durationMs = SpotifyModState.floatingDurationMs.value,
                )
            } else {
                XiaomiHyperIslandLyrics.cancel(context)
            }
            updateContent()
        }
    }

    private fun setTucked(tuck: Boolean) {
        if (isTucked == tuck) return
        isTucked = tuck
        val bubble = bubbleFrame ?: return
        val cover = coverView ?: return
        val dp = bubble.resources.displayMetrics.density
        if (tuck) {
            bubble.animate().cancel()
            bubble.animate()
                .translationX(-18f * dp)
                .scaleX(0.72f)
                .scaleY(0.72f)
                .alpha(0f)
                .setDuration(180L)
                .setInterpolator(lineInterpolator)
                .start()
            cover.animate().scaleX(1.08f).scaleY(1.08f).setDuration(160L).start()
        } else {
            bubble.animate().cancel()
            bubble.animate()
                .translationX(0f)
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(280L)
                .setInterpolator(popInterpolator)
                .start()
            cover.animate().scaleX(1f).scaleY(1f).setDuration(220L).setInterpolator(popInterpolator).start()
        }
    }

    private fun setExpanded(open: Boolean) {
        isExpanded = open
        val row = controlsRow ?: return
        mainHandler.removeCallbacks(autoCollapseRunnable)
        if (open) {
            row.visibility = View.VISIBLE
            row.alpha = 0f
            row.animate().alpha(1f).setDuration(240L).start()
            mainHandler.postDelayed(autoCollapseRunnable, 4500L)
        } else {
            row.animate().alpha(0f).setDuration(180L).withEndAction {
                row.visibility = View.GONE
            }.start()
        }
    }

    fun updateContent() {
        mainHandler.post {
            val lt = lyricText ?: return@post
            val st = subText ?: return@post
            val bubble = bubbleFrame ?: return@post
            val bar = progressFill
            val pp = playPauseBtn

            val line = SpotifyModState.floatingCurrentLine.value.trim()
            val title = SpotifyModState.floatingSongTitle.value.trim()
            val artist = SpotifyModState.floatingSongArtist.value.trim()
            val playing = SpotifyModState.floatingIsPlaying.value
            val posMs = SpotifyModState.livePositionReader?.invoke() ?: 0L
            val durMs = SpotifyModState.floatingDurationMs.value

            val primary = when {
                line.isNotEmpty() -> line
                title.isNotEmpty() -> title
                else -> "Beryl · Lyrics"
            }
            val secondary = when {
                title.isNotEmpty() && artist.isNotEmpty() -> "$title · $artist"
                title.isNotEmpty() -> title
                else -> "Tap for controls · Drag cover"
            }

            if (primary != lastAnimatedLyric) {
                lastAnimatedLyric = primary
                val dp = lt.resources.displayMetrics.density
                lt.animate().cancel()
                lt.alpha = 0f
                lt.translationY = 10f * dp
                lt.text = primary
                lt.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(280L)
                    .setInterpolator(lineInterpolator)
                    .start()
            }
            if (st.text.toString() != secondary) {
                st.text = secondary
            }
            pp?.text = if (playing) "❚❚" else "▶"

            if (bar != null && durMs > 0L) {
                bar.pivotX = 0f
                bar.scaleX = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
            }

            val artUrl = SpotifyModState.floatingArtworkUrl.value.orEmpty().trim()
            if (artUrl.isNotEmpty() && artUrl != lastLoadedArtUrl) {
                lastLoadedArtUrl = artUrl
                bgExecutor.execute {
                    val bmp = runCatching {
                        URL(artUrl).openStream().use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                    if (bmp != null) {
                        mainHandler.post { coverView?.setImageBitmap(bmp) }
                    }
                }
            }

            val floatSize = SpotifyModState.floatingLyricsFontSizeSp.value
            lt.setTextSize(TypedValue.COMPLEX_UNIT_SP, floatSize)
            st.setTextSize(TypedValue.COMPLEX_UNIT_SP, floatSize * 0.8f)

            val theme = currentTheme()
            val alphaFloat = SpotifyModState.floatingLyricsOpacity.value.coerceIn(0.55f, 1f)
            val themeKey = "${theme.id}_${(alphaFloat * 100).toInt()}"
            if (themeKey != lastAppliedThemeKey) {
                lastAppliedThemeKey = themeKey
                applyThemeToViews(bubble, lt, st, pp, bar, theme, alphaFloat)
            }
        }
    }

    private fun applyThemeToViews(
        bubble: LinearLayout,
        lt: TextView,
        st: TextView,
        pp: TextView?,
        bar: View?,
        theme: FloatingTheme,
        opacity: Float,
    ) {
        val dp = bubble.resources.displayMetrics.density
        val bgAlpha = (opacity * 246f).toInt().coerceIn(140, 252)
        val fill = Color.argb(bgAlpha, Color.red(theme.bgColor), Color.green(theme.bgColor), Color.blue(theme.bgColor))
        bubble.background = SpeechBubbleDrawable(fill, theme.strokeColor, 18f * dp, 8f * dp, 13f * dp)
        lt.setTextColor(theme.primaryText)
        st.setTextColor(theme.secondaryText)
        pp?.setTextColor(theme.primaryText)
        bar?.setBackgroundColor(Color.argb(145, Color.red(theme.primaryText), Color.green(theme.primaryText), Color.blue(theme.primaryText)))
    }

    private fun show(context: Context) {
        if (rootFrame != null) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm
        val dm = context.resources.displayMetrics
        val dp = dm.density
        val coverPx = (56f * dp).toInt()
        val bubbleWidthPx = (dm.widthPixels * 0.68f).toInt().coerceIn((180f * dp).toInt(), (268f * dp).toInt())

        val frame = FrameLayout(context)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6f * dp).toInt(), (6f * dp).toInt(), (6f * dp).toInt(), (6f * dp).toInt())
        }

        // Circular Album Cover (Mochy FloatingPill 62dp cover anchor)
        val cover = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams(coverPx, coverPx)
            elevation = 10f * dp
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(42, 44, 50))
            }
            outlineProvider = ViewOutlineProvider.BACKGROUND
            clipToOutline = true
        }

        // Speech-Bubble Lyrics Pill with tail pointing to the cover
        val bubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            elevation = 10f * dp
            layoutParams = LinearLayout.LayoutParams(bubbleWidthPx, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = (4f * dp).toInt()
            }
            setPadding((18f * dp).toInt(), (10f * dp).toInt(), (14f * dp).toInt(), (10f * dp).toInt())
        }

        val primaryTv = TextView(context).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            letterSpacing = -0.02f
        }

        val secondaryTv = TextView(context).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setPadding(0, (2f * dp).toInt(), 0, 0)
        }

        // Expandable controls + progress bar (revealed on tap, auto-collapses after 4.5s)
        val ctrlRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(0, (8f * dp).toInt(), 0, 0)
        }

        val ppBtn = TextView(context).apply {
            text = "▶"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((4f * dp).toInt(), (2f * dp).toInt(), (10f * dp).toInt(), (2f * dp).toInt())
            setOnClickListener {
                onPlayPauseCallback?.invoke()
                setExpanded(true) // reset auto-collapse timer
            }
        }

        val progressTrack = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, (3.5f * dp).toInt().coerceAtLeast(3), 1f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 4f * dp
                setColor(Color.argb(42, 128, 128, 128))
            }
        }
        val progressBar = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            scaleX = 0f
        }
        progressTrack.addView(progressBar)

        val closeTv = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(Color.argb(160, 128, 128, 128))
            setPadding((10f * dp).toInt(), (2f * dp).toInt(), (2f * dp).toInt(), (2f * dp).toInt())
            setOnClickListener {
                SpotifyModState.floatingLyricsEnabled.value = false
                SpotifyModPrefs.saveAll()
                hide()
            }
        }

        ctrlRow.addView(ppBtn)
        ctrlRow.addView(progressTrack)
        ctrlRow.addView(closeTv)

        bubble.addView(primaryTv)
        bubble.addView(secondaryTv)
        bubble.addView(ctrlRow)

        row.addView(cover)
        row.addView(bubble)
        frame.addView(row)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (14f * dp).toInt()
            y = (96f * dp).toInt()
        }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        var downTime = 0L
        var longPressTriggered = false
        val longPressRunnable = Runnable {
            if (!moved) {
                longPressTriggered = true
                runCatching {
                    val intent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    context.startActivity(intent)
                }
            }
        }

        row.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    startX = lp.x
                    startY = lp.y
                    moved = false
                    longPressTriggered = false
                    downTime = System.currentTimeMillis()
                    mainHandler.postDelayed(longPressRunnable, 480L)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downRawX).toInt()
                    val dy = (ev.rawY - downRawY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        if (!moved) {
                            moved = true
                            mainHandler.removeCallbacks(longPressRunnable)
                            // Mochy LiftScale (1.08x) + tuck-into-cover animation while carrying the pill!
                            cover.animate().scaleX(1.08f).scaleY(1.08f).setDuration(140L).start()
                            setTucked(true)
                        }
                        lp.x = (startX + dx).coerceIn(0, (dm.widthPixels - coverPx).coerceAtLeast(0))
                        lp.y = (startY + dy).coerceIn(0, (dm.heightPixels - coverPx).coerceAtLeast(0))
                        runCatching { wm.updateViewLayout(frame, lp) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    if (moved) {
                        // Settle cover back to 1.0x and pop speech bubble right back out!
                        cover.animate().scaleX(1f).scaleY(1f).setDuration(220L).setInterpolator(popInterpolator).start()
                        setTucked(false)
                    } else if (!longPressTriggered && System.currentTimeMillis() - downTime < 420L) {
                        setExpanded(!isExpanded)
                    }
                    true
                }

                else -> false
            }
        }

        // Staggered Mochy entrance: cover pops in first, speech bubble pops out 90ms later!
        cover.scaleX = 0.5f
        cover.scaleY = 0.5f
        cover.alpha = 0f
        bubble.translationX = -18f * dp
        bubble.scaleX = 0.72f
        bubble.scaleY = 0.72f
        bubble.alpha = 0f

        rootFrame = frame
        coverView = cover
        bubbleFrame = bubble
        lyricText = primaryTv
        subText = secondaryTv
        controlsRow = ctrlRow
        playPauseBtn = ppBtn
        progressFill = progressBar
        params = lp
        lastAppliedThemeKey = ""
        lastAnimatedLyric = ""
        lastLoadedArtUrl = ""
        isExpanded = false
        isTucked = false

        runCatching {
            wm.addView(frame, lp)
            cover.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(300L).setInterpolator(popInterpolator).start()
            bubble.animate().setStartDelay(90L).alpha(1f).translationX(0f).scaleX(1f).scaleY(1f).setDuration(340L).setInterpolator(popInterpolator).start()
        }
    }

    private fun showMochyComposePill(context: Context) {
        if (mochyOverlay != null) return
        val appCtx = context.applicationContext
        val overlay = MochyFloatingPillOverlay(
            context = appCtx,
            onPlayPause = { onPlayPauseCallback?.invoke() ?: sendMediaKey(appCtx, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
            onNext = { sendMediaKey(appCtx, android.view.KeyEvent.KEYCODE_MEDIA_NEXT) },
            onPrevious = { sendMediaKey(appCtx, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
        )
        mochyOverlay = overlay
        overlay.show()
    }

    private fun sendMediaKey(context: Context, keyCode: Int) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode))
        }
    }

    fun hide() {
        mainHandler.post {
            mochyOverlay?.hide()
            mochyOverlay = null
            mainHandler.removeCallbacks(autoCollapseRunnable)
            val view = rootFrame ?: return@post
            runCatching { windowManager?.removeView(view) }
            rootFrame = null
            coverView = null
            bubbleFrame = null
            lyricText = null
            subText = null
            controlsRow = null
            playPauseBtn = null
            progressFill = null
            params = null
            isExpanded = false
            isTucked = false
        }
    }

    /** Custom Mochy Speech-Bubble Drawable with rounded corners + pointed left tail facing the circular cover. */
    private class SpeechBubbleDrawable(
        fillColor: Int,
        strokeColor: Int,
        private val cornerRadius: Float,
        private val tailWidth: Float,
        private val tailHeight: Float,
    ) : Drawable() {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val rect = RectF(b.left + tailWidth, b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
            path.reset()
            path.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
            val tailCy = b.top + b.height() * 0.62f
            path.moveTo(rect.left + 2f, tailCy - tailHeight / 2f)
            path.lineTo(b.left.toFloat(), tailCy)
            path.lineTo(rect.left + 2f, tailCy + tailHeight / 2f)
            path.close()
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, strokePaint)
        }

        override fun setAlpha(alpha: Int) {
            fillPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
            fillPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
