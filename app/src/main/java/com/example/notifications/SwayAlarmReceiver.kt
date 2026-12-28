package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AvatarImageStore
import com.example.data.FocusTimerStatus
import com.example.data.PersistedFocusTimerState
import com.example.data.SwayDatabase
import com.example.data.SwayPreferences
import com.example.data.SwayRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SwayAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext

        when (action) {
            SwayAlarmScheduler.ACTION_REMINDER_FIRE -> {
                val type = intent.getStringExtra(SwayAlarmScheduler.EXTRA_TARGET_TYPE) ?: return
                val id = intent.getLongExtra(SwayAlarmScheduler.EXTRA_TARGET_ID, -1L)
                val title = intent.getStringExtra(SwayAlarmScheduler.EXTRA_TITLE) ?: "Sway Reminder"
                val body = intent.getStringExtra(SwayAlarmScheduler.EXTRA_BODY) ?: "Open Sway to view details"

                SwayAlarmScheduler.showReminderNotification(appContext, type, id, title, body)

                if (type == SwayAlarmScheduler.TARGET_GOAL && id > 0L) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val repo = buildRepo(appContext)
                            val goal = repo.getAllGoalsNow().firstOrNull { it.id == id }
                            if (goal != null && goal.isReminderEnabled) {
                                SwayAlarmScheduler.scheduleGoalReminder(appContext, goal)
                            }
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            SwayAlarmScheduler.ACTION_TIMER_FINISH -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = buildRepo(appContext)
                        val timer = repo.currentFocusTimerNow()
                        if (timer.status == FocusTimerStatus.RUNNING) {
                            val minutes = (timer.totalDurationSeconds / 60).coerceAtLeast(1)
                            repo.logFocusMinutes(
                                minutes = minutes,
                                linkedGoalId = timer.linkedGoalId,
                                note = "Focus timer",
                            )
                            val idle = PersistedFocusTimerState(status = FocusTimerStatus.IDLE)
                            repo.saveFocusTimer(idle)
                            SwayAlarmScheduler.cancelFocusTimerAlarmAndNotification(appContext)
                            SwayAlarmScheduler.showFocusFinishedNotification(appContext, minutes)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }

            SwayAlarmScheduler.ACTION_TIMER_PAUSE -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = buildRepo(appContext)
                        val timer = repo.currentFocusTimerNow()
                        if (timer.status == FocusTimerStatus.RUNNING) {
                            val remaining = timer.remainingSeconds()
                            val paused = timer.copy(
                                status = FocusTimerStatus.PAUSED,
                                pausedRemainingSeconds = remaining,
                                startedAtMillis = 0L,
                            )
                            repo.saveFocusTimer(paused)
                            SwayAlarmScheduler.syncFocusTimerAlarmAndNotification(appContext, paused)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }

            SwayAlarmScheduler.ACTION_TIMER_RESUME -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = buildRepo(appContext)
                        val timer = repo.currentFocusTimerNow()
                        if (timer.status == FocusTimerStatus.PAUSED && timer.pausedRemainingSeconds > 0) {
                            val running = timer.copy(
                                status = FocusTimerStatus.RUNNING,
                                startedAtMillis = System.currentTimeMillis(),
                            )
                            repo.saveFocusTimer(running)
                            SwayAlarmScheduler.syncFocusTimerAlarmAndNotification(appContext, running)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }

            SwayAlarmScheduler.ACTION_TIMER_STOP -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = buildRepo(appContext)
                        val idle = PersistedFocusTimerState(status = FocusTimerStatus.IDLE)
                        repo.saveFocusTimer(idle)
                        SwayAlarmScheduler.cancelFocusTimerAlarmAndNotification(appContext)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun buildRepo(context: Context): SwayRepository = SwayRepository(
        dao = SwayDatabase.getInstance(context).swayDao(),
        preferences = SwayPreferences(context),
        avatarStore = AvatarImageStore(context),
    )
}
