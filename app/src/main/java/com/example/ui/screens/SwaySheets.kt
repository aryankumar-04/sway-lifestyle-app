package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.SortOrder
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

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
