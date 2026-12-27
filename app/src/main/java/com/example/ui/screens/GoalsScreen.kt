package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoalEntity
import com.example.data.GoalPeriod
import com.example.ui.GoalsUiState
import com.example.ui.components.BarSegment
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayFilterPill
import com.example.ui.components.SwaySectionHeader
import com.example.ui.components.SwaySegmentedStripedBar
import com.example.ui.components.SwayStripedProgressBar
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.SwayVerticalBarChart
import com.example.ui.components.swayPressScale
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint

private val WEEK_DAY_LETTERS = listOf("S", "M", "T", "W", "T", "F", "S")
private val LEFT_BUCKET_INDICES = listOf(6, 0, 1, 2)
private val RIGHT_BUCKET_INDICES = listOf(3, 4, 5)

fun goalIconForKey(key: String): ImageVector = when (key) {
    "school" -> Icons.Rounded.School
    "menu_book" -> Icons.AutoMirrored.Rounded.MenuBook
    "smartphone" -> Icons.Rounded.Smartphone
    "fitness" -> Icons.Rounded.FitnessCenter
    else -> Icons.Rounded.Flag
}

@Composable
fun GoalsScreen(
    uiState: GoalsUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onInviteClick: () -> Unit,
    onPeriodClick: (GoalPeriod) -> Unit,
    onGoalClick: (GoalEntity) -> Unit,
    onSeeAllGoals: () -> Unit,
    onAddGoal: () -> Unit,
    onFocusCardClick: () -> Unit,
    onDateJumpClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val period = uiState.selectedPeriod
    val periodDone = uiState.periodCompletedTasks
    val periodTotal = uiState.periodTotalTasks
    val periodProgress = uiState.periodProgress
    val periodPct = uiState.periodPercent

    val periodTitle = when (period) {
        GoalPeriod.WEEKLY -> "Weekly Goal"
        GoalPeriod.DAILY -> "Daily Goal"
        GoalPeriod.MONTHLY -> "Monthly Goal"
    }
    val focusSubLabel = when (period) {
        GoalPeriod.WEEKLY -> "This week"
        GoalPeriod.DAILY -> "Today"
        GoalPeriod.MONTHLY -> "This month"
    }

    val segments = remember(uiState.periodDayBuckets, periodTotal, colors) {
        val denom = periodTotal.coerceAtLeast(1).toFloat()
        uiState.periodDayBuckets.filter { it.count > 0 }.map { bucket ->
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
                bottom = contentPadding.calculateBottomPadding() + 128.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top bar
            item(key = "goals_header", contentType = "header") {
                SwayTopHeader(
                    onProfileClick = onProfileClick,
                    firstActionIcon = Icons.Rounded.Search,
                    firstActionDescription = stringResource(R.string.cd_search),
                    onFirstActionClick = onSearchClick,
                    firstActionTag = "goals_search_button",
                    secondActionIcon = Icons.Rounded.PersonAdd,
                    secondActionDescription = stringResource(R.string.cd_invite_collaborators),
                    onSecondActionClick = onInviteClick,
                    secondActionTag = "goals_invite_button",
                )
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

            // Weekly / Period Goal Card
            item(key = "goals_period_summary", contentType = "period_summary") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardLavender)
                        .padding(20.dp),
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
                                        GoalPeriod.MONTHLY -> GoalPeriod.WEEKLY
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
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                    SwayStripedProgressBar(progress = periodProgress, height = 14.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Task $periodDone/$periodTotal",
                            style = SwayTextStyles.labelMd.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurfaceMuted,
                        )
                        Text(
                            text = "$periodPct% Completed",
                            style = SwayTextStyles.labelMd.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.onSurface,
                        )
                    }
                }
            }

            // Daily Activity Card (title strictly "Daily Activity" per design prompt)
            item(key = "goals_daily_activity", contentType = "daily_activity") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardLavender)
                        .padding(20.dp),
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
                                text = "${uiState.todayShortDate} (${uiState.focusTotalLabel})",
                                style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onDateJumpClick),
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
                                text = "Completed Task",
                                style = SwayTextStyles.bodySm,
                                color = colors.onSurfaceMuted,
                            )
                            Text(
                                text = periodDone.toString(),
                                style = SwayTextStyles.statLg,
                                color = colors.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Task",
                                style = SwayTextStyles.bodySm,
                                color = colors.onSurfaceMuted,
                            )
                            Text(
                                text = periodTotal.toString(),
                                style = SwayTextStyles.statLg,
                                color = colors.onSurface,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SwaySegmentedStripedBar(segments = segments, height = 28.dp)
                    Spacer(modifier = Modifier.height(16.dp))

                    val buckets = uiState.periodDayBuckets
                    val left = remember(buckets) { LEFT_BUCKET_INDICES.mapNotNull { buckets.getOrNull(it) } }
                    val right = remember(buckets) { RIGHT_BUCKET_INDICES.mapNotNull { buckets.getOrNull(it) } }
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

            // My Goals
            item(key = "goals_list", contentType = "goals_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SwaySectionHeader(
                        title = "My Goals",
                        actionText = stringResource(R.string.see_all),
                        onActionClick = onSeeAllGoals,
                        actionTag = "see_all_goals_button",
                    )
                    if (!uiState.hasGoals) {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Flag,
                            title = "No goals set yet",
                            subtitle = "Track a habit, course, or milestone to watch it grow.",
                            actionLabel = "Add Goal",
                            onActionClick = onAddGoal,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            uiState.goalsPreview.forEach { goal ->
                                GoalRowCard(goal = goal, onClick = { onGoalClick(goal) })
                            }
                        }
                    }
                }
            }

            // Focus Time Card (tappable to log focus time)
            item(key = "goals_focus", contentType = "focus_card") {
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                Row(
                    modifier = Modifier
                        .testTag("focus_time_card")
                        .fillMaxWidth()
                        .swayPressScale(pressed)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardLavender)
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
                            text = "Focus Time",
                            style = SwayTextStyles.titleMd,
                            color = colors.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.focusTotalLabel,
                            style = SwayTextStyles.headlineMd.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurface,
                        )
                        Text(
                            text = "$focusSubLabel \u2022 Tap to log",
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

            // Current Streak
            item(key = "goals_streak", contentType = "streak_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardLavender)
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
                        WEEK_DAY_LETTERS.forEachIndexed { idx, letter ->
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

            // Achievements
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
                            subtitle = if (ach.earlyBirdUnlocked) "Unlocked" else "Before 8 AM",
                            icon = Icons.Rounded.WorkspacePremium,
                            iconTint = colors.accentYellow,
                            iconBg = colors.cardYellow,
                            cardBg = if (colors.isDark) colors.cardLavender else colors.surfaceCard,
                            unlocked = ach.earlyBirdUnlocked,
                            modifier = Modifier.weight(1f),
                        )
                        AchievementBadgeCard(
                            title = "Task Master",
                            subtitle = if (ach.taskMasterUnlocked) "Unlocked" else "${ach.completedTaskCount}/50",
                            icon = Icons.Rounded.MilitaryTech,
                            iconTint = colors.brandPurple,
                            iconBg = colors.cardLavender,
                            cardBg = if (colors.isDark) colors.cardBlue else colors.surfaceCard,
                            unlocked = ach.taskMasterUnlocked,
                            modifier = Modifier.weight(1f),
                        )
                        AchievementBadgeCard(
                            title = "Deep Focus",
                            subtitle = if (ach.deepFocusUnlocked) "Unlocked" else "${ach.totalFocusMinutes / 60}/10h",
                            icon = Icons.Rounded.Timer,
                            iconTint = colors.accentBlue,
                            iconBg = colors.cardBlue,
                            cardBg = if (colors.isDark) colors.cardBlue else colors.surfaceCard,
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

@Composable
fun GoalRowCard(
    goal: GoalEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val tint = SwayTint.fromKey(goal.colorKey)
    val iconColor = colors.accentForTint(tint)
    val iconBg = if (tint == SwayTint.LAVENDER) {
        if (colors.isDark) colors.surfaceRaised else colors.surface
    } else {
        colors.cardForTint(tint)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = modifier
            .testTag("goal_card_${goal.id}")
            .fillMaxWidth()
            .swayPressScale(pressed)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.cardLavender)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = goal.title,
                style = SwayTextStyles.titleMd,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SwayStripedProgressBar(
                    progress = goal.progressFraction,
                    height = 10.dp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${goal.progressPercent}% Completed",
                    style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    softWrap = false,
                )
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
    Column(
        modifier = modifier
            .alpha(if (unlocked) 1f else 0.62f)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (unlocked) iconTint else colors.onSurfaceMuted,
                modifier = Modifier.size(28.dp),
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
            color = if (unlocked) colors.primary else colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
