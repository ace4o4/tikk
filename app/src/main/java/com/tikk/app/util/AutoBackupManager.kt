package com.tikk.app.util

import android.content.Context
import android.net.Uri
import com.tikk.app.data.repository.TikkRepository
import java.io.File
import java.time.LocalDate

object AutoBackupManager {
    private const val DIR_NAME = "backups"
    private const val MAX_BACKUPS = 7

    suspend fun runDailyBackupIfNeeded(context: Context, repository: TikkRepository) {
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val todayFile = File(dir, "tikk-auto-${LocalDate.now()}.json")
        if (todayFile.exists()) return

        BackupManager.exportToUri(context, Uri.fromFile(todayFile), repository)

        // Keep only the last 7 automatic backups
        val all = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.name }
            .orEmpty()
        all.drop(MAX_BACKUPS).forEach { it.delete() }
    }
}

