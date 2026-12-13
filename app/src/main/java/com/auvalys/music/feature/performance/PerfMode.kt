package com.auvalys.music.feature.performance

data class PerfSettings(
    val smoothMotion: Boolean = true,
    val fullImages: Boolean = true,
    val video1080: Boolean = true,
)

object PerfMode {
    var current: PerfSettings = PerfSettings()
}
