package com.tikk.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tikk.app.TikkApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? TikkApplication ?: run {
            pendingResult.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val tasks = app.container.repository.getPendingReminders(now)
                tasks.forEach { task ->
                    task.reminderAt?.let { time ->
                        ReminderScheduler.schedule(context, task.id, task.title, time)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

