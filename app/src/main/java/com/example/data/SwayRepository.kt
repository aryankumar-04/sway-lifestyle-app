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

    /**
     * One-time safe cleanup for existing installs that previously received starter sample rows.
     * Matches strictly by `isSample == true` AND original seed values so user-created or
     * edited items are never deleted. Never seeds any sample data.
     */
    suspend fun cleanupLegacySampleDataOnce() = withContext(Dispatchers.IO) {
        val current = preferences.currentSettings()
        if (current.sampleCleanupDone) return@withContext

        dao.getAllNotes().forEach { n ->
            if (isUntouchedSampleNote(n)) {
                dao.deleteNote(n)
            }
        }
        dao.getAllTasks().forEach { t ->
            if (isUntouchedSampleTask(t)) {
                dao.deleteTask(t)
            }
        }
        dao.getAllEvents().forEach { e ->
            if (isUntouchedSampleEvent(e)) {
                dao.deleteEvent(e)
            }
        }
        val logsByGoal = dao.getAllGoalLogs().groupBy { it.goalId }
        val msByGoal = dao.getAllGoalMilestones().groupBy { it.goalId }
        dao.getAllGoals().forEach { g ->
            val logs = logsByGoal[g.id].orEmpty()
            val milestones = msByGoal[g.id].orEmpty()
            val onlyStarterLogs = logs.all { it.note == "Starter progress" || it.note == "Migrated progress" }
            if (isUntouchedSampleGoal(g) && onlyStarterLogs && milestones.isEmpty()) {
                dao.deleteGoal(g)
            }
        }
        val sampleFocusDurations = setOf(120, 75, 110, 140, 80, 130, 95)
        dao.getAllFocusSessions().forEach { f ->
            if (f.isSample && f.linkedGoalId == null && f.note.isEmpty() && f.durationMinutes in sampleFocusDurations) {
                dao.deleteFocusSession(f)
            }
        }

        preferences.markSampleCleanupDone()
    }

    suspend fun completeOnboarding(name: String) = withContext(Dispatchers.IO) {
        preferences.completeOnboarding(name)
        preferences.markSampleCleanupDone()
    }

    private data class NoteSig(
        val title: String,
        val body: String,
        val notebook: String,
        val tag: String,
        val colorKey: String,
        val isPinned: Boolean,
        val isShortcut: Boolean,
    )

    private data class TaskSig(
        val title: String,
        val dueTimeMinutes: Int,
        val status: String,
        val tag: String,
        val colorKey: String,
    )

    private data class EventSig(
        val title: String,
        val startMinutes: Int,
        val endMinutes: Int,
        val isBreak: Boolean,
        val isFocusBlock: Boolean,
        val colorKey: String,
        val notes: String,
    )

    private data class GoalSig(
        val title: String,
        val iconKey: String,
        val colorKey: String,
        val targetCount: Int,
    )

    private fun isUntouchedSampleNote(n: NoteEntity): Boolean =
        n.isSample && n.priority.isEmpty() && NoteSig(
            title = n.title,
            body = n.body,
            notebook = n.notebook,
            tag = n.tag,
            colorKey = n.colorKey,
            isPinned = n.isPinned,
            isShortcut = n.isShortcut,
        ) in LEGACY_SAMPLE_NOTES

    private fun isUntouchedSampleTask(t: TaskEntity): Boolean =
        t.isSample && t.description.isEmpty() && t.reminderOffsetMinutes == null &&
            t.dueTimeMinutes != null && TaskSig(
            title = t.title,
            dueTimeMinutes = t.dueTimeMinutes,
            status = t.status,
            tag = t.tag,
            colorKey = t.colorKey,
        ) in LEGACY_SAMPLE_TASKS

    private fun isUntouchedSampleEvent(e: EventEntity): Boolean =
        e.isSample && e.reminderOffsetMinutes == null && EventSig(
            title = e.title,
            startMinutes = e.startMinutes,
            endMinutes = e.endMinutes,
            isBreak = e.isBreak,
            isFocusBlock = e.isFocusBlock,
            colorKey = e.colorKey,
            notes = e.notes,
        ) in LEGACY_SAMPLE_EVENTS

    private fun isUntouchedSampleGoal(g: GoalEntity): Boolean =
        g.isSample && g.description.isEmpty() && g.type == GoalType.STUDY.key &&
            g.period == GoalPeriod.ONE_TIME.key && !g.isReminderEnabled &&
            GoalSig(
                title = g.title,
                iconKey = g.iconKey,
                colorKey = g.colorKey,
                targetCount = g.targetCount,
            ) in LEGACY_SAMPLE_GOALS

    companion object {
        private val LEGACY_SAMPLE_NOTES = setOf(
            NoteSig("Sketch One UIScreen", "Four app project unfinished — review typography scale, spacing rhythm, and dark surfaces.", "Work", "High Priority", "lavender", false, true),
            NoteSig("Review yesterday's designs", "There are many questions about contrast ratios, card elevation, and bottom pill timing.", "Work", "Productive", "blue", false, false),
            NoteSig("Read 10 mins a design article", "Learn one new layout idea and capture actionable takeaways for the portfolio case study.", "College", "Study", "yellow", false, false),
            NoteSig("Update color palette", "Test the new lavender, rose pink, and sunlit yellow gradient across light and dark themes.", "Ideas", "Design", "pink", false, true),
            NoteSig("Project Ideas", "Interactive habit rings, offline journaling streaks, and calm weekly planning checklists.", "Ideas", "Ideas", "lavender", true, true),
            NoteSig("Exam Notes", "Material 3 spacing tokens, dynamic window insets, and 48dp touch target minimums.", "College", "Study", "blue", true, false),
            NoteSig("Meeting summary", "Aligned on launch milestones, offline-first Room persistence, and release optimization.", "Personal", "Work", "lavender", false, false),
            NoteSig("Reading list", "Refactoring UI, The Design of Everyday Things, Grid Systems in Graphic Design.", "Personal", "Study", "yellow", false, false),
        )

        private val LEGACY_SAMPLE_TASKS = setOf(
            TaskSig("Design System Audit", 10 * 60 + 30, TaskStatus.TODO.key, "High Priority", "lavender"),
            TaskSig("Client Feedback Review", 14 * 60, TaskStatus.IN_PROGRESS.key, "Work", "blue"),
            TaskSig("Prepare Study Notes", 18 * 60, TaskStatus.TODO.key, "Medium", "yellow"),
            TaskSig("Wireframe Login Page", 11 * 60, TaskStatus.TODO.key, "Design", "lavender"),
            TaskSig("Submit Assignment", 17 * 60, TaskStatus.TODO.key, "High Priority", "pink"),
            TaskSig("Team Sync Call", 9 * 60 + 30, TaskStatus.TODO.key, "Meeting", "blue"),
            TaskSig("Update Navigation Icons", 7 * 60 + 15, TaskStatus.DONE.key, "Design", "lavender"),
            TaskSig("Reply to Emails", 9 * 60, TaskStatus.DONE.key, "Work", "blue"),
            TaskSig("Morning Exercise", 7 * 60, TaskStatus.DONE.key, "Health", "pink"),
            TaskSig("Review Color Palette", 15 * 60, TaskStatus.DONE.key, "Design", "yellow"),
            TaskSig("Backup Project Files", 19 * 60, TaskStatus.DONE.key, "Work", "lavender"),
        )

        private val LEGACY_SAMPLE_EVENTS = setOf(
            EventSig("60min Push-up & Stretching", 8 * 60 + 30, 9 * 60 + 30, false, false, "pink", "Mobility flow and light morning conditioning."),
            EventSig("Schedule Client Meeting", 11 * 60 + 30, 13 * 60, false, true, "blue", "Walk through updated design tokens and milestones."),
            EventSig("Break 1hr", 13 * 60, 14 * 60, true, false, "lavender", "Lunch and screen-free reset."),
            EventSig("Share Concepts with Dev", 14 * 60 + 30, 16 * 60 + 30, false, true, "lavender", "Hand off Compose specs and animation timings."),
            EventSig("Study Session", 17 * 60, 18 * 60 + 30, false, true, "yellow", "Read architecture notes and practice sketches."),
            EventSig("Evening Walk", 19 * 60, 19 * 60 + 45, false, false, "blue", "Unwind outdoors without phone."),
            EventSig("Plan Tomorrow", 21 * 60, 21 * 60 + 15, false, false, "pink", "Pick top 3 priorities for tomorrow."),
            EventSig("Design Review", 10 * 60, 11 * 60, false, false, "lavender", "Quarterly UI review."),
            EventSig("Project Deadline", 17 * 60, 18 * 60, false, false, "pink", "Submit final deliverables."),
        )

        private val LEGACY_SAMPLE_GOALS = setOf(
            GoalSig("Finish UI Course", "school", "lavender", 10),
            GoalSig("Read 10 Design Articles", "menu_book", "blue", 10),
            GoalSig("Build Portfolio App", "smartphone", "yellow", 4),
        )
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

    suspend fun markNotificationsPermissionAsked() = withContext(Dispatchers.IO) {
        preferences.markNotificationsPermissionAsked()
    }

    suspend fun markPermissionFlowDone() = withContext(Dispatchers.IO) {
        preferences.markPermissionFlowDone()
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

    suspend fun restoreNotes(notes: List<NoteEntity>) = withContext(Dispatchers.IO) {
        if (notes.isNotEmpty()) dao.insertNotes(notes)
    }

    suspend fun setNotePinned(note: NoteEntity, isPinned: Boolean) = withContext(Dispatchers.IO) {
        // Keep updatedAt intact so unpinning returns the note to its previous sort position.
        dao.updateNote(note.copy(isPinned = isPinned))
    }

    suspend fun deleteNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        dao.deleteNote(note)
    }

    suspend fun deleteNotes(notes: List<NoteEntity>) = withContext(Dispatchers.IO) {
        notes.forEach { dao.deleteNote(it) }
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

    suspend fun restoreTasks(tasks: List<TaskEntity>) = withContext(Dispatchers.IO) {
        if (tasks.isNotEmpty()) dao.insertTasks(tasks)
    }

    suspend fun setTaskPinned(task: TaskEntity, isPinned: Boolean) = withContext(Dispatchers.IO) {
        // Keep updatedAt intact so unpinning returns the task to its previous sort position.
        dao.updateTask(task.copy(isPinned = isPinned))
    }

    suspend fun deleteTask(task: TaskEntity) = withContext(Dispatchers.IO) {
        dao.deleteTask(task)
    }

    suspend fun deleteTasks(tasks: List<TaskEntity>) = withContext(Dispatchers.IO) {
        tasks.forEach { dao.deleteTask(it) }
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

    suspend fun restoreEvents(events: List<EventEntity>) = withContext(Dispatchers.IO) {
        if (events.isNotEmpty()) dao.insertEvents(events)
    }

    suspend fun deleteEvent(event: EventEntity) = withContext(Dispatchers.IO) {
        dao.deleteEvent(event)
    }

    suspend fun deleteEvents(events: List<EventEntity>) = withContext(Dispatchers.IO) {
        events.forEach { dao.deleteEvent(it) }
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

    suspend fun restoreGoals(
        goals: List<GoalEntity>,
        logs: List<GoalLogEntity> = emptyList(),
        milestones: List<GoalMilestoneEntity> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        if (goals.isNotEmpty()) dao.insertGoals(goals)
        if (logs.isNotEmpty()) dao.insertGoalLogs(logs)
        if (milestones.isNotEmpty()) dao.insertGoalMilestones(milestones)
    }

    suspend fun setGoalPinned(goal: GoalEntity, isPinned: Boolean) = withContext(Dispatchers.IO) {
        // Keep updatedAt intact so unpinning returns the goal to its previous sort position.
        dao.updateGoal(goal.copy(isPinned = isPinned))
    }

    suspend fun deleteGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        dao.deleteGoal(goal)
    }

    suspend fun deleteGoals(goals: List<GoalEntity>) = withContext(Dispatchers.IO) {
        goals.forEach { dao.deleteGoal(it) }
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
            val isMinutes = goal?.unit?.equals("minutes", ignoreCase = true) == true
            val isHours = goal?.unit?.equals("hours", ignoreCase = true) == true
            if (goal != null && (isMinutes || isHours)) {
                val creditAmount = if (isHours) safe / 60.0 else safe.toDouble()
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
