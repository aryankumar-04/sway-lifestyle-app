package com.example.ui

import android.app.Application
import android.net.Uri
import android.text.format.DateFormat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityEntry
import com.example.data.AvatarImageStore
import com.example.data.CustomOptionCategory
import com.example.data.CustomOptionEntity
import com.example.data.DailyQuotes
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.FocusSessionEntity
import com.example.data.FocusTimerStatus
import com.example.data.GoalEntity
import com.example.data.GoalLogEntity
import com.example.data.GoalMilestoneEntity
import com.example.data.GoalPeriod
import com.example.data.GoalProgressSummary
import com.example.data.GoalType
import com.example.data.NoteEntity
import com.example.data.PROFILE_DESC_MAX_LENGTH
import com.example.data.PROFILE_NAME_MAX_LENGTH
import com.example.data.PersistedFocusTimerState
import com.example.data.SortOrder
import com.example.data.StartScreen
import com.example.data.SwayBackupManager
import com.example.data.SwayBackupPayload
import com.example.data.SwayDatabase
import com.example.data.SwayDefaults
import com.example.data.SwayPreferences
import com.example.data.SwayQuote
import com.example.data.SwayRepository
import com.example.data.SwaySaveRules
import com.example.data.SwayStats
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.ThemeMode
import com.example.data.TimeFormatMode
import com.example.data.UserSettings
import com.example.data.WeekStartDay
import com.example.notifications.SwayAlarmScheduler
import com.example.notifications.SwayReminderMath
import com.example.ui.theme.SwayMotion
import coil.Coil
import coil.request.ImageRequest
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private data class RawData(
    val notes: List<NoteEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val events: List<EventEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val goalLogs: List<GoalLogEntity> = emptyList(),
    val goalMilestones: List<GoalMilestoneEntity> = emptyList(),
    val customOptions: List<CustomOptionEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val isLoaded: Boolean = false,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SwayViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository: SwayRepository = SwayRepository(
        dao = SwayDatabase.getInstance(appContext).swayDao(),
        preferences = SwayPreferences(appContext),
        avatarStore = AvatarImageStore(appContext),
    )

    private val _todayStartMillis = MutableStateFlow(DateUtils.startOfDayMillis())
    private val selectedCalendarDay = MutableStateFlow(_todayStartMillis.value)
    private val selectedGoalActivityDate = MutableStateFlow(_todayStartMillis.value)
    private val selectedGoalPeriod = MutableStateFlow(GoalPeriod.WEEKLY)
    private val selectedTaskFilterKey = MutableStateFlow("all")
    private val tasksWeekOffset = MutableStateFlow(0)
    private val _searchQuery = MutableStateFlow("")
    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    private val _dailyQuote = MutableStateFlow(DailyQuotes.all.first())
    private var drewQuoteOnLaunch = false

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _isStartupReady = MutableStateFlow(false)
    val isStartupReady: StateFlow<Boolean> = _isStartupReady.asStateFlow()

    private val _isStartupTimedOut = MutableStateFlow(false)
    val isStartupTimedOut: StateFlow<Boolean> = _isStartupTimedOut.asStateFlow()

    private val _eventsChannel = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<SnackbarMessage> = _eventsChannel.asSharedFlow()

    private val _pendingBackup = MutableStateFlow<SwayBackupPayload?>(null)
    val pendingBackup: StateFlow<SwayBackupPayload?> = _pendingBackup.asStateFlow()

    private val _isSettingsBusy = MutableStateFlow(false)
    val isSettingsBusy: StateFlow<Boolean> = _isSettingsBusy.asStateFlow()

    private val _showExactAlarmDialog = MutableStateFlow(false)
    val showExactAlarmDialog: StateFlow<Boolean> = _showExactAlarmDialog.asStateFlow()

    private val systemIs24Hour: Boolean
        get() = DateFormat.is24HourFormat(appContext)

    private val rawDataPartA = combine(
        repository.notesFlow,
        repository.tasksFlow,
        repository.eventsFlow,
        repository.goalsFlow,
    ) { notes, tasks, events, goals ->
        Quad(notes, tasks, events, goals)
    }

    private val rawDataPartB = combine(
        repository.goalLogsFlow,
        repository.goalMilestonesFlow,
        repository.customOptionsFlow,
        repository.focusSessionsFlow,
    ) { logs, milestones, options, focus ->
        Quad(logs, milestones, options, focus)
    }

    private val rawDataFlow: StateFlow<RawData> = combine(rawDataPartA, rawDataPartB) { a, b ->
        RawData(
            notes = a.a,
            tasks = a.b,
            events = a.c,
            goals = a.d,
            goalLogs = b.a,
            goalMilestones = b.b,
            customOptions = b.c,
            focusSessions = b.d,
            isLoaded = true,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, RawData())

    private val settingsState: StateFlow<Pair<Boolean, UserSettings>> = repository.settingsFlow
        .map { true to it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false to UserSettings())

    private val focusTimerFlow: StateFlow<PersistedFocusTimerState> = repository.focusTimerFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PersistedFocusTimerState())

    val allActivity: StateFlow<List<ActivityEntry>> = rawDataFlow
        .map { data ->
            SwayStats.buildRecentActivity(
                notes = data.notes,
                tasks = data.tasks,
                events = data.events,
                nowMillis = System.currentTimeMillis(),
            ).toList()
        }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val upcomingReminders: StateFlow<List<UpcomingReminderItem>> = combine(
        rawDataFlow,
        settingsState,
    ) { data, (_, settings) ->
        val is24 = settings.timeFormatMode.resolveIs24Hour(systemIs24Hour)
        val now = System.currentTimeMillis()
        buildList {
            data.tasks.forEach { t ->
                val trigger = SwayReminderMath.computeTaskTriggerMillis(t, now) ?: return@forEach
                val whenStr = "${DateUtils.formatShortDate(trigger)}, ${DateUtils.formatMinutesOfDay(is24, timeMinutesOfEpoch(trigger))}"
                add(
                    UpcomingReminderItem(
                        id = "task_${t.id}",
                        type = SwayAlarmScheduler.TARGET_TASK,
                        entityId = t.id,
                        title = t.title,
                        typeLabel = "Task",
                        whenLabel = whenStr,
                        triggerMillis = trigger,
                        colorKey = t.colorKey,
                    ),
                )
            }
            data.events.forEach { e ->
                val trigger = SwayReminderMath.computeEventTriggerMillis(e, now) ?: return@forEach
                val whenStr = "${DateUtils.formatShortDate(trigger)}, ${DateUtils.formatMinutesOfDay(is24, timeMinutesOfEpoch(trigger))}"
                add(
                    UpcomingReminderItem(
                        id = "event_${e.id}",
                        type = SwayAlarmScheduler.TARGET_EVENT,
                        entityId = e.id,
                        title = e.title,
                        typeLabel = "Event",
                        whenLabel = whenStr,
                        triggerMillis = trigger,
                        colorKey = e.colorKey,
                    ),
                )
            }
            data.goals.forEach { g ->
                val trigger = SwayReminderMath.computeNextGoalTriggerMillis(g, now) ?: return@forEach
                val whenStr = "${DateUtils.formatShortDate(trigger)}, ${DateUtils.formatMinutesOfDay(is24, timeMinutesOfEpoch(trigger))}"
                add(
                    UpcomingReminderItem(
                        id = "goal_${g.id}",
                        type = SwayAlarmScheduler.TARGET_GOAL,
                        entityId = g.id,
                        title = g.title,
                        typeLabel = "Goal",
                        whenLabel = whenStr,
                        triggerMillis = trigger,
                        colorKey = g.colorKey,
                    ),
                )
            }
        }.sortedBy { it.triggerMillis }
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val chromeState: StateFlow<AppChromeState> = combine(
        settingsState,
        selectedCalendarDay,
        _todayStartMillis,
        rawDataFlow.map { it.customOptions }.distinctUntilChanged(),
    ) { (ready, settings), calDay, today, customOptions ->
        AppChromeState(
            isReady = ready,
            settings = settings,
            effectiveIs24Hour = settings.timeFormatMode.resolveIs24Hour(systemIs24Hour),
            todayStartMillis = today,
            selectedCalendarDayMillis = calDay,
            customOptions = customOptions,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AppChromeState(
                effectiveIs24Hour = systemIs24Hour,
                todayStartMillis = _todayStartMillis.value,
                selectedCalendarDayMillis = _todayStartMillis.value,
            ),
        )

    val createUiState: StateFlow<CreateUiState> = combine(
        settingsState,
        rawDataFlow,
        allActivity,
        _dailyQuote,
        _todayStartMillis,
    ) { (ready, settings), data, activity, quote, today ->
        val hasPhoto = !settings.avatarPath.isNullOrBlank() && File(settings.avatarPath).isFile
        val hasName = settings.userName.isNotBlank()
        val hasDesc = settings.userDescription.isNotBlank()
        val completedParts = (if (hasPhoto) 1 else 0) + (if (hasName) 1 else 0) + (if (hasDesc) 1 else 0)
        val progress = (completedParts.toFloat() / 3f).coerceIn(0f, 1f)
        val pct = when (completedParts) {
            0 -> 0
            1 -> 33
            2 -> 67
            else -> 100
        }
        CreateUiState(
            isLoaded = ready && data.isLoaded,
            userName = settings.userName.trim(),
            todayDateLabel = "Today ${DateUtils.formatFullDate(today)}",
            dailyQuote = quote,
            profileProgress = progress,
            profileProgressPercent = pct,
            topRecentActivity = activity.take(3).toList(),
            hasAnyActivity = activity.isNotEmpty(),
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, CreateUiState(todayDateLabel = "Today ${DateUtils.formatFullDate(_todayStartMillis.value)}"))

    val notesUiState: StateFlow<NotesUiState> = combine(
        rawDataFlow,
        settingsState,
    ) { data, (_, settings) ->
        val notes = data.notes
        val sort = settings.sortNotes
        val now = System.currentTimeMillis()
        val customPriorities = data.customOptions.filter { it.category == CustomOptionCategory.NOTE_PRIORITY.key }

        fun sortNotesList(list: List<NoteEntity>): List<DisplayNoteItem> = when (sort) {
            SortOrder.NEWEST -> list.sortedByDescending { it.updatedAt }
            SortOrder.OLDEST -> list.sortedBy { it.updatedAt }
            SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
        }.map { note ->
            DisplayNoteItem(
                note = note,
                dateBadgeText = DateUtils.formatMediumDate(note.updatedAt),
                priorityColorHex = note.priority.takeIf { it.isNotBlank() }
                    ?.let { SwayDefaults.colorForPriority(it, customPriorities) },
            )
        }

        val pinnedNotes = sortNotesList(notes.filter { it.isPinned })
        val dailyNotes = sortNotesList(notes.filter { !it.isPinned })
        val allDisplay = sortNotesList(notes)
        val shortcuts = sortNotesList(notes.filter { it.isShortcut || it.isPinned })
        val recentFull = sortNotesList(notes.sortedByDescending { it.updatedAt }.take(20))

        val customNotebooks = data.customOptions.filter { it.category == CustomOptionCategory.NOTEBOOK.key }
        val grouped = notes.groupingBy { it.notebook.ifBlank { "Personal" }.lowercase() }.eachCount()
        val orderedNotebooks = buildList {
            SwayDefaults.defaultNotebooks.forEach { name ->
                add(NotebookCountItem(name, grouped[name.lowercase()] ?: 0, customOption = null))
            }
            customNotebooks.forEach { opt ->
                if (SwayDefaults.defaultNotebooks.none { it.equals(opt.name, ignoreCase = true) }) {
                    add(NotebookCountItem(opt.name, grouped[opt.name.lowercase()] ?: 0, customOption = opt))
                }
            }
            notes.map { it.notebook.ifBlank { "Personal" } }
                .distinctBy { it.lowercase() }
                .forEach { nbName ->
                    if (none { it.name.equals(nbName, ignoreCase = true) }) {
                        add(NotebookCountItem(nbName, grouped[nbName.lowercase()] ?: 0, customOption = null))
                    }
                }
        }

        val tagCounts = notes
            .map { it.tag.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
            .map { TagCountItem(it.key, it.value) }

        val recent = notes.sortedByDescending { it.updatedAt }
            .take(3)
            .map { DisplayRecentNoteItem(it, DateUtils.formatRelativeTime(it.updatedAt, now)) }

        NotesUiState(
            dailyNotes = dailyNotes,
            allDisplayNotes = allDisplay,
            shortcutNotes = shortcuts,
            recentNotesFull = recentFull,
            pinnedNotes = pinnedNotes,
            notebookCounts = orderedNotebooks,
            tagCounts = tagCounts,
            recentEdited = recent,
            sortOrder = sort,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotesUiState())

    private val goalsContextFlow = combine(
        selectedGoalPeriod,
        selectedGoalActivityDate,
        settingsState,
        focusTimerFlow,
        _todayStartMillis,
    ) { period, actDate, settingsPair, timer, today ->
        GoalsContext(period, actDate, settingsPair, timer, today)
    }

    private data class GoalsContext(
        val period: GoalPeriod,
        val activityDateMillis: Long,
        val settingsPair: Pair<Boolean, UserSettings>,
        val timer: PersistedFocusTimerState,
        val today: Long,
    )

    val goalsUiState: StateFlow<GoalsUiState> = combine(
        rawDataFlow,
        goalsContextFlow,
    ) { data, ctx ->
        val period = ctx.period
        val activityDate = ctx.activityDateMillis
        val settings = ctx.settingsPair.second
        val timer = ctx.timer
        val today = ctx.today
        val weekStartDay = settings.weekStartDay
        val sort = settings.sortGoals

        // Goals-only streak: goal progress logged (or milestone completed) OR focus session saved.
        // Tasks do NOT affect Goals stats.
        val activeDays = SwayStats.goalActivityDayStarts(
            goalLogs = data.goalLogs,
            goalMilestones = data.goalMilestones,
            focusSessions = data.focusSessions,
        )
        val streakDays = SwayStats.computeGoalBasedStreakDays(activeDays, data.goals, today)
        val weekChecks = SwayStats.computeWeekStreakChecks(activeDays, today, weekStartDay).toList()

        val totalFocusAllTime = data.focusSessions.sumOf { it.durationMinutes }
        val achievements = SwayStats.computeGoalAchievements(
            goals = data.goals,
            goalLogs = data.goalLogs,
            goalMilestones = data.goalMilestones,
            totalFocusMinutes = totalFocusAllTime,
            weekStartDay = weekStartDay,
            persisted = settings.persistedAchievements,
        )
        // Persist newly unlocked badges so they stay unlocked forever.
        if (
            (achievements.earlyBirdUnlocked && !settings.persistedAchievements.earlyBirdUnlocked) ||
            (achievements.taskMasterUnlocked && !settings.persistedAchievements.taskMasterUnlocked) ||
            (achievements.deepFocusUnlocked && !settings.persistedAchievements.deepFocusUnlocked)
        ) {
            viewModelScope.launch { repository.saveUnlockedAchievements(achievements.toPersisted()) }
        }

        // Daily Activity comes ONLY from goals active on the chosen date and progress logged that day.
        val (actDone, actTotal, actBuckets) = SwayStats.computeGoalDailyActivityStats(
            goals = data.goals,
            goalLogs = data.goalLogs,
            goalMilestones = data.goalMilestones,
            selectedDateMillis = activityDate,
            weekStartDay = weekStartDay,
        )

        val logsByGoal = data.goalLogs.groupBy { it.goalId }
        val msByGoal = data.goalMilestones.groupBy { it.goalId }
        val allSummaries = data.goals.map { g ->
            SwayStats.computeGoalSummary(
                goal = g,
                logsForGoal = logsByGoal[g.id].orEmpty(),
                milestonesForGoal = msByGoal[g.id].orEmpty(),
                selectedFilterPeriod = period,
                todayStartMillis = today,
                weekStartDay = weekStartDay,
            )
        }.let { list ->
            when (sort) {
                SortOrder.NEWEST -> list.sortedByDescending { it.goal.updatedAt }
                SortOrder.OLDEST -> list.sortedBy { it.goal.createdAt }
                SortOrder.TITLE_ASC -> list.sortedBy { it.goal.title.lowercase() }
            }
        }
        val visibleInPeriod = allSummaries.filter { it.isVisibleInPeriod }
        val pinnedInPeriod = visibleInPeriod.filter { it.goal.isPinned }
        val unpinnedInPeriod = visibleInPeriod.filter { !it.goal.isPinned }
        val (goalsCompleted, goalsTotal, avgPercent) = SwayStats.computeGoalsTabSummary(visibleInPeriod)

        val (focusPeriodMin, focusBars) = SwayStats.computeFocusBars(
            sessions = data.focusSessions,
            period = period,
            todayStartMillis = today,
            weekStartDay = weekStartDay,
        )
        val todayWeekIdx = DateUtils.dayOfWeekIndex(today, weekStartDay)
        val focusBarsDisplay = focusBars.mapIndexed { idx, (label, frac) ->
            ChartBarItem(
                label = label,
                fraction = frac,
                isToday = period == GoalPeriod.WEEKLY && idx == todayWeekIdx,
            )
        }
        val goalTitlesById = data.goals.associate { it.id to it.title }
        val focusHistory = data.focusSessions.map { s ->
            FocusSessionDisplayItem(
                session = s,
                dateLabel = DateUtils.formatMediumDate(s.dateMillis),
                durationLabel = DateUtils.formatDuration(s.durationMinutes),
                linkedGoalTitle = s.linkedGoalId?.let { goalTitlesById[it] },
            )
        }

        GoalsUiState(
            selectedPeriod = period,
            periodGoalsCompleted = goalsCompleted,
            periodGoalsTotal = goalsTotal,
            periodAveragePercent = avgPercent,
            activityDateMillis = activityDate,
            activityCompletedTasks = actDone,
            activityTotalTasks = actTotal,
            activityDayBuckets = actBuckets,
            todayShortDate = DateUtils.formatShortDate(activityDate),
            focusTotalLabel = DateUtils.formatDuration(focusPeriodMin),
            focusBars = focusBarsDisplay,
            focusHistory = focusHistory,
            focusTimerState = timer,
            allGoalSummaries = allSummaries,
            periodGoalSummaries = visibleInPeriod,
            pinnedPeriodGoalSummaries = pinnedInPeriod,
            unpinnedPeriodGoalSummaries = unpinnedInPeriod,
            goalsPreview = unpinnedInPeriod.take(3),
            hasGoals = data.goals.isNotEmpty(),
            streakDays = streakDays,
            weekDayLetters = DateUtils.weekDayLetters(weekStartDay),
            weekStreakChecks = weekChecks,
            achievements = achievements,
            sortOrder = sort,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, GoalsUiState())

    val tasksUiState: StateFlow<TasksUiState> = combine(
        rawDataFlow,
        selectedTaskFilterKey,
        tasksWeekOffset,
        settingsState,
        _todayStartMillis,
    ) { data, filterKey, weekOffset, (_, settings), today ->
        val is24 = settings.timeFormatMode.resolveIs24Hour(systemIs24Hour)
        val sort = settings.sortTasks
        val customStatuses = data.customOptions.filter { it.category == CustomOptionCategory.TASK_STATUS.key }
        val customLabels = data.customOptions.filter { it.category == CustomOptionCategory.TASK_LABEL.key }

        val filterPills = buildList {
            add(TaskFilterPillItem("all", "All"))
            add(TaskFilterPillItem(TaskStatus.TODO.key, TaskStatus.TODO.label, SwayDefaults.STATUS_TODO_COLOR))
            add(TaskFilterPillItem(TaskStatus.IN_PROGRESS.key, TaskStatus.IN_PROGRESS.label, SwayDefaults.STATUS_IN_PROGRESS_COLOR))
            add(TaskFilterPillItem(TaskStatus.DONE.key, TaskStatus.DONE.label, SwayDefaults.STATUS_DONE_COLOR))
            customStatuses.forEach { opt ->
                add(TaskFilterPillItem(SwaySaveRules.toCustomStatusKey(opt.name), opt.name, opt.colorKey))
            }
        }

        val sortedTasks = when (sort) {
            SortOrder.NEWEST -> data.tasks.sortedByDescending { it.updatedAt }
            SortOrder.OLDEST -> data.tasks.sortedBy { it.createdAt }
            SortOrder.TITLE_ASC -> data.tasks.sortedBy { it.title.lowercase() }
        }
        val effectiveFilterKey = if (filterPills.any { it.key == filterKey }) filterKey else "all"
        val filtered = if (effectiveFilterKey == "all") {
            sortedTasks
        } else {
            sortedTasks.filter { it.status == effectiveFilterKey }
        }

        fun toDisplay(task: TaskEntity): DisplayTaskItem {
            val dueStart = task.dueDateMillis?.let { DateUtils.startOfDayMillis(it) }
            val meta = when {
                dueStart == null -> ""
                dueStart < today && !task.isDone -> DateUtils.formatShortDate(dueStart)
                dueStart == today && task.dueTimeMinutes != null -> DateUtils.formatMinutesOfDay(is24, task.dueTimeMinutes)
                dueStart == today -> "Today"
                else -> DateUtils.formatShortDate(dueStart)
            }
            val labelText = task.tag.ifBlank { "Medium" }
            return DisplayTaskItem(
                task = task,
                metaText = meta,
                statusLabel = SwayDefaults.labelForTaskStatus(task.status, customStatuses),
                statusColorHex = SwayDefaults.colorForTaskStatus(task.status, customStatuses),
                labelText = labelText,
                labelColorHex = SwayDefaults.colorForTaskLabel(labelText, customLabels),
            )
        }

        val pinnedPending = filtered.filter { !it.isDone && it.isPinned }.map(::toDisplay)
        val overdue = filtered.filter { !it.isDone && !it.isPinned && it.dueDateMillis != null && DateUtils.startOfDayMillis(it.dueDateMillis) < today }.map(::toDisplay)
        val todayPending = filtered.filter { !it.isDone && !it.isPinned && it.dueDateMillis != null && DateUtils.startOfDayMillis(it.dueDateMillis) == today }.map(::toDisplay)
        val upcomingPending = filtered.filter { !it.isDone && !it.isPinned && it.dueDateMillis != null && DateUtils.startOfDayMillis(it.dueDateMillis) > today }.map(::toDisplay)
        val anytimePending = filtered.filter { !it.isDone && !it.isPinned && it.dueDateMillis == null }.map(::toDisplay)
        val completed = filtered.filter { it.isDone }.map(::toDisplay)

        val totalDoneAll = data.tasks.count { it.isDone }
        val totalAll = data.tasks.size
        val weeklyProgress = SwayStats.computeTasksWeeklyProgress(
            tasks = data.tasks,
            weekOffset = weekOffset,
            todayStartMillis = today,
            weekStartDay = settings.weekStartDay,
        )

        TasksUiState(
            activeFilterKey = effectiveFilterKey,
            filterPills = filterPills,
            todayDateLabel = "Today ${DateUtils.formatFullDate(today)}",
            totalDoneAll = totalDoneAll,
            totalAll = totalAll,
            summaryProgress = SwayStats.computeProgressFraction(totalDoneAll, totalAll),
            pinnedPending = pinnedPending,
            overduePending = overdue,
            todayPending = todayPending,
            upcomingPending = upcomingPending,
            anytimePending = anytimePending,
            completedTasks = completed,
            weekBars = weeklyProgress.days.map { day ->
                val frac = if (day.total > 0) day.done.toFloat() / day.total.toFloat() else 0f
                ChartBarItem(label = day.label, fraction = frac, isToday = day.isToday)
            },
            weekDayBars = weeklyProgress.days,
            weekRangeLabel = weeklyProgress.dateRangeLabel,
            weekOffset = weekOffset,
            weekTotalFinished = weeklyProgress.totalDone,
            weekTotalTasks = weeklyProgress.totalTasks,
            sortOrder = sort,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, TasksUiState())

    val calendarUiState: StateFlow<CalendarUiState> = combine(
        rawDataFlow,
        selectedCalendarDay,
        settingsState,
        _todayStartMillis,
    ) { data, selectedDay, (_, settings), today ->
        val is24 = settings.timeFormatMode.resolveIs24Hour(systemIs24Hour)
        val sort = settings.sortCalendar
        val anchor = if (abs(selectedDay - today) > DateUtils.ONE_DAY_MILLIS * 10) selectedDay else today
        val dateStrip = (-3..6).map { offset ->
            val dayMillis = DateUtils.addDays(anchor, offset)
            val dom = DateUtils.dayOfMonth(dayMillis).toString()
            DisplayCalendarDay(
                dayMillis = dayMillis,
                dayLetter = DateUtils.dayOfWeekShortLetter(dayMillis),
                dayNumber = dom,
                testTag = "date_pill_$dom",
                isToday = dayMillis == today,
            )
        }

        // Timeline ALWAYS stays in time order!
        val dayEvents = data.events
            .filter { DateUtils.startOfDayMillis(it.dateMillis) == selectedDay }
            .sortedBy { it.startMinutes }

        val dayTasks = data.tasks.filter { task ->
            val due = task.dueDateMillis ?: return@filter false
            DateUtils.startOfDayMillis(due) == selectedDay && !task.isDone
        }

        val timelineSortable = buildList {
            dayEvents.forEach { ev ->
                val (clock, suffix) = DateUtils.formatMinutesCompactParts(is24, ev.startMinutes)
                val range = "${DateUtils.formatMinutesOfDay(is24, ev.startMinutes)} - ${DateUtils.formatMinutesOfDay(is24, ev.endMinutes)}"
                add(ev.startMinutes to DisplayTimelineItem.EventRow(ev, clock, suffix, range))
            }
            dayTasks.forEach { t ->
                val start = t.dueTimeMinutes ?: (20 * 60)
                val end = (start + 30).coerceAtMost(23 * 60 + 59)
                val (clock, suffix) = DateUtils.formatMinutesCompactParts(is24, start)
                val range = "${DateUtils.formatMinutesOfDay(is24, start)} - ${DateUtils.formatMinutesOfDay(is24, end)}"
                add(start to DisplayTimelineItem.DatedTaskRow(t, clock, suffix, range))
            }
        }.sortedBy { it.first }.map { it.second }

        // Calendar sort choice applies to the Upcoming lists.
        val upcomingBase = data.events
            .filter { !it.isBreak && DateUtils.startOfDayMillis(it.dateMillis) > selectedDay }
        val upcomingSorted = when (sort) {
            SortOrder.NEWEST -> upcomingBase.sortedWith(compareByDescending<EventEntity> { it.dateMillis }.thenByDescending { it.startMinutes })
            SortOrder.OLDEST -> upcomingBase.sortedWith(compareBy<EventEntity> { it.dateMillis }.thenBy { it.startMinutes })
            SortOrder.TITLE_ASC -> upcomingBase.sortedBy { it.title.lowercase() }
        }
        val upcomingDisplayAll = upcomingSorted.map { ev ->
            DisplayUpcomingEvent(
                event = ev,
                monthShort = DateUtils.monthShortName(ev.dateMillis),
                dayNumber = DateUtils.dayOfMonth(ev.dateMillis).toString(),
                startTimeText = DateUtils.formatMinutesOfDay(is24, ev.startMinutes),
            )
        }

        CalendarUiState(
            selectedDayMillis = selectedDay,
            todayDayMillis = today,
            selectedDateLabel = DateUtils.formatFullDate(selectedDay),
            dateStripDays = dateStrip,
            timelineItems = timelineSortable,
            eventCount = dayEvents.count { !it.isBreak },
            breakCount = dayEvents.count { it.isBreak },
            focusCount = dayEvents.count { it.isFocusBlock },
            upcomingEvents = upcomingDisplayAll.take(6),
            allUpcomingEvents = upcomingDisplayAll,
            firstUpcomingDayMillis = upcomingBase.minOfOrNull { DateUtils.startOfDayMillis(it.dateMillis) },
            sortOrder = sort,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, CalendarUiState())

    private val debouncedSearchQuery = _searchQuery
        .map { it.trim().lowercase() }
        .distinctUntilChanged()
        .debounce { q -> if (q.isEmpty()) 0L else SwayMotion.SEARCH_DEBOUNCE_MS }

    val searchUiState: StateFlow<SearchUiState> = combine(
        rawDataFlow,
        debouncedSearchQuery,
        _searchFilter,
    ) { data, q, filter ->
        val tokens = SwayStats.tokenizeQuery(q)
        val msByGoal = data.goalMilestones.groupBy { it.goalId }
        val customStatuses = data.customOptions.filter { it.category == CustomOptionCategory.TASK_STATUS.key }

        val matchingNotes = if (tokens.isEmpty()) {
            data.notes.take(4)
        } else {
            data.notes.filter { n ->
                val hay = "${n.title} ${n.body} ${n.notebook} ${n.tag} ${n.priority}"
                SwayStats.matchesAllTokens(tokens, hay)
            }.sortedWith(compareBy({ SwayStats.titleMatchRank(tokens, it.title) }, { -it.updatedAt }))
        }
        val matchingTasks = if (tokens.isEmpty()) {
            data.tasks.take(4)
        } else {
            data.tasks.filter { t ->
                val dateStr = t.dueDateMillis?.let { DateUtils.formatMediumDate(it) + " " + DateUtils.formatShortDate(it) }.orEmpty()
                val statusLabel = SwayDefaults.labelForTaskStatus(t.status, customStatuses)
                val hay = "${t.title} ${t.description} ${t.status} $statusLabel ${t.tag} $dateStr"
                SwayStats.matchesAllTokens(tokens, hay)
            }.sortedWith(compareBy({ SwayStats.titleMatchRank(tokens, it.title) }, { -it.updatedAt }))
        }
        val matchingEvents = if (tokens.isEmpty()) {
            data.events.filter { !it.isBreak }.take(4)
        } else {
            data.events.filter { e ->
                val dateStr = DateUtils.formatMediumDate(e.dateMillis) + " " + DateUtils.formatShortDate(e.dateMillis)
                val flagWords = buildString {
                    if (e.isFocusBlock) append(" focus block")
                    if (e.isBreak) append(" break")
                }
                val hay = "${e.title} ${e.notes} $dateStr$flagWords"
                SwayStats.matchesAllTokens(tokens, hay)
            }.sortedWith(compareBy({ SwayStats.titleMatchRank(tokens, it.title) }, { it.dateMillis }))
        }.map { ev -> DisplaySearchEvent(ev, DateUtils.formatShortDate(ev.dateMillis)) }

        val matchingGoals = if (tokens.isEmpty()) {
            data.goals.take(4)
        } else {
            data.goals.filter { g ->
                val msTitles = msByGoal[g.id].orEmpty().joinToString(" ") { it.title }
                val hay = "${g.title} ${g.description} ${g.goalType.label} ${g.activityName} ${g.goalPeriod.label} $msTitles"
                SwayStats.matchesAllTokens(tokens, hay)
            }.sortedWith(compareBy({ SwayStats.titleMatchRank(tokens, it.title) }, { -it.updatedAt }))
        }

        SearchUiState(
            isSearching = false,
            settledQuery = q,
            activeFilter = filter,
            matchingNotes = matchingNotes,
            matchingTasks = matchingTasks,
            matchingEvents = matchingEvents,
            matchingGoals = matchingGoals,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchUiState())

    init {
        // One-time cleanup of untouched legacy sample rows on existing installs.
        viewModelScope.launch {
            runCatching { repository.cleanupLegacySampleDataOnce() }
        }

        // Draw a new quote from the 50-quote deck on every app launch.
        viewModelScope.launch {
            var avatarPath: String? = null
            try {
                val loaded = withTimeoutOrNull(STARTUP_TIMEOUT_MS) {
                    val chrome = chromeState.first { it.isReady }
                    createUiState.first { it.isLoaded }
                    avatarPath = chrome.settings.avatarPath
                    if (!drewQuoteOnLaunch) {
                        drewQuoteOnLaunch = true
                        val nextDeck = DailyQuotes.drawNext(chrome.settings.quoteDeck, DateUtils.startOfDayMillis())
                        _dailyQuote.value = nextDeck.currentQuote()
                        repository.saveQuoteDeck(nextDeck)
                    }
                    true
                }
                if (loaded == null) {
                    _isStartupTimedOut.value = true
                }
            } finally {
                _isStartupReady.value = true
            }
            val pathToWarm = avatarPath
            if (!pathToWarm.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    val file = File(pathToWarm)
                    if (file.isFile) {
                        runCatching {
                            Coil.imageLoader(appContext).execute(
                                ImageRequest.Builder(appContext).data(file).size(192).build(),
                            )
                        }
                    }
                }
            }
        }

        // Keep "today" fresh across midnight and draw a new daily quote when the day rolls over.
        viewModelScope.launch {
            while (true) {
                val waitMs = DateUtils.millisUntilNextMidnight() + 500L
                delay(waitMs)
                refreshTodayIfNeeded()
            }
        }
    }

    fun findNoteById(id: Long): NoteEntity? = rawDataFlow.value.notes.firstOrNull { it.id == id }
    fun findTaskById(id: Long): TaskEntity? = rawDataFlow.value.tasks.firstOrNull { it.id == id }
    fun findEventById(id: Long): EventEntity? = rawDataFlow.value.events.firstOrNull { it.id == id }
    fun findGoalById(id: Long): GoalEntity? = rawDataFlow.value.goals.firstOrNull { it.id == id }
    fun findGoalSummaryById(id: Long): GoalProgressSummary? =
        goalsUiState.value.allGoalSummaries.firstOrNull { it.goal.id == id }
    fun milestonesForGoal(id: Long): List<GoalMilestoneEntity> =
        rawDataFlow.value.goalMilestones.filter { it.goalId == id }.sortedWith(compareBy({ it.sortOrder }, { it.id }))

    fun showComingSoon() { _eventsChannel.tryEmit(SnackbarMessage.Info("Coming soon")) }
    fun showMessage(msg: String) { _eventsChannel.tryEmit(SnackbarMessage.Error(msg)) }
    fun showError(msg: String) { _eventsChannel.tryEmit(SnackbarMessage.Error(msg)) }
    fun updateSearchQuery(q: String) { _searchQuery.value = q.take(80) }
    fun updateSearchFilter(filter: SearchFilter) { _searchFilter.value = filter }
    fun selectCalendarDay(dayStartMillis: Long) { selectedCalendarDay.value = DateUtils.startOfDayMillis(dayStartMillis) }
    fun selectGoalActivityDate(dayStartMillis: Long) { selectedGoalActivityDate.value = DateUtils.startOfDayMillis(dayStartMillis) }
    fun selectGoalPeriod(period: GoalPeriod) { selectedGoalPeriod.value = period }
    fun selectTaskFilterKey(key: String) { selectedTaskFilterKey.value = key }
    fun shiftTasksWeek(delta: Int) { tasksWeekOffset.value += delta }

    fun dismissExactAlarmDialog() { _showExactAlarmDialog.value = false }

    fun markNotificationsPermissionAsked() {
        viewModelScope.launch { repository.markNotificationsPermissionAsked() }
    }

    fun markPermissionFlowDone() {
        viewModelScope.launch { repository.markPermissionFlowDone() }
    }

    fun rescheduleAllReminders() {
        viewModelScope.launch {
            runCatching {
                SwayAlarmScheduler.rescheduleAll(
                    context = appContext,
                    tasks = repository.getAllTasksNow(),
                    events = repository.getAllEventsNow(),
                    goals = repository.getAllGoalsNow(),
                    timerState = repository.currentFocusTimerNow(),
                )
            }
        }
    }

    fun checkExactAlarmAndExplainOnce() {
        if (!SwayAlarmScheduler.canScheduleExactAlarms(appContext)) {
            viewModelScope.launch {
                val current = repository.currentSettingsNow()
                if (!current.exactAlarmExplainedOnce) {
                    repository.markExactAlarmExplained()
                    _showExactAlarmDialog.value = true
                }
            }
        }
    }

    fun setSortOrder(target: SortTarget, order: SortOrder) {
        viewModelScope.launch {
            when (target) {
                SortTarget.NOTES -> repository.updateSortNotes(order)
                SortTarget.TASKS -> repository.updateSortTasks(order)
                SortTarget.GOALS -> repository.updateSortGoals(order)
                SortTarget.CALENDAR -> repository.updateSortCalendar(order)
            }
        }
    }

    fun refreshTodayIfNeeded() {
        val currentToday = DateUtils.startOfDayMillis()
        val prevToday = _todayStartMillis.value
        if (currentToday != prevToday) {
            _todayStartMillis.value = currentToday
            if (selectedCalendarDay.value == prevToday) {
                selectedCalendarDay.value = currentToday
            }
            if (selectedGoalActivityDate.value == prevToday) {
                selectedGoalActivityDate.value = currentToday
            }
            viewModelScope.launch {
                val settings = repository.currentSettingsNow()
                if (settings.quoteDeck.lastShownDayMillis != currentToday) {
                    val nextDeck = DailyQuotes.drawNext(settings.quoteDeck, currentToday)
                    _dailyQuote.value = nextDeck.currentQuote()
                    repository.saveQuoteDeck(nextDeck)
                }
            }
        }
    }

    fun completeOnboarding(name: String) {
        val cleaned = name.trim().take(PROFILE_NAME_MAX_LENGTH)
        if (cleaned.isEmpty()) {
            showMessage("Please enter your name")
            return
        }
        viewModelScope.launch {
            runCatching { repository.completeOnboarding(cleaned) }
                .onFailure { showMessage("Could not save profile") }
        }
    }

    fun saveProfile(
        name: String,
        description: String,
        pendingTempAvatarPath: String? = null,
        removeAvatar: Boolean = false,
        onSuccess: () -> Unit = {},
    ) {
        val cleanedName = name.trim().take(PROFILE_NAME_MAX_LENGTH)
        val cleanedDesc = description.trim().take(PROFILE_DESC_MAX_LENGTH)
        if (cleanedName.isEmpty()) {
            showMessage("Please enter your name")
            return
        }
        if (_isSettingsBusy.value) return
        viewModelScope.launch {
            _isSettingsBusy.value = true
            try {
                runCatching {
                    repository.saveProfileChanges(cleanedName, cleanedDesc, pendingTempAvatarPath, removeAvatar)
                }.onSuccess {
                    onSuccess()
                }.onFailure { err ->
                    showError(err.message?.takeIf { it.isNotBlank() } ?: "Could not save profile")
                }
            } finally {
                _isSettingsBusy.value = false
            }
        }
    }

    fun discardTempAvatar(tempPath: String?) {
        if (tempPath.isNullOrBlank()) return
        viewModelScope.launch { repository.deleteTempAvatarPreview(tempPath) }
    }

    fun updateThemeMode(mode: ThemeMode) { viewModelScope.launch { repository.updateThemeMode(mode) } }
    fun updateWeekStartDay(day: WeekStartDay) { viewModelScope.launch { repository.updateWeekStartDay(day) } }
    fun updateTimeFormatMode(mode: TimeFormatMode) { viewModelScope.launch { repository.updateTimeFormatMode(mode) } }
    fun updateStartScreen(screen: StartScreen) { viewModelScope.launch { repository.updateStartScreen(screen) } }
    fun updateHapticsEnabled(enabled: Boolean) { viewModelScope.launch { repository.updateHapticsEnabled(enabled) } }

    fun exportBackupToUri(uri: Uri) {
        if (_isSettingsBusy.value) return
        viewModelScope.launch {
            _isSettingsBusy.value = true
            try {
                runCatching {
                    val json = repository.buildBackupJson()
                    withContext(Dispatchers.IO) {
                        val out = appContext.contentResolver.openOutputStream(uri, "wt")
                            ?: throw IllegalStateException("Could not open file for writing.")
                        out.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        }
                    }
                }.onFailure { showError("Could not export backup") }
            } finally {
                _isSettingsBusy.value = false
            }
        }
    }

    fun loadAndValidateBackup(uri: Uri) {
        if (_isSettingsBusy.value) return
        viewModelScope.launch {
            _isSettingsBusy.value = true
            try {
                val parsedResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val input = appContext.contentResolver.openInputStream(uri)
                            ?: throw IllegalStateException("Could not open selected file.")
                        val bytes = input.use { stream ->
                            val out = ByteArrayOutputStream()
                            val buf = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val read = stream.read(buf)
                                if (read == -1) break
                                total += read
                                if (total > SwayBackupManager.MAX_BACKUP_BYTES) {
                                    throw IllegalArgumentException("Backup file is too large.")
                                }
                                out.write(buf, 0, read)
                            }
                            out.toByteArray()
                        }
                        repository.validateBackupJson(String(bytes, Charsets.UTF_8)).getOrThrow()
                    }
                }
                parsedResult
                    .onSuccess { _pendingBackup.value = it }
                    .onFailure { err -> showMessage(err.message?.takeIf { it.isNotBlank() } ?: "Invalid backup file") }
            } finally {
                _isSettingsBusy.value = false
            }
        }
    }

    fun dismissPendingBackup() { _pendingBackup.value = null }

    fun confirmImportBackup(onDone: () -> Unit = {}) {
        val payload = _pendingBackup.value ?: return
        if (_isSettingsBusy.value) return
        viewModelScope.launch {
            _isSettingsBusy.value = true
            try {
                runCatching { repository.restoreFromBackup(payload) }
                    .onSuccess {
                        _pendingBackup.value = null
                        SwayAlarmScheduler.rescheduleAll(
                            appContext,
                            repository.getAllTasksNow(),
                            repository.getAllEventsNow(),
                            repository.getAllGoalsNow(),
                            repository.currentFocusTimerNow(),
                        )
                        onDone()
                    }
                    .onFailure { err ->
                        _pendingBackup.value = null
                        showError(err.message?.takeIf { it.isNotBlank() } ?: "Could not restore backup")
                    }
            } finally {
                _isSettingsBusy.value = false
            }
        }
    }

    fun deleteAllData(onDone: () -> Unit = {}) {
        if (_isSettingsBusy.value) return
        viewModelScope.launch {
            _isSettingsBusy.value = true
            try {
                val tasks = repository.getAllTasksNow()
                val events = repository.getAllEventsNow()
                val goals = repository.getAllGoalsNow()
                SwayAlarmScheduler.cancelAllReminders(appContext, tasks, events, goals)
                runCatching { repository.deleteAllData() }
                    .onSuccess {
                        _searchQuery.value = ""
                        _searchFilter.value = SearchFilter.ALL
                        selectedTaskFilterKey.value = "all"
                        selectedGoalPeriod.value = GoalPeriod.WEEKLY
                        selectedGoalActivityDate.value = DateUtils.startOfDayMillis()
                        tasksWeekOffset.value = 0
                        selectedCalendarDay.value = DateUtils.startOfDayMillis()
                        _pendingBackup.value = null
                        onDone()
                    }
                    .onFailure { showMessage("Could not delete data") }
            } finally {
                _isSettingsBusy.value = false
            }
        }
    }

    // Custom options
    fun addCustomOption(category: CustomOptionCategory, name: String, colorHex: String) {
        viewModelScope.launch {
            runCatching { repository.addCustomOption(category, name, colorHex) }
                .onFailure { showMessage("Could not add \"$name\"") }
        }
    }

    fun renameNotebook(option: CustomOptionEntity, newName: String) {
        viewModelScope.launch {
            runCatching { repository.renameCustomNotebook(option, newName) }
                .onFailure { showError("Could not rename notebook") }
        }
    }

    fun deleteNotebook(option: CustomOptionEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteCustomNotebook(option) }
                .onFailure { showError("Could not delete notebook") }
        }
    }

    fun deleteCustomTaskStatus(option: CustomOptionEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteCustomTaskStatus(option) }
                .onFailure { showError("Could not delete status") }
        }
    }

    // Notes CRUD
    fun saveNote(note: NoteEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveNote(note) }
                .onSuccess { onSaved() }
                .onFailure { showError("Could not save note") }
        }
    }

    fun toggleNotePinned(note: NoteEntity) {
        viewModelScope.launch {
            runCatching { repository.setNotePinned(note, !note.isPinned) }
                .onFailure { showError("Could not update note") }
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteNote(note) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Note deleted") {
                            viewModelScope.launch { runCatching { repository.restoreNote(note) } }
                        },
                    )
                }
                .onFailure { showMessage("Could not delete note") }
        }
    }

    fun deleteNotes(ids: Set<Long>) {
        val targets = rawDataFlow.value.notes.filter { it.id in ids }
        if (targets.isEmpty()) return
        val label = if (targets.size == 1) "Note deleted" else "${targets.size} items deleted"
        viewModelScope.launch {
            runCatching { repository.deleteNotes(targets) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete(label) {
                            viewModelScope.launch { runCatching { repository.restoreNotes(targets) } }
                        },
                    )
                }
                .onFailure { showError("Could not delete notes") }
        }
    }

    // Tasks CRUD (+ reminder sync)
    fun saveTask(task: TaskEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val id = repository.saveTask(task)
                val saved = task.copy(id = id)
                SwayAlarmScheduler.scheduleTaskReminder(appContext, saved)
                saved.reminderOffsetMinutes != null &&
                    !saved.isDone &&
                    !SwayAlarmScheduler.canScheduleExactAlarms(appContext)
            }.onSuccess { usedInexact ->
                if (usedInexact) showMessage("Reminder set — it may arrive late.")
                onSaved()
            }.onFailure { showError("Could not save task") }
        }
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            runCatching {
                val updated = repository.toggleTaskDone(task)
                SwayAlarmScheduler.scheduleTaskReminder(appContext, updated)
            }.onFailure { showMessage("Could not update task") }
        }
    }

    fun toggleTaskPinned(task: TaskEntity) {
        viewModelScope.launch {
            runCatching { repository.setTaskPinned(task, !task.isPinned) }
                .onFailure { showError("Could not update task") }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            runCatching {
                repository.deleteTask(task)
                SwayAlarmScheduler.cancelTaskReminder(appContext, task.id)
            }.onSuccess {
                _eventsChannel.tryEmit(
                    SnackbarMessage.UndoDelete("Task deleted") {
                        viewModelScope.launch {
                            runCatching {
                                repository.restoreTask(task)
                                SwayAlarmScheduler.scheduleTaskReminder(appContext, task)
                            }
                        }
                    },
                )
            }.onFailure { showMessage("Could not delete task") }
        }
    }

    fun deleteTasks(ids: Set<Long>) {
        val targets = rawDataFlow.value.tasks.filter { it.id in ids }
        if (targets.isEmpty()) return
        val label = if (targets.size == 1) "Task deleted" else "${targets.size} items deleted"
        viewModelScope.launch {
            runCatching {
                repository.deleteTasks(targets)
                targets.forEach { SwayAlarmScheduler.cancelTaskReminder(appContext, it.id) }
            }.onSuccess {
                _eventsChannel.tryEmit(
                    SnackbarMessage.UndoDelete(label) {
                        viewModelScope.launch {
                            runCatching {
                                repository.restoreTasks(targets)
                                targets.forEach { SwayAlarmScheduler.scheduleTaskReminder(appContext, it) }
                            }
                        }
                    },
                )
            }.onFailure { showError("Could not delete tasks") }
        }
    }

    // Events CRUD (+ reminder sync)
    fun saveEvent(event: EventEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val id = repository.saveEvent(event)
                val saved = event.copy(id = id)
                SwayAlarmScheduler.scheduleEventReminder(appContext, saved)
                saved.reminderOffsetMinutes != null &&
                    !SwayAlarmScheduler.canScheduleExactAlarms(appContext)
            }.onSuccess { usedInexact ->
                if (usedInexact) showMessage("Reminder set — it may arrive late.")
                onSaved()
            }.onFailure { showError("Could not save event") }
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            runCatching {
                repository.deleteEvent(event)
                SwayAlarmScheduler.cancelEventReminder(appContext, event.id)
            }.onSuccess {
                _eventsChannel.tryEmit(
                    SnackbarMessage.UndoDelete("Event deleted") {
                        viewModelScope.launch {
                            runCatching {
                                repository.restoreEvent(event)
                                SwayAlarmScheduler.scheduleEventReminder(appContext, event)
                            }
                        }
                    },
                )
            }.onFailure { showMessage("Could not delete event") }
        }
    }

    fun deleteEvents(ids: Set<Long>) {
        val targets = rawDataFlow.value.events.filter { it.id in ids }
        if (targets.isEmpty()) return
        val label = if (targets.size == 1) "Event deleted" else "${targets.size} items deleted"
        viewModelScope.launch {
            runCatching {
                repository.deleteEvents(targets)
                targets.forEach { SwayAlarmScheduler.cancelEventReminder(appContext, it.id) }
            }.onSuccess {
                _eventsChannel.tryEmit(
                    SnackbarMessage.UndoDelete(label) {
                        viewModelScope.launch {
                            runCatching {
                                repository.restoreEvents(targets)
                                targets.forEach { SwayAlarmScheduler.scheduleEventReminder(appContext, it) }
                            }
                        }
                    },
                )
            }.onFailure { showError("Could not delete events") }
        }
    }

    // Goals CRUD (+ logs, milestones, reminder sync)
    fun saveGoal(goal: GoalEntity, milestones: List<GoalMilestoneEntity>? = null, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val id = repository.saveGoal(goal, milestones)
                val saved = goal.copy(id = id)
                SwayAlarmScheduler.scheduleGoalReminder(appContext, saved)
                saved.isReminderEnabled &&
                    !SwayAlarmScheduler.canScheduleExactAlarms(appContext)
            }.onSuccess { usedInexact ->
                if (usedInexact) showMessage("Reminder set — it may arrive late.")
                onSaved()
            }.onFailure { showError("Could not save goal") }
        }
    }

    fun toggleGoalPinned(goal: GoalEntity) {
        viewModelScope.launch {
            runCatching { repository.setGoalPinned(goal, !goal.isPinned) }
                .onFailure { showError("Could not update goal") }
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        val logsSnapshot = rawDataFlow.value.goalLogs.filter { it.goalId == goal.id }
        val msSnapshot = rawDataFlow.value.goalMilestones.filter { it.goalId == goal.id }
        viewModelScope.launch {
            runCatching {
                repository.deleteGoal(goal)
                SwayAlarmScheduler.cancelGoalReminder(appContext, goal.id)
            }.onSuccess {
                _eventsChannel.tryEmit(
                    SnackbarMessage.UndoDelete("Goal deleted") {
                        viewModelScope.launch {
                            runCatching {
                                repository.restoreGoal(goal, logsSnapshot, msSnapshot)
                                SwayAlarmScheduler.scheduleGoalReminder(appContext, goal)
                            }
                        }
                    },
                )
            }.onFailure { showMessage("Could not delete goal") }
        }
    }

    fun deleteGoals(ids: Set<Long>) {
        val targets = rawDataFlow.value.goals.filter { it.id in ids }
        if (targets.isEmpty()) return
        val targetIds = targets.map { it.id }.toSet()
        val logsSnapshot = rawDataFlow.value.goalLogs.filter { it.goalId in targetIds }
        val msSnapshot = rawDataFlow.value.goalMilestones.filter { it.goalId in targetIds }
        val label = if (targets.size == 1) "Goal deleted" else "${targets.size} items deleted"
        viewModelScope.launch {
            runCatching {
                repository.deleteGoals(targets)
                targets.forEach { SwayAlarmScheduler.cancelGoalReminder(appContext, it.id) }
            }.onSuccess {
                _eventsChannel.tryEmit(
                    SnackbarMessage.UndoDelete(label) {
                        viewModelScope.launch {
                            runCatching {
                                repository.restoreGoals(targets, logsSnapshot, msSnapshot)
                                targets.forEach { SwayAlarmScheduler.scheduleGoalReminder(appContext, it) }
                            }
                        }
                    },
                )
            }.onFailure { showError("Could not delete goals") }
        }
    }

    fun quickLogGoal(summary: GoalProgressSummary) {
        val g = summary.goal
        viewModelScope.launch {
            when (g.goalType) {
                GoalType.PROJECT -> {
                    val next = summary.milestones.firstOrNull { !it.isDone }
                    if (next != null) {
                        repository.toggleMilestone(next)
                    } else if (summary.milestones.isEmpty()) {
                        showError("Add a milestone first.")
                    }
                }
                GoalType.HABIT -> {
                    if (!(g.isYesNo && summary.isComplete)) {
                        repository.addGoalLog(g.id, 1.0, note = "Quick log")
                    }
                }
                else -> {
                    repository.addGoalLog(g.id, 1.0, note = "Quick log")
                }
            }
        }
    }

    fun addGoalLog(goalId: Long, amount: Double, note: String = "") {
        viewModelScope.launch {
            runCatching { repository.addGoalLog(goalId, amount, note = note) }
                .onFailure { showError("Could not log progress") }
        }
    }

    fun deleteGoalLog(log: GoalLogEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteGoalLog(log) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Log removed") {
                            viewModelScope.launch { runCatching { repository.restoreGoalLog(log) } }
                        },
                    )
                }
                .onFailure { showMessage("Could not remove log") }
        }
    }

    fun addMilestone(goalId: Long, title: String) {
        viewModelScope.launch {
            val nextOrder = milestonesForGoal(goalId).maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
            repository.saveMilestone(GoalMilestoneEntity(goalId = goalId, title = title, sortOrder = nextOrder))
        }
    }

    fun toggleMilestone(m: GoalMilestoneEntity) {
        viewModelScope.launch { repository.toggleMilestone(m) }
    }

    fun deleteMilestone(m: GoalMilestoneEntity) {
        viewModelScope.launch {
            repository.deleteMilestone(m)
            _eventsChannel.tryEmit(
                SnackbarMessage.UndoDelete("Milestone removed") {
                    viewModelScope.launch { repository.saveMilestone(m) }
                },
            )
        }
    }

    fun swapMilestones(a: GoalMilestoneEntity, b: GoalMilestoneEntity) {
        viewModelScope.launch { repository.swapMilestones(a, b) }
    }

    fun turnOffReminder(item: UpcomingReminderItem) {
        viewModelScope.launch {
            when (item.type) {
                SwayAlarmScheduler.TARGET_TASK -> findTaskById(item.entityId)?.let { t ->
                    val updated = t.copy(reminderOffsetMinutes = null)
                    repository.saveTask(updated)
                    SwayAlarmScheduler.cancelTaskReminder(appContext, t.id)
                }
                SwayAlarmScheduler.TARGET_EVENT -> findEventById(item.entityId)?.let { e ->
                    val updated = e.copy(reminderOffsetMinutes = null)
                    repository.saveEvent(updated)
                    SwayAlarmScheduler.cancelEventReminder(appContext, e.id)
                }
                SwayAlarmScheduler.TARGET_GOAL -> findGoalById(item.entityId)?.let { g ->
                    val updated = g.copy(isReminderEnabled = false, reminderTimeMinutes = null)
                    repository.saveGoal(updated)
                    SwayAlarmScheduler.cancelGoalReminder(appContext, g.id)
                }
            }
        }
    }

    // Focus Timer & Manual sessions
    fun startFocusTimer(minutes: Int, linkedGoalId: Long?) {
        val totalSec = minutes.coerceIn(1, 300) * 60
        val state = PersistedFocusTimerState(
            status = FocusTimerStatus.RUNNING,
            totalDurationSeconds = totalSec,
            startedAtMillis = System.currentTimeMillis(),
            pausedRemainingSeconds = totalSec,
            linkedGoalId = linkedGoalId,
        )
        viewModelScope.launch {
            repository.saveFocusTimer(state)
            SwayAlarmScheduler.syncFocusTimerAlarmAndNotification(appContext, state)
            if (!SwayAlarmScheduler.canScheduleExactAlarms(appContext)) {
                showMessage("Timer started — completion alert may arrive late.")
            }
        }
    }

    fun pauseFocusTimer() {
        viewModelScope.launch {
            val cur = focusTimerFlow.value
            if (cur.status != FocusTimerStatus.RUNNING) return@launch
            val paused = cur.copy(
                status = FocusTimerStatus.PAUSED,
                pausedRemainingSeconds = cur.remainingSeconds(),
                startedAtMillis = 0L,
            )
            repository.saveFocusTimer(paused)
            SwayAlarmScheduler.syncFocusTimerAlarmAndNotification(appContext, paused)
        }
    }

    fun resumeFocusTimer() {
        viewModelScope.launch {
            val cur = focusTimerFlow.value
            if (cur.status != FocusTimerStatus.PAUSED) return@launch
            val running = cur.copy(
                status = FocusTimerStatus.RUNNING,
                startedAtMillis = System.currentTimeMillis(),
            )
            repository.saveFocusTimer(running)
            SwayAlarmScheduler.syncFocusTimerAlarmAndNotification(appContext, running)
        }
    }

    fun stopFocusTimer(saveElapsed: Boolean) {
        viewModelScope.launch {
            val cur = focusTimerFlow.value
            val elapsedMin = cur.elapsedMinutes()
            val idle = PersistedFocusTimerState(status = FocusTimerStatus.IDLE)
            repository.saveFocusTimer(idle)
            SwayAlarmScheduler.cancelFocusTimerAlarmAndNotification(appContext)
            if (saveElapsed && elapsedMin >= 1) {
                repository.logFocusMinutes(elapsedMin, linkedGoalId = cur.linkedGoalId, note = "Focus timer")
            }
        }
    }

    fun logFocusManual(minutes: Int, linkedGoalId: Long?, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.logFocusMinutes(minutes, linkedGoalId = linkedGoalId, note = note) }
                .onSuccess { onDone() }
                .onFailure { showError("Could not log focus time") }
        }
    }

    fun deleteFocusSession(session: FocusSessionEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteFocusSession(session) }
                .onSuccess { linkedLogs ->
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Session deleted") {
                            viewModelScope.launch { runCatching { repository.restoreFocusSession(session, linkedLogs) } }
                        },
                    )
                }
                .onFailure { showMessage("Could not delete session") }
        }
    }

    private fun timeMinutesOfEpoch(epochMillis: Long): Int {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = epochMillis }
        return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        const val STARTUP_TIMEOUT_MS = 5_000L
    }
}
