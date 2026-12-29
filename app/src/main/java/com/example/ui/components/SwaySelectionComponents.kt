package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import kotlin.math.roundToInt

enum class SelectionDomain {
    NOTES,
    TASKS,
    GOALS,
    CALENDAR,
}

data class QuickActionMenuRequest(
    val id: Long = System.nanoTime(),
    val domain: SelectionDomain,
    val itemId: Long,
    val itemLabel: String,
    val anchorBoundsInRoot: Rect,
    val isPinned: Boolean,
    val showPin: Boolean,
    val onTogglePin: (() -> Unit)? = null,
    val onSelect: () -> Unit,
    val onDeleteRequest: () -> Unit,
    val cardPreview: @Composable () -> Unit,
)

class SwayActionOverlayController(
    val onShowMenu: (QuickActionMenuRequest) -> Unit,
) {
    fun show(request: QuickActionMenuRequest) = onShowMenu(request)
}

val LocalSwayActionOverlay = staticCompositionLocalOf<SwayActionOverlayController?> { null }

/** Small filled pin indicator rendered at the top-right of pinned Notes, Tasks, and Goals. */
@Composable
fun SwayPinBadge(
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    Icon(
        imageVector = Icons.Rounded.PushPin,
        contentDescription = "Pinned",
        tint = colors.pinIconColor,
        modifier = modifier
            .size(16.dp)
            .graphicsLayer { rotationZ = 22f },
    )
}

/** Accent selection border + small checkmark overlay for cards when in multi-select mode. */
fun Modifier.swaySelectableCardBorder(
    selected: Boolean,
    accentColor: Color,
    cornerRadiusDp: Int = 24,
): Modifier = if (selected) {
    this.border(2.dp, accentColor, RoundedCornerShape(cornerRadiusDp.dp))
} else {
    this
}

@Composable
fun SwaySelectionCheckBadge(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) colors.pinIconColor else colors.surfaceRaised.copy(alpha = 0.92f))
            .border(
                width = if (selected) 0.dp else 1.5.dp,
                color = if (selected) Color.Transparent else colors.onSurfaceMuted.copy(alpha = 0.55f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/** Top selection bar shown while multi-select mode is active (no bulk pin action). */
@Composable
fun SwaySelectionTopBar(
    selectedCount: Int,
    onClose: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val shape = RoundedCornerShape(20.dp)
    val borderMod = if (colors.isDark) {
        Modifier.border(1.dp, colors.borderSubtle, shape)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 8.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.18f),
            )
            .clip(shape)
            .background(colors.surfaceRaised)
            .then(borderMod)
            .heightIn(min = 56.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("selection_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(48.dp).testTag("selection_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close selection",
                    tint = colors.onSurface,
                )
            }
            Text(
                text = "$selectedCount selected",
                style = SwayTextStyles.titleMd.copy(fontFeatureSettings = "tnum"),
                color = colors.onSurface,
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    enabled = selectedCount > 0,
                    role = Role.Button,
                    onClick = {
                        // One soft haptic on tapping Delete in the selection bar.
                        haptics.soft()
                        onDeleteClick()
                    },
                )
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp)
                .testTag("selection_delete_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete selected",
                tint = colors.danger,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "Delete",
                style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                color = colors.danger,
            )
        }
    }
}

/**
 * Full-screen dim + lifted card preview + contextual quick-action menu overlay.
 * Follows Design.md in light and dark themes. Tap outside or back gesture closes it.
 */
@Composable
fun SwayQuickActionOverlay(
    request: QuickActionMenuRequest?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val haptics = LocalSwayHaptics.current
    val reduceMotion = SwayTheme.reduceMotion
    val density = LocalDensity.current

    BackHandler(enabled = request != null, onBack = onDismiss)

    var lifted by remember(request?.id) { mutableStateOf(false) }
    LaunchedEffect(request?.id) {
        if (request != null) {
            lifted = true
        }
    }

    val liftProgress by animateFloatAsState(
        targetValue = if (lifted && request != null) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.78f, stiffness = 420f)
        },
        label = "quick_action_lift",
    )

    AnimatedVisibility(
        visible = request != null,
        enter = fadeIn(animationSpec = if (reduceMotion) tween(0) else tween(170, easing = SwayMotion.FluidEaseOut)),
        exit = fadeOut(animationSpec = if (reduceMotion) tween(0) else tween(140)),
        modifier = modifier.fillMaxSize(),
    ) {
        if (request != null) {
            var menuSize by remember(request.id) { mutableStateOf(IntSize.Zero) }
            val bounds = request.anchorBoundsInRoot
            val cardWidthPx = bounds.width.roundToInt().coerceAtLeast(1)
            val cardHeightPx = bounds.height.roundToInt().coerceAtLeast(1)
            val cardWidthDp = with(density) { cardWidthPx.toDp() }
            val edgeMarginPx = with(density) { 16.dp.roundToPx() }
            val menuGapPx = with(density) { 10.dp.roundToPx() }
            val estMenuWidthPx = with(density) { 196.dp.roundToPx() }
            val estMenuHeightPx = with(density) {
                val count = if (request.showPin) 3 else 2
                (count * 50 + 16).dp.roundToPx()
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            ) {
                val rootW = constraints.maxWidth
                val rootH = constraints.maxHeight
                val clampedCardX = bounds.left.roundToInt().coerceIn(0, (rootW - cardWidthPx).coerceAtLeast(0))
                val clampedCardY = bounds.top.roundToInt().coerceIn(0, (rootH - cardHeightPx).coerceAtLeast(0))

                val resolvedMenuW = if (menuSize.width > 0) menuSize.width else estMenuWidthPx
                val resolvedMenuH = if (menuSize.height > 0) menuSize.height else estMenuHeightPx
                val spaceBelow = rootH - (clampedCardY + cardHeightPx) - edgeMarginPx
                val placeBelow = spaceBelow >= resolvedMenuH + menuGapPx || clampedCardY < resolvedMenuH + menuGapPx
                val menuY = if (placeBelow) {
                    (clampedCardY + cardHeightPx + menuGapPx)
                        .coerceAtMost((rootH - resolvedMenuH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                } else {
                    (clampedCardY - resolvedMenuH - menuGapPx).coerceAtLeast(edgeMarginPx)
                }
                val menuX = (clampedCardX + cardWidthPx - resolvedMenuW)
                    .coerceIn(edgeMarginPx, (rootW - resolvedMenuW - edgeMarginPx).coerceAtLeast(edgeMarginPx))

                // Lifted card clone with scale ~1.03, subtle 3D tilt, stronger shadow, accent border.
                Box(
                    modifier = Modifier
                        .offset { IntOffset(clampedCardX, clampedCardY) }
                        .width(cardWidthDp)
                        .graphicsLayer {
                            val p = liftProgress
                            val s = 1f + 0.03f * p
                            scaleX = s
                            scaleY = s
                            rotationX = 2.4f * p
                            rotationY = -1.4f * p
                            cameraDistance = 14f * density.density
                        }
                        .shadow(
                            elevation = (16f * liftProgress).dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.24f),
                            spotColor = colors.pinIconColor.copy(alpha = if (colors.isDark) 0.28f else 0.20f),
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.dp, colors.pinIconColor, RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
                ) {
                    request.cardPreview()
                }

                // Contextual quick-action menu next to the card.
                val menuShape = RoundedCornerShape(18.dp)
                val menuBorderMod = if (colors.isDark) {
                    Modifier.border(1.dp, colors.borderSubtle, menuShape)
                } else {
                    Modifier
                }
                AnimatedVisibility(
                    visible = lifted,
                    enter = scaleIn(
                        initialScale = 0.88f,
                        transformOrigin = TransformOrigin(1f, if (placeBelow) 0f else 1f),
                        animationSpec = if (reduceMotion) tween(0) else tween(180, easing = SwayMotion.FluidEaseOut),
                    ) + fadeIn(animationSpec = if (reduceMotion) tween(0) else tween(140)),
                    exit = scaleOut(
                        targetScale = 0.90f,
                        transformOrigin = TransformOrigin(1f, if (placeBelow) 0f else 1f),
                        animationSpec = if (reduceMotion) tween(0) else tween(120),
                    ) + fadeOut(animationSpec = if (reduceMotion) tween(0) else tween(120)),
                    modifier = Modifier
                        .offset { IntOffset(menuX, menuY) }
                        .onSizeChanged { menuSize = it },
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 184.dp, max = 220.dp)
                            .shadow(
                                elevation = if (colors.isDark) 12.dp else 14.dp,
                                shape = menuShape,
                                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.16f),
                                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.22f),
                            )
                            .clip(menuShape)
                            .background(colors.surfaceRaised)
                            .then(menuBorderMod)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .padding(vertical = 4.dp)
                            .testTag("quick_action_menu"),
                    ) {
                        if (request.showPin && request.onTogglePin != null) {
                            QuickActionRow(
                                label = if (request.isPinned) "Unpin" else "Pin",
                                icon = if (request.isPinned) Icons.Outlined.PushPin else Icons.Rounded.PushPin,
                                tint = colors.onSurface,
                                iconTint = colors.pinIconColor,
                                onClick = {
                                    onDismiss()
                                    request.onTogglePin.invoke()
                                },
                                testTag = "quick_action_pin",
                            )
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                        QuickActionRow(
                            label = "Select",
                            icon = Icons.Rounded.CheckBox,
                            tint = colors.onSurface,
                            iconTint = colors.onSurfaceMuted,
                            onClick = {
                                onDismiss()
                                request.onSelect()
                            },
                            testTag = "quick_action_select",
                        )
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        QuickActionRow(
                            label = "Delete",
                            icon = Icons.Rounded.DeleteOutline,
                            tint = colors.danger,
                            iconTint = colors.danger,
                            onClick = {
                                // One soft haptic on tapping Delete in the menu.
                                haptics.soft()
                                onDismiss()
                                request.onDeleteRequest()
                            },
                            testTag = "quick_action_delete",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.Medium),
            color = tint,
        )
    }
}
