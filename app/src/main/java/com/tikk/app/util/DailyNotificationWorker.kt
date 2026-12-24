package com.tikk.app.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tikk.app.MainActivity
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.ui.mascot.BloopMood
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class DailyNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!NotificationManagerHelper.hasNotificationPermission(context)) return Result.success()

        val app = context as? TikkApplication ?: return Result.success()
        val settings = app.container.userPreferences.settings.first().notifications
        val repo = app.container.repository
        val allTasks = repo.getAllTasksWithSubtasks()
        val today = LocalDate.now()
        val nowTime = LocalTime.now()

        val todayTasks = allTasks.filter {
            it.task.dueDate == today || (it.task.dueDate == null && it.task.listId == TikkDatabase.TODAY_LIST_ID)
        }
        val openToday = todayTasks.filter { !it.task.isDone }
        val doneToday = todayTasks.count { it.task.isDone }

        NotificationManagerHelper.dismissIrrelevantNudges(context, openToday.size, doneToday)

        if (NotificationManagerHelper.isQuietHours()) return Result.success()

        NotificationManagerHelper.ensureAllChannels(context)
        val nm = NotificationManagerCompat.from(context)
        val timeout3h = 3L * 3_600_000L

        // 1. Morning plan (8:00-10:00 AM)
        if (settings.morningPlanEnabled && nowTime.hour in 8..9 && openToday.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "morning")
        ) {
            val openIntent = PendingIntent.getActivity(
                context, 2001, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationManagerHelper.buildCustomNotification(
                context, NotificationChannels.MORNING_PLAN, BloopMood.Waking,
                "Morning plan", "${openToday.size} tasks today. Let's go.",
                doneToday, todayTasks.size, silent = true, timeoutMs = timeout3h, contentIntent = openIntent
            ).build()
            NotificationManagerHelper.safeNotify(context, 2001, notif)
            NotificationManagerHelper.markNonReminderSent(context, "morning")
        }

        // 2. Missed tasks (8:00-11:00 AM)
        val missed = allTasks.filter { !it.task.isDone && it.task.dueDate != null && it.task.dueDate.isBefore(today) }
        if (settings.missedTasksEnabled && nowTime.hour in 8..11 && missed.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "missed")
        ) {
            val moveIntent = PendingIntent.getBroadcast(
                context, 2002,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MOVE_MISSED
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, 2002)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openIntent = PendingIntent.getActivity(
                context, 2002, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationManagerHelper.buildCustomNotification(
                context, NotificationChannels.MISSED_TASKS, BloopMood.Worried,
                "Missed tasks", "${missed.size} tasks from earlier. Move to today?",
                doneToday, todayTasks.size, silent = true, timeoutMs = timeout3h, contentIntent = openIntent
            ).addAction(0, "Move all", moveIntent).build()
            NotificationManagerHelper.safeNotify(context, 2002, notif)
            NotificationManagerHelper.markNonReminderSent(context, "missed")
        }

        // 3. Evening nudge (20:00-21:00)
        if (settings.eveningNudgeEnabled && nowTime.hour == 20 && openToday.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "evening")
        ) {
            val moveTomIntent = PendingIntent.getBroadcast(
                context, NotificationManagerHelper.NUDGE_ID,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MOVE_TOMORROW
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, NotificationManagerHelper.NUDGE_ID)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openIntent = PendingIntent.getActivity(
                context, NotificationManagerHelper.NUDGE_ID, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationManagerHelper.buildCustomNotification(
                context, NotificationChannels.EVENING_NUDGE, BloopMood.Focused,
                "Evening check-in", "${openToday.size} tasks left today — Bloop believes in you",
                doneToday, todayTasks.size, silent = true, timeoutMs = timeout3h, contentIntent = openIntent
            ).addAction(0, "Move to tomorrow", moveTomIntent).build()
            NotificationManagerHelper.safeNotify(context, NotificationManagerHelper.NUDGE_ID, notif)
            NotificationManagerHelper.markNonReminderSent(context, "evening")
        }

        // 4. Streak at risk (21:00-22:00, 0 done today)
        if (settings.streakAtRiskEnabled && nowTime.hour == 21 && doneToday == 0 && openToday.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "streak")
        ) {
            val openIntent = PendingIntent.getActivity(
                context, NotificationManagerHelper.STREAK_ID, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationManagerHelper.buildCustomNotification(
                context, NotificationChannels.STREAK_RISK, BloopMood.Worried,
                "Streak at risk", "Keep your streak alive — just one task!",
                doneToday, todayTasks.size, silent = true, timeoutMs = timeout3h, contentIntent = openIntent
            ).build()
            NotificationManagerHelper.safeNotify(context, NotificationManagerHelper.STREAK_ID, notif)
            NotificationManagerHelper.markNonReminderSent(context, "streak")
        }

        // 4b. Day-ending alert (user-set time, default 9:00 PM)
        if (openToday.isEmpty()) {
            nm.cancel(2006)
        } else if (settings.endOfDayAlertEnabled && nowTime.hour == settings.endOfDayHour &&
            nowTime.minute >= settings.endOfDayMinute &&
            NotificationManagerHelper.canSendNonReminderToday(context, "eod")
        ) {
            val midnight = java.time.LocalDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT)
            val untilMidnightMs = java.time.Duration.between(java.time.LocalDateTime.now(), midnight)
                .toMillis().coerceAtLeast(60_000L)
            val markAllIntent = PendingIntent.getBroadcast(
                context, 2006,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MARK_ALL_TODAY_DONE
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, 2006)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val moveTomIntent = PendingIntent.getBroadcast(
                context, 2007,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MOVE_TOMORROW
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, 2006)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openIntent = PendingIntent.getActivity(
                context, 2006, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val bodyTitles = openToday.take(3).joinToString(", ") { it.task.title }
            val notif = NotificationManagerHelper.buildCustomNotification(
                context, NotificationChannels.EVENING_NUDGE, BloopMood.Focused,
                "${openToday.size} tasks left today", bodyTitles,
                doneToday, todayTasks.size, silent = true, timeoutMs = untilMidnightMs, contentIntent = openIntent
            )
                .addAction(0, "Mark all done", markAllIntent)
                .addAction(0, "Move to tomorrow", moveTomIntent)
                .build()
            NotificationManagerHelper.safeNotify(context, 2006, notif)
            NotificationManagerHelper.markNonReminderSent(context, "eod")
        }

        // 5. Big plan deadlines (7d, 1d, 0d)
        if (settings.planDeadlinesEnabled && nowTime.hour in 9..18 &&
            NotificationManagerHelper.canSendNonReminderToday(context, "plan")
        ) {
            val plans = repo.getAllPlansWithMilestones().filter { !it.plan.isAchieved && it.plan.targetDate != null }
            val dueSoon = plans.firstOrNull { p ->
                val days = ChronoUnit.DAYS.between(today, p.plan.targetDate)
                days == 7L || days == 1L || days == 0L
            }
            if (dueSoon != null) {
                val days = ChronoUnit.DAYS.between(today, dueSoon.plan.targetDate)
                val whenText = when (days) {
                    0L -> "is due today"
                    1L -> "is due tomorrow"
                    else -> "is due in 7 days"
                }
                val openIntent = PendingIntent.getActivity(
                    context, 2005, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationManagerHelper.buildCustomNotification(
                    context, NotificationChannels.PLAN_DEADLINES, BloopMood.Focused,
                    "Plan deadline", "${dueSoon.plan.title} $whenText",
                    doneToday, todayTasks.size, silent = true, timeoutMs = timeout3h, contentIntent = openIntent
                ).build()
                NotificationManagerHelper.safeNotify(context, 2005, notif)
                NotificationManagerHelper.markNonReminderSent(context, "plan")
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "tikk_daily_notifications"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<DailyNotificationWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
