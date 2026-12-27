package com.example

import com.example.data.DateUtils
import com.example.data.FocusSessionEntity
import com.example.data.GoalPeriod
import com.example.data.SwayStats
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.TimeFormatMode
import com.example.data.WeekStartDay
import com.example.data.computeProfileInitials
import java.util.Calendar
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

    @Test
    fun weekStartDay_shiftsWeekWindowIndicesAndLabels() {
        // Pick Sunday 2026-12-27
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 27, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sunday = DateUtils.startOfDayMillis(cal.timeInMillis)
        val monday = DateUtils.addDays(sunday, -6)

        assertEquals(sunday, DateUtils.startOfWeek(sunday, WeekStartDay.SUNDAY))
        assertEquals(monday, DateUtils.startOfWeek(sunday, WeekStartDay.MONDAY))

        assertEquals(0, DateUtils.dayOfWeekIndex(sunday, WeekStartDay.SUNDAY))
        assertEquals(6, DateUtils.dayOfWeekIndex(sunday, WeekStartDay.MONDAY))

        assertEquals("Sun", DateUtils.weekDayShortNames(WeekStartDay.SUNDAY).first())
        assertEquals("Mon", DateUtils.weekDayShortNames(WeekStartDay.MONDAY).first())
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), DateUtils.weekDayLetters(WeekStartDay.SUNDAY))
        assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), DateUtils.weekDayLetters(WeekStartDay.MONDAY))
    }

    @Test
    fun timeFormatMode_resolvesAndFormats12hAnd24h() {
        assertTrue(TimeFormatMode.H24.resolveIs24Hour(systemIs24Hour = false))
        assertFalse(TimeFormatMode.H12.resolveIs24Hour(systemIs24Hour = true))
        assertTrue(TimeFormatMode.SYSTEM.resolveIs24Hour(systemIs24Hour = true))
        assertFalse(TimeFormatMode.SYSTEM.resolveIs24Hour(systemIs24Hour = false))

        assertEquals("14:05", DateUtils.formatMinutesOfDay(is24Hour = true, minutesOfDay = 14 * 60 + 5))
        assertEquals("2:05 PM", DateUtils.formatMinutesOfDay(is24Hour = false, minutesOfDay = 14 * 60 + 5))
        assertEquals("00:30" to "24H", DateUtils.formatMinutesCompactParts(is24Hour = true, minutesOfDay = 30))
        assertEquals("12:30" to "AM", DateUtils.formatMinutesCompactParts(is24Hour = false, minutesOfDay = 30))
    }

    @Test
    fun profileInitials_formatsCommonNames() {
        assertEquals("JS", computeProfileInitials("J.Snow"))
        assertEquals("AG", computeProfileInitials("Aryan Gupta"))
        assertEquals("SW", computeProfileInitials("Sway"))
        assertEquals("S", computeProfileInitials("   "))
    }
}
