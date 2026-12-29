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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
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
import com.example.data.CustomOptionEntity
import com.example.data.NoteEntity
import com.example.ui.DisplayNoteItem
import com.example.ui.NotesSubRoute
import com.example.ui.NotesUiState
import com.example.ui.components.CustomOptionDialog
import com.example.ui.components.LocalSwayActionOverlay
import com.example.ui.components.NoteCardWatermark
import com.example.ui.components.QuickActionMenuRequest
import com.example.ui.components.SelectionDomain
import com.example.ui.components.SwayDeleteConfirmDialog
import com.example.ui.components.SwayBadge
import com.example.ui.components.SwayEmptyCard
import com.example.ui.components.SwayPinBadge
import com.example.ui.components.SwaySectionHeader
import com.example.ui.components.SwaySelectionCheckBadge
import com.example.ui.components.SwayTopHeader
import com.example.ui.components.swayPressScale
import com.example.ui.components.swaySelectableCardBorder
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.contrastInkFor
import com.example.ui.theme.parseCustomColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(
    uiState: NotesUiState,
    subRoute: NotesSubRoute,
    listState: LazyListState,
    onProfileClick: () -> Unit,
    onSearchClick: (TransformOrigin) -> Unit,
    onMoreClick: () -> Unit,
    onOpenSubRoute: (NotesSubRoute) -> Unit,
    onSharedClick: () -> Unit,
    onNoteClick: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onRequestDeleteNote: (NoteEntity) -> Unit,
    selectionMode: Boolean,
    selectedNoteIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAddNote: (preselectedNotebook: String) -> Unit,
    onRenameNotebook: (CustomOptionEntity, String) -> Unit,
    onDeleteNotebook: (CustomOptionEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    var managingNotebook by remember { mutableStateOf<CustomOptionEntity?>(null) }
    var renamingNotebook by remember { mutableStateOf<CustomOptionEntity?>(null) }
    var deletingNotebook by remember { mutableStateOf<CustomOptionEntity?>(null) }

    managingNotebook?.let { opt ->
        AlertDialog(
            onDismissRequest = { managingNotebook = null },
            containerColor = colors.surfaceRaised,
            title = { Text(opt.name, style = SwayTextStyles.titleLg, color = colors.onSurface) },
            text = {
                Text(
                    "Rename this notebook or delete it (its notes will move to Personal).",
                    style = SwayTextStyles.bodyMd,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        managingNotebook = null
                        renamingNotebook = opt
                    },
                ) { Text("Rename", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics.soft()
                        managingNotebook = null
                        deletingNotebook = opt
                    },
                ) { Text("Delete", color = colors.danger, fontWeight = FontWeight.SemiBold) }
            },
        )
    }

    renamingNotebook?.let { opt ->
        CustomOptionDialog(
            title = "Rename notebook",
            existingNames = uiState.notebookCounts.map { it.name },
            initialName = opt.name,
            isEditing = true,
            onConfirm = { newName, _ ->
                onRenameNotebook(opt, newName)
                renamingNotebook = null
            },
            onDismiss = { renamingNotebook = null },
        )
    }

    deletingNotebook?.let { opt ->
        SwayDeleteConfirmDialog(
            itemName = opt.name,
            title = "Delete \"${opt.name}\"?",
            body = "All notes inside \"${opt.name}\" will be moved to Personal.",
            onConfirm = {
                onDeleteNotebook(opt)
                deletingNotebook = null
            },
            onDismiss = { deletingNotebook = null },
        )
    }

    // Sub-screens inside the Notes tab: no back button, bottom bar stays, system back returns.
    if (subRoute != NotesSubRoute.Root) {
        NotesSubScreenContent(
            uiState = uiState,
            subRoute = subRoute,
            onProfileClick = onProfileClick,
            onSearchClick = onSearchClick,
            onMoreClick = onMoreClick,
            onOpenSubRoute = onOpenSubRoute,
            onNoteClick = onNoteClick,
            onTogglePin = onTogglePin,
            onRequestDeleteNote = onRequestDeleteNote,
            selectionMode = selectionMode,
            selectedNoteIds = selectedNoteIds,
            onStartSelect = onStartSelect,
            onToggleSelect = onToggleSelect,
            onAddNote = onAddNote,
            contentPadding = contentPadding,
            modifier = modifier,
        )
        return
    }

    val actionOverlay = LocalSwayActionOverlay.current
    val openNoteMenu: (DisplayNoteItem, Rect) -> Unit = { displayItem, bounds ->
        actionOverlay?.show(
            QuickActionMenuRequest(
                domain = SelectionDomain.NOTES,
                itemId = displayItem.note.id,
                itemLabel = displayItem.note.title,
                anchorBoundsInRoot = bounds,
                isPinned = displayItem.note.isPinned,
                showPin = true,
                onTogglePin = { onTogglePin(displayItem.note) },
                onSelect = { onStartSelect(displayItem.note.id) },
                onDeleteRequest = { onRequestDeleteNote(displayItem.note) },
                cardPreview = {
                    NoteCard(
                        item = displayItem,
                        onClick = {},
                        selectionMode = false,
                        isSelected = false,
                        isPreview = true,
                    )
                },
            ),
        )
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
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Top Bar
            if (!selectionMode) {
                item(key = "notes_header", contentType = "header") {
                    val searchOrigin = remember { mutableStateOf(TransformOrigin.Center) }
                    SwayTopHeader(
                        onProfileClick = onProfileClick,
                        firstActionIcon = Icons.Rounded.Search,
                        firstActionDescription = stringResource(R.string.cd_search),
                        onFirstActionClick = { onSearchClick(searchOrigin.value) },
                        firstActionTag = "notes_search_button",
                        onFirstActionOrigin = { searchOrigin.value = it },
                        secondActionIcon = Icons.Rounded.MoreHoriz,
                        secondActionDescription = stringResource(R.string.cd_more_options),
                        onSecondActionClick = onMoreClick,
                        secondActionTag = "notes_more_button",
                    )
                }
            } else {
                item(key = "notes_sel_spacer") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }

            // 1. Browse 4-tile grid (Shared shows "Coming soon" snackbar only)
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
                            onClick = { onOpenSubRoute(NotesSubRoute.Shortcut) },
                            modifier = Modifier.weight(1f),
                        )
                        BrowseTile(
                            label = "Tags",
                            icon = Icons.Rounded.Sell,
                            bg = colors.cardBlue,
                            tint = colors.accentBlue,
                            onClick = { onOpenSubRoute(NotesSubRoute.Tags) },
                            modifier = Modifier.weight(1f),
                        )
                        BrowseTile(
                            label = "Recent",
                            icon = Icons.Rounded.Schedule,
                            bg = colors.cardYellow,
                            tint = colors.accentYellow,
                            onClick = { onOpenSubRoute(NotesSubRoute.Recent) },
                            modifier = Modifier.weight(1f),
                        )
                        BrowseTile(
                            label = "Shared",
                            icon = Icons.Rounded.Group,
                            bg = colors.cardPink,
                            tint = colors.accentPink,
                            onClick = onSharedClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 2. Pinned section (hidden if empty) — uses the exact same NoteCard component!
            if (uiState.pinnedNotes.isNotEmpty()) {
                item(key = "notes_pinned_heading", contentType = "section_header") {
                    Text(
                        text = "Pinned",
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                    )
                }
                items(
                    items = uiState.pinnedNotes,
                    key = { "pinned_note_${it.note.id}" },
                    contentType = { "note_card" },
                ) { item ->
                    val isSelected = item.note.id in selectedNoteIds
                    NoteCard(
                        item = item,
                        onClick = {
                            if (selectionMode) onToggleSelect(item.note.id) else onNoteClick(item.note)
                        },
                        onLongClick = { bounds ->
                            if (selectionMode) onToggleSelect(item.note.id) else openNoteMenu(item, bounds)
                        },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // 3. Daily Notes (does NOT repeat pinned notes)
            item(key = "notes_daily_title", contentType = "section_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Daily Notes",
                        style = SwayTextStyles.headlineMd,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "${uiState.dailyNotes.size} ${if (uiState.dailyNotes.size == 1) "Note" else "Notes"}",
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            if (uiState.dailyNotes.isEmpty()) {
                item(key = "notes_empty", contentType = "empty_card") {
                    SwayEmptyCard(
                        icon = Icons.Rounded.Description,
                        title = if (uiState.pinnedNotes.isNotEmpty()) "All notes are pinned" else "No notes here yet",
                        subtitle = "Tap the button below to capture a new note.",
                        actionLabel = "New Note",
                        onActionClick = { onAddNote("") },
                    )
                }
            } else {
                items(
                    items = uiState.dailyNotes,
                    key = { "note_${it.note.id}" },
                    contentType = { "note_card" },
                ) { item ->
                    val isSelected = item.note.id in selectedNoteIds
                    NoteCard(
                        item = item,
                        onClick = {
                            if (selectionMode) onToggleSelect(item.note.id) else onNoteClick(item.note)
                        },
                        onLongClick = { bounds ->
                            if (selectionMode) onToggleSelect(item.note.id) else openNoteMenu(item, bounds)
                        },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
            }

            // 4. Notebooks section (long-press custom notebooks to rename / delete)
            item(key = "notes_notebooks", contentType = "notebooks_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwaySectionHeader(title = "Notebooks")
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
                        uiState.notebookCounts.forEachIndexed { idx, nb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notebook_row_${nb.name.lowercase().replace(" ", "_")}")
                                    .combinedClickable(
                                        role = Role.Button,
                                        onClick = {
                                            haptics.soft()
                                            onOpenSubRoute(NotesSubRoute.Notebook(nb.name))
                                        },
                                        onLongClick = nb.customOption?.let { opt -> { haptics.medium(); managingNotebook = opt } },
                                    )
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
                            if (idx < uiState.notebookCounts.lastIndex) {
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                            }
                        }
                    }
                }
            }

            // 5. Recently Edited
            if (uiState.recentEdited.isNotEmpty()) {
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
                            uiState.recentEdited.forEachIndexed { idx, recentItem ->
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
                                if (idx < uiState.recentEdited.lastIndex) {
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
private fun NotesSubScreenContent(
    uiState: NotesUiState,
    subRoute: NotesSubRoute,
    onProfileClick: () -> Unit,
    onSearchClick: (TransformOrigin) -> Unit,
    onMoreClick: () -> Unit,
    onOpenSubRoute: (NotesSubRoute) -> Unit,
    onNoteClick: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onRequestDeleteNote: (NoteEntity) -> Unit,
    selectionMode: Boolean,
    selectedNoteIds: Set<Long>,
    onStartSelect: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAddNote: (preselectedNotebook: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val subListState = rememberLazyListState()
    val actionOverlay = LocalSwayActionOverlay.current
    val openNoteMenu: (DisplayNoteItem, Rect) -> Unit = { displayItem, bounds ->
        actionOverlay?.show(
            QuickActionMenuRequest(
                domain = SelectionDomain.NOTES,
                itemId = displayItem.note.id,
                itemLabel = displayItem.note.title,
                anchorBoundsInRoot = bounds,
                isPinned = displayItem.note.isPinned,
                showPin = true,
                onTogglePin = { onTogglePin(displayItem.note) },
                onSelect = { onStartSelect(displayItem.note.id) },
                onDeleteRequest = { onRequestDeleteNote(displayItem.note) },
                cardPreview = {
                    NoteCard(
                        item = displayItem,
                        onClick = {},
                        selectionMode = false,
                        isSelected = false,
                        isPreview = true,
                    )
                },
            ),
        )
    }

    val title: String
    val subtitle: String
    val notesList: List<DisplayNoteItem>
    val preselectNb: String
    val emptyIcon: ImageVector
    val emptyTitle: String
    val emptySub: String

    when (subRoute) {
        NotesSubRoute.Root -> return
        is NotesSubRoute.Notebook -> {
            title = subRoute.name
            notesList = uiState.allDisplayNotes.filter { it.note.notebook.equals(subRoute.name, ignoreCase = true) }
            subtitle = "${notesList.size} ${if (notesList.size == 1) "Note" else "Notes"}"
            preselectNb = subRoute.name
            emptyIcon = Icons.AutoMirrored.Rounded.MenuBook
            emptyTitle = "No notes in ${subRoute.name}"
            emptySub = "Tap the + button below to add your first note here."
        }
        NotesSubRoute.Shortcut -> {
            title = "Shortcuts"
            notesList = uiState.shortcutNotes
            subtitle = "${notesList.size} ${if (notesList.size == 1) "Note" else "Notes"}"
            preselectNb = ""
            emptyIcon = Icons.Rounded.Star
            emptyTitle = "No shortcut notes yet"
            emptySub = "Toggle Add to Shortcut or Pin on a note to keep it handy."
        }
        NotesSubRoute.Recent -> {
            title = "Recent"
            notesList = uiState.recentNotesFull
            subtitle = "${notesList.size} ${if (notesList.size == 1) "Note" else "Notes"}"
            preselectNb = ""
            emptyIcon = Icons.Rounded.Schedule
            emptyTitle = "No recent notes yet"
            emptySub = "Notes you create or edit will appear here."
        }
        NotesSubRoute.Tags -> {
            title = "Tags"
            notesList = emptyList()
            subtitle = "${uiState.tagCounts.size} ${if (uiState.tagCounts.size == 1) "Tag" else "Tags"}"
            preselectNb = ""
            emptyIcon = Icons.Rounded.Sell
            emptyTitle = "No tags yet"
            emptySub = "Add a tag to any note to organize by topic."
        }
        is NotesSubRoute.TagNotes -> {
            title = subRoute.tag
            notesList = uiState.allDisplayNotes.filter { it.note.tag.equals(subRoute.tag, ignoreCase = true) }
            subtitle = "${notesList.size} ${if (notesList.size == 1) "Note" else "Notes"}"
            preselectNb = ""
            emptyIcon = Icons.Rounded.Sell
            emptyTitle = "No notes tagged \"${subRoute.tag}\""
            emptySub = "Assign this tag in the note editor to see notes here."
        }
    }

    // No top back button per spec; system back gesture returns.
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = subListState,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 140.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!selectionMode) {
                item(key = "sub_header", contentType = "header") {
                    val searchOrigin = remember { mutableStateOf(TransformOrigin.Center) }
                    SwayTopHeader(
                        onProfileClick = onProfileClick,
                        firstActionIcon = Icons.Rounded.Search,
                        firstActionDescription = stringResource(R.string.cd_search),
                        onFirstActionClick = { onSearchClick(searchOrigin.value) },
                        firstActionTag = "notes_sub_search_button",
                        onFirstActionOrigin = { searchOrigin.value = it },
                        secondActionIcon = Icons.Rounded.MoreHoriz,
                        secondActionDescription = stringResource(R.string.cd_more_options),
                        onSecondActionClick = onMoreClick,
                        secondActionTag = "notes_sub_more_button",
                    )
                }
            } else {
                item(key = "sub_sel_spacer") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }

            item(key = "sub_title", contentType = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = title, style = SwayTextStyles.headlineLg, color = colors.onSurface)
                    Text(text = subtitle, style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
                }
            }

            if (subRoute == NotesSubRoute.Tags) {
                if (uiState.tagCounts.isEmpty()) {
                    item(key = "tags_empty", contentType = "empty_card") {
                        SwayEmptyCard(icon = emptyIcon, title = emptyTitle, subtitle = emptySub)
                    }
                } else {
                    item(key = "tags_list_card", contentType = "tags_list") {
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
                            uiState.tagCounts.forEachIndexed { idx, tc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) {
                                            haptics.soft()
                                            onOpenSubRoute(NotesSubRoute.TagNotes(tc.tag))
                                        }
                                        .heightIn(min = 54.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sell,
                                            contentDescription = null,
                                            tint = colors.accentBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(tc.tag, style = SwayTextStyles.labelLg, color = colors.onSurface)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            tc.count.toString(),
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
                                if (idx < uiState.tagCounts.lastIndex) {
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            } else if (notesList.isEmpty()) {
                item(key = "sub_empty", contentType = "empty_card") {
                    SwayEmptyCard(
                        icon = emptyIcon,
                        title = emptyTitle,
                        subtitle = emptySub,
                        actionLabel = "New Note",
                        onActionClick = { onAddNote(preselectNb) },
                    )
                }
            } else {
                val pinnedSubNotes = notesList.filter { it.note.isPinned }
                val unpinnedSubNotes = notesList.filter { !it.note.isPinned }
                if (pinnedSubNotes.isNotEmpty()) {
                    item(key = "sub_pinned_heading", contentType = "section_header") {
                        Text(
                            text = "Pinned",
                            style = SwayTextStyles.titleMd,
                            color = colors.onSurface,
                        )
                    }
                    items(
                        items = pinnedSubNotes,
                        key = { "sub_pinned_note_${it.note.id}" },
                        contentType = { "note_card" },
                    ) { item ->
                        val isSelected = item.note.id in selectedNoteIds
                        NoteCard(
                            item = item,
                            onClick = {
                                if (selectionMode) onToggleSelect(item.note.id) else onNoteClick(item.note)
                            },
                            onLongClick = { bounds ->
                                if (selectionMode) onToggleSelect(item.note.id) else openNoteMenu(item, bounds)
                            },
                            selectionMode = selectionMode,
                            isSelected = isSelected,
                            modifier = Modifier.animateItem(
                                placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                            ),
                        )
                    }
                }
                items(
                    items = unpinnedSubNotes,
                    key = { "sub_note_${it.note.id}" },
                    contentType = { "note_card" },
                ) { item ->
                    val isSelected = item.note.id in selectedNoteIds
                    NoteCard(
                        item = item,
                        onClick = {
                            if (selectionMode) onToggleSelect(item.note.id) else onNoteClick(item.note)
                        },
                        onLongClick = { bounds ->
                            if (selectionMode) onToggleSelect(item.note.id) else openNoteMenu(item, bounds)
                        },
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        modifier = Modifier.animateItem(
                            placementSpec = SwayMotion.listPlacementSpec(SwayTheme.reduceMotion),
                        ),
                    )
                }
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = modifier
            .testTag("browse_${label.lowercase()}")
            .swayPressScale(pressed)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    haptics.soft()
                    onClick()
                },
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
                .background(bg),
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
            color = colors.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    item: DisplayNoteItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: ((Rect) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    isPreview: Boolean = false,
) {
    val note = item.note
    val colors = SwayTheme.colors
    val cardBg = colors.cardForKey(note.colorKey)
    val dateBadgeColor = colors.accentForKey(note.colorKey)
    val dateBadgeInk = colors.onAccentForKey(note.colorKey)
    val tagBadgeColor = if (note.colorKey == "yellow") colors.accentOrange else colors.accentPink
    val priorityColor = item.priorityColorHex?.let { parseCustomColor(it) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var coordsRef by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .then(if (isPreview) Modifier else Modifier.onGloballyPositioned { coordsRef = it })
            .testTag("note_card_${note.id}")
            .fillMaxWidth()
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
            .padding(16.dp),
    ) {
        NoteCardWatermark(
            tintKey = note.colorKey,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 14.dp),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = note.title,
                    style = SwayTextStyles.titleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selectionMode && !isPreview) {
                    SwaySelectionCheckBadge(selected = isSelected)
                } else if (note.isPinned) {
                    SwayPinBadge()
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.body.ifBlank { "Tap to add details…" },
                style = SwayTextStyles.bodySm,
                color = colors.onSurfaceMuted,
                maxLines = 2,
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
                if (note.priority.isNotBlank() && priorityColor != null) {
                    SwayBadge(
                        text = note.priority,
                        backgroundColor = priorityColor,
                        contentColor = contrastInkFor(priorityColor),
                    )
                }
            }
        }
    }
}
