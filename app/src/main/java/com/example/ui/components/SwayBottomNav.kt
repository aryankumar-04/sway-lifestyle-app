package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LightOnSurface
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

enum class SwayTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
) {
    CREATE("create", R.string.nav_create, Icons.Rounded.Add, "nav_create"),
    NOTES("notes", R.string.nav_notes, Icons.Rounded.Description, "nav_notes"),
    GOALS("goals", R.string.nav_goals, Icons.AutoMirrored.Rounded.MenuBook, "nav_goals"),
    TASKS("tasks", R.string.nav_tasks, Icons.AutoMirrored.Rounded.Assignment, "nav_tasks"),
    CALENDAR("calendar", R.string.nav_calendar, Icons.Rounded.CalendarToday, "nav_calendar"),
}

/**
 * Floating dark-indigo capsule bottom navigation bar matching Stitch's exact design.
 * Active pill transitions strictly via GPU alpha and scale (no per-frame width/padding animation).
 */
@Composable
fun SwayFloatingBottomNav(
    selectedTab: SwayTab,
    onTabClick: (SwayTab) -> Unit,
    modifier: Modifier = Modifier,
    onTabDragSelect: (SwayTab) -> Unit = onTabClick,
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val isLowRam = SwayTheme.isLowRam
    val density = LocalDensity.current
    val currentOnTabDragSelect by rememberUpdatedState(onTabDragSelect)

    val shadowMod = if (isLowRam) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = colors.navBg.copy(alpha = 0.22f),
            spotColor = colors.navBg.copy(alpha = 0.25f),
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val isCompact = maxWidth < 400.dp || density.fontScale > 1.15f
        val outerPadding = if (isCompact) 8.dp else 20.dp
        val barPadding = if (isCompact) 6.dp else 10.dp
        val itemHPadding = 4.dp
        val iconCircleSize = if (isCompact) 36.dp else 40.dp
        val labelGap = if (isCompact) 4.dp else 8.dp
        val labelEndPadding = if (isCompact) 6.dp else 10.dp
        val capsuleWidth = (maxWidth - outerPadding * 2).coerceAtMost(390.dp)
        val innerBarWidth = capsuleWidth - barPadding * 2
        val activeOverhead = itemHPadding + iconCircleSize + labelGap + labelEndPadding + itemHPadding
        val availableTextWidth = innerBarWidth - (48.dp * (SwayTab.entries.size - 1)) - activeOverhead
        // Generous 60.dp estimate for widest tab label ("Calendar") at 12.sp SemiBold Inter.
        val maxLabelScale = (availableTextWidth / 60.dp).coerceIn(0.85f, 1.45f)
        val effectiveLabelScale = density.fontScale.coerceAtMost(maxLabelScale)
        val labelFontSize = with(density) { (12.dp * effectiveLabelScale).toSp() }
        val labelLineHeight = with(density) { (16.dp * effectiveLabelScale).toSp() }
        val labelLetterSpacing = with(density) { (if (isCompact) (-0.2).dp else 0.dp).toSp() }

        Row(
            modifier = Modifier
                .padding(horizontal = outerPadding)
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .height(64.dp)
                .then(shadowMod)
                .clip(CircleShape)
                .background(colors.navBg, CircleShape)
                .border(
                    width = if (colors.isDark) 1.dp else 0.dp,
                    color = if (colors.isDark) colors.borderSubtle else Color.Transparent,
                    shape = CircleShape,
                )
                .pointerInput(Unit) {
                    var lastIdx = -1
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val w = size.width.coerceAtLeast(1)
                            val idx = ((offset.x / w) * SwayTab.entries.size)
                                .toInt()
                                .coerceIn(0, SwayTab.entries.lastIndex)
                            lastIdx = idx
                        },
                        onDragEnd = { lastIdx = -1 },
                        onDragCancel = { lastIdx = -1 },
                        onHorizontalDrag = { change, _ ->
                            val w = size.width.coerceAtLeast(1)
                            val idx = ((change.position.x / w) * SwayTab.entries.size)
                                .toInt()
                                .coerceIn(0, SwayTab.entries.lastIndex)
                            if (idx != lastIdx) {
                                lastIdx = idx
                                change.consume()
                                currentOnTabDragSelect(SwayTab.entries[idx])
                            }
                        },
                    )
                }
                .padding(horizontal = barPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SwayTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val label = stringResource(tab.labelRes)
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val activeProgressState = animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = when {
                        reduceMotion -> snap()
                        isSelected -> SwayMotion.pillSpring(reduceMotion = false)
                        else -> tween(durationMillis = 150, easing = FastOutSlowInEasing)
                    },
                    label = "nav_pill_progress",
                )

                Box(
                    modifier = Modifier
                        .then(if (isSelected) Modifier.weight(1f, fill = false) else Modifier)
                        .testTag(tab.testTag)
                        .semantics { this.selected = isSelected }
                        .swayPressScale(pressed)
                        .widthIn(min = 48.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            role = Role.Tab,
                            onClick = { onTabClick(tab) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // White pill backdrop kept mounted so outgoing tab fades out smoothly over 150ms via GPU alpha.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                val p = activeProgressState.value.coerceIn(0f, 1f)
                                alpha = p
                                val scale = 0.88f + 0.12f * p
                                scaleX = scale
                                scaleY = scale
                            }
                            .background(Color.White, CircleShape),
                    )

                    Row(
                        modifier = Modifier.padding(horizontal = itemHPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(iconCircleSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Inactive circle base
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(colors.navCircle, CircleShape),
                            )
                            // Active gradient circle overlay driven via GPU alpha & scale
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        val p = activeProgressState.value.coerceIn(0f, 1f)
                                        alpha = p
                                        val s = 0.9f + 0.1f * p
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .background(colors.brandGradient, CircleShape),
                            )
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = if (isSelected) null else label,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(if (isCompact) 19.dp else 20.dp)
                                    .graphicsLayer {
                                        if (tab == SwayTab.CREATE) {
                                            val p = activeProgressState.value.coerceIn(0f, 1f)
                                            val s = 1f + 0.1f * p
                                            scaleX = s
                                            scaleY = s
                                        }
                                    },
                            )
                        }

                        if (isSelected) {
                            Row(
                                modifier = Modifier
                                    .padding(start = labelGap, end = labelEndPadding)
                                    .graphicsLayer {
                                        val p = activeProgressState.value.coerceIn(0f, 1f)
                                        alpha = p
                                        val s = 0.9f + 0.1f * p
                                        scaleX = s
                                        scaleY = s
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    style = SwayTextStyles.labelMd.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = labelFontSize,
                                        lineHeight = labelLineHeight,
                                        letterSpacing = labelLetterSpacing,
                                    ),
                                    color = LightOnSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
