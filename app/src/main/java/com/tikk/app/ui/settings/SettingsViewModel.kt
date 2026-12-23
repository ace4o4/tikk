package com.tikk.app.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.preferences.AppSettings
import com.tikk.app.data.preferences.BloopStyle
import com.tikk.app.data.preferences.EffectsQuality
import com.tikk.app.data.preferences.RefreshRateMode
import com.tikk.app.data.preferences.WinterSnowIntensity
import com.tikk.app.ui.theme.AppThemePalette
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.util.AppUpdateManager
import com.tikk.app.util.CrashLogger
import com.tikk.app.util.DailyNotificationWorker
import com.tikk.app.util.UpdateCheckResult
import com.tikk.app.util.UpdateDebugInfo
import com.tikk.app.util.UpdateReleaseInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val statusMessage: String? = null,
    val isCheckingUpdate: Boolean = false,
    val availableUpdate: UpdateReleaseInfo? = null,
    val downloadProgress: Float? = null,
    val updateDebugInfo: UpdateDebugInfo? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val preferences = app.container.userPreferences
    private val repository = app.container.repository
    private val statusMessage = MutableStateFlow<String?>(null)
    private val isCheckingUpdate = MutableStateFlow(false)
    private val availableUpdate = MutableStateFlow<UpdateReleaseInfo?>(null)
    private val downloadProgress = MutableStateFlow<Float?>(null)
    private val updateDebugInfo = MutableStateFlow<UpdateDebugInfo?>(null)

    private data class UpdateFlags(
        val checking: Boolean,
        val available: UpdateReleaseInfo?,
        val dlProg: Float?,
        val debugInfo: UpdateDebugInfo?
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.settings,
        statusMessage,
        combine(isCheckingUpdate, availableUpdate, downloadProgress, updateDebugInfo) { c, a, d, dbg ->
            UpdateFlags(c, a, d, dbg)
        }
    ) { settings, msg, uf ->
        SettingsUiState(
            settings = settings,
            statusMessage = msg,
            isCheckingUpdate = uf.checking,
            availableUpdate = uf.available,
            downloadProgress = uf.dlProg,
            updateDebugInfo = uf.debugInfo
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setUserName(name: String) {
        viewModelScope.launch {
            preferences.setUserName(name)
            if (name.trim().equals("bloop", ignoreCase = true)) {
                preferences.unlockSecret("name_bloop")
                statusMessage.value = "Hey, that's MY name!"
            }
        }
    }

    fun setBirthdayMonthDay(mmDd: String?) {
        viewModelScope.launch { preferences.setBirthdayMonthDay(mmDd) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setThemePalette(palette: AppThemePalette) {
        viewModelScope.launch { preferences.setThemePalette(palette) }
    }

    fun setCarryOverUnfinishedTasks(enabled: Boolean) {
        viewModelScope.launch { preferences.setCarryOverUnfinishedTasks(enabled) }
    }

    fun setWinterSnowIntensity(intensity: WinterSnowIntensity) {
        viewModelScope.launch { preferences.setWinterSnowIntensity(intensity) }
    }

    fun setWinterSnowOnCards(enabled: Boolean) {
        viewModelScope.launch { preferences.setWinterSnowOnCards(enabled) }
    }

    fun setWinterTiltEffects(enabled: Boolean) {
        viewModelScope.launch { preferences.setWinterTiltEffects(enabled) }
    }

    fun setStreakOnly100Percent(only100: Boolean) {
        viewModelScope.launch { preferences.setStreakOnly100Percent(only100) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
    }

    fun setConfettiEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setConfettiEnabled(enabled) }
    }

    fun setSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSoundsEnabled(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { preferences.setReduceMotion(enabled) }
    }

    fun setOngoingProgressEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setOngoingProgressEnabled(enabled) }
    }

    fun setEveningNudgeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setEveningNudgeEnabled(enabled)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setStreakAtRiskEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setStreakAtRiskEnabled(enabled)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setMorningPlanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setMorningPlanEnabled(enabled)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setMissedTasksEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setMissedTasksEnabled(enabled)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setPlanDeadlinesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setPlanDeadlinesEnabled(enabled)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setWeekStartsSunday(startsSunday: Boolean) {
        viewModelScope.launch { preferences.setWeekStartsSunday(startsSunday) }
    }

    fun setEndOfDayAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setEndOfDayAlertEnabled(enabled)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setEndOfDayTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.setEndOfDayTime(hour, minute)
            DailyNotificationWorker.schedule(app)
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoCheckUpdates(enabled) }
    }

    fun setRefreshRateMode(mode: RefreshRateMode) {
        viewModelScope.launch { preferences.setRefreshRateMode(mode) }
    }

    fun setEffectsQuality(quality: EffectsQuality) {
        viewModelScope.launch { preferences.setEffectsQuality(quality) }
    }

    fun setNlpTimeDefaults(morning: Int, afternoon: Int, evening: Int, night: Int) {
        viewModelScope.launch { preferences.setNlpTimeDefaults(morning, afternoon, evening, night) }
    }

    fun setBloopStyle(style: BloopStyle) {
        viewModelScope.launch { preferences.setBloopStyle(style) }
    }

    fun unlockHarishSecret() {
        viewModelScope.launch { preferences.unlockSecret("harish_signature") }
    }

    fun checkForUpdates() {
        if (isCheckingUpdate.value) return
        viewModelScope.launch {
            isCheckingUpdate.value = true
            val res = AppUpdateManager.checkForUpdates(app)
            updateDebugInfo.value = res.debugInfo
            when (res) {
                is UpdateCheckResult.UpToDate -> {
                    statusMessage.value = res.message
                }
                is UpdateCheckResult.UpdateAvailable -> {
                    availableUpdate.value = res.release
                }
                is UpdateCheckResult.Error -> {
                    statusMessage.value = res.message
                }
            }
            isCheckingUpdate.value = false
        }
    }

    fun downloadAndInstallUpdate() {
        val release = availableUpdate.value ?: return
        if (downloadProgress.value != null) return
        viewModelScope.launch {
            downloadProgress.value = 0f
            val res = AppUpdateManager.downloadAndVerifyApk(app, release) { p ->
                downloadProgress.value = p
            }
            downloadProgress.value = null
            res.fold(
                onSuccess = { apkFile ->
                    availableUpdate.value = null
                    val launched = AppUpdateManager.launchInstaller(app, apkFile)
                    if (!launched) {
                        statusMessage.value = "Please allow \"Install unknown apps\" for Tikk, then tap Update again."
                    }
                },
                onFailure = { err ->
                    statusMessage.value = err.localizedMessage ?: "Update download failed."
                }
            )
        }
    }

    fun dismissUpdateDialog() {
        availableUpdate.value = null
        downloadProgress.value = null
    }

    fun exportCrashLog(uri: Uri) {
        viewModelScope.launch {
            val result = CrashLogger.exportToUri(app, uri)
            statusMessage.value = result.fold(
                onSuccess = { "Crash log exported" },
                onFailure = { err -> "Export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearAllCompletedTasks()
            statusMessage.value = "Completed tasks cleared"
        }
    }

    fun deleteAllPlans() {
        viewModelScope.launch {
            repository.deleteAllPlans()
            statusMessage.value = "All plans deleted"
        }
    }

    fun resetApp(onResetComplete: () -> Unit) {
        viewModelScope.launch {
            repository.resetAllData()
            preferences.setUserName("")
            preferences.setOnboardingCompleted(false)
            onResetComplete()
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(application) as T
        }
    }
}

