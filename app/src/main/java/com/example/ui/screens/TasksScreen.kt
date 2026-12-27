package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.ui.DisplayTaskItem
import com.example.ui.TaskFilter
import com.example.ui.TasksUiState
import com.example.ui.components.SwayBadge
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayFilterPill
import com.example.ui.components.SwayStripedProgressBar
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.SwayVerticalBarChart
import com.example.ui.components.swayPressScale
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onMoreClick: () -> Unit,
    onFilterClick: (TaskFilter) -> Unit,
    onToggleDone: (TaskEntity) -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onAddTask: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val filter = uiState.activeFilter
    val todayPending = uiState.todayPending
    val upcomingPending = uiState.upcomingPending
    val completedTasks = uiState.completedTasks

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
            item(key = "tasks_header", contentType = "header") {
                SwayTopHeader(
                    onProfileClick = onProfileClick,
                    firstActionIcon = Icons.Rounded.Search,
                    firstActionDescription = stringResource(R.string.cd_search),
                    onFirstActionClick = onSearchClick,
                    firstActionTag = "tasks_search_button",
                    secondActionIcon = Icons.Rounded.MoreHoriz,
                    secondActionDescription = stringResource(R.string.cd_more_options),
                    onSecondActionClick = onMoreClick,
                    secondActionTag = "tasks_more_button",
                )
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

            // Filter Pills
            item(key = "tasks_filters", contentType = "filter_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = TaskFilter.entries,
                        key = { "tf_${it.name}" },
                        contentType = { "filter_pill" },
                    ) { tf ->
                        SwayFilterPill(
                            text = tf.label,
                            selected = filter == tf,
                            onClick = { onFilterClick(tf) },
                            testTag = "task_filter_${tf.name.lowercase()}",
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

            // Empty state when nothing matches filter
            if (todayPending.isEmpty() && upcomingPending.isEmpty() && completedTasks.isEmpty()) {
                item(key = "tasks_empty", contentType = "empty_card") {
                    SwayEmptyCard(
                        icon = Icons.AutoMirrored.Rounded.Assignment,
                        title = "No tasks found",
                        subtitle = if (filter == TaskFilter.ALL) "Add your first task to start building momentum." else "No tasks match \"${filter.label}\".",
                        actionLabel = "Add Task",
                        onActionClick = onAddTask,
                    )
                }
            }

            // Today section
            if (todayPending.isNotEmpty()) {
                item(key = "tasks_today_heading", contentType = "section_heading") {
                    Text(
                        text = "Today",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = todayPending,
                    key = { "today_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    TaskCardItem(
                        item = item,
                        usePastelBackground = true,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { onTaskClick(item.task) },
                    )
                }
            }

            // Upcoming section
            if (upcomingPending.isNotEmpty()) {
                item(key = "tasks_upcoming_heading", contentType = "section_heading") {
                    Text(
                        text = "Upcoming",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = upcomingPending,
                    key = { "upcoming_${it.task.id}" },
                    contentType = { "task_card" },
                ) { item ->
                    TaskCardItem(
                        item = item,
                        usePastelBackground = false,
                        onToggleDone = { onToggleDone(item.task) },
                        onClick = { onTaskClick(item.task) },
                    )
                }
            }

            // Completed section
            if (completedTasks.isNotEmpty()) {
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
                                text = "${completedTasks.size} done",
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
                            completedTasks.forEachIndexed { idx, task ->
                                CompletedTaskRow(
                                    task = task,
                                    onToggleDone = { onToggleDone(task) },
                                    onClick = { onTaskClick(task) },
                                )
                                if (idx < completedTasks.lastIndex) {
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Weekly Progress Bar Chart
            item(key = "tasks_weekly_progress", contentType = "weekly_chart") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardLavender)
                        .padding(20.dp),
                ) {
                    Text(
                        text = "Weekly Progress",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "${uiState.weekTotalFinished} ${if (uiState.weekTotalFinished == 1) "task" else "tasks"} finished this week",
                        style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurfaceMuted,
                        modifier = Modifier.padding(top = 2.dp, bottom = 16.dp),
                    )
                    SwayVerticalBarChart(
                        bars = uiState.weekBars,
                        barHeight = 58.dp,
                        barWidth = 14.dp,
                        spacing = 12.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskCardItem(
    item: DisplayTaskItem,
    usePastelBackground: Boolean,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
) {
    val task = item.task
    val colors = SwayTheme.colors
    val tint = SwayTint.fromKey(task.colorKey)
    val cardBg = if (usePastelBackground) colors.cardForTint(tint) else colors.surfaceCard
    val badgeColor = when {
        task.status == TaskStatus.IN_PROGRESS.key -> colors.accentBlue
        task.tag.contains("High", ignoreCase = true) -> colors.accentPink
        task.tag.contains("Medium", ignoreCase = true) -> colors.accentYellow
        task.tag.contains("Meeting", ignoreCase = true) -> colors.accentBlue
        else -> colors.brandPurple
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .testTag("task_card_${task.id}")
            .fillMaxWidth()
            .swayPressScale(pressed)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(
                width = if (!usePastelBackground && colors.isDark) 1.dp else 0.dp,
                color = if (!usePastelBackground && colors.isDark) colors.borderSubtle else Color.Transparent,
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 48dp checkbox touch target
        Box(
            modifier = Modifier
                .testTag("task_checkbox_${task.id}")
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Checkbox, onClick = onToggleDone),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(2.dp, colors.onSurfaceMuted.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
            )
        }
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = task.title,
                style = SwayTextStyles.titleMd,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = item.metaText,
                    style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceMuted,
                )
                val badgeLabel = if (task.status == TaskStatus.IN_PROGRESS.key) "In Progress" else task.tag
                if (badgeLabel.isNotBlank()) {
                    SwayBadge(text = badgeLabel, backgroundColor = badgeColor)
                }
            }
        }
    }
}

@Composable
private fun CompletedTaskRow(
    task: TaskEntity,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = SwayTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .testTag("task_done_checkbox_${task.id}")
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Checkbox, onClick = onToggleDone),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Mark incomplete",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = task.title,
            style = SwayTextStyles.bodyMd.copy(textDecoration = TextDecoration.LineThrough),
            color = colors.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
    }
}
