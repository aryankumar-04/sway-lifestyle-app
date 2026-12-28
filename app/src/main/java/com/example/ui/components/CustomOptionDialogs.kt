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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.data.CUSTOM_OPTION_MAX_LENGTH
import com.example.data.SwaySaveRules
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
    val dangerColor = if (colors.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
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
                                color = Color(0xFFEF4444),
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
                targetValue = if (canSave || isSaving) 1f else 0.4f,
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
                    color = Color.White,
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
