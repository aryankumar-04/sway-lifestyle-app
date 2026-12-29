package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.core.animateFloatAsState
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TaskEntity
import com.example.ui.DisplayTaskItem
import com.example.ui.TasksUiState
import com.example.ui.components.LocalSwayActionOverlay
import com.example.ui.components.QuickActionMenuRequest
import com.example.ui.components.SelectionDomain
import com.example.ui.components.SwayBadge
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayFilterPill
import com.example.ui.components.SwayPinBadge
import com.example.ui.components.SwaySelectionCheckBadge
import com.example.ui.components.SwayStripedProgressBar
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.SwayVerticalBarChart
import com.example.ui.components.swayPressScale
import com.example.ui.components.swaySelectableCardBorder
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.contrastInkFor
import com.example.ui.theme.parseCustomColor

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: (TransformOrigin) -> Unit,
    onMoreClick: () -> Unit,
    onFilterClick: (String) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onToggleDone: (TaskEntity) -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onTogglePin: (TaskEntity) -> Unit,
    onRequestDeleteTask: (TaskEntity) -> Unit,
    selectionMode: Boolean,
    selectedTaskIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAddTask: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val activeKey = uiState.activeFilterKey
    val hasAny = uiState.pinnedPending.isNotEmpty() ||
        uiState.overduePending.isNotEmpty() ||
        uiState.todayPending.isNotEmpty() ||
        uiState.upcomingPending.isNotEmpty() ||
        uiState.anytimePending.isNotEmpty() ||
        uiState.completedTasks.isNotEmpty()

    val actionOverlay = LocalSwayActionOverlay.current
    val openTaskMenu: (DisplayTaskItem, Boolean, Rect) -> Unit = { displayItem, usePastel, bounds ->
        actionOverlay?.show(
            QuickActionMenuRequest(
                domain = SelectionDomain.TASKS,
                itemId = displayItem.task.id,
                itemLabel = displayItem.task.title,
                anchorBoundsInRoot = bounds,
                isPinned = displayItem.task.isPinned,
                showPin = true,
                onTogglePin = { onTogglePin(displayItem.task) },
                onSelect = { onStartSelect(displayItem.task.id) },
                onDeleteRequest = { onRequestDeleteTask(displayItem.task) },
                cardPreview = {
                    if (displayItem.task.isDone) {
                        Box(modifier = Modifier.background(colors.surfaceCard)) {
                            CompletedTaskRow(
                                item = displayItem,
                                onToggleDone = {},
                                onClick = {},
                                isPreview = true,
                            )
                        }
                    } else {
                        TaskCardItem(
                            item = displayItem,
                            usePastelBackground = usePastel,
                            onToggleDone = {},
                            onClick = {},
                            isPreview = true,
                        )
                    }
                },
            ),
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 140.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top bar
            if (!selectionMode) {
                item(key = "tasks_header", contentType = "header") {
                    val searchOrigin = remember { mutableStateOf(TransformOrigin.Center) }
                    SwayTopHeader(
                        onProfileClick = onProfileClick,
                        firstActionIcon = Icons.Rounded.Search,
                        firstActionDescription = stringResource(R.string.cd_search),
                        onFirstActionClick = { onSearchClick(searchOrigin.value) },
                        firstActionTag = "tasks_search_button",
                        onFirstActionOrigin = { searchOrigin.value = it },
                        secondActionIcon = Icons.Rounded.MoreHoriz,
                        secondActionDescription = stringResource(R.string.cd_more_options),
                        onSecondActionClick = onMoreClick,
                        secondActionTag = "tasks_more_button",
                    )
                }
            } else {
                item(key = "tasks_sel_spacer") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }

            // Title & date
            item(key = "tasks_title", contentType = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.my_tasks),
                        style = SwayTextStyles.headlineLg,
                        color = colors.onSurface,
                    )
                    Text(
                        text = uiState.todayDateLabel,
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            // Filter Pills (includes custom statuses)
            item(key = "tasks_filters", contentType = "filter_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = uiState.filterPills,
                        key = { "tf_${it.key}" },
                        contentType = { "filter_pill" },
                    ) { pill ->
                        SwayFilterPill(
                            text = pill.label,
                            selected = activeKey == pill.key,
                            onClick = { onFilterClick(pill.key) },
                            testTag = "task_filter_${pill.key}",
                        )
                    }
                }
            }

            // Summary Card
            item(key = "tasks_summary", contentType = "summary_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(
                            width = if (colors.isDark) 1.dp else 0.dp,
                            color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                            shape = RoundedCornerShape(24.dp),
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${uiState.totalDoneAll} of ${uiState.totalAll} done",
                        style = SwayTextStyles.titleMd.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurface,
                    )
                    SwayStripedProgressBar(progress = uiState.summaryProgress, height = 12.dp)
                }
            }

            if (!hasAny) {
                item(key = "tasks_empty", contentType = "empty_card") {
                    val activeLabel = uiState.filterPills.firstOrNull { it.key == activeKey }?.label ?: "this filter"
                    SwayEmptyCard(
                        icon = Icons.AutoMirrored.Rounded.Assignment,
                        title = "No tasks found",
                        subtitle = if (activeKey == "all") "Add your first task to start building momentum." else "No tasks match \"$activeLabel\".",
                        actionLabel = "Add Task",
                        onActionClick = onAddTask,
                    )
                }
            }

            // Pinned section (incomplete pinned tasks only; completed pinned tasks show under Completed)
            if (uiState.pinnedPending.isNotEmpty()) {
                item(key = "tasks_pinned_heading", contentType = "section_heading") {
                    Text(
                        text = "Pinned",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = uiState.pinnedPending,
                    key = { "pinned_task_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    val isSelected = item.task.id in selectedTaskIds
                    TaskCardItem(
                        item = item,
                        usePastelBackground = true,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { if (selectionMode) onToggleSelect(item.task.id) else onTaskClick(item.task) },
                        onLongClick = { bounds -> if (selectionMode) onToggleSelect(item.task.id) else openTaskMenu(item, true, bounds) },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // Overdue section
            if (uiState.overduePending.isNotEmpty()) {
                item(key = "tasks_overdue_heading", contentType = "section_heading") {
                    Text(
                        text = "Overdue",
                        style = SwayTextStyles.titleMd,
                        color = colors.danger,
                    )
                }
                items(
                    items = uiState.overduePending,
                    key = { "overdue_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    val isSelected = item.task.id in selectedTaskIds
                    TaskCardItem(
                        item = item,
                        usePastelBackground = true,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { if (selectionMode) onToggleSelect(item.task.id) else onTaskClick(item.task) },
                        onLongClick = { bounds -> if (selectionMode) onToggleSelect(item.task.id) else openTaskMenu(item, true, bounds) },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // Today section
            if (uiState.todayPending.isNotEmpty()) {
                item(key = "tasks_today_heading", contentType = "section_heading") {
                    Text(
                        text = "Today",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = uiState.todayPending,
                    key = { "today_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    val isSelected = item.task.id in selectedTaskIds
                    TaskCardItem(
                        item = item,
                        usePastelBackground = true,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { if (selectionMode) onToggleSelect(item.task.id) else onTaskClick(item.task) },
                        onLongClick = { bounds -> if (selectionMode) onToggleSelect(item.task.id) else openTaskMenu(item, true, bounds) },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // Upcoming section
            if (uiState.upcomingPending.isNotEmpty()) {
                item(key = "tasks_upcoming_heading", contentType = "section_heading") {
                    Text(
                        text = "Upcoming",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = uiState.upcomingPending,
                    key = { "upcoming_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    val isSelected = item.task.id in selectedTaskIds
                    TaskCardItem(
                        item = item,
                        usePastelBackground = false,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { if (selectionMode) onToggleSelect(item.task.id) else onTaskClick(item.task) },
                        onLongClick = { bounds -> if (selectionMode) onToggleSelect(item.task.id) else openTaskMenu(item, false, bounds) },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // Anytime section (tasks with no due date)
            if (uiState.anytimePending.isNotEmpty()) {
                item(key = "tasks_anytime_heading", contentType = "section_heading") {
                    Text(
                        text = "Anytime",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = uiState.anytimePending,
                    key = { "anytime_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    val isSelected = item.task.id in selectedTaskIds
                    TaskCardItem(
                        item = item,
                        usePastelBackground = false,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { if (selectionMode) onToggleSelect(item.task.id) else onTaskClick(item.task) },
                        onLongClick = { bounds -> if (selectionMode) onToggleSelect(item.task.id) else openTaskMenu(item, false, bounds) },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // Completed section (shows TWO chips: status first, label second)
            if (uiState.completedTasks.isNotEmpty()) {
                item(key = "tasks_completed_section", contentType = "completed_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Completed",
                                style = SwayTextStyles.titleMd,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${uiState.completedTasks.size} done",
                                style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.surfaceCard)
                                .border(
                                    width = if (colors.isDark) 1.dp else 0.dp,
                                    color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                                    shape = RoundedCornerShape(24.dp),
                                ),
                        ) {
                            uiState.completedTasks.forEachIndexed { idx, item ->
                                val isSelected = item.task.id in selectedTaskIds
                                CompletedTaskRow(
                                    item = item,
                                    onToggleDone = { onToggleDone(item.task) },
                                    onClick = { if (selectionMode) onToggleSelect(item.task.id) else onTaskClick(item.task) },
                                    onLongClick = { bounds -> if (selectionMode) onToggleSelect(item.task.id) else openTaskMenu(item, false, bounds) },
                                    selectionMode = selectionMode,
                                    isSelected = isSelected,
                                )
                                if (idx < uiState.completedTasks.lastIndex) {
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Weekly Progress Segmented Bar Chart with week navigation
            item(key = "tasks_weekly_progress", contentType = "weekly_chart") {
                val haptics = LocalSwayHaptics.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.largeCardSurface)
                        .border(
                            width = if (colors.isDark) 1.dp else 0.dp,
                            color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                            shape = RoundedCornerShape(24.dp),
                        )
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weekly Progress",
                                style = SwayTextStyles.titleMd,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "${uiState.weekTotalFinished} of ${uiState.weekTotalTasks} done",
                                style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            IconButton(
                                onClick = { haptics.soft(); onShiftWeek(-1) },
                                modifier = Modifier.size(36.dp).testTag("tasks_week_prev"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous week",
                                    tint = colors.onSurface,
                                )
                            }
                            Text(
                                text = uiState.weekRangeLabel,
                                style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                            IconButton(
                                onClick = { haptics.soft(); onShiftWeek(1) },
                                modifier = Modifier.size(36.dp).testTag("tasks_week_next"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Next week",
                                    tint = colors.onSurface,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    TasksSegmentedWeeklyChart(
                        days = uiState.weekDayBars,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TasksSegmentedWeeklyChart(
    days: List<com.example.data.TasksWeekDayProgress>,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val trackColor = if (colors.isDark) colors.surfaceRaised else colors.surface
    val highlightColor = if (colors.isDark) colors.brandPurple else colors.primary
    val barHeight = 64.dp
    val barWidth = 14.dp

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEach { day ->
            val clampedDone = day.done.coerceIn(0, day.total.coerceAtLeast(0))
            val todayBorder = if (day.isToday) {
                Modifier.border(1.5.dp, highlightColor, androidx.compose.foundation.shape.CircleShape)
            } else {
                Modifier
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = barWidth, height = barHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .then(todayBorder),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    when {
                        day.total <= 0 -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(trackColor),
                            )
                        }
                        day.total <= 8 -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                // Render top-to-bottom: empty segments on top, colored done segments on bottom.
                                val emptyCount = (day.total - clampedDone).coerceAtLeast(0)
                                repeat(day.total) { idx ->
                                    val isColored = idx >= emptyCount
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (isColored) colors.barVerticalGradient
                                                else androidx.compose.ui.graphics.Brush.verticalGradient(listOf(trackColor, trackColor)),
                                            ),
                                    )
                                }
                            }
                        }
                        else -> {
                            val frac = (clampedDone.toFloat() / day.total.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(trackColor),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                if (frac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(frac)
                                            .background(colors.barVerticalGradient, RoundedCornerShape(8.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = day.label,
                    style = SwayTextStyles.labelSm.copy(
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (day.isToday) highlightColor else colors.onSurfaceMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TaskCardItem(
    item: DisplayTaskItem,
    usePastelBackground: Boolean,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: ((Rect) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    isPreview: Boolean = false,
) {
    val task = item.task
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val cardBg = if (usePastelBackground) colors.cardForKey(task.colorKey) else colors.surfaceCard
    val statusColor = parseCustomColor(item.statusColorHex) ?: colors.primary
    val labelColor = parseCustomColor(item.labelColorHex) ?: colors.accentYellow
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = modifier
            .then(if (isPreview) Modifier else Modifier.onGloballyPositioned { coordsRef = it })
            .testTag("task_card_${task.id}")
            .fillMaxWidth()
            .swayPressScale(pressed && !isPreview)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .then(
                if (isSelected && !isPreview) {
                    Modifier.swaySelectableCardBorder(selected = true, accentColor = colors.pinIconColor)
                } else {
                    Modifier.border(
                        width = if (!usePastelBackground && colors.isDark) 1.dp else 0.dp,
                        color = if (!usePastelBackground && colors.isDark) colors.borderSubtle else Color.Transparent,
                        shape = RoundedCornerShape(24.dp),
                    )
                },
            )
            .then(
                if (isPreview) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick?.let { cb ->
                            {
                                val rect = coordsRef?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero
                                cb(rect)
                            }
                        },
                    )
                },
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // 48dp checkbox touch target with soft haptic
        Box(
            modifier = Modifier
                .testTag("task_checkbox_${task.id}")
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !selectionMode && !isPreview, role = Role.Checkbox) {
                    haptics.soft()
                    onToggleDone()
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(2.dp, colors.onSurfaceMuted.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
            )
        }
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp, top = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = task.title,
                    style = SwayTextStyles.titleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selectionMode && !isPreview) {
                    SwaySelectionCheckBadge(selected = isSelected)
                } else if (task.isPinned) {
                    SwayPinBadge()
                }
            }
            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = task.description,
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            // Two chips ALWAYS: status first, label second.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.metaText.isNotBlank()) {
                    Text(
                        text = item.metaText,
                        style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurfaceMuted,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
                SwayBadge(
                    text = item.statusLabel,
                    backgroundColor = statusColor,
                    contentColor = contrastInkFor(statusColor),
                )
                SwayBadge(
                    text = item.labelText.ifBlank { "Medium" },
                    backgroundColor = labelColor,
                    contentColor = contrastInkFor(labelColor),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CompletedTaskRow(
    item: DisplayTaskItem,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
    onLongClick: ((Rect) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    isPreview: Boolean = false,
) {
    val task = item.task
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val reduceMotion = SwayTheme.reduceMotion
    val statusColor = parseCustomColor(item.statusColorHex) ?: colors.primary
    val labelColor = parseCustomColor(item.labelColorHex) ?: colors.accentYellow
    var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // Sequential checkbox tick draw (180ms) followed by strike-through draw (160ms).
    val tickProgress = remember(task.id) { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0f) }
    val strikeProgress = remember(task.id) { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(task.id, reduceMotion) {
        if (!reduceMotion) {
            tickProgress.animateTo(
                1f,
                androidx.compose.animation.core.tween(SwayMotion.CHECK_TICK_MS, easing = SwayMotion.FluidEaseOut),
            )
            strikeProgress.animateTo(
                1f,
                androidx.compose.animation.core.tween(SwayMotion.STRIKE_MS, easing = SwayMotion.FluidEaseOut),
            )
        }
    }

    Row(
        modifier = Modifier
            .then(if (isPreview) Modifier else Modifier.onGloballyPositioned { coordsRef = it })
            .fillMaxWidth()
            .then(
                if (isSelected && !isPreview) {
                    Modifier.background(colors.pinIconColor.copy(alpha = if (colors.isDark) 0.14f else 0.10f))
                } else {
                    Modifier
                },
            )
            .then(
                if (isPreview) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick?.let { cb ->
                            {
                                val rect = coordsRef?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero
                                cb(rect)
                            }
                        },
                    )
                },
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .testTag("task_done_checkbox_${task.id}")
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !selectionMode && !isPreview, role = Role.Checkbox) {
                    haptics.soft()
                    onToggleDone()
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.primary)
                    .drawBehind {
                        val p = tickProgress.value.coerceIn(0f, 1f)
                        if (p > 0.01f) {
                            val w = size.width
                            val h = size.height
                            val start = Offset(w * 0.24f, h * 0.52f)
                            val mid = Offset(w * 0.43f, h * 0.72f)
                            val end = Offset(w * 0.78f, h * 0.30f)
                            val firstLeg = (p / 0.45f).coerceIn(0f, 1f)
                            val secondLeg = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                            val pMid = Offset(
                                start.x + (mid.x - start.x) * firstLeg,
                                start.y + (mid.y - start.y) * firstLeg,
                            )
                            drawLine(
                                color = colors.onPrimary,
                                start = start,
                                end = pMid,
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            if (secondLeg > 0f) {
                                val pEnd = Offset(
                                    mid.x + (end.x - mid.x) * secondLeg,
                                    mid.y + (end.y - mid.y) * secondLeg,
                                )
                                drawLine(
                                    color = colors.onPrimary,
                                    start = mid,
                                    end = pEnd,
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    },
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = task.title,
                    style = SwayTextStyles.bodyMd,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .drawBehind {
                            val s = strikeProgress.value.coerceIn(0f, 1f)
                            if (s > 0.01f) {
                                val y = size.height * 0.52f
                                drawLine(
                                    color = colors.onSurfaceMuted.copy(alpha = 0.7f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width * s, y),
                                    strokeWidth = 1.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        },
                )
                if (selectionMode && !isPreview) {
                    SwaySelectionCheckBadge(selected = isSelected)
                } else if (task.isPinned) {
                    SwayPinBadge()
                }
            }
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                SwayBadge(
                    text = item.statusLabel,
                    backgroundColor = statusColor,
                    contentColor = contrastInkFor(statusColor),
                )
                SwayBadge(
                    text = item.labelText.ifBlank { "Medium" },
                    backgroundColor = labelColor,
                    contentColor = contrastInkFor(labelColor),
                )
            }
        }
    }
}
