package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SwayDao {

    // Notes
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY id ASC")
    suspend fun getAllNotes(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>)

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN status = 'done' THEN 1 ELSE 0 END, COALESCE(dueDateMillis, 9999999999999) ASC, COALESCE(dueTimeMinutes, 9999) ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    // Events
    @Query("SELECT * FROM events ORDER BY dateMillis ASC, startMinutes ASC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY id ASC")
    suspend fun getAllEvents(): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<EventEntity>)

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    @Query("DELETE FROM events")
    suspend fun deleteAllEvents()

    // Goals
    @Query("SELECT * FROM goals ORDER BY updatedAt DESC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY id ASC")
    suspend fun getAllGoals(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<GoalEntity>)

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY dateMillis DESC, createdAt DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY id ASC")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSessions(sessions: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()

    @Query("SELECT (SELECT COUNT(*) FROM notes) + (SELECT COUNT(*) FROM tasks) + (SELECT COUNT(*) FROM events) + (SELECT COUNT(*) FROM goals)")
    suspend fun totalRecordCount(): Int

    @Transaction
    suspend fun clearAllData() {
        deleteAllNotes()
        deleteAllTasks()
        deleteAllEvents()
        deleteAllGoals()
        deleteAllFocusSessions()
    }

    @Transaction
    suspend fun replaceAllData(
        notes: List<NoteEntity>,
        tasks: List<TaskEntity>,
        events: List<EventEntity>,
        goals: List<GoalEntity>,
        focusSessions: List<FocusSessionEntity>,
    ) {
        clearAllData()
        if (notes.isNotEmpty()) insertNotes(notes)
        if (tasks.isNotEmpty()) insertTasks(tasks)
        if (events.isNotEmpty()) insertEvents(events)
        if (goals.isNotEmpty()) insertGoals(goals)
        if (focusSessions.isNotEmpty()) insertFocusSessions(focusSessions)
    }
}
