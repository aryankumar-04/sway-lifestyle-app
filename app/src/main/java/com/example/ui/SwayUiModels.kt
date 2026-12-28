package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.data.AchievementState
import com.example.data.ActivityEntry
import com.example.data.DayBucket
import com.example.data.EventEntity
import com.example.data.GoalEntity
import com.example.data.GoalPeriod
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.data.UserSettings

enum class NoteFilter(val label: String) {
    ALL("All"),
    SHORTCUT("Shortcut"),
    TAGS("Tags"),
    RECENT("Recent"),
    SHARED("Shared"),
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    DONE("Done"),
}

enum class SortOrder(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    TITLE_ASC("Title A–Z"),
}

sealed interface SnackbarMessage {
    data class Text(val value: String) : SnackbarMessage
    data class UndoDelete(val label: String, val onUndo: () -> Unit) : SnackbarMessage
}

@Immutable
data class ChartBarItem(
    val label: String,
    val fraction: Float,
)

@Immutable
data class NotebookCountItem(
    val name: String,
    val count: Int,
)

@Immutable
data class DisplayNoteItem(
    val note: NoteEntity,
    val dateBadgeText: String,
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
data class AppChromeState(
    val isReady: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val effectiveIs24Hour: Boolean = false,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val todayStartMillis: Long = 0L,
    val selectedCalendarDayMillis: Long = 0L,
)

@Immutable
data class CreateUiState(
    val isLoaded: Boolean = false,
    val userName: String = "",
    val todayDateLabel: String = "",
    val dailyTipIndex: Int = 0,
    val profileProgress: Float = 0f,
    val profileProgressPercent: Int = 0,
    val topRecentActivity: List<ActivityEntry> = emptyList(),
    val hasAnyActivity: Boolean = false,
)

@Immutable
data class NotesUiState(
    val activeFilter: NoteFilter = NoteFilter.ALL,
    val activeNotebook: String? = null,
    val filteredNotes: List<DisplayNoteItem> = emptyList(),
    val pinnedNotes: List<NoteEntity> = emptyList(),
    val notebookCounts: List<NotebookCountItem> = emptyList(),
    val recentEdited: List<DisplayRecentNoteItem> = emptyList(),
)

@Immutable
data class GoalsUiState(
    val selectedPeriod: GoalPeriod = GoalPeriod.WEEKLY,
    val periodCompletedTasks: Int = 0,
    val periodTotalTasks: Int = 0,
    val periodProgress: Float = 0f,
    val periodPercent: Int = 0,
    val periodDayBuckets: List<DayBucket> = emptyList(),
    val todayShortDate: String = "",
    val focusTotalLabel: String = "0m",
    val focusBars: List<ChartBarItem> = emptyList(),
    val goalsPreview: List<GoalEntity> = emptyList(),
    val hasGoals: Boolean = false,
    val streakDays: Int = 0,
    val weekDayLetters: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    val weekStreakChecks: List<Boolean> = List(7) { false },
    val achievements: AchievementState = AchievementState(false, false, false, 0, 0),
)

@Immutable
data class TasksUiState(
    val activeFilter: TaskFilter = TaskFilter.ALL,
    val todayDateLabel: String = "",
    val totalDoneAll: Int = 0,
    val totalAll: Int = 0,
    val summaryProgress: Float = 0f,
    val todayPending: List<DisplayTaskItem> = emptyList(),
    val upcomingPending: List<DisplayTaskItem> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val weekBars: List<ChartBarItem> = emptyList(),
    val weekTotalFinished: Int = 0,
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
    val firstUpcomingDayMillis: Long? = null,
)

@Immutable
data class SearchUiState(
    val isSearching: Boolean = true,
    val settledQuery: String = "",
    val matchingNotes: List<NoteEntity> = emptyList(),
    val matchingTasks: List<TaskEntity> = emptyList(),
    val matchingEvents: List<DisplaySearchEvent> = emptyList(),
)
