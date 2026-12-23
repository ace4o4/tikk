package com.tikk.app.util

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.tikk.app.data.preferences.UserPreferences
import com.tikk.app.data.repository.TikkRepository
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class BackupFolderEntry(
    val uri: Uri,
    val fileName: String,
    val lastModified: Long,
    val sizeBytes: Long
)

data class RestoreOutcome(
    val taskCount: Int,
    val planCount: Int,
    val streakCurrent: Int,
    val streakPaused: Boolean
)

object BackupManager {

    private val FILE_NAME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm")

    fun buildBackupFileName(now: LocalDateTime = LocalDateTime.now()): String =
        "Tikk_Backup_${now.format(FILE_NAME_FMT)}.tikk"

    suspend fun buildPayloadAndStreak(
        repository: TikkRepository,
        preferences: UserPreferences
    ): Pair<BackupPayload, BackupStreakInfo> = withContext(Dispatchers.IO) {
        val settings = preferences.settings.first()
        val lists = repository.getAllLists()
        val tasksWithSubtasks = repository.getAllTasksWithSubtasks()
        val tasks = tasksWithSubtasks.map { it.task }
        val subtasks = tasksWithSubtasks.flatMap { it.subtasks }
        val plansWithMs = repository.getAllPlansWithMilestones()
        val plans = plansWithMs.map { it.plan }
        val milestones = plansWithMs.flatMap { it.milestones }
        val stats = repository.getAllDailyStats()
        val series = repository.getAllRecurrenceSeries()
        val exceptions = repository.getAllRecurrenceExceptions()

        val streak = TikkBackupEngine.recomputeStreakFromHistory(
            stats = stats,
            only100Percent = settings.streakOnly100Percent
        )

        val payload = BackupPayload(
            lists = lists,
            tasks = tasks,
            subtasks = subtasks,
            plans = plans,
            milestones = milestones,
            dailyStats = stats,
            settings = BackupSettingsPayload(
                userName = settings.userName,
                timeZoneId = settings.timeZoneId,
                themeMode = settings.themeMode,
                streakOnly100Percent = settings.streakOnly100Percent,
                hapticsEnabled = settings.hapticsEnabled,
                confettiEnabled = settings.confettiEnabled,
                soundsEnabled = settings.soundsEnabled,
                reduceMotion = settings.reduceMotion
            ),
            recurrenceSeries = series,
            recurrenceExceptions = exceptions
        )
        payload to streak
    }

    suspend fun createBackupBytes(
        context: Context,
        repository: TikkRepository,
        preferences: UserPreferences,
        password: String? = null
    ): Pair<ByteArray, BackupManifest> = withContext(Dispatchers.IO) {
        val (payload, streak) = buildPayloadAndStreak(repository, preferences)
        val pkgInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val versionName = pkgInfo?.versionName ?: "1.0.0"
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo?.longVersionCode?.toInt() ?: 1
        } else {
            @Suppress("DEPRECATION")
            pkgInfo?.versionCode ?: 1
        }
        TikkBackupEngine.createBackupZip(
            payload = payload,
            streak = streak,
            appVersionName = versionName,
            appVersionCode = versionCode,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            password = password
        )
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        repository: TikkRepository,
        preferences: UserPreferences,
        password: String? = null
    ): Result<BackupManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val (bytes, manifest) = createBackupBytes(context, repository, preferences, password)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: error("Unable to open output stream")
            preferences.recordBackupSuccess(
                atMillis = manifest.createdAt,
                taskCount = manifest.counts.tasks,
                streak = manifest.streak.current,
                sizeBytes = bytes.size.toLong()
            )
            manifest
        }.onFailure { err ->
            preferences.recordBackupError(err.localizedMessage ?: "Backup failed")
        }
    }

    suspend fun exportTasksCsvToUri(
        context: Context,
        uri: Uri,
        repository: TikkRepository
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val tasks = repository.getAllTasksWithSubtasks().map { it.task }
            val csv = TikkBackupEngine.exportTasksCsv(tasks)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream")
            tasks.size
        }
    }

    suspend fun writeToSafFolder(
        context: Context,
        treeUri: Uri,
        fileName: String,
        bytes: ByteArray
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                "application/octet-stream",
                fileName
            ) ?: error("Could not create backup file in selected folder")
            context.contentResolver.openOutputStream(createdUri)?.use { out ->
                out.write(bytes)
            } ?: error("Could not write backup file")
            createdUri
        }
    }

    suspend fun listSafBackups(context: Context, treeUri: Uri): List<BackupFolderEntry> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<BackupFolderEntry>()
            val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return@withContext emptyList()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val modCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameCol) ?: continue
                        if (!name.endsWith(".tikk", ignoreCase = true)) continue
                        val childId = cursor.getString(idCol)
                        val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        result.add(
                            BackupFolderEntry(
                                uri = uri,
                                fileName = name,
                                lastModified = cursor.getLong(modCol),
                                sizeBytes = cursor.getLong(sizeCol)
                            )
                        )
                    }
                }
            }
            result.sortedByDescending { it.lastModified }
        }

    suspend fun pruneSafBackups(context: Context, treeUri: Uri) = withContext(Dispatchers.IO) {
        val entries = listSafBackups(context, treeUri)
        if (entries.size <= 11) return@withContext
        val dailyKeep = entries.take(7).map { it.uri }.toSet()
        // Also keep up to 4 weekly snapshots (one per ISO week from older entries)
        val weeklyKeep = entries.drop(7)
            .distinctBy { entry ->
                val d = Instant.ofEpochMilli(entry.lastModified).atZone(ZoneId.systemDefault()).toLocalDate()
                "${d.year}-W${d.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())}"
            }
            .take(4)
            .map { it.uri }
            .toSet()

        val keep = dailyKeep + weeklyKeep
        entries.filter { it.uri !in keep }.forEach { old ->
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, old.uri) }
        }
    }

    suspend fun readBytesFromUri(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open backup file")
    }

    /**
     * Atomic restore: takes a pre-restore safety backup, applies Room transaction, restores DataStore,
     * applies optional restore-gap streak protection, reschedules reminders, refreshes widget.
     */
    suspend fun executeRestore(
        context: Context,
        preview: BackupPreview,
        mergeMode: Boolean,
        repository: TikkRepository,
        preferences: UserPreferences
    ): Result<RestoreOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Pre-restore safety backup in app-internal backups/ folder
            val preRestoreDir = File(context.filesDir, "backups").apply { mkdirs() }
            val preRestoreFile = File(preRestoreDir, "pre_restore_${System.currentTimeMillis()}.tikk")
            runCatching {
                val (safetyBytes, _) = createBackupBytes(context, repository, preferences, null)
                preRestoreFile.writeBytes(safetyBytes)
            }

            val currentSettings = preferences.settings.first()
            val payload = preview.payload
            var statsToRestore = payload.dailyStats
            var streakPaused = false

            if (!mergeMode && currentSettings.backup.restoreGapProtection) {
                val (adjusted, paused) = TikkBackupEngine.applyRestoreGapProtection(
                    stats = payload.dailyStats,
                    lastCompletedDayStr = preview.manifest.streak.lastCompletedDay
                )
                statsToRestore = adjusted
                streakPaused = paused
            }

            // 2. Atomic Room transaction
            if (mergeMode) {
                repository.mergeAllData(
                    incomingLists = payload.lists,
                    incomingTasks = payload.tasks,
                    incomingSubtasks = payload.subtasks,
                    incomingStats = statsToRestore,
                    incomingPlans = payload.plans,
                    incomingMilestones = payload.milestones,
                    incomingSeries = payload.recurrenceSeries,
                    incomingExceptions = payload.recurrenceExceptions
                )
            } else {
                repository.replaceAllData(
                    lists = payload.lists,
                    tasks = payload.tasks,
                    subtasks = payload.subtasks,
                    stats = statsToRestore,
                    plans = payload.plans,
                    milestones = payload.milestones,
                    recurrenceSeries = payload.recurrenceSeries,
                    recurrenceExceptions = payload.recurrenceExceptions
                )
            }

            // 3. Restore DataStore settings (if Replace mode)
            if (!mergeMode) {
                val s = payload.settings
                preferences.applyRestoredSettings(
                    userName = s.userName,
                    timeZoneId = s.timeZoneId,
                    themeMode = s.themeMode,
                    streakOnly100 = s.streakOnly100Percent,
                    hapticsEnabled = s.hapticsEnabled,
                    confettiEnabled = s.confettiEnabled,
                    soundsEnabled = s.soundsEnabled,
                    reduceMotion = s.reduceMotion
                )
            }

            // 4. Recompute streak from restored history
            val allStats = repository.getAllDailyStats()
            val recomputedStreak = TikkBackupEngine.recomputeStreakFromHistory(
                stats = allStats,
                only100Percent = payload.settings.streakOnly100Percent
            )

            // 5. Reschedule all pending reminders
            val now = System.currentTimeMillis()
            repository.getPendingReminders(now).forEach { task ->
                task.reminderAt?.let { ReminderScheduler.schedule(context, task.id, task.title, it) }
            }

            // 6. Refresh widget
            TikkWidgetUpdater.requestUpdate(context)

            RestoreOutcome(
                taskCount = payload.tasks.size,
                planCount = payload.plans.size,
                streakCurrent = recomputedStreak.current,
                streakPaused = streakPaused
            )
        }
    }
}
