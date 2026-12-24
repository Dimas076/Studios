package com.music.bitchord.ui

import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

/** Teks dua bahasa untuk bagian yang aslinya ditulis langsung di kode. */
fun tr(en: String, id: String): String {
    val locale = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
    return if (locale.language == "in" || locale.language == "id") id else en
}
