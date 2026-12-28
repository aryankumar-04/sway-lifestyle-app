package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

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
 * Floating dark-indigo capsule bottom navigation bar with a real-time "liquid bubble" pill:
 * - Tracks `pagerPositionProvider` (currentPage + currentPageOffsetFraction) in draw phase.
 * - Front edge stretches ahead, back edge catches up, then settles softly into the target icon.
 * - Tapping a far tab glides the bubble smoothly once (no intermediate stepping).
 * - Crossfades active label & gradient circle with zero clipping or overflow on 360dp screens.
 */
@Composable
fun SwayFloatingBottomNav(
    selectedTab: SwayTab,
    onTabClick: (SwayTab) -> Unit,
    modifier: Modifier = Modifier,
    pagerPositionProvider: () -> Float = { selectedTab.ordinal.toFloat() },
    isPagerDragging: Boolean = false,
    onTabDragSelect: (SwayTab) -> Unit = onTabClick,
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val isLowRam = SwayTheme.isLowRam
    val density = LocalDensity.current
    val currentOnTabDragSelect by rememberUpdatedState(onTabDragSelect)
    val tabs = SwayTab.entries

    // Liquid leading & trailing fractional tab indices (used for smooth stretch on taps & settles).
    val leadAnim = remember { Animatable(selectedTab.ordinal.toFloat()) }
    val trailAnim = remember { Animatable(selectedTab.ordinal.toFloat()) }

    LaunchedEffect(selectedTab.ordinal, isPagerDragging, reduceMotion) {
        val target = selectedTab.ordinal.toFloat()
        if (reduceMotion) {
            leadAnim.snapTo(target)
            trailAnim.snapTo(target)
            return@LaunchedEffect
        }
        if (isPagerDragging) {
            androidx.compose.runtime.snapshotFlow { pagerPositionProvider().coerceIn(0f, tabs.lastIndex.toFloat()) }
                .collect { pos ->
                    leadAnim.snapTo(pos)
                    trailAnim.snapTo(pos)
                }
            return@LaunchedEffect
        }
        if (abs(target - leadAnim.value) > 0.005f || abs(target - trailAnim.value) > 0.005f) {
            coroutineScope {
                launch { leadAnim.animateTo(target, SwayMotion.liquidLeadSpring(false)) }
                launch { trailAnim.animateTo(target, SwayMotion.liquidTrailSpring(false)) }
            }
        }
    }

    // Track actual measured horizontal bounds (leftX, width) of each tab inside the Row.
    val slotLefts = remember { mutableStateListOf(*Array(tabs.size) { 0f }) }
    val slotWidths = remember { mutableStateListOf(*Array(tabs.size) { 0f }) }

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
        val availableTextWidth = innerBarWidth - (48.dp * (tabs.size - 1)) - activeOverhead
        val maxLabelScale = (availableTextWidth / 60.dp).coerceIn(0.85f, 1.45f)
        val effectiveLabelScale = density.fontScale.coerceAtMost(maxLabelScale)
        val labelFontSize = with(density) { (12.dp * effectiveLabelScale).toSp() }
        val labelLineHeight = with(density) { (16.dp * effectiveLabelScale).toSp() }
        val labelLetterSpacing = with(density) { (if (isCompact) (-0.2).dp else 0.dp).toSp() }

        val glassBorderColor = Color.White.copy(alpha = 0.55f)
        val liquidHighlightBrush = remember {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 1f),
                    Color(0xFFF6F3FF),
                ),
            )
        }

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
                            lastIdx = ((offset.x / w) * tabs.size).toInt().coerceIn(0, tabs.lastIndex)
                        },
                        onDragEnd = { lastIdx = -1 },
                        onDragCancel = { lastIdx = -1 },
                        onHorizontalDrag = { change, _ ->
                            val w = size.width.coerceAtLeast(1)
                            val idx = ((change.position.x / w) * tabs.size).toInt().coerceIn(0, tabs.lastIndex)
                            if (idx != lastIdx) {
                                lastIdx = idx
                                change.consume()
                                currentOnTabDragSelect(tabs[idx])
                            }
                        },
                    )
                }
                .padding(horizontal = barPadding)
                // Draw-phase liquid bubble pill (follows pager live during drag & stretches on tap).
                .drawBehind {
                    val lastIdx = tabs.lastIndex
                    val firstW = slotWidths[0]
                    if (firstW <= 1f) return@drawBehind

                    fun leftForPos(pos: Float): Float {
                        val clamped = pos.coerceIn(0f, lastIdx.toFloat())
                        val lo = clamped.toInt().coerceIn(0, lastIdx)
                        val hi = (lo + 1).coerceIn(0, lastIdx)
                        val f = clamped - lo
                        return slotLefts[lo] + (slotLefts[hi] - slotLefts[lo]) * f
                    }

                    fun rightForPos(pos: Float): Float {
                        val clamped = pos.coerceIn(0f, lastIdx.toFloat())
                        val lo = clamped.toInt().coerceIn(0, lastIdx)
                        val hi = (lo + 1).coerceIn(0, lastIdx)
                        val f = clamped - lo
                        val rLo = slotLefts[lo] + slotWidths[lo]
                        val rHi = slotLefts[hi] + slotWidths[hi]
                        return rLo + (rHi - rLo) * f
                    }

                    val livePos = pagerPositionProvider().coerceIn(0f, lastIdx.toFloat())
                    val frontPos: Float
                    val backPos: Float
                    if (isPagerDragging) {
                        val stretch = (livePos - livePos.toInt())
                        // Subtle directional stretch proportional to mid-swipe fraction
                        val extra = 0.22f * kotlin.math.sin(stretch * Math.PI).toFloat()
                        frontPos = (livePos + extra * 0.5f).coerceIn(0f, lastIdx.toFloat())
                        backPos = (livePos - extra * 0.5f).coerceIn(0f, lastIdx.toFloat())
                    } else {
                        frontPos = leadAnim.value
                        backPos = trailAnim.value
                    }

                    val minPos = min(frontPos, backPos)
                    val maxPos = max(frontPos, backPos)
                    val bubbleLeft = leftForPos(minPos)
                    val bubbleRight = rightForPos(maxPos)
                    val bubbleW = (bubbleRight - bubbleLeft).coerceAtLeast(48.dp.toPx())
                    val pillH = 48.dp.toPx()
                    val topY = (size.height - pillH) / 2f
                    val corner = CornerRadius(pillH / 2f, pillH / 2f)

                    drawRoundRect(
                        brush = liquidHighlightBrush,
                        topLeft = Offset(bubbleLeft, topY),
                        size = Size(bubbleW, pillH),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = glassBorderColor,
                        topLeft = Offset(bubbleLeft + 0.5f, topY + 0.5f),
                        size = Size((bubbleW - 1f).coerceAtLeast(0f), pillH - 1f),
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = tab == selectedTab
                val label = stringResource(tab.labelRes)
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val activeProgressState = animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = SwayMotion.stateSpec(reduceMotion, SwayMotion.PILL_TRANSITION_MS),
                    label = "nav_item_progress",
                )

                Box(
                    modifier = Modifier
                        .then(if (isSelected) Modifier.weight(1f, fill = false) else Modifier)
                        .onGloballyPositioned { coords ->
                            val x = coords.positionInParent().x
                            val w = coords.size.width.toFloat()
                            if (slotLefts[index] != x) slotLefts[index] = x
                            if (slotWidths[index] != w) slotWidths[index] = w
                        }
                        .testTag(tab.testTag)
                        .semantics { this.selected = isSelected }
                        .swayPressScale(pressed)
                        .widthIn(min = 48.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .swayTapBubble(enabled = true)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            role = Role.Tab,
                            onClick = { onTabClick(tab) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = itemHPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(iconCircleSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(colors.navCircle, CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        val p = activeProgressState.value.coerceIn(0f, 1f)
                                        alpha = p
                                        val s = 0.88f + 0.12f * p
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
                                        val s = 0.92f + 0.08f * p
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
