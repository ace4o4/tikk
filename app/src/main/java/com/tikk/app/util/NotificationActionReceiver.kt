package com.tikk.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.tikk.app.TikkApplication
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class NotificationActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DONE = "com.tikk.app.ACTION_TASK_DONE"
        const val ACTION_SNOOZE = "com.tikk.app.ACTION_TASK_SNOOZE"
        const val ACTION_MOVE_TOMORROW = "com.tikk.app.ACTION_MOVE_TOMORROW"
        const val ACTION_MOVE_MISSED = "com.tikk.app.ACTION_MOVE_MISSED"
        const val ACTION_MARK_ALL_TODAY_DONE = "com.tikk.app.ACTION_MARK_ALL_TODAY_DONE"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_NOTIF_ID = "notif_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as? TikkApplication ?: run {
            pending.finish()
            return
        }
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        if (notifId != -1) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = app.container.repository
                when (intent.action) {
                    ACTION_DONE -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        if (taskId != -1L) {
                            repo.toggleTaskDone(taskId, true)
                            ReminderScheduler.cancel(context, taskId)
                        }
                    }
                    ACTION_SNOOZE -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        val task = if (taskId != -1L) repo.getTaskById(taskId) else null
                        if (task != null) {
                            val snoozed = System.currentTimeMillis() + 3_600_000L
                            repo.updateTask(task.copy(reminderAt = snoozed))
                            ReminderScheduler.schedule(context, task.id, task.title, snoozed)
                        }
                    }
                    ACTION_MOVE_TOMORROW -> {
                        repo.moveRemainingTodayToTomorrow(LocalDate.now())
                    }
                    ACTION_MOVE_MISSED -> {
                        val today = LocalDate.now()
                        val pastDates = (1L..14L).map { today.minusDays(it) }
                        repo.moveAllTasksToToday(pastDates, today)
                    }
                    ACTION_MARK_ALL_TODAY_DONE -> {
                        val today = LocalDate.now()
                        val all = repo.getAllTasksWithSubtasks()
                        val openToday = all.filter {
                            !it.task.isDone && (it.task.dueDate == today ||
                                (it.task.dueDate == null && it.task.listId == com.tikk.app.data.db.TikkDatabase.TODAY_LIST_ID))
                        }
                        openToday.forEach { item ->
                            repo.toggleTaskDone(item.task.id, true)
                            ReminderScheduler.cancel(context, item.task.id)
                        }
                    }
                }
                TikkWidgetUpdater.requestUpdate(context)
            } finally {
                pending.finish()
            }
        }
    }
}

