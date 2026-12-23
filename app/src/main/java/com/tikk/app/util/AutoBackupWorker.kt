package com.tikk.app.util

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tikk.app.TikkApplication
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val app = context as? TikkApplication ?: return Result.success()
        val preferences = app.container.userPreferences
        val repository = app.container.repository
        val settings = preferences.settings.first()

        if (!settings.backup.autoBackupEnabled) return Result.success()

        return runCatching {
            val (bytes, manifest) = BackupManager.createBackupBytes(context, repository, preferences)
            val fileName = BackupManager.buildBackupFileName()

            // Save to SAF backup folder if configured (survives uninstall!)
            val folderStr = settings.backup.backupFolderUri
            if (!folderStr.isNullOrBlank()) {
                val treeUri = Uri.parse(folderStr)
                val writtenUri = BackupManager.writeToSafFolder(context, treeUri, fileName, bytes).getOrThrow()
                val readBack = BackupManager.readBytesFromUri(context, writtenUri)
                TikkBackupEngine.inspectAndValidateBackup(readBack, null)
                BackupManager.pruneSafBackups(context, treeUri)
            } else {
                // Fallback to app-internal backups/
                val dir = File(context.filesDir, "backups").apply { mkdirs() }
                val outFile = File(dir, fileName)
                outFile.writeBytes(bytes)
                val readBack = outFile.readBytes()
                TikkBackupEngine.inspectAndValidateBackup(readBack, null)
                dir.listFiles { f -> f.isFile && f.name.endsWith(".tikk") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(7)
                    ?.forEach { it.delete() }
            }

            preferences.recordBackupSuccess(
                atMillis = manifest.createdAt,
                taskCount = manifest.counts.tasks,
                streak = manifest.streak.current,
                sizeBytes = bytes.size.toLong()
            )
            Result.success()
        }.getOrElse { err ->
            preferences.recordBackupError(err.localizedMessage ?: "Auto backup failed")
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "tikk_daily_auto_backup"
        private const val CHANGE_WORK_NAME = "tikk_change_auto_backup"

        fun scheduleDaily(context: Context) {
            val now = LocalDateTime.now()
            var next2Am = now.withHour(2).withMinute(0).withSecond(0)
            if (!next2Am.isAfter(now)) next2Am = next2Am.plusDays(1)
            val initialDelayMin = Duration.between(now, next2Am).toMinutes().coerceAtLeast(15L)

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMin, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun scheduleAfterBigChange(context: Context) {
            val req = OneTimeWorkRequestBuilder<AutoBackupWorker>()
                .setInitialDelay(10, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                CHANGE_WORK_NAME,
                androidx.work.ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }
}

