package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.GoalEntity
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.ui.components.SwayFab
import com.example.ui.components.SwayFloatingBottomNav
import com.example.ui.components.SwayTab
import com.example.ui.screens.AddFocusTimeSheet
import com.example.ui.screens.AllActivityScreen
import com.example.ui.screens.AllGoalsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.EventEditorScreen
import com.example.ui.screens.GoalEditorScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsSheet
import com.example.ui.screens.QuickCreateSheet
import com.example.ui.screens.SearchOverlayScreen
import com.example.ui.screens.SortOptionsSheet
import com.example.ui.screens.TaskEditorScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.rememberNavClickGuard

private sealed interface ActiveOverlay {
    data object Search : ActiveOverlay
    data object AllActivity : ActiveOverlay
    data object AllGoals : ActiveOverlay
    data class EditNote(val note: NoteEntity, val isNew: Boolean) : ActiveOverlay
    data class EditTask(val task: TaskEntity, val isNew: Boolean) : ActiveOverlay
    data class EditEvent(val event: EventEntity, val isNew: Boolean) : ActiveOverlay
    data class EditGoal(val goal: GoalEntity, val isNew: Boolean) : ActiveOverlay
}

private enum class ActiveSheet {
    PROFILE, QUICK_CREATE, SORT, FOCUS_TIME
}

private val FAB_TABS = setOf(SwayTab.NOTES, SwayTab.TASKS, SwayTab.CALENDAR)

private val ActiveOverlaySaver = listSaver<ActiveOverlay?, String>(
    save = { ov ->
        when (ov) {
            null -> emptyList()
            ActiveOverlay.Search -> listOf("search")
            ActiveOverlay.AllActivity -> listOf("all_activity")
            ActiveOverlay.AllGoals -> listOf("all_goals")
            is ActiveOverlay.EditNote -> listOf(
                "note",
                ov.isNew.toString(),
                ov.note.id.toString(),
                ov.note.title,
                ov.note.body,
                ov.note.notebook,
                ov.note.tag,
                ov.note.colorKey,
                ov.note.isPinned.toString(),
                ov.note.isShortcut.toString(),
                ov.note.isSample.toString(),
                ov.note.createdAt.toString(),
                ov.note.updatedAt.toString(),
            )
            is ActiveOverlay.EditTask -> listOf(
                "task",
                ov.isNew.toString(),
                ov.task.id.toString(),
                ov.task.title,
                ov.task.dueDateMillis?.toString().orEmpty(),
                ov.task.dueTimeMinutes?.toString().orEmpty(),
                ov.task.status,
                ov.task.tag,
                ov.task.colorKey,
                ov.task.completedAt?.toString().orEmpty(),
                ov.task.isSample.toString(),
                ov.task.createdAt.toString(),
                ov.task.updatedAt.toString(),
            )
            is ActiveOverlay.EditEvent -> listOf(
                "event",
                ov.isNew.toString(),
                ov.event.id.toString(),
                ov.event.title,
                ov.event.dateMillis.toString(),
                ov.event.startMinutes.toString(),
                ov.event.endMinutes.toString(),
                ov.event.isBreak.toString(),
                ov.event.isFocusBlock.toString(),
                ov.event.colorKey,
                ov.event.notes,
                ov.event.isSample.toString(),
                ov.event.createdAt.toString(),
                ov.event.updatedAt.toString(),
            )
            is ActiveOverlay.EditGoal -> listOf(
                "goal",
                ov.isNew.toString(),
                ov.goal.id.toString(),
                ov.goal.title,
                ov.goal.iconKey,
                ov.goal.colorKey,
                ov.goal.currentCount.toString(),
                ov.goal.targetCount.toString(),
                ov.goal.isSample.toString(),
                ov.goal.createdAt.toString(),
                ov.goal.updatedAt.toString(),
            )
        }
    },
    restore = { list ->
        when (list.firstOrNull()) {
            "search" -> ActiveOverlay.Search
            "all_activity" -> ActiveOverlay.AllActivity
            "all_goals" -> ActiveOverlay.AllGoals
            "note" -> if (list.size >= 13) {
                ActiveOverlay.EditNote(
                    note = NoteEntity(
                        id = list[2].toLongOrNull() ?: 0L,
                        title = list[3],
                        body = list[4],
                        notebook = list[5],
                        tag = list[6],
                        colorKey = list[7],
                        isPinned = list[8].toBooleanStrictOrNull() ?: false,
                        isShortcut = list[9].toBooleanStrictOrNull() ?: false,
                        isSample = list[10].toBooleanStrictOrNull() ?: false,
                        createdAt = list[11].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = list[12].toLongOrNull() ?: System.currentTimeMillis(),
                    ),
                    isNew = list[1].toBooleanStrictOrNull() ?: true,
                )
            } else null
            "task" -> if (list.size >= 13) {
                ActiveOverlay.EditTask(
                    task = TaskEntity(
                        id = list[2].toLongOrNull() ?: 0L,
                        title = list[3],
                        dueDateMillis = list[4].toLongOrNull(),
                        dueTimeMinutes = list[5].toIntOrNull(),
                        status = list[6],
                        tag = list[7],
                        colorKey = list[8],
                        completedAt = list[9].toLongOrNull(),
                        isSample = list[10].toBooleanStrictOrNull() ?: false,
                        createdAt = list[11].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = list[12].toLongOrNull() ?: System.currentTimeMillis(),
                    ),
                    isNew = list[1].toBooleanStrictOrNull() ?: true,
                )
            } else null
            "event" -> if (list.size >= 14) {
                ActiveOverlay.EditEvent(
                    event = EventEntity(
                        id = list[2].toLongOrNull() ?: 0L,
                        title = list[3],
                        dateMillis = list[4].toLongOrNull() ?: DateUtils.startOfDayMillis(),
                        startMinutes = list[5].toIntOrNull() ?: (10 * 60),
                        endMinutes = list[6].toIntOrNull() ?: (11 * 60),
                        isBreak = list[7].toBooleanStrictOrNull() ?: false,
                        isFocusBlock = list[8].toBooleanStrictOrNull() ?: false,
                        colorKey = list[9],
                        notes = list[10],
                        isSample = list[11].toBooleanStrictOrNull() ?: false,
                        createdAt = list[12].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = list[13].toLongOrNull() ?: System.currentTimeMillis(),
                    ),
                    isNew = list[1].toBooleanStrictOrNull() ?: true,
                )
            } else null
            "goal" -> if (list.size >= 11) {
                ActiveOverlay.EditGoal(
                    goal = GoalEntity(
                        id = list[2].toLongOrNull() ?: 0L,
                        title = list[3],
                        iconKey = list[4],
                        colorKey = list[5],
                        currentCount = list[6].toIntOrNull() ?: 0,
                        targetCount = list[7].toIntOrNull() ?: 10,
                        isSample = list[8].toBooleanStrictOrNull() ?: false,
                        createdAt = list[9].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = list[10].toLongOrNull() ?: System.currentTimeMillis(),
                    ),
                    isNew = list[1].toBooleanStrictOrNull() ?: true,
                )
            } else null
            else -> null
        }
    },
)

@Composable
fun SwayApp(
    viewModel: SwayViewModel = viewModel(),
    onDarkThemeChanged: (Boolean) -> Unit = {},
) {
    val chromeState by viewModel.chromeState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (chromeState.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(isDark) {
        onDarkThemeChanged(isDark)
    }

    SwayTheme(darkTheme = isDark) {
        val colors = SwayTheme.colors
        val snackbarHostState = remember { SnackbarHostState() }
        val navGuard = rememberNavClickGuard()
        val density = LocalDensity.current
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val imeInsets = WindowInsets.ime
        val imeVisible by remember(density) {
            derivedStateOf { imeInsets.getBottom(density) > 0 }
        }

        var selectedTabName by rememberSaveable { mutableStateOf(SwayTab.CREATE.name) }
        val selectedTab = remember(selectedTabName) { SwayTab.valueOf(selectedTabName) }
        var activeOverlay by rememberSaveable(stateSaver = ActiveOverlaySaver) { mutableStateOf(null) }
        var activeSheetName by rememberSaveable { mutableStateOf<String?>(null) }
        val activeSheet = remember(activeSheetName) {
            activeSheetName?.let { name -> ActiveSheet.entries.firstOrNull { it.name == name } }
        }
        val setActiveSheet: (ActiveSheet?) -> Unit = remember {
            { sheet -> activeSheetName = sheet?.name }
        }

        // Per-tab scroll positions preserved across tab switches
        val createListState = rememberLazyListState()
        val notesListState = rememberLazyListState()
        val goalsListState = rememberLazyListState()
        val tasksListState = rememberLazyListState()
        val calendarListState = rememberLazyListState()

        LaunchedEffect(viewModel) {
            viewModel.snackbarMessages.collect { msg ->
                snackbarHostState.currentSnackbarData?.dismiss()
                when (msg) {
                    is SnackbarMessage.Text -> snackbarHostState.showSnackbar(
                        message = msg.value,
                        duration = SnackbarDuration.Short,
                    )
                    is SnackbarMessage.UndoDelete -> {
                        val res = snackbarHostState.showSnackbar(
                            message = msg.label,
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short,
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            msg.onUndo()
                        }
                    }
                }
            }
        }

        // System back: hide keyboard -> close sheet -> close overlay -> return to Create tab
        BackHandler(enabled = imeVisible || activeSheet != null || activeOverlay != null || selectedTab != SwayTab.CREATE) {
            when {
                imeVisible -> {
                    focusManager.clearFocus()
                    keyboard?.hide()
                }
                activeSheet != null -> setActiveSheet(null)
                activeOverlay != null -> activeOverlay = null
                selectedTab != SwayTab.CREATE -> selectedTabName = SwayTab.CREATE.name
            }
        }

        val openNewNote = remember(navGuard) {
            { title: String, body: String, notebook: String, tag: String, colorKey: String ->
                navGuard.run {
                    activeOverlay = ActiveOverlay.EditNote(
                        note = NoteEntity(
                            title = title,
                            body = body,
                            notebook = notebook,
                            tag = tag,
                            colorKey = colorKey,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewTask = remember(navGuard, chromeState.todayStartMillis) {
            {
                navGuard.run {
                    activeOverlay = ActiveOverlay.EditTask(
                        task = TaskEntity(
                            title = "",
                            dueDateMillis = chromeState.todayStartMillis,
                            dueTimeMinutes = 10 * 60,
                            tag = "Medium",
                            colorKey = "lavender",
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewEvent = remember(navGuard, chromeState.selectedCalendarDayMillis) {
            {
                navGuard.run {
                    activeOverlay = ActiveOverlay.EditEvent(
                        event = EventEntity(
                            title = "",
                            dateMillis = chromeState.selectedCalendarDayMillis,
                            startMinutes = 10 * 60,
                            endMinutes = 11 * 60,
                            colorKey = "pink",
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewGoal = remember(navGuard) {
            {
                navGuard.run {
                    activeOverlay = ActiveOverlay.EditGoal(
                        goal = GoalEntity(
                            title = "",
                            iconKey = "school",
                            colorKey = "lavender",
                            currentCount = 0,
                            targetCount = 10,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openActivity = remember(navGuard, viewModel) {
            { entry: ActivityEntry ->
                navGuard.run {
                    when (entry.type) {
                        ActivityType.NOTE -> viewModel.findNoteById(entry.entityId)?.let {
                            activeOverlay = ActiveOverlay.EditNote(it, isNew = false)
                        }
                        ActivityType.TASK -> viewModel.findTaskById(entry.entityId)?.let {
                            activeOverlay = ActiveOverlay.EditTask(it, isNew = false)
                        }
                        ActivityType.EVENT -> viewModel.findEventById(entry.entityId)?.let {
                            activeOverlay = ActiveOverlay.EditEvent(it, isNew = false)
                        }
                    }
                }
            }
        }

        val openProfileSheet = remember(navGuard) { { navGuard.run { setActiveSheet(ActiveSheet.PROFILE) } } }
        val openSearchOverlay = remember(navGuard) { { navGuard.run { activeOverlay = ActiveOverlay.Search } } }
        val openSortSheet = remember(navGuard) { { navGuard.run { setActiveSheet(ActiveSheet.SORT) } } }
        val openFocusSheet = remember(navGuard) { { navGuard.run { setActiveSheet(ActiveSheet.FOCUS_TIME) } } }
        val openAllActivity = remember(navGuard) { { navGuard.run { activeOverlay = ActiveOverlay.AllActivity } } }
        val openAllGoals = remember(navGuard) { { navGuard.run { activeOverlay = ActiveOverlay.AllGoals } } }
        val showComingSoon = remember(viewModel) { { viewModel.showComingSoon() } }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .padding(
                            bottom = if (activeOverlay == null && chromeState.settings.hasCompletedOnboarding && !imeVisible) 88.dp else 16.dp,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = colors.navBg,
                        contentColor = Color.White,
                        actionColor = colors.brandPurple,
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
            ) {
            if (!chromeState.isReady) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface),
                )
            } else if (!chromeState.settings.hasCompletedOnboarding) {
                OnboardingScreen(
                    contentPadding = innerPadding,
                    imeVisible = imeVisible,
                    onComplete = viewModel::completeOnboarding,
                )
            } else {
                val reduceMotion = SwayTheme.reduceMotion
                Box(modifier = Modifier.fillMaxSize()) {
                    // Main 5-tab content (each tab collects only its own StateFlow slice)
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(SwayMotion.fadeSpec(reduceMotion, SwayMotion.TAB_TRANSITION_MS)) togetherWith
                                fadeOut(SwayMotion.fadeSpec(reduceMotion, SwayMotion.TAB_TRANSITION_MS))
                        },
                        label = "sway_tab_transition",
                    ) { tab ->
                        when (tab) {
                            SwayTab.CREATE -> {
                                val createState by viewModel.createUiState.collectAsStateWithLifecycle()
                                CreateScreen(
                                    uiState = createState,
                                    listState = createListState,
                                    onProfileClick = openProfileSheet,
                                    onSearchClick = openSearchOverlay,
                                    onNotificationsClick = showComingSoon,
                                    onNewNote = { openNewNote("", "", "Personal", "", "lavender") },
                                    onNewTask = openNewTask,
                                    onNewNotebookNote = { openNewNote("", "", "Work", "Notebook", "pink") },
                                    onNewEvent = openNewEvent,
                                    onComingSoon = showComingSoon,
                                    onSaveQuickIdea = viewModel::saveQuickIdea,
                                    onActivityClick = openActivity,
                                    onSeeAllActivity = openAllActivity,
                                    onTemplateClick = { t ->
                                        openNewNote(t.title, t.body, t.notebook, t.tag, t.colorKey)
                                    },
                                    contentPadding = innerPadding,
                                    imeVisible = imeVisible,
                                )
                            }

                            SwayTab.NOTES -> {
                                val notesState by viewModel.notesUiState.collectAsStateWithLifecycle()
                                NotesScreen(
                                    uiState = notesState,
                                    listState = notesListState,
                                    onProfileClick = openProfileSheet,
                                    onSearchClick = openSearchOverlay,
                                    onMoreClick = openSortSheet,
                                    onFilterClick = viewModel::selectNoteFilter,
                                    onNotebookClick = viewModel::selectNotebook,
                                    onNoteClick = { note -> navGuard.run { activeOverlay = ActiveOverlay.EditNote(note, isNew = false) } },
                                    onAddNote = { openNewNote("", "", "Personal", "", "lavender") },
                                    contentPadding = innerPadding,
                                )
                            }

                            SwayTab.GOALS -> {
                                val goalsState by viewModel.goalsUiState.collectAsStateWithLifecycle()
                                GoalsScreen(
                                    uiState = goalsState,
                                    listState = goalsListState,
                                    onProfileClick = openProfileSheet,
                                    onSearchClick = openSearchOverlay,
                                    onInviteClick = showComingSoon,
                                    onPeriodClick = viewModel::selectGoalPeriod,
                                    onGoalClick = { goal -> navGuard.run { activeOverlay = ActiveOverlay.EditGoal(goal, isNew = false) } },
                                    onSeeAllGoals = openAllGoals,
                                    onAddGoal = openNewGoal,
                                    onFocusCardClick = openFocusSheet,
                                    onDateJumpClick = { navGuard.run { selectedTabName = SwayTab.CALENDAR.name } },
                                    contentPadding = innerPadding,
                                )
                            }

                            SwayTab.TASKS -> {
                                val tasksState by viewModel.tasksUiState.collectAsStateWithLifecycle()
                                TasksScreen(
                                    uiState = tasksState,
                                    listState = tasksListState,
                                    onProfileClick = openProfileSheet,
                                    onSearchClick = openSearchOverlay,
                                    onMoreClick = openSortSheet,
                                    onFilterClick = viewModel::selectTaskFilter,
                                    onToggleDone = viewModel::toggleTaskDone,
                                    onTaskClick = { task -> navGuard.run { activeOverlay = ActiveOverlay.EditTask(task, isNew = false) } },
                                    onAddTask = openNewTask,
                                    contentPadding = innerPadding,
                                )
                            }

                            SwayTab.CALENDAR -> {
                                val calendarState by viewModel.calendarUiState.collectAsStateWithLifecycle()
                                CalendarScreen(
                                    uiState = calendarState,
                                    listState = calendarListState,
                                    onProfileClick = openProfileSheet,
                                    onMoreClick = openSortSheet,
                                    onSelectDay = viewModel::selectCalendarDay,
                                    onEventClick = { event -> navGuard.run { activeOverlay = ActiveOverlay.EditEvent(event, isNew = false) } },
                                    onTaskClick = { task -> navGuard.run { activeOverlay = ActiveOverlay.EditTask(task, isNew = false) } },
                                    onAddEvent = openNewEvent,
                                    contentPadding = innerPadding,
                                )
                            }
                        }
                    }

                    // Contextual FAB above bottom navigation (hidden while keyboard is open)
                    if (activeOverlay == null && !imeVisible && selectedTab in FAB_TABS) {
                        val (fabIcon, fabCd, fabAction) = when (selectedTab) {
                            SwayTab.NOTES -> Triple(
                                Icons.AutoMirrored.Rounded.NoteAdd,
                                stringResource(R.string.cd_add_note),
                                { openNewNote("", "", "Personal", "", "lavender") },
                            )
                            SwayTab.TASKS -> Triple(
                                Icons.Rounded.Add,
                                stringResource(R.string.cd_add_task),
                                openNewTask,
                            )
                            else -> Triple(
                                Icons.Rounded.Event,
                                stringResource(R.string.cd_add_event),
                                openNewEvent,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 600.dp)
                                .fillMaxSize()
                                .padding(
                                    end = 20.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 92.dp,
                                ),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            SwayFab(
                                icon = fabIcon,
                                contentDescription = fabCd,
                                rotated = activeSheet == ActiveSheet.QUICK_CREATE,
                                onClick = fabAction,
                            )
                        }
                    }

                    // Floating bottom navigation bar (hidden while keyboard is open)
                    if (activeOverlay == null && !imeVisible) {
                        SwayFloatingBottomNav(
                            selectedTab = selectedTab,
                            onTabClick = { tab ->
                                navGuard.run {
                                    if (tab == SwayTab.CREATE && selectedTab == SwayTab.CREATE) {
                                        setActiveSheet(ActiveSheet.QUICK_CREATE)
                                    } else {
                                        selectedTabName = tab.name
                                    }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = innerPadding.calculateBottomPadding() + 14.dp),
                        )
                    }

                    // Full-screen overlays: Editors, Search, See All Activity, See All Goals
                    val overlayPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding(),
                    )
                    when (val ov = activeOverlay) {
                        null -> Unit
                        ActiveOverlay.Search -> {
                            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                            val searchState by viewModel.searchUiState.collectAsStateWithLifecycle()
                            SearchOverlayScreen(
                                query = searchQuery,
                                searchState = searchState,
                                contentPadding = overlayPadding,
                                imeVisible = imeVisible,
                                onQueryChange = viewModel::updateSearchQuery,
                                onNoteClick = { note -> navGuard.run { activeOverlay = ActiveOverlay.EditNote(note, isNew = false) } },
                                onTaskClick = { task -> navGuard.run { activeOverlay = ActiveOverlay.EditTask(task, isNew = false) } },
                                onEventClick = { event -> navGuard.run { activeOverlay = ActiveOverlay.EditEvent(event, isNew = false) } },
                                onBack = { activeOverlay = null },
                            )
                        }
                        ActiveOverlay.AllActivity -> {
                            val activities by viewModel.allActivity.collectAsStateWithLifecycle()
                            AllActivityScreen(
                                activities = activities,
                                contentPadding = overlayPadding,
                                onItemClick = openActivity,
                                onBack = { activeOverlay = null },
                            )
                        }
                        ActiveOverlay.AllGoals -> {
                            val goals by viewModel.allGoals.collectAsStateWithLifecycle()
                            AllGoalsScreen(
                                goals = goals,
                                contentPadding = overlayPadding,
                                onGoalClick = { goal -> navGuard.run { activeOverlay = ActiveOverlay.EditGoal(goal, isNew = false) } },
                                onAddGoal = openNewGoal,
                                onBack = { activeOverlay = null },
                            )
                        }
                        is ActiveOverlay.EditNote -> NoteEditorScreen(
                            initialNote = ov.note,
                            isNew = ov.isNew,
                            contentPadding = overlayPadding,
                            imeVisible = imeVisible,
                            onSave = { note -> viewModel.saveNote(note) { activeOverlay = null } },
                            onDelete = { note ->
                                viewModel.deleteNote(note)
                                activeOverlay = null
                            },
                            onBack = { activeOverlay = null },
                        )
                        is ActiveOverlay.EditTask -> TaskEditorScreen(
                            initialTask = ov.task,
                            isNew = ov.isNew,
                            contentPadding = overlayPadding,
                            imeVisible = imeVisible,
                            onSave = { task -> viewModel.saveTask(task) { activeOverlay = null } },
                            onDelete = { task ->
                                viewModel.deleteTask(task)
                                activeOverlay = null
                            },
                            onBack = { activeOverlay = null },
                        )
                        is ActiveOverlay.EditEvent -> EventEditorScreen(
                            initialEvent = ov.event,
                            isNew = ov.isNew,
                            contentPadding = overlayPadding,
                            imeVisible = imeVisible,
                            onSave = { event ->
                                viewModel.saveEvent(event) {
                                    viewModel.selectCalendarDay(DateUtils.startOfDayMillis(event.dateMillis))
                                    activeOverlay = null
                                }
                            },
                            onDelete = { event ->
                                viewModel.deleteEvent(event)
                                activeOverlay = null
                            },
                            onBack = { activeOverlay = null },
                        )
                        is ActiveOverlay.EditGoal -> GoalEditorScreen(
                            initialGoal = ov.goal,
                            isNew = ov.isNew,
                            contentPadding = overlayPadding,
                            imeVisible = imeVisible,
                            onSave = { goal -> viewModel.saveGoal(goal) { activeOverlay = null } },
                            onDelete = { goal ->
                                viewModel.deleteGoal(goal)
                                activeOverlay = null
                            },
                            onBack = { activeOverlay = null },
                        )
                    }
                }
            }
            }
        }

        // Modal Bottom Sheets
        when (activeSheet) {
            null -> Unit
            ActiveSheet.PROFILE -> ProfileSettingsSheet(
                userName = chromeState.settings.userName,
                themeMode = chromeState.settings.themeMode,
                hasSampleData = chromeState.hasSampleData,
                onSaveName = viewModel::updateUserName,
                onThemeChange = viewModel::updateThemeMode,
                onClearSampleData = viewModel::clearSampleData,
                onDismiss = { setActiveSheet(null) },
            )
            ActiveSheet.QUICK_CREATE -> QuickCreateSheet(
                onCreateNote = { openNewNote("", "", "Personal", "", "lavender") },
                onCreateTask = openNewTask,
                onCreateEvent = openNewEvent,
                onCreateGoal = openNewGoal,
                onDismiss = { setActiveSheet(null) },
            )
            ActiveSheet.SORT -> SortOptionsSheet(
                current = chromeState.sortOrder,
                onSelect = viewModel::setSortOrder,
                onDismiss = { setActiveSheet(null) },
            )
            ActiveSheet.FOCUS_TIME -> AddFocusTimeSheet(
                onLogMinutes = viewModel::logFocusMinutes,
                onDismiss = { setActiveSheet(null) },
            )
        }
    }
}
