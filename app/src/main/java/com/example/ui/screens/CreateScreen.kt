package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.FormatQuote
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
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
import com.example.ui.components.rememberOriginTracker
import com.example.ui.components.swayPressScale
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

@Immutable
data class NoteTemplate(
    val title: String,
    val body: String,
    val tag: String,
    val notebook: String,
    val colorKey: String,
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
    onSearchClick: (TransformOrigin) -> Unit,
    onNotificationsClick: (TransformOrigin) -> Unit,
    onNewNote: (TransformOrigin) -> Unit,
    onNewTask: (TransformOrigin) -> Unit,
    onNewNotebookNote: () -> Unit,
    onNewEvent: () -> Unit,
    onComingSoon: () -> Unit,
    onActivityClick: (ActivityEntry) -> Unit,
    onSeeAllActivity: () -> Unit,
    onTemplateClick: (NoteTemplate) -> Unit,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)
    val greetingText = if (uiState.userName.isBlank()) "Hi \uD83D\uDC4B" else "Hi, ${uiState.userName} \uD83D\uDC4B"
    val quote = uiState.dailyQuote

    // Consume leftover horizontal overscroll/flings inside the Actions row so swiping never flips to Notes.
    val consumeHorizontalOverscroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = Offset(x = available.x, y = 0f)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(x = available.x, y = 0f)
        }
    }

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
                val searchOrigin = remember { androidx.compose.runtime.mutableStateOf(TransformOrigin.Center) }
                val bellOrigin = remember { androidx.compose.runtime.mutableStateOf(TransformOrigin.Center) }
                SwayTopHeader(
                    onProfileClick = onProfileClick,
                    greetingText = greetingText,
                    firstActionIcon = Icons.Rounded.Search,
                    firstActionDescription = stringResource(R.string.cd_search),
                    onFirstActionClick = { onSearchClick(searchOrigin.value) },
                    firstActionTag = "create_search_button",
                    onFirstActionOrigin = { searchOrigin.value = it },
                    secondActionIcon = Icons.Rounded.Notifications,
                    secondActionDescription = stringResource(R.string.cd_notifications),
                    onSecondActionClick = { onNotificationsClick(bellOrigin.value) },
                    secondActionTag = "create_bell_button",
                    onSecondActionOrigin = { bellOrigin.value = it },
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

            // Profile Setup Banner (hidden at 100%, reappears if photo, name, or description is removed)
            if (uiState.profileProgressPercent < 100) {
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
                            .border(
                                width = if (colors.isDark) 1.dp else 0.dp,
                                color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                                shape = RoundedCornerShape(24.dp),
                            )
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
                                text = "Complete Your",
                                style = SwayTextStyles.titleMd,
                                color = colors.onSurface,
                            )
                            Text(
                                text = "Profile Setup",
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
            }

            // Actions horizontal row (isolated from outer pager horizontal swipes)
            item(key = "create_actions", contentType = "actions_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Actions",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .nestedScroll(consumeHorizontalOverscroll),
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
                                val rowBg = colors.cardForKey(entry.colorKey)
                                val iconTint = colors.accentForKey(entry.colorKey)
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

            // Daily Quote (replaces Daily Tip; exact 50-quote deck with no repeats until all shown)
            item(key = "create_daily_quote", contentType = "daily_quote") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_quote_card")
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.largeCardSurface)
                        .border(
                            width = if (colors.isDark) 1.dp else 0.dp,
                            color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                            shape = RoundedCornerShape(24.dp),
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = colors.seeAll,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Daily Quote",
                            style = SwayTextStyles.titleMd,
                            color = colors.seeAll,
                        )
                    }
                    val reduceMotion = SwayTheme.reduceMotion
                    AnimatedContent(
                        targetState = quote,
                        transitionSpec = {
                            fadeIn(SwayMotion.fadeSpec(reduceMotion, SwayMotion.QUOTE_FADE_MS)) togetherWith
                                fadeOut(SwayMotion.fadeSpec(reduceMotion, SwayMotion.STATE_TRANSITION_MS))
                        },
                        label = "daily_quote_fade",
                    ) { activeQuote ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "\u201C${activeQuote.text}\u201D",
                                style = SwayTextStyles.bodyMd.copy(fontStyle = FontStyle.Italic),
                                color = colors.onSurface,
                            )
                            Text(
                                text = "\u2014 ${activeQuote.author}",
                                style = SwayTextStyles.labelMd,
                                color = colors.onSurfaceMuted,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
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
    onClick: (TransformOrigin) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    art: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tileOrigin = remember { androidx.compose.runtime.mutableStateOf(TransformOrigin.Center) }
    val (originMod, captureOrigin) = rememberOriginTracker { tileOrigin.value = it }

    Box(
        modifier = modifier
            .then(originMod)
            .testTag(testTag)
            .swayPressScale(pressed)
            .heightIn(min = 156.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    captureOrigin()
                    onClick(tileOrigin.value)
                },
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
