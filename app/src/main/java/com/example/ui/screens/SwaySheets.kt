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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ThemeMode
import com.example.ui.SortOrder
import com.example.ui.components.SwayPrimaryButton
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    userName: String,
    themeMode: ThemeMode,
    hasSampleData: Boolean,
    onSaveName: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onClearSampleData: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var draftName by rememberSaveable(userName) { mutableStateOf(userName) }
    var showConfirmClear by rememberSaveable { mutableStateOf(false) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_default_avatar)
    } else {
        null
    }
    val avatarSizePx = remember(density) { with(density) { 52.dp.roundToPx() } }
    val avatarRequest = remember(context, avatarSizePx) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_default_avatar)
            .size(avatarSizePx)
            .crossfade(false)
            .build()
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = colors.surfaceRaised,
            title = {
                Text(
                    text = stringResource(R.string.clear_sample_confirm_title),
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.clear_sample_confirm_body),
                    style = SwayTextStyles.bodyMd,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClear = false
                        onClearSampleData()
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.delete), color = colors.accentPink)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text(stringResource(R.string.cancel), color = colors.onSurfaceMuted)
                }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = Color.Black.copy(alpha = 0.4f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AsyncImage(
                    model = avatarRequest,
                    contentDescription = stringResource(R.string.cd_avatar),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.borderSubtle, CircleShape),
                )
                Column {
                    Text(
                        text = userName.ifBlank { "Friend" },
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.profile_title),
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            // Editable Name
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Display name", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(40) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (draftName.isNotBlank() && draftName.trim() != userName) {
                                    onSaveName(draftName)
                                }
                                focusManager.clearFocus()
                                keyboard?.hide()
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedContainerColor = colors.surfaceCard,
                            unfocusedContainerColor = colors.surfaceCard,
                        ),
                        modifier = Modifier.weight(1f).testTag("profile_name_input"),
                    )
                    SwayPrimaryButton(
                        text = stringResource(R.string.save),
                        enabled = draftName.isNotBlank() && draftName.trim() != userName,
                        onClick = {
                            onSaveName(draftName)
                            focusManager.clearFocus()
                            keyboard?.hide()
                        },
                        testTag = "profile_name_save",
                    )
                }
            }

            // Theme selector: System / Light / Dark
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Appearance", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.surfaceCard)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                    ).forEach { (mode, labelRes) ->
                        val active = themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("theme_${mode.key}")
                                .clip(CircleShape)
                                .background(if (active) colors.primary else Color.Transparent)
                                .clickable(role = Role.RadioButton) { onThemeChange(mode) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = SwayTextStyles.labelLg.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (active) Color.White else colors.onSurfaceMuted,
                            )
                        }
                    }
                }
            }

            // Clear sample data
            if (hasSampleData) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_sample_data_button")
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.cardPink)
                        .clickable(role = Role.Button) { showConfirmClear = true }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = colors.accentPink,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(R.string.clear_sample_data),
                        style = SwayTextStyles.labelLg,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}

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
        scrimColor = Color.Black.copy(alpha = 0.4f),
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
    Row(
        modifier = modifier
            .testTag("quick_create_${label.lowercase()}")
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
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
    current: SortOrder,
    onSelect: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = Color.Black.copy(alpha = 0.4f),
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
            Text("Sort items", style = SwayTextStyles.titleLg, color = colors.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            SortOrder.entries.forEach { order ->
                val active = order == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) colors.cardLavender else colors.surfaceCard)
                        .clickable(role = Role.RadioButton) {
                            onSelect(order)
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = order.label,
                        style = SwayTextStyles.labelLg,
                        color = if (active) colors.primary else colors.onSurface,
                    )
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFocusTimeSheet(
    onLogMinutes: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val presets = listOf(15, 25, 45, 60, 90, 120)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = Color.Black.copy(alpha = 0.4f),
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
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text("Add focus time", style = SwayTextStyles.titleLg, color = colors.onSurface)
                    Text("Log a deep work session for today", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                }
            }

            presets.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { mins ->
                        val label = if (mins >= 60 && mins % 60 == 0) "${mins / 60}h" else "${mins}m"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("focus_preset_$mins")
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.cardLavender)
                                .clickable(role = Role.Button) {
                                    onLogMinutes(mins)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+ $label",
                                style = SwayTextStyles.titleMd.copy(fontFeatureSettings = "tnum"),
                                color = colors.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
