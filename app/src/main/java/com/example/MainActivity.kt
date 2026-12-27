package com.example

import android.animation.ValueAnimator
import android.graphics.Color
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
import com.example.ui.SwayApp
import com.example.ui.SwayViewModel

class MainActivity : ComponentActivity() {
    private var lastAppliedDarkTheme: Boolean? = null
    @Volatile
    private var firstContentReady: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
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
                onFirstContentReady = { firstContentReady = true },
                onDarkThemeChanged = { isDark ->
                    if (lastAppliedDarkTheme == isDark) return@SwayApp
                    lastAppliedDarkTheme = isDark
                    val statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    val navBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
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

