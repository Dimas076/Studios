package com.music.bitchord.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.TimeZone

data class LeaderboardEntry(
    val rank: Int,
    val accountId: String,
    val name: String,
    val avatarUrl: String,
    val totalSeconds: Long,
)

/**
 * Tracks monthly active app open duration (Day 1 -> End of Month, WIB UTC+7),
 * syncs signed-in YouTube Music profile + total time to the STUDIOS website Time Leaderboard,
 * and exposes live leaderboard rankings for the Settings Scratch Card & Podium.
 */
object TimeLeaderboardSync {
    private const val PREFS_NAME = "studios_leaderboard_prefs"
    private const val KEY_MONTH = "active_month_key"
    private const val KEY_SECONDS = "accumulated_seconds"
    private const val ENDPOINT_URL = "https://fyrostudios.vercel.app/api/leaderboard"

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

    suspend fun refreshLeaderboard(
        accountId: String? = null,
        displayName: String? = null,
    ) = withContext(Dispatchers.IO) {
        val targetAcc = accountId?.takeIf { it.isNotBlank() } ?: lastAccountId
        val targetName = displayName?.takeIf { it.isNotBlank() } ?: lastDisplayName
        runCatching {
            val conn = (URL(ENDPOINT_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val root = JSONObject(body)
                    _sessionLabel.value = root.optString("sessionLabel", "")
                    val arr = root.optJSONArray("entries")
                    val parsed = mutableListOf<LeaderboardEntry>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            parsed += LeaderboardEntry(
                                rank = o.optInt("rank", i + 1),
                                accountId = o.optString("accountId", ""),
                                name = o.optString("name", "Listener"),
                                avatarUrl = o.optString("avatarUrl", ""),
                                totalSeconds = o.optLong("totalSeconds", 0L),
                            )
                        }
                    }
                    _entries.value = parsed
                    val matched = parsed.firstOrNull { entry ->
                        (targetAcc.isNotBlank() && entry.accountId.equals(targetAcc, ignoreCase = true)) ||
                            (targetName.isNotBlank() && entry.name.equals(targetName, ignoreCase = true))
                    }
                    _myRank.value = matched?.rank ?: if (parsed.isEmpty() && _myTotalSeconds.value > 0L) 1 else null
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun syncToWebsite(
        context: Context,
        accountId: String,
        name: String,
        avatarUrl: String?,
        deltaSeconds: Long,
    ) = withContext(Dispatchers.IO) {
        if (accountId.isBlank() || name.isBlank()) return@withContext
        lastAccountId = accountId
        lastDisplayName = name
        val (monthKey, totalSeconds) = recordActiveSeconds(context, deltaSeconds)
        if (totalSeconds <= 0L) return@withContext

        runCatching {
            val payload = JSONObject().apply {
                put("monthKey", monthKey)
                put("accountId", accountId.take(128))
                put("name", name.trim().take(60))
                put("avatarUrl", avatarUrl.orEmpty().trim().take(512))
                put("totalSeconds", totalSeconds)
            }.toString()

            val conn = (URL(ENDPOINT_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 8_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val resp = runCatching { JSONObject(body) }.getOrNull()
                    if (resp?.optBoolean("resetRequired", false) == true) {
                        val serverMonth = resp.optString("monthKey", currentMonthKey())
                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .edit()
                            .putString(KEY_MONTH, serverMonth)
                            .putLong(KEY_SECONDS, 0L)
                            .apply()
                        _myTotalSeconds.value = 0L
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        refreshLeaderboard(accountId, name)
    }
}
