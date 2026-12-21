package com.tikk.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.util.BackupManager
import dev.chrisbanes.haze.HazeState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    uiState: BackupRestoreUiState,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onRefreshFolder: (String?) -> Unit,
    onFolderPicked: (android.net.Uri) -> Unit,
    onAutoBackupChange: (Boolean) -> Unit,
    onPasswordProtectedChange: (Boolean) -> Unit,
    onRestoreGapChange: (Boolean) -> Unit,
    onExportBackup: (android.net.Uri, String?) -> Unit,
    onExportCsv: (android.net.Uri) -> Unit,
    onInspectBackupUri: (android.net.Uri) -> Unit,
    onSubmitPassword: (String) -> Unit,
    onCancelPassword: () -> Unit,
    onConfirmRestore: (Boolean) -> Unit,
    onDismissPreview: () -> Unit,
    onDismissOutcome: () -> Unit,
    onClearMessage: () -> Unit
) {
    val colors = LocalTikkColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showExportPwdDialog by remember { mutableStateOf(false) }
    var exportPwd by remember { mutableStateOf("") }

    LaunchedEffect(uiState.settings.backupFolderUri) {
        onRefreshFolder(uiState.settings.backupFolderUri)
    }

    LaunchedEffect(uiState.message) {
        val msg = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearMessage()
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) onFolderPicked(uri) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri, exportPwd.takeIf { it.isNotBlank() })
            exportPwd = ""
        }
    }

    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onInspectBackupUri(uri) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportCsv(uri) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status Card
            item {
                val s = uiState.settings
                val stale = s.lastBackupAt > 0L && (System.currentTimeMillis() - s.lastBackupAt) > 3L * 86_400_000L
                val hasWarning = s.lastBackupError != null || stale
                val timeText = if (s.lastBackupAt == 0L) {
                    "No backup yet"
                } else {
                    val dt = Instant.ofEpochMilli(s.lastBackupAt).atZone(ZoneId.systemDefault())
                    dt.format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(hazeState = hazeState, shape = RoundedCornerShape(24.dp), cornerRadius = 24.dp)
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TikkIcon(
                                resId = AppIcons.Backup,
                                tint = if (hasWarning) DangerRed else colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Last backup: $timeText",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        if (s.lastBackupAt > 0L) {
                            val kb = (s.lastBackupSizeBytes / 1024L).coerceAtLeast(1L)
                            Text(
                                text = "${s.lastBackupTaskCount} tasks · ${s.lastBackupStreak}-day streak · ${kb} KB",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        if (s.lastBackupError != null) {
                            Text(s.lastBackupError, style = MaterialTheme.typography.labelMedium, color = DangerRed)
                        } else if (stale) {
                            Text("Backup is older than 3 days", style = MaterialTheme.typography.labelMedium, color = DangerRed)
                        }
                    }
                }
            }

            // Primary actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (uiState.settings.passwordProtected) {
                                showExportPwdDialog = true
                            } else {
                                exportLauncher.launch(BackupManager.buildBackupFileName())
                            }
                        },
                        enabled = !uiState.isBusy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                    ) {
                        Text("Back up now")
                    }
                    OutlinedButton(
                        onClick = { restoreFileLauncher.launch(arrayOf("*/*")) },
                        enabled = !uiState.isBusy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Restore file")
                    }
                }
            }

            if (uiState.isBusy) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }
            }

            // Settings toggles
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        BackupSwitchRow("Auto backup", "Daily at ~2:00 AM", uiState.settings.autoBackupEnabled, onAutoBackupChange)
                        HorizontalDivider(color = colors.divider)
                        BackupSwitchRow("Password-protect backups", "AES-256-GCM encryption", uiState.settings.passwordProtected, onPasswordProtectedChange)
                        HorizontalDivider(color = colors.divider)
                        BackupSwitchRow("Restore-gap streak protection", "Pause streak if away ≤ 7 days", uiState.settings.restoreGapProtection, onRestoreGapChange)
                        HorizontalDivider(color = colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { folderPicker.launch(null) }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Backup folder", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    text = if (uiState.settings.backupFolderUri != null) "Folder selected (persists on uninstall)" else "Tap to choose folder",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Text("Change", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                        HorizontalDivider(color = colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { csvLauncher.launch("Tikk_Tasks.csv") }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Export tasks as CSV", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Export", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                    }
                }
            }

            // Backup history from SAF folder
            if (uiState.folderEntries.isNotEmpty()) {
                item {
                    Text("Backup history", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                items(uiState.folderEntries, key = { it.uri.toString() }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceFlat,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInspectBackupUri(entry.uri) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.fileName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(
                                    text = "${(entry.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Text("Restore", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                    }
                }
            }
        }
    }

    // Export password dialog
    if (showExportPwdDialog) {
        AlertDialog(
            onDismissRequest = { showExportPwdDialog = false },
            title = { Text("Encrypt backup") },
            text = {
                OutlinedTextField(
                    value = exportPwd,
                    onValueChange = { exportPwd = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportPwdDialog = false
                        exportLauncher.launch(BackupManager.buildBackupFileName())
                    },
                    enabled = exportPwd.isNotBlank()
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showExportPwdDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Decrypt password prompt
    if (uiState.pendingEncryptedBytes != null) {
        var pwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onCancelPassword,
            title = { Text("Enter backup password") },
            text = {
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = { onSubmitPassword(pwd) }, enabled = pwd.isNotBlank()) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = onCancelPassword) { Text("Cancel") }
            }
        )
    }

    // Preview screen (glass dialog with Bloop)
    uiState.preview?.let { preview ->
        val m = preview.manifest
        val dt = Instant.ofEpochMilli(m.createdAt).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a"))
        val previewBloop = rememberBloopController(BloopMood.Waking)
        AlertDialog(
            onDismissRequest = onDismissPreview,
            title = { Text("Restore Preview") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Bloop(controller = previewBloop, size = 84.dp, showSpeech = false, reduceMotionOverride = reduceMotion)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Backup from $dt\n${m.counts.tasks} tasks · ${m.counts.plans} plans · ${m.streak.current}-day streak (best ${m.streak.best})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmRestore(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                ) { Text("Replace everything") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onConfirmRestore(true) }) { Text("Merge") }
                    TextButton(onClick = onDismissPreview) { Text("Cancel") }
                }
            }
        )
    }

    // Welcome back celebration
    uiState.restoreOutcome?.let { outcome ->
        val celebBloop = rememberBloopController(BloopMood.Celebrating)
        LaunchedEffect(Unit) { celebBloop.react(BloopReaction.Celebrate) }
        AlertDialog(
            onDismissRequest = onDismissOutcome,
            title = { Text("Welcome back!") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Bloop(controller = celebBloop, size = 96.dp, showSpeech = false, reduceMotionOverride = reduceMotion)
                    Spacer(modifier = Modifier.height(8.dp))
                    val pauseNote = if (outcome.streakPaused) "\nYour streak was paused while you were away." else ""
                    Text("Everything is restored (${outcome.taskCount} tasks, ${outcome.streakCurrent}-day streak).$pauseNote")
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissOutcome) { Text("Done") }
            }
        )
    }
}

@Composable
private fun BackupSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalTikkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
        )
    }
}

