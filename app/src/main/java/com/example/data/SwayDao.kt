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

    @Query("UPDATE notes SET notebook = :newName, updatedAt = :now WHERE LOWER(notebook) = LOWER(:oldName)")
    suspend fun renameNotesNotebook(oldName: String, newName: String, now: Long)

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

    @Query("UPDATE tasks SET status = :newStatus, updatedAt = :now WHERE status = :oldStatus")
    suspend fun reassignTaskStatus(oldStatus: String, newStatus: String, now: Long)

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

    // Goal Logs
    @Query("SELECT * FROM goal_logs ORDER BY dateMillis DESC, createdAt DESC")
    fun observeGoalLogs(): Flow<List<GoalLogEntity>>

    @Query("SELECT * FROM goal_logs ORDER BY id ASC")
    suspend fun getAllGoalLogs(): List<GoalLogEntity>

    @Query("SELECT * FROM goal_logs WHERE linkedFocusSessionId = :sessionId")
    suspend fun getGoalLogsForFocusSession(sessionId: Long): List<GoalLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalLog(log: GoalLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalLogs(logs: List<GoalLogEntity>)

    @Delete
    suspend fun deleteGoalLog(log: GoalLogEntity)

    @Query("DELETE FROM goal_logs WHERE linkedFocusSessionId = :sessionId")
    suspend fun deleteGoalLogsForFocusSession(sessionId: Long)

    @Query("DELETE FROM goal_logs")
    suspend fun deleteAllGoalLogs()

    // Goal Milestones
    @Query("SELECT * FROM goal_milestones ORDER BY goalId ASC, sortOrder ASC, id ASC")
    fun observeGoalMilestones(): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones ORDER BY id ASC")
    suspend fun getAllGoalMilestones(): List<GoalMilestoneEntity>

    @Query("SELECT * FROM goal_milestones WHERE goalId = :goalId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMilestonesForGoal(goalId: Long): List<GoalMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalMilestone(milestone: GoalMilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalMilestones(milestones: List<GoalMilestoneEntity>)

    @Update
    suspend fun updateGoalMilestone(milestone: GoalMilestoneEntity)

    @Delete
    suspend fun deleteGoalMilestone(milestone: GoalMilestoneEntity)

    @Query("DELETE FROM goal_milestones WHERE goalId = :goalId")
    suspend fun deleteMilestonesForGoal(goalId: Long)

    @Query("DELETE FROM goal_milestones")
    suspend fun deleteAllGoalMilestones()

    // Custom Options (notebooks, note tags, note priorities, task statuses, task labels, fitness activities)
    @Query("SELECT * FROM custom_options ORDER BY category ASC, sortOrder ASC, id ASC")
    fun observeCustomOptions(): Flow<List<CustomOptionEntity>>

    @Query("SELECT * FROM custom_options ORDER BY id ASC")
    suspend fun getAllCustomOptions(): List<CustomOptionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomOption(option: CustomOptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomOptionsIgnore(options: List<CustomOptionEntity>)

    @Update
    suspend fun updateCustomOption(option: CustomOptionEntity)

    @Delete
    suspend fun deleteCustomOption(option: CustomOptionEntity)

    @Query("DELETE FROM custom_options")
    suspend fun deleteAllCustomOptions()

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY dateMillis DESC, createdAt DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY id ASC")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSessions(sessions: List<FocusSessionEntity>)

    @Delete
    suspend fun deleteFocusSession(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()

    @Query("SELECT (SELECT COUNT(*) FROM notes) + (SELECT COUNT(*) FROM tasks) + (SELECT COUNT(*) FROM events) + (SELECT COUNT(*) FROM goals)")
    suspend fun totalRecordCount(): Int

    @Transaction
    suspend fun renameCustomNotebook(option: CustomOptionEntity, newName: String, now: Long) {
        updateCustomOption(option.copy(name = newName))
        renameNotesNotebook(option.name, newName, now)
    }

    @Transaction
    suspend fun deleteCustomNotebookAndMoveNotes(option: CustomOptionEntity, fallback: String = "Personal", now: Long) {
        renameNotesNotebook(option.name, fallback, now)
        deleteCustomOption(option)
    }

    @Transaction
    suspend fun deleteCustomTaskStatusAndMoveTasks(option: CustomOptionEntity, now: Long) {
        val statusKey = SwaySaveRules.toCustomStatusKey(option.name)
        reassignTaskStatus(statusKey, TaskStatus.TODO.key, now)
        deleteCustomOption(option)
    }

    @Transaction
    suspend fun clearAllData() {
        deleteAllGoalLogs()
        deleteAllGoalMilestones()
        deleteAllGoals()
        deleteAllFocusSessions()
        deleteAllNotes()
        deleteAllTasks()
        deleteAllEvents()
        deleteAllCustomOptions()
    }

    @Transaction
    suspend fun replaceAllData(
        notes: List<NoteEntity>,
        tasks: List<TaskEntity>,
        events: List<EventEntity>,
        goals: List<GoalEntity>,
        goalLogs: List<GoalLogEntity>,
        goalMilestones: List<GoalMilestoneEntity>,
        customOptions: List<CustomOptionEntity>,
        focusSessions: List<FocusSessionEntity>,
    ) {
        clearAllData()
        if (notes.isNotEmpty()) insertNotes(notes)
        if (tasks.isNotEmpty()) insertTasks(tasks)
        if (events.isNotEmpty()) insertEvents(events)
        if (goals.isNotEmpty()) insertGoals(goals)
        if (goalLogs.isNotEmpty()) insertGoalLogs(goalLogs)
        if (goalMilestones.isNotEmpty()) insertGoalMilestones(goalMilestones)
        if (customOptions.isNotEmpty()) insertCustomOptionsIgnore(customOptions)
        if (focusSessions.isNotEmpty()) insertFocusSessions(focusSessions)
    }
}
