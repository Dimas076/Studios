package com.auvalys.music.feature.live

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.music.bitchord.MainActivity

/**
 * Handles `auvalys://auth/done?code=..&state=..` (PKCE Google Sign-In callback from srv.auvalys.id)
 * and `https://srv.auvalys.id/r/<CODE>` room invite deep links, then brings [MainActivity] to front.
 */
class AuvalysAuthDoneActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            val data = intent?.dataString
            if (!data.isNullOrBlank()) {
                when {
                    data.startsWith("auvalys://auth/done", ignoreCase = true) -> {
                        AuvalysLiveClient.onAuthRedirect(applicationContext, data)
                    }
                    data.contains("srv.auvalys.id/r/", ignoreCase = true) -> {
                        val code = AuvalysLiveClient.extractRoomCode(data)
                        if (code.isNotBlank()) {
                            AuvalysLiveClient.pendingJoinCode.value = code
                            AuvalysLiveClient.showSheet.value = true
                        }
                    }
                }
            }
        }
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
        finish()
    }
}
