package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CUSTOM_OPTION_MAX_LENGTH
import com.example.data.DateUtils
import com.example.data.SwayDefaults
import com.example.data.SwaySaveRules
import java.util.Calendar
import com.example.ui.theme.CharcoalDisabledAlpha
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.contrastInkFor
import com.example.ui.theme.parseCustomColor

val CustomChipPaletteHex = listOf(
    "#8B5CF6",
    "#3B82F6",
    "#EF4444",
    "#F59E0B",
    "#22C55E",
    "#EC4899",
    "#14B8A6",
    "#6366F1",
)

@Composable
fun SwayDiscardChangesDialog(
    title: String = "Discard changes?",
    body: String = "Your unsaved edits will be lost.",
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = SwayTheme.colors
    val dangerColor = colors.danger
    AlertDialog(
        onDismissRequest = onKeepEditing,
        containerColor = colors.surfaceRaised,
        title = {
            Text(text = title, style = SwayTextStyles.titleLg, color = colors.onSurface)
        },
        text = {
            Text(text = body, style = SwayTextStyles.bodyMd, color = colors.onSurfaceMuted)
        },
        confirmButton = {
            TextButton(
                onClick = onDiscard,
                modifier = Modifier.testTag("discard_confirm_button"),
            ) {
                Text("Discard", color = dangerColor, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepEditing,
                modifier = Modifier.testTag("discard_keep_editing_button"),
            ) {
                Text("Keep editing", color = colors.onSurfaceMuted)
            }
        },
    )
}

@Composable
fun CustomOptionDialog(
    title: String,
    existingNames: Collection<String>,
    onConfirm: (name: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit,
    label: String = "Name",
    initialName: String = "",
    initialColorHex: String = "#8B5CF6",
    showColorPicker: Boolean = false,
    isEditing: Boolean = false,
    confirmLabel: String = if (isEditing) "Save" else "Add",
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val reduceMotion = SwayTheme.reduceMotion
    var name by rememberSaveable { mutableStateOf(initialName) }
    var colorHex by rememberSaveable { mutableStateOf(initialColorHex) }
    var isSaving by remember { mutableStateOf(false) }
    var isNameFocused by remember { mutableStateOf(false) }

    val validation = remember(name, existingNames, initialName, isEditing) {
        SwaySaveRules.validateCustomName(
            raw = name,
            existingNames = existingNames,
            editingOriginalName = if (isEditing) initialName else null,
            maxLength = CUSTOM_OPTION_MAX_LENGTH,
        )
    }
    val isValid = validation is SwaySaveRules.CustomNameResult.Valid
    val isDirty = SwaySaveRules.textDiffers(name, initialName) ||
        (showColorPicker && !colorHex.equals(initialColorHex, ignoreCase = true))
    val canSave = SwaySaveRules.computeCanSave(
        isNew = !isEditing,
        isValid = isValid,
        isDirty = isDirty,
        isSaving = isSaving,
    )

    val submit: () -> Unit = {
        if (canSave && validation is SwaySaveRules.CustomNameResult.Valid) {
            isSaving = true
            onConfirm(validation.cleaned, colorHex)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text(text = title, style = SwayTextStyles.titleLg, color = colors.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(CUSTOM_OPTION_MAX_LENGTH) },
                    label = { Text(label) },
                    singleLine = true,
                    isError = name.isNotBlank() && validation is SwaySaveRules.CustomNameResult.Invalid,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val err = (validation as? SwaySaveRules.CustomNameResult.Invalid)?.errorMessage
                            Text(
                                text = if (name.isNotBlank() && err != null) err else "",
                                style = SwayTextStyles.labelSm,
                                color = colors.danger,
                            )
                            Text(
                                text = "${name.length}/$CUSTOM_OPTION_MAX_LENGTH",
                                style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                                color = colors.onSurfaceMuted,
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    colors = swayAnimatedFieldColors(
                        isFocused = isNameFocused,
                        isError = name.isNotBlank() && validation is SwaySaveRules.CustomNameResult.Invalid,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isNameFocused = it.isFocused }
                        .testTag("custom_option_name_input"),
                )

                if (showColorPicker) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Color", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CustomChipPaletteHex, key = { it }) { hex ->
                                val c = parseCustomColor(hex) ?: colors.primary
                                val active = colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (active) 2.dp else 0.dp,
                                            color = if (active) colors.onSurface else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .swayTapBubble(enabled = true)
                                        .clickable(role = Role.RadioButton) {
                                            haptics.soft()
                                            colorHex = hex
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected color",
                                            tint = contrastInkFor(c),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val confirmAlpha by animateFloatAsState(
                targetValue = if (canSave || isSaving) 1f else CharcoalDisabledAlpha,
                animationSpec = SwayMotion.stateSpec(reduceMotion),
                label = "custom_option_confirm_alpha",
            )
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .graphicsLayer { alpha = confirmAlpha }
                    .clip(CircleShape)
                    .background(colors.primary)
                    .swayTapBubble(enabled = canSave)
                    .clickable(
                        enabled = canSave,
                        role = Role.Button,
                        onClick = {
                            if (canSave) {
                                haptics.soft()
                                submit()
                            }
                        },
                    )
                    .padding(horizontal = 20.dp)
                    .testTag("custom_option_save_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isSaving) "Saving…" else confirmLabel,
                    style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onPrimary,
                    maxLines = 1,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.onSurfaceMuted)
            }
        },
    )
}

/**
 * Shared delete confirmation dialog in Sway's style.
 * Shows the item name, "Cancel", and a red "Delete". Nothing is deleted until confirmed.
 */
@Composable
fun SwayDeleteConfirmDialog(
    itemName: String,
    title: String = "Delete this item?",
    body: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val dangerColor = colors.danger
    val displayName = itemName.trim().ifBlank { "this item" }
    val resolvedBody = body ?: "\"$displayName\" will be deleted."

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text(text = title, style = SwayTextStyles.titleLg, color = colors.onSurface)
        },
        text = {
            Text(
                text = resolvedBody,
                style = SwayTextStyles.bodyMd,
                color = colors.onSurfaceMuted,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("delete_confirm_button"),
            ) {
                Text("Delete", color = dangerColor, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("delete_cancel_button"),
            ) {
                Text("Cancel", color = colors.onSurfaceMuted)
            }
        },
    )
}

enum class ReminderUnit(val label: String, val multiplierMinutes: Int) {
    MINUTES("Minutes", 1),
    HOURS("Hours", 60),
    DAYS("Days", 1440),
}

/**
 * Dialog for picking a custom "X minutes/hours/days before" reminder for tasks and events.
 * Validates against past times via [isOffsetPast].
 */
@Composable
fun CustomReminderOffsetDialog(
    initialOffsetMinutes: Int?,
    isOffsetPast: (Int) -> Boolean,
    onConfirm: (offsetMinutes: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val reduceMotion = SwayTheme.reduceMotion
    val (initVal, initUnit) = remember(initialOffsetMinutes) {
        when {
            initialOffsetMinutes == null || initialOffsetMinutes <= 0 -> "15" to ReminderUnit.MINUTES
            initialOffsetMinutes % 1440 == 0 -> (initialOffsetMinutes / 1440).toString() to ReminderUnit.DAYS
            initialOffsetMinutes % 60 == 0 -> (initialOffsetMinutes / 60).toString() to ReminderUnit.HOURS
            else -> initialOffsetMinutes.toString() to ReminderUnit.MINUTES
        }
    }
    var numberText by rememberSaveable { mutableStateOf(initVal) }
    var selectedUnit by rememberSaveable { mutableStateOf(initUnit) }
    var isFocused by remember { mutableStateOf(false) }

    val parsedNum = numberText.toIntOrNull()
    val totalMinutes = if (parsedNum != null && parsedNum in 1..9999) {
        (parsedNum.toLong() * selectedUnit.multiplierMinutes).coerceAtMost(365L * 1440L).toInt()
    } else {
        null
    }
    val tooBig = parsedNum != null && parsedNum.toLong() * selectedUnit.multiplierMinutes > 365L * 1440L
    val isPast = totalMinutes != null && !tooBig && isOffsetPast(totalMinutes)
    val errorText = when {
        numberText.isNotBlank() && (parsedNum == null || parsedNum < 1) -> "Enter a number greater than 0."
        tooBig -> "Choose up to 365 days before."
        isPast -> "That reminder time has already passed."
        else -> null
    }
    val canConfirm = totalMinutes != null && !tooBig && !isPast

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text("Custom reminder", style = SwayTextStyles.titleLg, color = colors.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = numberText,
                    onValueChange = { numberText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Before") },
                    singleLine = true,
                    isError = errorText != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(16.dp),
                    colors = swayAnimatedFieldColors(isFocused = isFocused, isError = errorText != null),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("custom_reminder_number_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReminderUnit.entries, key = { it.name }) { unit ->
                        val active = unit == selectedUnit
                        val bg = if (active) colors.primary else colors.surfaceCard
                        val fg = if (active) colors.onPrimary else colors.onSurface
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(1.dp, if (active) colors.primary else colors.borderSubtle, CircleShape)
                                .clickable(role = Role.RadioButton) {
                                    haptics.soft()
                                    selectedUnit = unit
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(unit.label, style = SwayTextStyles.labelMd, color = fg, maxLines = 1)
                        }
                    }
                }
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = SwayTextStyles.bodySm,
                        color = colors.danger,
                    )
                }
            }
        },
        confirmButton = {
            val confirmAlpha by animateFloatAsState(
                targetValue = if (canConfirm) 1f else CharcoalDisabledAlpha,
                animationSpec = SwayMotion.stateSpec(reduceMotion),
                label = "custom_reminder_confirm_alpha",
            )
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .graphicsLayer { alpha = confirmAlpha }
                    .clip(CircleShape)
                    .background(colors.primary)
                    .clickable(enabled = canConfirm, role = Role.Button) {
                        if (totalMinutes != null) {
                            haptics.soft()
                            onConfirm(totalMinutes)
                        }
                    }
                    .padding(horizontal = 20.dp)
                    .testTag("custom_reminder_save_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Set",
                    style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onPrimary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.onSurfaceMuted)
            }
        },
    )
}

/**
 * Dialog for picking a custom Goal reminder: any time of day + repeat days.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomGoalReminderDialog(
    initialTimeMinutes: Int,
    initialDaysMask: Int,
    is24Hour: Boolean,
    isNoUpcomingTrigger: (timeMinutes: Int, daysMask: Int) -> Boolean,
    onConfirm: (timeMinutes: Int, daysMask: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    var timeMin by rememberSaveable { mutableIntStateOf(initialTimeMinutes) }
    var daysMask by rememberSaveable { mutableIntStateOf(initialDaysMask) }
    var showTimePicker by remember { mutableStateOf(false) }

    val noUpcoming = isNoUpcomingTrigger(timeMin, daysMask)

    if (showTimePicker) {
        val state = rememberTimePickerState(initialHour = timeMin / 60, initialMinute = timeMin % 60, is24Hour = is24Hour)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.surfaceRaised,
            confirmButton = {
                TextButton(
                    onClick = {
                        timeMin = state.hour * 60 + state.minute
                        showTimePicker = false
                    },
                ) { Text("Set Time", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel", color = colors.onSurfaceMuted) } },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surfaceCard,
                        selectorColor = colors.primary,
                        containerColor = colors.surfaceRaised,
                        periodSelectorSelectedContainerColor = colors.primary,
                        periodSelectorSelectedContentColor = colors.onPrimary,
                        periodSelectorUnselectedContainerColor = colors.surfaceCard,
                        periodSelectorUnselectedContentColor = colors.onSurfaceMuted,
                        timeSelectorSelectedContainerColor = colors.surfacePressed,
                        timeSelectorSelectedContentColor = colors.onSurface,
                        timeSelectorUnselectedContainerColor = colors.surfaceCard,
                        timeSelectorUnselectedContentColor = colors.onSurfaceMuted,
                        clockDialSelectedContentColor = colors.onPrimary,
                        clockDialUnselectedContentColor = colors.onSurface,
                    ),
                )
            },
        )
    }

    val dayChips = listOf(
        Calendar.SUNDAY to "S",
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = {
            Text("Custom reminder", style = SwayTextStyles.titleLg, color = colors.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Time of day", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { showTimePicker = true }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = DateUtils.formatMinutesOfDay(is24Hour, timeMin),
                            style = SwayTextStyles.labelLg.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Repeat days", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        dayChips.forEach { (dow, letter) ->
                            val bit = 1 shl (dow - 1)
                            val active = (daysMask and bit) != 0
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (active) colors.primary else colors.surfaceCard)
                                    .border(1.dp, if (active) colors.primary else colors.borderSubtle, CircleShape)
                                    .clickable(role = Role.Checkbox) {
                                        haptics.soft()
                                        daysMask = SwayDefaults.toggleDayBit(daysMask, dow)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(letter, style = SwayTextStyles.labelSm, color = if (active) colors.onPrimary else colors.onSurfaceMuted)
                            }
                        }
                    }
                    Text(
                        text = SwayDefaults.formatDaysMask(daysMask),
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                    )
                }
                if (noUpcoming) {
                    Text(
                        text = "That reminder time has already passed for the selected days.",
                        style = SwayTextStyles.bodySm,
                        color = colors.danger,
                    )
                }
            }
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .graphicsLayer { alpha = if (!noUpcoming) 1f else CharcoalDisabledAlpha }
                    .clip(CircleShape)
                    .background(colors.primary)
                    .clickable(enabled = !noUpcoming, role = Role.Button) {
                        haptics.soft()
                        onConfirm(timeMin, daysMask)
                    }
                    .padding(horizontal = 20.dp)
                    .testTag("custom_goal_reminder_save_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Set",
                    style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onPrimary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.onSurfaceMuted)
            }
        },
    )
}
