package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.theme.GradPink
import com.example.ui.theme.GradPurple
import com.example.ui.theme.GradYellow
import com.example.ui.theme.SwayMotion
import com.example.ui.theme.SwayTheme
import kotlin.math.hypot
import kotlinx.coroutines.launch

/**
 * Draws a soft accent-gradient radial bubble expanding from the exact touch point
 * and fading out cleanly inside the draw phase (120 Hz, zero relayout).
 *
 * Apply to nav icons, add buttons, primary buttons, and chips. Cards should scale only.
 */
fun Modifier.swayTapBubble(
    enabled: Boolean = true,
    bubbleColors: List<Color> = listOf(
        GradPurple.copy(alpha = 0.42f),
        GradPink.copy(alpha = 0.28f),
        GradYellow.copy(alpha = 0.14f),
        Color.Transparent,
    ),
): Modifier = composed {
    val reduceMotion = SwayTheme.reduceMotion
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(1f) }
    var origin by remember { mutableStateOf(Offset.Unspecified) }

    this
        .pointerInput(enabled, reduceMotion) {
            if (!enabled || reduceMotion) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                origin = down.position
                scope.launch {
                    progress.snapTo(0f)
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = SwayMotion.TAP_BUBBLE_MS,
                            easing = SwayMotion.FluidEaseOut,
                        ),
                    )
                }
            }
        }
        .drawWithContent {
            drawContent()
            val p = progress.value
            val pt = origin
            if (enabled && !reduceMotion && pt != Offset.Unspecified && p < 0.999f) {
                val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 0.72f
                val radius = (maxRadius * (0.18f + 0.82f * p)).coerceAtLeast(1f)
                val alphaFactor = (1f - p) * (1f - p * 0.35f)
                val brush = Brush.radialGradient(
                    colors = bubbleColors.map { c -> c.copy(alpha = c.alpha * alphaFactor) },
                    center = pt,
                    radius = radius,
                )
                drawCircle(
                    brush = brush,
                    radius = radius,
                    center = pt,
                )
            }
        }
}
