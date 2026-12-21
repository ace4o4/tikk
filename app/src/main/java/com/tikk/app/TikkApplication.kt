package com.tikk.app

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.StrictMode
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.UserPreferences
import com.tikk.app.data.repository.TikkRepository
import com.tikk.app.domain.ProgressCalculator
import com.tikk.app.ui.components.IslandController
import com.tikk.app.util.AutoBackupWorker
import com.tikk.app.util.BackupManager
import com.tikk.app.util.BloopSoundPlayer
import com.tikk.app.util.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

class AppContainer(application: Application) {
    val database: TikkDatabase by lazy { TikkDatabase.create(application) }
    val progressCalculator: ProgressCalculator by lazy { ProgressCalculator() }
    val repository: TikkRepository by lazy { TikkRepository(database, progressCalculator) }
    val userPreferences: UserPreferences by lazy { UserPreferences(application) }
    val soundPlayer: BloopSoundPlayer by lazy { BloopSoundPlayer(application) }
    val islandController: IslandController by lazy { IslandController() }
}

class TikkApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)

        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebug) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
        }

        container = AppContainer(this)
        AutoBackupWorker.scheduleDaily(this)

        appScope.launch {
            container.repository.ensureDefaultLists()
            // Version-code-change safety backup before first launch of new version
            val pkgInfo = runCatching { packageManager.getPackageInfo(packageName, 0) }.getOrNull()
            val currentCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo?.longVersionCode?.toInt() ?: 1
            } else {
                @Suppress("DEPRECATION")
                pkgInfo?.versionCode ?: 1
            }
            val prefs = container.userPreferences.settings.first()
            if (prefs.backup.lastSeenVersionCode in 1 until currentCode) {
                runCatching {
                    val (bytes, _) = BackupManager.createBackupBytes(
                        this@TikkApplication,
                        container.repository,
                        container.userPreferences
                    )
                    val dir = File(filesDir, "backups").apply { mkdirs() }
                    File(dir, "pre_upgrade_v${currentCode}.tikk").writeBytes(bytes)
                }
            }
            if (prefs.backup.lastSeenVersionCode != currentCode) {
                container.userPreferences.setLastSeenVersionCode(currentCode)
            }
        }
    }
}
