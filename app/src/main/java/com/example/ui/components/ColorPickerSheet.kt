package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PRESET_TINT_KEYS
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import com.example.ui.theme.SwayTint
import com.example.ui.theme.argbToHsv
import com.example.ui.theme.contrastInkFor
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.hsvToArgb
import com.example.ui.theme.isCustomColorKey
import com.example.ui.theme.parseCustomColorArgb
import com.example.ui.theme.softCardBackground

private val RainbowSweepColors = listOf(
    Color(0xFFFF4D6D),
    Color(0xFFFFB703),
    Color(0xFF4ADE80),
    Color(0xFF38BDF8),
    Color(0xFF818CF8),
    Color(0xFFF472B6),
    Color(0xFFFF4D6D),
)

private val HueTrackColors = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000),
)

/**
 * Shared Card Color picker used across notes, tasks, events, and goals editors.
 * Displays 4 preset tint circles plus a 5th rainbow-ring "+" circle for picking any custom color.
 */
@Composable
fun ColorTintPicker(
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    var showCustomSheet by rememberSaveable { mutableStateOf(false) }
    val customActive = isCustomColorKey(selectedKey)
    val customArgb = remember(selectedKey) { parseCustomColorArgb(selectedKey) }
    val rainbowBrush = remember { Brush.sweepGradient(RainbowSweepColors) }

    if (showCustomSheet) {
        val seedArgb = customArgb ?: 0xFF6B4EFF.toInt()
        CustomColorPickerSheet(
            initialArgb = seedArgb,
            onDismiss = { showCustomSheet = false },
            onApply = { pickedArgb ->
                onSelect(formatColorHex(pickedArgb))
                showCustomSheet = false
            },
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.card_color_label),
            style = SwayTextStyles.labelMd,
            color = colors.onSurfaceMuted,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PRESET_TINT_KEYS.forEach { key ->
                val accent = colors.accentForTint(SwayTint.fromKey(key))
                val active = !customActive && selectedKey == key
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
                        .clickable(role = Role.RadioButton) { onSelect(key) }
                        .testTag("color_preset_$key"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected $key",
                            tint = if (colors.isDark) contrastInkFor(accent) else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // 5th circle: rainbow ring with "+" when unset, or filled custom color with check when active
            val customColor = customArgb?.let { Color(it) }
            val customCd = if (customActive) {
                stringResource(R.string.cd_custom_color_selected)
            } else {
                stringResource(R.string.cd_custom_color_add)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (customActive) 2.dp else 2.5.dp,
                        brush = if (customActive) Brush.linearGradient(listOf(colors.onSurface, colors.onSurface)) else rainbowBrush,
                        shape = CircleShape,
                    )
                    .padding(if (customActive) 4.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (customActive && customColor != null) customColor else colors.surfaceCard)
                    .clickable(role = Role.Button) { showCustomSheet = true }
                    .semantics { contentDescription = customCd }
                    .testTag("color_custom_button"),
                contentAlignment = Alignment.Center,
            ) {
                if (customActive && customColor != null) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = contrastInkFor(customColor),
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomColorPickerSheet(
    initialArgb: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit,
) {
    val colors = SwayTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialHsv = remember(initialArgb) { argbToHsv(initialArgb) }

    var hue by rememberSaveable(initialArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by rememberSaveable(initialArgb) { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.35f)) }
    var value by rememberSaveable(initialArgb) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.45f)) }

    val pickedArgb = hsvToArgb(hue, saturation, value)
    val pickedColor = Color(pickedArgb)
    val previewCardBg = softCardBackground(pickedColor, colors.isDark)
    val badgeInk = contrastInkFor(pickedColor)
    val hexLabel = formatColorHex(pickedArgb)
    val initialHex = remember(initialArgb) { formatColorHex(initialArgb) }
    var isSaving by remember { mutableStateOf(false) }
    val canApply = !hexLabel.equals(initialHex, ignoreCase = true) && !isSaving

    val pureHueColor = Color(hsvToArgb(hue, 1f, 1f))
    val satBaseColor = Color(hsvToArgb(hue, 0f, value))
    val satFullColor = Color(hsvToArgb(hue, 1f, value))
    val valFullColor = Color(hsvToArgb(hue, saturation, 1f))

    val hueTrackBrush = remember { Brush.horizontalGradient(HueTrackColors) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceRaised,
        scrimColor = colors.dialogScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.custom_color_title),
                    style = SwayTextStyles.titleLg,
                    color = colors.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(pickedColor)
                            .border(1.dp, colors.borderSubtle, CircleShape),
                    )
                    Text(
                        text = hexLabel,
                        style = SwayTextStyles.labelMd.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            // Live card preview showing how the saved card renders in the current theme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(previewCardBg)
                    .border(
                        width = if (colors.isDark) 1.dp else 0.dp,
                        color = if (colors.isDark) pickedColor.copy(alpha = 0.35f) else Color.Transparent,
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.custom_color_preview_title),
                        style = SwayTextStyles.titleMd,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.custom_color_preview_subtitle),
                        style = SwayTextStyles.bodySm,
                        color = colors.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SwayBadge(
                            text = stringResource(R.string.custom_color_preview_badge),
                            backgroundColor = pickedColor,
                            contentColor = badgeInk,
                            leadingIcon = Icons.Rounded.CalendarToday,
                        )
                    }
                }
            }

            ColorSliderRow(
                label = stringResource(R.string.custom_color_hue),
                valueLabel = "${hue.toInt()}°",
                value = hue,
                valueRange = 0f..360f,
                trackBrush = hueTrackBrush,
                thumbColor = pureHueColor,
                onValueChange = { hue = it },
                testTag = "custom_color_hue_slider",
            )

            ColorSliderRow(
                label = stringResource(R.string.custom_color_saturation),
                valueLabel = "${(saturation * 100f).toInt()}%",
                value = saturation,
                valueRange = 0f..1f,
                trackBrush = Brush.horizontalGradient(listOf(satBaseColor, satFullColor)),
                thumbColor = pickedColor,
                onValueChange = { saturation = it },
                testTag = "custom_color_saturation_slider",
            )

            ColorSliderRow(
                label = stringResource(R.string.custom_color_brightness),
                valueLabel = "${(value * 100f).toInt()}%",
                value = value,
                valueRange = 0f..1f,
                trackBrush = Brush.horizontalGradient(listOf(Color.Black, valFullColor)),
                thumbColor = pickedColor,
                onValueChange = { value = it },
                testTag = "custom_color_brightness_slider",
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .testTag("custom_color_cancel"),
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                    )
                }
                SwayPrimaryButton(
                    text = stringResource(R.string.apply),
                    enabled = canApply,
                    isSaving = isSaving,
                    onClick = {
                        if (canApply) {
                            isSaving = true
                            onApply(pickedArgb)
                        }
                    },
                    testTag = "custom_color_apply",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ColorSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    trackBrush: Brush,
    thumbColor: Color,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    val colors = SwayTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = SwayTextStyles.labelMd,
                color = colors.onSurface,
            )
            Text(
                text = valueLabel,
                style = SwayTextStyles.labelSm.copy(fontFeatureSettings = "tnum"),
                color = colors.onSurfaceMuted,
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(trackBrush)
                    .border(1.dp, colors.borderSubtle.copy(alpha = 0.7f), CircleShape),
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = thumbColor,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }
    }
}
