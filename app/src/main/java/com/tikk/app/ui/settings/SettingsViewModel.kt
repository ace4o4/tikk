package com.tikk.app.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.preferences.AppSettings
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.util.BackupManager
import com.tikk.app.util.CrashLogger
import com.tikk.app.util.DailyNotificationWorker
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val statusMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val preferences = app.container.userPreferences
    private val repository = app.container.repository
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.settings,
        statusMessage
    ) { settings, msg ->
        SettingsUiState(settings = settings, statusMessage = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setUserName(name: String) {
        viewModelScope.launch { preferences.setUserName(name) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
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

    fun exportCrashLog(uri: Uri) {
        viewModelScope.launch {
            val result = CrashLogger.exportToUri(app, uri)
            statusMessage.value = result.fold(
                onSuccess = { "Crash log exported" },
                onFailure = { err -> "Export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.exportToUri(app, uri, repository)
            statusMessage.value = result.fold(
                onSuccess = { count -> "Backed up $count tasks" },
                onFailure = { err -> "Backup failed: ${err.localizedMessage}" }
            )
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.importFromUri(app, uri, repository)
            TikkWidgetUpdater.requestUpdate(app)
            statusMessage.value = result.fold(
                onSuccess = { count -> "Restored $count tasks" },
                onFailure = { err -> "Restore failed: ${err.localizedMessage}" }
            )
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

