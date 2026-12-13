package com.auvalys.music.feature.library

import com.auvalys.music.AuvalysStudiosRegistry

object LocalIds {
    fun isLocal(songId: String): Boolean =
        songId.startsWith("local:") || !AuvalysStudiosRegistry.getLocalUri(songId).isNullOrBlank()
}
