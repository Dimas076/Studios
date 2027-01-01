package com.music.bitchord.data.discord

import android.content.Context
import android.os.Build
import android.util.Base64
import android.webkit.WebSettings
import com.music.bitchord.auth.browserUserAgent
import org.json.JSONObject
import java.util.Locale

/**
 * Who this app says it is to Discord: its web client, running in Chrome on
 * Android, matching the session DiscordLoginScreen signed in on (BitChord v1.12).
 */
object SuperProperties {
    private const val CLIENT_BUILD_NUMBER = 352675

    const val OS = "Android"
    const val BROWSER = "Android Chrome"

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val userAgent: String by lazy {
        val ctx = appContext
        val raw = if (ctx != null) runCatching { WebSettings.getDefaultUserAgent(ctx) }.getOrNull() else null
        browserUserAgent(raw)
    }

    val superProperties: JSONObject by lazy {
        JSONObject().apply {
            put("os", OS)
            put("browser", BROWSER)
            put("device", "")
            put("system_locale", Locale.getDefault().toLanguageTag())
            put("browser_user_agent", userAgent)
            put("browser_version", Regex("""Chrome/([\d.]+)""").find(userAgent)?.groupValues?.get(1).orEmpty())
            put("os_version", Build.VERSION.RELEASE)
            put("referrer", "")
            put("referring_domain", "")
            put("release_channel", "stable")
            put("client_build_number", CLIENT_BUILD_NUMBER)
            put("client_event_source", JSONObject.NULL)
        }
    }

    val superPropertiesBase64: String by lazy {
        Base64.encodeToString(superProperties.toString().toByteArray(), Base64.NO_WRAP)
    }
}
