package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.data.AchievementState
import com.example.data.ActivityEntry
import com.example.data.CustomOptionEntity
import com.example.data.DayBucket
import com.example.data.EventEntity
import com.example.data.FocusSessionEntity
import com.example.data.GoalEntity
import com.example.data.GoalPeriod
import com.example.data.GoalProgressSummary
import com.example.data.NoteEntity
import com.example.data.PersistedFocusTimerState
import com.example.data.SortOrder
import com.example.data.SwayQuote
import com.example.data.TaskEntity
import com.example.data.TasksWeekDayProgress
import com.example.data.UserSettings

enum class SortTarget {
    NOTES, TASKS, GOALS, CALENDAR
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    NOTES("Notes"),
    TASKS("Tasks"),
    EVENTS("Events"),
    GOALS("Goals"),
}

sealed interface NotesSubRoute {
    data object Root : NotesSubRoute
    data class Notebook(val name: String) : NotesSubRoute
    data object Shortcut : NotesSubRoute
    data object Recent : NotesSubRoute
    data object Tags : NotesSubRoute
    data class TagNotes(val tag: String) : NotesSubRoute
}

sealed interface SnackbarMessage {
    data class Info(val value: String) : SnackbarMessage
    data class Error(val value: String) : SnackbarMessage
    data class UndoDelete(val label: String, val onUndo: () -> Unit) : SnackbarMessage
}

@Immutable
data class ChartBarItem(
    val label: String,
    val fraction: Float,
    val isToday: Boolean = false,
)

@Immutable
data class NotebookCountItem(
    val name: String,
    val count: Int,
    val customOption: CustomOptionEntity? = null,
)

@Immutable
data class TagCountItem(
    val tag: String,
    val count: Int,
)

@Immutable
data class DisplayNoteItem(
    val note: NoteEntity,
    val dateBadgeText: String,
    val priorityColorHex: String? = null,
)

@Immutable
data class DisplayRecentNoteItem(
    val note: NoteEntity,
    val relativeTimeText: String,
)

@Immutable
data class DisplayTaskItem(
    val task: TaskEntity,
    val metaText: String,
    val statusLabel: String,
    val statusColorHex: String,
    val labelText: String,
    val labelColorHex: String,
)

@Immutable
data class TaskFilterPillItem(
    val key: String,
    val label: String,
    val colorHex: String? = null,
)

@Immutable
data class DisplayCalendarDay(
    val dayMillis: Long,
    val dayLetter: String,
    val dayNumber: String,
    val testTag: String,
    val isToday: Boolean = false,
)

@Immutable
sealed interface DisplayTimelineItem {
    val stableKey: String
    val contentType: String

    @Immutable
    data class EventRow(
        val event: EventEntity,
        val clockPart: String,
        val suffixPart: String,
        val rangeLabel: String,
    ) : DisplayTimelineItem {
        override val stableKey: String get() = "event_${event.id}"
        override val contentType: String get() = if (event.isBreak) "break_card" else "event_row"
    }

    @Immutable
    data class DatedTaskRow(
        val task: TaskEntity,
        val clockPart: String,
        val suffixPart: String,
        val rangeLabel: String,
    ) : DisplayTimelineItem {
        override val stableKey: String get() = "dtask_${task.id}"
        override val contentType: String get() = "event_row"
    }
}

@Immutable
data class DisplayUpcomingEvent(
    val event: EventEntity,
    val monthShort: String,
    val dayNumber: String,
    val startTimeText: String,
)

@Immutable
data class DisplaySearchEvent(
    val event: EventEntity,
    val shortDateText: String,
)

@Immutable
data class UpcomingReminderItem(
    val id: String,
    val type: String, // "task" | "event" | "goal"
    val entityId: Long,
    val title: String,
    val typeLabel: String,
    val whenLabel: String,
    val triggerMillis: Long,
    val colorKey: String,
)

@Immutable
data class FocusSessionDisplayItem(
    val session: FocusSessionEntity,
    val dateLabel: String,
    val durationLabel: String,
    val linkedGoalTitle: String? = null,
)

@Immutable
data class AppChromeState(
    val isReady: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val effectiveIs24Hour: Boolean = false,
    val todayStartMillis: Long = 0L,
    val selectedCalendarDayMillis: Long = 0L,
    val customOptions: List<CustomOptionEntity> = emptyList(),
)

@Immutable
data class CreateUiState(
    val isLoaded: Boolean = false,
    val userName: String = "",
    val todayDateLabel: String = "",
    val dailyQuote: SwayQuote = SwayQuote("Start small, but start today.", "Sway"),
    val profileProgress: Float = 0f,
    val profileProgressPercent: Int = 0,
    val topRecentActivity: List<ActivityEntry> = emptyList(),
    val hasAnyActivity: Boolean = false,
    val upcomingReminderCount: Int = 0,
)

@Immutable
data class NotesUiState(
    val dailyNotes: List<DisplayNoteItem> = emptyList(),
    val allDisplayNotes: List<DisplayNoteItem> = emptyList(),
    val shortcutNotes: List<DisplayNoteItem> = emptyList(),
    val recentNotesFull: List<DisplayNoteItem> = emptyList(),
    val pinnedNotes: List<DisplayNoteItem> = emptyList(),
    val notebookCounts: List<NotebookCountItem> = emptyList(),
    val tagCounts: List<TagCountItem> = emptyList(),
    val recentEdited: List<DisplayRecentNoteItem> = emptyList(),
    val sortOrder: SortOrder = SortOrder.NEWEST,
)

@Immutable
data class GoalsUiState(
    val selectedPeriod: GoalPeriod = GoalPeriod.WEEKLY,
    val periodGoalsCompleted: Int = 0,
    val periodGoalsTotal: Int = 0,
    val periodAveragePercent: Int = 0,
    val activityDateMillis: Long = 0L,
    val activityCompletedTasks: Int = 0,
    val activityTotalTasks: Int = 0,
    val activityDayBuckets: List<DayBucket> = emptyList(),
    val todayShortDate: String = "",
    val focusTotalLabel: String = "0m",
    val focusBars: List<ChartBarItem> = emptyList(),
    val focusHistory: List<FocusSessionDisplayItem> = emptyList(),
    val focusTimerState: PersistedFocusTimerState = PersistedFocusTimerState(),
    val allGoalSummaries: List<GoalProgressSummary> = emptyList(),
    val periodGoalSummaries: List<GoalProgressSummary> = emptyList(),
    val pinnedPeriodGoalSummaries: List<GoalProgressSummary> = emptyList(),
    val unpinnedPeriodGoalSummaries: List<GoalProgressSummary> = emptyList(),
    val goalsPreview: List<GoalProgressSummary> = emptyList(),
    val hasGoals: Boolean = false,
    val streakDays: Int = 0,
    val weekDayLetters: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    val weekStreakChecks: List<Boolean> = List(7) { false },
    val achievements: AchievementState = AchievementState(false, false, false, 0, 0),
    val sortOrder: SortOrder = SortOrder.NEWEST,
)

@Immutable
data class TasksUiState(
    val activeFilterKey: String = "all",
    val filterPills: List<TaskFilterPillItem> = emptyList(),
    val todayDateLabel: String = "",
    val totalDoneAll: Int = 0,
    val totalAll: Int = 0,
    val summaryProgress: Float = 0f,
    val pinnedPending: List<DisplayTaskItem> = emptyList(),
    val overduePending: List<DisplayTaskItem> = emptyList(),
    val todayPending: List<DisplayTaskItem> = emptyList(),
    val upcomingPending: List<DisplayTaskItem> = emptyList(),
    val anytimePending: List<DisplayTaskItem> = emptyList(),
    val completedTasks: List<DisplayTaskItem> = emptyList(),
    val weekBars: List<ChartBarItem> = emptyList(),
    val weekDayBars: List<TasksWeekDayProgress> = emptyList(),
    val weekRangeLabel: String = "",
    val weekOffset: Int = 0,
    val weekTotalFinished: Int = 0,
    val weekTotalTasks: Int = 0,
    val sortOrder: SortOrder = SortOrder.NEWEST,
)

@Immutable
data class CalendarUiState(
    val selectedDayMillis: Long = 0L,
    val todayDayMillis: Long = 0L,
    val selectedDateLabel: String = "",
    val dateStripDays: List<DisplayCalendarDay> = emptyList(),
    val timelineItems: List<DisplayTimelineItem> = emptyList(),
    val eventCount: Int = 0,
    val breakCount: Int = 0,
    val focusCount: Int = 0,
    val upcomingEvents: List<DisplayUpcomingEvent> = emptyList(),
    val allUpcomingEvents: List<DisplayUpcomingEvent> = emptyList(),
    val firstUpcomingDayMillis: Long? = null,
    val sortOrder: SortOrder = SortOrder.NEWEST,
)

@Immutable
data class SearchUiState(
    val isSearching: Boolean = true,
    val settledQuery: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val matchingNotes: List<NoteEntity> = emptyList(),
    val matchingTasks: List<TaskEntity> = emptyList(),
    val matchingEvents: List<DisplaySearchEvent> = emptyList(),
    val matchingGoals: List<GoalEntity> = emptyList(),
)

data class NotificationDeepLink(
    val type: String,
    val id: Long,
    val token: Long = System.nanoTime(),
)
