package com.music.bitchord.data

import com.music.bitchord.BuildConfig
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.UpdatePopupEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks https://github.com/Fadiba21/Studios/releases/ for a newer release than
 * BuildConfig.VERSION_NAME and triggers the top-center Liquid Glass Update Pill
 * for 5 seconds when a newer version is available.
 */
object StudiosUpdateChecker {
    private const val LATEST_API_URL = "https://api.github.com/repos/Fadiba21/Studios/releases/latest"
    private const val RELEASES_FALLBACK_URL = "https://github.com/Fadiba21/Studios/releases/"

    @Volatile
    private var checkedThisSession = false

    suspend fun checkOnce(force: Boolean = false) {
        if (!BuildConfig.UPDATE_CHECK_ENABLED) return
        if (!force && checkedThisSession) return
        checkedThisSession = true
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(LATEST_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Studios-Android/${BuildConfig.VERSION_NAME}")
                }
                try {
                    if (conn.responseCode !in 200..299) return@withContext
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name", "").trim()
                    if (tag.isBlank()) return@withContext
                    val remoteClean = cleanVersion(tag)
                    val currentClean = cleanVersion(BuildConfig.VERSION_NAME)
                    if (!isNewerVersion(remoteClean, currentClean)) return@withContext

                    val htmlUrl = json.optString("html_url", RELEASES_FALLBACK_URL)
                        .ifBlank { RELEASES_FALLBACK_URL }
                    var apkUrl: String? = null
                    val assets = json.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name", "")
                            if (name.endsWith(".apk", ignoreCase = true) || name.endsWith(".zip", ignoreCase = true)) {
                                apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                                if (name.endsWith(".apk", ignoreCase = true)) break
                            }
                        }
                    }
                    SpotifyModState.updatePopupEvents.tryEmit(
                        UpdatePopupEvent(
                            version = remoteClean,
                            downloadUrl = apkUrl ?: htmlUrl,
                            releasePageUrl = htmlUrl,
                        ),
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    internal fun cleanVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-").trim()

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val len = maxOf(rParts.size, cParts.size)
        for (i in 0 until len) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
