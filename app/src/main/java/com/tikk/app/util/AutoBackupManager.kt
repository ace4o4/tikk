package com.tikk.app.util

import android.content.Context
import android.net.Uri
import com.tikk.app.data.preferences.UserPreferences
import com.tikk.app.data.repository.TikkRepository
import java.io.File
import java.time.LocalDate

object AutoBackupManager {
    private const val DIR_NAME = "backups"
    private const val MAX_BACKUPS = 7

    suspend fun runDailyBackupIfNeeded(
        context: Context,
        repository: TikkRepository,
        preferences: UserPreferences
    ) {
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val todayFile = File(dir, "Tikk_Backup_${LocalDate.now()}.tikk")
        if (todayFile.exists()) return

        BackupManager.exportToUri(context, Uri.fromFile(todayFile), repository, preferences)

        val all = dir.listFiles { f -> f.isFile && f.name.endsWith(".tikk") }
            ?.sortedByDescending { it.name }
            .orEmpty()
        all.drop(MAX_BACKUPS).forEach { it.delete() }
    }
}
