package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.FocusTimerStatus
import com.example.data.GoalEntity
import com.example.data.PersistedFocusTimerState
import com.example.data.SwayDefaults
import com.example.data.TaskEntity
import java.util.Calendar

object SwayReminderMath {

    /** Raw epoch ms for a date + timeOfDay - offsetMinutes, without past-filtering. */
    fun rawTriggerMillis(dateMillis: Long, timeMinutes: Int, offsetMinutes: Int): Long {
        val dayStart = DateUtils.startOfDayMillis(dateMillis)
        val dueEpoch = DateUtils.epochAtTime(dayStart, (timeMinutes / 60).coerceIn(0, 23), (timeMinutes % 60).coerceIn(0, 59))
        return dueEpoch - offsetMinutes * 60_000L
    }

    /** True if the given reminder offset on date+time is strictly in the past (not schedulable). */
    fun isPast(
        dateMillis: Long,
        timeMinutes: Int,
        offsetMinutes: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean = rawTriggerMillis(dateMillis, timeMinutes, offsetMinutes) <= nowMillis + 1_000L

    /** Computes the next epoch ms trigger for a task reminder, or null if off/invalid/in the past. */
    fun computeTaskTriggerMillis(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (task.isDone) return null
        val offsetMin = task.reminderOffsetMinutes ?: return null
        val dueDate = task.dueDateMillis ?: return null
        val timeMin = task.dueTimeMinutes ?: (9 * 60) // Default 9:00 AM if legacy task had date without time
        val trigger = rawTriggerMillis(dueDate, timeMin, offsetMin)
        return trigger.takeIf { it > nowMillis + 1_000L }
    }

    /** Computes the next epoch ms trigger for an event reminder, or null if off/in the past. */
    fun computeEventTriggerMillis(event: EventEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        val offsetMin = event.reminderOffsetMinutes ?: return null
        val trigger = rawTriggerMillis(event.dateMillis, event.startMinutes, offsetMin)
        return trigger.takeIf { it > nowMillis + 1_000L }
    }

    /** Computes the next upcoming epoch ms trigger for a goal reminder matching its active days. */
    fun computeNextGoalTriggerMillis(goal: GoalEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (!goal.isReminderEnabled) return null
        val timeMin = goal.reminderTimeMinutes ?: return null
        return computeNextGoalTimeTriggerMillis(
            timeMinutes = timeMin,
            activeDaysMask = goal.activeDaysMask,
            startDateMillis = goal.startDateMillis,
            endDateMillis = goal.endDateMillis,
            nowMillis = nowMillis,
        )
    }

    fun computeNextGoalTimeTriggerMillis(
        timeMinutes: Int,
        activeDaysMask: Int,
        startDateMillis: Long,
        endDateMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long? {
        val hour = (timeMinutes / 60).coerceIn(0, 23)
        val minute = (timeMinutes % 60).coerceIn(0, 59)
        val startBound = if (startDateMillis > 0L) DateUtils.startOfDayMillis(startDateMillis) else 0L
        val endBound = endDateMillis?.let { DateUtils.startOfDayMillis(it) }
        val today = DateUtils.startOfDayMillis(nowMillis)

        for (offset in 0..14) {
            val day = DateUtils.addDays(today, offset)
            if (startBound > 0L && day < startBound) continue
            if (endBound != null && day > endBound) return null
            if (!SwayDefaults.isDayActive(activeDaysMask, day)) continue
            val candidate = DateUtils.epochAtTime(day, hour, minute)
            if (candidate > nowMillis + 1_000L) {
                return candidate
            }
        }
        return null
    }
}

object SwayAlarmScheduler {

    const val CHANNEL_REMINDERS = "sway_reminders"
    const val CHANNEL_FOCUS_TIMER = "sway_focus_timer"
    const val CHANNEL_FOCUS_ALERT = "sway_focus_alert"

    const val ACTION_REMINDER_FIRE = "com.aistudio.sway.ACTION_REMINDER_FIRE"
    const val ACTION_TIMER_FINISH = "com.aistudio.sway.ACTION_TIMER_FINISH"
    const val ACTION_TIMER_PAUSE = "com.aistudio.sway.ACTION_TIMER_PAUSE"
    const val ACTION_TIMER_RESUME = "com.aistudio.sway.ACTION_TIMER_RESUME"
    const val ACTION_TIMER_STOP = "com.aistudio.sway.ACTION_TIMER_STOP"

    const val EXTRA_TARGET_TYPE = "sway_target_type"
    const val EXTRA_TARGET_ID = "sway_target_id"
    const val EXTRA_TITLE = "sway_title"
    const val EXTRA_BODY = "sway_body"

    const val TARGET_TASK = "task"
    const val TARGET_EVENT = "event"
    const val TARGET_GOAL = "goal"
    const val TARGET_FOCUS = "focus"

    private const val FOCUS_RUNNING_NOTIFICATION_ID = 900_001
    private const val FOCUS_FINISHED_NOTIFICATION_ID = 900_002
    private const val FOCUS_ALARM_REQUEST_CODE = 900_010

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Task, event, and goal reminders"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FOCUS_TIMER,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Ongoing focus session countdown"
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FOCUS_ALERT,
                "Focus Timer Complete",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when a focus session finishes"
            },
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    private fun requestCodeFor(type: String, id: Long): Int {
        val bucket = when (type) {
            TARGET_TASK -> 100_000
            TARGET_EVENT -> 300_000
            TARGET_GOAL -> 500_000
            else -> 700_000
        }
        return bucket + (id.coerceAtLeast(0L) % 199_999L).toInt()
    }

    private fun scheduleAlarm(
        context: Context,
        triggerAtMillis: Long,
        requestCode: Int,
        pendingIntent: PendingIntent,
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        try {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            // Fallback gracefully if system revokes exact alarm permission mid-flight.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun reminderPendingIntent(
        context: Context,
        type: String,
        id: Long,
        title: String,
        body: String,
    ): PendingIntent {
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply {
            action = ACTION_REMINDER_FIRE
            putExtra(EXTRA_TARGET_TYPE, type)
            putExtra(EXTRA_TARGET_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(type, id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun scheduleTaskReminder(context: Context, task: TaskEntity) {
        ensureChannels(context)
        val trigger = SwayReminderMath.computeTaskTriggerMillis(task)
        if (trigger == null) {
            cancelTaskReminder(context, task.id)
            return
        }
        val body = task.description.ifBlank { "Task reminder" }.take(120)
        val pi = reminderPendingIntent(context, TARGET_TASK, task.id, task.title, body)
        scheduleAlarm(context, trigger, requestCodeFor(TARGET_TASK, task.id), pi)
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply { action = ACTION_REMINDER_FIRE }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeFor(TARGET_TASK, taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    fun scheduleEventReminder(context: Context, event: EventEntity) {
        ensureChannels(context)
        val trigger = SwayReminderMath.computeEventTriggerMillis(event)
        if (trigger == null) {
            cancelEventReminder(context, event.id)
            return
        }
        val body = event.notes.ifBlank { "Upcoming event" }.take(120)
        val pi = reminderPendingIntent(context, TARGET_EVENT, event.id, event.title, body)
        scheduleAlarm(context, trigger, requestCodeFor(TARGET_EVENT, event.id), pi)
    }

    fun cancelEventReminder(context: Context, eventId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply { action = ACTION_REMINDER_FIRE }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeFor(TARGET_EVENT, eventId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    fun scheduleGoalReminder(context: Context, goal: GoalEntity) {
        ensureChannels(context)
        val trigger = SwayReminderMath.computeNextGoalTriggerMillis(goal)
        if (trigger == null) {
            cancelGoalReminder(context, goal.id)
            return
        }
        val body = goal.description.ifBlank { "Time to check in on your ${goal.goalType.label.lowercase()} goal" }.take(120)
        val pi = reminderPendingIntent(context, TARGET_GOAL, goal.id, goal.title, body)
        scheduleAlarm(context, trigger, requestCodeFor(TARGET_GOAL, goal.id), pi)
    }

    fun cancelGoalReminder(context: Context, goalId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply { action = ACTION_REMINDER_FIRE }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeFor(TARGET_GOAL, goalId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    fun cancelAllReminders(
        context: Context,
        tasks: List<TaskEntity>,
        events: List<EventEntity>,
        goals: List<GoalEntity>,
    ) {
        tasks.forEach { cancelTaskReminder(context, it.id) }
        events.forEach { cancelEventReminder(context, it.id) }
        goals.forEach { cancelGoalReminder(context, it.id) }
        cancelFocusTimerAlarmAndNotification(context)
    }

    fun rescheduleAll(
        context: Context,
        tasks: List<TaskEntity>,
        events: List<EventEntity>,
        goals: List<GoalEntity>,
        timerState: PersistedFocusTimerState,
    ) {
        ensureChannels(context)
        tasks.forEach { scheduleTaskReminder(context, it) }
        events.forEach { scheduleEventReminder(context, it) }
        goals.forEach { scheduleGoalReminder(context, it) }
        syncFocusTimerAlarmAndNotification(context, timerState)
    }

    fun deepLinkPendingIntent(context: Context, type: String, id: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TYPE, type)
            putExtra(EXTRA_TARGET_ID, id)
        }
        return PendingIntent.getActivity(
            context,
            requestCodeFor(type, id) + 17,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showReminderNotification(
        context: Context,
        type: String,
        id: Long,
        title: String,
        body: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_sway)
            .setColor(ContextCompat.getColor(context, R.color.sway_notification_purple))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(deepLinkPendingIntent(context, type, id))
            .build()
        NotificationManagerCompat.from(context).notify(requestCodeFor(type, id), notification)
    }

    private fun timerFinishPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply {
            action = ACTION_TIMER_FINISH
        }
        return PendingIntent.getBroadcast(
            context,
            FOCUS_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun timerActionIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun syncFocusTimerAlarmAndNotification(context: Context, state: PersistedFocusTimerState) {
        ensureChannels(context)
        val am = context.getSystemService(AlarmManager::class.java)
        val nm = NotificationManagerCompat.from(context)

        when (state.status) {
            FocusTimerStatus.IDLE -> {
                cancelFocusTimerAlarmAndNotification(context)
            }
            FocusTimerStatus.RUNNING -> {
                val endMs = state.endEpochMillis()
                val now = System.currentTimeMillis()
                if (endMs > now) {
                    scheduleAlarm(context, endMs, FOCUS_ALARM_REQUEST_CODE, timerFinishPendingIntent(context))
                    if (hasNotificationPermission(context)) {
                        val notif = NotificationCompat.Builder(context, CHANNEL_FOCUS_TIMER)
                            .setSmallIcon(R.drawable.ic_stat_sway)
                            .setColor(ContextCompat.getColor(context, R.color.sway_notification_purple))
                            .setContentTitle("Focus Timer running")
                            .setContentText("Tap to open Sway")
                            .setOngoing(true)
                            .setOnlyAlertOnce(true)
                            .setWhen(endMs)
                            .setUsesChronometer(true)
                            .setChronometerCountDown(true)
                            .setShowWhen(true)
                            .setContentIntent(deepLinkPendingIntent(context, TARGET_FOCUS, 0L))
                            .addAction(0, "Pause", timerActionIntent(context, ACTION_TIMER_PAUSE, FOCUS_ALARM_REQUEST_CODE + 1))
                            .addAction(0, "Stop", timerActionIntent(context, ACTION_TIMER_STOP, FOCUS_ALARM_REQUEST_CODE + 2))
                            .build()
                        nm.notify(FOCUS_RUNNING_NOTIFICATION_ID, notif)
                    }
                }
            }
            FocusTimerStatus.PAUSED -> {
                am?.cancel(timerFinishPendingIntent(context))
                if (hasNotificationPermission(context)) {
                    val rem = state.pausedRemainingSeconds.coerceAtLeast(0)
                    val formatted = String.format(java.util.Locale.US, "%02d:%02d left", rem / 60, rem % 60)
                    val notif = NotificationCompat.Builder(context, CHANNEL_FOCUS_TIMER)
                        .setSmallIcon(R.drawable.ic_stat_sway)
                        .setColor(ContextCompat.getColor(context, R.color.sway_notification_purple))
                        .setContentTitle("Focus Timer paused")
                        .setContentText(formatted)
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .setContentIntent(deepLinkPendingIntent(context, TARGET_FOCUS, 0L))
                        .addAction(0, "Resume", timerActionIntent(context, ACTION_TIMER_RESUME, FOCUS_ALARM_REQUEST_CODE + 3))
                        .addAction(0, "Stop", timerActionIntent(context, ACTION_TIMER_STOP, FOCUS_ALARM_REQUEST_CODE + 2))
                        .build()
                    nm.notify(FOCUS_RUNNING_NOTIFICATION_ID, notif)
                }
            }
        }
    }

    fun cancelFocusTimerAlarmAndNotification(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, SwayAlarmReceiver::class.java).apply { action = ACTION_TIMER_FINISH }
        val pi = PendingIntent.getBroadcast(
            context,
            FOCUS_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am?.cancel(pi)
            pi.cancel()
        }
        NotificationManagerCompat.from(context).cancel(FOCUS_RUNNING_NOTIFICATION_ID)
    }

    fun showFocusFinishedNotification(context: Context, minutes: Int) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val text = "Completed ${DateUtils.formatDuration(minutes)} focus session."
        val notif = NotificationCompat.Builder(context, CHANNEL_FOCUS_ALERT)
            .setSmallIcon(R.drawable.ic_stat_sway)
            .setColor(ContextCompat.getColor(context, R.color.sway_notification_purple))
            .setContentTitle("Focus session complete")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(deepLinkPendingIntent(context, TARGET_FOCUS, 0L))
            .build()
        NotificationManagerCompat.from(context).notify(FOCUS_FINISHED_NOTIFICATION_ID, notif)
    }
}
