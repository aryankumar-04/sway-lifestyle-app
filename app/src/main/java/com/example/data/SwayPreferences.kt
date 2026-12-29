package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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

enum class FocusTimerStatus(val key: String) {
    IDLE("idle"),
    RUNNING("running"),
    PAUSED("paused");

    companion object {
        fun fromKey(key: String?): FocusTimerStatus =
            entries.firstOrNull { it.key == key } ?: IDLE
    }
}

data class PersistedFocusTimerState(
    val status: FocusTimerStatus = FocusTimerStatus.IDLE,
    val totalDurationSeconds: Int = 25 * 60,
    val startedAtMillis: Long = 0L,
    val pausedRemainingSeconds: Int = 25 * 60,
    val linkedGoalId: Long? = null,
) {
    fun remainingSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        return when (status) {
            FocusTimerStatus.IDLE -> totalDurationSeconds
            FocusTimerStatus.PAUSED -> pausedRemainingSeconds.coerceAtLeast(0)
            FocusTimerStatus.RUNNING -> {
                val elapsedSec = ((nowMillis - startedAtMillis).coerceAtLeast(0L) / 1000L).toInt()
                (pausedRemainingSeconds - elapsedSec).coerceAtLeast(0)
            }
        }
    }

    fun endEpochMillis(): Long =
        startedAtMillis + pausedRemainingSeconds.coerceAtLeast(0) * 1000L

    fun elapsedMinutes(nowMillis: Long = System.currentTimeMillis()): Int {
        val elapsedSec = (totalDurationSeconds - remainingSeconds(nowMillis)).coerceAtLeast(0)
        return (elapsedSec / 60).coerceAtLeast(0)
    }
}

data class PersistedAchievements(
    val earlyBirdUnlocked: Boolean = false,
    val taskMasterUnlocked: Boolean = false,
    val deepFocusUnlocked: Boolean = false,
)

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
    val sampleCleanupDone: Boolean = false,
    val sortNotes: SortOrder = SortOrder.NEWEST,
    val sortTasks: SortOrder = SortOrder.NEWEST,
    val sortGoals: SortOrder = SortOrder.NEWEST,
    val sortCalendar: SortOrder = SortOrder.NEWEST,
    val exactAlarmExplainedOnce: Boolean = false,
    val notificationsPermissionAskedOnce: Boolean = false,
    val permissionFlowDone: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val persistedAchievements: PersistedAchievements = PersistedAchievements(),
    val quoteDeck: QuoteDeckState = QuoteDeckState(),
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
        val SAMPLE_CLEANUP_DONE = booleanPreferencesKey("sample_cleanup_v1_done")

        // Per-tab sort choices
        val SORT_NOTES = stringPreferencesKey("sort_notes")
        val SORT_TASKS = stringPreferencesKey("sort_tasks")
        val SORT_GOALS = stringPreferencesKey("sort_goals")
        val SORT_CALENDAR = stringPreferencesKey("sort_calendar")

        // Exact alarm explanation shown once
        val EXACT_ALARM_EXPLAINED = booleanPreferencesKey("exact_alarm_explained_once")
        val NOTIF_PERM_ASKED_ONCE = booleanPreferencesKey("notif_perm_asked_once")
        val PERMISSION_FLOW_DONE = booleanPreferencesKey("permission_flow_done")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")

        // Persistent unlocked achievement flags
        val ACH_EARLY_BIRD = booleanPreferencesKey("ach_early_bird_unlocked")
        val ACH_TASK_MASTER = booleanPreferencesKey("ach_task_master_unlocked")
        val ACH_DEEP_FOCUS = booleanPreferencesKey("ach_deep_focus_unlocked")

        // Daily Quote shuffle deck
        val QUOTE_DECK_REMAINING = stringPreferencesKey("quote_deck_remaining")
        val QUOTE_CURRENT_INDEX = intPreferencesKey("quote_current_index")
        val QUOTE_LAST_DAY = longPreferencesKey("quote_last_shown_day")

        // Focus timer persisted state
        val TIMER_STATUS = stringPreferencesKey("timer_status")
        val TIMER_TOTAL_SEC = intPreferencesKey("timer_total_duration_sec")
        val TIMER_STARTED_MS = longPreferencesKey("timer_started_at_ms")
        val TIMER_PAUSED_REM_SEC = intPreferencesKey("timer_paused_remaining_sec")
        val TIMER_LINKED_GOAL_ID = longPreferencesKey("timer_linked_goal_id")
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
            sampleCleanupDone = prefs[Keys.SAMPLE_CLEANUP_DONE] ?: false,
            sortNotes = SortOrder.fromKey(prefs[Keys.SORT_NOTES]),
            sortTasks = SortOrder.fromKey(prefs[Keys.SORT_TASKS]),
            sortGoals = SortOrder.fromKey(prefs[Keys.SORT_GOALS]),
            sortCalendar = SortOrder.fromKey(prefs[Keys.SORT_CALENDAR]),
            exactAlarmExplainedOnce = prefs[Keys.EXACT_ALARM_EXPLAINED] ?: false,
            notificationsPermissionAskedOnce = prefs[Keys.NOTIF_PERM_ASKED_ONCE] ?: false,
            permissionFlowDone = prefs[Keys.PERMISSION_FLOW_DONE] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            persistedAchievements = PersistedAchievements(
                earlyBirdUnlocked = prefs[Keys.ACH_EARLY_BIRD] ?: false,
                taskMasterUnlocked = prefs[Keys.ACH_TASK_MASTER] ?: false,
                deepFocusUnlocked = prefs[Keys.ACH_DEEP_FOCUS] ?: false,
            ),
            quoteDeck = QuoteDeckState(
                remainingIndices = DailyQuotes.decodeIndices(prefs[Keys.QUOTE_DECK_REMAINING]),
                currentIndex = prefs[Keys.QUOTE_CURRENT_INDEX] ?: -1,
                lastShownDayMillis = prefs[Keys.QUOTE_LAST_DAY] ?: 0L,
            ),
        )
    }

    val focusTimerFlow: Flow<PersistedFocusTimerState> = context.swayDataStore.data.map { prefs ->
        val rawGoalId = prefs[Keys.TIMER_LINKED_GOAL_ID] ?: -1L
        PersistedFocusTimerState(
            status = FocusTimerStatus.fromKey(prefs[Keys.TIMER_STATUS]),
            totalDurationSeconds = (prefs[Keys.TIMER_TOTAL_SEC] ?: (25 * 60)).coerceAtLeast(60),
            startedAtMillis = prefs[Keys.TIMER_STARTED_MS] ?: 0L,
            pausedRemainingSeconds = (prefs[Keys.TIMER_PAUSED_REM_SEC] ?: (25 * 60)).coerceAtLeast(0),
            linkedGoalId = if (rawGoalId > 0L) rawGoalId else null,
        )
    }

    suspend fun currentSettings(): UserSettings = settingsFlow.first()
    suspend fun currentFocusTimer(): PersistedFocusTimerState = focusTimerFlow.first()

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
        context.swayDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.key }
    }

    suspend fun updateWeekStartDay(day: WeekStartDay) {
        context.swayDataStore.edit { prefs -> prefs[Keys.WEEK_START_DAY] = day.key }
    }

    suspend fun updateTimeFormatMode(mode: TimeFormatMode) {
        context.swayDataStore.edit { prefs -> prefs[Keys.TIME_FORMAT_MODE] = mode.key }
    }

    suspend fun updateStartScreen(screen: StartScreen) {
        context.swayDataStore.edit { prefs -> prefs[Keys.START_SCREEN] = screen.key }
    }

    suspend fun updateSortNotes(order: SortOrder) {
        context.swayDataStore.edit { prefs -> prefs[Keys.SORT_NOTES] = order.key }
    }

    suspend fun updateSortTasks(order: SortOrder) {
        context.swayDataStore.edit { prefs -> prefs[Keys.SORT_TASKS] = order.key }
    }

    suspend fun updateSortGoals(order: SortOrder) {
        context.swayDataStore.edit { prefs -> prefs[Keys.SORT_GOALS] = order.key }
    }

    suspend fun updateSortCalendar(order: SortOrder) {
        context.swayDataStore.edit { prefs -> prefs[Keys.SORT_CALENDAR] = order.key }
    }

    suspend fun markExactAlarmExplained() {
        context.swayDataStore.edit { prefs -> prefs[Keys.EXACT_ALARM_EXPLAINED] = true }
    }

    suspend fun markNotificationsPermissionAsked() {
        context.swayDataStore.edit { prefs -> prefs[Keys.NOTIF_PERM_ASKED_ONCE] = true }
    }

    suspend fun markPermissionFlowDone() {
        context.swayDataStore.edit { prefs -> prefs[Keys.PERMISSION_FLOW_DONE] = true }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.swayDataStore.edit { prefs -> prefs[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun saveUnlockedAchievements(achievements: PersistedAchievements) {
        context.swayDataStore.edit { prefs ->
            if (achievements.earlyBirdUnlocked) prefs[Keys.ACH_EARLY_BIRD] = true
            if (achievements.taskMasterUnlocked) prefs[Keys.ACH_TASK_MASTER] = true
            if (achievements.deepFocusUnlocked) prefs[Keys.ACH_DEEP_FOCUS] = true
        }
    }

    suspend fun saveQuoteDeck(state: QuoteDeckState) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.QUOTE_DECK_REMAINING] = DailyQuotes.encodeIndices(state.remainingIndices)
            prefs[Keys.QUOTE_CURRENT_INDEX] = state.currentIndex
            prefs[Keys.QUOTE_LAST_DAY] = state.lastShownDayMillis
        }
    }

    suspend fun saveFocusTimer(state: PersistedFocusTimerState) {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.TIMER_STATUS] = state.status.key
            prefs[Keys.TIMER_TOTAL_SEC] = state.totalDurationSeconds
            prefs[Keys.TIMER_STARTED_MS] = state.startedAtMillis
            prefs[Keys.TIMER_PAUSED_REM_SEC] = state.pausedRemainingSeconds
            if (state.linkedGoalId != null && state.linkedGoalId > 0L) {
                prefs[Keys.TIMER_LINKED_GOAL_ID] = state.linkedGoalId
            } else {
                prefs.remove(Keys.TIMER_LINKED_GOAL_ID)
            }
        }
    }

    suspend fun markSampleSeeded(seeded: Boolean) {
        context.swayDataStore.edit { prefs -> prefs[Keys.SAMPLE_SEEDED] = seeded }
    }

    suspend fun markSampleCleanupDone() {
        context.swayDataStore.edit { prefs ->
            prefs[Keys.SAMPLE_CLEANUP_DONE] = true
            prefs[Keys.SAMPLE_SEEDED] = false
            prefs[Keys.DISABLE_SAMPLE_RESEED] = true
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
            prefs[Keys.SORT_NOTES] = settings.sortNotes.key
            prefs[Keys.SORT_TASKS] = settings.sortTasks.key
            prefs[Keys.SORT_GOALS] = settings.sortGoals.key
            prefs[Keys.SORT_CALENDAR] = settings.sortCalendar.key
            prefs[Keys.EXACT_ALARM_EXPLAINED] = settings.exactAlarmExplainedOnce
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.ACH_EARLY_BIRD] = settings.persistedAchievements.earlyBirdUnlocked
            prefs[Keys.ACH_TASK_MASTER] = settings.persistedAchievements.taskMasterUnlocked
            prefs[Keys.ACH_DEEP_FOCUS] = settings.persistedAchievements.deepFocusUnlocked
            prefs[Keys.QUOTE_DECK_REMAINING] = DailyQuotes.encodeIndices(settings.quoteDeck.remainingIndices)
            prefs[Keys.QUOTE_CURRENT_INDEX] = settings.quoteDeck.currentIndex
            prefs[Keys.QUOTE_LAST_DAY] = settings.quoteDeck.lastShownDayMillis
        }
    }

    suspend fun wipeAllAndSuppressSampleData() {
        context.swayDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.ONBOARDING_DONE] = false
            prefs[Keys.SAMPLE_SEEDED] = false
            prefs[Keys.DISABLE_SAMPLE_RESEED] = true
            prefs[Keys.SAMPLE_CLEANUP_DONE] = true
        }
    }
}
