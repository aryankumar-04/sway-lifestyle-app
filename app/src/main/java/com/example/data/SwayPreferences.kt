package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.swayDataStore: DataStore<Preferences> by preferencesDataStore(name = "sway_settings")

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class UserSettings(
    val userName: String = "",
    val hasCompletedOnboarding: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hasSeededSampleData: Boolean = false,
)

class SwayPreferences(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAMPLE_SEEDED = booleanPreferencesKey("sample_seeded")
    }

    val settingsFlow: Flow<UserSettings> = context.swayDataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            hasSeededSampleData = prefs[Keys.SAMPLE_SEEDED] ?: false,
        )
    }

    suspend fun completeOnboarding(name: String) {
        val cleaned = name.trim().take(40)
        context.swayDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleaned
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun updateUserName(name: String) {
        val cleaned = name.trim().take(40)
        context.swayDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleaned
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun markSampleSeeded(seeded: Boolean) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.SAMPLE_SEEDED] = seeded
        }
    }
}
