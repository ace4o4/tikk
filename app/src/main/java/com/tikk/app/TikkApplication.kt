package com.tikk.app

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.UserPreferences
import com.tikk.app.data.repository.TikkRepository
import com.tikk.app.domain.ProgressCalculator
import com.tikk.app.util.AutoBackupManager
import com.tikk.app.util.BloopSoundPlayer
import com.tikk.app.util.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: TikkDatabase by lazy { TikkDatabase.create(application) }
    val progressCalculator: ProgressCalculator by lazy { ProgressCalculator() }
    val repository: TikkRepository by lazy { TikkRepository(database, progressCalculator) }
    val userPreferences: UserPreferences by lazy { UserPreferences(application) }
    val soundPlayer: BloopSoundPlayer by lazy { BloopSoundPlayer(application) }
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
        appScope.launch {
            container.repository.ensureDefaultLists()
            AutoBackupManager.runDailyBackupIfNeeded(this@TikkApplication, container.repository)
        }
    }
}
