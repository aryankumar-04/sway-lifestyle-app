package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.GoalLogEntity
import com.example.data.GoalMilestoneEntity
import com.example.data.GoalProgressSummary
import com.example.data.GoalType
import com.example.data.SwaySaveRules
import com.example.data.formatGoalAmount
import com.example.ui.components.SwayDeleteConfirmDialog
import com.example.ui.components.SwayPrimaryButton
import com.example.ui.components.SwayStripedProgressBar
import com.example.ui.components.swayAnimatedFieldColors
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

@Composable
fun GoalDetailsScreen(
    summary: GoalProgressSummary,
    contentPadding: PaddingValues,
    onEditGoal: () -> Unit,
    onAddLog: (amount: Double, note: String) -> Unit,
    onDeleteLog: (GoalLogEntity) -> Unit,
    onAddMilestone: (String) -> Unit,
    onToggleMilestone: (GoalMilestoneEntity) -> Unit,
    onDeleteMilestone: (GoalMilestoneEntity) -> Unit,
    onSwapMilestones: (GoalMilestoneEntity, GoalMilestoneEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val goal = summary.goal
    var showLogDialog by remember { mutableStateOf(false) }
    var showAddMilestone by remember { mutableStateOf(false) }
    var logAmountText by remember { mutableStateOf("1") }
    var logNote by remember { mutableStateOf("") }
    var milestoneTitle by remember { mutableStateOf("") }
    var pendingDeleteLog by remember { mutableStateOf<GoalLogEntity?>(null) }
    var pendingDeleteMilestone by remember { mutableStateOf<GoalMilestoneEntity?>(null) }

    BackHandler(onBack = onBack)

    pendingDeleteLog?.let { log ->
        SwayDeleteConfirmDialog(
            itemName = "+${formatGoalAmount(log.amount)} ${goal.unit} (${DateUtils.formatMediumDate(log.dateMillis)})",
            title = "Delete goal log?",
            onConfirm = {
                pendingDeleteLog = null
                onDeleteLog(log)
            },
            onDismiss = { pendingDeleteLog = null },
        )
    }

    pendingDeleteMilestone?.let { milestone ->
        SwayDeleteConfirmDialog(
            itemName = milestone.title,
            title = "Delete milestone?",
            onConfirm = {
                pendingDeleteMilestone = null
                onDeleteMilestone(milestone)
            },
            onDismiss = { pendingDeleteMilestone = null },
        )
    }

    if (showLogDialog) {
        val parsed = logAmountText.toDoubleOrNull()
        val canSave = parsed != null && parsed > 0.0
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Log progress", style = SwayTextStyles.titleLg, color = colors.onSurface) },
            text = {
                var amtFocused by remember { mutableStateOf(false) }
                var noteFocused by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = logAmountText,
                        onValueChange = { logAmountText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                        label = { Text("Amount (${goal.unit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = swayAnimatedFieldColors(isFocused = amtFocused),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { amtFocused = it.isFocused },
                    )
                    OutlinedTextField(
                        value = logNote,
                        onValueChange = { logNote = it.take(120) },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = swayAnimatedFieldColors(isFocused = noteFocused),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { noteFocused = it.isFocused },
                    )
                }
            },
            confirmButton = {
                SwayPrimaryButton(
                    text = "Log",
                    enabled = canSave,
                    onClick = {
                        if (parsed != null && parsed > 0.0) {
                            onAddLog(parsed, logNote)
                            logAmountText = "1"
                            logNote = ""
                            showLogDialog = false
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) {
                    Text("Cancel", color = colors.onSurfaceMuted)
                }
            },
        )
    }

    if (showAddMilestone) {
        val canAdd = SwaySaveRules.computeCanSave(isNew = true, isValid = milestoneTitle.trim().isNotEmpty(), isDirty = true)
        AlertDialog(
            onDismissRequest = { showAddMilestone = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Add milestone", style = SwayTextStyles.titleLg, color = colors.onSurface) },
            text = {
                var msFocused by remember { mutableStateOf(false) }
                OutlinedTextField(
                    value = milestoneTitle,
                    onValueChange = { milestoneTitle = it.take(80) },
                    label = { Text("Milestone title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = swayAnimatedFieldColors(isFocused = msFocused),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { msFocused = it.isFocused },
                )
            },
            confirmButton = {
                SwayPrimaryButton(
                    text = "Add",
                    enabled = canAdd,
                    onClick = {
                        if (canAdd) {
                            onAddMilestone(milestoneTitle.trim())
                            milestoneTitle = ""
                            showAddMilestone = false
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddMilestone = false }) {
                    Text("Cancel", color = colors.onSurfaceMuted)
                }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.onSurface,
                    )
                }
                Text(
                    text = "Goal Details",
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                )
                IconButton(onClick = onEditGoal) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit goal",
                        tint = colors.primary,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero Summary Card
                item(key = "gd_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.cardForKey(goal.colorKey))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) colors.surfaceRaised else colors.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = goalIconForKey(goal.iconKey),
                                    contentDescription = null,
                                    tint = colors.accentForKey(goal.colorKey),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.title, style = SwayTextStyles.headlineMd, color = colors.onSurface)
                                val meta = buildList {
                                    add(goal.goalType.label)
                                    add(goal.goalPeriod.label)
                                    if (goal.activityName.isNotBlank()) add(goal.activityName)
                                }.joinToString(" \u2022 ")
                                Text(meta, style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                            }
                        }
                        if (goal.description.isNotBlank()) {
                            Text(goal.description, style = SwayTextStyles.bodyMd, color = colors.onSurfaceMuted)
                        }
                        SwayStripedProgressBar(progress = summary.progressFraction, height = 12.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val progressText = if (goal.goalType == GoalType.PROJECT) {
                                "${summary.currentValue.toInt()} / ${summary.targetValue.toInt()} milestones"
                            } else {
                                "${formatGoalAmount(summary.currentValue)} / ${formatGoalAmount(summary.targetValue)} ${goal.unit}"
                            }
                            Text(progressText, style = SwayTextStyles.labelMd.copy(fontFeatureSettings = "tnum"), color = colors.onSurfaceMuted)
                            Text("${summary.progressPercent}%", style = SwayTextStyles.labelMd.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = colors.onSurface)
                        }
                    }
                }

                // Streaks Row
                item(key = "gd_streaks") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceCard)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Current Streak", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                            Text(
                                "\uD83D\uDD25 ${summary.currentStreak}d",
                                style = SwayTextStyles.headlineMd.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurface,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceCard)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Best Streak", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                            Text(
                                "\uD83C\uDFC6 ${summary.bestStreak}d",
                                style = SwayTextStyles.headlineMd.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurface,
                            )
                        }
                    }
                }

                // Action Button (Log Progress or Add Milestone)
                item(key = "gd_action") {
                    if (goal.goalType == GoalType.PROJECT) {
                        SwayPrimaryButton(
                            text = "Add Milestone",
                            onClick = { showAddMilestone = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        SwayPrimaryButton(
                            text = if (goal.goalType == GoalType.HABIT && goal.isYesNo) {
                                if (summary.isComplete) "Logged for period" else "Mark Done"
                            } else {
                                "Log Progress"
                            },
                            enabled = !(goal.goalType == GoalType.HABIT && goal.isYesNo && summary.isComplete),
                            onClick = {
                                if (goal.goalType == GoalType.HABIT && goal.isYesNo) {
                                    onAddLog(1.0, "Completed")
                                } else {
                                    showLogDialog = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Milestones Section (Project goals)
                if (goal.goalType == GoalType.PROJECT) {
                    item(key = "gd_ms_head") {
                        Text("Milestones", style = SwayTextStyles.titleMd, color = colors.onSurface)
                    }
                    if (summary.milestones.isEmpty()) {
                        item(key = "gd_ms_empty") {
                            Text("No milestones yet. Add your first step above.", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                        }
                    } else {
                        items(summary.milestones.indices.toList(), key = { "ms_${summary.milestones[it].id}" }) { idx ->
                            val m = summary.milestones[idx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceCard)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Checkbox) {
                                            haptics.soft()
                                            onToggleMilestone(m)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (m.isDone) colors.primary else Color.Transparent)
                                            .border(2.dp, if (m.isDone) colors.primary else colors.onSurfaceMuted.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (m.isDone) Icon(Icons.Rounded.Check, null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text(
                                    text = m.title,
                                    style = SwayTextStyles.bodyMd.copy(
                                        textDecoration = if (m.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    color = if (m.isDone) colors.onSurfaceMuted else colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (idx > 0) {
                                    IconButton(onClick = { haptics.soft(); onSwapMilestones(m, summary.milestones[idx - 1]) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.onSurfaceMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < summary.milestones.lastIndex) {
                                    IconButton(onClick = { haptics.soft(); onSwapMilestones(m, summary.milestones[idx + 1]) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.onSurfaceMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { haptics.soft(); pendingDeleteMilestone = m }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete milestone", tint = colors.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // History Section (with delete / undo)
                if (goal.goalType != GoalType.PROJECT) {
                    item(key = "gd_hist_head") {
                        Text("History", style = SwayTextStyles.titleMd, color = colors.onSurface)
                    }
                    if (summary.allLogs.isEmpty()) {
                        item(key = "gd_hist_empty") {
                            Text("No progress logged yet.", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                        }
                    } else {
                        item(key = "gd_hist_card") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surfaceCard),
                            ) {
                                summary.allLogs.forEachIndexed { idx, log ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "+${formatGoalAmount(log.amount)} ${goal.unit}",
                                                style = SwayTextStyles.labelLg.copy(fontFeatureSettings = "tnum"),
                                                color = colors.onSurface,
                                            )
                                            val meta = buildList {
                                                add(DateUtils.formatMediumDate(log.dateMillis))
                                                if (log.note.isNotBlank()) add(log.note)
                                            }.joinToString(" \u2022 ")
                                            Text(meta, style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { haptics.soft(); pendingDeleteLog = log }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log", tint = colors.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < summary.allLogs.lastIndex) {
                                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
