package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyShelfDataStore by preferencesDataStore(name = "studyshelf_prefs")

class SessionDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val DARK_MODE_PREFERENCE = stringPreferencesKey("dark_mode_preference") // "system", "dark", "light"
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    val activeUserIdFlow: Flow<String?> = context.studyShelfDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_USER_ID]?.takeIf { it.isNotBlank() }
    }

    val darkModePreferenceFlow: Flow<String> = context.studyShelfDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE_PREFERENCE] ?: "system"
    }

    val onboardingSeenFlow: Flow<Boolean> = context.studyShelfDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_SEEN] ?: false
    }

    suspend fun setActiveUserId(userId: String?) {
        context.studyShelfDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_USER_ID)
            } else {
                prefs[Keys.ACTIVE_USER_ID] = userId
            }
        }
    }

    suspend fun setDarkModePreference(mode: String) {
        context.studyShelfDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE_PREFERENCE] = mode
        }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.studyShelfDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_SEEN] = seen
        }
    }
}
