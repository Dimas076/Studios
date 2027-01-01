package com.music.bitchord.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.music.bitchord.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Manages persistence and Android Launcher icon/name switching for [BrandStyle]
 * (Spotify, SoundCloud, Apple Music).
 */
object BrandStyleEngine {
    private const val PREFS = "studios_brand_style_v1"
    private const val KEY_STYLE = "brand_style_id"
    private const val KEY_UI_STYLE_V2 = "ui_style_v2"

    private val EXISTING_DEFAULT_ALIASES = listOf(
        "com.music.bitchord.LauncherDefault",
        "com.music.bitchord.LauncherMonochrome",
        "com.music.bitchord.LauncherGlassLight",
        "com.music.bitchord.LauncherGlassDark",
        "com.music.bitchord.LauncherGlassClear",
        "com.music.bitchord.LauncherGlassClearDark",
        "com.music.bitchord.LauncherSamsungGlass",
        "com.music.bitchord.LauncherSamsungGlassDark",
        "com.music.bitchord.LauncherSamsungGlassClear",
        "com.music.bitchord.LauncherSamsungGlassClearDark",
        "com.music.bitchord.LauncherPixelGlass",
        "com.music.bitchord.LauncherPixelGlassDark",
        "com.music.bitchord.LauncherPixelGlassClear",
        "com.music.bitchord.LauncherPixelGlassClearDark",
        "com.music.bitchord.LauncherNeonSilver",
        "com.music.bitchord.LauncherNeonCyan",
        "com.music.bitchord.LauncherNeonViolet",
        "com.music.bitchord.LauncherSamsungNeonSilver",
        "com.music.bitchord.LauncherSamsungNeonCyan",
        "com.music.bitchord.LauncherSamsungNeonViolet",
        "com.music.bitchord.LauncherPixelNeonSilver",
        "com.music.bitchord.LauncherPixelNeonCyan",
        "com.music.bitchord.LauncherPixelNeonViolet",
    )

    private val BRAND_ALIASES = mapOf(
        BrandStyle.STUDIOS to "com.music.bitchord.LauncherBrandStudios",
        BrandStyle.SPOTIFY to "com.music.bitchord.LauncherBrandSpotify",
        BrandStyle.SOUNDCLOUD to "com.music.bitchord.LauncherBrandSoundCloud",
        BrandStyle.APPLE_MUSIC to "com.music.bitchord.LauncherBrandAppleMusic",
    )

    @Volatile private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Beryl selalu memakai gayanya sendiri; menu ganti gaya disembunyikan.
        SpotifyModState.brandStyle.value = BrandStyle.STUDIOS
        SpotifyModState.uiStyleV2.value = sp.getBoolean(KEY_UI_STYLE_V2, false)
    }

    fun setUiStyleV2(context: Context, enabled: Boolean) {
        SpotifyModState.uiStyleV2.value = enabled
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_UI_STYLE_V2, enabled)
            .apply()
    }

    fun applyBrandStyle(context: Context, style: BrandStyle) {
        val appCtx = context.applicationContext
        SpotifyModState.brandStyle.value = style
        appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STYLE, style.id)
            .apply()

        // Dynamically switch Android launcher icon + app name via activity-alias
        runCatching {
            val pm = appCtx.packageManager
            val targetAlias = BRAND_ALIASES[style] ?: return@runCatching
            pm.setComponentEnabledSetting(
                ComponentName(appCtx, targetAlias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            BRAND_ALIASES.values.filter { it != targetAlias }.forEach { alias ->
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(appCtx, alias),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
            EXISTING_DEFAULT_ALIASES.forEach { alias ->
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(appCtx, alias),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
        Toast.makeText(
            appCtx,
            trNow(
                "Switched app style & launcher icon to ${style.displayName}",
                "Gaya aplikasi & ikon diubah ke ${style.displayName}",
            ),
            Toast.LENGTH_SHORT,
        ).show()
    }
}

/**
 * Vector-drawn brand mark for Spotify, SoundCloud, and Apple Music.
 */
@Composable
fun BrandLogoMark(
    style: BrandStyle,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val resId = when (style) {
        BrandStyle.STUDIOS -> R.drawable.ic_brand_studios
        BrandStyle.SPOTIFY -> R.drawable.ic_brand_spotify
        BrandStyle.SOUNDCLOUD -> R.drawable.ic_brand_soundcloud
        BrandStyle.APPLE_MUSIC -> R.drawable.ic_brand_apple_music
    }
    val shape = when (style) {
        BrandStyle.STUDIOS -> RoundedCornerShape(size * 0.24f)
        BrandStyle.SPOTIFY -> CircleShape
        BrandStyle.SOUNDCLOUD -> RoundedCornerShape(size * 0.24f)
        BrandStyle.APPLE_MUSIC -> RoundedCornerShape(size * 0.24f)
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = style.displayName,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape),
    )
}

/**
 * Sleek 3-platform Style Switcher card (Spotify / SoundCloud / Apple Music)
 * that transforms app identity, accent colors, logos, terminology, and launcher icon.
 */
@Composable
fun BrandStyleSelectorCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentStyle by SpotifyModState.brandStyle.collectAsStateWithLifecycle()
    val accent = Color(currentStyle.accentHex)
    val isDark = androidx.compose.material3.MaterialTheme.colorScheme.background.red * 0.299f +
        androidx.compose.material3.MaterialTheme.colorScheme.background.green * 0.587f +
        androidx.compose.material3.MaterialTheme.colorScheme.background.blue * 0.114f < 0.5f
    val cardBg = if (isDark) Color(0xFF141418) else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val itemBg = if (isDark) Color(0xFF1B1B21) else androidx.compose.material3.MaterialTheme.colorScheme.background
    val titleCol = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val subCol = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(0.7.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.35f else 0.7f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trUi("App Style & Identity", "Gaya & Identitas Aplikasi"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleCol,
                )
                Text(
                    text = trUi(
                        "Transforms logo, app name, colors & system labels",
                        "Mengubah logo, nama aplikasi, warna & label sistem",
                    ),
                    fontSize = 12.sp,
                    color = subCol,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = currentStyle.displayName,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrandStyle.entries.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { style ->
                        val selected = currentStyle == style
                        val sAccent = Color(style.accentHex)
                        val borderCol by animateColorAsState(
                            targetValue = if (selected) sAccent else titleCol.copy(alpha = 0.10f),
                            animationSpec = tween(200),
                            label = "brandBorder",
                        )
                        val bgCol by animateColorAsState(
                            targetValue = if (selected) sAccent.copy(alpha = 0.14f) else itemBg,
                            animationSpec = tween(200),
                            label = "brandBg",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgCol)
                                .border(if (selected) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(16.dp))
                                .clickable { BrandStyleEngine.applyBrandStyle(context, style) }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BrandLogoMark(style = style, size = 38.dp)
                            Text(
                                text = if (style == BrandStyle.STUDIOS) "${style.displayName} (Default)" else style.displayName,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) titleCol else titleCol.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
