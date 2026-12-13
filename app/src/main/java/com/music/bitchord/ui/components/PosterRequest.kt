package com.music.bitchord.ui.components

import com.music.bitchord.data.model.Song

data class PosterRequest(
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val tracks: List<String> = emptyList(),
    val playlistSongs: List<Triple<String, String, String?>> = emptyList(),
    val songs: List<Song> = emptyList(),
    val quote: String = "",
    val isPlaylist: Boolean = false,
)
