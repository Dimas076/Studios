package com.music.bitchord.ui

/**
 * Dynamic platform identity switcher supporting Studios (Default), Spotify, SoundCloud, and Apple Music.
 * Drives launcher icon, app name, brand logo, accent color palette, and UI terminology system-wide.
 */
enum class BrandStyle(
    val id: String,
    val displayName: String,
    val studioTitle: String,
    val accentHex: Long,
    val accentSecondaryHex: Long,
    val canvasLabel: String,
    val recapLabel: String,
    val rewrapLabel: String,
    val tagline: String,
) {
    STUDIOS(
        id = "studios",
        displayName = "Studios",
        studioTitle = "Studios",
        accentHex = 0xFFFFFFFFL,
        accentSecondaryHex = 0xFFD4D4D8L,
        canvasLabel = "Studios Motion",
        recapLabel = "Studios Monthly Recap",
        rewrapLabel = "YEARLY RECAP",
        tagline = "Monochrome · Default Studios Identity",
    ),
    SPOTIFY(
        id = "spotify",
        displayName = "Spotify",
        studioTitle = "Spotify Studio",
        accentHex = 0xFF1ED760L,
        accentSecondaryHex = 0xFF1DB954L,
        canvasLabel = "Spotify Canvas",
        recapLabel = "Spotify Monthly Recap",
        rewrapLabel = "YEARLY WRAPPED",
        tagline = "Green · Spotify Identity",
    ),
    SOUNDCLOUD(
        id = "soundcloud",
        displayName = "SoundCloud",
        studioTitle = "SoundCloud Studio",
        accentHex = 0xFFFF5500L,
        accentSecondaryHex = 0xFFFF7700L,
        canvasLabel = "SoundCloud Visuals",
        recapLabel = "SoundCloud Playback",
        rewrapLabel = "YEARLY PLAYBACK",
        tagline = "Orange · SoundCloud Identity",
    ),
    APPLE_MUSIC(
        id = "apple_music",
        displayName = "Apple Music",
        studioTitle = "Apple Music Studio",
        accentHex = 0xFFFA243CL,
        accentSecondaryHex = 0xFFFB5C74L,
        canvasLabel = "Apple Music Motion",
        recapLabel = "Apple Music Replay",
        rewrapLabel = "YEARLY REPLAY",
        tagline = "Crimson · Apple Music Identity",
    ),
    ;

    companion object {
        fun fromId(id: String?): BrandStyle = entries.firstOrNull { it.id == id } ?: STUDIOS
    }
}
