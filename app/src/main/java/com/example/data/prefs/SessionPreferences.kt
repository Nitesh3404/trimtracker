package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.trimTrackDataStore by preferencesDataStore(name = "trimtrack_prefs")

data class UserSessionPrefs(
    val loggedInUserId: Long? = null,
    val isDarkMode: Boolean = false,
    val languageCode: String = "en"
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = longPreferencesKey("logged_in_user_id")
        val DARK_MODE = booleanPreferencesKey("is_dark_mode_v2")
        val LANGUAGE = stringPreferencesKey("language_code")
    }

    val prefsFlow: Flow<UserSessionPrefs> = context.trimTrackDataStore.data.map { prefs ->
        val rawId = prefs[Keys.USER_ID] ?: -1L
        UserSessionPrefs(
            loggedInUserId = if (rawId > 0L) rawId else null,
            isDarkMode = prefs[Keys.DARK_MODE] ?: false,
            languageCode = prefs[Keys.LANGUAGE] ?: "en"
        )
    }

    suspend fun setLoggedInUserId(userId: Long?) {
        context.trimTrackDataStore.edit { prefs ->
            if (userId == null || userId <= 0L) {
                prefs.remove(Keys.USER_ID)
            } else {
                prefs[Keys.USER_ID] = userId
            }
        }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.trimTrackDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = dark
        }
    }

    suspend fun setLanguage(code: String) {
        context.trimTrackDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = code
        }
    }
}
