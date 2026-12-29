package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import kotlin.math.abs
import kotlinx.coroutines.delay

enum class SwayToastKind {
    INFO,
    ERROR,
    UNDO,
}

data class SwayToastPayload(
    val id: Long = System.nanoTime(),
    val kind: SwayToastKind,
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/**
 * Glass-style top-right toast for "Coming soon" and error messages (~2s, slide in from right, swipe to dismiss).
 */
@Composable
fun SwayTopToastHost(
    toast: SwayToastPayload?,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = SwayTheme.reduceMotion
    val density = LocalDensity.current
    var dragOffsetX by remember(toast?.id) { mutableFloatStateOf(0f) }
    val dismissThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }

    LaunchedEffect(toast?.id) {
        val active = toast ?: return@LaunchedEffect
        delay(2100L)
        onDismiss(active.id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 20.dp, start = 20.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = if (reduceMotion) {
                fadeIn(tween(0))
            } else {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth + 48 },
                    animationSpec = tween(240),
                ) + fadeIn(tween(180))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(0))
            } else {
                fadeOut(tween(240)) + slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth / 2 },
                    animationSpec = tween(240),
                )
            },
        ) {
            if (toast != null) {
                SwayGlassToastCard(
                    toast = toast,
                    modifier = Modifier
                        .graphicsLayer { translationX = dragOffsetX }
                        .pointerInput(toast.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (abs(dragOffsetX) >= dismissThresholdPx) {
                                        onDismiss(toast.id)
                                    } else {
                                        dragOffsetX = 0f
                                    }
                                },
                                onDragCancel = { dragOffsetX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragOffsetX = (dragOffsetX + dragAmount).coerceAtLeast(-dismissThresholdPx * 1.4f)
                                },
                            )
                        }
                        .testTag("sway_top_toast"),
                )
            }
        }
    }
}

/**
 * Glass-style bottom Undo toast (~5s) positioned above the bottom navigation bar.
 */
@Composable
fun SwayBottomUndoToastHost(
    toast: SwayToastPayload?,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = SwayTheme.reduceMotion
    val density = LocalDensity.current
    var dragOffsetX by remember(toast?.id) { mutableFloatStateOf(0f) }
    val dismissThresholdPx = remember(density) { with(density) { 80.dp.toPx() } }

    LaunchedEffect(toast?.id) {
        val active = toast ?: return@LaunchedEffect
        delay(5000L)
        onDismiss(active.id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = if (reduceMotion) {
                fadeIn(tween(0))
            } else {
                slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(220),
                ) + fadeIn(tween(180))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(0))
            } else {
                fadeOut(tween(200)) + slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(200),
                )
            },
        ) {
            if (toast != null) {
                SwayGlassToastCard(
                    toast = toast,
                    isUndo = true,
                    onActionClick = {
                        val action = toast.onAction
                        onDismiss(toast.id)
                        action?.invoke()
                    },
                    modifier = Modifier
                        .graphicsLayer { translationX = dragOffsetX }
                        .pointerInput(toast.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (abs(dragOffsetX) >= dismissThresholdPx) {
                                        onDismiss(toast.id)
                                    } else {
                                        dragOffsetX = 0f
                                    }
                                },
                                onDragCancel = { dragOffsetX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragOffsetX += dragAmount
                                },
                            )
                        }
                        .testTag("sway_undo_toast"),
                )
            }
        }
    }
}

@Composable
private fun SwayGlassToastCard(
    toast: SwayToastPayload,
    modifier: Modifier = Modifier,
    isUndo: Boolean = false,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = SwayTheme.colors
    val isDark = colors.isDark
    val isError = toast.kind == SwayToastKind.ERROR

    val accentColor = when {
        isError && isDark -> colors.danger
        isError -> com.example.ui.theme.ToastErrorRedLight
        else -> colors.toastAccent
    }
    val surfaceColor = colors.toastSurface
    val textColor = colors.toastText
    val icon = when (toast.kind) {
        SwayToastKind.ERROR -> Icons.Rounded.ErrorOutline
        SwayToastKind.UNDO -> Icons.Rounded.DeleteOutline
        SwayToastKind.INFO -> Icons.Rounded.Info
    }
    val shape = RoundedCornerShape(16.dp)
    val borderMod = if (isDark) {
        Modifier.border(1.dp, colors.toastBorder, shape)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .widthIn(max = if (isUndo) 360.dp else 280.dp)
            .shadow(
                elevation = if (isDark) 8.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.20f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.24f),
            )
            .clip(shape)
            .background(surfaceColor)
            .then(borderMod)
            .heightIn(min = 48.dp)
            .padding(start = 14.dp, end = if (toast.actionLabel != null) 8.dp else 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = toast.message,
            style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium),
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = if (isUndo) Modifier.weight(1f) else Modifier,
        )
        if (toast.actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("sway_undo_toast_action"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = toast.actionLabel,
                    style = SwayTextStyles.labelMd.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
