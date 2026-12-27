package com.example.ui

import android.app.Application
import android.text.format.DateFormat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.FocusSessionEntity
import com.example.data.GoalEntity
import com.example.data.GoalPeriod
import com.example.data.NoteEntity
import com.example.data.SwayDatabase
import com.example.data.SwayPreferences
import com.example.data.SwayRepository
import com.example.data.SwayStats
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.ThemeMode
import com.example.data.UserSettings
import com.example.ui.theme.SwayMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class RawData(
    val notes: List<NoteEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val events: List<EventEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SwayViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository: SwayRepository = SwayRepository(
        dao = SwayDatabase.getInstance(appContext).swayDao(),
        preferences = SwayPreferences(appContext),
    )

    private val selectedCalendarDay = MutableStateFlow(DateUtils.startOfDayMillis())
    private val selectedGoalPeriod = MutableStateFlow(GoalPeriod.WEEKLY)
    private val selectedNoteFilter = MutableStateFlow(NoteFilter.ALL)
    private val selectedNotebook = MutableStateFlow<String?>(null)
    private val selectedTaskFilter = MutableStateFlow(TaskFilter.ALL)
    private val sortOrder = MutableStateFlow(SortOrder.NEWEST)

    private val _eventsChannel = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<SnackbarMessage> = _eventsChannel.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val is24HourFormat: Boolean
        get() = DateFormat.is24HourFormat(appContext)

    private val rawDataFlow: StateFlow<RawData> = combine(
        repository.notesFlow,
        repository.tasksFlow,
        repository.eventsFlow,
        repository.goalsFlow,
        repository.focusSessionsFlow,
    ) { notes, tasks, events, goals, focus ->
        RawData(notes, tasks, events, goals, focus)
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RawData(),
        )

    private val settingsState: StateFlow<Pair<Boolean, UserSettings>> = repository.settingsFlow
        .map { true to it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false to UserSettings(),
        )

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
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val allGoals: StateFlow<List<GoalEntity>> = rawDataFlow
        .map { it.goals.toList() }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val chromeState: StateFlow<AppChromeState> = combine(
        settingsState,
        rawDataFlow,
        sortOrder,
        selectedCalendarDay,
    ) { (ready, settings), data, sort, calDay ->
        val hasSample = data.notes.any { it.isSample } ||
            data.tasks.any { it.isSample } ||
            data.events.any { it.isSample } ||
            data.goals.any { it.isSample } ||
            data.focusSessions.any { it.isSample }
        AppChromeState(
            isReady = ready,
            settings = settings,
            sortOrder = sort,
            hasSampleData = hasSample,
            todayStartMillis = DateUtils.startOfDayMillis(),
            selectedCalendarDayMillis = calDay,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppChromeState(
                todayStartMillis = DateUtils.startOfDayMillis(),
                selectedCalendarDayMillis = DateUtils.startOfDayMillis(),
            ),
        )

    val createUiState: StateFlow<CreateUiState> = combine(
        settingsState,
        rawDataFlow,
        allActivity,
    ) { (_, settings), data, activity ->
        val today = DateUtils.startOfDayMillis()
        var stepsDone = 0
        if (settings.userName.isNotBlank()) stepsDone++
        if (data.notes.any { !it.isSample }) stepsDone++
        if (data.tasks.any { it.isDone }) stepsDone++
        if (data.goals.isNotEmpty()) stepsDone++
        if (data.events.isNotEmpty()) stepsDone++
        val progress = (stepsDone.toFloat() / 5f).coerceIn(0f, 1f)
        CreateUiState(
            userName = settings.userName.ifBlank { "Friend" },
            todayDateLabel = "Today ${DateUtils.formatFullDate(today)}",
            dailyTipIndex = DateUtils.dayOfMonth(today),
            profileProgress = progress,
            profileProgressPercent = (progress * 100f).toInt(),
            topRecentActivity = activity.take(3).toList(),
            hasAnyActivity = activity.isNotEmpty(),
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CreateUiState(todayDateLabel = "Today ${DateUtils.formatFullDate(DateUtils.startOfDayMillis())}"),
        )

    val notesUiState: StateFlow<NotesUiState> = combine(
        rawDataFlow,
        selectedNoteFilter,
        selectedNotebook,
        sortOrder,
    ) { data, activeFilter, activeNotebook, sort ->
        val notes = data.notes
        val now = System.currentTimeMillis()
        val base = when {
            activeNotebook != null -> notes.filter { it.notebook.equals(activeNotebook, ignoreCase = true) }
            activeFilter == NoteFilter.SHORTCUT -> notes.filter { it.isShortcut || it.isPinned }
            activeFilter == NoteFilter.TAGS -> notes.filter { it.tag.isNotBlank() }
            activeFilter == NoteFilter.RECENT -> notes.sortedByDescending { it.updatedAt }.take(10)
            activeFilter == NoteFilter.SHARED -> emptyList()
            else -> notes
        }
        val sorted = when (sort) {
            SortOrder.NEWEST -> base.sortedByDescending { it.updatedAt }
            SortOrder.OLDEST -> base.sortedBy { it.updatedAt }
            SortOrder.TITLE_ASC -> base.sortedBy { it.title.lowercase() }
        }.map { note ->
            DisplayNoteItem(
                note = note,
                dateBadgeText = DateUtils.formatMediumDate(note.updatedAt),
            )
        }

        val defaults = listOf("Personal", "College", "Work", "Ideas")
        val grouped = notes.groupingBy { it.notebook.ifBlank { "Personal" } }.eachCount()
        val orderedNotebooks = buildList {
            defaults.forEach { add(NotebookCountItem(it, grouped[it] ?: 0)) }
            grouped.forEach { (k, v) ->
                if (defaults.none { it.equals(k, ignoreCase = true) }) {
                    add(NotebookCountItem(k, v))
                }
            }
        }

        val recent = notes.sortedByDescending { it.updatedAt }
            .take(3)
            .map { DisplayRecentNoteItem(it, DateUtils.formatRelativeTime(it.updatedAt, now)) }

        NotesUiState(
            activeFilter = activeFilter,
            activeNotebook = activeNotebook,
            filteredNotes = sorted,
            pinnedNotes = notes.filter { it.isPinned }.take(4).toList(),
            notebookCounts = orderedNotebooks,
            recentEdited = recent,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NotesUiState(),
        )

    val goalsUiState: StateFlow<GoalsUiState> = combine(
        rawDataFlow,
        selectedGoalPeriod,
    ) { data, period ->
        val today = DateUtils.startOfDayMillis()
        val completedDays = SwayStats.completedDayStarts(data.tasks)
        val streakDays = SwayStats.computeStreakDays(completedDays, today)
        val weekChecks = SwayStats.computeWeekStreakChecks(completedDays, today).toList()
        val totalFocusAllTime = data.focusSessions.sumOf { it.durationMinutes }
        val achievements = SwayStats.computeAchievements(data.tasks, totalFocusAllTime)
        val (periodDone, periodTotal, periodBuckets) = SwayStats.computePeriodTaskStats(
            tasks = data.tasks,
            period = period,
            todayStartMillis = today,
        )
        val periodProgress = SwayStats.computeProgressFraction(periodDone, periodTotal)
        val (focusPeriodMin, focusBars) = SwayStats.computeFocusBars(
            sessions = data.focusSessions,
            period = period,
            todayStartMillis = today,
        )

        GoalsUiState(
            selectedPeriod = period,
            periodCompletedTasks = periodDone,
            periodTotalTasks = periodTotal,
            periodProgress = periodProgress,
            periodPercent = (periodProgress * 100f).toInt(),
            periodDayBuckets = periodBuckets.toList(),
            todayShortDate = DateUtils.formatShortDate(today),
            focusTotalLabel = DateUtils.formatDuration(focusPeriodMin),
            focusBars = focusBars.map { (label, frac) -> ChartBarItem(label, frac) },
            goalsPreview = data.goals.take(3).toList(),
            hasGoals = data.goals.isNotEmpty(),
            streakDays = streakDays,
            weekStreakChecks = weekChecks,
            achievements = achievements,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GoalsUiState(),
        )

    val tasksUiState: StateFlow<TasksUiState> = combine(
        rawDataFlow,
        selectedTaskFilter,
        sortOrder,
    ) { data, filter, sort ->
        val today = DateUtils.startOfDayMillis()
        val is24 = is24HourFormat
        val tasks = data.tasks

        val sortedTasks = when (sort) {
            SortOrder.NEWEST -> tasks.sortedByDescending { it.updatedAt }
            SortOrder.OLDEST -> tasks.sortedBy { it.createdAt }
            SortOrder.TITLE_ASC -> tasks.sortedBy { it.title.lowercase() }
        }
        val filtered = when (filter) {
            TaskFilter.ALL -> sortedTasks
            TaskFilter.TODO -> sortedTasks.filter { it.status == TaskStatus.TODO.key }
            TaskFilter.IN_PROGRESS -> sortedTasks.filter { it.status == TaskStatus.IN_PROGRESS.key }
            TaskFilter.DONE -> sortedTasks.filter { it.isDone }
        }

        val todayPending = filtered.filter { task ->
            !task.isDone && (task.dueDateMillis == null || DateUtils.startOfDayMillis(task.dueDateMillis) <= today)
        }.map { task ->
            val meta = when {
                task.dueTimeMinutes != null -> DateUtils.formatMinutesOfDay(is24, task.dueTimeMinutes)
                task.dueDateMillis != null -> DateUtils.formatShortDate(task.dueDateMillis)
                else -> "No date"
            }
            DisplayTaskItem(task = task, metaText = meta)
        }

        val upcomingPending = filtered.filter { task ->
            !task.isDone && task.dueDateMillis != null && DateUtils.startOfDayMillis(task.dueDateMillis) > today
        }.map { task ->
            val meta = task.dueDateMillis?.let { DateUtils.formatShortDate(it) } ?: "No date"
            DisplayTaskItem(task = task, metaText = meta)
        }

        val completed = filtered.filter { it.isDone }.toList()
        val totalDoneAll = tasks.count { it.isDone }
        val totalAll = tasks.size
        val weeklyCounts = SwayStats.computeWeeklyBarCounts(tasks, today)
        val maxVal = (weeklyCounts.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)

        TasksUiState(
            activeFilter = filter,
            todayDateLabel = "Today ${DateUtils.formatFullDate(today)}",
            totalDoneAll = totalDoneAll,
            totalAll = totalAll,
            summaryProgress = SwayStats.computeProgressFraction(totalDoneAll, totalAll),
            todayPending = todayPending,
            upcomingPending = upcomingPending,
            completedTasks = completed,
            weekBars = weeklyCounts.map { (label, count) -> ChartBarItem(label, count.toFloat() / maxVal.toFloat()) },
            weekTotalFinished = weeklyCounts.sumOf { it.second },
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TasksUiState(),
        )

    val calendarUiState: StateFlow<CalendarUiState> = combine(
        rawDataFlow,
        selectedCalendarDay,
    ) { data, selectedDay ->
        val today = DateUtils.startOfDayMillis()
        val is24 = is24HourFormat
        val anchor = if (abs(selectedDay - today) > DateUtils.ONE_DAY_MILLIS * 10) selectedDay else today
        val dateStrip = (-3..6).map { offset ->
            val dayMillis = DateUtils.addDays(anchor, offset)
            val dom = DateUtils.dayOfMonth(dayMillis).toString()
            DisplayCalendarDay(
                dayMillis = dayMillis,
                dayLetter = DateUtils.dayOfWeekShortLetter(dayMillis),
                dayNumber = dom,
                testTag = "date_pill_$dom",
            )
        }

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

        val upcoming = data.events
            .filter { !it.isBreak && DateUtils.startOfDayMillis(it.dateMillis) > selectedDay }
            .sortedWith(compareBy({ it.dateMillis }, { it.startMinutes }))
            .take(6)

        val upcomingDisplay = upcoming.map { ev ->
            DisplayUpcomingEvent(
                event = ev,
                monthShort = DateUtils.monthShortName(ev.dateMillis),
                dayNumber = DateUtils.dayOfMonth(ev.dateMillis).toString(),
                startTimeText = DateUtils.formatMinutesOfDay(is24, ev.startMinutes),
            )
        }

        CalendarUiState(
            selectedDayMillis = selectedDay,
            selectedDateLabel = DateUtils.formatFullDate(selectedDay),
            dateStripDays = dateStrip,
            timelineItems = timelineSortable,
            eventCount = dayEvents.count { !it.isBreak } + dayTasks.size,
            breakCount = dayEvents.count { it.isBreak },
            focusCount = dayEvents.count { it.isFocusBlock },
            upcomingEvents = upcomingDisplay,
            firstUpcomingDayMillis = upcoming.firstOrNull()?.let { DateUtils.startOfDayMillis(it.dateMillis) },
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CalendarUiState(),
        )

    private val debouncedSearchQuery = _searchQuery
        .debounce(SwayMotion.SEARCH_DEBOUNCE_MS)
        .map { it.trim().lowercase() }
        .distinctUntilChanged()

    val searchUiState: StateFlow<SearchUiState> = combine(
        rawDataFlow,
        debouncedSearchQuery,
    ) { data, q ->
        val matchingNotes = if (q.isEmpty()) {
            data.notes.take(4).toList()
        } else {
            data.notes.filter {
                it.title.lowercase().contains(q) ||
                    it.body.lowercase().contains(q) ||
                    it.tag.lowercase().contains(q)
            }.toList()
        }
        val matchingTasks = if (q.isEmpty()) {
            data.tasks.take(4).toList()
        } else {
            data.tasks.filter {
                it.title.lowercase().contains(q) || it.tag.lowercase().contains(q)
            }.toList()
        }
        val matchingEvents = if (q.isEmpty()) {
            data.events.filter { !it.isBreak }.take(4)
        } else {
            data.events.filter {
                it.title.lowercase().contains(q) || it.notes.lowercase().contains(q)
            }
        }.map { ev -> DisplaySearchEvent(ev, DateUtils.formatShortDate(ev.dateMillis)) }

        SearchUiState(
            matchingNotes = matchingNotes,
            matchingTasks = matchingTasks,
            matchingEvents = matchingEvents,
        )
    }.flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState(),
        )

    fun findNoteById(id: Long): NoteEntity? = rawDataFlow.value.notes.firstOrNull { it.id == id }
    fun findTaskById(id: Long): TaskEntity? = rawDataFlow.value.tasks.firstOrNull { it.id == id }
    fun findEventById(id: Long): EventEntity? = rawDataFlow.value.events.firstOrNull { it.id == id }

    fun showComingSoon() {
        _eventsChannel.tryEmit(SnackbarMessage.Text("Coming soon"))
    }

    fun showMessage(msg: String) {
        _eventsChannel.tryEmit(SnackbarMessage.Text(msg))
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q.take(80)
    }

    fun selectCalendarDay(dayStartMillis: Long) {
        selectedCalendarDay.value = DateUtils.startOfDayMillis(dayStartMillis)
    }

    fun selectGoalPeriod(period: GoalPeriod) {
        selectedGoalPeriod.value = period
    }

    fun selectNoteFilter(filter: NoteFilter) {
        selectedNoteFilter.value = filter
        selectedNotebook.value = null
    }

    fun selectNotebook(notebook: String?) {
        selectedNotebook.value = notebook
    }

    fun selectTaskFilter(filter: TaskFilter) {
        selectedTaskFilter.value = filter
    }

    fun setSortOrder(order: SortOrder) {
        sortOrder.value = order
        showMessage("Sorted: ${order.label}")
    }

    fun completeOnboarding(name: String) {
        val cleaned = name.trim().take(40)
        if (cleaned.isEmpty()) {
            showMessage("Please enter your name")
            return
        }
        viewModelScope.launch {
            runCatching { repository.completeOnboarding(cleaned) }
                .onFailure { showMessage("Could not save profile") }
        }
    }

    fun updateUserName(name: String) {
        val cleaned = name.trim().take(40)
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.updateUserName(cleaned) }
                .onFailure { showMessage("Could not update name") }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            runCatching { repository.updateThemeMode(mode) }
                .onFailure { showMessage("Could not change theme") }
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            runCatching { repository.clearSampleData() }
                .onSuccess { showMessage("Sample data cleared") }
                .onFailure { showMessage("Could not clear sample data") }
        }
    }

    fun saveQuickIdea(idea: String) {
        val cleaned = idea.trim().take(200)
        if (cleaned.isEmpty()) {
            showMessage("Write an idea first")
            return
        }
        viewModelScope.launch {
            runCatching {
                val title = cleaned.lines().first().take(48)
                val note = NoteEntity(
                    title = title,
                    body = cleaned,
                    notebook = "Ideas",
                    tag = "Quick Idea",
                    colorKey = "lavender",
                )
                repository.saveNote(note)
            }.onSuccess {
                showMessage("Saved to Ideas")
            }.onFailure {
                showMessage("Could not save idea")
            }
        }
    }

    fun saveNote(note: NoteEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveNote(note) }
                .onSuccess {
                    onSaved()
                    showMessage("Note saved")
                }
                .onFailure { showMessage("Could not save note") }
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteNote(note) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Note deleted") {
                            viewModelScope.launch {
                                runCatching { repository.restoreNote(note) }
                            }
                        },
                    )
                }
                .onFailure { showMessage("Could not delete note") }
        }
    }

    fun saveTask(task: TaskEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveTask(task) }
                .onSuccess {
                    onSaved()
                    showMessage("Task saved")
                }
                .onFailure { showMessage("Could not save task") }
        }
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            runCatching { repository.toggleTaskDone(task) }
                .onFailure { showMessage("Could not update task") }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteTask(task) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Task deleted") {
                            viewModelScope.launch {
                                runCatching { repository.restoreTask(task) }
                            }
                        },
                    )
                }
                .onFailure { showMessage("Could not delete task") }
        }
    }

    fun saveEvent(event: EventEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveEvent(event) }
                .onSuccess {
                    onSaved()
                    showMessage("Event saved")
                }
                .onFailure { showMessage("Could not save event") }
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteEvent(event) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Event deleted") {
                            viewModelScope.launch {
                                runCatching { repository.restoreEvent(event) }
                            }
                        },
                    )
                }
                .onFailure { showMessage("Could not delete event") }
        }
    }

    fun saveGoal(goal: GoalEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveGoal(goal) }
                .onSuccess {
                    onSaved()
                    showMessage("Goal saved")
                }
                .onFailure { showMessage("Could not save goal") }
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteGoal(goal) }
                .onSuccess {
                    _eventsChannel.tryEmit(
                        SnackbarMessage.UndoDelete("Goal deleted") {
                            viewModelScope.launch {
                                runCatching { repository.restoreGoal(goal) }
                            }
                        },
                    )
                }
                .onFailure { showMessage("Could not delete goal") }
        }
    }

    fun logFocusMinutes(minutes: Int) {
        viewModelScope.launch {
            runCatching { repository.logFocusMinutes(minutes) }
                .onSuccess { showMessage("Added ${DateUtils.formatDuration(minutes)} focus time") }
                .onFailure { showMessage("Could not log focus time") }
        }
    }
}
