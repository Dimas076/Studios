package com.music.bitchord.playback

import com.music.bitchord.data.lyrics.LyricLine

/**
 * Lightweight playback snapshot shared by [PlaybackHyperIslandBridge] and floating lyrics
 * without creating a separate media session.
 */
data class LockScreenPlaybackSnapshot(
    val mediaId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val liked: Boolean,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val playbackState: Int = 0,
    val canSkipPrevious: Boolean = true,
    val canSkipNext: Boolean = true,
    val lyrics: List<LyricLine> = emptyList(),
)
