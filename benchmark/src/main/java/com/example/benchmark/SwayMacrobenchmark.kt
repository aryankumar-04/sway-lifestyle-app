package com.example.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET_PACKAGE = "com.aistudio.sway.kvrxqp.perf"

@RunWith(AndroidJUnit4::class)
class SwayMacrobenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartupNoCompilation() = coldStartup(CompilationMode.None())

    @Test
    fun coldStartupPartial() = coldStartup(CompilationMode.Partial())

    private fun coldStartup(compilationMode: CompilationMode) {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = compilationMode,
            iterations = 5,
            startupMode = StartupMode.COLD,
        ) {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.res("nav_create")), 10_000)
            device.waitForIdle()
        }
    }

    @OptIn(ExperimentalMetricApi::class)
    @Test
    fun tabSwitchingAndScrollingNone() = tabSwitchingAndScrolling(CompilationMode.None())

    @OptIn(ExperimentalMetricApi::class)
    @Test
    fun tabSwitchingAndScrollingPartial() = tabSwitchingAndScrolling(CompilationMode.Partial())

    @OptIn(ExperimentalMetricApi::class)
    private fun tabSwitchingAndScrolling(compilationMode: CompilationMode) {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = compilationMode,
            iterations = 5,
            startupMode = StartupMode.WARM,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                device.wait(Until.hasObject(By.res("nav_create")), 10_000)
                // Always start from Create tab for consistent apples-to-apples measurements.
                device.findObject(By.res("nav_create"))?.click()
                device.waitForIdle()
            },
        ) {
            val w = device.displayWidth
            val h = device.displayHeight

            // Tap through all tabs (first visit / transition measurement)
            val tabs = listOf("nav_notes", "nav_goals", "nav_tasks", "nav_calendar", "nav_create")
            for (tabTag in tabs) {
                device.findObject(By.res(tabTag))?.click()
                device.waitForIdle()
                // Scroll down & back up slightly to capture frame timing on each tab
                device.swipe(w / 2, (h * 0.72f).toInt(), w / 2, (h * 0.28f).toInt(), 18)
                device.waitForIdle()
                device.swipe(w / 2, (h * 0.30f).toInt(), w / 2, (h * 0.74f).toInt(), 18)
                device.waitForIdle()
            }

            // Also swipe across pages horizontally via HorizontalPager
            repeat(3) {
                device.swipe((w * 0.85f).toInt(), h / 2, (w * 0.15f).toInt(), h / 2, 16)
                device.waitForIdle()
            }
            repeat(3) {
                device.swipe((w * 0.15f).toInt(), h / 2, (w * 0.85f).toInt(), h / 2, 16)
                device.waitForIdle()
            }
        }
    }

    @OptIn(ExperimentalMetricApi::class)
    @Test
    fun tabsOnlyFirstVisit() {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.None(),
            iterations = 5,
            startupMode = StartupMode.COLD,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                device.wait(Until.hasObject(By.res("nav_create")), 10_000)
                device.waitForIdle()
            },
        ) {
            val tabs = listOf("nav_notes", "nav_goals", "nav_tasks", "nav_calendar", "nav_create")
            for (tabTag in tabs) {
                device.findObject(By.res(tabTag))?.click()
                device.waitForIdle()
            }
            // Repeat once for visited tab timing
            for (tabTag in listOf("nav_notes", "nav_goals", "nav_tasks", "nav_calendar", "nav_create")) {
                device.findObject(By.res(tabTag))?.click()
                device.waitForIdle()
            }
        }
    }

    @OptIn(ExperimentalMetricApi::class)
    @Test
    fun scrollAllTabs() {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            iterations = 5,
            startupMode = StartupMode.WARM,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                device.wait(Until.hasObject(By.res("nav_create")), 10_000)
            },
        ) {
            val w = device.displayWidth
            val h = device.displayHeight
            val tabs = listOf("nav_create", "nav_notes", "nav_goals", "nav_tasks", "nav_calendar")
            for (tabTag in tabs) {
                device.findObject(By.res(tabTag))?.click()
                device.waitForIdle()
                // Fling down and back up twice
                repeat(2) {
                    device.swipe(w / 2, (h * 0.75f).toInt(), w / 2, (h * 0.25f).toInt(), 12)
                    device.waitForIdle()
                }
                repeat(2) {
                    device.swipe(w / 2, (h * 0.28f).toInt(), w / 2, (h * 0.78f).toInt(), 12)
                    device.waitForIdle()
                }
            }
        }
    }
}
