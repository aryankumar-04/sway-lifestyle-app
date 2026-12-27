package com.example.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Shared motion tokens and navigation click throttling for Sway.
 * All animations target GPU-friendly properties (translation, scale, rotation, alpha)
 * using 200-300ms transitions or interruptible springs while honoring reduce-motion.
 */
object SwayMotion {
    const val TAB_TRANSITION_MS = 220
    const val SETTINGS_TRANSITION_MS = 300
    const val PILL_TRANSITION_MS = 220
    const val FAB_ROTATE_MS = 220
    const val PROGRESS_ANIM_MS = 280
    const val SEARCH_DEBOUNCE_MS = 300L
    const val NAV_THROTTLE_MS = 350L

    fun <T> fadeSpec(reduceMotion: Boolean, durationMs: Int = TAB_TRANSITION_MS): FiniteAnimationSpec<T> {
        return if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
    }

    fun pressScaleSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> {
        return if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh,
            )
        }
    }

    fun pillSpring(reduceMotion: Boolean): FiniteAnimationSpec<Float> {
        return if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        }
    }

    fun barProgressSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> {
        return if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        }
    }

    fun fabRotationSpec(reduceMotion: Boolean): FiniteAnimationSpec<Float> {
        return if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        }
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
