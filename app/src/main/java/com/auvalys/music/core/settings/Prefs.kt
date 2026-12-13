package com.auvalys.music.core.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class Pref<T>(val key: String, val default: T, val kind: Kind) {
    enum class Kind { BOOL, INT, STRING }

    companion object {
        fun bool(key: String, default: Boolean): Pref<Boolean> = Pref(key, default, Kind.BOOL)
        fun int(key: String, default: Int): Pref<Int> = Pref(key, default, Kind.INT)
        fun string(key: String, default: String): Pref<String> = Pref(key, default, Kind.STRING)
    }
}

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("studios_auvalys_prefs", Context.MODE_PRIVATE)
    private val flows = ConcurrentHashMap<String, MutableStateFlow<Any?>>()

    @Suppress("UNCHECKED_CAST")
    fun <T> now(pref: Pref<T>): T =
        when (pref.kind) {
            Pref.Kind.BOOL -> sp.getBoolean(pref.key, pref.default as Boolean) as T
            Pref.Kind.INT -> sp.getInt(pref.key, pref.default as Int) as T
            Pref.Kind.STRING -> (sp.getString(pref.key, pref.default as String) ?: pref.default) as T
        }

    fun <T> put(pref: Pref<T>, value: T) {
        sp.edit().apply {
            when (pref.kind) {
                Pref.Kind.BOOL -> putBoolean(pref.key, value as Boolean)
                Pref.Kind.INT -> putInt(pref.key, value as Int)
                Pref.Kind.STRING -> putString(pref.key, value as String)
            }
        }.apply()
        flows[pref.key]?.value = value
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> flow(pref: Pref<T>): Flow<T> =
        (flows.getOrPut(pref.key) { MutableStateFlow<Any?>(now(pref)) } as MutableStateFlow<T>).asStateFlow()

    @Composable
    fun <T> state(pref: Pref<T>): State<T> = flow(pref).collectAsState(initial = now(pref))
}
