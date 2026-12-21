package com.tikk.app.ui.settings

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.preferences.BackupSettings
import com.tikk.app.util.BackupFolderEntry
import com.tikk.app.util.BackupManager
import com.tikk.app.util.BackupPreview
import com.tikk.app.util.PasswordRequiredException
import com.tikk.app.util.RestoreOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BackupRestoreUiState(
    val settings: BackupSettings = BackupSettings(),
    val folderEntries: List<BackupFolderEntry> = emptyList(),
    val isBusy: Boolean = false,
    val pendingEncryptedBytes: ByteArray? = null,
    val preview: BackupPreview? = null,
    val restoreOutcome: RestoreOutcome? = null,
    val message: String? = null
)

class BackupRestoreViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val preferences = app.container.userPreferences
    private val repository = app.container.repository

    private val folderEntries = MutableStateFlow<List<BackupFolderEntry>>(emptyList())
    private val isBusy = MutableStateFlow(false)
    private val pendingEncryptedBytes = MutableStateFlow<ByteArray?>(null)
    private val preview = MutableStateFlow<BackupPreview?>(null)
    private val restoreOutcome = MutableStateFlow<RestoreOutcome?>(null)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BackupRestoreUiState> = combine(
        preferences.settings,
        folderEntries,
        isBusy,
        combine(pendingEncryptedBytes, preview, restoreOutcome, message) { enc, prev, out, msg ->
            arrayOf<Any?>(enc, prev, out, msg)
        }
    ) { appSettings, entries, busy, extras ->
        BackupRestoreUiState(
            settings = appSettings.backup,
            folderEntries = entries,
            isBusy = busy,
            pendingEncryptedBytes = extras[0] as? ByteArray,
            preview = extras[1] as? BackupPreview,
            restoreOutcome = extras[2] as? RestoreOutcome,
            message = extras[3] as? String
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BackupRestoreUiState()
    )

    fun refreshFolderList(uriStr: String?) {
        if (uriStr.isNullOrBlank()) {
            folderEntries.value = emptyList()
            return
        }
        viewModelScope.launch {
            folderEntries.value = BackupManager.listSafBackups(app, Uri.parse(uriStr))
        }
    }

    fun onFolderPicked(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            preferences.setBackupFolderUri(uri.toString())
            refreshFolderList(uri.toString())
            message.value = "Backup folder saved"
        }
    }

    fun setAutoBackup(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoBackupEnabled(enabled) }
    }

    fun setPasswordProtected(enabled: Boolean) {
        viewModelScope.launch { preferences.setPasswordProtected(enabled) }
    }

    fun setRestoreGapProtection(enabled: Boolean) {
        viewModelScope.launch { preferences.setRestoreGapProtection(enabled) }
    }

    fun exportBackupToUri(uri: Uri, password: String? = null) {
        viewModelScope.launch {
            isBusy.value = true
            val res = BackupManager.exportToUri(app, uri, repository, preferences, password)
            isBusy.value = false
            message.value = res.fold(
                onSuccess = { m -> "Backed up ${m.counts.tasks} tasks (${m.streak.current}-day streak)" },
                onFailure = { e -> "Backup failed: ${e.localizedMessage}" }
            )
            refreshFolderList(uiState.value.settings.backupFolderUri)
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val res = BackupManager.exportTasksCsvToUri(app, uri, repository)
            isBusy.value = false
            message.value = res.fold(
                onSuccess = { count -> "Exported $count tasks to CSV" },
                onFailure = { e -> "CSV export failed: ${e.localizedMessage}" }
            )
        }
    }

    fun inspectBackupUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            isBusy.value = true
            try {
                val bytes = BackupManager.readBytesFromUri(app, uri)
                inspectBytes(bytes, null)
            } catch (e: Exception) {
                message.value = e.localizedMessage ?: "Failed to read backup"
            } finally {
                isBusy.value = false
            }
        }
    }

    fun submitDecryptionPassword(password: String) {
        val bytes = pendingEncryptedBytes.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            isBusy.value = true
            inspectBytes(bytes, password)
            isBusy.value = false
        }
    }

    private fun inspectBytes(bytes: ByteArray, password: String?) {
        try {
            val result = com.tikk.app.util.TikkBackupEngine.inspectAndValidateBackup(bytes, password)
            pendingEncryptedBytes.value = null
            preview.value = result
        } catch (_: PasswordRequiredException) {
            pendingEncryptedBytes.value = bytes
        } catch (e: Exception) {
            message.value = e.localizedMessage ?: "Invalid backup"
        }
    }

    fun cancelPasswordPrompt() {
        pendingEncryptedBytes.value = null
    }

    fun dismissPreview() {
        preview.value = null
    }

    fun confirmRestore(mergeMode: Boolean) {
        val target = preview.value ?: return
        viewModelScope.launch {
            isBusy.value = true
            val res = BackupManager.executeRestore(app, target, mergeMode, repository, preferences)
            isBusy.value = false
            preview.value = null
            res.fold(
                onSuccess = { outcome ->
                    restoreOutcome.value = outcome
                },
                onFailure = { e ->
                    message.value = "Restore failed: ${e.localizedMessage}. Nothing was changed."
                }
            )
        }
    }

    fun dismissRestoreOutcome() {
        restoreOutcome.value = null
    }

    fun clearMessage() {
        message.value = null
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return BackupRestoreViewModel(application) as T
        }
    }
}

