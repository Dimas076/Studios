package com.auvalys.music.core.db

import com.auvalys.music.AuvalysStudiosRegistry

data class SongEntity(
    val id: String,
    val title: String,
    val artistNames: String,
    val thumbnailUrl: String? = null,
    val durationSec: Int = 0,
)

class SongDao {
    fun get(id: String): SongEntity? = AuvalysStudiosRegistry.getSong(id)
}

class AuvalysDatabase {
    private val dao = SongDao()
    fun songs(): SongDao = dao
}
