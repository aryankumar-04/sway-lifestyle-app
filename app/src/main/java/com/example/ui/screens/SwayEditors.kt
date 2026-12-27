package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.GoalEntity
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.ui.components.SwayPrimaryButton
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint
import java.util.TimeZone
import kotlin.math.abs
import kotlinx.coroutines.launch

private val tintOptions = listOf("lavender", "blue", "pink", "yellow")

/**
 * Dismisses field focus and keyboard only after a deliberate user scroll drag exceeding [threshold].
 * Ignores programmatic BringIntoView auto-scrolls while typing.
 */
@Composable
internal fun rememberDismissKeyboardOnLargeScroll(
    imeVisible: Boolean,
    threshold: Dp = 96.dp,
): NestedScrollConnection {
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val thresholdPx = remember(density, threshold) { with(density) { threshold.toPx() } }

    return remember(imeVisible, focusManager, keyboard, thresholdPx) {
        object : NestedScrollConnection {
            private var accumulated = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!imeVisible || source != NestedScrollSource.UserInput) {
                    accumulated = 0f
                    return Offset.Zero
                }
                accumulated += abs(available.y)
                if (accumulated >= thresholdPx) {
                    accumulated = 0f
                    focusManager.clearFocus()
                    keyboard?.hide()
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                accumulated = 0f
                return Velocity.Zero
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.bringFieldIntoViewOnFocus(
    requester: BringIntoViewRequester,
): Modifier {
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusChanged { state ->
            if (state.isFocused) {
                scope.launch { requester.bringIntoView() }
            }
        }
}

@Composable
private fun EditorChrome(
    title: String,
    canDelete: Boolean,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = SwayTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)

    // Back closes keyboard first, then closes the editor screen.
    BackHandler {
        if (imeVisible) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else {
            onBack()
        }
    }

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
                // Single inset application from Scaffold(safeDrawing) — never add imePadding() here.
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
                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        onBack()
                    },
                    modifier = Modifier.testTag("editor_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.onSurface,
                    )
                }
                Text(
                    text = title,
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (imeVisible) {
                        TextButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                onSave()
                            },
                            enabled = saveEnabled,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("editor_top_save_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                                color = if (saveEnabled) colors.primary else colors.onSurfaceMuted.copy(alpha = 0.5f),
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("editor_delete")) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete),
                                tint = colors.accentPink,
                            )
                        }
                    } else if (!imeVisible) {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(dismissOnScroll)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
                Spacer(modifier = Modifier.height(if (imeVisible) 24.dp else 12.dp))
            }

            if (!imeVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    SwayPrimaryButton(
                        text = stringResource(R.string.save),
                        enabled = saveEnabled,
                        onClick = onSave,
                        testTag = "editor_save_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorTintPicker(
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val colors = SwayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Card Color", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            tintOptions.forEach { key ->
                val accent = colors.accentForTint(SwayTint.fromKey(key))
                val active = selectedKey == key
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (active) 2.dp else 0.dp,
                            color = if (active) colors.onSurface else Color.Transparent,
                            shape = CircleShape,
                        )
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(role = Role.RadioButton) { onSelect(key) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected $key",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val colors = SwayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options, key = { it }, contentType = { "chip" }) { opt ->
                val active = opt.equals(selected, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (active) colors.primary else colors.surfaceCard)
                        .border(1.dp, if (active) colors.primary else colors.borderSubtle, CircleShape)
                        .clickable(role = Role.RadioButton) { onSelect(opt) }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = opt,
                        style = SwayTextStyles.labelLg,
                        color = if (active) Color.White else colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SwayTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceCard)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = SwayTextStyles.labelLg, color = colors.onSurface)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primary),
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SwayTheme.colors.primary,
    unfocusedBorderColor = SwayTheme.colors.borderSubtle,
    focusedContainerColor = SwayTheme.colors.surfaceCard,
    unfocusedContainerColor = SwayTheme.colors.surfaceCard,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun MultilineOutlinedField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    labelText: String,
    minLines: Int,
    maxLength: Int,
    focusRequester: FocusRequester,
    bringIntoViewRequester: BringIntoViewRequester,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val cursorPaddingPx = remember(density) { with(density) { 28.dp.toPx() } }
    var isFocused by remember { mutableStateOf(false) }
    var lastSelection by remember { mutableIntStateOf(-1) }
    var lastLength by remember { mutableIntStateOf(-1) }
    var latestLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    LaunchedEffect(isFocused, value.selection.end, value.text.length, latestLayout) {
        val layout = latestLayout ?: return@LaunchedEffect
        if (!isFocused) return@LaunchedEffect
        val end = value.selection.end.coerceIn(0, value.text.length)
        if (end != lastSelection || value.text.length != lastLength) {
            lastSelection = end
            lastLength = value.text.length
            val rect = layout.getCursorRect(end).inflate(cursorPaddingPx)
            bringIntoViewRequester.bringIntoView(rect)
        }
    }

    val colorsSpec = fieldColors()
    val shape = RoundedCornerShape(16.dp)

    BasicTextField(
        value = value,
        onValueChange = { next ->
            if (next.text.length <= maxLength) {
                onValueChange(next)
            } else {
                val trimmed = next.text.take(maxLength)
                onValueChange(
                    next.copy(
                        text = trimmed,
                        selection = TextRange(
                            next.selection.start.coerceAtMost(trimmed.length),
                            next.selection.end.coerceAtMost(trimmed.length),
                        ),
                    ),
                )
            }
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = false,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Default,
        ),
        interactionSource = interactionSource,
        onTextLayout = { latestLayout = it },
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    lastSelection = -1
                    scope.launch { bringIntoViewRequester.bringIntoView() }
                }
            },
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value.text,
                visualTransformation = VisualTransformation.None,
                innerTextField = innerTextField,
                label = { Text(labelText) },
                singleLine = false,
                enabled = true,
                isError = false,
                interactionSource = interactionSource,
                colors = colorsSpec,
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = false,
                        interactionSource = interactionSource,
                        colors = colorsSpec,
                        shape = shape,
                    )
                },
            )
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteEditorScreen(
    initialNote: NoteEntity,
    isNew: Boolean,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onSave: (NoteEntity) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var title by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.title) }
    var bodyValue by rememberSaveable(initialNote.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialNote.body))
    }
    var notebook by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.notebook.ifBlank { "Personal" }) }
    var tag by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.tag) }
    var colorKey by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.colorKey) }
    var isPinned by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.isPinned) }
    var isShortcut by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.isShortcut) }

    val titleRequester = remember { BringIntoViewRequester() }
    val bodyRequester = remember { BringIntoViewRequester() }
    val tagRequester = remember { BringIntoViewRequester() }
    val bodyFocus = remember { FocusRequester() }

    EditorChrome(
        title = if (isNew) "New Note" else "Edit Note",
        canDelete = !isNew,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialNote) },
        saveEnabled = title.isNotBlank(),
        onSave = {
            onSave(
                initialNote.copy(
                    title = title.trim().take(100),
                    body = bodyValue.text.trim().take(4000),
                    notebook = notebook.trim().ifBlank { "Personal" },
                    tag = tag.trim().take(32),
                    colorKey = colorKey,
                    isPinned = isPinned,
                    isShortcut = isShortcut,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { bodyFocus.requestFocus() },
            ),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .bringFieldIntoViewOnFocus(titleRequester)
                .testTag("note_title_input"),
        )
        MultilineOutlinedField(
            value = bodyValue,
            onValueChange = { bodyValue = it },
            labelText = "Write your note…",
            minLines = 5,
            maxLength = 4000,
            focusRequester = bodyFocus,
            bringIntoViewRequester = bodyRequester,
            modifier = Modifier.testTag("note_body_input"),
        )
        SelectChipRow(
            label = "Notebook",
            options = listOf("Personal", "College", "Work", "Ideas"),
            selected = notebook,
            onSelect = { notebook = it },
        )
        OutlinedTextField(
            value = tag,
            onValueChange = { tag = it.take(32) },
            label = { Text("Tag (e.g. Design, High Priority, Study)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                },
            ),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .bringFieldIntoViewOnFocus(tagRequester),
        )
        ColorTintPicker(selectedKey = colorKey, onSelect = { colorKey = it })
        ToggleSettingRow("Pin to Notes", isPinned) { isPinned = it }
        ToggleSettingRow("Add to Shortcut", isShortcut) { isShortcut = it }
        if (title.isBlank()) {
            Text(
                text = "Enter a title to save this note.",
                style = SwayTextStyles.bodySm,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TaskEditorScreen(
    initialTask: TaskEntity,
    isNew: Boolean,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onSave: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var title by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.title) }
    var status by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.status) }
    var tag by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.tag.ifBlank { "Medium" }) }
    var colorKey by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.colorKey) }
    var dueDateMillis by rememberSaveable(initialTask.id) {
        mutableLongStateOf(initialTask.dueDateMillis ?: DateUtils.startOfDayMillis())
    }
    var dueTimeMinutes by rememberSaveable(initialTask.id) { mutableIntStateOf(initialTask.dueTimeMinutes ?: (10 * 60)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val titleRequester = remember { BringIntoViewRequester() }

    if (showDatePicker) {
        val tzOffset = TimeZone.getDefault().getOffset(dueDateMillis)
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis + tzOffset)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { utc ->
                            val off = TimeZone.getDefault().getOffset(utc)
                            dueDateMillis = DateUtils.startOfDayMillis(utc - off)
                        }
                        showDatePicker = false
                    },
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = dueTimeMinutes / 60,
            initialMinute = dueTimeMinutes % 60,
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueTimeMinutes = state.hour * 60 + state.minute
                        showTimePicker = false
                    },
                ) { Text("Set Time") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = state) },
        )
    }

    EditorChrome(
        title = if (isNew) "New Task" else "Edit Task",
        canDelete = !isNew,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialTask) },
        saveEnabled = title.isNotBlank(),
        onSave = {
            val isDoneNow = status == TaskStatus.DONE.key
            onSave(
                initialTask.copy(
                    title = title.trim().take(100),
                    status = status,
                    tag = tag.trim().take(32),
                    colorKey = colorKey,
                    dueDateMillis = dueDateMillis,
                    dueTimeMinutes = dueTimeMinutes,
                    completedAt = if (isDoneNow) initialTask.completedAt ?: System.currentTimeMillis() else null,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Task title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                },
            ),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .bringFieldIntoViewOnFocus(titleRequester)
                .testTag("task_title_input"),
        )
        SelectChipRow(
            label = "Status",
            options = TaskStatus.entries.map { it.label },
            selected = TaskStatus.fromKey(status).label,
            onSelect = { label ->
                status = TaskStatus.entries.first { it.label == label }.key
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PickerFieldButton(
                label = "Due Date",
                value = DateUtils.formatMediumDate(dueDateMillis),
                icon = Icons.Rounded.CalendarToday,
                onClick = { showDatePicker = true },
                modifier = Modifier.weight(1f),
            )
            PickerFieldButton(
                label = "Time",
                value = DateUtils.formatMinutesOfDay(context, dueTimeMinutes),
                icon = Icons.Rounded.Schedule,
                onClick = { showTimePicker = true },
                modifier = Modifier.weight(1f),
            )
        }
        SelectChipRow(
            label = "Label",
            options = listOf("High Priority", "Medium", "Design", "Meeting", "Study", "Work"),
            selected = tag,
            onSelect = { tag = it },
        )
        ColorTintPicker(selectedKey = colorKey, onSelect = { colorKey = it })
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EventEditorScreen(
    initialEvent: EventEntity,
    isNew: Boolean,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onSave: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val context = LocalContext.current

    var title by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.title) }
    var notesValue by rememberSaveable(initialEvent.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialEvent.notes))
    }
    var dateMillis by rememberSaveable(initialEvent.id) { mutableLongStateOf(initialEvent.dateMillis) }
    var startMin by rememberSaveable(initialEvent.id) { mutableIntStateOf(initialEvent.startMinutes) }
    var endMin by rememberSaveable(initialEvent.id) { mutableIntStateOf(initialEvent.endMinutes) }
    var isBreak by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.isBreak) }
    var isFocus by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.isFocusBlock) }
    var colorKey by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.colorKey) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editingStartTime by remember { mutableStateOf<Boolean?>(null) }

    val titleRequester = remember { BringIntoViewRequester() }
    val notesRequester = remember { BringIntoViewRequester() }
    val notesFocus = remember { FocusRequester() }

    val timeValid = endMin > startMin

    if (showDatePicker) {
        val tzOffset = TimeZone.getDefault().getOffset(dateMillis)
        val state = rememberDatePickerState(initialSelectedDateMillis = dateMillis + tzOffset)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { utc ->
                            val off = TimeZone.getDefault().getOffset(utc)
                            dateMillis = DateUtils.startOfDayMillis(utc - off)
                        }
                        showDatePicker = false
                    },
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    editingStartTime?.let { isStart ->
        val current = if (isStart) startMin else endMin
        val state = rememberTimePickerState(initialHour = current / 60, initialMinute = current % 60)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingStartTime = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = state.hour * 60 + state.minute
                        if (isStart) {
                            startMin = picked
                            if (endMin <= startMin) endMin = (startMin + 60).coerceAtMost(23 * 60 + 59)
                        } else {
                            endMin = picked
                        }
                        editingStartTime = null
                    },
                ) { Text("Set Time") }
            },
            dismissButton = { TextButton(onClick = { editingStartTime = null }) { Text("Cancel") } },
            text = { TimePicker(state = state) },
        )
    }

    EditorChrome(
        title = if (isNew) "New Event" else "Edit Event",
        canDelete = !isNew,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialEvent) },
        saveEnabled = title.isNotBlank() && timeValid,
        onSave = {
            onSave(
                initialEvent.copy(
                    title = title.trim().take(100),
                    notes = notesValue.text.trim().take(1000),
                    dateMillis = dateMillis,
                    startMinutes = startMin,
                    endMinutes = endMin,
                    isBreak = isBreak,
                    isFocusBlock = isFocus,
                    colorKey = colorKey,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Event title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { notesFocus.requestFocus() },
            ),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .bringFieldIntoViewOnFocus(titleRequester)
                .testTag("event_title_input"),
        )
        PickerFieldButton(
            label = "Date",
            value = DateUtils.formatFullDate(dateMillis),
            icon = Icons.Rounded.CalendarToday,
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PickerFieldButton(
                label = "Start",
                value = DateUtils.formatMinutesOfDay(context, startMin),
                icon = Icons.Rounded.Schedule,
                onClick = { editingStartTime = true },
                modifier = Modifier.weight(1f),
            )
            PickerFieldButton(
                label = "End",
                value = DateUtils.formatMinutesOfDay(context, endMin),
                icon = Icons.Rounded.Schedule,
                onClick = { editingStartTime = false },
                modifier = Modifier.weight(1f),
            )
        }
        if (!timeValid) {
            Text(
                text = "End time must be after start time.",
                style = SwayTextStyles.bodySm,
                color = colors.accentPink,
            )
        }
        MultilineOutlinedField(
            value = notesValue,
            onValueChange = { notesValue = it },
            labelText = "Notes (optional)",
            minLines = 3,
            maxLength = 1000,
            focusRequester = notesFocus,
            bringIntoViewRequester = notesRequester,
        )
        ToggleSettingRow("Focus Block", isFocus) { isFocus = it; if (it) isBreak = false }
        ToggleSettingRow("Mark as Break", isBreak) { isBreak = it; if (it) isFocus = false }
        ColorTintPicker(selectedKey = colorKey, onSelect = { colorKey = it })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalEditorScreen(
    initialGoal: GoalEntity,
    isNew: Boolean,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onSave: (GoalEntity) -> Unit,
    onDelete: (GoalEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var title by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.title) }
    var current by rememberSaveable(initialGoal.id) { mutableIntStateOf(initialGoal.currentCount) }
    var targetText by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.targetCount.toString()) }
    var iconKey by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.iconKey) }
    var colorKey by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.colorKey) }
    val target = targetText.toIntOrNull()?.coerceIn(1, 999) ?: 0
    val icons = listOf("school", "menu_book", "smartphone", "fitness", "flag")
    val titleRequester = remember { BringIntoViewRequester() }
    val targetRequester = remember { BringIntoViewRequester() }
    val targetFocus = remember { FocusRequester() }

    EditorChrome(
        title = if (isNew) "New Goal" else "Edit Goal",
        canDelete = !isNew,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialGoal) },
        saveEnabled = title.isNotBlank() && target >= 1,
        onSave = {
            onSave(
                initialGoal.copy(
                    title = title.trim().take(80),
                    currentCount = current.coerceIn(0, target),
                    targetCount = target,
                    iconKey = iconKey,
                    colorKey = colorKey,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(80) },
            label = { Text("Goal title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { targetFocus.requestFocus() },
            ),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .bringFieldIntoViewOnFocus(titleRequester)
                .testTag("goal_title_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Progress", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { if (current > 0) current-- }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = colors.onSurface)
                    }
                    Text(
                        text = current.toString(),
                        style = SwayTextStyles.titleMd.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurface,
                    )
                    IconButton(onClick = { if (current < target.coerceAtLeast(1)) current++ }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = colors.primary)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Target", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() }.take(3) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        },
                    ),
                    colors = fieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(targetFocus)
                        .bringFieldIntoViewOnFocus(targetRequester),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Icon", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                icons.forEach { key ->
                    val active = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.primary else colors.surfaceCard)
                            .border(1.dp, if (active) colors.primary else colors.borderSubtle, CircleShape)
                            .clickable(role = Role.RadioButton) { iconKey = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = goalIconForKey(key),
                            contentDescription = key,
                            tint = if (active) Color.White else colors.onSurfaceMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        ColorTintPicker(selectedKey = colorKey, onSelect = { colorKey = it })
    }
}

@Composable
private fun PickerFieldButton(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                color = colors.onSurface,
                maxLines = 1,
            )
        }
    }
}
