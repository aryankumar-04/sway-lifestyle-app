package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.swayDataStore: DataStore<Preferences> by preferencesDataStore(name = "sway_settings")

const val PROFILE_NAME_MAX_LENGTH = 30
const val PROFILE_DESC_MAX_LENGTH = 100

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class WeekStartDay(val key: String, val label: String) {
    SUNDAY("sunday", "Sunday"),
    MONDAY("monday", "Monday");

    companion object {
        fun fromKey(key: String?): WeekStartDay = entries.firstOrNull { it.key == key } ?: MONDAY
    }
}

enum class TimeFormatMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    H12("12h", "12-hour"),
    H24("24h", "24-hour");

    fun resolveIs24Hour(systemIs24Hour: Boolean): Boolean = when (this) {
        SYSTEM -> systemIs24Hour
        H12 -> false
        H24 -> true
    }

    companion object {
        fun fromKey(key: String?): TimeFormatMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class StartScreen(val key: String, val label: String) {
    CREATE("create", "Create"),
    NOTES("notes", "Notes"),
    GOALS("goals", "Goals"),
    TASKS("tasks", "Tasks"),
    CALENDAR("calendar", "Calendar");

    companion object {
        fun fromKey(key: String?): StartScreen = entries.firstOrNull { it.key == key } ?: CREATE
    }
}

data class UserSettings(
    val userName: String = "",
    val userDescription: String = "",
    val avatarPath: String? = null,
    val hasCompletedOnboarding: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    val timeFormatMode: TimeFormatMode = TimeFormatMode.SYSTEM,
    val startScreen: StartScreen = StartScreen.CREATE,
    val hasSeededSampleData: Boolean = false,
    val disableSampleReseed: Boolean = false,
) {
    val initials: String
        get() = computeProfileInitials(userName)
}

fun computeProfileInitials(rawName: String): String {
    val cleaned = rawName.trim()
    if (cleaned.isEmpty()) return "S"
    val parts = cleaned
        .split(' ', '.', '_', '-', '\t')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.isNotEmpty() -> parts[0].take(2).uppercase()
        else -> cleaned.take(1).uppercase()
    }
}

class SwayPreferences(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_DESCRIPTION = stringPreferencesKey("user_description")
        val AVATAR_PATH = stringPreferencesKey("avatar_path")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val TIME_FORMAT_MODE = stringPreferencesKey("time_format_mode")
        val START_SCREEN = stringPreferencesKey("start_screen")
        val SAMPLE_SEEDED = booleanPreferencesKey("sample_seeded")
        val DISABLE_SAMPLE_RESEED = booleanPreferencesKey("disable_sample_reseed")
    }

    val settingsFlow: Flow<UserSettings> = context.swayDataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            userDescription = prefs[Keys.USER_DESCRIPTION].orEmpty(),
            avatarPath = prefs[Keys.AVATAR_PATH]?.takeIf { it.isNotBlank() },
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            weekStartDay = WeekStartDay.fromKey(prefs[Keys.WEEK_START_DAY]),
            timeFormatMode = TimeFormatMode.fromKey(prefs[Keys.TIME_FORMAT_MODE]),
            startScreen = StartScreen.fromKey(prefs[Keys.START_SCREEN]),
            hasSeededSampleData = prefs[Keys.SAMPLE_SEEDED] ?: false,
            disableSampleReseed = prefs[Keys.DISABLE_SAMPLE_RESEED] ?: false,
        )
    }

    suspend fun currentSettings(): UserSettings = settingsFlow.first()

    suspend fun completeOnboarding(name: String) {
        val cleaned = name.trim().take(PROFILE_NAME_MAX_LENGTH)
        context.swayDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleaned
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun saveProfile(name: String, description: String) {
        val cleanedName = name.trim().take(PROFILE_NAME_MAX_LENGTH)
        val cleanedDesc = description.trim().take(PROFILE_DESC_MAX_LENGTH)
        context.swayDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleanedName
            prefs[Keys.USER_DESCRIPTION] = cleanedDesc
        }
    }

    suspend fun updateAvatarPath(path: String?) {
        context.swayDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.AVATAR_PATH)
            } else {
                prefs[Keys.AVATAR_PATH] = path
            }
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun updateWeekStartDay(day: WeekStartDay) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.WEEK_START_DAY] = day.key
        }
    }

    suspend fun updateTimeFormatMode(mode: TimeFormatMode) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.TIME_FORMAT_MODE] = mode.key
        }
    }

    suspend fun updateStartScreen(screen: StartScreen) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.START_SCREEN] = screen.key
        }
    }

    suspend fun markSampleSeeded(seeded: Boolean) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.SAMPLE_SEEDED] = seeded
        }
    }

    suspend fun restoreFromBackup(settings: UserSettings, avatarPath: String?) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName.trim().take(PROFILE_NAME_MAX_LENGTH)
            prefs[Keys.USER_DESCRIPTION] = settings.userDescription.trim().take(PROFILE_DESC_MAX_LENGTH)
            if (avatarPath.isNullOrBlank()) {
                prefs.remove(Keys.AVATAR_PATH)
            } else {
                prefs[Keys.AVATAR_PATH] = avatarPath
            }
            prefs[Keys.ONBOARDING_DONE] = settings.hasCompletedOnboarding
            prefs[Keys.THEME_MODE] = settings.themeMode.key
            prefs[Keys.WEEK_START_DAY] = settings.weekStartDay.key
            prefs[Keys.TIME_FORMAT_MODE] = settings.timeFormatMode.key
            prefs[Keys.START_SCREEN] = settings.startScreen.key
            prefs[Keys.SAMPLE_SEEDED] = settings.hasSeededSampleData
            prefs[Keys.DISABLE_SAMPLE_RESEED] = settings.disableSampleReseed
        }
    }

    suspend fun wipeAllAndSuppressSampleData() {
        context.swayDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.ONBOARDING_DONE] = false
            prefs[Keys.SAMPLE_SEEDED] = false
            prefs[Keys.DISABLE_SAMPLE_RESEED] = true
        }
    }
}
