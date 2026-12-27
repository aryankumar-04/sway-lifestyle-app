package com.example

import com.example.data.DateUtils
import com.example.data.FocusSessionEntity
import com.example.data.GoalPeriod
import com.example.data.SwayStats
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwayLogicUnitTest {

    @Test
    fun progressFraction_handlesZeroAndBounds() {
        assertEquals(0f, SwayStats.computeProgressFraction(0, 0), 0.001f)
        assertEquals(0.5f, SwayStats.computeProgressFraction(4, 8), 0.001f)
        assertEquals(1f, SwayStats.computeProgressFraction(12, 8), 0.001f)
        assertEquals(0f, SwayStats.computeProgressFraction(-2, 5), 0.001f)
    }

    @Test
    fun streak_countsConsecutiveDaysEndingTodayOrYesterday() {
        val today = DateUtils.startOfDayMillis()
        val days = setOf(
            today,
            DateUtils.addDays(today, -1),
            DateUtils.addDays(today, -2),
            DateUtils.addDays(today, -3),
        )
        assertEquals(4, SwayStats.computeStreakDays(days, today))

        // Streak survives if yesterday was completed even if nothing done today yet
        val endingYesterday = setOf(
            DateUtils.addDays(today, -1),
            DateUtils.addDays(today, -2),
        )
        assertEquals(2, SwayStats.computeStreakDays(endingYesterday, today))

        // Gap breaks streak
        val broken = setOf(DateUtils.addDays(today, -2), DateUtils.addDays(today, -3))
        assertEquals(0, SwayStats.computeStreakDays(broken, today))
    }

    @Test
    fun achievements_reflectEarlyBirdTaskMasterAndDeepFocus() {
        val today = DateUtils.startOfDayMillis()
        val earlyTask = TaskEntity(
            id = 1,
            title = "Morning prep",
            status = TaskStatus.DONE.key,
            completedAt = DateUtils.epochAtTime(today, 7, 15),
        )
        val lateTasks = (2..50).map { i ->
            TaskEntity(
                id = i.toLong(),
                title = "Task $i",
                status = TaskStatus.DONE.key,
                completedAt = DateUtils.epochAtTime(today, 14, 0),
            )
        }
        val state = SwayStats.computeAchievements(listOf(earlyTask) + lateTasks, totalFocusMinutes = 620)
        assertTrue(state.earlyBirdUnlocked)
        assertTrue(state.taskMasterUnlocked)
        assertTrue(state.deepFocusUnlocked)

        val locked = SwayStats.computeAchievements(lateTasks.take(5), totalFocusMinutes = 90)
        assertFalse(locked.earlyBirdUnlocked)
        assertFalse(locked.taskMasterUnlocked)
        assertFalse(locked.deepFocusUnlocked)
    }

    @Test
    fun focusBars_sumsPeriodMinutesCorrectly() {
        val today = DateUtils.startOfDayMillis()
        val sessions = listOf(
            FocusSessionEntity(dateMillis = today, durationMinutes = 45, createdAt = DateUtils.epochAtTime(today, 9, 0)),
            FocusSessionEntity(dateMillis = today, durationMinutes = 30, createdAt = DateUtils.epochAtTime(today, 15, 0)),
        )
        val (total, bars) = SwayStats.computeFocusBars(sessions, GoalPeriod.DAILY, today)
        assertEquals(75, total)
        assertEquals(7, bars.size)
    }

    @Test
    fun dateUtils_durationFormatting() {
        assertEquals("45m", DateUtils.formatDuration(45))
        assertEquals("2h", DateUtils.formatDuration(120))
        assertEquals("1h 30m", DateUtils.formatDuration(90))
    }
}
