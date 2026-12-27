package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.ui.CreateUiState
import com.example.ui.components.CreateHeroCubesArt
import com.example.ui.components.CreateHeroLayersArt
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwaySectionHeader
import com.example.ui.components.SwayStripedProgressBar
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.swayPressScale
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint

@Immutable
data class NoteTemplate(
    val title: String,
    val body: String,
    val tag: String,
    val notebook: String,
    val colorKey: String,
)

private val dailyTips = listOf(
    "Small steps every day build big results.",
    "Write one clear priority before checking messages.",
    "Short focus blocks beat long distracted hours.",
    "Capture messy ideas first, polish them later.",
)

val swayTemplates = listOf(
    NoteTemplate(
        title = "Meeting Notes",
        body = "Attendees:\n\nAgenda:\n• \n\nAction Items:\n• ",
        tag = "Work",
        notebook = "Work",
        colorKey = "lavender",
    ),
    NoteTemplate(
        title = "Study Plan",
        body = "Topic:\n\nKey Goals:\n• \n\nReview Schedule:\n• ",
        tag = "Study",
        notebook = "College",
        colorKey = "yellow",
    ),
    NoteTemplate(
        title = "Daily Journal",
        body = "Grateful for:\n• \n\nTop focus today:\n• \n\nReflection:\n",
        tag = "Personal",
        notebook = "Personal",
        colorKey = "blue",
    ),
    NoteTemplate(
        title = "To-Do List",
        body = "Must do:\n☐ \n☐ \n\nLater:\n☐ ",
        tag = "Productive",
        notebook = "Personal",
        colorKey = "pink",
    ),
)

@Composable
fun CreateScreen(
    uiState: CreateUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onNewNote: () -> Unit,
    onNewTask: () -> Unit,
    onNewNotebookNote: () -> Unit,
    onNewEvent: () -> Unit,
    onComingSoon: () -> Unit,
    onSaveQuickIdea: (String) -> Unit,
    onActivityClick: (ActivityEntry) -> Unit,
    onSeeAllActivity: () -> Unit,
    onTemplateClick: (NoteTemplate) -> Unit,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    var quickIdea by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)
    val greetingName = uiState.userName.ifBlank { "Friend" }
    val dailyTip = dailyTips[uiState.dailyTipIndex % dailyTips.size]

    BackHandler(enabled = imeVisible) {
        focusManager.clearFocus()
        keyboard?.hide()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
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
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .nestedScroll(dismissOnScroll),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + (if (imeVisible) 20.dp else 128.dp),
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Top bar
            item(key = "create_header", contentType = "header") {
                SwayTopHeader(
                    onProfileClick = onProfileClick,
                    greetingText = "Hi, $greetingName \uD83D\uDC4B",
                    firstActionIcon = Icons.Rounded.Search,
                    firstActionDescription = stringResource(R.string.cd_search),
                    onFirstActionClick = onSearchClick,
                    firstActionTag = "create_search_button",
                    secondActionIcon = Icons.Rounded.Notifications,
                    secondActionDescription = stringResource(R.string.cd_notifications),
                    onSecondActionClick = onNotificationsClick,
                    secondActionTag = "create_bell_button",
                )
            }

            // Title & date
            item(key = "create_title", contentType = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.my_sway),
                        style = SwayTextStyles.headlineLg,
                        color = colors.onSurface,
                    )
                    Text(
                        text = uiState.todayDateLabel,
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            // Hero Action Grid (New Note / New Task)
            item(key = "create_hero_grid", contentType = "hero_grid") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeroCreateTile(
                        subtitle = "Create",
                        title = "New Note",
                        backgroundColor = colors.brandPurple,
                        onClick = onNewNote,
                        testTag = "hero_new_note",
                        modifier = Modifier.weight(1f),
                        art = {
                            CreateHeroLayersArt(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 8.dp, y = 8.dp),
                            )
                        },
                    )
                    HeroCreateTile(
                        subtitle = "Create",
                        title = "New Task",
                        backgroundColor = colors.accentYellow,
                        onClick = onNewTask,
                        testTag = "hero_new_task",
                        modifier = Modifier.weight(1f),
                        art = {
                            CreateHeroCubesArt(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 8.dp, y = 8.dp),
                            )
                        },
                    )
                }
            }

            // Profile Setup Banner
            item(key = "create_profile_banner", contentType = "profile_banner") {
                val pct = uiState.profileProgressPercent
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .swayPressScale(pressed)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            role = Role.Button,
                            onClick = onProfileClick,
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (pct >= 100) "All Set!" else "Complete Your",
                            style = SwayTextStyles.titleMd,
                            color = colors.onSurface,
                        )
                        Text(
                            text = if (pct >= 100) "Sway Workspace Ready" else "Profile Setup",
                            style = SwayTextStyles.bodySm,
                            color = colors.onSurfaceMuted,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(126.dp),
                    ) {
                        SwayStripedProgressBar(progress = uiState.profileProgress, height = 12.dp)
                        Text(
                            text = "$pct% Done",
                            style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurface,
                        )
                    }
                }
            }

            // Actions horizontal row
            item(key = "create_actions", contentType = "actions_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Actions",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "act_notebook", contentType = "action_chip") {
                            ActionChipCard(
                                label = "Notebook",
                                icon = Icons.AutoMirrored.Rounded.NoteAdd,
                                iconColor = colors.accentPink,
                                onClick = onNewNotebookNote,
                                testTag = "action_notebook",
                            )
                        }
                        item(key = "act_camera", contentType = "action_chip") {
                            ActionChipCard(
                                label = "Camera",
                                icon = Icons.Rounded.PhotoCamera,
                                iconColor = colors.brandPurple,
                                onClick = onComingSoon,
                                testTag = "action_camera",
                            )
                        }
                        item(key = "act_audio", contentType = "action_chip") {
                            ActionChipCard(
                                label = "Audio",
                                icon = Icons.Rounded.Mic,
                                iconColor = colors.accentBlue,
                                onClick = onComingSoon,
                                testTag = "action_audio",
                            )
                        }
                        item(key = "act_event", contentType = "action_chip") {
                            ActionChipCard(
                                label = "Event",
                                icon = Icons.Rounded.Event,
                                iconColor = colors.accentYellow,
                                onClick = onNewEvent,
                                testTag = "action_event",
                            )
                        }
                    }
                }
            }

            // Quick Idea scratch pad (local state for zero-latency typing)
            item(key = "create_quick_idea", contentType = "quick_idea") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(
                            width = if (colors.isDark) 1.dp else 0.dp,
                            color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                            shape = RoundedCornerShape(24.dp),
                        )
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = colors.onSurfaceMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (quickIdea.isEmpty()) {
                                Text(
                                    text = "Write a quick idea..",
                                    style = SwayTextStyles.bodyMd,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                            BasicTextField(
                                value = quickIdea,
                                onValueChange = { quickIdea = it.take(200) },
                                textStyle = SwayTextStyles.bodyMd.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (quickIdea.isNotBlank()) {
                                            onSaveQuickIdea(quickIdea)
                                            quickIdea = ""
                                        }
                                        focusManager.clearFocus()
                                        keyboard?.hide()
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_idea_input"),
                            )
                        }
                    }
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(22.dp))
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Box(
                            modifier = Modifier
                                .testTag("quick_idea_save_button")
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onSaveQuickIdea(quickIdea)
                                    if (quickIdea.isNotBlank()) {
                                        quickIdea = ""
                                    }
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) colors.surfaceRaised else colors.surface)
                                    .border(1.dp, colors.borderSubtle, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = "Save quick idea",
                                    tint = if (quickIdea.isNotBlank()) colors.primary else colors.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Recent Activity
            item(key = "create_recent_activity", contentType = "recent_activity") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwaySectionHeader(
                        title = "Recent Activity",
                        actionText = if (uiState.hasAnyActivity) stringResource(R.string.see_all) else null,
                        onActionClick = onSeeAllActivity,
                        actionTag = "see_all_activity_button",
                    )
                    val topItems = uiState.topRecentActivity
                    if (topItems.isEmpty()) {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Description,
                            title = "No recent activity yet",
                            subtitle = "Create a note, task, or event to see it here.",
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.surfaceCard)
                                .border(
                                    width = if (colors.isDark) 1.dp else 0.dp,
                                    color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                                    shape = RoundedCornerShape(24.dp),
                                ),
                        ) {
                            topItems.forEachIndexed { idx, entry ->
                                val icon = when (entry.type) {
                                    ActivityType.NOTE -> Icons.Rounded.Description
                                    ActivityType.TASK -> Icons.Rounded.AssignmentTurnedIn
                                    ActivityType.EVENT -> Icons.Rounded.ChatBubble
                                }
                                val tint = SwayTint.fromKey(entry.colorKey)
                                val rowBg = colors.cardForTint(tint)
                                val iconTint = colors.accentForTint(tint)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { onActivityClick(entry) }
                                        .heightIn(min = 64.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(rowBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = SwayTextStyles.labelLg,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = entry.subtitle,
                                            style = SwayTextStyles.bodySm,
                                            color = colors.onSurfaceMuted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (idx < topItems.lastIndex) {
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Templates 2x2 grid
            item(key = "create_templates", contentType = "templates_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Templates",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TemplateTile(
                                template = swayTemplates[0],
                                icon = Icons.Rounded.EditNote,
                                bg = colors.cardLavender,
                                tint = if (colors.isDark) colors.brandPurple else colors.primary,
                                onClick = { onTemplateClick(swayTemplates[0]) },
                                modifier = Modifier.weight(1f),
                            )
                            TemplateTile(
                                template = swayTemplates[1],
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                bg = colors.cardYellow,
                                tint = colors.accentYellow,
                                onClick = { onTemplateClick(swayTemplates[1]) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TemplateTile(
                                template = swayTemplates[2],
                                icon = Icons.Rounded.CalendarMonth,
                                bg = colors.cardBlue,
                                tint = colors.accentBlue,
                                onClick = { onTemplateClick(swayTemplates[2]) },
                                modifier = Modifier.weight(1f),
                            )
                            TemplateTile(
                                template = swayTemplates[3],
                                icon = Icons.Rounded.Checklist,
                                bg = colors.cardPink,
                                tint = colors.accentPink,
                                onClick = { onTemplateClick(swayTemplates[3]) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Daily Tip
            item(key = "create_daily_tip", contentType = "daily_tip") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardLavender)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "\uD83D\uDCA1 Daily Tip",
                        style = SwayTextStyles.titleMd,
                        color = colors.seeAll,
                    )
                    Text(
                        text = dailyTip,
                        style = SwayTextStyles.bodyMd,
                        color = colors.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCreateTile(
    subtitle: String,
    title: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    art: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .testTag(testTag)
            .swayPressScale(pressed)
            .heightIn(min = 156.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
    ) {
        art()
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(34.dp))
            Text(
                text = subtitle,
                style = SwayTextStyles.bodyMd,
                color = Color.White.copy(alpha = 0.9f),
            )
            Text(
                text = title,
                style = SwayTextStyles.headlineMd.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActionChipCard(
    label: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = SwayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .testTag(testTag)
            .swayPressScale(pressed)
            .width(96.dp)
            .heightIn(min = 92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceCard)
            .border(
                width = if (colors.isDark) 1.dp else 0.dp,
                color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            style = SwayTextStyles.labelLg,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TemplateTile(
    template: NoteTemplate,
    icon: ImageVector,
    bg: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = modifier
            .testTag("template_${template.title.lowercase().replace(" ", "_")}")
            .swayPressScale(pressed)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = template.title,
            style = SwayTextStyles.labelLg,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
