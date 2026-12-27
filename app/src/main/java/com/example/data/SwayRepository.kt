package com.example.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SwayRepository(
    private val dao: SwayDao,
    private val preferences: SwayPreferences,
    private val avatarStore: AvatarImageStore,
) {
    val notesFlow: Flow<List<NoteEntity>> = dao.observeNotes()
    val tasksFlow: Flow<List<TaskEntity>> = dao.observeTasks()
    val eventsFlow: Flow<List<EventEntity>> = dao.observeEvents()
    val goalsFlow: Flow<List<GoalEntity>> = dao.observeGoals()
    val focusSessionsFlow: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun ensureSampleDataSeeded() = withContext(Dispatchers.IO) {
        val current = preferences.currentSettings()
        if (!current.disableSampleReseed && !current.hasSeededSampleData && dao.totalRecordCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertNotes(SampleData.notes(now))
            dao.insertTasks(SampleData.tasks(now))
            dao.insertEvents(SampleData.events(now))
            dao.insertGoals(SampleData.goals())
            dao.insertFocusSessions(SampleData.focusSessions(now))
            preferences.markSampleSeeded(true)
        }
    }

    suspend fun completeOnboarding(name: String) = withContext(Dispatchers.IO) {
        preferences.completeOnboarding(name)
        ensureSampleDataSeeded()
    }

    suspend fun saveProfile(name: String, description: String) = withContext(Dispatchers.IO) {
        preferences.saveProfile(name, description)
    }

    /** Commits name, description, and pending avatar edit (new temp preview or removal) atomically. */
    suspend fun saveProfileChanges(
        name: String,
        description: String,
        pendingTempAvatarPath: String?,
        removeAvatar: Boolean,
    ) = withContext(Dispatchers.IO) {
        val previousPath = preferences.currentSettings().avatarPath
        var committedNewPath: String? = null
        try {
            when {
                !pendingTempAvatarPath.isNullOrBlank() -> {
                    val newPath = avatarStore.commitTempPreview(pendingTempAvatarPath)
                    committedNewPath = newPath
                    preferences.saveProfile(name, description)
                    preferences.updateAvatarPath(newPath)
                    if (previousPath != null && previousPath != newPath) {
                        avatarStore.deleteFile(previousPath)
                    }
                }
                removeAvatar -> {
                    preferences.saveProfile(name, description)
                    preferences.updateAvatarPath(null)
                    avatarStore.deleteFile(previousPath)
                }
                else -> {
                    preferences.saveProfile(name, description)
                }
            }
        } catch (t: Throwable) {
            if (committedNewPath != null) {
                avatarStore.deleteFile(committedNewPath)
            }
            throw t
        }
    }

    suspend fun deleteTempAvatarPreview(tempPath: String?) = withContext(Dispatchers.IO) {
        avatarStore.deleteTempPreview(tempPath)
    }

    suspend fun importAvatarFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val previousPath = preferences.currentSettings().avatarPath
        val newPath = avatarStore.importFromUri(uri)
        try {
            preferences.updateAvatarPath(newPath)
        } catch (t: Throwable) {
            avatarStore.deleteFile(newPath)
            throw t
        }
        if (previousPath != newPath) {
            avatarStore.deleteFile(previousPath)
        }
        newPath
    }

    suspend fun removeAvatar() = withContext(Dispatchers.IO) {
        val previousPath = preferences.currentSettings().avatarPath
        preferences.updateAvatarPath(null)
        avatarStore.deleteFile(previousPath)
    }

    suspend fun updateThemeMode(mode: ThemeMode) = withContext(Dispatchers.IO) {
        preferences.updateThemeMode(mode)
    }

    suspend fun updateWeekStartDay(day: WeekStartDay) = withContext(Dispatchers.IO) {
        preferences.updateWeekStartDay(day)
    }

    suspend fun updateTimeFormatMode(mode: TimeFormatMode) = withContext(Dispatchers.IO) {
        preferences.updateTimeFormatMode(mode)
    }

    suspend fun updateStartScreen(screen: StartScreen) = withContext(Dispatchers.IO) {
        preferences.updateStartScreen(screen)
    }

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val settings = preferences.currentSettings()
        val avatarBytes = avatarStore.readBytes(settings.avatarPath)
        val payload = SwayBackupPayload(
            exportedAt = System.currentTimeMillis(),
            settings = settings,
            avatarBytes = avatarBytes,
            notes = dao.getAllNotes(),
            tasks = dao.getAllTasks(),
            events = dao.getAllEvents(),
            goals = dao.getAllGoals(),
            focusSessions = dao.getAllFocusSessions(),
        )
        SwayBackupManager.encodeToJson(payload)
    }

    suspend fun validateBackupJson(jsonText: String): Result<SwayBackupPayload> =
        withContext(Dispatchers.IO) {
            SwayBackupManager.parseAndValidate(jsonText)
        }

    suspend fun restoreFromBackup(payload: SwayBackupPayload) = withContext(Dispatchers.IO) {
        val previousPath = preferences.currentSettings().avatarPath
        val newAvatarPath = payload.avatarBytes?.let { bytes ->
            avatarStore.importFromBytes(bytes)
        }
        try {
            dao.replaceAllData(
                notes = payload.notes,
                tasks = payload.tasks,
                events = payload.events,
                goals = payload.goals,
                focusSessions = payload.focusSessions,
            )
            preferences.restoreFromBackup(payload.settings, newAvatarPath)
        } catch (t: Throwable) {
            if (newAvatarPath != null) {
                avatarStore.deleteFile(newAvatarPath)
            }
            throw t
        }
        if (previousPath != null && previousPath != newAvatarPath) {
            avatarStore.deleteFile(previousPath)
        }
    }

    suspend fun deleteAllData() = withContext(Dispatchers.IO) {
        dao.clearAllData()
        avatarStore.deleteAll()
        preferences.wipeAllAndSuppressSampleData()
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
