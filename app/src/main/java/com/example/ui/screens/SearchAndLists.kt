package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.EventEntity
import com.example.data.GoalEntity
import com.example.data.GoalProgressSummary
import com.example.data.NoteEntity
import com.example.data.SwayStats
import com.example.data.TaskEntity
import com.example.ui.DisplayUpcomingEvent
import com.example.ui.SearchFilter
import com.example.ui.SearchUiState
import com.example.ui.components.LocalSwayActionOverlay
import com.example.ui.components.QuickActionMenuRequest
import com.example.ui.components.SelectionDomain
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayFab
import com.example.ui.components.SwayFilterPill
import com.example.ui.components.SwaySelectionCheckBadge
import com.example.ui.components.swayAnimatedFieldColors
import com.example.ui.components.swaySelectableCardBorder
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import kotlinx.coroutines.delay

@Composable
private fun highlightMatches(text: String, query: String, highlightBg: Color, highlightFg: Color): AnnotatedString {
    val tokens = remember(query) { SwayStats.tokenizeQuery(query) }
    if (tokens.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val lower = text.lowercase()
    return buildAnnotatedString {
        append(text)
        tokens.forEach { token ->
            var start = 0
            while (start < lower.length) {
                val idx = lower.indexOf(token, startIndex = start)
                if (idx < 0) break
                addStyle(
                    style = SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    start = idx,
                    end = (idx + token.length).coerceAtMost(text.length),
                )
                start = idx + token.length
            }
        }
    }
}

@Composable
fun SearchOverlayScreen(
    query: String,
    searchState: SearchUiState,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onNoteClick: (NoteEntity) -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onEventClick: (EventEntity) -> Unit,
    onGoalClick: (GoalEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)

    // Auto-focus search input and open keyboard when Search opens.
    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    BackHandler {
        if (imeVisible) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            onBack()
        }
    }

    var localQuery by rememberSaveable { mutableStateOf(query) }
    var isSearchFocused by remember { mutableStateOf(false) }
    val normalizedLocalQuery = localQuery.trim().lowercase()
    val isSearchPending = searchState.isSearching || searchState.settledQuery != normalizedLocalQuery
    val activeFilter = searchState.activeFilter
    val showNotes = (activeFilter == SearchFilter.ALL || activeFilter == SearchFilter.NOTES) && searchState.matchingNotes.isNotEmpty()
    val showTasks = (activeFilter == SearchFilter.ALL || activeFilter == SearchFilter.TASKS) && searchState.matchingTasks.isNotEmpty()
    val showEvents = (activeFilter == SearchFilter.ALL || activeFilter == SearchFilter.EVENTS) && searchState.matchingEvents.isNotEmpty()
    val showGoals = (activeFilter == SearchFilter.ALL || activeFilter == SearchFilter.GOALS) && searchState.matchingGoals.isNotEmpty()
    val noMatches = !isSearchPending && !showNotes && !showTasks && !showEvents && !showGoals

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .pointerInput(imeVisible) {
                detectTapGestures {
                    if (imeVisible) {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            OutlinedTextField(
                value = localQuery,
                onValueChange = { next ->
                    val capped = next.take(80)
                    localQuery = capped
                    onQueryChange(capped)
                },
                placeholder = { Text("Search notes, tasks, events, goals…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (localQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                localQuery = ""
                                onQueryChange("")
                            },
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    },
                ),
                colors = swayAnimatedFieldColors(isFocused = isSearchFocused),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { isSearchFocused = it.isFocused }
                    .testTag("global_search_input"),
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchFilter.entries, key = { it.name }) { filter ->
                    SwayFilterPill(
                        text = filter.label,
                        selected = activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        testTag = "search_filter_${filter.name.lowercase()}",
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(dismissOnScroll),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (noMatches) {
                    item(key = "search_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Search,
                            title = "No matches found",
                            subtitle = if (activeFilter == SearchFilter.ALL) {
                                "Try another keyword for notes, tasks, events, or goals."
                            } else {
                                "No ${activeFilter.label.lowercase()} match \"$localQuery\"."
                            },
                        )
                    }
                }
                if (showNotes) {
                    item(key = "sn_head", contentType = "section_heading") {
                        Text("Notes", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = searchState.matchingNotes,
                        key = { "sn_${it.id}" },
                        contentType = { "search_row" },
                    ) { note ->
                        val meta = buildList {
                            if (note.notebook.isNotBlank()) add(note.notebook)
                            if (note.tag.isNotBlank()) add(note.tag)
                            if (note.priority.isNotBlank()) add(note.priority)
                        }.joinToString(" \u2022 ").ifBlank { "Note" }
                        SearchRow(
                            title = note.title,
                            subtitle = meta,
                            query = searchState.settledQuery,
                            icon = Icons.Rounded.Description,
                            tintKey = note.colorKey,
                            onClick = { onNoteClick(note) },
                            modifier = Modifier.animateItem(
                                placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                            ),
                        )
                    }
                }
                if (showTasks) {
                    item(key = "st_head", contentType = "section_heading") {
                        Text("Tasks", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = searchState.matchingTasks,
                        key = { "st_${it.id}" },
                        contentType = { "search_row" },
                    ) { task ->
                        val meta = if (task.isDone) "Completed \u2022 ${task.tag}" else task.tag.ifBlank { "Task" }
                        SearchRow(
                            title = task.title,
                            subtitle = meta,
                            query = searchState.settledQuery,
                            icon = Icons.Rounded.AssignmentTurnedIn,
                            tintKey = task.colorKey,
                            onClick = { onTaskClick(task) },
                            modifier = Modifier.animateItem(
                                placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                            ),
                        )
                    }
                }
                if (showEvents) {
                    item(key = "se_head", contentType = "section_heading") {
                        Text("Events", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = searchState.matchingEvents,
                        key = { "se_${it.event.id}" },
                        contentType = { "search_row" },
                    ) { item ->
                        val flags = buildList {
                            add(item.shortDateText)
                            if (item.event.isFocusBlock) add("Focus")
                            if (item.event.isBreak) add("Break")
                        }.joinToString(" \u2022 ")
                        SearchRow(
                            title = item.event.title,
                            subtitle = flags,
                            query = searchState.settledQuery,
                            icon = Icons.Rounded.Event,
                            tintKey = item.event.colorKey,
                            onClick = { onEventClick(item.event) },
                            modifier = Modifier.animateItem(
                                placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                            ),
                        )
                    }
                }
                if (showGoals) {
                    item(key = "sg_head", contentType = "section_heading") {
                        Text("Goals", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = searchState.matchingGoals,
                        key = { "sg_${it.id}" },
                        contentType = { "search_row" },
                    ) { goal ->
                        val meta = buildList {
                            add(goal.goalType.label)
                            add(goal.goalPeriod.label)
                            if (goal.activityName.isNotBlank()) add(goal.activityName)
                        }.joinToString(" \u2022 ")
                        SearchRow(
                            title = goal.title,
                            subtitle = meta,
                            query = searchState.settledQuery,
                            icon = Icons.Rounded.Flag,
                            tintKey = goal.colorKey,
                            onClick = { onGoalClick(goal) },
                            modifier = Modifier.animateItem(
                                placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tintKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
) {
    val colors = SwayTheme.colors
    val hlBg = colors.brandPurple.copy(alpha = if (colors.isDark) 0.35f else 0.28f)
    val hlFg = colors.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceCard)
            .border(
                width = if (colors.isDark) 1.dp else 0.dp,
                color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.cardForKey(tintKey)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentForKey(tintKey),
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightMatches(title, query, hlBg, hlFg),
                style = SwayTextStyles.labelLg,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = highlightMatches(subtitle, query, hlBg, hlFg),
                style = SwayTextStyles.bodySm,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AllActivityScreen(
    activities: List<ActivityEntry>,
    contentPadding: PaddingValues,
    onItemClick: (ActivityEntry) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = colors.onSurface)
                }
                Text("Recent Activity", style = SwayTextStyles.titleLg, color = colors.onSurface)
                Spacer(modifier = Modifier.size(48.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (activities.isEmpty()) {
                    item(key = "act_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Description,
                            title = "No activity yet",
                            subtitle = "Your notes, tasks, and events will appear here.",
                        )
                    }
                } else {
                    items(
                        items = activities,
                        key = { it.id },
                        contentType = { "activity_row" },
                    ) { entry ->
                        val icon = when (entry.type) {
                            ActivityType.NOTE -> Icons.Rounded.Description
                            ActivityType.TASK -> Icons.Rounded.AssignmentTurnedIn
                            ActivityType.EVENT -> Icons.Rounded.Event
                        }
                        SearchRow(
                            title = entry.title,
                            subtitle = entry.subtitle,
                            icon = icon,
                            tintKey = entry.colorKey,
                            onClick = { onItemClick(entry) },
                            modifier = Modifier.animateItem(
                                placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AllGoalsScreen(
    goals: List<GoalProgressSummary>,
    contentPadding: PaddingValues,
    onGoalClick: (GoalProgressSummary) -> Unit,
    onQuickLog: (GoalProgressSummary) -> Unit,
    onTogglePin: (GoalProgressSummary) -> Unit,
    onRequestDeleteGoal: (GoalProgressSummary) -> Unit,
    selectionMode: Boolean,
    selectedGoalIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAddGoal: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val actionOverlay = LocalSwayActionOverlay.current
    val openGoalMenu: (GoalProgressSummary, Rect) -> Unit = { summary, bounds ->
        actionOverlay?.show(
            QuickActionMenuRequest(
                domain = SelectionDomain.GOALS,
                itemId = summary.goal.id,
                itemLabel = summary.goal.title,
                anchorBoundsInRoot = bounds,
                isPinned = summary.goal.isPinned,
                showPin = true,
                onTogglePin = { onTogglePin(summary) },
                onSelect = { onStartSelect(summary.goal.id) },
                onDeleteRequest = { onRequestDeleteGoal(summary) },
                cardPreview = {
                    GoalRowCard(
                        summary = summary,
                        onClick = {},
                        onQuickLog = {},
                        isPreview = true,
                    )
                },
            ),
        )
    }
    BackHandler(enabled = !selectionMode, onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        ) {
            if (!selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = colors.onSurface)
                    }
                    Text("All Goals", style = SwayTextStyles.titleLg, color = colors.onSurface)
                    Spacer(modifier = Modifier.size(48.dp))
                }
            } else {
                Spacer(modifier = Modifier.size(64.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (goals.isEmpty()) {
                    item(key = "all_goals_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Flag,
                            title = "No goals yet",
                            subtitle = "Create a goal to track steady progress over time.",
                            actionLabel = "Add Goal",
                            onActionClick = onAddGoal,
                        )
                    }
                } else {
                    val pinned = goals.filter { it.goal.isPinned }
                    val unpinned = goals.filter { !it.goal.isPinned }
                    if (pinned.isNotEmpty()) {
                        item(key = "ag_pinned_header", contentType = "section_heading") {
                            Text("Pinned", style = SwayTextStyles.titleMd, color = colors.onSurface)
                        }
                        items(
                            items = pinned,
                            key = { "ag_pinned_${it.goal.id}" },
                            contentType = { "goal_card" },
                        ) { summary ->
                            val isSelected = summary.goal.id in selectedGoalIds
                            GoalRowCard(
                                summary = summary,
                                onClick = { if (selectionMode) onToggleSelect(summary.goal.id) else onGoalClick(summary) },
                                onQuickLog = { onQuickLog(summary) },
                                onLongClick = { bounds -> if (selectionMode) onToggleSelect(summary.goal.id) else openGoalMenu(summary, bounds) },
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                            )
                        }
                    }
                    if (pinned.isNotEmpty() && unpinned.isNotEmpty()) {
                        item(key = "ag_other_header", contentType = "section_heading") {
                            Text("All Goals", style = SwayTextStyles.titleMd, color = colors.onSurface)
                        }
                    }
                    items(
                        items = unpinned,
                        key = { "ag_${it.goal.id}" },
                        contentType = { "goal_card" },
                    ) { summary ->
                        val isSelected = summary.goal.id in selectedGoalIds
                        GoalRowCard(
                            summary = summary,
                            onClick = { if (selectionMode) onToggleSelect(summary.goal.id) else onGoalClick(summary) },
                            onQuickLog = { onQuickLog(summary) },
                            onLongClick = { bounds -> if (selectionMode) onToggleSelect(summary.goal.id) else openGoalMenu(summary, bounds) },
                            selectionMode = selectionMode,
                            isSelected = isSelected,
                        )
                    }
                }
            }
        }

        if (!selectionMode) {
            SwayFab(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_goal),
                onClick = onAddGoal,
                testTag = "all_goals_add_fab",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = contentPadding.calculateBottomPadding() + 24.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UpcomingEventsScreen(
    events: List<DisplayUpcomingEvent>,
    contentPadding: PaddingValues,
    onEventClick: (EventEntity) -> Unit,
    onRequestDeleteEvent: (EventEntity) -> Unit,
    selectionMode: Boolean,
    selectedEventIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAddEvent: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val actionOverlay = LocalSwayActionOverlay.current
    BackHandler(enabled = !selectionMode, onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        ) {
            if (!selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = colors.onSurface)
                    }
                    Text("Upcoming Events", style = SwayTextStyles.titleLg, color = colors.onSurface)
                    Spacer(modifier = Modifier.size(48.dp))
                }
            } else {
                Spacer(modifier = Modifier.size(64.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (events.isEmpty()) {
                    item(key = "ue_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.CalendarToday,
                            title = "Nothing upcoming",
                            subtitle = "Future events and deadlines will appear here.",
                            actionLabel = "Add Event",
                            onActionClick = onAddEvent,
                        )
                    }
                } else {
                    items(
                        items = events,
                        key = { "ue_${it.event.id}" },
                        contentType = { "upcoming_event_row" },
                    ) { upcoming ->
                        val isSelected = upcoming.event.id in selectedEventIds
                        var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        Row(
                            modifier = Modifier
                                .animateItem(
                                    placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                                )
                                .onGloballyPositioned { coordsRef = it }
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceCard)
                                .then(
                                    if (isSelected) {
                                        Modifier.swaySelectableCardBorder(selected = true, accentColor = colors.pinIconColor, cornerRadiusDp = 20)
                                    } else {
                                        Modifier.border(
                                            width = if (colors.isDark) 1.dp else 0.dp,
                                            color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                                            shape = RoundedCornerShape(20.dp),
                                        )
                                    },
                                )
                                .combinedClickable(
                                    role = Role.Button,
                                    onClick = { if (selectionMode) onToggleSelect(upcoming.event.id) else onEventClick(upcoming.event) },
                                    onLongClick = {
                                        if (selectionMode) {
                                            onToggleSelect(upcoming.event.id)
                                        } else {
                                            val rect = coordsRef?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero
                                            actionOverlay?.show(
                                                QuickActionMenuRequest(
                                                    domain = SelectionDomain.CALENDAR,
                                                    itemId = upcoming.event.id,
                                                    itemLabel = upcoming.event.title,
                                                    anchorBoundsInRoot = rect,
                                                    isPinned = false,
                                                    showPin = false,
                                                    onTogglePin = null,
                                                    onSelect = { onStartSelect(upcoming.event.id) },
                                                    onDeleteRequest = { onRequestDeleteEvent(upcoming.event) },
                                                    cardPreview = {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(colors.surfaceCard)
                                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                                        ) {
                                                            Text(
                                                                text = upcoming.event.title,
                                                                style = SwayTextStyles.labelLg,
                                                                color = colors.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    },
                                                ),
                                            )
                                        }
                                    },
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (colors.isDark) colors.surfaceRaised else colors.surface)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(upcoming.monthShort, style = SwayTextStyles.labelSm, color = colors.onSurfaceMuted)
                                    Text(
                                        upcoming.dayNumber,
                                        style = SwayTextStyles.labelMd.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                        color = colors.onSurface,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = upcoming.event.title,
                                        style = SwayTextStyles.labelLg,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (upcoming.event.notes.isNotBlank()) {
                                        Text(
                                            text = upcoming.event.notes,
                                            style = SwayTextStyles.bodySm,
                                            color = colors.onSurfaceMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (selectionMode) {
                                    SwaySelectionCheckBadge(selected = isSelected)
                                } else {
                                    if (upcoming.event.reminderOffsetMinutes != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.Alarm,
                                            contentDescription = "Reminder set",
                                            tint = colors.accentForKey(upcoming.event.colorKey),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = upcoming.startTimeText,
                                        style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
