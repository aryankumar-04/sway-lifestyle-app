package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalDisabledAlpha
import com.example.ui.theme.DangerRedBase
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTheme

val SwayFieldErrorRed = DangerRedBase

/**
 * Shared animated outlined text-field colors:
 * - Focused: accent border & label color
 * - Unfocused: subtle border
 * - Error: red
 */
@Composable
fun swayAnimatedFieldColors(
    isFocused: Boolean,
    isError: Boolean = false,
): TextFieldColors {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val accentColor = colors.primary
    val errorColor = colors.danger
    val targetBorder by animateColorAsState(
        targetValue = when {
            isError -> errorColor
            isFocused -> accentColor
            else -> colors.borderSubtle
        },
        animationSpec = SwayMotion.stateSpec(reduceMotion),
        label = "field_border_color",
    )
    val targetLabel by animateColorAsState(
        targetValue = when {
            isError -> errorColor
            isFocused -> accentColor
            else -> colors.onSurfaceMuted
        },
        animationSpec = SwayMotion.stateSpec(reduceMotion),
        label = "field_label_color",
    )
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        errorTextColor = colors.onSurface,
        disabledTextColor = colors.onSurface.copy(alpha = CharcoalDisabledAlpha),
        focusedBorderColor = targetBorder,
        unfocusedBorderColor = targetBorder,
        errorBorderColor = errorColor,
        disabledBorderColor = colors.borderSubtle.copy(alpha = CharcoalDisabledAlpha),
        focusedLabelColor = targetLabel,
        unfocusedLabelColor = targetLabel,
        errorLabelColor = errorColor,
        disabledLabelColor = colors.onSurfaceMuted.copy(alpha = CharcoalDisabledAlpha),
        focusedPlaceholderColor = colors.onSurfaceMuted,
        unfocusedPlaceholderColor = colors.onSurfaceMuted,
        errorPlaceholderColor = colors.onSurfaceMuted,
        focusedLeadingIconColor = colors.onSurfaceMuted,
        unfocusedLeadingIconColor = colors.onSurfaceMuted,
        focusedTrailingIconColor = colors.onSurfaceMuted,
        unfocusedTrailingIconColor = colors.onSurfaceMuted,
        focusedContainerColor = colors.surfaceCard,
        unfocusedContainerColor = colors.surfaceCard,
        errorContainerColor = colors.surfaceCard,
        disabledContainerColor = colors.surfaceCard,
        cursorColor = accentColor,
        errorCursorColor = errorColor,
        selectionColors = TextSelectionColors(
            handleColor = accentColor,
            backgroundColor = accentColor.copy(alpha = 0.35f),
        ),
    )
}

/**
 * Draws a crisp animated 1.5dp accent border when focused, 1dp subtle border unfocused,
 * and red when [isError] is true — purely inside the draw phase.
 */
fun Modifier.swayAnimatedBorder(
    interactionSource: MutableInteractionSource,
    cornerRadius: Dp = 16.dp,
    isError: Boolean = false,
): Modifier = composed {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val focused by interactionSource.collectIsFocusedAsState()
    val accent = if (colors.isDark) colors.brandPurple else colors.primary

    val strokeColor by animateColorAsState(
        targetValue = when {
            isError -> SwayFieldErrorRed
            focused -> accent
            else -> colors.borderSubtle
        },
        animationSpec = SwayMotion.stateSpec(reduceMotion),
        label = "anim_border_col",
    )
    val strokeWidth by animateDpAsState(
        targetValue = if (focused || isError) 1.5.dp else 1.dp,
        animationSpec = SwayMotion.stateSpec(reduceMotion),
        label = "anim_border_width",
    )

    drawWithCache {
        val r = cornerRadius.toPx()
        onDrawWithContent {
            drawContent()
            val w = strokeWidth.toPx()
            val half = w / 2f
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(half, half),
                size = Size(size.width - w, size.height - w),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = w),
            )
        }
    }
}

val SwayFieldShape = RoundedCornerShape(16.dp)
