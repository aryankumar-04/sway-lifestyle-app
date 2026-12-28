package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.EventEntity
import com.example.data.GoalEntity
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.ui.SearchUiState
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayFab
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint

@Composable
fun SearchOverlayScreen(
    query: String,
    searchState: SearchUiState,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onQueryChange: (String) -> Unit,
    onNoteClick: (NoteEntity) -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onEventClick: (EventEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)

    BackHandler {
        if (imeVisible) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            onBack()
        }
    }

    // Local text field state keeps keystroke feedback instantaneous while ViewModel debounces filtering by 300ms
    var localQuery by rememberSaveable { mutableStateOf(query) }
    val normalizedLocalQuery = localQuery.trim().lowercase()
    val isSearchPending = searchState.isSearching || searchState.settledQuery != normalizedLocalQuery
    val matchingNotes = searchState.matchingNotes
    val matchingTasks = searchState.matchingTasks
    val matchingEvents = searchState.matchingEvents

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .pointerInput(imeVisible) {
                detectTapGestures {
                    if (imeVisible) {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                // Single inset application from Scaffold(safeDrawing)
                .padding(
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        ) {
            OutlinedTextField(
                value = localQuery,
                onValueChange = { next ->
                    val capped = next.take(80)
                    localQuery = capped
                    onQueryChange(capped)
                },
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (localQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                localQuery = ""
                                onQueryChange("")
                            },
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("global_search_input"),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(dismissOnScroll),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isSearchPending && matchingNotes.isEmpty() && matchingTasks.isEmpty() && matchingEvents.isEmpty()) {
                    item(key = "search_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Search,
                            title = "No matches found",
                            subtitle = "Try another keyword for notes, tasks, or events.",
                        )
                    }
                }
                if (matchingNotes.isNotEmpty()) {
                    item(key = "sn_head", contentType = "section_heading") {
                        Text("Notes", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = matchingNotes,
                        key = { "sn_${it.id}" },
                        contentType = { "search_row" },
                    ) { note ->
                        SearchRow(
                            title = note.title,
                            subtitle = note.notebook.ifBlank { "Note" },
                            icon = Icons.Rounded.Description,
                            tintKey = note.colorKey,
                            onClick = { onNoteClick(note) },
                        )
                    }
                }
                if (matchingTasks.isNotEmpty()) {
                    item(key = "st_head", contentType = "section_heading") {
                        Text("Tasks", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = matchingTasks,
                        key = { "st_${it.id}" },
                        contentType = { "search_row" },
                    ) { task ->
                        SearchRow(
                            title = task.title,
                            subtitle = if (task.isDone) "Completed" else task.tag,
                            icon = Icons.Rounded.AssignmentTurnedIn,
                            tintKey = task.colorKey,
                            onClick = { onTaskClick(task) },
                        )
                    }
                }
                if (matchingEvents.isNotEmpty()) {
                    item(key = "se_head", contentType = "section_heading") {
                        Text("Events", style = SwayTextStyles.titleMd, color = colors.onSurfaceMuted)
                    }
                    items(
                        items = matchingEvents,
                        key = { "se_${it.event.id}" },
                        contentType = { "search_row" },
                    ) { item ->
                        SearchRow(
                            title = item.event.title,
                            subtitle = item.shortDateText,
                            icon = Icons.Rounded.Event,
                            tintKey = item.event.colorKey,
                            onClick = { onEventClick(item.event) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tintKey: String,
    onClick: () -> Unit,
) {
    val colors = SwayTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceCard)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.cardForKey(tintKey)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentForKey(tintKey),
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = SwayTextStyles.labelLg,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = SwayTextStyles.bodySm,
                color = colors.onSurfaceMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AllActivityScreen(
    activities: List<ActivityEntry>,
    contentPadding: PaddingValues,
    onItemClick: (ActivityEntry) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = colors.onSurface)
                }
                Text("Recent Activity", style = SwayTextStyles.titleLg, color = colors.onSurface)
                Spacer(modifier = Modifier.size(48.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (activities.isEmpty()) {
                    item(key = "act_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Description,
                            title = "No activity yet",
                            subtitle = "Your notes, tasks, and events will appear here.",
                        )
                    }
                } else {
                    items(
                        items = activities,
                        key = { it.id },
                        contentType = { "activity_row" },
                    ) { entry ->
                        val icon = when (entry.type) {
                            ActivityType.NOTE -> Icons.Rounded.Description
                            ActivityType.TASK -> Icons.Rounded.AssignmentTurnedIn
                            ActivityType.EVENT -> Icons.Rounded.Event
                        }
                        SearchRow(
                            title = entry.title,
                            subtitle = entry.subtitle,
                            icon = icon,
                            tintKey = entry.colorKey,
                            onClick = { onItemClick(entry) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AllGoalsScreen(
    goals: List<GoalEntity>,
    contentPadding: PaddingValues,
    onGoalClick: (GoalEntity) -> Unit,
    onAddGoal: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = colors.onSurface)
                }
                Text("All Goals", style = SwayTextStyles.titleLg, color = colors.onSurface)
                Spacer(modifier = Modifier.size(48.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (goals.isEmpty()) {
                    item(key = "all_goals_empty", contentType = "empty_card") {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Flag,
                            title = "No goals yet",
                            subtitle = "Create a goal to track steady progress over time.",
                            actionLabel = "Add Goal",
                            onActionClick = onAddGoal,
                        )
                    }
                } else {
                    items(
                        items = goals,
                        key = { "ag_${it.id}" },
                        contentType = { "goal_card" },
                    ) { goal ->
                        GoalRowCard(goal = goal, onClick = { onGoalClick(goal) })
                    }
                }
            }
        }

        SwayFab(
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_goal),
            onClick = onAddGoal,
            testTag = "all_goals_add_fab",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = contentPadding.calculateBottomPadding() + 24.dp),
        )
    }
}
