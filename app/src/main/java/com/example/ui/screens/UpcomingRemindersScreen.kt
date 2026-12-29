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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.UpcomingReminderItem
import com.example.ui.components.SwayEmptyCard
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

@Composable
fun UpcomingRemindersScreen(
    reminders: List<UpcomingReminderItem>,
    contentPadding: PaddingValues,
    onItemClick: (UpcomingReminderItem) -> Unit,
    onTurnOffReminder: (UpcomingReminderItem) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    BackHandler(onBack = onBack)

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
                Text("Reminders", style = SwayTextStyles.titleLg, color = colors.onSurface)
                Spacer(modifier = Modifier.size(48.dp))
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (reminders.isEmpty()) {
                    item(key = "rem_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.NotificationsOff,
                            title = "No upcoming reminders",
                            subtitle = "Turn on reminders in any task, event, or goal to see them scheduled here.",
                        )
                    }
                } else {
                    items(
                        items = reminders,
                        key = { it.id },
                        contentType = { "reminder_row" },
                    ) { item ->
                        val icon = when (item.type) {
                            "task" -> Icons.Rounded.AssignmentTurnedIn
                            "event" -> Icons.Rounded.Event
                            else -> Icons.Rounded.Flag
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceCard)
                                .border(
                                    width = if (colors.isDark) 1.dp else 0.dp,
                                    color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .clickable(role = Role.Button) { onItemClick(item) }
                                .heightIn(min = 64.dp)
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardForKey(item.colorKey)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = colors.accentForKey(item.colorKey),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = SwayTextStyles.labelLg,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.typeLabel} \u2022 ${item.whenLabel}",
                                    style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                    color = colors.onSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onTurnOffReminder(item) }) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsOff,
                                    contentDescription = "Turn off reminder",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
