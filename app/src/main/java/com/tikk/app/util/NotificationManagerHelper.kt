package com.tikk.app.util

import android.Manifest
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

    fun ensureAllChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(NotificationChannels.REMINDERS, "Task Reminders", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(NotificationChannels.EVENING_NUDGE, "Evening Nudge", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(NotificationChannels.STREAK_RISK, "Streak at Risk", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(NotificationChannels.MORNING_PLAN, "Morning Plan", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(NotificationChannels.MISSED_TASKS, "Missed Tasks", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(NotificationChannels.PLAN_DEADLINES, "Plan Deadlines", NotificationManager.IMPORTANCE_DEFAULT),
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
        val builder = NotificationCompat.Builder(context, NotificationChannels.ONGOING_PROGRESS)
            .setSmallIcon(R.drawable.ic_bloop_notification)
            .setLargeIcon(largeIcon)
            .setContentTitle("Today: $pct% ($done of $total)")
            .setProgress(100, pct, false)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)

        nm.notify(ONGOING_ID, builder.build())
    }
}

