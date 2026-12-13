package com.auvalys.music.feature.playback

import com.auvalys.music.core.settings.Pref

object PlaybackPrefs {
    val DataSaver = Pref.bool("data_saver", false)
    val DataSaverMobileOnly = Pref.bool("data_saver_mobile_only", true)
}
