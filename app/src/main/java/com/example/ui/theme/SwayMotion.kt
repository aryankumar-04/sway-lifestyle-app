package com.example.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset

/**
 * Single source of truth for Sway's motion choreography.
 *
 * Guidelines:
 * - Screen changes: 250–350 ms (default 280 ms).
 * - Small state changes: 150–200 ms (default 175 ms).
 * - Press scale: 0.96 (0.92 for add buttons / FABs), spring back with very small overshoot.
 * - All animations are interruptible and immediately snap when system "Remove animations" is on.
 */
object SwayMotion {
    // Durations (ms)
    const val SCREEN_TRANSITION_MS = 280
    const val TAB_TRANSITION_MS = 260
    const val SETTINGS_TRANSITION_MS = 300
    const val STATE_TRANSITION_MS = 175
    const val PILL_TRANSITION_MS = 180
    const val FAB_ROTATE_MS = 220
    const val TAP_BUBBLE_MS = 320
    const val CHECK_TICK_MS = 180
    const val STRIKE_MS = 160
    const val QUOTE_FADE_MS = 280
    const val PROGRESS_ANIM_MS = 280
    const val SEARCH_DEBOUNCE_MS = 200L
    const val NAV_THROTTLE_MS = 350L

    // Press scale targets
    const val PRESS_SCALE_DEFAULT = 0.96f
    const val PRESS_SCALE_FAB = 0.92f

    // Shared easing curves
    val FluidEaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val StandardEasing = FastOutSlowInEasing

    fun <T> fadeSpec(
        reduceMotion: Boolean,
        durationMs: Int = SCREEN_TRANSITION_MS,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = FluidEaseOut)

    fun <T> stateSpec(
        reduceMotion: Boolean,
        durationMs: Int = STATE_TRANSITION_MS,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = StandardEasing)

    /** Press-back spring with a very small, calm overshoot. */
    fun pressScaleSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessHigh,
            )
        }

    /** Fast leading edge for the bottom-bar liquid bubble. */
    fun liquidLeadSpring(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMedium,
            )
        }

    /** Slightly softer trailing edge that stretches and catches up behind the front edge. */
    fun liquidTrailSpring(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow,
            )
        }

    fun pillSpring(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        }

    fun screenScaleSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            tween(durationMillis = SCREEN_TRANSITION_MS, easing = FluidEaseOut)
        }

    fun screenOffsetSpec(reduceMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        if (reduceMotion) {
            snap()
        } else {
            tween(durationMillis = SCREEN_TRANSITION_MS, easing = FluidEaseOut)
        }

    /** Smooth list placement spec for add/delete/reorder/sort animations. */
    fun listPlacementSpec(reduceMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.88f,
                stiffness = Spring.StiffnessMediumLow,
            )
        }

    fun barProgressSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        }

    fun fabRotationSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium,
            )
        }

    /** One gentle pop spring for a newly unlocked achievement badge. */
    fun badgePopSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.55f,
                stiffness = Spring.StiffnessMedium,
            )
        }
}

/**
 * Lightweight throttle guard that blocks accidental double navigation or double sheet launches
 * within [minIntervalMs].
 */
class NavClickGuard(private val minIntervalMs: Long = SwayMotion.NAV_THROTTLE_MS) {
    private var lastClickElapsedMs: Long = 0L

    fun allow(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickElapsedMs < minIntervalMs) {
            return false
        }
        lastClickElapsedMs = now
        return true
    }

    fun run(action: () -> Unit) {
        if (allow()) action()
    }
}

@Composable
fun rememberNavClickGuard(minIntervalMs: Long = SwayMotion.NAV_THROTTLE_MS): NavClickGuard {
    return remember(minIntervalMs) { NavClickGuard(minIntervalMs) }
}
