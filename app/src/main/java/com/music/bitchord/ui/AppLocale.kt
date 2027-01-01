package com.music.bitchord.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * Single source of truth for checking whether the active app locale is Indonesian (`id` or legacy `in`).
 */
object AppLocale {
    fun isIndonesianNow(): Boolean {
        val tag = AppCompatDelegate.getApplicationLocales().get(0)?.language
            ?: Locale.getDefault().language
        return tag.equals("id", ignoreCase = true) || tag.equals("in", ignoreCase = true)
    }

    @Composable
    fun isIndonesian(): Boolean {
        val configLocale = LocalConfiguration.current.locales.get(0)?.language
        val appLocale = AppCompatDelegate.getApplicationLocales().get(0)?.language
        val tag = appLocale ?: configLocale ?: Locale.getDefault().language
        return tag.equals("id", ignoreCase = true) || tag.equals("in", ignoreCase = true)
    }
}

@Composable
fun trUi(en: String, id: String): String = if (AppLocale.isIndonesian()) id else en

fun trNow(en: String, id: String): String = if (AppLocale.isIndonesianNow()) id else en
