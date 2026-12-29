package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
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
import androidx.compose.material3.TimePickerDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
import com.example.data.ALL_DAYS_MASK
import com.example.data.CustomOptionCategory
import com.example.data.CustomOptionEntity
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.GOAL_DESCRIPTION_MAX_LENGTH
import com.example.data.GoalEntity
import com.example.data.GoalMilestoneEntity
import com.example.data.GoalPeriod
import com.example.data.GoalType
import com.example.data.NoteEntity
import com.example.data.ReminderOffset
import com.example.data.SwayDefaults
import com.example.data.SwaySaveRules
import com.example.data.TASK_DESCRIPTION_MAX_LENGTH
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.notifications.SwayReminderMath
import com.example.ui.components.ColorTintPicker
import com.example.ui.components.CustomGoalReminderDialog
import com.example.ui.components.CustomOptionDialog
import com.example.ui.components.CustomReminderOffsetDialog
import com.example.ui.components.SwayDeleteConfirmDialog
import com.example.ui.components.SwayDiscardChangesDialog
import com.example.ui.components.SwayPrimaryButton
import com.example.ui.components.swayTapBubble
import com.example.ui.theme.CharcoalDisabledAlpha
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.contrastInkFor
import com.example.ui.theme.parseCustomColor
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Dismisses field focus and keyboard only after a deliberate user scroll drag exceeding [threshold].
 */
@Composable
internal fun rememberDismissKeyboardOnLargeScroll(
    imeVisible: Boolean,
    threshold: Dp = 96.dp,
): NestedScrollConnection {
    val density = LocalDensity.current
    val haptics = LocalSwayHaptics.current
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
    deleteItemName: String = title,
    canDelete: Boolean,
    isDirty: Boolean,
    saveEnabled: Boolean,
    isSaving: Boolean,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)
    var showDiscard by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val attemptBack: () -> Unit = {
        if (imeVisible) {
            focusManager.clearFocus()
            keyboard?.hide()
        } else if (isDirty && !isSaving) {
            showDiscard = true
        } else {
            onBack()
        }
    }

    BackHandler(onBack = attemptBack)

    if (showDiscard) {
        SwayDiscardChangesDialog(
            onKeepEditing = { showDiscard = false },
            onDiscard = {
                showDiscard = false
                onBack()
            },
        )
    }

    if (showDeleteConfirm) {
        SwayDeleteConfirmDialog(
            itemName = deleteItemName,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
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
                // Single inset application from Scaffold(safeDrawing) which already includes IME.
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
                        if (isDirty && !isSaving) showDiscard = true else onBack()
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
                if (canDelete) {
                    IconButton(
                        onClick = {
                            haptics.soft()
                            focusManager.clearFocus()
                            keyboard?.hide()
                            showDeleteConfirm = true
                        },
                        modifier = Modifier.testTag("editor_delete"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete),
                            tint = colors.danger,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(dismissOnScroll)
                    .verticalScroll(scrollState),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        content()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = if (imeVisible) 18.dp else 14.dp),
                    ) {
                        SwayPrimaryButton(
                            text = stringResource(R.string.save),
                            enabled = saveEnabled,
                            isSaving = isSaving,
                            onClick = {
                                if (saveEnabled && !isSaving) {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                    onSave()
                                }
                            },
                            testTag = "editor_save_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RequiredFieldLabel(
    label: String,
    isRequired: Boolean = false,
    isMissingError: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val text = remember(label, isRequired, isMissingError, colors.danger, colors.onSurfaceMuted) {
        buildAnnotatedString {
            append(label)
            if (isRequired) {
                append(" ")
                withStyle(
                    SpanStyle(
                        color = if (isMissingError) colors.danger else colors.onSurfaceMuted,
                        fontWeight = if (isMissingError) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                ) {
                    append("*")
                }
            }
        }
    }
    Text(text = text, style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted, modifier = modifier)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    colorHexForOption: ((String) -> String?)? = null,
    addChipLabel: String? = null,
    onAddChipClick: (() -> Unit)? = null,
    onLongClickOption: ((String) -> Unit)? = null,
    allowDeselect: Boolean = false,
    isRequired: Boolean = false,
    isMissingError: Boolean = false,
    bringIntoViewRequester: BringIntoViewRequester? = null,
    longClickOpensDelete: Boolean = false,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val rowState = rememberLazyListState()
    LaunchedEffect(Unit) {
        rowState.scrollToItem(0)
    }
    val reqMod = if (bringIntoViewRequester != null) {
        Modifier.bringIntoViewRequester(bringIntoViewRequester)
    } else {
        Modifier
    }
    Column(modifier = reqMod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RequiredFieldLabel(
            label = label,
            isRequired = isRequired,
            isMissingError = isMissingError,
        )
        LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (addChipLabel != null && onAddChipClick != null) {
                item(key = "__add_chip__", contentType = "add_chip") {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.primary.copy(alpha = 0.6f), CircleShape)
                            .clickable(role = Role.Button, onClick = { haptics.soft(); onAddChipClick() })
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = addChipLabel,
                            style = SwayTextStyles.labelLg,
                            color = if (colors.isDark) colors.brandPurple else colors.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
            items(options, key = { it }, contentType = { "chip" }) { opt ->
                val active = selected.isNotBlank() && opt.equals(selected, ignoreCase = true)
                val optHex = colorHexForOption?.invoke(opt)
                val activeColor = optHex?.let { parseCustomColor(it) } ?: colors.primary
                val bg = if (active) activeColor else colors.surfaceCard
                val fg = if (active) contrastInkFor(activeColor) else colors.onSurface
                val borderCol = when {
                    active -> activeColor
                    optHex != null -> parseCustomColor(optHex)?.copy(alpha = 0.55f) ?: colors.borderSubtle
                    else -> colors.borderSubtle
                }
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .border(1.dp, borderCol, CircleShape)
                        .swayTapBubble(enabled = true)
                        .combinedClickable(
                            role = Role.RadioButton,
                            onClick = {
                                haptics.soft()
                                if (allowDeselect && active) onSelect("") else onSelect(opt)
                            },
                            onLongClick = onLongClickOption?.let { cb ->
                                {
                                    if (longClickOpensDelete) haptics.soft() else haptics.medium()
                                    cb(opt)
                                }
                            },
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = opt,
                        style = SwayTextStyles.labelLg,
                        color = fg,
                        maxLines = 1,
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
    val haptics = LocalSwayHaptics.current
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
            onCheckedChange = { next ->
                haptics.soft()
                onCheckedChange(next)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceMuted,
                uncheckedTrackColor = if (colors.isDark) colors.surfaceRaised else colors.borderSubtle.copy(alpha = 0.6f),
                uncheckedBorderColor = colors.borderSubtle,
            ),
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SwayTheme.colors.onSurface,
    unfocusedTextColor = SwayTheme.colors.onSurface,
    errorTextColor = SwayTheme.colors.onSurface,
    disabledTextColor = SwayTheme.colors.onSurface.copy(alpha = CharcoalDisabledAlpha),
    focusedBorderColor = SwayTheme.colors.primary,
    unfocusedBorderColor = SwayTheme.colors.borderSubtle,
    errorBorderColor = SwayTheme.colors.danger,
    disabledBorderColor = SwayTheme.colors.borderSubtle.copy(alpha = CharcoalDisabledAlpha),
    focusedLabelColor = SwayTheme.colors.primary,
    unfocusedLabelColor = SwayTheme.colors.onSurfaceMuted,
    errorLabelColor = SwayTheme.colors.danger,
    disabledLabelColor = SwayTheme.colors.onSurfaceMuted.copy(alpha = CharcoalDisabledAlpha),
    focusedPlaceholderColor = SwayTheme.colors.onSurfaceMuted,
    unfocusedPlaceholderColor = SwayTheme.colors.onSurfaceMuted,
    focusedContainerColor = SwayTheme.colors.surfaceCard,
    unfocusedContainerColor = SwayTheme.colors.surfaceCard,
    errorContainerColor = SwayTheme.colors.surfaceCard,
    disabledContainerColor = SwayTheme.colors.surfaceCard,
    cursorColor = SwayTheme.colors.primary,
    errorCursorColor = SwayTheme.colors.danger,
    selectionColors = TextSelectionColors(
        handleColor = SwayTheme.colors.primary,
        backgroundColor = SwayTheme.colors.primary.copy(alpha = 0.35f),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun swayDatePickerColors() = DatePickerDefaults.colors(
    containerColor = SwayTheme.colors.surfaceRaised,
    titleContentColor = SwayTheme.colors.onSurface,
    headlineContentColor = SwayTheme.colors.onSurface,
    weekdayContentColor = SwayTheme.colors.onSurfaceMuted,
    subheadContentColor = SwayTheme.colors.onSurfaceMuted,
    navigationContentColor = SwayTheme.colors.onSurface,
    yearContentColor = SwayTheme.colors.onSurface,
    currentYearContentColor = SwayTheme.colors.primary,
    selectedYearContentColor = SwayTheme.colors.onPrimary,
    selectedYearContainerColor = SwayTheme.colors.primary,
    dayContentColor = SwayTheme.colors.onSurface,
    selectedDayContentColor = SwayTheme.colors.onPrimary,
    selectedDayContainerColor = SwayTheme.colors.primary,
    todayContentColor = SwayTheme.colors.primary,
    todayDateBorderColor = SwayTheme.colors.primary,
    dividerColor = SwayTheme.colors.borderSubtle,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun swayTimePickerColors() = TimePickerDefaults.colors(
    clockDialColor = SwayTheme.colors.surfaceCard,
    selectorColor = SwayTheme.colors.primary,
    containerColor = SwayTheme.colors.surfaceRaised,
    periodSelectorSelectedContainerColor = SwayTheme.colors.primary,
    periodSelectorSelectedContentColor = SwayTheme.colors.onPrimary,
    periodSelectorUnselectedContainerColor = SwayTheme.colors.surfaceCard,
    periodSelectorUnselectedContentColor = SwayTheme.colors.onSurfaceMuted,
    timeSelectorSelectedContainerColor = SwayTheme.colors.surfacePressed,
    timeSelectorSelectedContentColor = SwayTheme.colors.onSurface,
    timeSelectorUnselectedContainerColor = SwayTheme.colors.surfaceCard,
    timeSelectorUnselectedContentColor = SwayTheme.colors.onSurfaceMuted,
    clockDialSelectedContentColor = SwayTheme.colors.onPrimary,
    clockDialUnselectedContentColor = SwayTheme.colors.onSurface,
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
    customOptions: List<CustomOptionEntity>,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onAddCustomOption: (CustomOptionCategory, name: String, colorHex: String) -> Unit,
    onRenameNotebook: (CustomOptionEntity, String) -> Unit,
    onDeleteNotebook: (CustomOptionEntity) -> Unit,
    onValidationError: (String) -> Unit = {},
    onSave: (NoteEntity) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val scope = rememberCoroutineScope()
    val initialNotebook = remember(initialNote.id, isNew) {
        if (isNew) initialNote.notebook else initialNote.notebook.ifBlank { "Personal" }
    }
    var title by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.title) }
    var bodyValue by rememberSaveable(initialNote.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialNote.body))
    }
    var notebook by rememberSaveable(initialNote.id) { mutableStateOf(initialNotebook) }
    var tag by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.tag) }
    var priority by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.priority) }
    var colorKey by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.colorKey) }
    var isPinned by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.isPinned) }
    var isShortcut by rememberSaveable(initialNote.id) { mutableStateOf(initialNote.isShortcut) }
    var isSaving by remember { mutableStateOf(false) }
    var showRequiredErrors by remember { mutableStateOf(false) }

    var showNewNotebookDialog by remember { mutableStateOf(false) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var showNewPriorityDialog by remember { mutableStateOf(false) }
    var managingNotebook by remember { mutableStateOf<CustomOptionEntity?>(null) }
    var renamingNotebook by remember { mutableStateOf<CustomOptionEntity?>(null) }
    var deletingNotebook by remember { mutableStateOf<CustomOptionEntity?>(null) }

    val customNotebooks = remember(customOptions) {
        customOptions.filter { it.category == CustomOptionCategory.NOTEBOOK.key }
    }
    val notebookNames = remember(customNotebooks) {
        (SwayDefaults.defaultNotebooks + customNotebooks.map { it.name }).distinctBy { it.lowercase() }
    }
    val customTags = remember(customOptions) {
        customOptions.filter { it.category == CustomOptionCategory.NOTE_TAG.key }
    }
    val tagNames = remember(customTags) {
        (SwayDefaults.defaultNoteTags + customTags.map { it.name }).distinctBy { it.lowercase() }
    }
    val customPriorities = remember(customOptions) {
        customOptions.filter { it.category == CustomOptionCategory.NOTE_PRIORITY.key }
    }
    val priorityNames = remember(customPriorities) {
        (SwayDefaults.defaultNotePriorities.map { it.first } + customPriorities.map { it.name }).distinctBy { it.lowercase() }
    }

    val titleFilled = title.trim().isNotEmpty()
    val notebookMissing = notebook.trim().isEmpty()
    val isDirty = SwaySaveRules.textDiffers(title, initialNote.title) ||
        SwaySaveRules.textDiffers(bodyValue.text, initialNote.body) ||
        SwaySaveRules.textDiffers(notebook, initialNotebook) ||
        SwaySaveRules.textDiffers(tag, initialNote.tag) ||
        SwaySaveRules.textDiffers(priority, initialNote.priority) ||
        colorKey != initialNote.colorKey ||
        isPinned != initialNote.isPinned ||
        isShortcut != initialNote.isShortcut
    val saveEnabled = SwaySaveRules.computeCanSave(isNew = isNew, isValid = titleFilled, isDirty = isDirty, isSaving = isSaving)

    if (showNewNotebookDialog) {
        CustomOptionDialog(
            title = "New notebook",
            existingNames = notebookNames,
            onConfirm = { name, color ->
                onAddCustomOption(CustomOptionCategory.NOTEBOOK, name, color)
                notebook = name
                showNewNotebookDialog = false
            },
            onDismiss = { showNewNotebookDialog = false },
        )
    }
    if (showNewTagDialog) {
        CustomOptionDialog(
            title = "New tag",
            existingNames = tagNames,
            onConfirm = { name, color ->
                onAddCustomOption(CustomOptionCategory.NOTE_TAG, name, color)
                tag = name
                showNewTagDialog = false
            },
            onDismiss = { showNewTagDialog = false },
        )
    }
    if (showNewPriorityDialog) {
        CustomOptionDialog(
            title = "New priority",
            existingNames = priorityNames,
            showColorPicker = true,
            onConfirm = { name, color ->
                onAddCustomOption(CustomOptionCategory.NOTE_PRIORITY, name, color)
                priority = name
                showNewPriorityDialog = false
            },
            onDismiss = { showNewPriorityDialog = false },
        )
    }
    managingNotebook?.let { opt ->
        AlertDialog(
            onDismissRequest = { managingNotebook = null },
            containerColor = colors.surfaceRaised,
            title = { Text(opt.name, style = SwayTextStyles.titleLg, color = colors.onSurface) },
            text = { Text("Rename this notebook or delete it (its notes will move to Personal).", style = SwayTextStyles.bodyMd, color = colors.onSurfaceMuted) },
            confirmButton = {
                TextButton(onClick = { managingNotebook = null; renamingNotebook = opt }) {
                    Text("Rename", color = colors.primary, fontWeight = FontWeight.SemiBold)
                }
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
    deletingNotebook?.let { opt ->
        SwayDeleteConfirmDialog(
            itemName = opt.name,
            title = "Delete \"${opt.name}\"?",
            body = "All notes in \"${opt.name}\" will be moved to Personal.",
            onConfirm = {
                if (notebook.equals(opt.name, ignoreCase = true)) notebook = "Personal"
                onDeleteNotebook(opt)
                deletingNotebook = null
            },
            onDismiss = { deletingNotebook = null },
        )
    }
    renamingNotebook?.let { opt ->
        CustomOptionDialog(
            title = "Rename notebook",
            existingNames = notebookNames,
            initialName = opt.name,
            isEditing = true,
            onConfirm = { newName, _ ->
                if (notebook.equals(opt.name, ignoreCase = true)) notebook = newName
                onRenameNotebook(opt, newName)
                renamingNotebook = null
            },
            onDismiss = { renamingNotebook = null },
        )
    }

    val titleRequester = remember { BringIntoViewRequester() }
    val bodyRequester = remember { BringIntoViewRequester() }
    val notebookRequester = remember { BringIntoViewRequester() }
    val bodyFocus = remember { FocusRequester() }

    EditorChrome(
        title = if (isNew) "New Note" else "Edit Note",
        deleteItemName = initialNote.title,
        canDelete = !isNew,
        isDirty = isDirty,
        saveEnabled = saveEnabled,
        isSaving = isSaving,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialNote) },
        onSave = {
            if (!isSaving && saveEnabled) {
                if (notebookMissing) {
                    showRequiredErrors = true
                    scope.launch { notebookRequester.bringIntoView() }
                    onValidationError("Please choose all * fields.")
                    return@EditorChrome
                }
                isSaving = true
                onSave(
                    initialNote.copy(
                        title = title.trim().take(100),
                        body = bodyValue.text.trim().take(4000),
                        notebook = notebook.trim(),
                        tag = tag.trim().take(32),
                        priority = priority.trim().take(24),
                        colorKey = colorKey,
                        isPinned = isPinned,
                        isShortcut = isShortcut,
                    ),
                )
            }
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { bodyFocus.requestFocus() }),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus(titleRequester).testTag("note_title_input"),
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
            options = notebookNames,
            selected = notebook,
            onSelect = { notebook = it },
            addChipLabel = "+ New",
            onAddChipClick = { showNewNotebookDialog = true },
            onLongClickOption = { optName ->
                customNotebooks.firstOrNull { it.name.equals(optName, ignoreCase = true) }?.let {
                    managingNotebook = it
                }
            },
            isRequired = true,
            isMissingError = showRequiredErrors && notebookMissing,
            bringIntoViewRequester = notebookRequester,
        )
        SelectChipRow(
            label = "Tag (optional, tap active to clear)",
            options = tagNames,
            selected = tag,
            onSelect = { tag = it },
            addChipLabel = "+ Custom",
            onAddChipClick = { showNewTagDialog = true },
            allowDeselect = true,
        )
        SelectChipRow(
            label = "Priority (optional)",
            options = priorityNames,
            selected = priority,
            onSelect = { priority = it },
            colorHexForOption = { opt -> SwayDefaults.colorForPriority(opt, customPriorities) },
            addChipLabel = "+ Custom",
            onAddChipClick = { showNewPriorityDialog = true },
            allowDeselect = true,
        )
        ColorTintPicker(selectedKey = colorKey, onSelect = { colorKey = it })
        ToggleSettingRow("Pin to Notes", isPinned) { isPinned = it }
        ToggleSettingRow("Add to Shortcut", isShortcut) { isShortcut = it }
        if (title.trim().isEmpty()) {
            Text(text = "Enter a title to save this note.", style = SwayTextStyles.bodySm, color = colors.onSurfaceMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TaskEditorScreen(
    initialTask: TaskEntity,
    isNew: Boolean,
    customOptions: List<CustomOptionEntity>,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onAddCustomOption: (CustomOptionCategory, name: String, colorHex: String) -> Unit,
    onDeleteCustomStatus: (CustomOptionEntity) -> Unit,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit,
    onValidationError: (String) -> Unit = {},
    onSave: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onBack: () -> Unit,
    is24Hour: Boolean = android.text.format.DateFormat.is24HourFormat(LocalContext.current),
) {
    val colors = SwayTheme.colors
    val scope = rememberCoroutineScope()
    val initialStatus = remember(initialTask.id, isNew) {
        if (isNew) "" else initialTask.status.ifBlank { TaskStatus.TODO.key }
    }
    val initialTag = remember(initialTask.id, isNew) {
        if (isNew) "" else initialTask.tag.ifBlank { "Medium" }
    }
    var title by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.title) }
    var descValue by rememberSaveable(initialTask.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialTask.description))
    }
    var status by rememberSaveable(initialTask.id) { mutableStateOf(initialStatus) }
    var tag by rememberSaveable(initialTask.id) { mutableStateOf(initialTag) }
    var colorKey by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.colorKey) }
    var dueDateMillis by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.dueDateMillis) }
    var dueTimeMinutes by rememberSaveable(initialTask.id) { mutableStateOf(initialTask.dueTimeMinutes) }
    var reminderOffset by rememberSaveable(initialTask.id) { mutableStateOf(if (isNew) null else initialTask.reminderOffsetMinutes) }
    var isSaving by remember { mutableStateOf(false) }
    var showRequiredErrors by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showNewStatusDialog by remember { mutableStateOf(false) }
    var showNewLabelDialog by remember { mutableStateOf(false) }
    var showCustomReminderDialog by remember { mutableStateOf(false) }
    var reminderHint by remember { mutableStateOf<String?>(null) }
    var deletingStatus by remember { mutableStateOf<CustomOptionEntity?>(null) }

    val hasDueDateTime = dueDateMillis != null && dueTimeMinutes != null
    val currentReminderIsPast = remember(dueDateMillis, dueTimeMinutes, reminderOffset) {
        hasDueDateTime && reminderOffset != null && SwayReminderMath.isPast(dueDateMillis!!, dueTimeMinutes!!, reminderOffset!!)
    }
    val reminderChangedAndInvalid = reminderOffset != initialTask.reminderOffsetMinutes &&
        reminderOffset != null &&
        (!hasDueDateTime || currentReminderIsPast)

    val customStatuses = remember(customOptions) {
        customOptions.filter { it.category == CustomOptionCategory.TASK_STATUS.key }
    }
    val statusLabels = remember(customStatuses) {
        (TaskStatus.entries.map { it.label } + customStatuses.map { it.name }).distinctBy { it.lowercase() }
    }
    val customLabels = remember(customOptions) {
        customOptions.filter { it.category == CustomOptionCategory.TASK_LABEL.key }
    }
    val labelNames = remember(customLabels) {
        (SwayDefaults.defaultTaskLabels.map { it.first } + customLabels.map { it.name }).distinctBy { it.lowercase() }
    }

    val titleFilled = title.trim().isNotEmpty()
    val statusMissing = status.trim().isEmpty()
    val labelMissing = tag.trim().isEmpty()
    val isDirty = SwaySaveRules.textDiffers(title, initialTask.title) ||
        SwaySaveRules.textDiffers(descValue.text, initialTask.description) ||
        status != initialStatus ||
        SwaySaveRules.textDiffers(tag, initialTag) ||
        colorKey != initialTask.colorKey ||
        dueDateMillis != initialTask.dueDateMillis ||
        dueTimeMinutes != initialTask.dueTimeMinutes ||
        reminderOffset != (if (isNew) null else initialTask.reminderOffsetMinutes)
    val saveEnabled = SwaySaveRules.computeCanSave(isNew = isNew, isValid = titleFilled, isDirty = isDirty, isSaving = isSaving)

    if (showDatePicker) {
        val seed = dueDateMillis ?: DateUtils.startOfDayMillis()
        val tzOffset = TimeZone.getDefault().getOffset(seed)
        val state = rememberDatePickerState(initialSelectedDateMillis = seed + tzOffset)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = swayDatePickerColors(),
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { utc ->
                            val off = TimeZone.getDefault().getOffset(utc)
                            dueDateMillis = DateUtils.startOfDayMillis(utc - off)
                        }
                        showDatePicker = false
                    },
                ) { Text("Select", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = colors.onSurfaceMuted) } },
        ) { DatePicker(state = state, colors = swayDatePickerColors()) }
    }

    if (showTimePicker) {
        val seed = dueTimeMinutes ?: (10 * 60)
        val state = rememberTimePickerState(initialHour = seed / 60, initialMinute = seed % 60, is24Hour = is24Hour)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.surfaceRaised,
            confirmButton = {
                TextButton(
                    onClick = {
                        dueTimeMinutes = state.hour * 60 + state.minute
                        showTimePicker = false
                    },
                ) { Text("Set Time", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel", color = colors.onSurfaceMuted) } },
            text = { TimePicker(state = state, colors = swayTimePickerColors()) },
        )
    }

    if (showNewStatusDialog) {
        CustomOptionDialog(
            title = "New status",
            existingNames = statusLabels,
            showColorPicker = true,
            onConfirm = { name, color ->
                onAddCustomOption(CustomOptionCategory.TASK_STATUS, name, color)
                status = SwaySaveRules.toCustomStatusKey(name)
                showNewStatusDialog = false
            },
            onDismiss = { showNewStatusDialog = false },
        )
    }
    if (showNewLabelDialog) {
        CustomOptionDialog(
            title = "New label",
            existingNames = labelNames,
            showColorPicker = true,
            onConfirm = { name, color ->
                onAddCustomOption(CustomOptionCategory.TASK_LABEL, name, color)
                tag = name
                showNewLabelDialog = false
            },
            onDismiss = { showNewLabelDialog = false },
        )
    }
    deletingStatus?.let { opt ->
        SwayDeleteConfirmDialog(
            itemName = opt.name,
            title = "Delete \"${opt.name}\"?",
            body = "Tasks with status \"${opt.name}\" will move to To Do.",
            onConfirm = {
                if (status == SwaySaveRules.toCustomStatusKey(opt.name)) status = TaskStatus.TODO.key
                onDeleteCustomStatus(opt)
                deletingStatus = null
            },
            onDismiss = { deletingStatus = null },
        )
    }

    if (showCustomReminderDialog && hasDueDateTime) {
        CustomReminderOffsetDialog(
            initialOffsetMinutes = reminderOffset,
            isOffsetPast = { offset -> SwayReminderMath.isPast(dueDateMillis!!, dueTimeMinutes!!, offset) },
            onConfirm = { chosenOffset ->
                showCustomReminderDialog = false
                if (reminderOffset == null) {
                    onRequestNotificationPermission { granted ->
                        if (granted) {
                            reminderOffset = chosenOffset
                            reminderHint = null
                        }
                    }
                } else {
                    reminderOffset = chosenOffset
                    reminderHint = null
                }
            },
            onDismiss = { showCustomReminderDialog = false },
        )
    }

    val titleRequester = remember { BringIntoViewRequester() }
    val descRequester = remember { BringIntoViewRequester() }
    val statusRequester = remember { BringIntoViewRequester() }
    val labelRequester = remember { BringIntoViewRequester() }
    val descFocus = remember { FocusRequester() }

    EditorChrome(
        title = if (isNew) "New Task" else "Edit Task",
        deleteItemName = initialTask.title,
        canDelete = !isNew,
        isDirty = isDirty,
        saveEnabled = saveEnabled,
        isSaving = isSaving,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialTask) },
        onSave = {
            if (!isSaving && saveEnabled) {
                if (statusMissing || labelMissing) {
                    showRequiredErrors = true
                    val targetReq = if (statusMissing) statusRequester else labelRequester
                    scope.launch { targetReq.bringIntoView() }
                    onValidationError("Please choose all * fields.")
                    return@EditorChrome
                }
                if (reminderChangedAndInvalid) {
                    onValidationError("That reminder time has already passed.")
                    return@EditorChrome
                }
                isSaving = true
                val isDoneNow = status == TaskStatus.DONE.key
                onSave(
                    initialTask.copy(
                        title = title.trim().take(100),
                        description = descValue.text.trim().take(TASK_DESCRIPTION_MAX_LENGTH),
                        status = status,
                        tag = tag.trim().take(32),
                        colorKey = colorKey,
                        dueDateMillis = dueDateMillis,
                        dueTimeMinutes = dueTimeMinutes,
                        reminderOffsetMinutes = if (dueDateMillis != null && dueTimeMinutes != null) reminderOffset else null,
                        completedAt = if (isDoneNow) initialTask.completedAt ?: System.currentTimeMillis() else null,
                    ),
                )
            }
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Task title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { descFocus.requestFocus() }),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus(titleRequester).testTag("task_title_input"),
        )
        MultilineOutlinedField(
            value = descValue,
            onValueChange = { descValue = it },
            labelText = "Description (optional)",
            minLines = 3,
            maxLength = TASK_DESCRIPTION_MAX_LENGTH,
            focusRequester = descFocus,
            bringIntoViewRequester = descRequester,
            modifier = Modifier.testTag("task_description_input"),
        )
        SelectChipRow(
            label = "Status",
            options = statusLabels,
            selected = if (status.isBlank()) "" else SwayDefaults.labelForTaskStatus(status, customStatuses),
            onSelect = { label ->
                val builtIn = TaskStatus.entries.firstOrNull { it.label.equals(label, ignoreCase = true) }
                status = builtIn?.key ?: SwaySaveRules.toCustomStatusKey(label)
            },
            colorHexForOption = { label ->
                val builtIn = TaskStatus.entries.firstOrNull { it.label.equals(label, ignoreCase = true) }
                val key = builtIn?.key ?: SwaySaveRules.toCustomStatusKey(label)
                SwayDefaults.colorForTaskStatus(key, customStatuses)
            },
            addChipLabel = "+ Custom",
            onAddChipClick = { showNewStatusDialog = true },
            onLongClickOption = { label ->
                customStatuses.firstOrNull { it.name.equals(label, ignoreCase = true) }?.let { deletingStatus = it }
            },
            isRequired = true,
            isMissingError = showRequiredErrors && statusMissing,
            bringIntoViewRequester = statusRequester,
            longClickOpensDelete = true,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerFieldButton(
                label = "Due Date (optional)",
                value = dueDateMillis?.let { DateUtils.formatMediumDate(it) } ?: "No date",
                icon = Icons.Rounded.CalendarToday,
                onClick = { showDatePicker = true },
                onClear = dueDateMillis?.let { { dueDateMillis = null; reminderOffset = null; reminderHint = null } },
                modifier = Modifier.weight(1f),
            )
            PickerFieldButton(
                label = "Time (optional)",
                value = dueTimeMinutes?.let { DateUtils.formatMinutesOfDay(is24Hour, it) } ?: "No time",
                icon = Icons.Rounded.Schedule,
                onClick = { showTimePicker = true },
                onClear = dueTimeMinutes?.let { { dueTimeMinutes = null; reminderOffset = null; reminderHint = null } },
                modifier = Modifier.weight(1f),
            )
        }
        val taskReminderOptions = remember(reminderOffset) {
            buildList {
                add(ReminderOffset.OFF.label)
                if (ReminderOffset.isCustom(reminderOffset)) {
                    add(ReminderOffset.formatLabel(reminderOffset))
                }
                ReminderOffset.entries.filter { it != ReminderOffset.OFF }.forEach { add(it.label) }
            }
        }
        val taskReminderSelected = ReminderOffset.formatLabel(reminderOffset)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectChipRow(
                label = "Reminder",
                options = taskReminderOptions,
                selected = taskReminderSelected,
                addChipLabel = "+ Custom",
                onAddChipClick = {
                    if (!hasDueDateTime) {
                        reminderOffset = null
                        reminderHint = null
                        onValidationError("Set date and time first.")
                    } else {
                        reminderHint = null
                        showCustomReminderDialog = true
                    }
                },
                onSelect = { lbl ->
                    val preset = ReminderOffset.entries.firstOrNull { it.label == lbl }
                    val chosen = when {
                        preset != null -> preset.minutes
                        lbl == ReminderOffset.formatLabel(reminderOffset) -> reminderOffset
                        else -> null
                    }
                    if (chosen == null) {
                        reminderOffset = null
                        reminderHint = null
                    } else if (!hasDueDateTime) {
                        reminderOffset = null
                        reminderHint = null
                        onValidationError("Set date and time first.")
                    } else if (SwayReminderMath.isPast(dueDateMillis!!, dueTimeMinutes!!, chosen)) {
                        reminderHint = "That reminder time has already passed."
                    } else if (reminderOffset == null) {
                        onRequestNotificationPermission { granted ->
                            if (granted) {
                                reminderOffset = chosen
                                reminderHint = null
                            }
                        }
                    } else {
                        reminderOffset = chosen
                        reminderHint = null
                    }
                },
            )
            val taskInlineHint = when {
                reminderHint != null -> reminderHint
                currentReminderIsPast -> "This reminder time has already passed."
                else -> null
            }
            if (taskInlineHint != null) {
                Text(
                    text = taskInlineHint,
                    style = SwayTextStyles.bodySm,
                    color = colors.danger,
                )
            }
        }
        SelectChipRow(
            label = "Label",
            options = labelNames,
            selected = tag,
            onSelect = { tag = it },
            colorHexForOption = { opt -> SwayDefaults.colorForTaskLabel(opt, customLabels) },
            addChipLabel = "+ Custom",
            onAddChipClick = { showNewLabelDialog = true },
            isRequired = true,
            isMissingError = showRequiredErrors && labelMissing,
            bringIntoViewRequester = labelRequester,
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
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit,
    onSave: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit,
    onBack: () -> Unit,
    is24Hour: Boolean = android.text.format.DateFormat.is24HourFormat(LocalContext.current),
) {
    val colors = SwayTheme.colors
    var title by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.title) }
    var notesValue by rememberSaveable(initialEvent.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialEvent.notes))
    }
    var dateMillis by rememberSaveable(initialEvent.id) { mutableLongStateOf(initialEvent.dateMillis) }
    var startMin by rememberSaveable(initialEvent.id) { mutableIntStateOf(initialEvent.startMinutes) }
    var endMin by rememberSaveable(initialEvent.id) { mutableIntStateOf(initialEvent.endMinutes) }
    var isBreak by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.isBreak) }
    var isFocus by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.isFocusBlock) }
    var reminderOffset by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.reminderOffsetMinutes) }
    var colorKey by rememberSaveable(initialEvent.id) { mutableStateOf(initialEvent.colorKey) }
    var isSaving by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editingStartTime by remember { mutableStateOf<Boolean?>(null) }
    var showCustomReminderDialog by remember { mutableStateOf(false) }
    var reminderHint by remember { mutableStateOf<String?>(null) }

    val currentReminderIsPast = remember(dateMillis, startMin, reminderOffset) {
        reminderOffset != null && SwayReminderMath.isPast(dateMillis, startMin, reminderOffset!!)
    }
    val reminderChangedAndInvalid = reminderOffset != initialEvent.reminderOffsetMinutes &&
        reminderOffset != null &&
        currentReminderIsPast

    val titleRequester = remember { BringIntoViewRequester() }
    val notesRequester = remember { BringIntoViewRequester() }
    val notesFocus = remember { FocusRequester() }

    val timeValid = endMin > startMin
    val isValid = title.trim().isNotEmpty() && timeValid && !reminderChangedAndInvalid
    val isDirty = SwaySaveRules.textDiffers(title, initialEvent.title) ||
        SwaySaveRules.textDiffers(notesValue.text, initialEvent.notes) ||
        dateMillis != initialEvent.dateMillis ||
        startMin != initialEvent.startMinutes ||
        endMin != initialEvent.endMinutes ||
        isBreak != initialEvent.isBreak ||
        isFocus != initialEvent.isFocusBlock ||
        reminderOffset != initialEvent.reminderOffsetMinutes ||
        colorKey != initialEvent.colorKey
    val saveEnabled = SwaySaveRules.computeCanSave(isNew = isNew, isValid = isValid, isDirty = isDirty, isSaving = isSaving)

    if (showDatePicker) {
        val tzOffset = TimeZone.getDefault().getOffset(dateMillis)
        val state = rememberDatePickerState(initialSelectedDateMillis = dateMillis + tzOffset)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = swayDatePickerColors(),
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { utc ->
                            val off = TimeZone.getDefault().getOffset(utc)
                            dateMillis = DateUtils.startOfDayMillis(utc - off)
                        }
                        showDatePicker = false
                    },
                ) { Text("Select", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = colors.onSurfaceMuted) } },
        ) { DatePicker(state = state, colors = swayDatePickerColors()) }
    }

    editingStartTime?.let { isStart ->
        val current = if (isStart) startMin else endMin
        val state = rememberTimePickerState(initialHour = current / 60, initialMinute = current % 60, is24Hour = is24Hour)
        AlertDialog(
            onDismissRequest = { editingStartTime = null },
            containerColor = colors.surfaceRaised,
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
                ) { Text("Set Time", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { editingStartTime = null }) { Text("Cancel", color = colors.onSurfaceMuted) } },
            text = { TimePicker(state = state, colors = swayTimePickerColors()) },
        )
    }

    if (showCustomReminderDialog) {
        CustomReminderOffsetDialog(
            initialOffsetMinutes = reminderOffset,
            isOffsetPast = { offset -> SwayReminderMath.isPast(dateMillis, startMin, offset) },
            onConfirm = { chosenOffset ->
                showCustomReminderDialog = false
                if (reminderOffset == null) {
                    onRequestNotificationPermission { granted ->
                        if (granted) {
                            reminderOffset = chosenOffset
                            reminderHint = null
                        }
                    }
                } else {
                    reminderOffset = chosenOffset
                    reminderHint = null
                }
            },
            onDismiss = { showCustomReminderDialog = false },
        )
    }

    // Required order: Title, Notes, Date, Start/End, toggles, Reminder, Color
    EditorChrome(
        title = if (isNew) "New Event" else "Edit Event",
        deleteItemName = initialEvent.title,
        canDelete = !isNew,
        isDirty = isDirty,
        saveEnabled = saveEnabled,
        isSaving = isSaving,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialEvent) },
        onSave = {
            if (!isSaving && saveEnabled) {
                isSaving = true
                onSave(
                    initialEvent.copy(
                        title = title.trim().take(100),
                        notes = notesValue.text.trim().take(1000),
                        dateMillis = dateMillis,
                        startMinutes = startMin,
                        endMinutes = endMin,
                        isBreak = isBreak,
                        isFocusBlock = isFocus,
                        reminderOffsetMinutes = reminderOffset,
                        colorKey = colorKey,
                    ),
                )
            }
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Event title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { notesFocus.requestFocus() }),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus(titleRequester).testTag("event_title_input"),
        )
        MultilineOutlinedField(
            value = notesValue,
            onValueChange = { notesValue = it },
            labelText = "Notes (optional)",
            minLines = 3,
            maxLength = 1000,
            focusRequester = notesFocus,
            bringIntoViewRequester = notesRequester,
        )
        PickerFieldButton(
            label = "Date",
            value = DateUtils.formatFullDate(dateMillis),
            icon = Icons.Rounded.CalendarToday,
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerFieldButton(
                label = "Start",
                value = DateUtils.formatMinutesOfDay(is24Hour, startMin),
                icon = Icons.Rounded.Schedule,
                onClick = { editingStartTime = true },
                modifier = Modifier.weight(1f),
            )
            PickerFieldButton(
                label = "End",
                value = DateUtils.formatMinutesOfDay(is24Hour, endMin),
                icon = Icons.Rounded.Schedule,
                onClick = { editingStartTime = false },
                modifier = Modifier.weight(1f),
            )
        }
        if (!timeValid) {
            Text(text = "End time must be after start time.", style = SwayTextStyles.bodySm, color = colors.accentPink)
        }
        ToggleSettingRow("Focus Block", isFocus) { isFocus = it; if (it) isBreak = false }
        ToggleSettingRow("Mark as Break", isBreak) { isBreak = it; if (it) isFocus = false }
        val eventReminderOptions = remember(reminderOffset) {
            buildList {
                add(ReminderOffset.OFF.label)
                if (ReminderOffset.isCustom(reminderOffset)) {
                    add(ReminderOffset.formatLabel(reminderOffset))
                }
                ReminderOffset.entries.filter { it != ReminderOffset.OFF }.forEach { add(it.label) }
            }
        }
        val eventReminderSelected = ReminderOffset.formatLabel(reminderOffset)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectChipRow(
                label = "Reminder",
                options = eventReminderOptions,
                selected = eventReminderSelected,
                addChipLabel = "+ Custom",
                onAddChipClick = {
                    reminderHint = null
                    showCustomReminderDialog = true
                },
                onSelect = { lbl ->
                    val preset = ReminderOffset.entries.firstOrNull { it.label == lbl }
                    val chosen = when {
                        preset != null -> preset.minutes
                        lbl == ReminderOffset.formatLabel(reminderOffset) -> reminderOffset
                        else -> null
                    }
                    if (chosen == null) {
                        reminderOffset = null
                        reminderHint = null
                    } else if (SwayReminderMath.isPast(dateMillis, startMin, chosen)) {
                        reminderHint = "That reminder time has already passed."
                    } else if (reminderOffset == null) {
                        onRequestNotificationPermission { granted ->
                            if (granted) {
                                reminderOffset = chosen
                                reminderHint = null
                            }
                        }
                    } else {
                        reminderOffset = chosen
                        reminderHint = null
                    }
                },
            )
            val eventInlineHint = when {
                reminderHint != null -> reminderHint
                currentReminderIsPast -> "This reminder time has already passed."
                else -> null
            }
            if (eventInlineHint != null) {
                Text(
                    text = eventInlineHint,
                    style = SwayTextStyles.bodySm,
                    color = colors.danger,
                )
            }
        }
        ColorTintPicker(selectedKey = colorKey, onSelect = { colorKey = it })
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorScreen(
    initialGoal: GoalEntity,
    initialMilestones: List<GoalMilestoneEntity>,
    isNew: Boolean,
    customOptions: List<CustomOptionEntity>,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onAddCustomOption: (CustomOptionCategory, name: String, colorHex: String) -> Unit,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit,
    onValidationError: (String) -> Unit = {},
    onSave: (GoalEntity, List<GoalMilestoneEntity>?) -> Unit,
    onDelete: (GoalEntity) -> Unit,
    onBack: () -> Unit,
    is24Hour: Boolean = android.text.format.DateFormat.is24HourFormat(LocalContext.current),
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val scope = rememberCoroutineScope()

    val initialTypeKey = remember(initialGoal.id, isNew) { if (isNew) "" else initialGoal.type }
    val initialUnit = remember(initialGoal.id, isNew) { if (isNew) "" else initialGoal.unit.ifBlank { "lessons" } }
    val initialActivity = remember(initialGoal.id, isNew) { if (isNew) "" else initialGoal.activityName }
    val initialDaysMask = remember(initialGoal.id, isNew) { if (isNew) 0 else initialGoal.activeDaysMask }
    val initialIconKey = remember(initialGoal.id, isNew) { if (isNew) "" else initialGoal.iconKey }
    val initialReminderEnabled = remember(initialGoal.id, isNew) { if (isNew) false else initialGoal.isReminderEnabled }

    var title by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.title) }
    var descValue by rememberSaveable(initialGoal.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialGoal.description))
    }
    var goalTypeKey by rememberSaveable(initialGoal.id) { mutableStateOf(initialTypeKey) }
    var periodKey by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.period) }
    var isYesNo by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.isYesNo) }
    var activityName by rememberSaveable(initialGoal.id) { mutableStateOf(initialActivity) }
    var unit by rememberSaveable(initialGoal.id) { mutableStateOf(initialUnit) }
    var targetText by rememberSaveable(initialGoal.id) {
        mutableStateOf(
            if (initialGoal.targetAmount > 0.0) com.example.data.formatGoalAmount(initialGoal.targetAmount)
            else initialGoal.targetCount.coerceAtLeast(1).toString(),
        )
    }
    val initialStartDate = remember(initialGoal.id) {
        if (initialGoal.startDateMillis > 0L) initialGoal.startDateMillis else DateUtils.startOfDayMillis()
    }
    var startDateMillis by rememberSaveable(initialGoal.id) {
        mutableLongStateOf(initialStartDate)
    }
    var endDateMillis by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.endDateMillis) }
    var activeDaysMask by rememberSaveable(initialGoal.id) { mutableIntStateOf(initialDaysMask) }
    var reminderEnabled by rememberSaveable(initialGoal.id) { mutableStateOf(initialReminderEnabled) }
    var reminderTimeMin by rememberSaveable(initialGoal.id) { mutableIntStateOf(initialGoal.reminderTimeMinutes ?: (9 * 60)) }
    var iconKey by rememberSaveable(initialGoal.id) { mutableStateOf(initialIconKey) }
    var colorKey by rememberSaveable(initialGoal.id) { mutableStateOf(initialGoal.colorKey) }
    var milestones by remember(initialGoal.id) { mutableStateOf(initialMilestones) }
    var newMilestoneText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var showRequiredErrors by remember { mutableStateOf(false) }

    var datePickerMode by remember { mutableStateOf<String?>(null) } // "start" | "end"
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var showCustomReminderDialog by remember { mutableStateOf(false) }
    var goalReminderHint by remember { mutableStateOf<String?>(null) }
    var showNewActivityDialog by remember { mutableStateOf(false) }
    var showNewUnitDialogFor by remember { mutableStateOf<GoalType?>(null) }
    var pendingDeleteMilestoneIdx by remember { mutableStateOf<Int?>(null) }

    val selectedGoalType: GoalType? = goalTypeKey.takeIf { it.isNotBlank() }?.let { GoalType.fromKey(it) }
    val goalPeriod = GoalPeriod.fromKey(periodKey)
    val customActivities = remember(customOptions) {
        customOptions.filter { it.category == CustomOptionCategory.FITNESS_ACTIVITY.key }
    }
    val activityNames = remember(customActivities) {
        (SwayDefaults.defaultFitnessActivities + customActivities.map { it.name }).distinctBy { it.lowercase() }
    }
    val habitUnitOptions = remember(customOptions, unit, selectedGoalType) {
        val custom = customOptions.filter { it.category == CustomOptionCategory.GOAL_UNIT_HABIT.key }.map { it.name }
        val activeCustom = if (selectedGoalType == GoalType.HABIT && unit.isNotBlank() && unit != "milestones") listOf(unit) else emptyList()
        (SwayDefaults.habitUnits + custom + activeCustom).distinctBy { it.lowercase() }
    }
    val fitnessUnitOptions = remember(customOptions, unit, selectedGoalType) {
        val custom = customOptions.filter { it.category == CustomOptionCategory.GOAL_UNIT_FITNESS.key }.map { it.name }
        val activeCustom = if (selectedGoalType == GoalType.FITNESS && unit.isNotBlank() && unit != "milestones") listOf(unit) else emptyList()
        (SwayDefaults.fitnessUnits + custom + activeCustom).distinctBy { it.lowercase() }
    }
    val studyUnitOptions = remember(customOptions, unit, selectedGoalType) {
        val custom = customOptions.filter { it.category == CustomOptionCategory.GOAL_UNIT_STUDY.key }.map { it.name }
        val activeCustom = if (selectedGoalType == GoalType.STUDY && unit.isNotBlank() && unit != "milestones") listOf(unit) else emptyList()
        (SwayDefaults.studyUnits + custom + activeCustom).distinctBy { it.lowercase() }
    }
    val goalReminderNoUpcoming = remember(reminderEnabled, reminderTimeMin, activeDaysMask, startDateMillis, endDateMillis) {
        reminderEnabled && SwayReminderMath.computeNextGoalTimeTriggerMillis(
            timeMinutes = reminderTimeMin,
            activeDaysMask = activeDaysMask,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
        ) == null
    }
    val goalReminderChangedInvalid = reminderEnabled &&
        (reminderEnabled != initialReminderEnabled || reminderTimeMin != initialGoal.reminderTimeMinutes || activeDaysMask != initialDaysMask) &&
        goalReminderNoUpcoming

    val parsedTarget = targetText.toDoubleOrNull() ?: 0.0
    val targetValid = when (selectedGoalType) {
        null -> true
        GoalType.PROJECT -> true
        GoalType.HABIT -> isYesNo || parsedTarget > 0.0
        else -> parsedTarget > 0.0
    }
    val showsActivity = selectedGoalType == GoalType.FITNESS
    val showsUnits = selectedGoalType == GoalType.FITNESS ||
        selectedGoalType == GoalType.STUDY ||
        (selectedGoalType == GoalType.HABIT && !isYesNo)

    val goalTypeMissing = selectedGoalType == null
    val activityMissing = showsActivity && activityName.trim().isEmpty()
    val unitMissing = showsUnits && unit.trim().isEmpty()
    val daysMissing = (activeDaysMask and ALL_DAYS_MASK) == 0
    val iconMissing = iconKey.isBlank()

    val titleFilled = title.trim().isNotEmpty()
    val initialMilestonesSig = remember(initialMilestones) { initialMilestones.map { it.title to it.isDone } }
    val currentMilestonesSig = milestones.map { it.title to it.isDone }
    val isDirty = SwaySaveRules.textDiffers(title, initialGoal.title) ||
        SwaySaveRules.textDiffers(descValue.text, initialGoal.description) ||
        goalTypeKey != initialTypeKey ||
        periodKey != initialGoal.period ||
        isYesNo != initialGoal.isYesNo ||
        SwaySaveRules.textDiffers(activityName, initialActivity) ||
        SwaySaveRules.textDiffers(unit, initialUnit) ||
        parsedTarget != initialGoal.effectiveTarget ||
        startDateMillis != initialStartDate ||
        endDateMillis != initialGoal.endDateMillis ||
        activeDaysMask != initialDaysMask ||
        reminderEnabled != initialReminderEnabled ||
        (reminderEnabled && reminderTimeMin != (initialGoal.reminderTimeMinutes ?: (9 * 60))) ||
        iconKey != initialIconKey ||
        colorKey != initialGoal.colorKey ||
        currentMilestonesSig != initialMilestonesSig
    val saveEnabled = SwaySaveRules.computeCanSave(isNew = isNew, isValid = titleFilled, isDirty = isDirty, isSaving = isSaving)

    datePickerMode?.let { mode ->
        val seed = if (mode == "start") startDateMillis else (endDateMillis ?: startDateMillis)
        val tzOffset = TimeZone.getDefault().getOffset(seed)
        val state = rememberDatePickerState(initialSelectedDateMillis = seed + tzOffset)
        DatePickerDialog(
            onDismissRequest = { datePickerMode = null },
            colors = swayDatePickerColors(),
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { utc ->
                            val off = TimeZone.getDefault().getOffset(utc)
                            val local = DateUtils.startOfDayMillis(utc - off)
                            if (mode == "start") startDateMillis = local else endDateMillis = local
                        }
                        datePickerMode = null
                    },
                ) { Text("Select", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { datePickerMode = null }) { Text("Cancel", color = colors.onSurfaceMuted) } },
        ) { DatePicker(state = state, colors = swayDatePickerColors()) }
    }

    if (showReminderTimePicker) {
        val state = rememberTimePickerState(initialHour = reminderTimeMin / 60, initialMinute = reminderTimeMin % 60, is24Hour = is24Hour)
        AlertDialog(
            onDismissRequest = { showReminderTimePicker = false },
            containerColor = colors.surfaceRaised,
            confirmButton = {
                TextButton(onClick = { reminderTimeMin = state.hour * 60 + state.minute; showReminderTimePicker = false }) { Text("Set Time", color = colors.primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showReminderTimePicker = false }) { Text("Cancel", color = colors.onSurfaceMuted) } },
            text = { TimePicker(state = state, colors = swayTimePickerColors()) },
        )
    }

    if (showNewActivityDialog) {
        CustomOptionDialog(
            title = "Custom activity",
            existingNames = activityNames,
            onConfirm = { name, color ->
                onAddCustomOption(CustomOptionCategory.FITNESS_ACTIVITY, name, color)
                activityName = name
                showNewActivityDialog = false
            },
            onDismiss = { showNewActivityDialog = false },
        )
    }

    showNewUnitDialogFor?.let { type ->
        val (cat, existing) = when (type) {
            GoalType.HABIT -> CustomOptionCategory.GOAL_UNIT_HABIT to habitUnitOptions
            GoalType.FITNESS -> CustomOptionCategory.GOAL_UNIT_FITNESS to fitnessUnitOptions
            else -> CustomOptionCategory.GOAL_UNIT_STUDY to studyUnitOptions
        }
        CustomOptionDialog(
            title = "Custom unit",
            label = "Unit name",
            existingNames = existing,
            onConfirm = { name, color ->
                onAddCustomOption(cat, name, color)
                unit = name
                showNewUnitDialogFor = null
            },
            onDismiss = { showNewUnitDialogFor = null },
        )
    }

    if (showCustomReminderDialog) {
        CustomGoalReminderDialog(
            initialTimeMinutes = reminderTimeMin,
            initialDaysMask = activeDaysMask,
            is24Hour = is24Hour,
            isNoUpcomingTrigger = { timeMin, daysMask ->
                SwayReminderMath.computeNextGoalTimeTriggerMillis(
                    timeMinutes = timeMin,
                    activeDaysMask = daysMask,
                    startDateMillis = startDateMillis,
                    endDateMillis = endDateMillis,
                ) == null
            },
            onConfirm = { timeMin, daysMask ->
                showCustomReminderDialog = false
                if (!reminderEnabled) {
                    onRequestNotificationPermission { granted ->
                        if (granted) {
                            reminderEnabled = true
                            reminderTimeMin = timeMin
                            activeDaysMask = daysMask
                            goalReminderHint = null
                        }
                    }
                } else {
                    reminderEnabled = true
                    reminderTimeMin = timeMin
                    activeDaysMask = daysMask
                    goalReminderHint = null
                }
            },
            onDismiss = { showCustomReminderDialog = false },
        )
    }

    pendingDeleteMilestoneIdx?.let { delIdx ->
        val milestone = milestones.getOrNull(delIdx)
        if (milestone != null) {
            SwayDeleteConfirmDialog(
                itemName = milestone.title,
                title = "Delete milestone?",
                onConfirm = {
                    milestones = milestones.filterIndexed { i, _ -> i != delIdx }
                    pendingDeleteMilestoneIdx = null
                },
                onDismiss = { pendingDeleteMilestoneIdx = null },
            )
        } else {
            pendingDeleteMilestoneIdx = null
        }
    }

    val titleRequester = remember { BringIntoViewRequester() }
    val descRequester = remember { BringIntoViewRequester() }
    val goalTypeRequester = remember { BringIntoViewRequester() }
    val activityRequester = remember { BringIntoViewRequester() }
    val unitRequester = remember { BringIntoViewRequester() }
    val daysRequester = remember { BringIntoViewRequester() }
    val iconRequester = remember { BringIntoViewRequester() }
    val descFocus = remember { FocusRequester() }
    val icons = listOf("school", "menu_book", "smartphone", "fitness", "flag")
    val dayChips = listOf(
        Calendar.SUNDAY to "S",
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
    )

    EditorChrome(
        title = if (isNew) "New Goal" else "Edit Goal",
        deleteItemName = initialGoal.title,
        canDelete = !isNew,
        isDirty = isDirty,
        saveEnabled = saveEnabled,
        isSaving = isSaving,
        contentPadding = contentPadding,
        imeVisible = imeVisible,
        onBack = onBack,
        onDelete = { onDelete(initialGoal) },
        onSave = {
            if (!isSaving && saveEnabled) {
                val firstMissingRequester = when {
                    goalTypeMissing -> goalTypeRequester
                    activityMissing -> activityRequester
                    unitMissing -> unitRequester
                    daysMissing -> daysRequester
                    iconMissing -> iconRequester
                    else -> null
                }
                if (firstMissingRequester != null) {
                    showRequiredErrors = true
                    scope.launch { firstMissingRequester.bringIntoView() }
                    onValidationError("Please choose all * fields.")
                    return@EditorChrome
                }
                if (!targetValid) {
                    onValidationError("Enter a target greater than 0.")
                    return@EditorChrome
                }
                if (goalReminderChangedInvalid) {
                    onValidationError("That reminder time has already passed for the selected days.")
                    return@EditorChrome
                }
                val chosenType = selectedGoalType ?: return@EditorChrome
                isSaving = true
                val finalTarget = if (chosenType == GoalType.HABIT && isYesNo) 1.0 else parsedTarget.coerceAtLeast(1.0)
                val updatedGoal = initialGoal.copy(
                    title = title.trim().take(80),
                    description = descValue.text.trim().take(GOAL_DESCRIPTION_MAX_LENGTH),
                    type = chosenType.key,
                    period = goalPeriod.key,
                    isYesNo = chosenType == GoalType.HABIT && isYesNo,
                    activityName = if (chosenType == GoalType.FITNESS) activityName.trim().take(24) else "",
                    unit = if (chosenType == GoalType.PROJECT) "milestones" else unit,
                    targetAmount = finalTarget,
                    targetCount = finalTarget.toInt().coerceAtLeast(1),
                    startDateMillis = startDateMillis,
                    endDateMillis = endDateMillis,
                    activeDaysMask = activeDaysMask,
                    isReminderEnabled = reminderEnabled,
                    reminderTimeMinutes = if (reminderEnabled) reminderTimeMin else null,
                    iconKey = iconKey,
                    colorKey = colorKey,
                )
                onSave(updatedGoal, if (chosenType == GoalType.PROJECT) milestones else null)
            }
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(80) },
            label = { Text("Goal title") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { descFocus.requestFocus() }),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus(titleRequester).testTag("goal_title_input"),
        )
        MultilineOutlinedField(
            value = descValue,
            onValueChange = { descValue = it },
            labelText = "Description (optional)",
            minLines = 2,
            maxLength = GOAL_DESCRIPTION_MAX_LENGTH,
            focusRequester = descFocus,
            bringIntoViewRequester = descRequester,
        )
        SelectChipRow(
            label = "Goal type",
            options = GoalType.entries.map { it.label },
            selected = selectedGoalType?.label.orEmpty(),
            onSelect = { lbl ->
                val chosen = GoalType.entries.first { it.label == lbl }
                goalTypeKey = chosen.key
                when (chosen) {
                    GoalType.HABIT -> if (habitUnitOptions.none { it.equals(unit, ignoreCase = true) }) unit = ""
                    GoalType.FITNESS -> if (fitnessUnitOptions.none { it.equals(unit, ignoreCase = true) }) unit = ""
                    GoalType.STUDY -> if (studyUnitOptions.none { it.equals(unit, ignoreCase = true) }) unit = ""
                    GoalType.PROJECT -> unit = "milestones"
                }
            },
            isRequired = true,
            isMissingError = showRequiredErrors && goalTypeMissing,
            bringIntoViewRequester = goalTypeRequester,
        )

        // Type-specific fields only (Units shown ONLY after a Goal type is chosen)
        when (selectedGoalType) {
            null -> Unit
            GoalType.HABIT -> {
                ToggleSettingRow("Simple yes/no habit", isYesNo) { isYesNo = it }
                if (!isYesNo) {
                    SelectChipRow(
                        label = "Unit",
                        options = habitUnitOptions,
                        selected = unit,
                        onSelect = { unit = it },
                        addChipLabel = "+ Custom",
                        onAddChipClick = { showNewUnitDialogFor = GoalType.HABIT },
                        isRequired = true,
                        isMissingError = showRequiredErrors && unitMissing,
                        bringIntoViewRequester = unitRequester,
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text(if (unit.isNotBlank()) "Target ($unit)" else "Target") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            GoalType.FITNESS -> {
                SelectChipRow(
                    label = "Activity",
                    options = activityNames,
                    selected = activityName,
                    onSelect = { activityName = it },
                    addChipLabel = "+ Custom",
                    onAddChipClick = { showNewActivityDialog = true },
                    isRequired = true,
                    isMissingError = showRequiredErrors && activityMissing,
                    bringIntoViewRequester = activityRequester,
                )
                SelectChipRow(
                    label = "Unit",
                    options = fitnessUnitOptions,
                    selected = unit,
                    onSelect = { unit = it },
                    addChipLabel = "+ Custom",
                    onAddChipClick = { showNewUnitDialogFor = GoalType.FITNESS },
                    isRequired = true,
                    isMissingError = showRequiredErrors && unitMissing,
                    bringIntoViewRequester = unitRequester,
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                    label = { Text(if (unit.isNotBlank()) "Target ($unit)" else "Target") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            GoalType.STUDY -> {
                SelectChipRow(
                    label = "Unit",
                    options = studyUnitOptions,
                    selected = unit,
                    onSelect = { unit = it },
                    addChipLabel = "+ Custom",
                    onAddChipClick = { showNewUnitDialogFor = GoalType.STUDY },
                    isRequired = true,
                    isMissingError = showRequiredErrors && unitMissing,
                    bringIntoViewRequester = unitRequester,
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                    label = { Text(if (unit.isNotBlank()) "Target ($unit)" else "Target") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            GoalType.PROJECT -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Milestones", style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMilestoneText,
                            onValueChange = { newMilestoneText = it.take(80) },
                            placeholder = { Text("Add a milestone…") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors(),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = newMilestoneText.trim().isNotEmpty(),
                            onClick = {
                                val cleaned = newMilestoneText.trim()
                                if (cleaned.isNotEmpty()) {
                                    milestones = milestones + GoalMilestoneEntity(
                                        goalId = initialGoal.id,
                                        title = cleaned,
                                        sortOrder = milestones.size,
                                    )
                                    newMilestoneText = ""
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add milestone", tint = colors.primary)
                        }
                    }
                    milestones.forEachIndexed { idx, m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceCard)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(m.title, style = SwayTextStyles.bodyMd, color = colors.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (idx > 0) {
                                IconButton(onClick = {
                                    val copy = milestones.toMutableList()
                                    val tmp = copy[idx - 1]; copy[idx - 1] = copy[idx]; copy[idx] = tmp
                                    milestones = copy
                                }) { Icon(Icons.Rounded.ArrowUpward, "Move up", tint = colors.onSurfaceMuted, modifier = Modifier.size(18.dp)) }
                            }
                            if (idx < milestones.lastIndex) {
                                IconButton(onClick = {
                                    val copy = milestones.toMutableList()
                                    val tmp = copy[idx + 1]; copy[idx + 1] = copy[idx]; copy[idx] = tmp
                                    milestones = copy
                                }) { Icon(Icons.Rounded.ArrowDownward, "Move down", tint = colors.onSurfaceMuted, modifier = Modifier.size(18.dp)) }
                            }
                            IconButton(onClick = { haptics.soft(); pendingDeleteMilestoneIdx = idx }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove", tint = colors.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        SelectChipRow(
            label = "Period",
            options = GoalPeriod.entries.map { it.label },
            selected = goalPeriod.label,
            onSelect = { lbl -> periodKey = GoalPeriod.entries.first { it.label == lbl }.key },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerFieldButton(
                label = "Start date",
                value = DateUtils.formatMediumDate(startDateMillis),
                icon = Icons.Rounded.CalendarToday,
                onClick = { datePickerMode = "start" },
                modifier = Modifier.weight(1f),
            )
            PickerFieldButton(
                label = "End date (optional)",
                value = endDateMillis?.let { DateUtils.formatMediumDate(it) } ?: "No end",
                icon = Icons.Rounded.CalendarToday,
                onClick = { datePickerMode = "end" },
                onClear = endDateMillis?.let { { endDateMillis = null } },
                modifier = Modifier.weight(1f),
            )
        }
        Column(
            modifier = Modifier.bringIntoViewRequester(daysRequester),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RequiredFieldLabel(
                label = "Active days",
                isRequired = true,
                isMissingError = showRequiredErrors && daysMissing,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                dayChips.forEach { (dow, letter) ->
                    val bit = 1 shl (dow - 1)
                    val active = (activeDaysMask and bit) != 0
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.primary else colors.surfaceCard)
                            .border(1.dp, if (active) colors.primary else colors.borderSubtle, CircleShape)
                            .clickable(role = Role.Checkbox) {
                                haptics.soft()
                                activeDaysMask = activeDaysMask xor bit
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(letter, style = SwayTextStyles.labelMd, color = if (active) colors.onPrimary else colors.onSurfaceMuted)
                    }
                }
            }
        }
        val presetGoalTimes = remember { listOf(8 * 60, 12 * 60, 18 * 60, 21 * 60) }
        val activeReminderLabel = remember(reminderEnabled, reminderTimeMin, is24Hour) {
            if (!reminderEnabled) "Off" else DateUtils.formatMinutesOfDay(is24Hour, reminderTimeMin)
        }
        val goalReminderOptions = remember(reminderEnabled, reminderTimeMin, is24Hour) {
            buildList {
                add("Off")
                if (reminderEnabled && reminderTimeMin !in presetGoalTimes) {
                    add(DateUtils.formatMinutesOfDay(is24Hour, reminderTimeMin))
                }
                presetGoalTimes.forEach { add(DateUtils.formatMinutesOfDay(is24Hour, it)) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectChipRow(
                label = "Goal Reminder",
                options = goalReminderOptions,
                selected = activeReminderLabel,
                addChipLabel = "+ Custom",
                onAddChipClick = {
                    goalReminderHint = null
                    showCustomReminderDialog = true
                },
                onSelect = { lbl ->
                    if (lbl == "Off") {
                        reminderEnabled = false
                        goalReminderHint = null
                    } else {
                        val chosenMin = presetGoalTimes.firstOrNull { DateUtils.formatMinutesOfDay(is24Hour, it) == lbl }
                            ?: reminderTimeMin
                        val nextTrigger = SwayReminderMath.computeNextGoalTimeTriggerMillis(
                            timeMinutes = chosenMin,
                            activeDaysMask = activeDaysMask,
                            startDateMillis = startDateMillis,
                            endDateMillis = endDateMillis,
                        )
                        if (nextTrigger == null) {
                            goalReminderHint = "That reminder time has already passed for the selected days."
                        } else if (!reminderEnabled) {
                            onRequestNotificationPermission { granted ->
                                if (granted) {
                                    reminderEnabled = true
                                    reminderTimeMin = chosenMin
                                    goalReminderHint = null
                                }
                            }
                        } else {
                            reminderEnabled = true
                            reminderTimeMin = chosenMin
                            goalReminderHint = null
                        }
                    }
                },
            )
            if (reminderEnabled) {
                Text(
                    text = "Repeats: ${SwayDefaults.formatDaysMask(activeDaysMask)} \u2022 ${DateUtils.formatMinutesOfDay(is24Hour, reminderTimeMin)}",
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted,
                )
            }
            val gHint = when {
                goalReminderHint != null -> goalReminderHint
                goalReminderNoUpcoming -> "That reminder time has already passed for the selected days."
                else -> null
            }
            if (gHint != null) {
                Text(
                    text = gHint,
                    style = SwayTextStyles.bodySm,
                    color = colors.danger,
                )
            }
        }
        Column(
            modifier = Modifier.bringIntoViewRequester(iconRequester),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RequiredFieldLabel(
                label = "Icon",
                isRequired = true,
                isMissingError = showRequiredErrors && iconMissing,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                icons.forEach { key ->
                    val active = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.primary else colors.surfaceCard)
                            .border(1.dp, if (active) colors.primary else colors.borderSubtle, CircleShape)
                            .clickable(role = Role.RadioButton) {
                                haptics.soft()
                                iconKey = key
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = goalIconForKey(key),
                            contentDescription = key,
                            tint = if (active) colors.onPrimary else colors.onSurfaceMuted,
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
    onClear: (() -> Unit)? = null,
) {
    val colors = SwayTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = SwayTextStyles.labelMd, color = colors.onSurfaceMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = 12.dp, end = if (onClear != null) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onClear != null) {
                IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear $label",
                        tint = colors.onSurfaceMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
