package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

enum class SwayHapticLevel {
    SOFT,
    MEDIUM,
    HARD,
}

/**
 * Single haptic feedback helper respecting:
 * - User's "Haptics" switch in Settings > Preferences
 * - Android system haptic feedback setting
 * - API-level safe View.performHapticFeedback constants
 * - Deduplication guard so one action never emits two haptics
 */
class SwayHaptics(
    private val view: View?,
    private val enabledProvider: () -> Boolean,
) {
    private var lastFireElapsedMs = 0L

    fun soft() = fire(SwayHapticLevel.SOFT)
    fun medium() = fire(SwayHapticLevel.MEDIUM)
    fun hard() = fire(SwayHapticLevel.HARD)

    fun fire(level: SwayHapticLevel) {
        val targetView = view ?: return
        if (!enabledProvider()) return
        if (!isSystemHapticEnabled(targetView.context)) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastFireElapsedMs < DEDUPE_WINDOW_MS) return
        lastFireElapsedMs = now

        val constant = when (level) {
            SwayHapticLevel.SOFT -> when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 ->
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                else -> HapticFeedbackConstants.CLOCK_TICK
            }
            SwayHapticLevel.MEDIUM -> when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                    HapticFeedbackConstants.CONTEXT_CLICK
                else -> HapticFeedbackConstants.VIRTUAL_KEY
            }
            SwayHapticLevel.HARD -> when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                    HapticFeedbackConstants.REJECT
                else -> HapticFeedbackConstants.LONG_PRESS
            }
        }
        // Intentionally omit FLAG_IGNORE_GLOBAL_SETTING so system haptic setting is strictly respected.
        targetView.performHapticFeedback(constant)
    }

    private fun isSystemHapticEnabled(context: Context): Boolean {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1,
            ) != 0
        } catch (_: Exception) {
            true
        }
    }

    companion object {
        private const val DEDUPE_WINDOW_MS = 60L
    }
}

val LocalSwayHaptics = staticCompositionLocalOf {
    SwayHaptics(view = null, enabledProvider = { false })
}

@Composable
fun rememberSwayHaptics(hapticsEnabled: Boolean): SwayHaptics {
    val view = LocalView.current
    val enabledRef = androidx.compose.runtime.rememberUpdatedState(hapticsEnabled)
    return remember(view) {
        SwayHaptics(view = view, enabledProvider = { enabledRef.value })
    }
}
