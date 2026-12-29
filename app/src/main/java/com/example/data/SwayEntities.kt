package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Calendar

const val ALL_DAYS_MASK = 0x7F // Bits 0..6 correspond to Sun..Sat (Calendar.DAY_OF_WEEK - 1)

enum class SortOrder(val key: String, val label: String) {
    NEWEST("newest", "Newest first"),
    OLDEST("oldest", "Oldest first"),
    TITLE_ASC("title_asc", "Title A–Z");

    companion object {
        fun fromKey(key: String?): SortOrder =
            entries.firstOrNull { it.key == key } ?: NEWEST
    }
}

enum class ReminderOffset(val minutes: Int?, val label: String) {
    OFF(null, "Off"),
    AT_TIME(0, "At time"),
    MIN_5(5, "5 min before"),
    MIN_10(10, "10 min before"),
    MIN_30(30, "30 min before"),
    DAY_1(1440, "1 day before");

    companion object {
        fun fromMinutes(minutes: Int?): ReminderOffset =
            entries.firstOrNull { it.minutes == minutes } ?: OFF

        fun isCustom(minutes: Int?): Boolean =
            minutes != null && entries.none { it.minutes == minutes }

        fun formatLabel(minutes: Int?): String {
            if (minutes == null) return OFF.label
            entries.firstOrNull { it.minutes == minutes }?.let { return it.label }
            return when {
                minutes % 1440 == 0 -> {
                    val d = minutes / 1440
                    if (d == 1) "1 day before" else "$d days before"
                }
                minutes % 60 == 0 -> {
                    val h = minutes / 60
                    if (h == 1) "1 hr before" else "$h hr before"
                }
                else -> "$minutes min before"
            }
        }
    }
}

enum class CustomOptionCategory(val key: String) {
    NOTEBOOK("notebook"),
    NOTE_TAG("note_tag"),
    NOTE_PRIORITY("note_priority"),
    TASK_STATUS("task_status"),
    TASK_LABEL("task_label"),
    FITNESS_ACTIVITY("fitness_activity"),
    GOAL_UNIT_HABIT("goal_unit_habit"),
    GOAL_UNIT_FITNESS("goal_unit_fitness"),
    GOAL_UNIT_STUDY("goal_unit_study"),
}

enum class GoalType(val key: String, val label: String) {
    HABIT("habit", "Habit"),
    FITNESS("fitness", "Fitness"),
    STUDY("study", "Study/Skill"),
    PROJECT("project", "Project");

    companion object {
        fun fromKey(key: String?): GoalType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STUDY
    }
}

enum class GoalPeriod(val key: String, val label: String) {
    WEEKLY("weekly", "Weekly"),
    DAILY("daily", "Daily"),
    MONTHLY("monthly", "Monthly"),
    ONE_TIME("one_time", "One-time");

    companion object {
        fun fromKey(key: String?): GoalPeriod =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ONE_TIME
    }
}

object SwayDefaults {
    val defaultNotebooks = listOf("Personal", "College", "Work", "Ideas")
    val defaultNoteTags = listOf("Study", "Work", "Personal", "Productive", "Design", "Meeting")
    val defaultNotePriorities: List<Pair<String, String>> = listOf(
        "High" to "#EF4444",
        "Medium" to "#F59E0B",
        "Low" to "#22C55E",
    )
    val defaultTaskLabels: List<Pair<String, String>> = listOf(
        "High Priority" to "#EF4444",
        "Medium" to "#F59E0B",
        "Low Priority" to "#22C55E",
        "Design" to "#A855F7",
        "Meeting" to "#3B82F6",
        "Study" to "#F59E0B",
        "Work" to "#6366F1",
    )
    val defaultFitnessActivities = listOf("Walking", "Running", "Cycling", "Push-ups", "Squats", "Yoga")
    val habitUnits = listOf("times", "glasses", "pages", "minutes")
    val fitnessUnits = listOf("reps", "sets", "minutes", "km")
    val studyUnits = listOf("minutes", "hours", "lessons")

    const val STATUS_TODO_COLOR = "#8B7FA8"
    const val STATUS_IN_PROGRESS_COLOR = "#3B82F6"
    const val STATUS_DONE_COLOR = "#8B5CF6"
    const val PRIORITY_HIGH_COLOR = "#EF4444"
    const val PRIORITY_MEDIUM_COLOR = "#F59E0B"
    const val PRIORITY_LOW_COLOR = "#22C55E"

    fun colorForPriority(name: String, customOptions: List<CustomOptionEntity> = emptyList()): String {
        val cleaned = name.trim()
        return when {
            cleaned.equals("High", ignoreCase = true) || cleaned.contains("High", ignoreCase = true) -> PRIORITY_HIGH_COLOR
            cleaned.equals("Medium", ignoreCase = true) -> PRIORITY_MEDIUM_COLOR
            cleaned.equals("Low", ignoreCase = true) || cleaned.contains("Low", ignoreCase = true) -> PRIORITY_LOW_COLOR
            else -> customOptions.firstOrNull {
                it.category == CustomOptionCategory.NOTE_PRIORITY.key &&
                    it.name.equals(cleaned, ignoreCase = true)
            }?.colorKey ?: "#8B5CF6"
        }
    }

    fun colorForTaskStatus(statusKey: String, customStatuses: List<CustomOptionEntity> = emptyList()): String {
        return when (statusKey) {
            TaskStatus.TODO.key -> STATUS_TODO_COLOR
            TaskStatus.IN_PROGRESS.key -> STATUS_IN_PROGRESS_COLOR
            TaskStatus.DONE.key -> STATUS_DONE_COLOR
            else -> customStatuses.firstOrNull {
                SwaySaveRules.toCustomStatusKey(it.name) == statusKey ||
                    it.name.equals(statusKey, ignoreCase = true)
            }?.colorKey ?: STATUS_TODO_COLOR
        }
    }

    fun labelForTaskStatus(statusKey: String, customStatuses: List<CustomOptionEntity> = emptyList()): String {
        TaskStatus.entries.firstOrNull { it.key == statusKey }?.let { return it.label }
        return customStatuses.firstOrNull {
            SwaySaveRules.toCustomStatusKey(it.name) == statusKey ||
                it.name.equals(statusKey, ignoreCase = true)
        }?.name ?: TaskStatus.TODO.label
    }

    fun colorForTaskLabel(label: String, customLabels: List<CustomOptionEntity> = emptyList()): String {
        val cleaned = label.trim()
        defaultTaskLabels.firstOrNull { it.first.equals(cleaned, ignoreCase = true) }?.let { return it.second }
        customLabels.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }?.let { return it.colorKey }
        return when {
            cleaned.contains("High", ignoreCase = true) -> PRIORITY_HIGH_COLOR
            cleaned.contains("Medium", ignoreCase = true) -> PRIORITY_MEDIUM_COLOR
            cleaned.contains("Low", ignoreCase = true) -> PRIORITY_LOW_COLOR
            else -> "#8B5CF6"
        }
    }

    fun isDayActive(mask: Int, epochMillis: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val bit = 1 shl (cal.get(Calendar.DAY_OF_WEEK) - 1) // Sun=0..Sat=6
        return (mask and bit) != 0
    }

    fun toggleDayBit(mask: Int, calendarDayOfWeek: Int): Int {
        val bit = 1 shl (calendarDayOfWeek - 1)
        val toggled = mask xor bit
        // Keep at least one day active so a goal is never permanently unscheduled.
        return if (toggled == 0) mask else toggled
    }

    fun formatDaysMask(mask: Int): String {
        val clean = mask and ALL_DAYS_MASK
        if (clean == ALL_DAYS_MASK) return "Every day"
        val weekdaysMask = (1 shl 1) or (1 shl 2) or (1 shl 3) or (1 shl 4) or (1 shl 5)
        val weekendsMask = (1 shl 0) or (1 shl 6)
        if (clean == weekdaysMask) return "Weekdays"
        if (clean == weekendsMask) return "Weekends"
        val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val order = listOf(1, 2, 3, 4, 5, 6, 0)
        return order.filter { (clean and (1 shl it)) != 0 }.joinToString(", ") { names[it] }
    }
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val notebook: String,
    val tag: String,
    val colorKey: String = "lavender",
    val isPinned: Boolean = false,
    val isShortcut: Boolean = false,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val priority: String = "",
)

enum class TaskStatus(val key: String, val label: String) {
    TODO("todo", "To Do"),
    IN_PROGRESS("in_progress", "In Progress"),
    DONE("done", "Done");

    companion object {
        fun fromKey(key: String?): TaskStatus = entries.firstOrNull { it.key == key } ?: TODO
    }
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val dueDateMillis: Long? = null,
    val dueTimeMinutes: Int? = null,
    val status: String = TaskStatus.TODO.key,
    val tag: String = "Medium",
    val colorKey: String = "lavender",
    val completedAt: Long? = null,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val description: String = "",
    val reminderOffsetMinutes: Int? = null,
    @ColumnInfo(defaultValue = "0") val isPinned: Boolean = false,
) {
    val isDone: Boolean get() = status == TaskStatus.DONE.key
}

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val dateMillis: Long,
    val startMinutes: Int,
    val endMinutes: Int,
    val isBreak: Boolean = false,
    val isFocusBlock: Boolean = false,
    val colorKey: String = "pink",
    val notes: String = "",
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val reminderOffsetMinutes: Int? = null,
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val iconKey: String = "school",
    val colorKey: String = "lavender",
    val currentCount: Int = 0,
    val targetCount: Int = 10,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val description: String = "",
    @ColumnInfo(defaultValue = "study") val type: String = GoalType.STUDY.key,
    @ColumnInfo(defaultValue = "one_time") val period: String = GoalPeriod.ONE_TIME.key,
    @ColumnInfo(defaultValue = "0") val isYesNo: Boolean = false,
    @ColumnInfo(defaultValue = "") val activityName: String = "",
    @ColumnInfo(defaultValue = "lessons") val unit: String = "lessons",
    @ColumnInfo(defaultValue = "10.0") val targetAmount: Double = 10.0,
    @ColumnInfo(defaultValue = "0") val startDateMillis: Long = 0L,
    val endDateMillis: Long? = null,
    @ColumnInfo(defaultValue = "127") val activeDaysMask: Int = ALL_DAYS_MASK,
    @ColumnInfo(defaultValue = "0") val isReminderEnabled: Boolean = false,
    val reminderTimeMinutes: Int? = null,
    @ColumnInfo(defaultValue = "0") val isPinned: Boolean = false,
) {
    val goalType: GoalType get() = GoalType.fromKey(type)
    val goalPeriod: GoalPeriod get() = GoalPeriod.fromKey(period)
    val effectiveTarget: Double get() = if (targetAmount > 0.0) targetAmount else targetCount.coerceAtLeast(1).toDouble()
    val progressFraction: Float
        get() = if (effectiveTarget <= 0.0) 0f else (currentCount.toDouble() / effectiveTarget).toFloat().coerceIn(0f, 1f)
    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

@Entity(
    tableName = "goal_logs",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("goalId"), Index("dateMillis")],
)
data class GoalLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val goalId: Long,
    val dateMillis: Long,
    val amount: Double,
    val linkedFocusSessionId: Long? = null,
    @ColumnInfo(defaultValue = "") val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "goal_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("goalId")],
)
data class GoalMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val goalId: Long,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0,
    val completedAt: Long? = null,
)

@Entity(
    tableName = "custom_options",
    indices = [Index(value = ["category", "name"], unique = true)],
)
data class CustomOptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    @ColumnInfo(defaultValue = "#8B5CF6") val colorKey: String = "#8B5CF6",
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateMillis: Long,
    val durationMinutes: Int,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val linkedGoalId: Long? = null,
    @ColumnInfo(defaultValue = "") val note: String = "",
)

fun formatGoalAmount(value: Double): String {
    val safe = value.coerceAtLeast(0.0)
    val rounded = Math.round(safe).toDouble()
    return if (Math.abs(safe - rounded) < 0.005) {
        rounded.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", safe)
    }
}
