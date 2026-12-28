package com.example.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TARGET_PACKAGE = "com.aistudio.sway.kvrxqp.perf"

/**
 * Generates a real Baseline Profile on a connected physical device (API 33+ requires no root).
 * Exercises startup, all 5 tabs (tap, swipe, full scroll), Settings, search, editors, and sheets.
 * Does NOT clear app data so the user's imported backup in Sway Test is preserved.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generate() {
        baselineProfileRule.collect(
            packageName = TARGET_PACKAGE,
            maxIterations = 5,
            stableIterations = 2,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()

            // Handle onboarding if this fresh run lands there; otherwise proceed directly on Home
            if (device.wait(Until.hasObject(By.res("onboarding_name_input")), 2_000)) {
                val input = device.findObject(By.res("onboarding_name_input"))
                input?.text = "Aryan"
                device.pressBack()
                device.waitForIdle()
                device.findObject(By.res("onboarding_submit_button"))?.click()
                device.wait(Until.hasObject(By.res("nav_create")), 10_000)
            } else {
                device.wait(Until.hasObject(By.res("nav_create")), 10_000)
            }

            val w = device.displayWidth
            val h = device.displayHeight

            // 1. Tap every tab and perform full vertical scrolls
            val tabs = listOf("nav_create", "nav_notes", "nav_goals", "nav_tasks", "nav_calendar")
            for (tabTag in tabs) {
                device.findObject(By.res(tabTag))?.click()
                device.waitForIdle()
                repeat(3) {
                    device.swipe(w / 2, (h * 0.78f).toInt(), w / 2, (h * 0.22f).toInt(), 14)
                    device.waitForIdle()
                }
                repeat(3) {
                    device.swipe(w / 2, (h * 0.25f).toInt(), w / 2, (h * 0.78f).toInt(), 14)
                    device.waitForIdle()
                }
            }

            // 2. Swipe horizontally across all tabs
            device.findObject(By.res("nav_create"))?.click()
            device.waitForIdle()
            repeat(4) {
                device.swipe((w * 0.88f).toInt(), h / 2, (w * 0.12f).toInt(), h / 2, 16)
                device.waitForIdle()
            }
            repeat(4) {
                device.swipe((w * 0.12f).toInt(), h / 2, (w * 0.88f).toInt(), h / 2, 16)
                device.waitForIdle()
            }

            // 3. Quick Create sheet (tap Create while already on Create)
            device.findObject(By.res("nav_create"))?.click()
            device.waitForIdle()
            if (device.wait(Until.hasObject(By.res("quick_create_note")), 2_000)) {
                device.pressBack()
                device.waitForIdle()
            }

            // 4. Open Search overlay, type, then go back
            device.findObject(By.res("create_search_button"))?.click()
            if (device.wait(Until.hasObject(By.res("global_search_input")), 3_000)) {
                device.findObject(By.res("global_search_input"))?.text = "note"
                Thread.sleep(450)
                device.waitForIdle()
                device.pressBack()
                device.waitForIdle()
                if (device.hasObject(By.res("global_search_input"))) {
                    device.pressBack()
                    device.waitForIdle()
                }
            }

            // 5. Open Settings full-screen, scroll it, then go back
            device.findObject(By.res("profile_avatar_button"))?.click()
            Thread.sleep(400)
            device.waitForIdle()
            device.swipe(w / 2, (h * 0.78f).toInt(), w / 2, (h * 0.25f).toInt(), 16)
            device.waitForIdle()
            device.swipe(w / 2, (h * 0.25f).toInt(), w / 2, (h * 0.78f).toInt(), 16)
            device.waitForIdle()
            device.pressBack()
            device.waitForIdle()

            // 6. Open Note Editor via hero tile, then close without saving
            device.findObject(By.res("hero_new_note"))?.click()
            if (device.wait(Until.hasObject(By.res("editor_back")), 3_000)) {
                device.findObject(By.res("editor_back"))?.click()
                device.waitForIdle()
            }

            // 7. Open Task Editor via hero tile, then close
            device.findObject(By.res("hero_new_task"))?.click()
            if (device.wait(Until.hasObject(By.res("editor_back")), 3_000)) {
                device.findObject(By.res("editor_back"))?.click()
                device.waitForIdle()
            }

            // 8. Open Sort Options sheet on Notes tab
            device.findObject(By.res("nav_notes"))?.click()
            device.waitForIdle()
            device.findObject(By.res("notes_more_button"))?.click()
            Thread.sleep(300)
            device.pressBack()
            device.waitForIdle()

            // 9. Open Focus Time sheet on Goals tab
            device.findObject(By.res("nav_goals"))?.click()
            device.waitForIdle()
            device.swipe(w / 2, (h * 0.78f).toInt(), w / 2, (h * 0.28f).toInt(), 14)
            device.waitForIdle()
            device.findObject(By.res("focus_time_card"))?.click()
            Thread.sleep(300)
            device.pressBack()
            device.waitForIdle()

            // 10. Open Event editor from Calendar tab FAB
            device.findObject(By.res("nav_calendar"))?.click()
            device.waitForIdle()
            device.findObject(By.res("screen_fab"))?.click()
            if (device.wait(Until.hasObject(By.res("editor_back")), 3_000)) {
                device.findObject(By.res("editor_back"))?.click()
                device.waitForIdle()
            }
        }
    }
}
