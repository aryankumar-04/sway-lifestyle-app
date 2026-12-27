package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SwayRepository(
    private val dao: SwayDao,
    private val preferences: SwayPreferences,
) {
    val notesFlow: Flow<List<NoteEntity>> = dao.observeNotes()
    val tasksFlow: Flow<List<TaskEntity>> = dao.observeTasks()
    val eventsFlow: Flow<List<EventEntity>> = dao.observeEvents()
    val goalsFlow: Flow<List<GoalEntity>> = dao.observeGoals()
    val focusSessionsFlow: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun ensureSampleDataSeeded() = withContext(Dispatchers.IO) {
        if (dao.totalRecordCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertNotes(SampleData.notes(now))
            dao.insertTasks(SampleData.tasks(now))
            dao.insertEvents(SampleData.events(now))
            dao.insertGoals(SampleData.goals())
            dao.insertFocusSessions(SampleData.focusSessions(now))
            preferences.markSampleSeeded(true)
        }
    }

    suspend fun clearSampleData() = withContext(Dispatchers.IO) {
        dao.deleteSampleNotes()
        dao.deleteSampleTasks()
        dao.deleteSampleEvents()
        dao.deleteSampleGoals()
        dao.deleteSampleFocusSessions()
        preferences.markSampleSeeded(false)
    }

    suspend fun completeOnboarding(name: String) = withContext(Dispatchers.IO) {
        preferences.completeOnboarding(name)
        ensureSampleDataSeeded()
    }

    suspend fun updateUserName(name: String) = withContext(Dispatchers.IO) {
        preferences.updateUserName(name)
    }

    suspend fun updateThemeMode(mode: ThemeMode) = withContext(Dispatchers.IO) {
        preferences.updateThemeMode(mode)
    }

    // Note CRUD
    suspend fun saveNote(note: NoteEntity): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (note.id == 0L) {
            dao.insertNote(note.copy(createdAt = now, updatedAt = now, isSample = false))
        } else {
            dao.updateNote(note.copy(updatedAt = now, isSample = false))
            note.id
        }
    }

    suspend fun restoreNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.insertNote(note)
    }

    suspend fun deleteNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.deleteNote(note)
    }

    // Task CRUD
    suspend fun saveTask(task: TaskEntity): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val finalCompletedAt = if (task.isDone) task.completedAt ?: now else null
        val prepared = task.copy(
            completedAt = finalCompletedAt,
            updatedAt = now,
            isSample = false,
        )
        if (task.id == 0L) {
            dao.insertTask(prepared.copy(createdAt = now))
        } else {
            dao.updateTask(prepared)
            task.id
        }
    }

    suspend fun toggleTaskDone(task: TaskEntity) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val nextDone = !task.isDone
        dao.updateTask(
            task.copy(
                status = if (nextDone) TaskStatus.DONE.key else TaskStatus.TODO.key,
                completedAt = if (nextDone) now else null,
                updatedAt = now,
            ),
        )
    }

    suspend fun restoreTask(task: TaskEntity) = withContext(Dispatchers.IO) {
        dao.insertTask(task)
    }

    suspend fun deleteTask(task: TaskEntity) = withContext(Dispatchers.IO) {
        dao.deleteTask(task)
    }

    // Event CRUD
    suspend fun saveEvent(event: EventEntity): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prepared = event.copy(updatedAt = now, isSample = false)
        if (event.id == 0L) {
            dao.insertEvent(prepared.copy(createdAt = now))
        } else {
            dao.updateEvent(prepared)
            event.id
        }
    }

    suspend fun restoreEvent(event: EventEntity) = withContext(Dispatchers.IO) {
        dao.insertEvent(event)
    }

    suspend fun deleteEvent(event: EventEntity) = withContext(Dispatchers.IO) {
        dao.deleteEvent(event)
    }

    // Goal CRUD
    suspend fun saveGoal(goal: GoalEntity): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prepared = goal.copy(updatedAt = now, isSample = false)
        if (goal.id == 0L) {
            dao.insertGoal(prepared.copy(createdAt = now))
        } else {
            dao.updateGoal(prepared)
            goal.id
        }
    }

    suspend fun restoreGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        dao.insertGoal(goal)
    }

    suspend fun deleteGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        dao.deleteGoal(goal)
    }

    // Focus sessions
    suspend fun logFocusMinutes(minutes: Int, dateMillis: Long = DateUtils.startOfDayMillis()) =
        withContext(Dispatchers.IO) {
            val safe = minutes.coerceIn(1, 600)
            dao.insertFocusSession(
                FocusSessionEntity(
                    dateMillis = DateUtils.startOfDayMillis(dateMillis),
                    durationMinutes = safe,
                    isSample = false,
                ),
            )
        }
}
