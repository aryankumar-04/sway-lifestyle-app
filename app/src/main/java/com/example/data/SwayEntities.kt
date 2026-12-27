package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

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
) {
    val progressFraction: Float
        get() = if (targetCount <= 0) 0f else (currentCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateMillis: Long,
    val durationMinutes: Int,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
