package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.GoalEntity
import com.example.data.NoteEntity
import com.example.data.PendingAvatarMode
import com.example.data.StartScreen
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.notifications.SwayAlarmScheduler
import com.example.ui.components.LocalSwayActionOverlay
import com.example.ui.components.LocalSwayAvatar
import com.example.ui.components.QuickActionMenuRequest
import com.example.ui.components.SelectionDomain
import com.example.ui.components.SwayActionOverlayController
import com.example.ui.components.SwayAvatarData
import com.example.ui.components.SwayBottomUndoToastHost
import com.example.ui.components.SwayDeleteConfirmDialog
import com.example.ui.components.SwayFab
import com.example.ui.components.SwayFloatingBottomNav
import com.example.ui.components.SwayQuickActionOverlay
import com.example.ui.components.SwaySelectionTopBar
import com.example.ui.components.SwayTab
import com.example.ui.components.SwayToastKind
import com.example.ui.components.SwayToastPayload
import com.example.ui.components.SwayTopToastHost
import com.example.ui.screens.AllActivityScreen
import com.example.ui.screens.AllGoalsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.EventEditorScreen
import com.example.ui.screens.FocusTimeSheet
import com.example.ui.screens.GoalDetailsScreen
import com.example.ui.screens.GoalEditorScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PhotoCropEditorScreen
import com.example.ui.screens.QuickCreateSheet
import com.example.ui.screens.SearchOverlayScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SortOptionsSheet
import com.example.ui.screens.TaskEditorScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.UpcomingEventsScreen
import com.example.ui.screens.UpcomingRemindersScreen
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.rememberNavClickGuard
import com.example.ui.theme.rememberSwayHaptics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private sealed interface ActiveOverlay {
    data object Search : ActiveOverlay
    data object AllActivity : ActiveOverlay
    data object AllGoals : ActiveOverlay
    data object UpcomingEvents : ActiveOverlay
    data object UpcomingReminders : ActiveOverlay
    data class GoalDetails(val goalId: Long) : ActiveOverlay
    data class EditNote(val note: NoteEntity, val isNew: Boolean) : ActiveOverlay
    data class EditTask(val task: TaskEntity, val isNew: Boolean) : ActiveOverlay
    data class EditEvent(val event: EventEntity, val isNew: Boolean) : ActiveOverlay
    data class EditGoal(val goal: GoalEntity, val isNew: Boolean) : ActiveOverlay
}

private enum class ActiveSheet {
    QUICK_CREATE, SORT_NOTES, SORT_TASKS, SORT_GOALS, SORT_CALENDAR, FOCUS_TIME
}

private sealed interface PendingDeleteAction {
    data class SingleNote(val note: NoteEntity) : PendingDeleteAction
    data class SingleTask(val task: TaskEntity) : PendingDeleteAction
    data class SingleEvent(val event: EventEntity) : PendingDeleteAction
    data class SingleGoal(val goal: GoalEntity) : PendingDeleteAction
    data class Bulk(val domain: SelectionDomain, val ids: Set<Long>) : PendingDeleteAction
}

private fun StartScreen.toSwayTab(): SwayTab = when (this) {
    StartScreen.CREATE -> SwayTab.CREATE
    StartScreen.NOTES -> SwayTab.NOTES
    StartScreen.GOALS -> SwayTab.GOALS
    StartScreen.TASKS -> SwayTab.TASKS
    StartScreen.CALENDAR -> SwayTab.CALENDAR
}

private val FAB_TABS = setOf(SwayTab.NOTES, SwayTab.GOALS, SwayTab.TASKS, SwayTab.CALENDAR)

@Composable
fun SwayApp(
    viewModel: SwayViewModel = viewModel(),
    deepLinkFlow: StateFlow<NotificationDeepLink?> = remember { MutableStateFlow(null) },
    onDeepLinkHandled: () -> Unit = {},
    onFirstContentReady: () -> Unit = {},
    onDarkThemeChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val chromeState by viewModel.chromeState.collectAsStateWithLifecycle()
    val createState by viewModel.createUiState.collectAsStateWithLifecycle()
    val isStartupTimedOut by viewModel.isStartupTimedOut.collectAsStateWithLifecycle()
    val showExactAlarmDialog by viewModel.showExactAlarmDialog.collectAsStateWithLifecycle()
    val deepLink by deepLinkFlow.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val isDark = when (chromeState.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    if ((chromeState.isReady && createState.isLoaded) || isStartupTimedOut) {
        SideEffect { onFirstContentReady() }
    }

    var inFirstTimePermissionFlow by rememberSaveable { mutableStateOf(false) }
    var showOnboardingExactAlarmDialog by rememberSaveable { mutableStateOf(false) }
    var awaitingOnboardingExactAlarmReturn by rememberSaveable { mutableStateOf(false) }
    var showNotifSettingsDialog by remember { mutableStateOf(false) }
    var awaitingNotifSettingsReturn by remember { mutableStateOf(false) }
    var showReminderExactAlarmDialog by remember { mutableStateOf(false) }
    var awaitingReminderExactAlarmReturn by remember { mutableStateOf(false) }
    var exactAlarmAskedThisOverlay by remember { mutableStateOf(false) }
    var pendingNotificationCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    var lastNotifGranted by remember { mutableStateOf(SwayAlarmScheduler.hasNotificationPermission(context)) }
    var lastExactGranted by remember { mutableStateOf(SwayAlarmScheduler.canScheduleExactAlarms(context)) }

    val openNotificationSettings: () -> Unit = remember(context) {
        {
            val launched = runCatching {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                }
                context.startActivity(intent)
            }.isSuccess
            if (!launched) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        },
                    )
                }
            }
        }
    }

    val openExactAlarmSettings: () -> Unit = remember(context) {
        {
            val launched = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    },
                )
            }.isSuccess
            if (!launched) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        },
                    )
                }
            }
        }
    }

    val finishFirstTimePermissionFlow: () -> Unit = remember(viewModel) {
        {
            showOnboardingExactAlarmDialog = false
            awaitingOnboardingExactAlarmReturn = false
            inFirstTimePermissionFlow = false
            viewModel.markPermissionFlowDone()
        }
    }

    val advanceFirstTimePermissionFlowToExactAlarm: () -> Unit = remember(context, finishFirstTimePermissionFlow) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !SwayAlarmScheduler.canScheduleExactAlarms(context)
            ) {
                showOnboardingExactAlarmDialog = true
            } else {
                finishFirstTimePermissionFlow()
            }
        }
    }

    val maybePromptExactAlarmForReminder: () -> Unit = remember(context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !SwayAlarmScheduler.canScheduleExactAlarms(context) &&
                !exactAlarmAskedThisOverlay
            ) {
                exactAlarmAskedThisOverlay = true
                showReminderExactAlarmDialog = true
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTodayIfNeeded()
                val nowNotif = SwayAlarmScheduler.hasNotificationPermission(context)
                val nowExact = SwayAlarmScheduler.canScheduleExactAlarms(context)
                if ((!lastNotifGranted && nowNotif) || (!lastExactGranted && nowExact)) {
                    viewModel.rescheduleAllReminders()
                }
                lastNotifGranted = nowNotif
                lastExactGranted = nowExact

                if (awaitingOnboardingExactAlarmReturn) {
                    finishFirstTimePermissionFlow()
                }
                if (awaitingNotifSettingsReturn) {
                    awaitingNotifSettingsReturn = false
                    val cb = pendingNotificationCallback
                    pendingNotificationCallback = null
                    if (nowNotif) {
                        cb?.invoke(true)
                        if (cb != null) maybePromptExactAlarmForReminder()
                    } else {
                        if (cb != null) viewModel.showMessage("Notifications are off. Reminder kept Off.")
                        cb?.invoke(false)
                    }
                }
                if (awaitingReminderExactAlarmReturn) {
                    awaitingReminderExactAlarmReturn = false
                    if (!nowExact) {
                        viewModel.showMessage("Exact alarms are off; reminders may be late.")
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isDark) {
        onDarkThemeChanged(isDark)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        lastNotifGranted = granted
        if (granted) {
            viewModel.rescheduleAllReminders()
        }
        if (inFirstTimePermissionFlow) {
            advanceFirstTimePermissionFlowToExactAlarm()
        } else {
            val cb = pendingNotificationCallback
            pendingNotificationCallback = null
            if (granted) {
                cb?.invoke(true)
                if (cb != null) maybePromptExactAlarmForReminder()
            } else {
                viewModel.showMessage(
                    if (cb != null) "Notifications are off. Reminder kept Off."
                    else "Notifications are off; reminders won't alert.",
                )
                cb?.invoke(false)
            }
        }
    }

    val requestNotificationPermission: ((Boolean) -> Unit) -> Unit = remember(
        context,
        notificationPermissionLauncher,
        chromeState.settings.notificationsPermissionAskedOnce,
        viewModel,
    ) {
        { onResult ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                SwayAlarmScheduler.hasNotificationPermission(context)
            ) {
                onResult(true)
                maybePromptExactAlarmForReminder()
            } else {
                val activity = context.findActivity()
                val canShowRationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
                val permanentlyDenied = chromeState.settings.notificationsPermissionAskedOnce && !canShowRationale
                if (permanentlyDenied) {
                    pendingNotificationCallback = onResult
                    showNotifSettingsDialog = true
                } else {
                    pendingNotificationCallback = onResult
                    viewModel.markNotificationsPermissionAsked()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    val startFirstTimeOnboarding: (String) -> Unit = remember(
        context,
        notificationPermissionLauncher,
        viewModel,
        advanceFirstTimePermissionFlowToExactAlarm,
    ) {
        { name ->
            val needNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !SwayAlarmScheduler.hasNotificationPermission(context)
            val needExact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !SwayAlarmScheduler.canScheduleExactAlarms(context)
            if (needNotif) {
                inFirstTimePermissionFlow = true
                viewModel.markNotificationsPermissionAsked()
                viewModel.completeOnboarding(name)
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (needExact) {
                inFirstTimePermissionFlow = true
                viewModel.completeOnboarding(name)
                advanceFirstTimePermissionFlowToExactAlarm()
            } else {
                viewModel.markPermissionFlowDone()
                viewModel.completeOnboarding(name)
            }
        }
    }

    SwayTheme(darkTheme = isDark) {
        val colors = SwayTheme.colors
        var topToast by remember { mutableStateOf<SwayToastPayload?>(null) }
        var bottomUndoToast by remember { mutableStateOf<SwayToastPayload?>(null) }
        val navGuard = rememberNavClickGuard()
        val density = LocalDensity.current
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val imeInsets = WindowInsets.ime
        val imeVisible by remember(density) {
            derivedStateOf { imeInsets.getBottom(density) > 0 }
        }

        var selectedTabName by rememberSaveable { mutableStateOf(SwayTab.CREATE.name) }
        var appliedInitialStartTab by rememberSaveable { mutableStateOf(false) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var pendingAvatarModeName by rememberSaveable { mutableStateOf(PendingAvatarMode.KEEP.name) }
        var pendingAvatarTempPath by rememberSaveable { mutableStateOf<String?>(null) }
        val pendingAvatarMode = remember(pendingAvatarModeName) {
            PendingAvatarMode.entries.firstOrNull { it.name == pendingAvatarModeName } ?: PendingAvatarMode.KEEP
        }
        var pendingCropPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }

        var notesSubRoute by remember { mutableStateOf<NotesSubRoute>(NotesSubRoute.Root) }
        var notesBackProgress by remember { mutableFloatStateOf(0f) }
        var settingsBackProgress by remember { mutableFloatStateOf(0f) }
        var overlayBackProgress by remember { mutableFloatStateOf(0f) }
        var overlayOrigin by remember { mutableStateOf<TransformOrigin?>(null) }
        var editorOpenedFromFab by remember { mutableStateOf(false) }

        var quickActionRequest by remember { mutableStateOf<QuickActionMenuRequest?>(null) }
        val actionOverlayController = remember {
            SwayActionOverlayController { req -> quickActionRequest = req }
        }
        var selectionDomain by remember { mutableStateOf<SelectionDomain?>(null) }
        var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
        var pendingDelete by remember { mutableStateOf<PendingDeleteAction?>(null) }
        val isSelecting = selectionDomain != null && selectedIds.isNotEmpty()
        val clearSelection: () -> Unit = remember {
            {
                selectionDomain = null
                selectedIds = emptySet()
            }
        }
        val startSelection: (SelectionDomain, Long) -> Unit = remember {
            { domain, id ->
                selectionDomain = domain
                selectedIds = setOf(id)
            }
        }
        val toggleSelection: (SelectionDomain, Long) -> Unit = remember {
            { domain, id ->
                if (selectionDomain != domain) {
                    selectionDomain = domain
                    selectedIds = setOf(id)
                } else {
                    val next = if (id in selectedIds) selectedIds - id else selectedIds + id
                    if (next.isEmpty()) {
                        selectionDomain = null
                        selectedIds = emptySet()
                    } else {
                        selectedIds = next
                    }
                }
            }
        }

        val swayHaptics = rememberSwayHaptics(chromeState.settings.hapticsEnabled)
        val pagerScope = rememberCoroutineScope()
        val reduceMotion = SwayTheme.reduceMotion
        val initialTab = remember { SwayTab.entries.firstOrNull { it.name == selectedTabName } ?: SwayTab.CREATE }
        val pagerState = rememberPagerState(
            initialPage = initialTab.ordinal,
            pageCount = { SwayTab.entries.size },
        )
        var lastHapticPage by remember { mutableStateOf(initialTab.ordinal) }

        LaunchedEffect(pagerState.settledPage, chromeState.isReady) {
            if (chromeState.isReady && pagerState.settledPage != lastHapticPage) {
                lastHapticPage = pagerState.settledPage
                quickActionRequest = null
                clearSelection()
                swayHaptics.medium()
            }
        }

        LaunchedEffect(chromeState.isReady, chromeState.settings.hasCompletedOnboarding) {
            if (!appliedInitialStartTab && chromeState.isReady) {
                if (chromeState.settings.hasCompletedOnboarding) {
                    val targetTab = chromeState.settings.startScreen.toSwayTab()
                    selectedTabName = targetTab.name
                    pagerState.scrollToPage(targetTab.ordinal)
                }
                appliedInitialStartTab = true
            }
        }

        LaunchedEffect(pagerState.targetPage) {
            val targetTab = SwayTab.entries[pagerState.targetPage]
            if (selectedTabName != targetTab.name) {
                selectedTabName = targetTab.name
            }
        }

        val animateToTab: (SwayTab) -> Unit = remember(pagerState, pagerScope, reduceMotion) {
            { tab ->
                selectedTabName = tab.name
                pagerScope.launch {
                    if (reduceMotion) {
                        pagerState.scrollToPage(tab.ordinal)
                    } else {
                        pagerState.animateScrollToPage(
                            page = tab.ordinal,
                            animationSpec = tween(durationMillis = SwayMotion.TAB_TRANSITION_MS, easing = FastOutSlowInEasing),
                        )
                    }
                }
            }
        }

        val selectedTab = SwayTab.entries[pagerState.targetPage]
        var activeOverlay by remember { mutableStateOf<ActiveOverlay?>(null) }
        LaunchedEffect(activeOverlay) {
            exactAlarmAskedThisOverlay = false
        }
        var activeSheetName by rememberSaveable { mutableStateOf<String?>(null) }
        val activeSheet = remember(activeSheetName) {
            activeSheetName?.let { name -> ActiveSheet.entries.firstOrNull { it.name == name } }
        }
        val setActiveSheet: (ActiveSheet?) -> Unit = remember {
            { sheet -> activeSheetName = sheet?.name }
        }

        // Handle notification deep links (task / event / goal / focus timer)
        LaunchedEffect(deepLink, chromeState.isReady, createState.isLoaded) {
            val link = deepLink ?: return@LaunchedEffect
            if (!chromeState.isReady || !createState.isLoaded) return@LaunchedEffect
            when (link.type) {
                SwayAlarmScheduler.TARGET_TASK -> viewModel.findTaskById(link.id)?.let {
                    animateToTab(SwayTab.TASKS)
                    activeOverlay = ActiveOverlay.EditTask(it, isNew = false)
                }
                SwayAlarmScheduler.TARGET_EVENT -> viewModel.findEventById(link.id)?.let {
                    animateToTab(SwayTab.CALENDAR)
                    viewModel.selectCalendarDay(DateUtils.startOfDayMillis(it.dateMillis))
                    activeOverlay = ActiveOverlay.EditEvent(it, isNew = false)
                }
                SwayAlarmScheduler.TARGET_GOAL -> viewModel.findGoalById(link.id)?.let {
                    animateToTab(SwayTab.GOALS)
                    activeOverlay = ActiveOverlay.GoalDetails(it.id)
                }
                SwayAlarmScheduler.TARGET_FOCUS -> {
                    animateToTab(SwayTab.GOALS)
                    setActiveSheet(ActiveSheet.FOCUS_TIME)
                }
            }
            onDeepLinkHandled()
        }

        val avatarData = remember(chromeState.settings.avatarPath, chromeState.settings.userName, chromeState.settings.initials) {
            SwayAvatarData(
                photoPath = chromeState.settings.avatarPath,
                initials = if (chromeState.settings.userName.isBlank()) "" else chromeState.settings.initials,
            )
        }

        val createListState = rememberLazyListState()
        val notesListState = rememberLazyListState()
        val goalsListState = rememberLazyListState()
        val tasksListState = rememberLazyListState()
        val calendarListState = rememberLazyListState()

        LaunchedEffect(viewModel) {
            viewModel.snackbarMessages.collect { msg ->
                when (msg) {
                    is SnackbarMessage.Info -> {
                        bottomUndoToast = null
                        topToast = SwayToastPayload(
                            kind = SwayToastKind.INFO,
                            message = msg.value,
                        )
                    }
                    is SnackbarMessage.Error -> {
                        bottomUndoToast = null
                        topToast = SwayToastPayload(
                            kind = SwayToastKind.ERROR,
                            message = msg.value,
                        )
                    }
                    is SnackbarMessage.UndoDelete -> {
                        topToast = null
                        bottomUndoToast = SwayToastPayload(
                            kind = SwayToastKind.UNDO,
                            message = msg.label,
                            actionLabel = "Undo",
                            onAction = msg.onUndo,
                        )
                    }
                }
            }
        }

        // Predictive back inside Notes sub-screens (smooth slight scale while swiping back).
        val insideNotesSub = selectedTab == SwayTab.NOTES &&
            notesSubRoute != NotesSubRoute.Root &&
            activeOverlay == null &&
            !showSettings &&
            activeSheet == null &&
            !imeVisible

        PredictiveBackHandler(enabled = insideNotesSub) { progress ->
            try {
                progress.collect { event ->
                    notesBackProgress = event.progress
                }
                notesBackProgress = 0f
                notesSubRoute = if (notesSubRoute is NotesSubRoute.TagNotes) {
                    NotesSubRoute.Tags
                } else {
                    NotesSubRoute.Root
                }
            } catch (_: CancellationException) {
                notesBackProgress = 0f
            }
        }

        // Predictive back inside Settings shrinks smoothly back toward the top-left avatar.
        val insideSettings = showSettings &&
            activeOverlay == null &&
            pendingCropPhotoUri == null &&
            activeSheet == null &&
            !imeVisible

        PredictiveBackHandler(enabled = insideSettings) { progress ->
            try {
                progress.collect { event ->
                    settingsBackProgress = event.progress
                }
                settingsBackProgress = 0f
                showSettings = false
            } catch (_: CancellationException) {
                settingsBackProgress = 0f
            }
        }

        // Predictive back for overlays opened from a tapped element (Search, Reminders, New Note/Task cards).
        val insideOriginOverlay = activeOverlay != null &&
            overlayOrigin != null &&
            (
                activeOverlay is ActiveOverlay.Search ||
                    activeOverlay is ActiveOverlay.UpcomingReminders ||
                    (activeOverlay as? ActiveOverlay.EditNote)?.isNew == true ||
                    (activeOverlay as? ActiveOverlay.EditTask)?.isNew == true
                ) &&
            pendingCropPhotoUri == null &&
            activeSheet == null &&
            !imeVisible

        PredictiveBackHandler(enabled = insideOriginOverlay) { progress ->
            try {
                progress.collect { event ->
                    overlayBackProgress = event.progress
                }
                overlayBackProgress = 0f
                activeOverlay = null
            } catch (_: CancellationException) {
                overlayBackProgress = 0f
            }
        }

        // System back exits multi-select mode cleanly before navigating away.
        BackHandler(
            enabled = isSelecting && quickActionRequest == null && pendingDelete == null && !imeVisible,
        ) {
            clearSelection()
        }

        // System back handler for everything else
        BackHandler(
            enabled = !insideNotesSub && !insideSettings && !insideOriginOverlay && !isSelecting && quickActionRequest == null && (imeVisible || activeSheet != null || activeOverlay != null || pendingCropPhotoUri != null || selectedTab != SwayTab.CREATE),
        ) {
            when {
                imeVisible -> {
                    focusManager.clearFocus()
                    keyboard?.hide()
                }
                pendingCropPhotoUri != null -> pendingCropPhotoUri = null
                activeSheet != null -> setActiveSheet(null)
                activeOverlay != null -> activeOverlay = null
                selectedTab != SwayTab.CREATE -> animateToTab(SwayTab.CREATE)
            }
        }

        val openNewNote = remember(navGuard) {
            { title: String, body: String, notebook: String, tag: String, colorKey: String ->
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    swayHaptics.soft()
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

        val openNewNoteFromCard = remember(navGuard) {
            { origin: TransformOrigin ->
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = origin
                    swayHaptics.soft()
                    activeOverlay = ActiveOverlay.EditNote(
                        note = NoteEntity(
                            title = "",
                            body = "",
                            notebook = "",
                            tag = "",
                            colorKey = "lavender",
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewNoteFromFab = remember(navGuard) {
            { notebook: String ->
                navGuard.run {
                    editorOpenedFromFab = true
                    overlayOrigin = null
                    activeOverlay = ActiveOverlay.EditNote(
                        note = NoteEntity(title = "", body = "", notebook = notebook, tag = "", colorKey = "lavender"),
                        isNew = true,
                    )
                }
            }
        }

        val openNewTask = remember(navGuard, chromeState.todayStartMillis) {
            {
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    swayHaptics.soft()
                    activeOverlay = ActiveOverlay.EditTask(
                        task = TaskEntity(
                            title = "",
                            dueDateMillis = chromeState.todayStartMillis,
                            dueTimeMinutes = null,
                            status = "",
                            tag = "",
                            colorKey = "lavender",
                            reminderOffsetMinutes = null,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewTaskFromCard = remember(navGuard, chromeState.todayStartMillis) {
            { origin: TransformOrigin ->
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = origin
                    swayHaptics.soft()
                    activeOverlay = ActiveOverlay.EditTask(
                        task = TaskEntity(
                            title = "",
                            dueDateMillis = chromeState.todayStartMillis,
                            dueTimeMinutes = null,
                            status = "",
                            tag = "",
                            colorKey = "lavender",
                            reminderOffsetMinutes = null,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewTaskFromFab = remember(navGuard, chromeState.todayStartMillis) {
            {
                navGuard.run {
                    editorOpenedFromFab = true
                    overlayOrigin = null
                    activeOverlay = ActiveOverlay.EditTask(
                        task = TaskEntity(
                            title = "",
                            dueDateMillis = chromeState.todayStartMillis,
                            dueTimeMinutes = null,
                            status = "",
                            tag = "",
                            colorKey = "lavender",
                            reminderOffsetMinutes = null,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewEvent = remember(navGuard, chromeState.selectedCalendarDayMillis) {
            {
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    swayHaptics.soft()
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

        val openNewEventFromFab = remember(navGuard, chromeState.selectedCalendarDayMillis) {
            {
                navGuard.run {
                    editorOpenedFromFab = true
                    overlayOrigin = null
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

        val openNewGoal = remember(navGuard, chromeState.todayStartMillis) {
            {
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    swayHaptics.soft()
                    activeOverlay = ActiveOverlay.EditGoal(
                        goal = GoalEntity(
                            title = "",
                            iconKey = "",
                            colorKey = "lavender",
                            type = "",
                            unit = "",
                            activityName = "",
                            activeDaysMask = 0,
                            isReminderEnabled = false,
                            currentCount = 0,
                            targetCount = 10,
                            targetAmount = 10.0,
                            startDateMillis = chromeState.todayStartMillis,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openNewGoalFromFab = remember(navGuard, chromeState.todayStartMillis) {
            {
                navGuard.run {
                    editorOpenedFromFab = true
                    overlayOrigin = null
                    activeOverlay = ActiveOverlay.EditGoal(
                        goal = GoalEntity(
                            title = "",
                            iconKey = "",
                            colorKey = "lavender",
                            type = "",
                            unit = "",
                            activityName = "",
                            activeDaysMask = 0,
                            isReminderEnabled = false,
                            currentCount = 0,
                            targetCount = 10,
                            targetAmount = 10.0,
                            startDateMillis = chromeState.todayStartMillis,
                        ),
                        isNew = true,
                    )
                }
            }
        }

        val openActivity = remember(navGuard, viewModel) {
            { entry: ActivityEntry ->
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    swayHaptics.soft()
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

        val openSettings = remember(navGuard) {
            {
                navGuard.run {
                    if (!showSettings) {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        swayHaptics.medium()
                        showSettings = true
                    }
                }
            }
        }
        val openSearchOverlay: (TransformOrigin) -> Unit = remember(navGuard) {
            { origin ->
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = origin
                    activeOverlay = ActiveOverlay.Search
                }
            }
        }
        val openFocusSheet = remember(navGuard) { { navGuard.run { setActiveSheet(ActiveSheet.FOCUS_TIME) } } }
        val openAllActivity = remember(navGuard) {
            {
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    activeOverlay = ActiveOverlay.AllActivity
                }
            }
        }
        val openAllGoals = remember(navGuard) {
            {
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    activeOverlay = ActiveOverlay.AllGoals
                }
            }
        }
        val openUpcomingEvents = remember(navGuard) {
            {
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = null
                    activeOverlay = ActiveOverlay.UpcomingEvents
                }
            }
        }
        val openReminders: (TransformOrigin) -> Unit = remember(navGuard) {
            { origin ->
                navGuard.run {
                    editorOpenedFromFab = false
                    overlayOrigin = origin
                    activeOverlay = ActiveOverlay.UpcomingReminders
                }
            }
        }
        val showComingSoon = remember(viewModel) { { viewModel.showComingSoon() } }

        val bottomChromeVisible = activeOverlay == null && !showSettings && pendingCropPhotoUri == null && chromeState.settings.hasCompletedOnboarding && !imeVisible && !isSelecting

        // Delete confirmation dialog (NO haptic on confirm inside dialog; single soft haptic already fired on Delete tap).
        pendingDelete?.let { action ->
            val (title, body, itemName) = when (action) {
                is PendingDeleteAction.SingleNote -> Triple("Delete this note?", "\"${action.note.title.ifBlank { "Untitled" }}\" will be deleted.", action.note.title)
                is PendingDeleteAction.SingleTask -> Triple("Delete this task?", "\"${action.task.title.ifBlank { "Untitled" }}\" will be deleted.", action.task.title)
                is PendingDeleteAction.SingleEvent -> Triple("Delete this event?", "\"${action.event.title.ifBlank { "Untitled" }}\" will be deleted.", action.event.title)
                is PendingDeleteAction.SingleGoal -> Triple("Delete this goal?", "\"${action.goal.title.ifBlank { "Untitled" }}\" will be deleted.", action.goal.title)
                is PendingDeleteAction.Bulk -> {
                    val count = action.ids.size
                    val t = if (count == 1) "Delete 1 item?" else "Delete $count items?"
                    Triple(t, "You can restore them from the Undo toast.", "$count items")
                }
            }
            SwayDeleteConfirmDialog(
                itemName = itemName,
                title = title,
                body = body,
                onConfirm = {
                    pendingDelete = null
                    when (action) {
                        is PendingDeleteAction.SingleNote -> viewModel.deleteNote(action.note)
                        is PendingDeleteAction.SingleTask -> viewModel.deleteTask(action.task)
                        is PendingDeleteAction.SingleEvent -> viewModel.deleteEvent(action.event)
                        is PendingDeleteAction.SingleGoal -> viewModel.deleteGoal(action.goal)
                        is PendingDeleteAction.Bulk -> {
                            clearSelection()
                            when (action.domain) {
                                SelectionDomain.NOTES -> viewModel.deleteNotes(action.ids)
                                SelectionDomain.TASKS -> viewModel.deleteTasks(action.ids)
                                SelectionDomain.GOALS -> viewModel.deleteGoals(action.ids)
                                SelectionDomain.CALENDAR -> viewModel.deleteEvents(action.ids)
                            }
                        }
                    }
                },
                onDismiss = { pendingDelete = null },
            )
        }

        if (showOnboardingExactAlarmDialog) {
            AlertDialog(
                onDismissRequest = finishFirstTimePermissionFlow,
                shape = RoundedCornerShape(24.dp),
                containerColor = colors.surfaceRaised,
                title = { Text("Alarms & reminders", style = SwayTextStyles.titleLg, color = colors.onSurface) },
                text = {
                    Text(
                        "Allow Alarms & reminders so Sway can trigger your reminders on time.",
                        style = SwayTextStyles.bodyMd,
                        color = colors.onSurfaceMuted,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showOnboardingExactAlarmDialog = false
                            awaitingOnboardingExactAlarmReturn = true
                            openExactAlarmSettings()
                        },
                    ) { Text("Allow", color = colors.primary, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(onClick = finishFirstTimePermissionFlow) {
                        Text("Not now", color = colors.onSurfaceMuted)
                    }
                },
            )
        }

        if (showNotifSettingsDialog) {
            AlertDialog(
                onDismissRequest = {
                    showNotifSettingsDialog = false
                    val cb = pendingNotificationCallback
                    pendingNotificationCallback = null
                    if (cb != null) viewModel.showMessage("Notifications are off. Reminder kept Off.")
                    cb?.invoke(false)
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = colors.surfaceRaised,
                title = { Text("Notifications are off", style = SwayTextStyles.titleLg, color = colors.onSurface) },
                text = {
                    Text(
                        "Enable notifications in Settings to get reminders from Sway.",
                        style = SwayTextStyles.bodyMd,
                        color = colors.onSurfaceMuted,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showNotifSettingsDialog = false
                            awaitingNotifSettingsReturn = true
                            openNotificationSettings()
                        },
                    ) { Text("Open settings", color = colors.primary, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showNotifSettingsDialog = false
                            val cb = pendingNotificationCallback
                            pendingNotificationCallback = null
                            if (cb != null) viewModel.showMessage("Notifications are off. Reminder kept Off.")
                            cb?.invoke(false)
                        },
                    ) { Text("Not now", color = colors.onSurfaceMuted) }
                },
            )
        }

        if (showReminderExactAlarmDialog || showExactAlarmDialog) {
            AlertDialog(
                onDismissRequest = {
                    showReminderExactAlarmDialog = false
                    viewModel.dismissExactAlarmDialog()
                    viewModel.showMessage("Exact alarms are off; reminders may be late.")
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = colors.surfaceRaised,
                title = { Text("Alarms & reminders", style = SwayTextStyles.titleLg, color = colors.onSurface) },
                text = {
                    Text(
                        "Allow Alarms & reminders in Settings so your reminders arrive on time.",
                        style = SwayTextStyles.bodyMd,
                        color = colors.onSurfaceMuted,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showReminderExactAlarmDialog = false
                            viewModel.dismissExactAlarmDialog()
                            awaitingReminderExactAlarmReturn = true
                            openExactAlarmSettings()
                        },
                    ) { Text("Open settings", color = colors.primary, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showReminderExactAlarmDialog = false
                            viewModel.dismissExactAlarmDialog()
                            viewModel.showMessage("Exact alarms are off; reminders may be late.")
                        },
                    ) { Text("Not now", color = colors.onSurfaceMuted) }
                },
            )
        }

        val systemBarsPadding = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()

        CompositionLocalProvider(
            LocalSwayAvatar provides avatarData,
            LocalSwayHaptics provides swayHaptics,
            LocalSwayActionOverlay provides actionOverlayController,
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true },
                containerColor = colors.surface,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding),
                ) {
                    val createReadyForHome = createState.isLoaded &&
                        (chromeState.settings.userName.isBlank() || createState.userName == chromeState.settings.userName.trim())
                    if (!chromeState.isReady) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(colors.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = if (colors.isDark) colors.brandPurple else colors.primary,
                                    strokeWidth = 3.dp,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.loading_placeholder),
                                    style = SwayTextStyles.bodyMd,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }
                    } else if (!chromeState.settings.hasCompletedOnboarding || !createReadyForHome || inFirstTimePermissionFlow) {
                        OnboardingScreen(
                            systemBarsPadding = systemBarsPadding,
                            imeVisible = imeVisible,
                            onComplete = startFirstTimeOnboarding,
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Disable tab swiping when inside a Notes sub-screen, selecting, quick menu, or any overlay/sheet.
                            val allowTabSwipe = activeOverlay == null &&
                                !showSettings &&
                                activeSheet == null &&
                                pendingCropPhotoUri == null &&
                                !imeVisible &&
                                !isSelecting &&
                                quickActionRequest == null &&
                                !(selectedTab == SwayTab.NOTES && notesSubRoute != NotesSubRoute.Root)

                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 4,
                                userScrollEnabled = allowTabSwipe,
                                key = { page -> SwayTab.entries[page].route },
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                when (SwayTab.entries[page]) {
                                    SwayTab.CREATE -> {
                                        CreateScreen(
                                            uiState = createState,
                                            listState = createListState,
                                            onProfileClick = openSettings,
                                            onSearchClick = openSearchOverlay,
                                            onNotificationsClick = openReminders,
                                            onNewNote = openNewNoteFromCard,
                                            onNewTask = openNewTaskFromCard,
                                            onNewNotebookNote = { openNewNote("", "", "", "", "lavender") },
                                            onNewEvent = openNewEvent,
                                            onComingSoon = showComingSoon,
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
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    val s = 1f - (notesBackProgress * 0.04f)
                                                    scaleX = s
                                                    scaleY = s
                                                },
                                        ) {
                                            NotesScreen(
                                                uiState = notesState,
                                                subRoute = notesSubRoute,
                                                listState = notesListState,
                                                onProfileClick = openSettings,
                                                onSearchClick = openSearchOverlay,
                                                onMoreClick = { navGuard.run { setActiveSheet(ActiveSheet.SORT_NOTES) } },
                                                onOpenSubRoute = { route -> notesSubRoute = route },
                                                onSharedClick = showComingSoon,
                                                onNoteClick = { note -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditNote(note, isNew = false) } },
                                                onTogglePin = viewModel::toggleNotePinned,
                                                onRequestDeleteNote = { note -> pendingDelete = PendingDeleteAction.SingleNote(note) },
                                                selectionMode = selectionDomain == SelectionDomain.NOTES && isSelecting,
                                                selectedNoteIds = if (selectionDomain == SelectionDomain.NOTES) selectedIds else emptySet(),
                                                onStartSelect = { id -> startSelection(SelectionDomain.NOTES, id) },
                                                onToggleSelect = { id -> toggleSelection(SelectionDomain.NOTES, id) },
                                                onAddNote = { preselectNb -> openNewNote("", "", preselectNb, "", "lavender") },
                                                onRenameNotebook = viewModel::renameNotebook,
                                                onDeleteNotebook = viewModel::deleteNotebook,
                                                contentPadding = innerPadding,
                                            )
                                        }
                                    }

                                    SwayTab.GOALS -> {
                                        val goalsState by viewModel.goalsUiState.collectAsStateWithLifecycle()
                                        GoalsScreen(
                                            uiState = goalsState,
                                            listState = goalsListState,
                                            onProfileClick = openSettings,
                                            onSearchClick = openSearchOverlay,
                                            onMoreClick = { navGuard.run { setActiveSheet(ActiveSheet.SORT_GOALS) } },
                                            onPeriodClick = viewModel::selectGoalPeriod,
                                            onGoalClick = { summary -> navGuard.run { activeOverlay = ActiveOverlay.GoalDetails(summary.goal.id) } },
                                            onQuickLog = { summary ->
                                                val willComplete = !summary.isComplete &&
                                                    (
                                                        summary.goal.goalType == com.example.data.GoalType.HABIT && summary.goal.isYesNo ||
                                                            summary.currentValue + 1.0 >= summary.targetValue
                                                        )
                                                if (willComplete) swayHaptics.hard() else swayHaptics.soft()
                                                viewModel.quickLogGoal(summary)
                                            },
                                            onTogglePin = { summary -> viewModel.toggleGoalPinned(summary.goal) },
                                            onRequestDeleteGoal = { summary -> pendingDelete = PendingDeleteAction.SingleGoal(summary.goal) },
                                            selectionMode = selectionDomain == SelectionDomain.GOALS && isSelecting,
                                            selectedGoalIds = if (selectionDomain == SelectionDomain.GOALS) selectedIds else emptySet(),
                                            onStartSelect = { id -> startSelection(SelectionDomain.GOALS, id) },
                                            onToggleSelect = { id -> toggleSelection(SelectionDomain.GOALS, id) },
                                            onSeeAllGoals = openAllGoals,
                                            onAddGoal = openNewGoal,
                                            onFocusCardClick = openFocusSheet,
                                            onActivityDateChange = viewModel::selectGoalActivityDate,
                                            contentPadding = innerPadding,
                                        )
                                    }

                                    SwayTab.TASKS -> {
                                        val tasksState by viewModel.tasksUiState.collectAsStateWithLifecycle()
                                        TasksScreen(
                                            uiState = tasksState,
                                            listState = tasksListState,
                                            onProfileClick = openSettings,
                                            onSearchClick = openSearchOverlay,
                                            onMoreClick = { navGuard.run { setActiveSheet(ActiveSheet.SORT_TASKS) } },
                                            onFilterClick = viewModel::selectTaskFilterKey,
                                            onShiftWeek = viewModel::shiftTasksWeek,
                                            onToggleDone = viewModel::toggleTaskDone,
                                            onTaskClick = { task -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditTask(task, isNew = false) } },
                                            onTogglePin = viewModel::toggleTaskPinned,
                                            onRequestDeleteTask = { task -> pendingDelete = PendingDeleteAction.SingleTask(task) },
                                            selectionMode = selectionDomain == SelectionDomain.TASKS && isSelecting,
                                            selectedTaskIds = if (selectionDomain == SelectionDomain.TASKS) selectedIds else emptySet(),
                                            onStartSelect = { id -> startSelection(SelectionDomain.TASKS, id) },
                                            onToggleSelect = { id -> toggleSelection(SelectionDomain.TASKS, id) },
                                            onAddTask = openNewTask,
                                            contentPadding = innerPadding,
                                        )
                                    }

                                    SwayTab.CALENDAR -> {
                                        val calendarState by viewModel.calendarUiState.collectAsStateWithLifecycle()
                                        CalendarScreen(
                                            uiState = calendarState,
                                            listState = calendarListState,
                                            onProfileClick = openSettings,
                                            onMoreClick = { navGuard.run { setActiveSheet(ActiveSheet.SORT_CALENDAR) } },
                                            onSelectDay = viewModel::selectCalendarDay,
                                            onEventClick = { event -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditEvent(event, isNew = false) } },
                                            onTaskClick = { task -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditTask(task, isNew = false) } },
                                            onRequestDeleteEvent = { event -> pendingDelete = PendingDeleteAction.SingleEvent(event) },
                                            selectionMode = selectionDomain == SelectionDomain.CALENDAR && isSelecting,
                                            selectedEventIds = if (selectionDomain == SelectionDomain.CALENDAR) selectedIds else emptySet(),
                                            onStartSelect = { id -> startSelection(SelectionDomain.CALENDAR, id) },
                                            onToggleSelect = { id -> toggleSelection(SelectionDomain.CALENDAR, id) },
                                            onSeeAllUpcoming = openUpcomingEvents,
                                            onAddEvent = openNewEvent,
                                            contentPadding = innerPadding,
                                        )
                                    }
                                }
                            }

                            // Contextual FAB above bottom navigation (hidden inside Tags list and during multi-select)
                            val showFab = activeOverlay == null &&
                                !showSettings &&
                                pendingCropPhotoUri == null &&
                                !imeVisible &&
                                !isSelecting &&
                                selectedTab in FAB_TABS &&
                                !(selectedTab == SwayTab.NOTES && notesSubRoute == NotesSubRoute.Tags)

                            if (showFab) {
                                val activeNotesNb = (notesSubRoute as? NotesSubRoute.Notebook)?.name ?: ""
                                val (fabIcon, fabCd, fabAction) = when (selectedTab) {
                                    SwayTab.NOTES -> Triple(
                                        Icons.AutoMirrored.Rounded.NoteAdd,
                                        stringResource(R.string.cd_add_note),
                                        { openNewNoteFromFab(activeNotesNb) },
                                    )
                                    SwayTab.GOALS -> Triple(
                                        Icons.Rounded.Add,
                                        stringResource(R.string.cd_add_goal),
                                        openNewGoalFromFab,
                                    )
                                    SwayTab.TASKS -> Triple(
                                        Icons.Rounded.Add,
                                        stringResource(R.string.cd_add_task),
                                        openNewTaskFromFab,
                                    )
                                    else -> Triple(
                                        Icons.Rounded.Event,
                                        stringResource(R.string.cd_add_event),
                                        openNewEventFromFab,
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

                            // Floating bottom navigation bar with real-time liquid bubble following the pager!
                            if (activeOverlay == null && !showSettings && pendingCropPhotoUri == null && !imeVisible && !isSelecting) {
                                SwayFloatingBottomNav(
                                    selectedTab = selectedTab,
                                    pagerPositionProvider = {
                                        pagerState.currentPage + pagerState.currentPageOffsetFraction
                                    },
                                    isPagerDragging = pagerState.isScrollInProgress,
                                    onTabClick = { tab ->
                                        when {
                                            tab == SwayTab.CREATE && selectedTab == SwayTab.CREATE -> {
                                                swayHaptics.soft()
                                                navGuard.run { setActiveSheet(ActiveSheet.QUICK_CREATE) }
                                            }
                                            tab == SwayTab.NOTES && selectedTab == SwayTab.NOTES && notesSubRoute != NotesSubRoute.Root -> {
                                                swayHaptics.soft()
                                                notesSubRoute = NotesSubRoute.Root
                                            }
                                            else -> animateToTab(tab)
                                        }
                                    },
                                    onTabDragSelect = animateToTab,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = innerPadding.calculateBottomPadding() + 14.dp),
                                )
                            }

                            val overlayPadding = PaddingValues(
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding(),
                            )

                            val scaleSpec = SwayMotion.screenScaleSpec(reduceMotion)
                            val fadeSpec = SwayMotion.fadeSpec<Float>(reduceMotion, SwayMotion.SCREEN_TRANSITION_MS)
                            val avatarOrigin = TransformOrigin(0.14f, 0.08f)

                            // Settings opens from the top-left avatar and shrinks smoothly back to it with predictive back.
                            AnimatedVisibility(
                                visible = showSettings && activeOverlay == null && pendingCropPhotoUri == null,
                                enter = scaleIn(
                                    initialScale = 0.88f,
                                    transformOrigin = avatarOrigin,
                                    animationSpec = scaleSpec,
                                ) + fadeIn(animationSpec = fadeSpec),
                                exit = scaleOut(
                                    targetScale = 0.88f,
                                    transformOrigin = avatarOrigin,
                                    animationSpec = scaleSpec,
                                ) + fadeOut(animationSpec = fadeSpec),
                            ) {
                                val pendingBackup by viewModel.pendingBackup.collectAsStateWithLifecycle()
                                val isSettingsBusy by viewModel.isSettingsBusy.collectAsStateWithLifecycle()
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val s = 1f - settingsBackProgress * 0.10f
                                            scaleX = s
                                            scaleY = s
                                            transformOrigin = avatarOrigin
                                            alpha = 1f - settingsBackProgress * 0.18f
                                        },
                                ) {
                                    SettingsScreen(
                                        settings = chromeState.settings,
                                        effectiveIs24Hour = chromeState.effectiveIs24Hour,
                                        isBusy = isSettingsBusy,
                                        pendingBackup = pendingBackup,
                                        contentPadding = overlayPadding,
                                        imeVisible = imeVisible,
                                        pendingAvatarMode = pendingAvatarMode,
                                        pendingAvatarTempPath = pendingAvatarTempPath,
                                        onSaveProfile = { name, desc, tempPath, removeAvatar, onSuccess ->
                                            viewModel.saveProfile(name, desc, tempPath, removeAvatar, onSuccess)
                                        },
                                        onStagePhotoUri = { uri -> pendingCropPhotoUri = uri.toString() },
                                        onStageRemovePhoto = {
                                            if (!pendingAvatarTempPath.isNullOrBlank()) {
                                                viewModel.discardTempAvatar(pendingAvatarTempPath)
                                                pendingAvatarTempPath = null
                                            }
                                            pendingAvatarModeName = PendingAvatarMode.REMOVE.name
                                        },
                                        onClearPendingPhoto = {
                                            if (!pendingAvatarTempPath.isNullOrBlank()) {
                                                viewModel.discardTempAvatar(pendingAvatarTempPath)
                                                pendingAvatarTempPath = null
                                            }
                                            pendingAvatarModeName = PendingAvatarMode.KEEP.name
                                        },
                                        onThemeChange = viewModel::updateThemeMode,
                                        onWeekStartChange = viewModel::updateWeekStartDay,
                                        onTimeFormatChange = viewModel::updateTimeFormatMode,
                                        onStartScreenChange = viewModel::updateStartScreen,
                                        onHapticsChange = viewModel::updateHapticsEnabled,
                                        onExportBackup = viewModel::exportBackupToUri,
                                        onImportBackupFile = viewModel::loadAndValidateBackup,
                                        onConfirmImportBackup = { viewModel.confirmImportBackup() },
                                        onDismissPendingBackup = viewModel::dismissPendingBackup,
                                        onDeleteAllData = {
                                            viewModel.deleteAllData {
                                                pendingAvatarTempPath = null
                                                pendingAvatarModeName = PendingAvatarMode.KEEP.name
                                                pendingCropPhotoUri = null
                                                notesSubRoute = NotesSubRoute.Root
                                                showSettings = false
                                                activeOverlay = null
                                                setActiveSheet(null)
                                                selectedTabName = SwayTab.CREATE.name
                                                appliedInitialStartTab = false
                                            }
                                        },
                                        onBack = { showSettings = false },
                                    )
                                }
                            }

                            // Unified 280ms transition family expanding from the exact tapped element bounds
                            // (search icon, bell icon, New Note/Task cards, or FAB) and shrinking back into it.
                            // SizeTransform is disabled (.using(null)) so AnimatedContent never grows from 0x0 at TopStart.
                            val fabOrigin = TransformOrigin(0.88f, 0.86f)
                            AnimatedContent(
                                targetState = activeOverlay,
                                contentAlignment = Alignment.Center,
                                transitionSpec = {
                                    val candidate = targetState ?: initialState
                                    val explicitOrigin = overlayOrigin
                                    val useFabOrigin = explicitOrigin == null && editorOpenedFromFab && (
                                        candidate is ActiveOverlay.EditNote ||
                                            candidate is ActiveOverlay.EditTask ||
                                            candidate is ActiveOverlay.EditEvent ||
                                            candidate is ActiveOverlay.EditGoal
                                        )
                                    val origin = explicitOrigin ?: if (useFabOrigin) fabOrigin else TransformOrigin.Center
                                    val hasElementOrigin = explicitOrigin != null || useFabOrigin
                                    val enter = scaleIn(
                                        initialScale = if (hasElementOrigin) 0.82f else 0.94f,
                                        transformOrigin = origin,
                                        animationSpec = scaleSpec,
                                    ) + fadeIn(animationSpec = fadeSpec)
                                    val exit = scaleOut(
                                        targetScale = if (hasElementOrigin) 0.82f else 0.96f,
                                        transformOrigin = origin,
                                        animationSpec = scaleSpec,
                                    ) + fadeOut(animationSpec = fadeSpec)
                                    (enter togetherWith exit).using(null)
                                },
                                label = "overlay_transition",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val bp = overlayBackProgress
                                        val origin = overlayOrigin
                                        if (bp > 0f && origin != null) {
                                            val s = 1f - bp * 0.12f
                                            scaleX = s
                                            scaleY = s
                                            transformOrigin = origin
                                            alpha = 1f - bp * 0.20f
                                        }
                                    },
                            ) { ov ->
                                when (ov) {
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
                                        onFilterChange = viewModel::updateSearchFilter,
                                        onNoteClick = { note -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditNote(note, isNew = false) } },
                                        onTaskClick = { task -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditTask(task, isNew = false) } },
                                        onEventClick = { event -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.EditEvent(event, isNew = false) } },
                                        onGoalClick = { goal -> navGuard.run { overlayOrigin = null; activeOverlay = ActiveOverlay.GoalDetails(goal.id) } },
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
                                    val goalsState by viewModel.goalsUiState.collectAsStateWithLifecycle()
                                    AllGoalsScreen(
                                        goals = goalsState.allGoalSummaries,
                                        contentPadding = overlayPadding,
                                        onGoalClick = { summary -> navGuard.run { activeOverlay = ActiveOverlay.GoalDetails(summary.goal.id) } },
                                        onQuickLog = { summary ->
                                            val willComplete = !summary.isComplete &&
                                                (
                                                    summary.goal.goalType == com.example.data.GoalType.HABIT && summary.goal.isYesNo ||
                                                        summary.currentValue + 1.0 >= summary.targetValue
                                                    )
                                            if (willComplete) swayHaptics.hard() else swayHaptics.soft()
                                            viewModel.quickLogGoal(summary)
                                        },
                                        onTogglePin = { summary -> viewModel.toggleGoalPinned(summary.goal) },
                                        onRequestDeleteGoal = { summary -> pendingDelete = PendingDeleteAction.SingleGoal(summary.goal) },
                                        selectionMode = selectionDomain == SelectionDomain.GOALS && isSelecting,
                                        selectedGoalIds = if (selectionDomain == SelectionDomain.GOALS) selectedIds else emptySet(),
                                        onStartSelect = { id -> startSelection(SelectionDomain.GOALS, id) },
                                        onToggleSelect = { id -> toggleSelection(SelectionDomain.GOALS, id) },
                                        onAddGoal = openNewGoal,
                                        onBack = { clearSelection(); activeOverlay = null },
                                    )
                                }
                                ActiveOverlay.UpcomingEvents -> {
                                    val calendarState by viewModel.calendarUiState.collectAsStateWithLifecycle()
                                    UpcomingEventsScreen(
                                        events = calendarState.allUpcomingEvents,
                                        contentPadding = overlayPadding,
                                        onEventClick = { ev -> navGuard.run { activeOverlay = ActiveOverlay.EditEvent(ev, isNew = false) } },
                                        onRequestDeleteEvent = { ev -> pendingDelete = PendingDeleteAction.SingleEvent(ev) },
                                        selectionMode = selectionDomain == SelectionDomain.CALENDAR && isSelecting,
                                        selectedEventIds = if (selectionDomain == SelectionDomain.CALENDAR) selectedIds else emptySet(),
                                        onStartSelect = { id -> startSelection(SelectionDomain.CALENDAR, id) },
                                        onToggleSelect = { id -> toggleSelection(SelectionDomain.CALENDAR, id) },
                                        onAddEvent = openNewEvent,
                                        onBack = { clearSelection(); activeOverlay = null },
                                    )
                                }
                                ActiveOverlay.UpcomingReminders -> {
                                    val reminders by viewModel.upcomingReminders.collectAsStateWithLifecycle()
                                    UpcomingRemindersScreen(
                                        reminders = reminders,
                                        contentPadding = overlayPadding,
                                        onItemClick = { item ->
                                            overlayOrigin = null
                                            when (item.type) {
                                                SwayAlarmScheduler.TARGET_TASK -> viewModel.findTaskById(item.entityId)?.let {
                                                    activeOverlay = ActiveOverlay.EditTask(it, isNew = false)
                                                }
                                                SwayAlarmScheduler.TARGET_EVENT -> viewModel.findEventById(item.entityId)?.let {
                                                    activeOverlay = ActiveOverlay.EditEvent(it, isNew = false)
                                                }
                                                SwayAlarmScheduler.TARGET_GOAL -> viewModel.findGoalById(item.entityId)?.let {
                                                    activeOverlay = ActiveOverlay.GoalDetails(it.id)
                                                }
                                            }
                                        },
                                        onTurnOffReminder = viewModel::turnOffReminder,
                                        onBack = { activeOverlay = null },
                                    )
                                }
                                is ActiveOverlay.GoalDetails -> {
                                    val goalsState by viewModel.goalsUiState.collectAsStateWithLifecycle()
                                    val summary = goalsState.allGoalSummaries.firstOrNull { it.goal.id == ov.goalId }
                                    if (summary != null) {
                                        GoalDetailsScreen(
                                            summary = summary,
                                            contentPadding = overlayPadding,
                                            onEditGoal = {
                                                activeOverlay = ActiveOverlay.EditGoal(summary.goal, isNew = false)
                                            },
                                            onAddLog = { amt, note -> viewModel.addGoalLog(summary.goal.id, amt, note) },
                                            onDeleteLog = { log ->
                                                viewModel.deleteGoalLog(log)
                                            },
                                            onAddMilestone = { title -> viewModel.addMilestone(summary.goal.id, title) },
                                            onToggleMilestone = viewModel::toggleMilestone,
                                            onDeleteMilestone = { m ->
                                                viewModel.deleteMilestone(m)
                                            },
                                            onSwapMilestones = viewModel::swapMilestones,
                                            onBack = { activeOverlay = null },
                                        )
                                    } else {
                                        activeOverlay = null
                                    }
                                }
                                is ActiveOverlay.EditNote -> NoteEditorScreen(
                                    initialNote = ov.note,
                                    isNew = ov.isNew,
                                    customOptions = chromeState.customOptions,
                                    contentPadding = overlayPadding,
                                    imeVisible = imeVisible,
                                    onAddCustomOption = viewModel::addCustomOption,
                                    onRenameNotebook = viewModel::renameNotebook,
                                    onDeleteNotebook = viewModel::deleteNotebook,
                                    onValidationError = viewModel::showError,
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
                                    customOptions = chromeState.customOptions,
                                    contentPadding = overlayPadding,
                                    imeVisible = imeVisible,
                                    is24Hour = chromeState.effectiveIs24Hour,
                                    onAddCustomOption = viewModel::addCustomOption,
                                    onDeleteCustomStatus = viewModel::deleteCustomTaskStatus,
                                    onRequestNotificationPermission = requestNotificationPermission,
                                    onValidationError = viewModel::showError,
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
                                    is24Hour = chromeState.effectiveIs24Hour,
                                    onRequestNotificationPermission = requestNotificationPermission,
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
                                    initialMilestones = remember(ov.goal.id) {
                                        if (ov.isNew) emptyList() else viewModel.milestonesForGoal(ov.goal.id)
                                    },
                                    isNew = ov.isNew,
                                    customOptions = chromeState.customOptions,
                                    contentPadding = overlayPadding,
                                    imeVisible = imeVisible,
                                    is24Hour = chromeState.effectiveIs24Hour,
                                    onAddCustomOption = viewModel::addCustomOption,
                                    onRequestNotificationPermission = requestNotificationPermission,
                                    onValidationError = viewModel::showError,
                                    onSave = { goal, milestones ->
                                        viewModel.saveGoal(goal, milestones) { activeOverlay = null }
                                    },
                                    onDelete = { goal ->
                                        viewModel.deleteGoal(goal)
                                        activeOverlay = null
                                    },
                                    onBack = { activeOverlay = null },
                                )
                                }
                            }

                            pendingCropPhotoUri?.let { rawUri ->
                                PhotoCropEditorScreen(
                                    photoUri = remember(rawUri) { Uri.parse(rawUri) },
                                    contentPadding = overlayPadding,
                                    onCancel = { pendingCropPhotoUri = null },
                                    onDone = { tempPath ->
                                        if (!pendingAvatarTempPath.isNullOrBlank() && pendingAvatarTempPath != tempPath) {
                                            viewModel.discardTempAvatar(pendingAvatarTempPath)
                                        }
                                        pendingAvatarTempPath = tempPath
                                        pendingAvatarModeName = PendingAvatarMode.SET_TEMP.name
                                        pendingCropPhotoUri = null
                                    },
                                )
                            }
                        }
                    }

                    // Multi-select top bar (shown across tabs and AllGoals/UpcomingEvents overlays; no bulk pin)
                    if (isSelecting && quickActionRequest == null && (activeOverlay == null || activeOverlay is ActiveOverlay.AllGoals || activeOverlay is ActiveOverlay.UpcomingEvents)) {
                        val activeDomain = selectionDomain
                        SwaySelectionTopBar(
                            selectedCount = selectedIds.size,
                            onClose = clearSelection,
                            onDeleteClick = {
                                if (activeDomain != null && selectedIds.isNotEmpty()) {
                                    pendingDelete = PendingDeleteAction.Bulk(activeDomain, selectedIds.toSet())
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .widthIn(max = 600.dp)
                                .padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = innerPadding.calculateTopPadding() + 12.dp,
                                ),
                        )
                    }

                    // Full-screen dim + lifted card + contextual quick-action menu overlay
                    SwayQuickActionOverlay(
                        request = quickActionRequest,
                        onDismiss = { quickActionRequest = null },
                    )

                    // Glass-style top-right toast ("Coming soon" & errors only)
                    SwayTopToastHost(
                        toast = topToast,
                        onDismiss = { id -> if (topToast?.id == id) topToast = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = innerPadding.calculateTopPadding() + 12.dp),
                    )

                    // Glass-style bottom Undo toast only (~5s, above nav bar)
                    SwayBottomUndoToastHost(
                        toast = bottomUndoToast,
                        onDismiss = { id -> if (bottomUndoToast?.id == id) bottomUndoToast = null },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = innerPadding.calculateBottomPadding() +
                                    if (bottomChromeVisible) 92.dp else 16.dp,
                            ),
                    )
                }
            }

            // Modal Bottom Sheets
            when (activeSheet) {
                null -> Unit
                ActiveSheet.QUICK_CREATE -> QuickCreateSheet(
                    onCreateNote = { openNewNote("", "", "", "", "lavender") },
                    onCreateTask = openNewTask,
                    onCreateEvent = openNewEvent,
                    onCreateGoal = openNewGoal,
                    onDismiss = { setActiveSheet(null) },
                )
                ActiveSheet.SORT_NOTES -> SortOptionsSheet(
                    title = "Sort notes",
                    current = chromeState.settings.sortNotes,
                    onSelect = { viewModel.setSortOrder(SortTarget.NOTES, it) },
                    onDismiss = { setActiveSheet(null) },
                )
                ActiveSheet.SORT_TASKS -> SortOptionsSheet(
                    title = "Sort tasks",
                    current = chromeState.settings.sortTasks,
                    onSelect = { viewModel.setSortOrder(SortTarget.TASKS, it) },
                    onDismiss = { setActiveSheet(null) },
                )
                ActiveSheet.SORT_GOALS -> SortOptionsSheet(
                    title = "Sort goals",
                    current = chromeState.settings.sortGoals,
                    onSelect = { viewModel.setSortOrder(SortTarget.GOALS, it) },
                    onDismiss = { setActiveSheet(null) },
                )
                ActiveSheet.SORT_CALENDAR -> SortOptionsSheet(
                    title = "Sort upcoming events",
                    current = chromeState.settings.sortCalendar,
                    onSelect = { viewModel.setSortOrder(SortTarget.CALENDAR, it) },
                    onDismiss = { setActiveSheet(null) },
                )
                ActiveSheet.FOCUS_TIME -> {
                    val goalsState by viewModel.goalsUiState.collectAsStateWithLifecycle()
                    FocusTimeSheet(
                        timerState = goalsState.focusTimerState,
                        goals = goalsState.allGoalSummaries.map { it.goal },
                        history = goalsState.focusHistory,
                        onStartTimer = { mins, goalId ->
                            requestNotificationPermission { _ ->
                                viewModel.startFocusTimer(mins, goalId)
                            }
                        },
                        onPauseTimer = viewModel::pauseFocusTimer,
                        onResumeTimer = viewModel::resumeFocusTimer,
                        onStopTimer = viewModel::stopFocusTimer,
                        onLogManual = viewModel::logFocusManual,
                        onDeleteSession = { session ->
                            viewModel.deleteFocusSession(session)
                        },
                        onDismiss = { setActiveSheet(null) },
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
