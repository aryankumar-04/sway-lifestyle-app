package com.example

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.example.notifications.SwayAlarmScheduler
import com.example.ui.NotificationDeepLink
import com.example.ui.SwayApp
import com.example.ui.SwayViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private var lastAppliedDarkTheme: Boolean? = null
    @Volatile
    private var firstContentReady: Boolean = false
    private val deepLinkFlow = MutableStateFlow<NotificationDeepLink?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val type = intent?.getStringExtra(SwayAlarmScheduler.EXTRA_TARGET_TYPE) ?: return
        val id = intent.getLongExtra(SwayAlarmScheduler.EXTRA_TARGET_ID, -1L)
        deepLinkFlow.value = NotificationDeepLink(type = type, id = id)
        intent.removeExtra(SwayAlarmScheduler.EXTRA_TARGET_TYPE)
        intent.removeExtra(SwayAlarmScheduler.EXTRA_TARGET_ID)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        SwayAlarmScheduler.ensureChannels(this)
        handleDeepLinkIntent(intent)
        val viewModel = ViewModelProvider(this)[SwayViewModel::class.java]
        val splashStartMs = SystemClock.elapsedRealtime()
        splashScreen.setKeepOnScreenCondition {
            val elapsed = SystemClock.elapsedRealtime() - splashStartMs
            elapsed < SwayViewModel.STARTUP_TIMEOUT_MS &&
                !(viewModel.isStartupReady.value && firstContentReady)
        }
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            if (!areSystemAnimationsEnabled()) {
                splashScreenViewProvider.remove()
                return@setOnExitAnimationListener
            }
            val splashView = splashScreenViewProvider.view
            splashView.animate()
                .alpha(0f)
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setDuration(200L)
                .setInterpolator(PathInterpolator(0.4f, 0f, 0.2f, 1f))
                .withEndAction { splashScreenViewProvider.remove() }
                .start()
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        requestHighRefreshRateIfStuckAt60Hz()
        setContent {
            SwayApp(
                viewModel = viewModel,
                deepLinkFlow = deepLinkFlow,
                onDeepLinkHandled = { deepLinkFlow.value = null },
                onFirstContentReady = { firstContentReady = true },
                onDarkThemeChanged = { isDark ->
                    if (lastAppliedDarkTheme == isDark) return@SwayApp
                    lastAppliedDarkTheme = isDark
                    val charcoalBg = Color.parseColor("#121212")
                    window.setBackgroundDrawable(ColorDrawable(if (isDark) charcoalBg else Color.WHITE))
                    val statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(charcoalBg)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    val navBarStyle = if (isDark) {
                        SystemBarStyle.dark(charcoalBg)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = statusBarStyle, navigationBarStyle = navBarStyle)
                },
            )
        }
    }

    /**
     * Leaves the Android system in control of display refresh rate by default.
     * Only if the display is currently pinned at ~60Hz and offers a faster mode
     * at the exact same physical resolution do we request that preferred mode.
     */
    private fun requestHighRefreshRateIfStuckAt60Hz() {
        val displayManager = getSystemService(DisplayManager::class.java) ?: return
        val activeDisplay = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val currentMode = activeDisplay.mode ?: return
        if (currentMode.refreshRate > 61f) return

        val bestMode = activeDisplay.supportedModes
            .asSequence()
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight &&
                    it.refreshRate > currentMode.refreshRate + 1f
            }
            .maxByOrNull { it.refreshRate } ?: return

        val attrs = window.attributes
        if (attrs.preferredDisplayModeId != bestMode.modeId) {
            attrs.preferredDisplayModeId = bestMode.modeId
            window.attributes = attrs
        }
    }

    private fun areSystemAnimationsEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) != 0f
        }
    }
}

