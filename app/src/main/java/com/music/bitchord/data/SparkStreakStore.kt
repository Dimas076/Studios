package com.music.bitchord.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Persists Auralys-style Spark listening streak, UI/Font scales, iOS font style & motion preferences.
 */
object SparkStreakStore {
    private const val PREFS = "spotify_spark_prefs"
    private const val KEY_STREAK = "streak_days"
    private const val KEY_LONGEST = "longest_streak"
    private const val KEY_TOTAL = "total_days"
    private const val KEY_LAST_DAY = "last_epoch_day"
    private const val KEY_SHOW_ON_HOME = "show_streak_on_home"
    private const val KEY_IOS_ANIMATIONS = "ios_entrance_animations"
    private const val KEY_UI_SCALE = "ui_scale_percent"
    private const val KEY_FONT_SCALE = "font_scale_percent"
    private const val KEY_IOS_FONT_STYLE = "ios_font_style"

    val IOS_FONT_LABELS = listOf(
        "SF Pro Display",
        "SF Pro Heavy",
        "SF Rounded",
        "New York Serif",
        "SF Mono",
    )

    private val _streakDays = MutableStateFlow(1)
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _longestStreak = MutableStateFlow(1)
    val longestStreak: StateFlow<Int> = _longestStreak.asStateFlow()

    private val _totalDays = MutableStateFlow(1)
    val totalDays: StateFlow<Int> = _totalDays.asStateFlow()

    private val _showStreakOnHome = MutableStateFlow(true)
    val showStreakOnHome: StateFlow<Boolean> = _showStreakOnHome.asStateFlow()

    private val _iosAnimations = MutableStateFlow(true)
    val iosAnimations: StateFlow<Boolean> = _iosAnimations.asStateFlow()

    private val _uiScalePercent = MutableStateFlow(100)
    val uiScalePercent: StateFlow<Int> = _uiScalePercent.asStateFlow()

    private val _fontScalePercent = MutableStateFlow(100)
    val fontScalePercent: StateFlow<Int> = _fontScalePercent.asStateFlow()

    private val _iosFontStyle = MutableStateFlow(0)
    val iosFontStyle: StateFlow<Int> = _iosFontStyle.asStateFlow()

    fun initAndRecordToday(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toEpochDay()
        val lastDay = prefs.getLong(KEY_LAST_DAY, -1L)
        var streak = prefs.getInt(KEY_STREAK, 0)
        var longest = prefs.getInt(KEY_LONGEST, 0)
        var total = prefs.getInt(KEY_TOTAL, 0)

        if (lastDay != today) {
            streak = if (lastDay == today - 1L) streak + 1 else 1
            total += 1
            if (streak > longest) longest = streak
            prefs.edit()
                .putInt(KEY_STREAK, streak)
                .putInt(KEY_LONGEST, longest)
                .putInt(KEY_TOTAL, total)
                .putLong(KEY_LAST_DAY, today)
                .apply()
        } else if (streak <= 0) {
            streak = 1
        }

        _streakDays.value = streak
        _longestStreak.value = maxOf(longest, streak)
        _totalDays.value = maxOf(total, streak)
        _showStreakOnHome.value = prefs.getBoolean(KEY_SHOW_ON_HOME, true)
        _iosAnimations.value = prefs.getBoolean(KEY_IOS_ANIMATIONS, true)
        _uiScalePercent.value = prefs.getInt(KEY_UI_SCALE, 100).coerceIn(75, 125)
        _fontScalePercent.value = prefs.getInt(KEY_FONT_SCALE, 100).coerceIn(75, 130)
        _iosFontStyle.value = prefs.getInt(KEY_IOS_FONT_STYLE, 0).coerceIn(0, IOS_FONT_LABELS.lastIndex)
    }

    fun setShowStreakOnHome(context: Context, enabled: Boolean) {
        _showStreakOnHome.value = enabled
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SHOW_ON_HOME, enabled).apply()
    }

    fun setIosAnimations(context: Context, enabled: Boolean) {
        _iosAnimations.value = enabled
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_IOS_ANIMATIONS, enabled).apply()
    }

    fun setUiScalePercent(context: Context, percent: Int) {
        val clamped = percent.coerceIn(75, 125)
        _uiScalePercent.value = clamped
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_UI_SCALE, clamped).apply()
    }

    fun setFontScalePercent(context: Context, percent: Int) {
        val clamped = percent.coerceIn(75, 130)
        _fontScalePercent.value = clamped
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_FONT_SCALE, clamped).apply()
    }

    fun setIosFontStyle(context: Context, index: Int) {
        val clamped = index.coerceIn(0, IOS_FONT_LABELS.lastIndex)
        _iosFontStyle.value = clamped
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_IOS_FONT_STYLE, clamped).apply()
    }
}
