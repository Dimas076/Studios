package com.music.bitchord.ui.onboarding

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore by preferencesDataStore(name = "studios_onboarding_datastore")

/**
 * Preferences DataStore backing first-install video onboarding state and saved user name.
 */
object OnboardingPreferences {
    private val KEY_USER_NAME = stringPreferencesKey("onboarding_user_name")
    private val KEY_COMPLETED = booleanPreferencesKey("onboarding_video_completed")

    fun userNameFlow(context: Context): Flow<String> =
        context.applicationContext.onboardingDataStore.data.map { prefs ->
            prefs[KEY_USER_NAME].orEmpty()
        }

    fun completedFlow(context: Context): Flow<Boolean> =
        context.applicationContext.onboardingDataStore.data.map { prefs ->
            prefs[KEY_COMPLETED] ?: false
        }

    suspend fun saveUserName(context: Context, name: String) {
        context.applicationContext.onboardingDataStore.edit { prefs ->
            prefs[KEY_USER_NAME] = name.trim()
        }
    }

    suspend fun markCompleted(context: Context) {
        context.applicationContext.onboardingDataStore.edit { prefs ->
            prefs[KEY_COMPLETED] = true
        }
    }
}
