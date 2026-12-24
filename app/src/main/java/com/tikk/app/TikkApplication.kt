package com.tikk.app

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.StrictMode
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.ThemeRepository
import com.tikk.app.data.preferences.UserPreferences
import com.tikk.app.data.repository.TikkRepository
import com.tikk.app.domain.ProgressCalculator
import com.tikk.app.ui.components.IslandController
import com.tikk.app.util.AdaptiveQualityMonitor
import com.tikk.app.util.AutoBackupWorker
import com.tikk.app.util.BackupManager
import com.tikk.app.util.BloopSoundPlayer
import com.tikk.app.util.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

class AppContainer(application: Application, appScope: CoroutineScope) {
    val database: TikkDatabase by lazy { TikkDatabase.create(application) }
    val progressCalculator: ProgressCalculator by lazy { ProgressCalculator() }
    val repository: TikkRepository by lazy { TikkRepository(database, progressCalculator) }
    val userPreferences: UserPreferences by lazy { UserPreferences(application) }
    val themeRepository: ThemeRepository by lazy { ThemeRepository(userPreferences, appScope) }
    val soundPlayer: BloopSoundPlayer by lazy { BloopSoundPlayer(application) }
    val islandController: IslandController by lazy { IslandController() }
    val adaptiveQualityMonitor: AdaptiveQualityMonitor by lazy { AdaptiveQualityMonitor(application) }
    val deviceCapabilities: com.tikk.app.util.DeviceCapabilities by lazy {
        com.tikk.app.util.DeviceCapabilities.detect(application)
    }
    var clock: java.time.Clock = java.time.Clock.systemDefaultZone()
    val todayProvider: com.tikk.app.domain.TodayProvider by lazy {
        com.tikk.app.domain.TodayProvider(clockProvider = { clock })
    }

    private val _databaseIntegrityAlert = MutableStateFlow(false)
    val databaseIntegrityAlert: StateFlow<Boolean> = _databaseIntegrityAlert.asStateFlow()

    fun reportDatabaseIntegrityIssue() {
        _databaseIntegrityAlert.value = true
    }

    fun dismissDatabaseIntegrityAlert() {
        _databaseIntegrityAlert.value = false
    }
}

class TikkApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(
            context = this,
            versionCode = BuildConfig.VERSION_CODE,
            versionName = BuildConfig.VERSION_NAME
        )

        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebug) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
        }

        container = AppContainer(this, appScope)
        AutoBackupWorker.scheduleDaily(this)
        com.tikk.app.util.MidnightRolloverWorker.scheduleDaily(this)

        appScope.launch {
            val integrityOk = runCatching {
                container.database.openHelper.readableDatabase.query("PRAGMA quick_check").use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0).equals("ok", ignoreCase = true)
                }
            }.getOrDefault(false)
            if (!integrityOk) {
                container.reportDatabaseIntegrityIssue()
            }

            container.repository.ensureDefaultLists()
            val initSettings = container.userPreferences.settings.first()
            container.repository.performDayRollover(
                clock = container.clock,
                carryOverEnabled = initSettings.carryOverUnfinishedTasks
            )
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
