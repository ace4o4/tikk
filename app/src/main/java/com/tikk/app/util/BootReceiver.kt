package com.tikk.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tikk.app.TikkApplication
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED
        if (!supported) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? TikkApplication ?: run {
            pendingResult.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DailyNotificationWorker.schedule(context)
                MidnightRolloverWorker.scheduleDaily(context)
                if (action == Intent.ACTION_DATE_CHANGED ||
                    action == Intent.ACTION_TIME_CHANGED ||
                    action == Intent.ACTION_TIMEZONE_CHANGED
                ) {
                    app.container.todayProvider.refresh(action)
                    val settings = app.container.userPreferences.settings.first()
                    app.container.repository.performDayRollover(
                        clock = app.container.clock,
                        carryOverEnabled = settings.carryOverUnfinishedTasks
                    )
                }
                val now = System.currentTimeMillis()
                val tasks = app.container.repository.getPendingReminders(now)
                tasks.forEach { task ->
                    task.reminderAt?.let { time ->
                        ReminderScheduler.schedule(context, task.id, task.title, time)
                    }
                }
                TikkWidgetUpdater.requestUpdate(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
