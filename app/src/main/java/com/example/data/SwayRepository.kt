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
    val goalLogsFlow: Flow<List<GoalLogEntity>> = dao.observeGoalLogs()
    val goalMilestonesFlow: Flow<List<GoalMilestoneEntity>> = dao.observeGoalMilestones()
    val customOptionsFlow: Flow<List<CustomOptionEntity>> = dao.observeCustomOptions()
    val focusSessionsFlow: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow
    val focusTimerFlow: Flow<PersistedFocusTimerState> = preferences.focusTimerFlow

    suspend fun ensureSampleDataSeeded() = withContext(Dispatchers.IO) {
        val current = preferences.currentSettings()
        if (!current.disableSampleReseed && !current.hasSeededSampleData && dao.totalRecordCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertNotes(SampleData.notes(now))
            dao.insertTasks(SampleData.tasks(now))
            dao.insertEvents(SampleData.events(now))
            val sampleGoals = SampleData.goals()
            sampleGoals.forEach { g ->
                val gid = dao.insertGoal(g.copy(startDateMillis = DateUtils.startOfDayMillis(now)))
                if (g.currentCount > 0) {
                    dao.insertGoalLog(
                        GoalLogEntity(
                            goalId = gid,
                            dateMillis = DateUtils.startOfDayMillis(now),
                            amount = g.currentCount.toDouble(),
                            note = "Starter progress",
                            createdAt = now,
                        ),
                    )
                }
            }
            dao.insertFocusSessions(SampleData.focusSessions(now))
            preferences.markSampleSeeded(true)
        }
    }

    suspend fun completeOnboarding(name: String) = withContext(Dispatchers.IO) {
        ensureSampleDataSeeded()
        preferences.completeOnboarding(name)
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

    suspend fun updateHapticsEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        preferences.updateHapticsEnabled(enabled)
    }

    suspend fun updateSortNotes(order: SortOrder) = withContext(Dispatchers.IO) {
        preferences.updateSortNotes(order)
    }

    suspend fun updateSortTasks(order: SortOrder) = withContext(Dispatchers.IO) {
        preferences.updateSortTasks(order)
    }

    suspend fun updateSortGoals(order: SortOrder) = withContext(Dispatchers.IO) {
        preferences.updateSortGoals(order)
    }

    suspend fun updateSortCalendar(order: SortOrder) = withContext(Dispatchers.IO) {
        preferences.updateSortCalendar(order)
    }

    suspend fun markExactAlarmExplained() = withContext(Dispatchers.IO) {
        preferences.markExactAlarmExplained()
    }

    suspend fun saveUnlockedAchievements(achievements: PersistedAchievements) = withContext(Dispatchers.IO) {
        preferences.saveUnlockedAchievements(achievements)
    }

    suspend fun saveQuoteDeck(state: QuoteDeckState) = withContext(Dispatchers.IO) {
        preferences.saveQuoteDeck(state)
    }

    suspend fun saveFocusTimer(state: PersistedFocusTimerState) = withContext(Dispatchers.IO) {
        preferences.saveFocusTimer(state)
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
            goalLogs = dao.getAllGoalLogs(),
            goalMilestones = dao.getAllGoalMilestones(),
            customOptions = dao.getAllCustomOptions(),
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
                goalLogs = payload.goalLogs,
                goalMilestones = payload.goalMilestones,
                customOptions = payload.customOptions,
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

    suspend fun getAllTasksNow(): List<TaskEntity> = withContext(Dispatchers.IO) { dao.getAllTasks() }
    suspend fun getAllEventsNow(): List<EventEntity> = withContext(Dispatchers.IO) { dao.getAllEvents() }
    suspend fun getAllGoalsNow(): List<GoalEntity> = withContext(Dispatchers.IO) { dao.getAllGoals() }
    suspend fun currentSettingsNow(): UserSettings = withContext(Dispatchers.IO) { preferences.currentSettings() }
    suspend fun currentFocusTimerNow(): PersistedFocusTimerState = withContext(Dispatchers.IO) { preferences.currentFocusTimer() }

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

    // Custom options CRUD
    suspend fun addCustomOption(category: CustomOptionCategory, name: String, colorKey: String = "#8B5CF6"): Long =
        withContext(Dispatchers.IO) {
            dao.insertCustomOption(
                CustomOptionEntity(
                    category = category.key,
                    name = name.trim().take(CUSTOM_OPTION_MAX_LENGTH),
                    colorKey = colorKey,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }

    suspend fun renameCustomNotebook(option: CustomOptionEntity, newName: String) = withContext(Dispatchers.IO) {
        dao.renameCustomNotebook(option, newName.trim().take(CUSTOM_OPTION_MAX_LENGTH), System.currentTimeMillis())
    }

    suspend fun deleteCustomNotebook(option: CustomOptionEntity) = withContext(Dispatchers.IO) {
        dao.deleteCustomNotebookAndMoveNotes(option, "Personal", System.currentTimeMillis())
    }

    suspend fun renameCustomOption(option: CustomOptionEntity, newName: String, newColorKey: String = option.colorKey) =
        withContext(Dispatchers.IO) {
            dao.updateCustomOption(option.copy(name = newName.trim().take(CUSTOM_OPTION_MAX_LENGTH), colorKey = newColorKey))
        }

    suspend fun deleteCustomTaskStatus(option: CustomOptionEntity) = withContext(Dispatchers.IO) {
        dao.deleteCustomTaskStatusAndMoveTasks(option, System.currentTimeMillis())
    }

    suspend fun deleteCustomOption(option: CustomOptionEntity) = withContext(Dispatchers.IO) {
        dao.deleteCustomOption(option)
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

    suspend fun toggleTaskDone(task: TaskEntity): TaskEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val nextDone = !task.isDone
        val updated = task.copy(
            status = if (nextDone) TaskStatus.DONE.key else TaskStatus.TODO.key,
            completedAt = if (nextDone) now else null,
            updatedAt = now,
        )
        dao.updateTask(updated)
        updated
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
    suspend fun saveGoal(
        goal: GoalEntity,
        milestones: List<GoalMilestoneEntity>? = null,
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prepared = goal.copy(
            startDateMillis = if (goal.startDateMillis > 0L) goal.startDateMillis else DateUtils.startOfDayMillis(now),
            targetCount = goal.effectiveTarget.toInt().coerceAtLeast(1),
            updatedAt = now,
            isSample = false,
        )
        val id = if (goal.id == 0L) {
            dao.insertGoal(prepared.copy(createdAt = now))
        } else {
            dao.updateGoal(prepared)
            goal.id
        }
        if (milestones != null && prepared.goalType == GoalType.PROJECT) {
            dao.deleteMilestonesForGoal(id)
            val cleaned = milestones
                .filter { it.title.isNotBlank() }
                .mapIndexed { idx, m -> m.copy(id = 0L, goalId = id, sortOrder = idx) }
            if (cleaned.isNotEmpty()) {
                dao.insertGoalMilestones(cleaned)
            }
        }
        id
    }

    suspend fun restoreGoal(
        goal: GoalEntity,
        logs: List<GoalLogEntity> = emptyList(),
        milestones: List<GoalMilestoneEntity> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        dao.insertGoal(goal)
        if (logs.isNotEmpty()) dao.insertGoalLogs(logs)
        if (milestones.isNotEmpty()) dao.insertGoalMilestones(milestones)
    }

    suspend fun deleteGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        dao.deleteGoal(goal)
    }

    // Goal Logs CRUD
    suspend fun addGoalLog(
        goalId: Long,
        amount: Double,
        dateMillis: Long = DateUtils.startOfDayMillis(),
        note: String = "",
        linkedFocusSessionId: Long? = null,
    ): Long = withContext(Dispatchers.IO) {
        val safeAmount = amount.coerceAtLeast(0.01)
        dao.insertGoalLog(
            GoalLogEntity(
                goalId = goalId,
                dateMillis = DateUtils.startOfDayMillis(dateMillis),
                amount = safeAmount,
                linkedFocusSessionId = linkedFocusSessionId,
                note = note.trim().take(200),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteGoalLog(log: GoalLogEntity) = withContext(Dispatchers.IO) {
        dao.deleteGoalLog(log)
    }

    suspend fun restoreGoalLog(log: GoalLogEntity) = withContext(Dispatchers.IO) {
        dao.insertGoalLog(log)
    }

    // Goal Milestones CRUD
    suspend fun saveMilestone(milestone: GoalMilestoneEntity): Long = withContext(Dispatchers.IO) {
        if (milestone.id == 0L) {
            dao.insertGoalMilestone(milestone)
        } else {
            dao.updateGoalMilestone(milestone)
            milestone.id
        }
    }

    suspend fun toggleMilestone(milestone: GoalMilestoneEntity): GoalMilestoneEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val nextDone = !milestone.isDone
        val updated = milestone.copy(
            isDone = nextDone,
            completedAt = if (nextDone) now else null,
        )
        dao.updateGoalMilestone(updated)
        updated
    }

    suspend fun deleteMilestone(milestone: GoalMilestoneEntity) = withContext(Dispatchers.IO) {
        dao.deleteGoalMilestone(milestone)
    }

    suspend fun swapMilestones(a: GoalMilestoneEntity, b: GoalMilestoneEntity) = withContext(Dispatchers.IO) {
        dao.updateGoalMilestone(a.copy(sortOrder = b.sortOrder))
        dao.updateGoalMilestone(b.copy(sortOrder = a.sortOrder))
    }

    // Focus sessions (with optional Study goal link)
    suspend fun logFocusMinutes(
        minutes: Int,
        dateMillis: Long = DateUtils.startOfDayMillis(),
        linkedGoalId: Long? = null,
        note: String = "",
    ): Long = withContext(Dispatchers.IO) {
        val safe = minutes.coerceIn(1, 600)
        val dayStart = DateUtils.startOfDayMillis(dateMillis)
        val sessionId = dao.insertFocusSession(
            FocusSessionEntity(
                dateMillis = dayStart,
                durationMinutes = safe,
                linkedGoalId = linkedGoalId,
                note = note.trim().take(200),
                isSample = false,
            ),
        )
        if (linkedGoalId != null && linkedGoalId > 0L) {
            val goal = dao.getAllGoals().firstOrNull { it.id == linkedGoalId }
            if (goal != null) {
                val creditAmount = if (goal.unit.equals("hours", ignoreCase = true)) {
                    safe / 60.0
                } else {
                    safe.toDouble()
                }
                dao.insertGoalLog(
                    GoalLogEntity(
                        goalId = linkedGoalId,
                        dateMillis = dayStart,
                        amount = creditAmount,
                        linkedFocusSessionId = sessionId,
                        note = if (note.isNotBlank()) note.trim().take(120) else "Focus session (${DateUtils.formatDuration(safe)})",
                        createdAt = System.currentTimeMillis(),
                    ),
                )
            }
        }
        sessionId
    }

    suspend fun deleteFocusSession(session: FocusSessionEntity): List<GoalLogEntity> = withContext(Dispatchers.IO) {
        val linkedLogs = dao.getGoalLogsForFocusSession(session.id)
        dao.deleteGoalLogsForFocusSession(session.id)
        dao.deleteFocusSession(session)
        linkedLogs
    }

    suspend fun restoreFocusSession(session: FocusSessionEntity, linkedLogs: List<GoalLogEntity>) =
        withContext(Dispatchers.IO) {
            dao.insertFocusSession(session)
            if (linkedLogs.isNotEmpty()) dao.insertGoalLogs(linkedLogs)
        }
}
