package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FocusSessionEntity
import com.example.data.FocusTimerStatus
import com.example.data.GoalEntity
import com.example.data.GoalType
import com.example.data.PersistedFocusTimerState
import com.example.data.SortOrder
import com.example.data.SwaySaveRules
import com.example.ui.FocusSessionDisplayItem
import com.example.ui.components.SwayDeleteConfirmDialog
import com.example.ui.components.SwayFilterPill
import com.example.ui.components.SwayPrimaryButton
import com.example.ui.components.swayAnimatedFieldColors
import com.example.ui.components.swayTapBubble
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCreateSheet(
    onCreateNote: () -> Unit,
    onCreateTask: () -> Unit,
    onCreateEvent: () -> Unit,
    onCreateGoal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = colors.dialogScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Quick Create",
                style = SwayTextStyles.titleLg,
                color = colors.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickCreateTile("Note", Icons.Rounded.Description, colors.cardLavender, colors.primary, { onDismiss(); onCreateNote() }, Modifier.weight(1f))
                QuickCreateTile("Task", Icons.AutoMirrored.Rounded.Assignment, colors.cardYellow, colors.accentYellow, { onDismiss(); onCreateTask() }, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickCreateTile("Event", Icons.Rounded.Event, colors.cardPink, colors.accentPink, { onDismiss(); onCreateEvent() }, Modifier.weight(1f))
                QuickCreateTile("Goal", Icons.Rounded.Flag, colors.cardBlue, colors.accentBlue, { onDismiss(); onCreateGoal() }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun QuickCreateTile(
    label: String,
    icon: ImageVector,
    bg: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    Row(
        modifier = modifier
            .testTag("quick_create_${label.lowercase()}")
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .swayTapBubble(enabled = true)
            .clickable(role = Role.Button, onClick = { haptics.soft(); onClick() })
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = SwayTextStyles.labelLg, color = colors.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortOptionsSheet(
    title: String = "Sort items",
    current: SortOrder,
    onSelect: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    // Distinct dark-theme selected state: #333333 row, #BEA1FF border, filled #BEA1FF radio with #121212 tick.
    val activeBg = colors.surfacePressed
    val activeAccent = colors.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = colors.dialogScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = SwayTextStyles.titleLg, color = colors.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            SortOrder.entries.forEach { order ->
                val active = order == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) activeBg else colors.surfaceCard)
                        .border(
                            width = if (active) 1.5.dp else 0.dp,
                            color = if (active) activeAccent else Color.Transparent,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .semantics { this.selected = active }
                        .clickable(role = Role.RadioButton) {
                            haptics.soft()
                            onSelect(order)
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = order.label,
                        style = SwayTextStyles.labelLg.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = colors.onSurface,
                    )
                    if (active) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(activeAccent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, colors.onSurfaceMuted.copy(alpha = 0.55f), CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimeSheet(
    timerState: PersistedFocusTimerState,
    goals: List<GoalEntity>,
    history: List<FocusSessionDisplayItem>,
    onStartTimer: (minutes: Int, linkedGoalId: Long?) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: (saveElapsed: Boolean) -> Unit,
    onLogManual: (minutes: Int, linkedGoalId: Long?, note: String, onDone: () -> Unit) -> Unit,
    onDeleteSession: (FocusSessionEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    var activeTab by rememberSaveable { mutableStateOf("timer") } // "timer" | "manual" | "history"
    var selectedGoalId by rememberSaveable(goals.size) {
        mutableStateOf(
            timerState.linkedGoalId?.takeIf { id -> goals.any { it.id == id } }
                ?: goals.firstOrNull()?.id?.takeIf { goals.size == 1 },
        )
    }
    val hasValidGoalSelection = selectedGoalId != null && goals.any { it.id == selectedGoalId }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(25) }
    var customMinutesText by rememberSaveable { mutableStateOf("") }
    var manualMinutesText by rememberSaveable { mutableStateOf("") }
    var manualNote by rememberSaveable { mutableStateOf("") }
    var isSavingManual by remember { mutableStateOf(false) }
    var isCustomMinFocused by remember { mutableStateOf(false) }
    var isManualMinFocused by remember { mutableStateOf(false) }
    var isManualNoteFocused by remember { mutableStateOf(false) }
    var showCustomFocusField by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteSession by remember { mutableStateOf<FocusSessionDisplayItem?>(null) }
    var hadRemainingSeconds by remember { mutableStateOf(false) }
    val presetMinutesRowState = rememberLazyListState()

    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerState.status) {
        while (timerState.status == FocusTimerStatus.RUNNING) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
    }

    val remainingSec = timerState.remainingSeconds(nowMs)
    LaunchedEffect(remainingSec, timerState.status) {
        if (timerState.status == FocusTimerStatus.RUNNING && remainingSec > 0) {
            hadRemainingSeconds = true
        } else if (remainingSec == 0 && hadRemainingSeconds) {
            hadRemainingSeconds = false
            haptics.hard()
        }
    }
    val presetMinutes = listOf(15, 25, 45, 60)

    pendingDeleteSession?.let { item ->
        SwayDeleteConfirmDialog(
            itemName = "${item.durationLabel} (${item.dateLabel})",
            title = "Delete focus session?",
            onConfirm = {
                pendingDeleteSession = null
                onDeleteSession(item.session)
            },
            onDismiss = { pendingDeleteSession = null },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = colors.dialogScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.cardLavender),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (colors.isDark) colors.brandPurple else colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text("Focus Time", style = SwayTextStyles.titleLg, color = colors.onSurface)
                    Text("Timer, manual entry & session history", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { SwayFilterPill("Timer", activeTab == "timer", { activeTab = "timer" }, testTag = "focus_tab_timer") }
                item { SwayFilterPill("Manual", activeTab == "manual", { activeTab = "manual" }, testTag = "focus_tab_manual") }
                item { SwayFilterPill("History (${history.size})", activeTab == "history", { activeTab = "history" }, testTag = "focus_tab_history") }
            }

            when (activeTab) {
                "timer" -> {
                    val isIdle = timerState.status == FocusTimerStatus.IDLE
                    val isRunning = timerState.status == FocusTimerStatus.RUNNING

                    if (isIdle) {
                        LazyRow(state = presetMinutesRowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = "__focus_custom__") {
                                SwayFilterPill(
                                    text = "+ Custom",
                                    selected = showCustomFocusField || customMinutesText.isNotBlank(),
                                    onClick = { showCustomFocusField = true },
                                    testTag = "focus_timer_preset_custom",
                                )
                            }
                            items(presetMinutes) { mins ->
                                SwayFilterPill(
                                    text = "${mins}m",
                                    selected = !showCustomFocusField && customMinutesText.isBlank() && selectedMinutes == mins,
                                    onClick = {
                                        selectedMinutes = mins
                                        customMinutesText = ""
                                        showCustomFocusField = false
                                    },
                                    testTag = "focus_timer_preset_$mins",
                                )
                            }
                        }
                        if (showCustomFocusField || customMinutesText.isNotBlank()) {
                            OutlinedTextField(
                                value = customMinutesText,
                                onValueChange = { customMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Custom minutes (1–300)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(16.dp),
                                colors = swayAnimatedFieldColors(isFocused = isCustomMinFocused),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isCustomMinFocused = it.isFocused },
                            )
                        }
                        if (goals.isEmpty()) {
                            Text(
                                text = "Create a goal first",
                                style = SwayTextStyles.labelMd,
                                color = colors.danger,
                            )
                        } else {
                            Text("Choose a goal *", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(goals, key = { it.id }) { g ->
                                    SwayFilterPill(g.title, selectedGoalId == g.id, { selectedGoalId = g.id })
                                }
                            }
                        }
                        val effectiveMin = customMinutesText.toIntOrNull()?.coerceIn(1, 300) ?: selectedMinutes
                        val validCustom = customMinutesText.isBlank() || (customMinutesText.toIntOrNull() ?: 0) in 1..300
                        SwayPrimaryButton(
                            text = if (goals.isEmpty()) "Create a goal first" else "Start ${effectiveMin}m Timer",
                            enabled = validCustom && hasValidGoalSelection,
                            onClick = { if (hasValidGoalSelection) onStartTimer(effectiveMin, selectedGoalId) },
                            testTag = "focus_start_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        // Active or paused timer readout
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.largeCardSurface)
                                .border(
                                    width = if (colors.isDark) 1.dp else 0.dp,
                                    color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                                    shape = RoundedCornerShape(24.dp),
                                )
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val mm = remainingSec / 60
                            val ss = remainingSec % 60
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = String.format(java.util.Locale.US, "%02d:%02d", mm, ss),
                                    style = SwayTextStyles.statLg.copy(fontFeatureSettings = "tnum"),
                                    color = colors.onSurface,
                                )
                                val linkedName = goals.firstOrNull { it.id == timerState.linkedGoalId }?.title
                                Text(
                                    text = buildString {
                                        append(if (isRunning) "Focusing…" else "Paused")
                                        if (!linkedName.isNullOrBlank()) append(" \u2022 $linkedName")
                                    },
                                    style = SwayTextStyles.bodySm,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SwayPrimaryButton(
                                text = if (isRunning) "Pause" else "Resume",
                                onClick = { if (isRunning) onPauseTimer() else onResumeTimer() },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { onStopTimer(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, colors.borderSubtle, CircleShape),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Stop", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                "manual" -> {
                    val parsedMin = manualMinutesText.toIntOrNull()
                    val isValid = parsedMin != null && parsedMin in 1..600 && hasValidGoalSelection
                    val canSave = SwaySaveRules.computeCanSave(
                        isNew = true,
                        isValid = isValid,
                        isDirty = true,
                        isSaving = isSavingManual,
                    )
                    OutlinedTextField(
                        value = manualMinutesText,
                        onValueChange = { manualMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Minutes (1–600)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = swayAnimatedFieldColors(isFocused = isManualMinFocused),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isManualMinFocused = it.isFocused }
                            .testTag("focus_manual_minutes_input"),
                    )
                    OutlinedTextField(
                        value = manualNote,
                        onValueChange = { manualNote = it.take(120) },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = swayAnimatedFieldColors(isFocused = isManualNoteFocused),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isManualNoteFocused = it.isFocused },
                    )
                    if (goals.isEmpty()) {
                        Text(
                            text = "Create a goal first",
                            style = SwayTextStyles.labelMd,
                            color = colors.danger,
                        )
                    } else {
                        Text("Choose a goal *", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(goals, key = { it.id }) { g ->
                                SwayFilterPill(g.title, selectedGoalId == g.id, { selectedGoalId = g.id })
                            }
                        }
                    }
                    SwayPrimaryButton(
                        text = if (goals.isEmpty()) "Create a goal first" else "Save Session",
                        enabled = canSave,
                        isSaving = isSavingManual,
                        onClick = {
                            if (canSave && parsedMin != null) {
                                isSavingManual = true
                                onLogManual(parsedMin, selectedGoalId, manualNote) {
                                    isSavingManual = false
                                    manualMinutesText = ""
                                    manualNote = ""
                                    activeTab = "history"
                                }
                            }
                        },
                        testTag = "focus_manual_save_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                "history" -> {
                    if (history.isEmpty()) {
                        Text(
                            "No focus sessions logged yet.",
                            style = SwayTextStyles.bodyMd,
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceCard),
                        ) {
                            history.take(30).forEachIndexed { idx, item ->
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
                                            text = item.durationLabel,
                                            style = SwayTextStyles.labelLg.copy(fontFeatureSettings = "tnum"),
                                            color = colors.onSurface,
                                        )
                                        val sub = buildList {
                                            add(item.dateLabel)
                                            if (!item.linkedGoalTitle.isNullOrBlank()) add(item.linkedGoalTitle)
                                            if (item.session.note.isNotBlank()) add(item.session.note)
                                        }.joinToString(" \u2022 ")
                                        Text(sub, style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { haptics.soft(); pendingDeleteSession = item }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete session", tint = colors.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < history.take(30).lastIndex) {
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
