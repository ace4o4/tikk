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
import com.tikk.app.R
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.ui.mascot.BloopBitmapRenderer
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
        if (NotificationManagerHelper.isQuietHours()) return Result.success()

        val app = context as? TikkApplication ?: return Result.success()
        val settings = app.container.userPreferences.settings.first().notifications
        val repo = app.container.repository
        val allTasks = repo.getAllTasksWithSubtasks()
        val today = LocalDate.now()
        val nowTime = LocalTime.now()

        NotificationManagerHelper.ensureAllChannels(context)
        val nm = NotificationManagerCompat.from(context)

        val todayTasks = allTasks.filter {
            it.task.dueDate == today || (it.task.dueDate == null && it.task.listId == TikkDatabase.TODAY_LIST_ID)
        }
        val openToday = todayTasks.filter { !it.task.isDone }
        val doneToday = todayTasks.count { it.task.isDone }

        // 1. Morning plan (8:00-10:00 AM, off by default)
        if (settings.morningPlanEnabled && nowTime.hour in 8..9 && openToday.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "morning")
        ) {
            sendSimple(
                context, nm, 2001, NotificationChannels.MORNING_PLAN, BloopMood.Waking,
                "Morning Plan", "${openToday.size} tasks today. Let's go."
            )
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
            val notif = NotificationCompat.Builder(context, NotificationChannels.MISSED_TASKS)
                .setSmallIcon(R.drawable.ic_bloop_notification)
                .setLargeIcon(BloopBitmapRenderer.renderMoodBitmap(context, BloopMood.Worried, 48))
                .setContentTitle("Missed Tasks")
                .setContentText("${missed.size} tasks from earlier weren't done. Move to today?")
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .addAction(0, "Move all", moveIntent)
                .build()
            nm.notify(2002, notif)
            NotificationManagerHelper.markNonReminderSent(context, "missed")
        }

        // 3. Evening nudge (20:00-21:00)
        if (settings.eveningNudgeEnabled && nowTime.hour == 20 && openToday.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "evening")
        ) {
            val moveTomIntent = PendingIntent.getBroadcast(
                context, 2003,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MOVE_TOMORROW
                    putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, 2003)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openIntent = PendingIntent.getActivity(
                context, 2003, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, NotificationChannels.EVENING_NUDGE)
                .setSmallIcon(R.drawable.ic_bloop_notification)
                .setLargeIcon(BloopBitmapRenderer.renderMoodBitmap(context, BloopMood.Focused, 48))
                .setContentTitle("Evening Check-in")
                .setContentText("${openToday.size} tasks left today — Bloop believes in you")
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .addAction(0, "Move to tomorrow", moveTomIntent)
                .build()
            nm.notify(2003, notif)
            NotificationManagerHelper.markNonReminderSent(context, "evening")
        }

        // 4. Streak at risk (21:00-22:00, 0 done today)
        if (settings.streakAtRiskEnabled && nowTime.hour == 21 && doneToday == 0 && openToday.isNotEmpty() &&
            NotificationManagerHelper.canSendNonReminderToday(context, "streak")
        ) {
            sendSimple(
                context, nm, 2004, NotificationChannels.STREAK_RISK, BloopMood.Worried,
                "Streak at Risk", "Keep your streak alive — just one task!"
            )
            NotificationManagerHelper.markNonReminderSent(context, "streak")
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
                sendSimple(
                    context, nm, 2005, NotificationChannels.PLAN_DEADLINES, BloopMood.Focused,
                    "Plan Deadline", "${dueSoon.plan.title} $whenText"
                )
                NotificationManagerHelper.markNonReminderSent(context, "plan")
            }
        }

        return Result.success()
    }

    private fun sendSimple(
        context: Context,
        nm: NotificationManagerCompat,
        id: Int,
        channel: String,
        mood: BloopMood,
        title: String,
        body: String
    ) {
        val openIntent = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_bloop_notification)
            .setLargeIcon(BloopBitmapRenderer.renderMoodBitmap(context, mood, 48))
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(id, notif)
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

