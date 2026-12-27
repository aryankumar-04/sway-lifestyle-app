package com.example.data

import androidx.compose.runtime.Immutable

enum class GoalPeriod(val label: String) {
    WEEKLY("Weekly"),
    DAILY("Daily"),
    MONTHLY("Monthly"),
}

@Immutable
data class AchievementState(
    val earlyBirdUnlocked: Boolean,
    val taskMasterUnlocked: Boolean,
    val deepFocusUnlocked: Boolean,
    val completedTaskCount: Int,
    val totalFocusMinutes: Int,
)

@Immutable
data class DayBucket(
    val label: String,
    val count: Int,
    val colorKey: String,
)

@Immutable
data class ActivityEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val type: ActivityType,
    val entityId: Long,
    val colorKey: String,
)

enum class ActivityType { NOTE, TASK, EVENT }

/**
 * Pure statistical and business-logic calculations for Sway.
 * Kept free of Android UI dependencies for fast JVM unit testing.
 */
object SwayStats {

    const val TASK_MASTER_THRESHOLD = 50
    const val DEEP_FOCUS_THRESHOLD_MINUTES = 600 // 10 hours

    fun computeProgressFraction(completed: Int, total: Int): Float {
        if (total <= 0) return 0f
        return (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Streak = consecutive days ending today (or yesterday if nothing done yet today)
     * with at least 1 completed task.
     */
    fun computeStreakDays(
        completedDayStarts: Set<Long>,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
    ): Int {
        if (completedDayStarts.isEmpty()) return 0
        val start = when {
            completedDayStarts.contains(todayStartMillis) -> todayStartMillis
            completedDayStarts.contains(DateUtils.addDays(todayStartMillis, -1)) ->
                DateUtils.addDays(todayStartMillis, -1)
            else -> return 0
        }
        var streak = 0
        var cursor = start
        while (completedDayStarts.contains(cursor)) {
            streak++
            cursor = DateUtils.addDays(cursor, -1)
        }
        return streak
    }

    /** Returns 7 booleans ordered by [weekStartDay] indicating whether each day in the current week had a completed task. */
    fun computeWeekStreakChecks(
        completedDayStarts: Set<Long>,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
    ): List<Boolean> {
        val weekStart = DateUtils.startOfWeek(todayStartMillis, weekStartDay)
        return (0..6).map { offset ->
            completedDayStarts.contains(DateUtils.addDays(weekStart, offset))
        }
    }

    fun completedDayStarts(tasks: List<TaskEntity>): Set<Long> =
        tasks.asSequence()
            .filter { it.isDone && it.completedAt != null }
            .map { DateUtils.startOfDayMillis(it.completedAt!!) }
            .toSet()

    fun computeAchievements(
        tasks: List<TaskEntity>,
        totalFocusMinutes: Int,
    ): AchievementState {
        val doneTasks = tasks.filter { it.isDone }
        val earlyBird = doneTasks.any { task ->
            val completedAt = task.completedAt ?: return@any false
            DateUtils.hourOfDay(completedAt) < 8
        }
        return AchievementState(
            earlyBirdUnlocked = earlyBird,
            taskMasterUnlocked = doneTasks.size >= TASK_MASTER_THRESHOLD,
            deepFocusUnlocked = totalFocusMinutes >= DEEP_FOCUS_THRESHOLD_MINUTES,
            completedTaskCount = doneTasks.size,
            totalFocusMinutes = totalFocusMinutes,
        )
    }

    /** Completed task counts grouped by [weekStartDay] within the current week. */
    fun computeWeeklyBarCounts(
        tasks: List<TaskEntity>,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
    ): List<Pair<String, Int>> {
        val weekStart = DateUtils.startOfWeek(todayStartMillis, weekStartDay)
        val weekEnd = DateUtils.addDays(weekStart, 7)
        val labels = DateUtils.weekDayLetters(weekStartDay)
        val counts = IntArray(7)
        tasks.forEach { task ->
            if (task.isDone && task.completedAt != null) {
                val day = DateUtils.startOfDayMillis(task.completedAt)
                if (day >= weekStart && day < weekEnd) {
                    val idx = DateUtils.dayOfWeekIndex(day, weekStartDay)
                    counts[idx]++
                }
            }
        }
        return labels.mapIndexed { idx, label -> label to counts[idx] }
    }

    /** Focus duration bars for the current week, today's blocks, or current month depending on period. */
    fun computeFocusBars(
        sessions: List<FocusSessionEntity>,
        period: GoalPeriod,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
    ): Pair<Int, List<Pair<String, Float>>> {
        return when (period) {
            GoalPeriod.DAILY -> {
                val todaySessions = sessions.filter { DateUtils.startOfDayMillis(it.dateMillis) == todayStartMillis }
                val total = todaySessions.sumOf { it.durationMinutes }
                val buckets = IntArray(7)
                todaySessions.forEach { s ->
                    val hour = DateUtils.hourOfDay(s.createdAt)
                    val idx = (hour / 3).coerceIn(0, 6)
                    buckets[idx] += s.durationMinutes
                }
                val labels = listOf("6a", "9a", "12p", "3p", "6p", "9p", "12a")
                val max = (buckets.maxOrNull() ?: 0).coerceAtLeast(30)
                total to labels.mapIndexed { idx, l -> l to (buckets[idx].toFloat() / max.toFloat()) }
            }
            GoalPeriod.WEEKLY -> {
                val weekStart = DateUtils.startOfWeek(todayStartMillis, weekStartDay)
                val weekEnd = DateUtils.addDays(weekStart, 7)
                val labels = DateUtils.weekDayLetters(weekStartDay)
                val buckets = IntArray(7)
                var total = 0
                sessions.forEach { s ->
                    val day = DateUtils.startOfDayMillis(s.dateMillis)
                    if (day >= weekStart && day < weekEnd) {
                        val idx = DateUtils.dayOfWeekIndex(day, weekStartDay)
                        buckets[idx] += s.durationMinutes
                        total += s.durationMinutes
                    }
                }
                val max = (buckets.maxOrNull() ?: 0).coerceAtLeast(60)
                total to labels.mapIndexed { idx, l -> l to (buckets[idx].toFloat() / max.toFloat()) }
            }
            GoalPeriod.MONTHLY -> {
                val monthStart = DateUtils.startOfMonth(todayStartMillis)
                val buckets = IntArray(4)
                var total = 0
                sessions.forEach { s ->
                    val day = DateUtils.startOfDayMillis(s.dateMillis)
                    if (day >= monthStart) {
                        val dom = DateUtils.dayOfMonth(day)
                        val idx = ((dom - 1) / 7).coerceIn(0, 3)
                        buckets[idx] += s.durationMinutes
                        total += s.durationMinutes
                    }
                }
                val labels = listOf("W1", "W2", "W3", "W4")
                val max = (buckets.maxOrNull() ?: 0).coerceAtLeast(120)
                total to labels.mapIndexed { idx, l -> l to (buckets[idx].toFloat() / max.toFloat()) }
            }
        }
    }

    /** Computes period-filtered task completed/total counts and day buckets for the Goals screen. */
    fun computePeriodTaskStats(
        tasks: List<TaskEntity>,
        period: GoalPeriod,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
    ): Triple<Int, Int, List<DayBucket>> {
        val windowStart = when (period) {
            GoalPeriod.DAILY -> todayStartMillis
            GoalPeriod.WEEKLY -> DateUtils.startOfWeek(todayStartMillis, weekStartDay)
            GoalPeriod.MONTHLY -> DateUtils.startOfMonth(todayStartMillis)
        }
        val windowEnd = when (period) {
            GoalPeriod.DAILY -> DateUtils.addDays(todayStartMillis, 1)
            GoalPeriod.WEEKLY -> DateUtils.addDays(windowStart, 7)
            GoalPeriod.MONTHLY -> DateUtils.addDays(todayStartMillis, 1)
        }

        val relevant = tasks.filter { t ->
            val ref = t.dueDateMillis?.let { DateUtils.startOfDayMillis(it) }
                ?: t.completedAt?.let { DateUtils.startOfDayMillis(it) }
                ?: DateUtils.startOfDayMillis(t.createdAt)
            ref in windowStart until windowEnd
        }

        val completed = relevant.count { it.isDone }
        val total = relevant.size
        val dayNames = DateUtils.weekDayShortNames(weekStartDay)
        val dayColors = listOf("pink", "blue", "yellow", "lavender", "pink", "blue", "yellow")
        val buckets = IntArray(7)

        relevant.filter { it.isDone }.forEach { t ->
            val ref = t.completedAt ?: t.dueDateMillis ?: t.updatedAt
            val idx = DateUtils.dayOfWeekIndex(ref, weekStartDay)
            buckets[idx]++
        }

        val bucketList = dayNames.mapIndexed { idx, name ->
            DayBucket(label = name, count = buckets[idx], colorKey = dayColors[idx])
        }
        return Triple(completed, total, bucketList)
    }

    fun buildRecentActivity(
        notes: List<NoteEntity>,
        tasks: List<TaskEntity>,
        events: List<EventEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<ActivityEntry> {
        val items = mutableListOf<ActivityEntry>()
        notes.forEach { n ->
            items.add(
                ActivityEntry(
                    id = "note_${n.id}",
                    title = n.title,
                    subtitle = "Edited ${DateUtils.formatRelativeTime(n.updatedAt, nowMillis)}",
                    timestamp = n.updatedAt,
                    type = ActivityType.NOTE,
                    entityId = n.id,
                    colorKey = n.colorKey,
                ),
            )
        }
        tasks.forEach { t ->
            val verb = if (t.isDone) "Completed" else "Updated"
            items.add(
                ActivityEntry(
                    id = "task_${t.id}",
                    title = t.title,
                    subtitle = "$verb ${DateUtils.formatRelativeTime(t.updatedAt, nowMillis)}",
                    timestamp = t.updatedAt,
                    type = ActivityType.TASK,
                    entityId = t.id,
                    colorKey = t.colorKey,
                ),
            )
        }
        events.filter { !it.isBreak }.forEach { e ->
            items.add(
                ActivityEntry(
                    id = "event_${e.id}",
                    title = e.title,
                    subtitle = "Scheduled ${DateUtils.formatShortDate(e.dateMillis)}",
                    timestamp = e.updatedAt,
                    type = ActivityType.EVENT,
                    entityId = e.id,
                    colorKey = e.colorKey,
                ),
            )
        }
        return items.sortedByDescending { it.timestamp }
    }
}
