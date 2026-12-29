package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class AchievementState(
    val earlyBirdUnlocked: Boolean,
    val taskMasterUnlocked: Boolean,
    val deepFocusUnlocked: Boolean,
    val completedTaskCount: Int,
    val totalFocusMinutes: Int,
    val earlyBirdTaskCount: Int = 0,
    val earlyBirdDaysCount: Int = earlyBirdTaskCount,
    val goalTargetsReachedCount: Int = completedTaskCount,
) {
    fun toPersisted(): PersistedAchievements = PersistedAchievements(
        earlyBirdUnlocked = earlyBirdUnlocked,
        taskMasterUnlocked = taskMasterUnlocked,
        deepFocusUnlocked = deepFocusUnlocked,
    )
}

@Immutable
data class DayBucket(
    val label: String,
    val count: Int,
    val colorKey: String,
    val totalCount: Int = 0,
)

@Immutable
data class TasksWeekDayProgress(
    val label: String,
    val done: Int,
    val total: Int,
    val isToday: Boolean,
)

@Immutable
data class TasksWeeklyProgress(
    val weekStartMillis: Long,
    val weekEndMillis: Long,
    val dateRangeLabel: String,
    val totalDone: Int,
    val totalTasks: Int,
    val days: List<TasksWeekDayProgress>,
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

@Immutable
data class GoalProgressSummary(
    val goal: GoalEntity,
    val currentValue: Double,
    val targetValue: Double,
    val progressFraction: Float,
    val progressPercent: Int,
    val isComplete: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val periodLogs: List<GoalLogEntity>,
    val allLogs: List<GoalLogEntity>,
    val milestones: List<GoalMilestoneEntity>,
    val isVisibleInPeriod: Boolean,
)

/**
 * Pure statistical and business-logic calculations for Sway.
 * Kept free of Android UI dependencies for fast JVM unit testing.
 */
object SwayStats {

    const val EARLY_BIRD_DAYS_THRESHOLD = 5
    const val TASK_MASTER_THRESHOLD = 20
    const val DEEP_FOCUS_THRESHOLD_MINUTES = 600 // 10 hours

    fun computeProgressFraction(completed: Int, total: Int): Float {
        if (total <= 0) return 0f
        return (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    fun computeProgressFraction(completed: Double, total: Double): Float {
        if (total <= 0.0) return 0f
        return (completed / total).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Goal-only active days set across logged goal progress, completed milestones, and saved focus sessions.
     * Tasks do NOT affect Goals streaks.
     */
    fun goalActivityDayStarts(
        goalLogs: List<GoalLogEntity>,
        goalMilestones: List<GoalMilestoneEntity>,
        focusSessions: List<FocusSessionEntity>,
    ): Set<Long> {
        val days = mutableSetOf<Long>()
        goalLogs.forEach { log ->
            if (log.amount > 0.0) {
                days.add(DateUtils.startOfDayMillis(log.dateMillis))
            }
        }
        goalMilestones.forEach { m ->
            if (m.isDone && m.completedAt != null) {
                days.add(DateUtils.startOfDayMillis(m.completedAt))
            }
        }
        focusSessions.forEach { session ->
            if (session.durationMinutes > 0) {
                days.add(DateUtils.startOfDayMillis(session.dateMillis))
            }
        }
        return days
    }

    /** Returns whether [goal] is scheduled/active on [dayStartMillis]. */
    fun isGoalActiveOnDay(goal: GoalEntity, dayStartMillis: Long): Boolean {
        val startRef = if (goal.startDateMillis > 0L) goal.startDateMillis else goal.createdAt
        val startDay = DateUtils.startOfDayMillis(startRef)
        if (dayStartMillis < startDay) return false
        val endDay = goal.endDateMillis?.let { DateUtils.startOfDayMillis(it) }
        if (endDay != null && dayStartMillis > endDay) return false
        val cleanMask = goal.activeDaysMask and ALL_DAYS_MASK
        if (cleanMask == 0) return false
        return SwayDefaults.isDayActive(cleanMask, dayStartMillis)
    }

    /**
     * Whether [goal] counts as completed on [dayStartMillis]:
     * - Daily goals: log sum on that day meets target (or yes/no >= 1)
     * - Other goals (Weekly / Monthly / One-time / Project): any progress or milestone logged that day
     */
    fun isGoalCompletedOnDay(
        goal: GoalEntity,
        logsForGoal: List<GoalLogEntity>,
        milestonesForGoal: List<GoalMilestoneEntity>,
        dayStartMillis: Long,
    ): Boolean {
        return when {
            goal.goalType == GoalType.PROJECT -> {
                val hasMilestoneDoneToday = milestonesForGoal.any { m ->
                    m.isDone && m.completedAt != null && DateUtils.startOfDayMillis(m.completedAt) == dayStartMillis
                }
                val hasLogToday = logsForGoal.any { log ->
                    log.amount > 0.0 && DateUtils.startOfDayMillis(log.dateMillis) == dayStartMillis
                }
                hasMilestoneDoneToday || hasLogToday
            }
            goal.goalPeriod == GoalPeriod.DAILY -> {
                val target = if (goal.goalType == GoalType.HABIT && goal.isYesNo) 1.0 else goal.effectiveTarget
                val sumToday = logsForGoal
                    .filter { DateUtils.startOfDayMillis(it.dateMillis) == dayStartMillis }
                    .sumOf { it.amount }
                sumToday >= target
            }
            else -> logsForGoal.any { log ->
                log.amount > 0.0 && DateUtils.startOfDayMillis(log.dateMillis) == dayStartMillis
            }
        }
    }

    /**
     * Goal streak: consecutive days with progress or focus logged.
     * Days with NO active goal do not break it. Today does not break it until it ends.
     */
    fun computeGoalBasedStreakDays(
        activityDays: Set<Long>,
        goals: List<GoalEntity>,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
    ): Int {
        if (activityDays.isEmpty()) return 0
        val earliestActivity = activityDays.minOrNull() ?: return 0
        var streak = 0
        var cursor = todayStartMillis
        while (cursor >= earliestActivity) {
            when {
                activityDays.contains(cursor) -> streak++
                cursor == todayStartMillis -> Unit // Today doesn't break the streak until it ends.
                goals.none { isGoalActiveOnDay(it, cursor) } -> Unit // Days with no active goal don't break it.
                else -> break
            }
            cursor = DateUtils.addDays(cursor, -1)
        }
        return streak
    }

    /**
     * Unified active days set across completed tasks, logged goals, and saved focus sessions.
     */
    fun activeDayStarts(
        tasks: List<TaskEntity>,
        goalLogs: List<GoalLogEntity> = emptyList(),
        focusSessions: List<FocusSessionEntity> = emptyList(),
    ): Set<Long> {
        val days = mutableSetOf<Long>()
        tasks.forEach { task ->
            if (task.isDone && task.completedAt != null) {
                days.add(DateUtils.startOfDayMillis(task.completedAt))
            }
        }
        goalLogs.forEach { log ->
            if (log.amount > 0.0) {
                days.add(DateUtils.startOfDayMillis(log.dateMillis))
            }
        }
        focusSessions.forEach { session ->
            if (session.durationMinutes > 0) {
                days.add(DateUtils.startOfDayMillis(session.dateMillis))
            }
        }
        return days
    }

    fun completedDayStarts(tasks: List<TaskEntity>): Set<Long> =
        activeDayStarts(tasks = tasks)

    /**
     * Streak = consecutive days ending today (or yesterday if nothing done yet today).
     * Today does not break the streak until it ends.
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

    /**
     * Computes current & best streak for a single goal, ignoring rest days (days not in [activeDaysMask]).
     */
    fun computeGoalStreaks(
        loggedDays: Set<Long>,
        activeDaysMask: Int,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
    ): Pair<Int, Int> {
        if (loggedDays.isEmpty()) return 0 to 0
        val safeMask = if (activeDaysMask and ALL_DAYS_MASK == 0) ALL_DAYS_MASK else activeDaysMask
        val earliestDay = loggedDays.minOrNull() ?: return 0 to 0

        // Current streak: walk backwards from today (skipping rest days; today doesn't break until day ends).
        var current = 0
        var cursor = todayStartMillis
        var checkedToday = false
        while (cursor >= earliestDay) {
            val isActiveDay = SwayDefaults.isDayActive(safeMask, cursor)
            val hasLog = loggedDays.contains(cursor)
            if (hasLog) {
                current++
            } else if (!checkedToday && cursor == todayStartMillis) {
                // Today doesn't break the streak until it ends.
            } else if (isActiveDay) {
                break
            }
            checkedToday = true
            cursor = DateUtils.addDays(cursor, -1)
        }

        // Best streak: walk forward from earliest logged day to today.
        var best = current
        var running = 0
        var scan = earliestDay
        while (scan <= todayStartMillis) {
            val isActiveDay = SwayDefaults.isDayActive(safeMask, scan)
            if (loggedDays.contains(scan)) {
                running++
                if (running > best) best = running
            } else if (isActiveDay && scan != todayStartMillis) {
                running = 0
            }
            scan = DateUtils.addDays(scan, 1)
        }
        return current to best
    }

    /** Window [startInclusive, endExclusive) for a goal's period. */
    fun goalPeriodWindow(
        period: GoalPeriod,
        todayStartMillis: Long,
        weekStartDay: WeekStartDay,
    ): Pair<Long, Long>? = when (period) {
        GoalPeriod.DAILY -> todayStartMillis to DateUtils.addDays(todayStartMillis, 1)
        GoalPeriod.WEEKLY -> {
            val start = DateUtils.startOfWeek(todayStartMillis, weekStartDay)
            start to DateUtils.addDays(start, 7)
        }
        GoalPeriod.MONTHLY -> {
            val start = DateUtils.startOfMonth(todayStartMillis)
            val nextMonth = java.util.Calendar.getInstance().apply {
                timeInMillis = start
                add(java.util.Calendar.MONTH, 1)
            }.timeInMillis
            start to DateUtils.startOfDayMillis(nextMonth)
        }
        GoalPeriod.ONE_TIME -> null
    }

    fun computeGoalSummary(
        goal: GoalEntity,
        logsForGoal: List<GoalLogEntity>,
        milestonesForGoal: List<GoalMilestoneEntity>,
        selectedFilterPeriod: GoalPeriod,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    ): GoalProgressSummary {
        val sortedLogs = logsForGoal.sortedWith(compareByDescending<GoalLogEntity> { it.dateMillis }.thenByDescending { it.createdAt })
        val sortedMilestones = milestonesForGoal.sortedWith(compareBy<GoalMilestoneEntity> { it.sortOrder }.thenBy { it.id })

        val window = goalPeriodWindow(goal.goalPeriod, todayStartMillis, weekStartDay)
        val periodLogs = if (window == null) {
            sortedLogs
        } else {
            sortedLogs.filter { it.dateMillis in window.first until window.second }
        }

        val currentValue: Double
        val targetValue: Double
        val isComplete: Boolean

        if (goal.goalType == GoalType.PROJECT) {
            val done = sortedMilestones.count { it.isDone }
            val total = sortedMilestones.size
            currentValue = done.toDouble()
            targetValue = total.toDouble().coerceAtLeast(1.0)
            isComplete = total > 0 && done >= total
        } else if (goal.goalType == GoalType.HABIT && goal.isYesNo) {
            val sum = periodLogs.sumOf { it.amount }
            currentValue = if (sum >= 1.0) 1.0 else 0.0
            targetValue = 1.0
            isComplete = currentValue >= 1.0
        } else {
            currentValue = periodLogs.sumOf { it.amount }
            targetValue = goal.effectiveTarget
            isComplete = currentValue >= targetValue
        }

        val fraction = computeProgressFraction(currentValue, targetValue)
        val pct = (fraction * 100f).toInt().coerceIn(0, 100)

        val loggedDays = buildSet {
            sortedLogs.forEach { if (it.amount > 0.0) add(DateUtils.startOfDayMillis(it.dateMillis)) }
            sortedMilestones.forEach { m ->
                if (m.isDone && m.completedAt != null) add(DateUtils.startOfDayMillis(m.completedAt))
            }
        }
        val (curStreak, bestStreak) = computeGoalStreaks(loggedDays, goal.activeDaysMask, todayStartMillis)

        // Project and One-time goals show in all three period tabs (Daily / Weekly / Monthly).
        // Periodic goals match the selected tab.
        val isVisibleInPeriod = when {
            goal.goalType == GoalType.PROJECT -> true
            goal.goalPeriod == GoalPeriod.ONE_TIME -> true
            else -> goal.goalPeriod == selectedFilterPeriod
        }

        return GoalProgressSummary(
            goal = goal,
            currentValue = currentValue,
            targetValue = targetValue,
            progressFraction = fraction,
            progressPercent = pct,
            isComplete = isComplete,
            currentStreak = curStreak,
            bestStreak = bestStreak,
            periodLogs = periodLogs,
            allLogs = sortedLogs,
            milestones = sortedMilestones,
            isVisibleInPeriod = isVisibleInPeriod,
        )
    }

    /** Returns (goalsCompletedCount, totalGoalsInTab, averagePercent). */
    fun computeGoalsTabSummary(summaries: List<GoalProgressSummary>): Triple<Int, Int, Int> {
        if (summaries.isEmpty()) return Triple(0, 0, 0)
        val completed = summaries.count { it.isComplete }
        val avg = summaries.map { it.progressPercent }.average().toInt().coerceIn(0, 100)
        return Triple(completed, summaries.size, avg)
    }

    /** Returns 7 booleans ordered by [weekStartDay] indicating whether each day in the current week was active. */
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

    /**
     * Goals-only achievements:
     * - Early Bird: progress logged before 9 AM on 5 distinct days
     * - Task Master: goal targets reached 20 times (once per goal per period)
     * - Deep Focus: 600 focus minutes (10 hours)
     * Unlocked badges stay unlocked forever via [persisted].
     */
    fun computeGoalAchievements(
        goals: List<GoalEntity>,
        goalLogs: List<GoalLogEntity>,
        goalMilestones: List<GoalMilestoneEntity>,
        totalFocusMinutes: Int,
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
        persisted: PersistedAchievements = PersistedAchievements(),
    ): AchievementState {
        val earlyBirdDays = mutableSetOf<Long>()
        goalLogs.forEach { log ->
            if (log.amount > 0.0 && DateUtils.hourOfDay(log.createdAt) < 9) {
                earlyBirdDays.add(DateUtils.startOfDayMillis(log.dateMillis))
            }
        }
        goalMilestones.forEach { m ->
            if (m.isDone && m.completedAt != null && DateUtils.hourOfDay(m.completedAt) < 9) {
                earlyBirdDays.add(DateUtils.startOfDayMillis(m.completedAt))
            }
        }

        val logsByGoal = goalLogs.groupBy { it.goalId }
        val msByGoal = goalMilestones.groupBy { it.goalId }
        var targetsReached = 0
        goals.forEach { goal ->
            val gLogs = logsByGoal[goal.id].orEmpty().filter { it.amount > 0.0 }
            val gMs = msByGoal[goal.id].orEmpty()
            val target = if (goal.goalType == GoalType.HABIT && goal.isYesNo) 1.0 else goal.effectiveTarget
            when {
                goal.goalType == GoalType.PROJECT -> {
                    if (gMs.isNotEmpty() && gMs.all { it.isDone }) targetsReached++
                }
                goal.goalPeriod == GoalPeriod.DAILY -> {
                    val byDay = gLogs.groupBy { DateUtils.startOfDayMillis(it.dateMillis) }
                    targetsReached += byDay.count { (_, list) -> list.sumOf { it.amount } >= target }
                }
                goal.goalPeriod == GoalPeriod.WEEKLY -> {
                    val byWeek = gLogs.groupBy { DateUtils.startOfWeek(it.dateMillis, weekStartDay) }
                    targetsReached += byWeek.count { (_, list) -> list.sumOf { it.amount } >= target }
                }
                goal.goalPeriod == GoalPeriod.MONTHLY -> {
                    val byMonth = gLogs.groupBy { DateUtils.startOfMonth(it.dateMillis) }
                    targetsReached += byMonth.count { (_, list) -> list.sumOf { it.amount } >= target }
                }
                goal.goalPeriod == GoalPeriod.ONE_TIME -> {
                    if (gLogs.sumOf { it.amount } >= target) targetsReached++
                }
            }
        }

        val earlyCount = earlyBirdDays.size
        return AchievementState(
            earlyBirdUnlocked = persisted.earlyBirdUnlocked || earlyCount >= EARLY_BIRD_DAYS_THRESHOLD,
            taskMasterUnlocked = persisted.taskMasterUnlocked || targetsReached >= TASK_MASTER_THRESHOLD,
            deepFocusUnlocked = persisted.deepFocusUnlocked || totalFocusMinutes >= DEEP_FOCUS_THRESHOLD_MINUTES,
            completedTaskCount = targetsReached,
            totalFocusMinutes = totalFocusMinutes,
            earlyBirdTaskCount = earlyCount,
            earlyBirdDaysCount = earlyCount,
            goalTargetsReachedCount = targetsReached,
        )
    }

    /**
     * Daily Activity stats computed ONLY from Goals and logged progress:
     * - For [selectedDateMillis]: Total = goals active that day; Completed = Daily goals meeting target
     *   + other goals with progress logged that day.
     * - Weekday buckets for the week containing [selectedDateMillis] use the exact same per-day rule.
     */
    fun computeGoalDailyActivityStats(
        goals: List<GoalEntity>,
        goalLogs: List<GoalLogEntity>,
        goalMilestones: List<GoalMilestoneEntity>,
        selectedDateMillis: Long,
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    ): Triple<Int, Int, List<DayBucket>> {
        val selectedDay = DateUtils.startOfDayMillis(selectedDateMillis)
        val logsByGoal = goalLogs.groupBy { it.goalId }
        val msByGoal = goalMilestones.groupBy { it.goalId }

        fun countsForDay(dayStart: Long): Pair<Int, Int> {
            val active = goals.filter { isGoalActiveOnDay(it, dayStart) }
            val completed = active.count { g ->
                isGoalCompletedOnDay(g, logsByGoal[g.id].orEmpty(), msByGoal[g.id].orEmpty(), dayStart)
            }
            return completed to active.size
        }

        val (selectedDone, selectedTotal) = countsForDay(selectedDay)
        val weekStart = DateUtils.startOfWeek(selectedDay, weekStartDay)
        val dayNames = DateUtils.weekDayShortNames(weekStartDay)
        val dayColors = listOf("pink", "blue", "yellow", "lavender", "pink", "blue", "yellow")
        val buckets = dayNames.mapIndexed { idx, name ->
            val dayMillis = DateUtils.addDays(weekStart, idx)
            val (done, total) = countsForDay(dayMillis)
            DayBucket(label = name, count = done, colorKey = dayColors[idx], totalCount = total)
        }
        return Triple(selectedDone, selectedTotal, buckets)
    }

    /**
     * Computes Tasks Weekly Progress for a specific week offset (0 = current week, -1 = last week, etc.).
     * For each day:
     * - total = tasks due that day (no due date -> created that day)
     * - done = completed ones among those tasks
     */
    fun computeTasksWeeklyProgress(
        tasks: List<TaskEntity>,
        weekOffset: Int,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    ): TasksWeeklyProgress {
        val baseWeekStart = DateUtils.startOfWeek(todayStartMillis, weekStartDay)
        val weekStart = DateUtils.addDays(baseWeekStart, weekOffset * 7)
        val weekEnd = DateUtils.addDays(weekStart, 6)
        val labels = DateUtils.weekDayLetters(weekStartDay)
        val totals = IntArray(7)
        val dones = IntArray(7)

        val weekEndExclusive = DateUtils.addDays(weekStart, 7)
        tasks.forEach { task ->
            val assignedDay = DateUtils.startOfDayMillis(task.dueDateMillis ?: task.createdAt)
            if (assignedDay in weekStart until weekEndExclusive) {
                val idx = DateUtils.dayOfWeekIndex(assignedDay, weekStartDay)
                totals[idx]++
                if (task.isDone) dones[idx]++
            }
        }

        val days = labels.mapIndexed { idx, label ->
            val dayMillis = DateUtils.addDays(weekStart, idx)
            TasksWeekDayProgress(
                label = label,
                done = dones[idx],
                total = totals[idx],
                isToday = dayMillis == todayStartMillis,
            )
        }
        val rangeLabel = "${DateUtils.formatShortDate(weekStart)} – ${DateUtils.formatShortDate(weekEnd)}"
        return TasksWeeklyProgress(
            weekStartMillis = weekStart,
            weekEndMillis = weekEnd,
            dateRangeLabel = rangeLabel,
            totalDone = dones.sum(),
            totalTasks = totals.sum(),
            days = days,
        )
    }

    /**
     * Keeps existing Sway v1.0.1 achievement rules (kept for compatibility with existing tests):
     * - Early Bird: at least 1 task completed before 8 AM
     * - Task Master: 50 tasks completed
     * - Deep Focus: 600 focus minutes (10 hours)
     * Unlocked badges stay unlocked via [persisted].
     */
    fun computeAchievements(
        tasks: List<TaskEntity>,
        totalFocusMinutes: Int,
        persisted: PersistedAchievements = PersistedAchievements(),
    ): AchievementState {
        val doneTasks = tasks.filter { it.isDone }
        val earlyBirdCount = doneTasks.count { task ->
            val completedAt = task.completedAt ?: return@count false
            DateUtils.hourOfDay(completedAt) < 8
        }
        return AchievementState(
            earlyBirdUnlocked = persisted.earlyBirdUnlocked || earlyBirdCount >= 1,
            taskMasterUnlocked = persisted.taskMasterUnlocked || doneTasks.size >= TASK_MASTER_THRESHOLD,
            deepFocusUnlocked = persisted.deepFocusUnlocked || totalFocusMinutes >= DEEP_FOCUS_THRESHOLD_MINUTES,
            completedTaskCount = doneTasks.size,
            totalFocusMinutes = totalFocusMinutes,
            earlyBirdTaskCount = earlyBirdCount,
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
            GoalPeriod.WEEKLY, GoalPeriod.ONE_TIME -> {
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

    /** Computes period-filtered task completed/total counts and day buckets for the Goals Daily Activity card. */
    fun computePeriodTaskStats(
        tasks: List<TaskEntity>,
        period: GoalPeriod,
        todayStartMillis: Long = DateUtils.startOfDayMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.SUNDAY,
    ): Triple<Int, Int, List<DayBucket>> {
        val windowStart = when (period) {
            GoalPeriod.DAILY -> todayStartMillis
            GoalPeriod.WEEKLY, GoalPeriod.ONE_TIME -> DateUtils.startOfWeek(todayStartMillis, weekStartDay)
            GoalPeriod.MONTHLY -> DateUtils.startOfMonth(todayStartMillis)
        }
        val windowEnd = when (period) {
            GoalPeriod.DAILY -> DateUtils.addDays(todayStartMillis, 1)
            GoalPeriod.WEEKLY, GoalPeriod.ONE_TIME -> DateUtils.addDays(windowStart, 7)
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

    /** Multi-word case-insensitive AND matcher returning whether all words exist in [haystack]. */
    fun matchesAllTokens(tokens: List<String>, haystack: String): Boolean {
        if (tokens.isEmpty()) return true
        val lower = haystack.lowercase()
        return tokens.all { lower.contains(it) }
    }

    fun tokenizeQuery(query: String): List<String> =
        query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** Scores title match above body/metadata match (lower is better rank). */
    fun titleMatchRank(tokens: List<String>, title: String): Int {
        if (tokens.isEmpty()) return 0
        val lowerTitle = title.lowercase()
        return when {
            lowerTitle.startsWith(tokens.joinToString(" ")) -> 0
            tokens.all { lowerTitle.contains(it) } -> 1
            tokens.any { lowerTitle.contains(it) } -> 2
            else -> 3
        }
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
