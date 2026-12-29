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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.FocusTimerStatus
import com.example.data.GoalPeriod
import com.example.data.GoalProgressSummary
import com.example.data.GoalType
import com.example.data.formatGoalAmount
import java.util.TimeZone
import com.example.ui.GoalsUiState
import com.example.ui.components.BarSegment
import com.example.ui.components.LocalSwayActionOverlay
import com.example.ui.components.QuickActionMenuRequest
import com.example.ui.components.SelectionDomain
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayFilterPill
import com.example.ui.components.SwayPinBadge
import com.example.ui.components.SwaySectionHeader
import com.example.ui.components.SwaySegmentedStripedBar
import com.example.ui.components.SwaySelectionCheckBadge
import com.example.ui.components.SwayStripedProgressBar
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.SwayVerticalBarChart
import com.example.ui.components.swayPressScale
import com.example.ui.components.swaySelectableCardBorder
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint

fun goalIconForKey(key: String): ImageVector = when (key) {
    "school" -> Icons.Rounded.School
    "menu_book" -> Icons.AutoMirrored.Rounded.MenuBook
    "smartphone" -> Icons.Rounded.Smartphone
    "fitness" -> Icons.Rounded.FitnessCenter
    else -> Icons.Rounded.Flag
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    uiState: GoalsUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: (TransformOrigin) -> Unit,
    onMoreClick: () -> Unit,
    onPeriodClick: (GoalPeriod) -> Unit,
    onGoalClick: (GoalProgressSummary) -> Unit,
    onQuickLog: (GoalProgressSummary) -> Unit,
    onTogglePin: (GoalProgressSummary) -> Unit,
    onRequestDeleteGoal: (GoalProgressSummary) -> Unit,
    selectionMode: Boolean,
    selectedGoalIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSeeAllGoals: () -> Unit,
    onAddGoal: () -> Unit,
    onFocusCardClick: () -> Unit,
    onActivityDateChange: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    var showActivityDatePicker by remember { mutableStateOf(false) }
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
    val period = uiState.selectedPeriod
    val periodDone = uiState.periodGoalsCompleted
    val periodTotal = uiState.periodGoalsTotal
    val periodPct = uiState.periodAveragePercent
    val periodProgress = (periodPct / 100f).coerceIn(0f, 1f)

    val activityDateSeed = if (uiState.activityDateMillis > 0L) uiState.activityDateMillis else DateUtils.startOfDayMillis()
    if (showActivityDatePicker) {
        val tzOffset = TimeZone.getDefault().getOffset(activityDateSeed)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = activityDateSeed + tzOffset)
        DatePickerDialog(
            onDismissRequest = { showActivityDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.surfaceRaised),
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val localOffset = TimeZone.getDefault().getOffset(utcMillis)
                            onActivityDateChange(DateUtils.startOfDayMillis(utcMillis - localOffset))
                        }
                        showActivityDatePicker = false
                    },
                ) { Text("Select", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showActivityDatePicker = false }) {
                    Text("Cancel", color = colors.onSurfaceMuted)
                }
            },
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surfaceRaised,
                    titleContentColor = colors.onSurface,
                    headlineContentColor = colors.onSurface,
                    weekdayContentColor = colors.onSurfaceMuted,
                    subheadContentColor = colors.onSurfaceMuted,
                    navigationContentColor = colors.onSurface,
                    yearContentColor = colors.onSurface,
                    currentYearContentColor = colors.primary,
                    selectedYearContentColor = colors.onPrimary,
                    selectedYearContainerColor = colors.primary,
                    dayContentColor = colors.onSurface,
                    selectedDayContentColor = colors.onPrimary,
                    selectedDayContainerColor = colors.primary,
                    todayContentColor = colors.primary,
                    todayDateBorderColor = colors.primary,
                    dividerColor = colors.borderSubtle,
                ),
            )
        }
    }

    val periodTitle = when (period) {
        GoalPeriod.WEEKLY -> "Weekly Goal"
        GoalPeriod.DAILY -> "Daily Goal"
        GoalPeriod.MONTHLY -> "Monthly Goal"
        GoalPeriod.ONE_TIME -> "All Goals"
    }
    val focusSubLabel = when (period) {
        GoalPeriod.WEEKLY, GoalPeriod.ONE_TIME -> "This week"
        GoalPeriod.DAILY -> "Today"
        GoalPeriod.MONTHLY -> "This month"
    }

    val segments = remember(uiState.activityDayBuckets, colors) {
        val totalDoneWeek = uiState.activityDayBuckets.sumOf { it.count }
        val totalActiveWeek = uiState.activityDayBuckets.sumOf { it.totalCount }
        val denom = maxOf(totalDoneWeek, totalActiveWeek, 1).toFloat()
        uiState.activityDayBuckets.filter { it.count > 0 }.map { bucket ->
            BarSegment(
                fraction = bucket.count.toFloat() / denom,
                color = colors.accentForTint(SwayTint.fromKey(bucket.colorKey)),
            )
        }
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
                bottom = contentPadding.calculateBottomPadding() + 156.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar: Search + three-dot Sort (replaced Add User button per spec)
            if (!selectionMode) {
                item(key = "goals_header", contentType = "header") {
                    val searchOrigin = remember { mutableStateOf(TransformOrigin.Center) }
                    SwayTopHeader(
                        onProfileClick = onProfileClick,
                        firstActionIcon = Icons.Rounded.Search,
                        firstActionDescription = stringResource(R.string.cd_search),
                        onFirstActionClick = { onSearchClick(searchOrigin.value) },
                        firstActionTag = "goals_search_button",
                        onFirstActionOrigin = { searchOrigin.value = it },
                        secondActionIcon = Icons.Rounded.MoreHoriz,
                        secondActionDescription = stringResource(R.string.cd_more_options),
                        onSecondActionClick = onMoreClick,
                        secondActionTag = "goals_more_button",
                    )
                }
            } else {
                item(key = "goals_sel_spacer") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }

            // Title
            item(key = "goals_title", contentType = "title") {
                Text(
                    text = stringResource(R.string.productivity_and_goal),
                    style = SwayTextStyles.headlineLg,
                    color = colors.onSurface,
                )
            }

            // Period pills
            item(key = "goals_periods", contentType = "filter_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "p_weekly", contentType = "filter_pill") {
                        SwayFilterPill(
                            text = GoalPeriod.WEEKLY.label,
                            selected = period == GoalPeriod.WEEKLY,
                            leadingIcon = Icons.AutoMirrored.Rounded.TrendingUp,
                            onClick = { onPeriodClick(GoalPeriod.WEEKLY) },
                            testTag = "goal_period_weekly",
                        )
                    }
                    item(key = "p_daily", contentType = "filter_pill") {
                        SwayFilterPill(
                            text = GoalPeriod.DAILY.label,
                            selected = period == GoalPeriod.DAILY,
                            leadingIcon = Icons.Rounded.Adjust,
                            onClick = { onPeriodClick(GoalPeriod.DAILY) },
                            testTag = "goal_period_daily",
                        )
                    }
                    item(key = "p_monthly", contentType = "filter_pill") {
                        SwayFilterPill(
                            text = GoalPeriod.MONTHLY.label,
                            selected = period == GoalPeriod.MONTHLY,
                            leadingIcon = Icons.Rounded.Bolt,
                            onClick = { onPeriodClick(GoalPeriod.MONTHLY) },
                            testTag = "goal_period_monthly",
                        )
                    }
                }
            }

            // Period Goal Summary Card (goals completed + average %)
            item(key = "goals_period_summary", contentType = "period_summary") {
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
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = periodTitle,
                            style = SwayTextStyles.titleLg,
                            color = colors.onSurface,
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    val next = when (period) {
                                        GoalPeriod.WEEKLY -> GoalPeriod.DAILY
                                        GoalPeriod.DAILY -> GoalPeriod.MONTHLY
                                        GoalPeriod.MONTHLY, GoalPeriod.ONE_TIME -> GoalPeriod.WEEKLY
                                    }
                                    onPeriodClick(next)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) colors.surfaceRaised else colors.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = "Cycle period",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Stay consistent and measure your progress every single day",
                        style = SwayTextStyles.bodyMd,
                        color = colors.onSurfaceMuted,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                    SwayStripedProgressBar(progress = periodProgress, height = 14.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Goals $periodDone/$periodTotal",
                            style = SwayTextStyles.labelMd.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurfaceMuted,
                        )
                        Text(
                            text = "$periodPct% Average",
                            style = SwayTextStyles.labelMd.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.onSurface,
                        )
                    }
                }
            }

            // Pinned goals inside the active Daily / Weekly / Monthly subtab (hidden when empty)
            if (uiState.pinnedPeriodGoalSummaries.isNotEmpty()) {
                item(key = "goals_pinned_list", contentType = "pinned_goals_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Pinned",
                            style = SwayTextStyles.titleMd,
                            color = colors.onSurface,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            uiState.pinnedPeriodGoalSummaries.forEach { summary ->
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
            }

            // My Goals placed BEFORE Daily Activity so "See All" is comfortably above the floating FAB at scroll=0!
            item(key = "goals_list", contentType = "goals_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SwaySectionHeader(
                        title = "My Goals",
                        actionText = stringResource(R.string.see_all),
                        onActionClick = onSeeAllGoals,
                        actionTag = "see_all_goals_button",
                    )
                    if (uiState.goalsPreview.isEmpty()) {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Flag,
                            title = when {
                                uiState.pinnedPeriodGoalSummaries.isNotEmpty() -> "All goals are pinned"
                                uiState.hasGoals -> "No ${period.label.lowercase()} goals"
                                else -> "No goals set yet"
                            },
                            subtitle = "Track a habit, fitness target, skill, or project milestone.",
                            actionLabel = "Add Goal",
                            onActionClick = onAddGoal,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            uiState.goalsPreview.forEach { summary ->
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
            }

            // Daily Activity Card (goals-only counts for the chosen date)
            item(key = "goals_daily_activity", contentType = "daily_activity") {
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
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Activity",
                                style = SwayTextStyles.titleLg,
                                color = colors.onSurface,
                            )
                            Text(
                                text = uiState.todayShortDate,
                                style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = { showActivityDatePicker = true }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) colors.surfaceRaised else colors.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = stringResource(R.string.cd_pick_date),
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Completed",
                                style = SwayTextStyles.bodySm,
                                color = colors.onSurfaceMuted,
                            )
                            Text(
                                text = uiState.activityCompletedTasks.toString(),
                                style = SwayTextStyles.statLg,
                                color = colors.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total",
                                style = SwayTextStyles.bodySm,
                                color = colors.onSurfaceMuted,
                            )
                            Text(
                                text = uiState.activityTotalTasks.toString(),
                                style = SwayTextStyles.statLg,
                                color = colors.onSurface,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SwaySegmentedStripedBar(segments = segments, height = 28.dp)
                    Spacer(modifier = Modifier.height(16.dp))

                    val buckets = uiState.activityDayBuckets
                    val left = remember(buckets) { buckets.take(4) }
                    val right = remember(buckets) { buckets.drop(4) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            left.forEach { b -> LegendItem(b.label, b.count, colors.accentForTint(SwayTint.fromKey(b.colorKey))) }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            right.forEach { b -> LegendItem(b.label, b.count, colors.accentForTint(SwayTint.fromKey(b.colorKey))) }
                        }
                    }
                }
            }

            // Focus Time Card (tappable to open Timer + Manual + History sheet)
            item(key = "goals_focus", contentType = "focus_card") {
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val timerActive = uiState.focusTimerState.status != FocusTimerStatus.IDLE
                Row(
                    modifier = Modifier
                        .testTag("focus_time_card")
                        .fillMaxWidth()
                        .swayPressScale(pressed)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.largeCardSurface)
                        .border(
                            width = if (colors.isDark) 1.dp else 0.dp,
                            color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                            shape = RoundedCornerShape(24.dp),
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            role = Role.Button,
                            onClick = onFocusCardClick,
                        )
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timerActive) "Focus Timer Active" else "Focus Time",
                            style = SwayTextStyles.titleMd,
                            color = if (timerActive) colors.seeAll else colors.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.focusTotalLabel,
                            style = SwayTextStyles.headlineMd.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurface,
                        )
                        Text(
                            text = "$focusSubLabel \u2022 Tap to open timer",
                            style = SwayTextStyles.bodySm,
                            color = colors.onSurfaceMuted,
                        )
                    }
                    SwayVerticalBarChart(
                        bars = uiState.focusBars,
                        barHeight = 64.dp,
                        barWidth = 12.dp,
                        spacing = 8.dp,
                    )
                }
            }

            // Current Streak (tasks completed OR goals logged OR focus session saved)
            item(key = "goals_streak", contentType = "streak_card") {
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
                    Text(
                        text = "Current Streak",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "\uD83D\uDD25 ${uiState.streakDays} ${if (uiState.streakDays == 1) "Day" else "Days"}",
                        style = SwayTextStyles.headlineMd,
                        color = colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        uiState.weekDayLetters.forEachIndexed { idx, letter ->
                            val checked = uiState.weekStreakChecks.getOrElse(idx) { false }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (checked) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(colors.barVerticalGradient),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Completed",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    val dashColor = colors.onSurfaceMuted.copy(alpha = 0.4f)
                                    Spacer(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .drawWithCache {
                                                val stroke = Stroke(
                                                    width = 2.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                                                )
                                                onDrawBehind {
                                                    drawCircle(color = dashColor, style = stroke)
                                                }
                                            },
                                    )
                                }
                                Text(
                                    text = letter,
                                    style = SwayTextStyles.labelSm,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }
                    }
                }
            }

            // Achievements (keeps existing rules, persists unlocked badges, shows progress & locked state)
            item(key = "goals_achievements", contentType = "achievements") {
                val ach = uiState.achievements
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Achievements",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AchievementBadgeCard(
                            title = "Early Bird",
                            subtitle = if (ach.earlyBirdUnlocked) "Unlocked" else "${ach.earlyBirdDaysCount.coerceAtMost(5)}/5 <9 AM",
                            icon = Icons.Rounded.WorkspacePremium,
                            iconTint = colors.accentYellow,
                            iconBg = colors.cardYellow,
                            cardBg = colors.surfaceCard,
                            unlocked = ach.earlyBirdUnlocked,
                            modifier = Modifier.weight(1f),
                        )
                        AchievementBadgeCard(
                            title = "Task Master",
                            subtitle = if (ach.taskMasterUnlocked) "Unlocked" else "${ach.goalTargetsReachedCount.coerceAtMost(20)}/20",
                            icon = Icons.Rounded.MilitaryTech,
                            iconTint = colors.brandPurple,
                            iconBg = colors.cardLavender,
                            cardBg = colors.surfaceCard,
                            unlocked = ach.taskMasterUnlocked,
                            modifier = Modifier.weight(1f),
                        )
                        AchievementBadgeCard(
                            title = "Deep Focus",
                            subtitle = if (ach.deepFocusUnlocked) "Unlocked" else "${(ach.totalFocusMinutes / 60).coerceAtMost(10)}/10h",
                            icon = Icons.Rounded.Timer,
                            iconTint = colors.accentBlue,
                            iconBg = colors.cardBlue,
                            cardBg = colors.surfaceCard,
                            unlocked = ach.deepFocusUnlocked,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, count: Int, dotColor: Color) {
    val colors = SwayTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (count > 0) dotColor else colors.borderSubtle),
            )
            Text(
                text = label,
                style = SwayTextStyles.bodySm,
                color = colors.onSurfaceMuted,
            )
        }
        Text(
            text = count.toString().padStart(2, '0'),
            style = SwayTextStyles.bodySm.copy(
                fontWeight = if (count > 0) FontWeight.Medium else FontWeight.Normal,
                fontFeatureSettings = "tnum",
            ),
            color = if (count > 0) colors.onSurface else colors.onSurfaceMuted,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalRowCard(
    summary: GoalProgressSummary,
    onClick: () -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: ((Rect) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    isPreview: Boolean = false,
) {
    val goal = summary.goal
    val colors = SwayTheme.colors
    val tint = SwayTint.fromKey(goal.colorKey)
    val isCustom = com.example.ui.theme.isCustomColorKey(goal.colorKey)
    val cardBg = colors.cardForKey(goal.colorKey)
    val iconColor = colors.accentForKey(goal.colorKey)
    val iconBg = if (isCustom || tint == SwayTint.LAVENDER) {
        if (colors.isDark) colors.surfaceRaised else colors.surface
    } else {
        colors.cardForTint(tint)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val meta = when (goal.goalType) {
        GoalType.PROJECT -> "${summary.currentValue.toInt()}/${summary.targetValue.toInt()} milestones"
        GoalType.HABIT -> if (goal.isYesNo) {
            if (summary.isComplete) "Done today" else goal.goalPeriod.label
        } else {
            "${formatGoalAmount(summary.currentValue)}/${formatGoalAmount(summary.targetValue)} ${goal.unit}"
        }
        GoalType.FITNESS -> "${formatGoalAmount(summary.currentValue)}/${formatGoalAmount(summary.targetValue)} ${goal.unit}"
        GoalType.STUDY -> "${formatGoalAmount(summary.currentValue)}/${formatGoalAmount(summary.targetValue)} ${goal.unit}"
    }

    Row(
        modifier = modifier
            .then(if (isPreview) Modifier else Modifier.onGloballyPositioned { coordsRef = it })
            .testTag("goal_card_${goal.id}")
            .fillMaxWidth()
            .swayPressScale(pressed && !isPreview)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .swaySelectableCardBorder(selected = isSelected && !isPreview, accentColor = colors.pinIconColor)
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
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = goalIconForKey(goal.iconKey),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = goal.title,
                    style = SwayTextStyles.titleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (goal.isPinned && !selectionMode) {
                    SwayPinBadge()
                }
            }
            Text(
                text = "${goal.goalType.label} \u2022 $meta",
                style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SwayStripedProgressBar(
                    progress = summary.progressFraction,
                    height = 8.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${summary.progressPercent}%",
                    style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        // Quick "+" log button (48dp touch target) — shows selection check badge in multi-select mode
        Box(
            modifier = Modifier
                .size(48.dp)
                .testTag("goal_quick_log_${goal.id}")
                .clip(CircleShape)
                .clickable(enabled = !selectionMode && !isPreview, role = Role.Button, onClick = onQuickLog),
            contentAlignment = Alignment.Center,
        ) {
            if (selectionMode && !isPreview) {
                SwaySelectionCheckBadge(selected = isSelected)
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (summary.isComplete) colors.primary else iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (summary.isComplete) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = "Quick log ${goal.title}",
                        tint = if (summary.isComplete) colors.onPrimary else iconColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementBadgeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    cardBg: Color,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val reduceMotion = SwayTheme.reduceMotion
    // Single gentle pop + hard haptic when a locked badge transitions to unlocked.
    val popScale = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    val prevUnlocked = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(unlocked) }
    androidx.compose.runtime.LaunchedEffect(unlocked) {
        if (unlocked && !prevUnlocked.value) {
            haptics.hard()
            if (!reduceMotion) {
                popScale.snapTo(1f)
                popScale.animateTo(1.12f, SwayMotion.stateSpec(false, 140))
                popScale.animateTo(1f, SwayMotion.badgePopSpec(false))
            }
        }
        prevUnlocked.value = unlocked
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .alpha(if (unlocked) 1f else 0.62f)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(
                width = if (colors.isDark) 1.dp else 0.dp,
                color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                shape = RoundedCornerShape(24.dp),
            )
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (unlocked) iconBg else if (colors.isDark) colors.surfaceRaised else iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (unlocked) icon else Icons.Rounded.Lock,
                contentDescription = if (unlocked) "$title unlocked" else "$title locked",
                tint = if (unlocked) iconTint else colors.onSurfaceMuted,
                modifier = Modifier.size(if (unlocked) 28.dp else 22.dp),
            )
        }
        Text(
            text = title,
            style = SwayTextStyles.labelMd,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
            color = if (unlocked) colors.seeAll else colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
