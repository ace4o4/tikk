package com.tikk.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.tikk.app.MainActivity
import com.tikk.app.R
import com.tikk.app.ui.mascot.BloopBitmapRenderer
import com.tikk.app.ui.mascot.BloopMood
import java.time.LocalDate
import java.time.LocalTime

object NotificationChannels {
    const val REMINDERS = "tikk_reminders"
    const val EVENING_NUDGE = "tikk_evening_nudge"
    const val STREAK_RISK = "tikk_streak_risk"
    const val MORNING_PLAN = "tikk_morning_plan"
    const val MISSED_TASKS = "tikk_missed_tasks"
    const val PLAN_DEADLINES = "tikk_plan_deadlines"
    const val ONGOING_PROGRESS = "tikk_ongoing_progress"
}

object NotificationManagerHelper {
    private const val PREFS_NAME = "tikk_notif_limits"
    private const val ONGOING_ID = 9001
    const val NUDGE_ID = 2003
    const val STREAK_ID = 2004
    private const val NUDGE_GROUP = "com.tikk.app.NUDGE_GROUP"

    fun ensureAllChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(NotificationChannels.REMINDERS, "Task Reminders", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(NotificationChannels.EVENING_NUDGE, "Evening Nudge", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(NotificationChannels.STREAK_RISK, "Streak at Risk", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(NotificationChannels.MORNING_PLAN, "Morning Plan", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(NotificationChannels.MISSED_TASKS, "Missed Tasks", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(NotificationChannels.PLAN_DEADLINES, "Plan Deadlines", NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(NotificationChannels.ONGOING_PROGRESS, "Today's Progress", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun safeNotify(context: Context, id: Int, notification: android.app.Notification) {
        if (!hasNotificationPermission(context)) return
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    fun isQuietHours(now: LocalTime = LocalTime.now()): Boolean {
        return now.hour >= 23 || now.hour < 7
    }

    fun canSendNonReminderToday(context: Context, tag: String): Boolean {
        if (isQuietHours()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayKey = LocalDate.now().toString()
        val storedDate = prefs.getString("date", "")
        if (storedDate != todayKey) {
            prefs.edit().clear().putString("date", todayKey).putInt("count", 0).apply()
        }
        if (prefs.getBoolean("sent_$tag", false)) return false
        val count = prefs.getInt("count", 0)
        return count < 4
    }

    fun markNonReminderSent(context: Context, tag: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt("count", 0)
        prefs.edit()
            .putString("date", LocalDate.now().toString())
            .putBoolean("sent_$tag", true)
            .putInt("count", count + 1)
            .apply()
    }

    fun buildCustomNotification(
        context: Context,
        channelId: String,
        mood: BloopMood,
        title: String,
        body: String,
        doneCount: Int,
        totalCount: Int,
        silent: Boolean,
        timeoutMs: Long? = null,
        contentIntent: PendingIntent
    ): NotificationCompat.Builder {
        val bloopBmp = BloopBitmapRenderer.renderMoodBitmap(context, mood, 42)
        val pct = if (totalCount == 0) 0 else ((doneCount.toFloat() / totalCount) * 100f).toInt().coerceIn(0, 100)

        val collapsed = RemoteViews(context.packageName, R.layout.notif_bloop_collapsed).apply {
            setImageViewBitmap(R.id.notif_bloop_icon, bloopBmp)
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_body, body)
        }
        val expanded = RemoteViews(context.packageName, R.layout.notif_bloop_expanded).apply {
            setImageViewBitmap(R.id.notif_bloop_icon, bloopBmp)
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_body, body)
            setProgressBar(R.id.notif_progress, 100, pct, false)
            setTextViewText(R.id.notif_progress_label, "$doneCount of $totalCount done today")
        }

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_bloop_notification)
            .setColor(0xFF5B7CFF.toInt())
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setAutoCancel(true)
            .setSilent(silent)
            .setOnlyAlertOnce(true)
            .setGroup(NUDGE_GROUP)
            .setContentIntent(contentIntent)
            .apply {
                if (timeoutMs != null) setTimeoutAfter(timeoutMs)
            }
    }

    fun dismissIrrelevantNudges(context: Context, openTodayCount: Int, doneTodayCount: Int) {
        val nm = NotificationManagerCompat.from(context)
        if (openTodayCount == 0) nm.cancel(NUDGE_ID)
        if (doneTodayCount > 0 || openTodayCount == 0) nm.cancel(STREAK_ID)
    }

    fun sendPreviewNotification(context: Context, title: String, body: String, channelId: String) {
        if (!hasNotificationPermission(context)) return
        ensureAllChannels(context)
        val openIntent = PendingIntent.getActivity(
            context, 8801, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = buildCustomNotification(
            context = context,
            channelId = channelId,
            mood = BloopMood.Waking,
            title = title,
            body = body,
            doneCount = 3,
            totalCount = 5,
            silent = channelId != NotificationChannels.REMINDERS,
            timeoutMs = 3_600_000L,
            contentIntent = openIntent
        ).build()
        safeNotify(context, 8801, notif)
    }

    fun updateOngoingProgress(context: Context, done: Int, total: Int, pct: Int, enabled: Boolean) {
        val nm = NotificationManagerCompat.from(context)
        if (!enabled || !hasNotificationPermission(context) || total == 0) {
            nm.cancel(ONGOING_ID)
            return
        }
        ensureAllChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            ONGOING_ID,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mood = if (pct >= 100) BloopMood.Celebrating else BloopMood.Focused
        val largeIcon = BloopBitmapRenderer.renderMoodBitmap(context, mood, 48)

        val remoteInput = RemoteInput.Builder(NotificationActionReceiver.KEY_QUICK_ADD_TEXT)
            .setLabel("Add a task (e.g. Milk tomorrow 6pm)")
            .build()
        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_QUICK_ADD_REPLY
        }
        val replyPending = PendingIntent.getBroadcast(
            context,
            ONGOING_ID + 1,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val addAction = NotificationCompat.Action.Builder(
            R.drawable.ic_bloop_notification,
            "Add task",
            replyPending
        ).addRemoteInput(remoteInput).build()

        val builder = NotificationCompat.Builder(context, NotificationChannels.ONGOING_PROGRESS)
            .setSmallIcon(R.drawable.ic_bloop_notification)
            .setColor(0xFF5B7CFF.toInt())
            .setLargeIcon(largeIcon)
            .setContentTitle("Today: $pct% ($done of $total)")
            .setProgress(100, pct, false)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(addAction)

        safeNotify(context, ONGOING_ID, builder.build())
    }
}
