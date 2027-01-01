package com.music.bitchord.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.music.bitchord.ui.SpotifyModState

/**
 * SharedPreferences persistence layer for [SpotifyModState].
 */
object SpotifyModPrefs {
    private const val PREF_NAME = "spotify_mod_studio_prefs"
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = p

        SpotifyModState.globalUiScale.value = p.getFloat("globalUiScale", 1.05f).coerceIn(0.75f, 1.25f)
        SpotifyModState.globalFontScale.value = p.getFloat("globalFontScale", 1.07f).coerceIn(0.80f, 1.30f)
        SpotifyModState.homeCardScale.value = p.getFloat("homeCardScale", 1.0f).coerceIn(0.80f, 1.25f)
        SpotifyModState.libraryScale.value = p.getFloat("libraryScale", 1.0f).coerceIn(0.80f, 1.25f)
        SpotifyModState.playerUiScale.value = p.getFloat("playerUiScale", 1.0f).coerceIn(0.80f, 1.20f)

        SpotifyModState.navbarScale.value = p.getFloat("berylNavScale", 1.0f).coerceIn(0.80f, 1.25f)
        SpotifyModState.navbarHorizontalPaddingDp.value = p.getFloat("berylNavPaddingDp", 22f).coerceIn(4f, 48f)
        SpotifyModState.navbarVerticalHeightDp.value = p.getFloat("navbarVerticalHeightDp", 62f).coerceIn(48f, 80f)
        SpotifyModState.navbarBottomOffsetDp.value = p.getFloat("navbarBottomOffsetDp", 18f).coerceIn(0f, 40f)
        SpotifyModState.navbarCornerPercent.value = p.getInt("navbarCornerPercent", 50).coerceIn(12, 50)
        SpotifyModState.navbarShowLabels.value = p.getBoolean("navbarShowLabels", true)
        SpotifyModState.liquidGlassBlurDp.value = p.getFloat("liquidGlassBlurDp", 6f).coerceIn(4f, 40f)
        SpotifyModState.liquidGlassTintAlpha.value = p.getFloat("liquidGlassTintAlpha", 0.24f).coerceIn(0.05f, 0.65f)
        SpotifyModState.liquidGlassRefraction.value = p.getFloat("liquidGlassRefraction", 0.56f).coerceIn(0.0f, 1.5f)
        SpotifyModState.liquidGlassVibrancy.value = p.getFloat("liquidGlassVibrancy", 1.0f).coerceIn(0.0f, 1.5f)
        SpotifyModState.liquidGlassChromaticAberration.value = p.getBoolean("liquidGlassChromaticAberration", true)
        SpotifyModState.liquidGlassDepthEffect.value = p.getBoolean("liquidGlassDepthEffect", true)
        SpotifyModState.liquidGlassRimHighlight.value = p.getFloat("liquidGlassRimHighlight", 0.50f).coerceIn(0.0f, 1.5f)
        SpotifyModState.liquidGlassPillRefraction.value = p.getFloat("liquidGlassPillRefraction", 1.20f).coerceIn(0.2f, 2.0f)
        SpotifyModState.liquidGlassPillLensScale.value = p.getFloat("liquidGlassPillLensScale", 1.15f).coerceIn(1.0f, 1.5f)

        SpotifyModState.animationsEnabled.value = p.getBoolean("animationsEnabled", true)
        SpotifyModState.predictiveBackEnabled.value = p.getBoolean("predictiveBackEnabled", false)
        SpotifyModState.animationSpeed.value = p.getFloat("animationSpeed", 0.80f).coerceIn(0.5f, 2.0f)
        SpotifyModState.elementBlurEnabled.value = p.getBoolean("elementBlurEnabled", true)
        SpotifyModState.transitionStyle.value = p.getString("transitionStyle", "SHARED_AXIS") ?: "SHARED_AXIS"

        SpotifyModState.floatingLyricsEnabled.value = p.getBoolean("floatingLyricsEnabled", false)
        SpotifyModState.dynamicIslandLyricsEnabled.value = p.getBoolean("dynamicIslandLyricsEnabled", true)
        SpotifyModState.hyperIslandNotifType.value = p.getString("hyperIslandNotifType", "LIVE_UPDATE") ?: "LIVE_UPDATE"
        SpotifyModState.hyperIslandMode.value = p.getString("hyperIslandMode", "ROLLING") ?: "ROLLING"
        SpotifyModState.hyperIslandMaxWords.value = p.getInt("hyperIslandMaxWords", 2).coerceIn(1, 4)
        SpotifyModState.hyperIslandOffsetMs.value = p.getInt("hyperIslandOffsetMs", 240).coerceIn(-800, 800)
        SpotifyModState.hyperIslandPollMs.value = p.getInt("hyperIslandPollMs", 60).coerceIn(45, 200)
        SpotifyModState.hyperIslandShowLogo.value = p.getBoolean("hyperIslandShowLogo", true)
        SpotifyModState.hyperIslandShowFullLine.value = p.getBoolean("hyperIslandShowFullLine", false)
        SpotifyModState.hyperIslandShowProgress.value = p.getBoolean("hyperIslandShowProgress", true)
        SpotifyModState.hyperIslandFloatAnim.value = p.getBoolean("hyperIslandFloatAnim", false)

        SpotifyModState.chordStyle.value = p.getString("chordStyle", "BOLD_3ROW") ?: "BOLD_3ROW"
        SpotifyModState.chordLayoutMode.value = p.getString("chordLayoutMode", "CAROUSEL") ?: "CAROUSEL"
        SpotifyModState.chordTranspose.value = p.getInt("chordTranspose", 0).coerceIn(-6, 6)
        SpotifyModState.chordCapo.value = p.getInt("chordCapo", 0).coerceIn(0, 7)
        SpotifyModState.chordAccent.value = p.getString("chordAccent", "WHITE") ?: "WHITE"
        SpotifyModState.chordTextScale.value = p.getFloat("chordTextScale", 1.0f).coerceIn(0.8f, 1.4f)
        SpotifyModState.chordSensitivity.value = p.getString("chordSensitivity", "BALANCED") ?: "BALANCED"
        SpotifyModState.chordPosition.value = p.getString("chordPosition", "TOP_CENTER") ?: "TOP_CENTER"
        SpotifyModState.chordVerticalOffsetDp.value = p.getFloat("chordVerticalOffsetDp", 6f).coerceIn(0f, 64f)
        SpotifyModState.chordSpacingDp.value = p.getFloat("chordSpacingDp", 18f).coerceIn(8f, 36f)

        SpotifyModState.floatingLyricsFontSizeSp.value = p.getFloat("floatingLyricsFontSizeSp", 15f).coerceIn(11f, 24f)
        SpotifyModState.floatingLyricsOpacity.value = p.getFloat("floatingLyricsOpacity", 0.72f).coerceIn(0.35f, 1.0f)
        SpotifyModState.floatingLyricsTheme.value = p.getString("floatingLyricsTheme", "GLASS_DARK") ?: "GLASS_DARK"
        SpotifyModState.floatingLyricsPosX.value = p.getInt("floatingLyricsPosX", 40)
        SpotifyModState.floatingLyricsPosY.value = p.getInt("floatingLyricsPosY", 220)
        SpotifyModState.floatingLyricsDockRight.value = p.getBoolean("floatingLyricsDockRight", false)
        SpotifyModState.mediaPlayerStyle.value = com.music.bitchord.ui.PlayerStyle.fromKey(p.getString("playerStyle", null))

        SpotifyModState.playerArtworkCornerDp.value = p.getFloat("playerArtworkCornerDp", 14f).coerceIn(0f, 32f)
        SpotifyModState.playerMeshIntensity.value = p.getFloat("playerMeshIntensity", 1.0f).coerceIn(0.4f, 1.4f)
        SpotifyModState.playerScrubberHeightDp.value = p.getFloat("playerScrubberHeightDp", 12f).coerceIn(3f, 12f)
        SpotifyModState.playerShowVolumeBar.value = p.getBoolean("playerShowVolumeBar", true)
        SpotifyModState.playerControlScale.value = p.getFloat("playerControlScale", 1.0f).coerceIn(0.80f, 1.25f)

        SpotifyModState.mochyFlagshipLayout.value = p.getString("mochyFlagshipLayout", "THREE") ?: "THREE"
        SpotifyModState.mochyFlagshipBg.value = p.getString("mochyFlagshipBg", "AMBIENT") ?: "AMBIENT"
        SpotifyModState.mochyPosterVisualizer.value = p.getBoolean("mochyPosterVisualizer", true)
        SpotifyModState.mochyIpodTheme.value = p.getString("mochyIpodTheme", "SILVER") ?: "SILVER"
        SpotifyModState.mochyBedsideClockFace.value = p.getString("mochyBedsideClockFace", "BIG") ?: "BIG"
        SpotifyModState.mochyBedsideNightTint.value = p.getString("mochyBedsideNightTint", "OFF") ?: "OFF"
        if (!p.getBoolean("migratedBedsideSaverOffV263", false)) {
            p.edit()
                .putBoolean("mochyBedsideScreenSaver", false)
                .putBoolean("migratedBedsideSaverOffV263", true)
                .apply()
        }
        SpotifyModState.mochyBedsideScreenSaver.value = p.getBoolean("mochyBedsideScreenSaver", false)
        SpotifyModState.mochyStyleLandscape.value = p.getBoolean("mochyStyleLandscape", false)
        SpotifyModState.listenTogetherServerMode.value = com.music.bitchord.ui.ListenTogetherServerMode.fromKey(p.getString("listenTogetherServerMode", null))

        SpotifyModState.lyricsActiveLinePosition.value = p.getInt("lyricsActiveLinePosition", 2).coerceIn(1, 5)
        SpotifyModState.lyricsFontSizeScale.value = p.getFloat("lyricsFontSizeScale", 1.0f).coerceIn(0.75f, 1.45f)
        SpotifyModState.lyricsLineSpacingScale.value = p.getFloat("lyricsLineSpacingScale", 1.0f).coerceIn(0.70f, 1.60f)
        SpotifyModState.lyricsInactiveAlpha.value = p.getFloat("lyricsInactiveAlpha", 0.38f).coerceIn(0.15f, 0.75f)
        SpotifyModState.lyricsTextAlign.value = p.getInt("lyricsTextAlign", 0).coerceIn(0, 2)
        SpotifyModState.lyricsBoldWeight.value = p.getBoolean("lyricsBoldWeight", true)
        SpotifyModState.lyricsStyle.value = p.getString("lyricsStyle", "APPLE_GLOW") ?: "APPLE_GLOW"

        SpotifyModState.spotifyConnected.value = p.getBoolean("spotifyConnected", false)
        SpotifyModState.spotifyDisplayName.value = p.getString("spotifyDisplayName", "") ?: ""
        SpotifyModState.spotifySpDcCookie.value = p.getString("spotifySpDcCookie", "") ?: ""
    }

    fun saveAll() {
        val p = prefs ?: return
        p.edit()
            .putFloat("globalUiScale", SpotifyModState.globalUiScale.value)
            .putFloat("globalFontScale", SpotifyModState.globalFontScale.value)
            .putFloat("homeCardScale", SpotifyModState.homeCardScale.value)
            .putFloat("libraryScale", SpotifyModState.libraryScale.value)
            .putFloat("playerUiScale", SpotifyModState.playerUiScale.value)
            .putFloat("berylNavScale", SpotifyModState.navbarScale.value)
            .putFloat("berylNavPaddingDp", SpotifyModState.navbarHorizontalPaddingDp.value)
            .putFloat("navbarVerticalHeightDp", SpotifyModState.navbarVerticalHeightDp.value)
            .putFloat("navbarBottomOffsetDp", SpotifyModState.navbarBottomOffsetDp.value)
            .putInt("navbarCornerPercent", SpotifyModState.navbarCornerPercent.value)
            .putBoolean("navbarShowLabels", SpotifyModState.navbarShowLabels.value)
            .putFloat("liquidGlassBlurDp", SpotifyModState.liquidGlassBlurDp.value)
            .putFloat("liquidGlassTintAlpha", SpotifyModState.liquidGlassTintAlpha.value)
            .putFloat("liquidGlassRefraction", SpotifyModState.liquidGlassRefraction.value)
            .putFloat("liquidGlassVibrancy", SpotifyModState.liquidGlassVibrancy.value)
            .putBoolean("liquidGlassChromaticAberration", SpotifyModState.liquidGlassChromaticAberration.value)
            .putBoolean("liquidGlassDepthEffect", SpotifyModState.liquidGlassDepthEffect.value)
            .putFloat("liquidGlassRimHighlight", SpotifyModState.liquidGlassRimHighlight.value)
            .putFloat("liquidGlassPillRefraction", SpotifyModState.liquidGlassPillRefraction.value)
            .putFloat("liquidGlassPillLensScale", SpotifyModState.liquidGlassPillLensScale.value)
            .putBoolean("animationsEnabled", SpotifyModState.animationsEnabled.value)
            .putBoolean("predictiveBackEnabled", SpotifyModState.predictiveBackEnabled.value)
            .putFloat("animationSpeed", SpotifyModState.animationSpeed.value)
            .putBoolean("elementBlurEnabled", SpotifyModState.elementBlurEnabled.value)
            .putString("transitionStyle", SpotifyModState.transitionStyle.value)
            .putBoolean("floatingLyricsEnabled", SpotifyModState.floatingLyricsEnabled.value)
            .putBoolean("dynamicIslandLyricsEnabled", SpotifyModState.dynamicIslandLyricsEnabled.value)
            .putString("hyperIslandNotifType", SpotifyModState.hyperIslandNotifType.value)
            .putString("hyperIslandMode", SpotifyModState.hyperIslandMode.value)
            .putInt("hyperIslandMaxWords", SpotifyModState.hyperIslandMaxWords.value)
            .putInt("hyperIslandOffsetMs", SpotifyModState.hyperIslandOffsetMs.value)
            .putInt("hyperIslandPollMs", SpotifyModState.hyperIslandPollMs.value)
            .putBoolean("hyperIslandShowLogo", SpotifyModState.hyperIslandShowLogo.value)
            .putBoolean("hyperIslandShowFullLine", SpotifyModState.hyperIslandShowFullLine.value)
            .putBoolean("hyperIslandShowProgress", SpotifyModState.hyperIslandShowProgress.value)
            .putBoolean("hyperIslandFloatAnim", SpotifyModState.hyperIslandFloatAnim.value)
            .putString("chordStyle", SpotifyModState.chordStyle.value)
            .putString("chordLayoutMode", SpotifyModState.chordLayoutMode.value)
            .putInt("chordTranspose", SpotifyModState.chordTranspose.value)
            .putInt("chordCapo", SpotifyModState.chordCapo.value)
            .putString("chordAccent", SpotifyModState.chordAccent.value)
            .putFloat("chordTextScale", SpotifyModState.chordTextScale.value)
            .putString("chordSensitivity", SpotifyModState.chordSensitivity.value)
            .putString("chordPosition", SpotifyModState.chordPosition.value)
            .putFloat("chordVerticalOffsetDp", SpotifyModState.chordVerticalOffsetDp.value)
            .putFloat("chordSpacingDp", SpotifyModState.chordSpacingDp.value)
            .putFloat("floatingLyricsFontSizeSp", SpotifyModState.floatingLyricsFontSizeSp.value)
            .putFloat("floatingLyricsOpacity", SpotifyModState.floatingLyricsOpacity.value)
            .putString("floatingLyricsTheme", SpotifyModState.floatingLyricsTheme.value)
            .putInt("floatingLyricsPosX", SpotifyModState.floatingLyricsPosX.value)
            .putInt("floatingLyricsPosY", SpotifyModState.floatingLyricsPosY.value)
            .putBoolean("floatingLyricsDockRight", SpotifyModState.floatingLyricsDockRight.value)
            .putString("playerStyle", SpotifyModState.mediaPlayerStyle.value.key)
            .putFloat("playerArtworkCornerDp", SpotifyModState.playerArtworkCornerDp.value)
            .putFloat("playerMeshIntensity", SpotifyModState.playerMeshIntensity.value)
            .putFloat("playerScrubberHeightDp", SpotifyModState.playerScrubberHeightDp.value)
            .putBoolean("playerShowVolumeBar", SpotifyModState.playerShowVolumeBar.value)
            .putFloat("playerControlScale", SpotifyModState.playerControlScale.value)
            .putString("mochyFlagshipLayout", SpotifyModState.mochyFlagshipLayout.value)
            .putString("mochyFlagshipBg", SpotifyModState.mochyFlagshipBg.value)
            .putBoolean("mochyPosterVisualizer", SpotifyModState.mochyPosterVisualizer.value)
            .putString("mochyIpodTheme", SpotifyModState.mochyIpodTheme.value)
            .putString("mochyBedsideClockFace", SpotifyModState.mochyBedsideClockFace.value)
            .putString("mochyBedsideNightTint", SpotifyModState.mochyBedsideNightTint.value)
            .putBoolean("mochyBedsideScreenSaver", SpotifyModState.mochyBedsideScreenSaver.value)
            .putBoolean("mochyStyleLandscape", SpotifyModState.mochyStyleLandscape.value)
            .putString("listenTogetherServerMode", SpotifyModState.listenTogetherServerMode.value.key)
            .putInt("lyricsActiveLinePosition", SpotifyModState.lyricsActiveLinePosition.value)
            .putFloat("lyricsFontSizeScale", SpotifyModState.lyricsFontSizeScale.value)
            .putFloat("lyricsLineSpacingScale", SpotifyModState.lyricsLineSpacingScale.value)
            .putFloat("lyricsInactiveAlpha", SpotifyModState.lyricsInactiveAlpha.value)
            .putInt("lyricsTextAlign", SpotifyModState.lyricsTextAlign.value)
            .putBoolean("lyricsBoldWeight", SpotifyModState.lyricsBoldWeight.value)
            .putString("lyricsStyle", SpotifyModState.lyricsStyle.value)
            .putBoolean("spotifyConnected", SpotifyModState.spotifyConnected.value)
            .putString("spotifyDisplayName", SpotifyModState.spotifyDisplayName.value)
            .putString("spotifySpDcCookie", SpotifyModState.spotifySpDcCookie.value)
            .apply()
    }
}
