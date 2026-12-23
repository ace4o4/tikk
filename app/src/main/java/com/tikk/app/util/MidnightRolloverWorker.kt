package com.tikk.app.util

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tikk.app.TikkApplication
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Runs daily at ~00:01 to snapshot yesterday's DailyStat and carry over unfinished tasks to today.
 */
class MidnightRolloverWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TikkApplication ?: return Result.success()
        val settings = app.container.userPreferences.settings.first()
        app.container.repository.performDayRollover(
            clock = app.container.clock,
            carryOverEnabled = settings.carryOverUnfinishedTasks
        )
        TikkWidgetUpdater.requestUpdate(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "tikk_midnight_rollover"

        fun scheduleDaily(context: Context) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atTime(0, 1)
            val initialDelayMin = Duration.between(now, nextMidnight).toMinutes().coerceAtLeast(1L)

            val req = PeriodicWorkRequestBuilder<MidnightRolloverWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMin, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}

