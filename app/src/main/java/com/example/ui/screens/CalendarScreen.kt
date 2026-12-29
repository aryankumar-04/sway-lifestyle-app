package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.TaskEntity
import com.example.ui.CalendarUiState
import com.example.ui.DisplayCalendarDay
import com.example.ui.DisplayTimelineItem
import com.example.ui.components.LocalSwayActionOverlay
import com.example.ui.components.QuickActionMenuRequest
import com.example.ui.components.SelectionDomain
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwaySectionHeader
import com.example.ui.components.SwaySelectionCheckBadge
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.swayBreakStripes
import com.example.ui.components.swayPressScale
import com.example.ui.components.swaySelectableCardBorder
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onMoreClick: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onEventClick: (EventEntity) -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onRequestDeleteEvent: (EventEntity) -> Unit,
    selectionMode: Boolean,
    selectedEventIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSeeAllUpcoming: () -> Unit,
    onAddEvent: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val selectedDay = uiState.selectedDayMillis
    var showDatePicker by remember { mutableStateOf(false) }
    val actionOverlay = LocalSwayActionOverlay.current
    val openEventMenu: (EventEntity, String, String, String, Rect) -> Unit = { event, clockPart, suffixPart, rangeLabel, bounds ->
        actionOverlay?.show(
            QuickActionMenuRequest(
                domain = SelectionDomain.CALENDAR,
                itemId = event.id,
                itemLabel = event.title,
                anchorBoundsInRoot = bounds,
                isPinned = false,
                showPin = false, // Calendar has Select & Delete only — no pin.
                onTogglePin = null,
                onSelect = { onStartSelect(event.id) },
                onDeleteRequest = { onRequestDeleteEvent(event) },
                cardPreview = {
                    if (event.isBreak) {
                        BreakTimelineCard(
                            title = event.title,
                            rangeLabel = rangeLabel,
                            hasReminder = event.reminderOffsetMinutes != null,
                            onClick = {},
                            isPreview = true,
                        )
                    } else {
                        EventTimelineRow(
                            title = event.title,
                            notes = event.notes,
                            clockPart = clockPart,
                            suffixPart = suffixPart,
                            rangeLabel = rangeLabel,
                            tintKey = event.colorKey,
                            isTask = false,
                            hasReminder = event.reminderOffsetMinutes != null,
                            onClick = {},
                            isPreview = true,
                        )
                    }
                },
            ),
        )
    }

    if (showDatePicker) {
        val tzOffset = TimeZone.getDefault().getOffset(selectedDay)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDay + tzOffset)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.surfaceRaised),
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = pickerState.selectedDateMillis
                        if (utcMillis != null) {
                            val localOffset = TimeZone.getDefault().getOffset(utcMillis)
                            onSelectDay(DateUtils.startOfDayMillis(utcMillis - localOffset))
                        }
                        showDatePicker = false
                    },
                ) { Text("Select", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = colors.onSurfaceMuted) }
            },
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surfaceRaised,
                    titleContentColor = colors.onSurface,
                    headlineContentColor = colors.onSurface,
                    weekdayContentColor = colors.onSurfaceMuted,
                    subheadContentColor = colors.onSurfaceMuted,
                    navigationContentColor = colors.onSurface,
                    yearContentColor = colors.onSurface,
                    currentYearContentColor = colors.primary,
                    selectedYearContentColor = colors.onPrimary,
                    selectedYearContainerColor = colors.primary,
                    dayContentColor = colors.onSurface,
                    selectedDayContentColor = colors.onPrimary,
                    selectedDayContainerColor = colors.primary,
                    todayContentColor = colors.primary,
                    todayDateBorderColor = colors.primary,
                    dividerColor = colors.borderSubtle,
                ),
            )
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 140.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top bar
            if (!selectionMode) {
                item(key = "cal_header", contentType = "header") {
                    SwayTopHeader(
                        onProfileClick = onProfileClick,
                        firstActionIcon = Icons.Rounded.CalendarToday,
                        firstActionDescription = stringResource(R.string.cd_pick_date),
                        onFirstActionClick = { showDatePicker = true },
                        firstActionTag = "calendar_date_picker_button",
                        secondActionIcon = Icons.Rounded.MoreHoriz,
                        secondActionDescription = stringResource(R.string.cd_more_options),
                        onSecondActionClick = onMoreClick,
                        secondActionTag = "calendar_more_button",
                    )
                }
            } else {
                item(key = "cal_sel_spacer") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }

            // Title & selected date
            item(key = "cal_title", contentType = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.my_calendar),
                        style = SwayTextStyles.headlineLg,
                        color = colors.onSurface,
                    )
                    Text(
                        text = uiState.selectedDateLabel,
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            // Horizontal date strip
            item(key = "cal_date_strip", contentType = "date_strip") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = uiState.dateStripDays,
                        key = { "day_${it.dayMillis}" },
                        contentType = { "date_pill" },
                    ) { day ->
                        val isSelected = day.dayMillis == selectedDay
                        val isToday = day.isToday || (uiState.todayDayMillis > 0L && day.dayMillis == uiState.todayDayMillis)
                        DateStripPill(
                            day = day,
                            selected = isSelected,
                            isToday = isToday,
                            onClick = { onSelectDay(day.dayMillis) },
                        )
                    }
                }
            }

            // Timeline items
            if (uiState.timelineItems.isEmpty()) {
                item(key = "cal_empty", contentType = "empty_card") {
                    SwayEmptyCard(
                        icon = Icons.Rounded.EventAvailable,
                        title = "No events yet",
                        subtitle = "Your day is open. Tap below to schedule an event.",
                        actionLabel = "Add Event",
                        onActionClick = onAddEvent,
                    )
                }
            } else {
                items(
                    items = uiState.timelineItems,
                    key = { it.stableKey },
                    contentType = { it.contentType },
                ) { item ->
                    when (item) {
                        is DisplayTimelineItem.EventRow -> {
                            val event = item.event
                            val isSelected = event.id in selectedEventIds
                            if (event.isBreak) {
                                BreakTimelineCard(
                                    title = event.title,
                                    rangeLabel = item.rangeLabel,
                                    hasReminder = event.reminderOffsetMinutes != null,
                                    onClick = { if (selectionMode) onToggleSelect(event.id) else onEventClick(event) },
                                    onLongClick = { bounds ->
                                        if (selectionMode) onToggleSelect(event.id)
                                        else openEventMenu(event, item.clockPart, item.suffixPart, item.rangeLabel, bounds)
                                    },
                                    selectionMode = selectionMode,
                                    isSelected = isSelected,
                                    modifier = Modifier.animateItem(
                                        placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                                    ),
                                )
                            } else {
                                EventTimelineRow(
                                    title = event.title,
                                    notes = event.notes,
                                    clockPart = item.clockPart,
                                    suffixPart = item.suffixPart,
                                    rangeLabel = item.rangeLabel,
                                    tintKey = event.colorKey,
                                    isTask = false,
                                    hasReminder = event.reminderOffsetMinutes != null,
                                    onClick = { if (selectionMode) onToggleSelect(event.id) else onEventClick(event) },
                                    onLongClick = { bounds ->
                                        if (selectionMode) onToggleSelect(event.id)
                                        else openEventMenu(event, item.clockPart, item.suffixPart, item.rangeLabel, bounds)
                                    },
                                    selectionMode = selectionMode,
                                    isSelected = isSelected,
                                    modifier = Modifier.animateItem(
                                        placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                                    ),
                                )
                            }
                        }
                        is DisplayTimelineItem.DatedTaskRow -> {
                            val t = item.task
                            EventTimelineRow(
                                title = t.title,
                                notes = t.description,
                                clockPart = item.clockPart,
                                suffixPart = item.suffixPart,
                                rangeLabel = item.rangeLabel,
                                tintKey = t.colorKey,
                                isTask = true,
                                onClick = { onTaskClick(t) },
                                modifier = Modifier.animateItem(
                                    placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                                ),
                            )
                        }
                    }
                }
            }

            // Day Summary card
            item(key = "cal_day_summary", contentType = "day_summary") {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Day Summary",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SummaryStatCell(
                            icon = Icons.Rounded.CalendarToday,
                            label = "${uiState.eventCount} ${if (uiState.eventCount == 1) "Event" else "Events"}",
                            modifier = Modifier.weight(1f),
                        )
                        VerticalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        SummaryStatCell(
                            icon = Icons.Rounded.Coffee,
                            label = "${uiState.breakCount} ${if (uiState.breakCount == 1) "Break" else "Breaks"}",
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                        )
                        VerticalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        SummaryStatCell(
                            icon = Icons.Rounded.Schedule,
                            label = "${uiState.focusCount} ${if (uiState.focusCount == 1) "Focus Block" else "Focus Blocks"}",
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                        )
                    }
                }
            }

            // Upcoming events section
            item(key = "cal_upcoming", contentType = "upcoming_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwaySectionHeader(
                        title = "Upcoming",
                        actionText = if (uiState.allUpcomingEvents.isNotEmpty()) stringResource(R.string.see_all) else null,
                        onActionClick = onSeeAllUpcoming,
                        actionTag = "calendar_see_all_upcoming",
                    )
                    if (uiState.upcomingEvents.isEmpty()) {
                        SwayEmptyCard(
                            icon = Icons.Rounded.CalendarToday,
                            title = "Nothing upcoming",
                            subtitle = "Future events and deadlines will appear here.",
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
                            uiState.upcomingEvents.forEachIndexed { idx, upcoming ->
                                val isSelected = upcoming.event.id in selectedEventIds
                                var upCoordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                Row(
                                    modifier = Modifier
                                        .onGloballyPositioned { upCoordsRef = it }
                                        .fillMaxWidth()
                                        .then(
                                            if (isSelected) {
                                                Modifier.background(colors.pinIconColor.copy(alpha = if (colors.isDark) 0.14f else 0.10f))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .combinedClickable(
                                            role = Role.Button,
                                            onClick = {
                                                if (selectionMode) onToggleSelect(upcoming.event.id)
                                                else onEventClick(upcoming.event)
                                            },
                                            onLongClick = {
                                                if (selectionMode) {
                                                    onToggleSelect(upcoming.event.id)
                                                } else {
                                                    val rect = upCoordsRef?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero
                                                    openEventMenu(upcoming.event, "", "", upcoming.startTimeText, rect)
                                                }
                                            },
                                        )
                                        .heightIn(min = 60.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (colors.isDark) colors.surfaceRaised else colors.surface)
                                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp)),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = upcoming.monthShort,
                                                style = SwayTextStyles.labelSm,
                                                color = colors.onSurfaceMuted,
                                            )
                                            Text(
                                                text = upcoming.dayNumber,
                                                style = SwayTextStyles.labelMd.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = colors.onSurface,
                                            )
                                        }
                                        Text(
                                            text = upcoming.event.title,
                                            style = SwayTextStyles.labelLg,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (selectionMode) {
                                            SwaySelectionCheckBadge(selected = isSelected)
                                        } else {
                                            if (upcoming.event.reminderOffsetMinutes != null) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Alarm,
                                                    contentDescription = "Reminder set",
                                                    tint = colors.accentForKey(upcoming.event.colorKey),
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                            Text(
                                                text = upcoming.startTimeText,
                                                style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                                color = colors.onSurfaceMuted,
                                            )
                                        }
                                    }
                                }
                                if (idx < uiState.upcomingEvents.lastIndex) {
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

@Composable
private fun DateStripPill(
    day: DisplayCalendarDay,
    selected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bg = if (selected) {
        if (colors.isDark) colors.surfaceCard else colors.surface
    } else {
        colors.surfaceCard
    }
    val todayOutlineColor = if (colors.isDark) colors.brandPurple else colors.primary

    val borderMod = when {
        selected -> Modifier.drawWithCache {
            val strokePx = 1.5.dp.toPx()
            val half = strokePx / 2f
            val corner = CornerRadius(size.width / 2f, size.width / 2f)
            val stroke = Stroke(width = strokePx)
            onDrawBehind {
                drawRoundRect(
                    brush = colors.brandGradient,
                    topLeft = Offset(half, half),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = corner,
                    style = stroke,
                )
            }
        }
        isToday -> Modifier.border(1.5.dp, todayOutlineColor, CircleShape)
        else -> Modifier
    }

    Box(
        modifier = Modifier
            .testTag(day.testTag)
            .swayPressScale(pressed)
            .width(50.dp)
            .height(78.dp)
            .clip(CircleShape)
            .background(bg)
            .then(borderMod)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Tab,
                onClick = {
                    haptics.soft()
                    onClick()
                },
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = day.dayLetter,
                style = SwayTextStyles.labelSm.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.onSurface else colors.onSurfaceMuted,
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) Modifier.background(colors.brandGradient)
                        else Modifier.background(if (colors.isDark) colors.surfaceRaised else colors.cardLavender),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = day.dayNumber,
                    style = SwayTextStyles.labelMd.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (selected) Color.White else colors.onSurface,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EventTimelineRow(
    title: String,
    notes: String,
    clockPart: String,
    suffixPart: String,
    rangeLabel: String,
    tintKey: String,
    isTask: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasReminder: Boolean = false,
    onLongClick: ((Rect) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    isPreview: Boolean = false,
) {
    val colors = SwayTheme.colors
    val cardBg = colors.cardForKey(tintKey)
    val accent = colors.accentForKey(tintKey)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!isPreview) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = clockPart,
                    style = SwayTextStyles.labelMd.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurface,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = suffixPart,
                    style = SwayTextStyles.labelSm,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.End,
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .then(if (isPreview) Modifier else Modifier.onGloballyPositioned { coordsRef = it })
                .height(IntrinsicSize.Min)
                .swayPressScale(pressed && !isPreview)
                .clip(RoundedCornerShape(24.dp))
                .background(cardBg)
                .swaySelectableCardBorder(selected = isSelected && !isPreview, accentColor = colors.pinIconColor)
                .then(
                    if (isPreview) {
                        Modifier
                    } else {
                        Modifier.combinedClickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            role = Role.Button,
                            onClick = onClick,
                            onLongClick = onLongClick?.let { cb ->
                                {
                                    val rect = coordsRef?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero
                                    cb(rect)
                                }
                            },
                        )
                    },
                )
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accent),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isTask) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Task due",
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectionMode && !isPreview) {
                        SwaySelectionCheckBadge(selected = isSelected)
                    } else if (hasReminder) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Reminder set",
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (notes.isNotBlank()) {
                    Text(
                        text = notes,
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = rangeLabel,
                        style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BreakTimelineCard(
    title: String,
    rangeLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasReminder: Boolean = false,
    onLongClick: ((Rect) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    isPreview: Boolean = false,
) {
    val colors = SwayTheme.colors
    var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isPreview) Modifier else Modifier.padding(start = 60.dp))
            .then(if (isPreview) Modifier else Modifier.onGloballyPositioned { coordsRef = it })
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceCard.copy(alpha = 0.7f))
            .swayBreakStripes(colors.brandPurple.copy(alpha = 0.14f))
            .swaySelectableCardBorder(selected = isSelected && !isPreview, accentColor = colors.pinIconColor)
            .then(
                if (isPreview) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick?.let { cb ->
                            {
                                val rect = coordsRef?.takeIf { it.isAttached }?.boundsInRoot() ?: Rect.Zero
                                cb(rect)
                            }
                        },
                    )
                },
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        if (selectionMode && !isPreview) {
            SwaySelectionCheckBadge(
                selected = isSelected,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        } else if (hasReminder) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = "Reminder set",
                tint = colors.brandPurple,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(15.dp),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = if (hasReminder) 22.dp else 0.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(colors.brandHorizontalGradient),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.brandGradient)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = title,
                        style = SwayTextStyles.labelSm,
                        color = Color.White,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = rangeLabel,
                style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun SummaryStatCell(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = SwayTextStyles.labelMd.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
