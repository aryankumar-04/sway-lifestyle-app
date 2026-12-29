package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.ChartBarItem
import com.example.ui.theme.CharcoalDisabledAlpha
import com.example.ui.theme.GradPink
import com.example.ui.theme.GradPurple
import com.example.ui.theme.GradYellow
import com.example.ui.theme.LocalSwayHaptics
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme
import java.io.File

/** Instant GPU press scale feedback using shared interruptible spring token. */
fun Modifier.swayPressScale(
    pressed: Boolean,
    pressedScale: Float = SwayMotion.PRESS_SCALE_DEFAULT,
): Modifier = composed {
    val reduceMotion = SwayTheme.reduceMotion
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = SwayMotion.pressScaleSpec(reduceMotion),
        label = "sway_press_scale",
    )
    graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Tracks a composable's center normalized to the root window as a [TransformOrigin] so overlays
 * and editors can expand from and shrink back into the exact tapped element.
 */
@Composable
fun rememberOriginTracker(onOriginReady: ((TransformOrigin) -> Unit)?): Pair<Modifier, () -> Unit> {
    var coordsRef by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var latestOrigin by remember { mutableStateOf(TransformOrigin.Center) }

    fun computeOrigin(coords: androidx.compose.ui.layout.LayoutCoordinates?): TransformOrigin {
        if (coords == null || !coords.isAttached) return latestOrigin
        val root = coords.findRootCoordinates()
        val rootW = root.size.width.toFloat()
        val rootH = root.size.height.toFloat()
        if (rootW > 0f && rootH > 0f) {
            val rect = coords.boundsInRoot()
            latestOrigin = TransformOrigin(
                pivotFractionX = (rect.center.x / rootW).coerceIn(0f, 1f),
                pivotFractionY = (rect.center.y / rootH).coerceIn(0f, 1f),
            )
        }
        return latestOrigin
    }

    val measureMod = if (onOriginReady != null) {
        Modifier.onGloballyPositioned { coords ->
            coordsRef = coords
            computeOrigin(coords)
        }
    } else {
        Modifier
    }
    val notify: () -> Unit = {
        onOriginReady?.invoke(computeOrigin(coordsRef))
    }
    return measureMod to notify
}

/** Pressable circular icon button with single surface layer and 48dp minimum touch target. */
@Composable
fun SwayCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    iconSize: Dp = 22.dp,
    testTag: String? = null,
    onOriginCaptured: ((TransformOrigin) -> Unit)? = null,
) {
    val colors = SwayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bg = if (colors.isDark) colors.surfaceCard else colors.surface
    val (originMod, captureOrigin) = rememberOriginTracker(onOriginCaptured)

    Box(
        modifier = modifier
            .then(originMod)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .swayPressScale(pressed)
            .size(size.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, colors.borderSubtle, CircleShape)
            .swayTapBubble(enabled = true)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    captureOrigin()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurface,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Immutable
data class SwayAvatarData(
    val photoPath: String? = null,
    val initials: String = "",
)

val LocalSwayAvatar = staticCompositionLocalOf { SwayAvatarData() }

/** Circular user avatar showing the saved local photo or user initials in a lavender circle. */
@Composable
fun SwayUserAvatar(
    size: Dp,
    photoPath: String?,
    initials: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    borderWidth: Dp = 1.dp,
    borderColor: Color = SwayTheme.colors.borderSubtle,
) {
    val colors = SwayTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = remember(density, size) { with(density) { size.roundToPx().coerceAtLeast(1) } }
    var imageFailed by remember(photoPath) { mutableStateOf(false) }

    val imageRequest = remember(context, photoPath, sizePx) {
        photoPath?.takeIf { it.isNotBlank() }?.let { path ->
            ImageRequest.Builder(context)
                .data(File(path))
                .size(sizePx)
                .crossfade(false)
                .build()
        }
    }

    val initialsFontSize = remember(size) {
        (size.value * 0.36f).coerceIn(13f, 36f).sp
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.cardLavender)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, CircleShape)
                } else {
                    Modifier
                },
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (initials.isNotBlank()) {
            Text(
                text = initials,
                style = SwayTextStyles.titleMd.copy(
                    fontSize = initialsFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                color = if (colors.isDark) colors.brandPurple else colors.primary,
                maxLines = 1,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = if (colors.isDark) colors.brandPurple else colors.primary,
                modifier = Modifier.size((size.value * 0.5f).dp),
            )
        }
        if (imageRequest != null && !imageFailed) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun SwayAvatarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    greetingText: String? = null,
    testTag: String = "profile_avatar_button",
) {
    val colors = SwayTheme.colors
    val avatar = LocalSwayAvatar.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = modifier
            .testTag(testTag)
            .swayPressScale(pressed)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(end = if (greetingText != null) 8.dp else 0.dp)
            .size(
                width = if (greetingText != null) Dp.Unspecified else 48.dp,
                height = 48.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SwayUserAvatar(
            size = 44.dp,
            photoPath = avatar.photoPath,
            initials = avatar.initials,
            contentDescription = stringResource(R.string.cd_open_profile),
        )
        if (greetingText != null) {
            Text(
                text = greetingText,
                style = SwayTextStyles.labelLg,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SwayTopHeader(
    onProfileClick: () -> Unit,
    firstActionIcon: ImageVector,
    firstActionDescription: String,
    onFirstActionClick: () -> Unit,
    secondActionIcon: ImageVector,
    secondActionDescription: String,
    onSecondActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    greetingText: String? = null,
    firstActionTag: String = "header_action_1",
    secondActionTag: String = "header_action_2",
    onFirstActionOrigin: ((TransformOrigin) -> Unit)? = null,
    onSecondActionOrigin: ((TransformOrigin) -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SwayAvatarButton(
            onClick = onProfileClick,
            greetingText = greetingText,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SwayCircleIconButton(
                icon = firstActionIcon,
                contentDescription = firstActionDescription,
                onClick = onFirstActionClick,
                testTag = firstActionTag,
                onOriginCaptured = onFirstActionOrigin,
            )
            SwayCircleIconButton(
                icon = secondActionIcon,
                contentDescription = secondActionDescription,
                onClick = onSecondActionClick,
                testTag = secondActionTag,
                onOriginCaptured = onSecondActionOrigin,
            )
        }
    }
}

/** Pill with cached gradient stroke border when selected, subtle outline otherwise (single clip layer). */
@Composable
fun SwayFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val colors = SwayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bg = if (colors.isDark) colors.surfaceCard else colors.surface

    val borderMod = if (selected) {
        Modifier.drawWithCache {
            val strokePx = 1.5.dp.toPx()
            val half = strokePx / 2f
            val corner = CornerRadius(size.height / 2f, size.height / 2f)
            val stroke = Stroke(width = strokePx)
            onDrawBehind {
                drawRoundRect(
                    brush = colors.brandGradient,
                    topLeft = Offset(half, half),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = corner,
                    style = stroke,
                )
            }
        }
    } else {
        Modifier.border(1.dp, colors.borderSubtle, CircleShape)
    }

    val haptics = LocalSwayHaptics.current
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .swayPressScale(pressed)
            .height(48.dp)
            .clip(CircleShape)
            .background(bg)
            .then(borderMod)
            .swayTapBubble(enabled = true)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Tab,
                onClick = {
                    haptics.soft()
                    onClick()
                },
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) colors.onSurface else colors.onSurfaceMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = text,
                style = SwayTextStyles.labelLg,
                color = if (selected) colors.onSurface else colors.onSurfaceMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Striped diagonal gradient progress bar matching Stitch's `.striped-progress` CSS.
 * Reuses a cached Path and Brush inside `drawWithCache` so animation frames allocate zero objects.
 */
@Composable
fun SwayStripedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    solidColor: Color? = null,
    trackColor: Color? = null,
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val clampedTarget = progress.coerceIn(0f, 1f)
    val animatedProgressState = animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = SwayMotion.barProgressSpec(reduceMotion),
        label = "sway_striped_progress",
    )

    val resolvedTrack = trackColor ?: if (colors.isDark) colors.surfaceRaised else colors.surface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(resolvedTrack)
            .drawWithCache {
                val fillBrush = solidColor?.let { Brush.horizontalGradient(listOf(it, it)) }
                    ?: Brush.horizontalGradient(listOf(GradPurple, GradPink, GradYellow))
                val stripeColor = Color.White.copy(alpha = 0.28f)
                val stripeWidth = 4.dp.toPx()
                val stripeStep = 8.dp.toPx()
                val reusablePath = Path()
                val corner = CornerRadius(size.height / 2f, size.height / 2f)

                onDrawBehind {
                    val fillWidth = size.width * animatedProgressState.value.coerceIn(0f, 1f)
                    if (fillWidth <= 0f) return@onDrawBehind

                    reusablePath.reset()
                    reusablePath.addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = fillWidth,
                            bottom = size.height,
                            cornerRadius = corner,
                        ),
                    )
                    clipPath(reusablePath) {
                        drawRect(
                            brush = fillBrush,
                            topLeft = Offset.Zero,
                            size = Size(fillWidth, size.height),
                        )
                        var x = -size.height
                        while (x < fillWidth + size.height) {
                            drawLine(
                                color = stripeColor,
                                start = Offset(x, size.height),
                                end = Offset(x + size.height, 0f),
                                strokeWidth = stripeWidth,
                            )
                            x += stripeStep
                        }
                    }
                }
            },
    )
}

/** Segmented horizontal bar chart with diagonal stripes (Daily Activity card). */
@Immutable
data class BarSegment(val fraction: Float, val color: Color)

@Composable
fun SwaySegmentedStripedBar(
    segments: List<BarSegment>,
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    var started by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { started = true }

    val animFactorState = animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = SwayMotion.barProgressSpec(reduceMotion),
        label = "sway_segmented_bar",
    )

    val trackColor = if (colors.isDark) colors.surfaceRaised else colors.surface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(trackColor)
            .drawWithCache {
                val stripeColor = Color.White.copy(alpha = 0.28f)
                val stripeWidth = 4.dp.toPx()
                val stripeStep = 8.dp.toPx()

                onDrawBehind {
                    val factor = animFactorState.value.coerceIn(0f, 1f)
                    var cursorX = 0f
                    segments.forEach { seg ->
                        val segWidth = (size.width * seg.fraction.coerceIn(0f, 1f) * factor)
                            .coerceAtMost(size.width - cursorX)
                        if (segWidth > 0.5f) {
                            clipRect(
                                left = cursorX,
                                top = 0f,
                                right = cursorX + segWidth,
                                bottom = size.height,
                            ) {
                                drawRect(
                                    color = seg.color,
                                    topLeft = Offset(cursorX, 0f),
                                    size = Size(segWidth, size.height),
                                )
                                var x = cursorX - size.height
                                while (x < cursorX + segWidth + size.height) {
                                    drawLine(
                                        color = stripeColor,
                                        start = Offset(x, size.height),
                                        end = Offset(x + size.height, 0f),
                                        strokeWidth = stripeWidth,
                                    )
                                    x += stripeStep
                                }
                            }
                            cursorX += segWidth
                        }
                    }
                }
            },
    )
}

/** Vertical gradient capsule bars animated strictly via GPU scaleY in graphicsLayer (no relayout). */
@Composable
fun SwayVerticalBarChart(
    bars: List<ChartBarItem>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 56.dp,
    barWidth: Dp = 14.dp,
    spacing: Dp = 10.dp,
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    var started by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { started = true }

    val animFactorState = animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = SwayMotion.barProgressSpec(reduceMotion),
        label = "sway_vertical_bar_chart",
    )

    val trackColor = if (colors.isDark) colors.surfaceRaised else colors.surface

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            val targetFraction = bar.fraction.coerceIn(0f, 1f)
            // Animates smoothly from the bar's PREVIOUS value on data updates (never resets to 0).
            val animatedBarFraction = animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = SwayMotion.barProgressSpec(reduceMotion),
                label = "sway_vbar_${bar.label}",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(barHeight)
                        .clip(CircleShape)
                        .background(trackColor)
                        .then(
                            if (bar.isToday) {
                                Modifier.border(1.5.dp, if (colors.isDark) colors.brandPurple else colors.primary, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = (animatedBarFraction.value * animFactorState.value).coerceIn(0f, 1f)
                                scaleY = s
                                alpha = if (s > 0.005f) 1f else 0f
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .background(colors.barVerticalGradient, CircleShape),
                    )
                }
                Text(
                    text = bar.label,
                    style = SwayTextStyles.labelSm.copy(
                        fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (bar.isToday) (if (colors.isDark) colors.brandPurple else colors.primary) else colors.onSurfaceMuted,
                )
            }
        }
    }
}

/** Diagonal soft stripe background used on Calendar Break cards. */
fun Modifier.swayBreakStripes(stripeColor: Color): Modifier = drawWithCache {
    val stripeWidth = 6.dp.toPx()
    val stripeStep = 14.dp.toPx()
    onDrawBehind {
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(
                color = stripeColor,
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = stripeWidth,
            )
            x += stripeStep
        }
    }
}

@Composable
fun SwayBadge(
    text: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentColor: Color = Color.White,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = text,
            style = SwayTextStyles.labelSm,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun SwaySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTag: String? = null,
) {
    val colors = SwayTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = SwayTextStyles.titleMd,
                color = colors.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = SwayTextStyles.bodySm,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        if (actionText != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .then(if (actionTag != null) Modifier.testTag(actionTag) else Modifier)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .height(48.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionText,
                    style = SwayTextStyles.labelLg,
                    color = colors.seeAll,
                )
            }
        }
    }
}

/** Floating Action Button matching Stitch's soft purple FAB with GPU-layer 45° rotation support. */
@Composable
fun SwayFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rotated: Boolean = false,
    testTag: String = "screen_fab",
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val isLowRam = SwayTheme.isLowRam
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val rotationState = animateFloatAsState(
        targetValue = if (rotated) 45f else 0f,
        animationSpec = SwayMotion.fabRotationSpec(reduceMotion),
        label = "fab_rotation",
    )

    val shadowMod = if (isLowRam) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = 12.dp,
            shape = CircleShape,
            ambientColor = colors.primary.copy(alpha = 0.3f),
            spotColor = colors.primary.copy(alpha = 0.35f),
        )
    }

    val haptics = LocalSwayHaptics.current
    Box(
        modifier = modifier
            .testTag(testTag)
            .swayPressScale(pressed, pressedScale = SwayMotion.PRESS_SCALE_FAB)
            .then(shadowMod)
            .size(56.dp)
            .clip(CircleShape)
            .background(colors.brandFab)
            .swayTapBubble(enabled = true)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    haptics.soft()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onPrimary,
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer { rotationZ = rotationState.value },
        )
    }
}

/** Cached decorative vector art matching the Stitch HTML card SVG watermarks. */
@Composable
fun NoteCardWatermark(
    tintKey: String,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val alpha = if (colors.isDark) 0.12f else 0.16f
    val drawColor = colors.accentForKey(tintKey).copy(alpha = alpha)

    Spacer(
        modifier = modifier
            .size(100.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val simpleStroke = Stroke(width = 6f)
                val lavenderPath = if (tintKey == "lavender") {
                    Path().apply {
                        moveTo(w * 0.08f, h * 0.88f)
                        lineTo(w * 0.38f, h * 0.28f)
                        lineTo(w * 0.62f, h * 0.72f)
                        lineTo(w * 0.80f, h * 0.44f)
                        lineTo(w * 0.98f, h * 0.88f)
                        close()
                    }
                } else {
                    null
                }
                val center = Offset(w * 0.5f, h * 0.5f)
                val pinkPivot = Offset(w * 0.54f, h * 0.54f)

                onDrawBehind {
                    when (tintKey) {
                        "lavender" -> lavenderPath?.let { drawPath(it, color = drawColor) }
                        "blue" -> rotate(-10f, pivot = center) {
                            drawRoundRect(
                                color = drawColor,
                                topLeft = Offset(w * 0.26f, h * 0.16f),
                                size = Size(w * 0.52f, h * 0.68f),
                                cornerRadius = CornerRadius(10f, 10f),
                                style = stroke,
                            )
                            drawLine(
                                color = drawColor,
                                start = Offset(w * 0.38f, h * 0.36f),
                                end = Offset(w * 0.66f, h * 0.36f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = drawColor,
                                start = Offset(w * 0.38f, h * 0.50f),
                                end = Offset(w * 0.66f, h * 0.50f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round,
                            )
                        }
                        "yellow", "orange" -> {
                            drawCircle(
                                color = drawColor,
                                radius = w * 0.2f,
                                center = Offset(w * 0.54f, h * 0.44f),
                                style = simpleStroke,
                            )
                            drawLine(
                                color = drawColor,
                                start = Offset(w * 0.44f, h * 0.70f),
                                end = Offset(w * 0.64f, h * 0.70f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = drawColor,
                                start = Offset(w * 0.47f, h * 0.80f),
                                end = Offset(w * 0.61f, h * 0.80f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round,
                            )
                        }
                        else -> {
                            drawRoundRect(
                                color = drawColor,
                                topLeft = Offset(w * 0.30f, h * 0.22f),
                                size = Size(w * 0.24f, h * 0.58f),
                                cornerRadius = CornerRadius(8f, 8f),
                                style = simpleStroke,
                            )
                            rotate(24f, pivot = pinkPivot) {
                                drawRoundRect(
                                    color = drawColor,
                                    topLeft = Offset(w * 0.46f, h * 0.28f),
                                    size = Size(w * 0.24f, h * 0.52f),
                                    cornerRadius = CornerRadius(8f, 8f),
                                    style = simpleStroke,
                                )
                            }
                        }
                    }
                }
            },
    )
}

@Composable
fun CreateHeroLayersArt(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .size(96.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 6f, join = StrokeJoin.Round, cap = StrokeCap.Round)
                val color = Color.White.copy(alpha = 0.22f)
                val layers = listOf(0.40f, 0.58f, 0.76f).map { y ->
                    Path().apply {
                        moveTo(w * 0.18f, h * y)
                        lineTo(w * 0.50f, h * (y - 0.15f))
                        lineTo(w * 0.82f, h * y)
                        lineTo(w * 0.50f, h * (y + 0.15f))
                        close()
                    }
                }
                onDrawBehind {
                    layers.forEach { drawPath(it, color = color, style = stroke) }
                }
            },
    )
}

@Composable
fun CreateHeroCubesArt(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .size(96.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val body = Path().apply {
                    moveTo(w * 0.48f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.32f)
                    lineTo(w * 0.74f, h * 0.62f)
                    lineTo(w * 0.48f, h * 0.76f)
                    lineTo(w * 0.22f, h * 0.62f)
                    lineTo(w * 0.22f, h * 0.32f)
                    close()
                }
                val top = Path().apply {
                    moveTo(w * 0.48f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.32f)
                    lineTo(w * 0.48f, h * 0.46f)
                    lineTo(w * 0.22f, h * 0.32f)
                    close()
                }
                val mini = Path().apply {
                    moveTo(w * 0.72f, h * 0.52f)
                    lineTo(w * 0.90f, h * 0.61f)
                    lineTo(w * 0.90f, h * 0.82f)
                    lineTo(w * 0.72f, h * 0.91f)
                    lineTo(w * 0.54f, h * 0.82f)
                    lineTo(w * 0.54f, h * 0.61f)
                    close()
                }
                val bodyColor = Color.White.copy(alpha = 0.14f)
                val topColor = Color.White.copy(alpha = 0.24f)
                val miniColor = Color.White.copy(alpha = 0.18f)
                onDrawBehind {
                    drawPath(body, color = bodyColor)
                    drawPath(top, color = topColor)
                    drawPath(mini, color = miniColor)
                }
            },
    )
}

@Composable
fun SwayEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = SwayTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceCard)
            .border(1.dp, if (colors.isDark) colors.borderSubtle else Color.Transparent, RoundedCornerShape(24.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(colors.cardLavender),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = title,
            style = SwayTextStyles.titleMd,
            color = colors.onSurface,
        )
        Text(
            text = subtitle,
            style = SwayTextStyles.bodySm,
            color = colors.onSurfaceMuted,
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.primary)
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .height(48.dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = actionLabel,
                        style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
fun SwayPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isSaving: Boolean = false,
    savingText: String = "Saving…",
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp),
) {
    val colors = SwayTheme.colors
    val reduceMotion = SwayTheme.reduceMotion
    val haptics = LocalSwayHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val effectiveEnabled = enabled && !isSaving
    val animatedAlpha = animateFloatAsState(
        targetValue = if (effectiveEnabled || isSaving) 1f else CharcoalDisabledAlpha,
        animationSpec = SwayMotion.stateSpec(reduceMotion),
        label = "primary_btn_alpha",
    )

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .swayPressScale(pressed && effectiveEnabled)
            .height(50.dp)
            .graphicsLayer { alpha = animatedAlpha.value }
            .clip(CircleShape)
            .background(colors.primary)
            .swayTapBubble(enabled = effectiveEnabled)
            .clickable(
                enabled = effectiveEnabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    if (effectiveEnabled) {
                        haptics.soft()
                        onClick()
                    }
                },
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isSaving) savingText else text,
            style = SwayTextStyles.labelLg.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onPrimary,
            maxLines = 1,
        )
    }
}
