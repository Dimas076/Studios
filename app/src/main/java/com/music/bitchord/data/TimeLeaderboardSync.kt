package com.music.bitchord.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.TimeZone

data class LeaderboardEntry(
    val rank: Int,
    val accountId: String,
    val name: String,
    val avatarUrl: String,
    val totalSeconds: Long,
)

/** Beryl: hanya sisa tipe yang dipakai tampilan kartu; tanpa jaringan. */
object TimeLeaderboardSync {
    private const val PREFS_NAME = "studios_leaderboard_prefs"
    private const val KEY_MONTH = "active_month_key"
    private const val KEY_SECONDS = "accumulated_seconds"

    private val _entries = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val entries: StateFlow<List<LeaderboardEntry>> = _entries.asStateFlow()

    private val _myRank = MutableStateFlow<Int?>(null)
    val myRank: StateFlow<Int?> = _myRank.asStateFlow()

    private val _myTotalSeconds = MutableStateFlow(0L)
    val myTotalSeconds: StateFlow<Long> = _myTotalSeconds.asStateFlow()

    private val _sessionLabel = MutableStateFlow("")
    val sessionLabel: StateFlow<String> = _sessionLabel.asStateFlow()

    @Volatile
    private var lastAccountId: String = ""

    @Volatile
    private var lastDisplayName: String = ""

    fun currentMonthKey(): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+07:00"))
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return "%04d-%02d".format(year, month)
    }

    @Synchronized
    fun recordActiveSeconds(context: Context, deltaSeconds: Long): Pair<String, Long> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMonth = currentMonthKey()
        val storedMonth = prefs.getString(KEY_MONTH, null)
        val baseSeconds = if (storedMonth == nowMonth) prefs.getLong(KEY_SECONDS, 0L) else 0L
        val updated = (baseSeconds + deltaSeconds.coerceAtLeast(0L)).coerceAtMost(2_678_400L)
        prefs.edit()
            .putString(KEY_MONTH, nowMonth)
            .putLong(KEY_SECONDS, updated)
            .apply()
        _myTotalSeconds.value = updated
        return nowMonth to updated
    }

    fun formatDurationShort(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hrs = s / 3600L
        val mins = (s % 3600L) / 60L
        return when {
            hrs > 0L -> "${hrs}h ${mins}m"
            mins > 0L -> "${mins}m"
            else -> "${s}s"
        }
    }

    /** Beryl: papan peringkat dimatikan, tidak ada data yang dikirim atau diambil. */
    suspend fun refreshLeaderboard(
        accountId: String? = null,
        displayName: String? = null,
    ) = Unit
}
