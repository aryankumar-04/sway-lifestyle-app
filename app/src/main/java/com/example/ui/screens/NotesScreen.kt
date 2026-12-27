package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NoteEntity
import com.example.ui.DisplayNoteItem
import com.example.ui.NoteFilter
import com.example.ui.NotesUiState
import com.example.ui.components.NoteCardWatermark
import com.example.ui.components.SwayBadge
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwaySectionHeader
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.swayPressScale
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint

@Composable
fun NotesScreen(
    uiState: NotesUiState,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onMoreClick: () -> Unit,
    onFilterClick: (NoteFilter) -> Unit,
    onNotebookClick: (String?) -> Unit,
    onNoteClick: (NoteEntity) -> Unit,
    onAddNote: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val activeFilter = uiState.activeFilter
    val activeNotebook = uiState.activeNotebook
    val filteredNotes = uiState.filteredNotes
    val pinnedNotes = uiState.pinnedNotes
    val notebookCounts = uiState.notebookCounts
    val recentEdited = uiState.recentEdited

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
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Top Bar
            item(key = "notes_header", contentType = "header") {
                SwayTopHeader(
                    onProfileClick = onProfileClick,
                    firstActionIcon = Icons.Rounded.Search,
                    firstActionDescription = stringResource(R.string.cd_search),
                    onFirstActionClick = onSearchClick,
                    firstActionTag = "notes_search_button",
                    secondActionIcon = Icons.Rounded.MoreHoriz,
                    secondActionDescription = stringResource(R.string.cd_more_options),
                    onSecondActionClick = onMoreClick,
                    secondActionTag = "notes_more_button",
                )
            }

            // Browse 4-tile grid
            item(key = "notes_browse", contentType = "browse_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Browse",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrowseTile(
                            label = "Shortcut",
                            icon = Icons.Rounded.Star,
                            bg = colors.cardLavender,
                            tint = colors.brandPurple,
                            selected = activeNotebook == null && activeFilter == NoteFilter.SHORTCUT,
                            onClick = {
                                onFilterClick(if (activeFilter == NoteFilter.SHORTCUT) NoteFilter.ALL else NoteFilter.SHORTCUT)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        BrowseTile(
                            label = "Tags",
                            icon = Icons.Rounded.Sell,
                            bg = colors.cardBlue,
                            tint = colors.accentBlue,
                            selected = activeNotebook == null && activeFilter == NoteFilter.TAGS,
                            onClick = {
                                onFilterClick(if (activeFilter == NoteFilter.TAGS) NoteFilter.ALL else NoteFilter.TAGS)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        BrowseTile(
                            label = "Recent",
                            icon = Icons.Rounded.Schedule,
                            bg = colors.cardYellow,
                            tint = colors.accentYellow,
                            selected = activeNotebook == null && activeFilter == NoteFilter.RECENT,
                            onClick = {
                                onFilterClick(if (activeFilter == NoteFilter.RECENT) NoteFilter.ALL else NoteFilter.RECENT)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        BrowseTile(
                            label = "Shared",
                            icon = Icons.Rounded.Group,
                            bg = colors.cardPink,
                            tint = colors.accentPink,
                            selected = activeNotebook == null && activeFilter == NoteFilter.SHARED,
                            onClick = {
                                onFilterClick(if (activeFilter == NoteFilter.SHARED) NoteFilter.ALL else NoteFilter.SHARED)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Active filter / notebook header
            item(key = "notes_section_title", contentType = "section_header") {
                val heading = when {
                    activeNotebook != null -> activeNotebook
                    activeFilter == NoteFilter.ALL -> "Daily Notes"
                    else -> "${activeFilter.label} Notes"
                }
                val isFiltered = activeNotebook != null || activeFilter != NoteFilter.ALL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = heading,
                            style = SwayTextStyles.headlineMd,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${filteredNotes.size} ${if (filteredNotes.size == 1) "Note" else "Notes"}",
                            style = SwayTextStyles.bodySm,
                            color = colors.onSurfaceMuted,
                        )
                    }
                    if (isFiltered) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    onNotebookClick(null)
                                    onFilterClick(NoteFilter.ALL)
                                }
                                .height(48.dp)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear filter",
                                    tint = colors.seeAll,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Clear",
                                    style = SwayTextStyles.labelLg,
                                    color = colors.seeAll,
                                )
                            }
                        }
                    }
                }
            }

            // Notes list or empty state
            if (filteredNotes.isEmpty()) {
                item(key = "notes_empty", contentType = "empty_card") {
                    if (activeFilter == NoteFilter.SHARED) {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Group,
                            title = "No shared notes yet",
                            subtitle = "Sway keeps everything private and offline on your device.",
                        )
                    } else {
                        SwayEmptyCard(
                            icon = Icons.Rounded.Description,
                            title = "No notes here yet",
                            subtitle = "Tap the button below to capture your first thought.",
                            actionLabel = "New Note",
                            onActionClick = onAddNote,
                        )
                    }
                }
            } else {
                items(
                    items = filteredNotes,
                    key = { "note_${it.note.id}" },
                    contentType = { "note_card" },
                ) { item ->
                    NoteCard(
                        item = item,
                        onClick = { onNoteClick(item.note) },
                    )
                }
            }

            // Pinned section
            if (pinnedNotes.isNotEmpty() && activeFilter == NoteFilter.ALL && activeNotebook == null) {
                item(key = "notes_pinned", contentType = "pinned_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Pinned",
                            style = SwayTextStyles.titleMd,
                            color = colors.onSurface,
                        )
                        val rows = remember(pinnedNotes) { pinnedNotes.chunked(2) }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    pair.forEachIndexed { idx, pinned ->
                                        PinnedNoteCard(
                                            note = pinned,
                                            isAlt = idx % 2 == 1,
                                            onClick = { onNoteClick(pinned) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Notebooks section
            item(key = "notes_notebooks", contentType = "notebooks_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwaySectionHeader(
                        title = "Notebooks",
                        actionText = if (activeNotebook != null) "Show All" else null,
                        onActionClick = { onNotebookClick(null) },
                    )
                    val nbColors = remember(colors) {
                        listOf(colors.accentPink, colors.accentBlue, colors.brandPurple, colors.accentYellow)
                    }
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
                        notebookCounts.forEachIndexed { idx, nb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) {
                                        onNotebookClick(if (activeNotebook == nb.name) null else nb.name)
                                    }
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = nbColors[idx % nbColors.size],
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = nb.name,
                                        style = SwayTextStyles.labelLg,
                                        color = colors.onSurface,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = nb.count.toString(),
                                        style = SwayTextStyles.bodySm.copy(fontFeatureSettings = "tnum"),
                                        color = colors.onSurfaceMuted,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.onSurfaceMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (idx < notebookCounts.lastIndex) {
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                            }
                        }
                    }
                }
            }

            // Recently Edited
            if (recentEdited.isNotEmpty()) {
                item(key = "notes_recently_edited", contentType = "recently_edited") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Recently Edited",
                            style = SwayTextStyles.titleMd,
                            color = colors.onSurface,
                        )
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
                            recentEdited.forEachIndexed { idx, recentItem ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { onNoteClick(recentItem.note) }
                                        .heightIn(min = 52.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = colors.onSurfaceMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = recentItem.note.title,
                                            style = SwayTextStyles.bodyMd,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = recentItem.relativeTimeText,
                                        style = SwayTextStyles.bodySm,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                                if (idx < recentEdited.lastIndex) {
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "notes_footer", contentType = "footer") {
                Text(
                    text = "You're all caught up \u2728",
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BrowseTile(
    label: String,
    icon: ImageVector,
    bg: Color,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val borderMod = if (selected) {
        Modifier.drawWithCache {
            val strokePx = 2.dp.toPx()
            val half = strokePx / 2f
            val corner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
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
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .testTag("browse_${label.lowercase()}")
            .swayPressScale(pressed)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 72.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(bg)
                .then(borderMod),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = label,
            style = SwayTextStyles.labelMd,
            color = if (selected) colors.primary else colors.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun NoteCard(
    item: DisplayNoteItem,
    onClick: () -> Unit,
) {
    val note = item.note
    val colors = SwayTheme.colors
    val cardBg = colors.cardForKey(note.colorKey)
    val dateBadgeColor = colors.accentForKey(note.colorKey)
    val dateBadgeInk = colors.onAccentForKey(note.colorKey)
    val tagBadgeColor = if (note.colorKey == "yellow") colors.accentOrange else colors.accentPink
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .testTag("note_card_${note.id}")
            .fillMaxWidth()
            .swayPressScale(pressed)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
    ) {
        NoteCardWatermark(
            tintKey = note.colorKey,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 14.dp),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = note.title,
                style = SwayTextStyles.titleMd,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.body.ifBlank { "Tap to add details…" },
                style = SwayTextStyles.bodySm,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SwayBadge(
                    text = item.dateBadgeText,
                    backgroundColor = dateBadgeColor,
                    contentColor = dateBadgeInk,
                    leadingIcon = Icons.Rounded.CalendarToday,
                )
                if (note.tag.isNotBlank()) {
                    SwayBadge(
                        text = note.tag,
                        backgroundColor = tagBadgeColor,
                        leadingIcon = Icons.Rounded.TrackChanges,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedNoteCard(
    note: NoteEntity,
    isAlt: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val cardBg = if (colors.isDark) {
        if (isAlt) colors.cardBlue else colors.cardLavender
    } else {
        colors.surfaceCard
    }
    val pinBg = if (colors.isDark) colors.surfaceRaised else if (isAlt) colors.cardYellow else colors.cardLavender
    val pinTint = if (isAlt) colors.accentOrange else colors.brandPurple
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = modifier
            .swayPressScale(pressed)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(
                width = if (colors.isDark) 1.dp else 0.dp,
                color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(pinBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = pinTint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = note.title,
            style = SwayTextStyles.titleMd,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = note.notebook.ifBlank { "Note" },
            style = SwayTextStyles.bodySm,
            color = colors.onSurfaceMuted,
            maxLines = 1,
        )
    }
}
