package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.PROFILE_DESC_MAX_LENGTH
import com.example.data.PROFILE_NAME_MAX_LENGTH
import com.example.data.StartScreen
import com.example.data.SwayBackupPayload
import com.example.data.ThemeMode
import com.example.data.TimeFormatMode
import com.example.data.UserSettings
import com.example.data.WeekStartDay
import com.example.data.PendingAvatarMode
import com.example.data.SwayProfileDraft
import com.example.ui.components.SwayUserAvatar
import com.example.ui.components.swayAnimatedBorder
import com.example.ui.components.swayPressScale
import com.example.ui.components.swayTapBubble
import com.example.ui.theme.CharcoalDisabledAlpha
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private enum class SettingsSheet {
    PHOTO, WEEK_START, TIME_FORMAT, START_SCREEN,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    effectiveIs24Hour: Boolean,
    isBusy: Boolean,
    pendingBackup: SwayBackupPayload?,
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    pendingAvatarMode: PendingAvatarMode,
    pendingAvatarTempPath: String?,
    onSaveProfile: (name: String, description: String, pendingTempPath: String?, removeAvatar: Boolean, onSuccess: () -> Unit) -> Unit,
    onStagePhotoUri: (Uri) -> Unit,
    onStageRemovePhoto: () -> Unit,
    onClearPendingPhoto: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onWeekStartChange: (WeekStartDay) -> Unit,
    onTimeFormatChange: (TimeFormatMode) -> Unit,
    onStartScreenChange: (StartScreen) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackupFile: (Uri) -> Unit,
    onConfirmImportBackup: () -> Unit,
    onDismissPendingBackup: () -> Unit,
    onDeleteAllData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val dismissOnScroll = rememberDismissKeyboardOnLargeScroll(imeVisible = imeVisible)

    val dangerColor = colors.danger
    val dangerBg = colors.dangerContainer

    var draftName by rememberSaveable { mutableStateOf(settings.userName) }
    var draftDesc by rememberSaveable { mutableStateOf(settings.userDescription) }
    var lastSyncedName by rememberSaveable { mutableStateOf(settings.userName) }
    var lastSyncedDesc by rememberSaveable { mutableStateOf(settings.userDescription) }

    LaunchedEffect(settings.userName, settings.userDescription) {
        if (settings.userName != lastSyncedName) {
            draftName = settings.userName
            lastSyncedName = settings.userName
        }
        if (settings.userDescription != lastSyncedDesc) {
            draftDesc = settings.userDescription
            lastSyncedDesc = settings.userDescription
        }
    }

    val previewAvatarPath = when (pendingAvatarMode) {
        PendingAvatarMode.KEEP -> settings.avatarPath
        PendingAvatarMode.SET_TEMP -> pendingAvatarTempPath
        PendingAvatarMode.REMOVE -> null
    }

    val hasUnsavedChanges = SwayProfileDraft.hasUnsavedChanges(
        draftName = draftName,
        draftDescription = draftDesc,
        pendingAvatarMode = pendingAvatarMode,
        pendingTempPath = pendingAvatarTempPath,
        savedName = settings.userName,
        savedDescription = settings.userDescription,
        savedAvatarPath = settings.avatarPath,
    )

    val canSave = SwayProfileDraft.isSaveEnabled(
        draftName = draftName,
        draftDescription = draftDesc,
        pendingAvatarMode = pendingAvatarMode,
        pendingTempPath = pendingAvatarTempPath,
        savedName = settings.userName,
        savedDescription = settings.userDescription,
        savedAvatarPath = settings.avatarPath,
        isBusy = isBusy,
    )

    var activeSheetName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeSheet = activeSheetName?.let { name -> SettingsSheet.entries.firstOrNull { it.name == name } }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }

    val nameRequester = remember { BringIntoViewRequester() }
    val descRequester = remember { BringIntoViewRequester() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onStagePhotoUri(uri)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportBackupFile(uri)
        }
    }

    // Back priority: keyboard -> modal sheet/dialog -> discard prompt -> return to previous tab
    BackHandler {
        when {
            imeVisible -> {
                focusManager.clearFocus()
                keyboard?.hide()
            }
            pendingBackup != null -> onDismissPendingBackup()
            showDeleteConfirm -> showDeleteConfirm = false
            showDiscardConfirm -> showDiscardConfirm = false
            activeSheet != null -> activeSheetName = null
            hasUnsavedChanges -> showDiscardConfirm = true
            else -> onBack()
        }
    }

    Box(
        modifier = modifier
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
                )
                .nestedScroll(dismissOnScroll)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = if (imeVisible) 28.dp else 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Header (no back button per spec)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = SwayTextStyles.headlineLg,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted,
                )
            }

            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    color = colors.primary,
                    trackColor = colors.cardLavender,
                )
            }

            // PROFILE SECTION
            SettingsSection(title = stringResource(R.string.settings_section_profile)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Centered avatar + gradient edit badge
                    val editPhotoCd = stringResource(R.string.cd_edit_photo)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .testTag("settings_avatar_picker"),
                            contentAlignment = Alignment.Center,
                        ) {
                            SwayUserAvatar(
                                size = 96.dp,
                                photoPath = previewAvatarPath,
                                initials = if (settings.userName.isBlank()) "" else settings.initials,
                                borderWidth = 1.dp,
                                borderColor = colors.borderSubtle,
                                modifier = Modifier.clickable(
                                    role = Role.Button,
                                    enabled = !isBusy,
                                    onClickLabel = editPhotoCd,
                                ) {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                    activeSheetName = SettingsSheet.PHOTO.name
                                },
                            )

                            // 48dp accessible touch target enclosing the 32dp gradient badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .testTag("settings_avatar_edit_button")
                                    .clickable(
                                        role = Role.Button,
                                        enabled = !isBusy,
                                    ) {
                                        focusManager.clearFocus()
                                        keyboard?.hide()
                                        activeSheetName = SettingsSheet.PHOTO.name
                                    }
                                    .semantics { contentDescription = editPhotoCd },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.brandGradient)
                                        .border(2.dp, colors.surfaceCard, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Name field
                    val nameInteraction = remember { MutableInteractionSource() }
                    var nameFocused by remember { mutableStateOf(false) }
                    val nameLabelColor by animateColorAsState(
                        targetValue = if (nameFocused) (if (colors.isDark) colors.brandPurple else colors.primary) else colors.onSurfaceMuted,
                        animationSpec = SwayMotion.stateSpec(SwayTheme.reduceMotion),
                        label = "settings_name_label_col",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(nameRequester)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .swayAnimatedBorder(interactionSource = nameInteraction, cornerRadius = 16.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_name_label),
                            style = SwayTextStyles.labelSm,
                            color = nameLabelColor,
                        )
                        BasicTextField(
                            value = draftName,
                            onValueChange = { draftName = it.take(PROFILE_NAME_MAX_LENGTH) },
                            singleLine = true,
                            interactionSource = nameInteraction,
                            textStyle = SwayTextStyles.bodyLg.copy(
                                color = colors.onSurface,
                                fontWeight = FontWeight.Medium,
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_name_input")
                                .onFocusChanged { state ->
                                    nameFocused = state.isFocused
                                    if (state.isFocused) {
                                        scope.launch { nameRequester.bringIntoView() }
                                    }
                                },
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (draftName.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.settings_name_placeholder),
                                            style = SwayTextStyles.bodyLg,
                                            color = colors.onSurfaceMuted.copy(alpha = 0.6f),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }

                    // Description field with live X/100 counter
                    val descInteraction = remember { MutableInteractionSource() }
                    var descFocused by remember { mutableStateOf(false) }
                    val descLabelColor by animateColorAsState(
                        targetValue = if (descFocused) (if (colors.isDark) colors.brandPurple else colors.primary) else colors.onSurfaceMuted,
                        animationSpec = SwayMotion.stateSpec(SwayTheme.reduceMotion),
                        label = "settings_desc_label_col",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(descRequester)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .swayAnimatedBorder(interactionSource = descInteraction, cornerRadius = 16.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_description_label),
                            style = SwayTextStyles.labelSm,
                            color = descLabelColor,
                        )
                        BasicTextField(
                            value = draftDesc,
                            onValueChange = { draftDesc = it.take(PROFILE_DESC_MAX_LENGTH) },
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                            interactionSource = descInteraction,
                            textStyle = SwayTextStyles.bodyMd.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(colors.primary),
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_description_input")
                                .onFocusChanged { state ->
                                    descFocused = state.isFocused
                                    if (state.isFocused) {
                                        scope.launch { descRequester.bringIntoView() }
                                    }
                                },
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (draftDesc.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.settings_description_placeholder),
                                            style = SwayTextStyles.bodyMd,
                                            color = colors.onSurfaceMuted.copy(alpha = 0.6f),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        Text(
                            text = "${draftDesc.length}/$PROFILE_DESC_MAX_LENGTH",
                            style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.align(Alignment.End),
                        )
                    }

                    // Inline Save Profile button using the shared disabled/saving rule with smooth fade + tap bubble
                    val saveInteraction = remember { MutableInteractionSource() }
                    val savePressed by saveInteraction.collectIsPressedAsState()
                    val animatedSaveAlpha by animateFloatAsState(
                        targetValue = if (canSave || isBusy) 1f else CharcoalDisabledAlpha,
                        animationSpec = SwayMotion.stateSpec(SwayTheme.reduceMotion),
                        label = "save_profile_alpha",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_save_profile_button")
                            .swayPressScale(savePressed && canSave)
                            .graphicsLayer { alpha = animatedSaveAlpha }
                            .clip(CircleShape)
                            .background(colors.primary)
                            .swayTapBubble(enabled = canSave)
                            .clickable(
                                enabled = canSave,
                                interactionSource = saveInteraction,
                                indication = androidx.compose.material3.ripple(bounded = true),
                                role = Role.Button,
                            ) {
                                haptics.soft()
                                focusManager.clearFocus()
                                keyboard?.hide()
                                val trimmedName = draftName.trim().take(PROFILE_NAME_MAX_LENGTH)
                                val trimmedDesc = draftDesc.trim().take(PROFILE_DESC_MAX_LENGTH)
                                onSaveProfile(
                                    trimmedName,
                                    trimmedDesc,
                                    if (pendingAvatarMode == PendingAvatarMode.SET_TEMP) pendingAvatarTempPath else null,
                                    pendingAvatarMode == PendingAvatarMode.REMOVE,
                                ) {
                                    draftName = trimmedName
                                    draftDesc = trimmedDesc
                                    lastSyncedName = trimmedName
                                    lastSyncedDesc = trimmedDesc
                                    onClearPendingPhoto()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isBusy) "Saving…" else stringResource(R.string.settings_save_profile),
                            style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // APPEARANCE SECTION
            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        ThemeSegmentedControl(
                            selected = settings.themeMode,
                            onSelect = onThemeChange,
                            modifier = Modifier
                                .widthIn(max = 264.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
            }

            // PREFERENCES SECTION
            SettingsSection(title = stringResource(R.string.settings_section_preferences)) {
                SettingsGroupedCard {
                    SettingsRowItem(
                        icon = Icons.Rounded.CalendarToday,
                        iconTint = colors.accentBlue,
                        iconBg = colors.cardBlue,
                        title = stringResource(R.string.settings_week_starts_on),
                        trailingValue = settings.weekStartDay.label,
                        onClick = { activeSheetName = SettingsSheet.WEEK_START.name },
                        testTag = "settings_row_week_start",
                    )
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    SettingsRowItem(
                        icon = Icons.Rounded.Schedule,
                        iconTint = colors.accentYellow,
                        iconBg = colors.cardYellow,
                        title = stringResource(R.string.settings_time_format),
                        trailingValue = when (settings.timeFormatMode) {
                            TimeFormatMode.SYSTEM -> "System"
                            TimeFormatMode.H12 -> "12-hour"
                            TimeFormatMode.H24 -> "24-hour"
                        },
                        onClick = { activeSheetName = SettingsSheet.TIME_FORMAT.name },
                        testTag = "settings_row_time_format",
                    )
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    SettingsRowItem(
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = if (colors.isDark) colors.brandPurple else colors.primary,
                        iconBg = colors.cardLavender,
                        title = stringResource(R.string.settings_start_screen),
                        trailingValue = settings.startScreen.label,
                        onClick = { activeSheetName = SettingsSheet.START_SCREEN.name },
                        testTag = "settings_row_start_screen",
                    )
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("settings_row_haptics")
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Vibration,
                            tint = colors.accentPink,
                            background = colors.cardPink,
                        )
                        Text(
                            text = "Haptics",
                            style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onHapticsChange(enabled)
                                if (enabled) haptics.soft()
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
            }

            // DATA SECTION
            SettingsSection(title = stringResource(R.string.settings_section_data)) {
                SettingsGroupedCard {
                    SettingsRowItem(
                        icon = Icons.Rounded.Download,
                        iconTint = colors.accentBlue,
                        iconBg = colors.cardBlue,
                        title = stringResource(R.string.settings_export_backup),
                        subtitle = stringResource(R.string.settings_export_backup_sub),
                        enabled = !isBusy,
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            exportBackupLauncher.launch("sway-backup-$stamp.json")
                        },
                        testTag = "settings_row_export_backup",
                    )
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    SettingsRowItem(
                        icon = Icons.Rounded.Upload,
                        iconTint = if (colors.isDark) colors.brandPurple else colors.primary,
                        iconBg = colors.cardLavender,
                        title = stringResource(R.string.settings_import_backup),
                        subtitle = stringResource(R.string.settings_import_backup_sub),
                        enabled = !isBusy,
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        testTag = "settings_row_import_backup",
                    )
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    SettingsRowItem(
                        icon = Icons.Rounded.DeleteOutline,
                        iconTint = dangerColor,
                        iconBg = dangerBg,
                        title = stringResource(R.string.settings_delete_all_data),
                        subtitle = stringResource(R.string.settings_delete_all_data_sub),
                        titleColor = dangerColor,
                        subtitleColor = dangerColor.copy(alpha = 0.85f),
                        enabled = !isBusy,
                        onClick = {
                            haptics.soft()
                            showDeleteConfirm = true
                        },
                        testTag = "settings_row_delete_all",
                    )
                }
            }

            // ABOUT SECTION
            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                SettingsGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Info,
                            tint = colors.accentPink,
                            background = colors.cardPink,
                        )
                        Text(
                            text = stringResource(R.string.settings_app_version),
                            style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = SwayTextStyles.bodyMd.copy(fontFeatureSettings = "tnum"),
                            color = colors.onSurfaceMuted,
                        )
                    }
                }
            }
        }
    }

    // Photo action sheet
    if (activeSheet == SettingsSheet.PHOTO) {
        PhotoOptionsSheet(
            hasPhoto = !previewAvatarPath.isNullOrBlank(),
            onChoosePhoto = {
                activeSheetName = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRemovePhoto = {
                activeSheetName = null
                onStageRemovePhoto()
            },
            onDismiss = { activeSheetName = null },
        )
    }

    // Week start picker sheet
    if (activeSheet == SettingsSheet.WEEK_START) {
        SettingsChoiceSheet(
            title = stringResource(R.string.settings_week_starts_on),
            options = WeekStartDay.entries.map { it to it.label },
            selected = settings.weekStartDay,
            onSelect = {
                onWeekStartChange(it)
                activeSheetName = null
            },
            onDismiss = { activeSheetName = null },
        )
    }

    // Time format picker sheet
    if (activeSheet == SettingsSheet.TIME_FORMAT) {
        SettingsChoiceSheet(
            title = stringResource(R.string.settings_time_format),
            options = listOf(
                TimeFormatMode.SYSTEM to "System",
                TimeFormatMode.H12 to "12-hour",
                TimeFormatMode.H24 to "24-hour",
            ),
            selected = settings.timeFormatMode,
            onSelect = {
                onTimeFormatChange(it)
                activeSheetName = null
            },
            onDismiss = { activeSheetName = null },
        )
    }

    // Start screen picker sheet
    if (activeSheet == SettingsSheet.START_SCREEN) {
        SettingsChoiceSheet(
            title = stringResource(R.string.settings_start_screen),
            options = StartScreen.entries.map { it to it.label },
            selected = settings.startScreen,
            onSelect = {
                onStartScreenChange(it)
                activeSheetName = null
            },
            onDismiss = { activeSheetName = null },
        )
    }

    // Import backup confirmation dialog
    if (pendingBackup != null) {
        val s = pendingBackup.summary
        val photoLabel = if (s.hasPhoto) "Yes" else "No"
        AlertDialog(
            onDismissRequest = onDismissPendingBackup,
            containerColor = colors.surfaceRaised,
            title = {
                Text(
                    text = stringResource(R.string.settings_import_confirm_title),
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = "Importing this backup will replace all current data in Sway.\n\n" +
                        "Notes: ${s.noteCount}  •  Tasks: ${s.taskCount}\n" +
                        "Events: ${s.eventCount}  •  Goals: ${s.goalCount}\n" +
                        "Goal logs: ${s.goalLogCount}  •  Milestones: ${s.milestoneCount}\n" +
                        "Focus logs: ${s.focusCount}  •  Custom items: ${s.customOptionCount}\n" +
                        "Photo: $photoLabel",
                    style = SwayTextStyles.bodyMd,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = onConfirmImportBackup,
                    modifier = Modifier.testTag("settings_confirm_import_button"),
                ) {
                    Text(
                        text = stringResource(R.string.settings_import_confirm_cta),
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPendingBackup) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.onSurfaceMuted,
                    )
                }
            },
        )
    }

    // Delete all data confirmation dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surfaceRaised,
            title = {
                Text(
                    text = stringResource(R.string.settings_delete_confirm_title),
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_delete_confirm_body),
                    style = SwayTextStyles.bodyMd,
                    color = colors.onSurfaceMuted,
                )
            },
                    confirmButton = {
                        TextButton(
                            enabled = !isBusy,
                            onClick = {
                                showDeleteConfirm = false
                                onDeleteAllData()
                            },
                            modifier = Modifier.testTag("settings_confirm_delete_all_button"),
                        ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = dangerColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.onSurfaceMuted,
                    )
                }
            },
        )
    }

    // Discard unsaved profile changes confirmation dialog
    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = colors.surfaceRaised,
            title = {
                Text(
                    text = stringResource(R.string.settings_discard_title),
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_discard_body),
                    style = SwayTextStyles.bodyMd,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onClearPendingPhoto()
                        draftName = settings.userName
                        draftDesc = settings.userDescription
                        lastSyncedName = settings.userName
                        lastSyncedDesc = settings.userDescription
                        onBack()
                    },
                    modifier = Modifier.testTag("settings_confirm_discard_button"),
                ) {
                    Text(
                        text = stringResource(R.string.settings_discard_cta),
                        color = dangerColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(
                        text = stringResource(R.string.settings_keep_editing),
                        color = colors.onSurfaceMuted,
                    )
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = SwayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = SwayTextStyles.titleMd,
            color = colors.onSurface,
        )
        content()
    }
}

@Composable
private fun SettingsGroupedCard(content: @Composable () -> Unit) {
    val colors = SwayTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp)),
    ) {
        content()
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color,
    background: Color,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingValue: String? = null,
    titleColor: Color = SwayTheme.colors.onSurface,
    subtitleColor: Color = SwayTheme.colors.onSurfaceMuted,
    enabled: Boolean = true,
) {
    val colors = SwayTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (subtitle != null) 68.dp else 60.dp)
            .testTag(testTag)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingsIconBadge(icon = icon, tint = iconTint, background = iconBg)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = SwayTextStyles.bodySm,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingValue != null) {
            Text(
                text = trailingValue,
                style = SwayTextStyles.bodyMd,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ThemeSegmentedControl(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val reduceMotion = SwayTheme.reduceMotion
    val density = LocalDensity.current
    val options = remember {
        listOf(
            ThemeMode.SYSTEM to R.string.theme_system,
            ThemeMode.LIGHT to R.string.theme_light,
            ThemeMode.DARK to R.string.theme_dark,
        )
    }
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = SwayMotion.pillSpring(reduceMotion),
        label = "settings_theme_pill",
    )
    val trackBg = if (colors.isDark) colors.surfaceRaised else colors.borderSubtle.copy(alpha = 0.7f)
    val pillBg = if (colors.isDark) colors.surfacePressed else colors.surface

    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackBg)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / options.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }

        // Sliding gradient-outlined pill driven purely via graphicsLayer translation
        Box(
            modifier = Modifier
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer { translationX = animatedIndex * segmentWidthPx }
                .clip(RoundedCornerShape(11.dp))
                .background(pillBg)
                .drawWithCache {
                    val strokePx = 1.5.dp.toPx()
                    val half = strokePx / 2f
                    val radius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                    val stroke = Stroke(width = strokePx)
                    onDrawBehind {
                        drawRoundRect(
                            brush = colors.brandGradient,
                            topLeft = Offset(half, half),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = radius,
                            style = stroke,
                        )
                    }
                },
        )

        Row(modifier = Modifier.fillMaxSize().selectableGroup()) {
            options.forEach { (mode, labelRes) ->
                val active = mode == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("settings_theme_${mode.key}")
                        .semantics { this.selected = active }
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(role = Role.RadioButton) {
                            haptics.soft()
                            onSelect(mode)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = SwayTextStyles.labelMd.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (active) colors.onSurface else colors.onSurfaceMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoOptionsSheet(
    hasPhoto: Boolean,
    onChoosePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    val dangerColor = colors.danger

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = colors.dialogScrim,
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
            Text(
                text = stringResource(R.string.settings_profile_photo_sheet_title),
                style = SwayTextStyles.titleLg,
                color = colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("settings_choose_photo_button")
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.cardLavender)
                    .clickable(role = Role.Button, onClick = onChoosePhoto)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = if (colors.isDark) colors.brandPurple else colors.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.settings_choose_photo),
                    style = SwayTextStyles.labelLg,
                    color = colors.onSurface,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("settings_remove_photo_button")
                    .alpha(if (hasPhoto) 1f else 0.45f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceCard)
                    .clickable(enabled = hasPhoto, role = Role.Button, onClick = onRemovePhoto)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = dangerColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.settings_remove_photo),
                    style = SwayTextStyles.labelLg,
                    color = dangerColor,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingsChoiceSheet(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwayTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceRaised,
        scrimColor = colors.dialogScrim,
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
            Text(text = title, style = SwayTextStyles.titleLg, color = colors.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            options.forEach { (value, label) ->
                val active = value == selected
                val activeBg = colors.surfacePressed
                val activeBorder = colors.primary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) activeBg else colors.surfaceCard)
                        .border(
                            width = if (active) 1.5.dp else 0.dp,
                            color = if (active) activeBorder else Color.Transparent,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .semantics { this.selected = active }
                        .clickable(role = Role.RadioButton) { onSelect(value) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        style = SwayTextStyles.labelLg.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (active) colors.onSurface else colors.onSurface,
                    )
                    if (active) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(activeBorder),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, colors.onSurfaceMuted.copy(alpha = 0.5f), CircleShape),
                        )
                    }
                }
            }
        }
    }
}
