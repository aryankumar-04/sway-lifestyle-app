package com.example.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AvatarImageStore
import com.example.data.SwayDatabase
import com.example.data.SwayPreferences
import com.example.data.SwayRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SwayBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isExactAlarmStateChanged =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            !isExactAlarmStateChanged
        ) {
            return
        }

        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SwayRepository(
                    dao = SwayDatabase.getInstance(appContext).swayDao(),
                    preferences = SwayPreferences(appContext),
                    avatarStore = AvatarImageStore(appContext),
                )
                SwayAlarmScheduler.rescheduleAll(
                    context = appContext,
                    tasks = repo.getAllTasksNow(),
                    events = repo.getAllEventsNow(),
                    goals = repo.getAllGoalsNow(),
                    timerState = repo.currentFocusTimerNow(),
                )
            } finally {
                pending.finish()
            }
        }
    }
}
