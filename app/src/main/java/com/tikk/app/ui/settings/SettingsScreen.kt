package com.tikk.app.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tikk.app.R
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.util.NotificationManagerHelper
import java.time.LocalDate

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onUserNameChange: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onStreakRuleChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundsChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onOngoingProgressChange: (Boolean) -> Unit,
    onEveningNudgeChange: (Boolean) -> Unit,
    onStreakAtRiskChange: (Boolean) -> Unit,
    onMorningPlanChange: (Boolean) -> Unit,
    onMissedTasksChange: (Boolean) -> Unit,
    onPlanDeadlinesChange: (Boolean) -> Unit,
    onOpenPlayground: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onRestoreBackup: (android.net.Uri) -> Unit,
    onExportCrashLog: (android.net.Uri) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalTikkColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var nameDraft by remember(uiState.settings.userName) { mutableStateOf(uiState.settings.userName) }
    val aboutBloopController = rememberBloopController(BloopMood.Waking)

    LaunchedEffect(Unit) {
        aboutBloopController.react(BloopReaction.Wave)
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    fun ensureNotifPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationManagerHelper.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    val crashLogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> if (uri != null) onExportCrashLog(uri) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearStatus()
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 92.dp))
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            }

            // Profile & Appearance
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = {
                                nameDraft = it
                                onUserNameChange(it)
                            },
                            label = { Text("Your name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ThemeMode.LIGHT -> "Light"
                                                ThemeMode.DARK -> "Dark"
                                                ThemeMode.SYSTEM -> "System"
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Behaviour & Motion
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        AccentSwitchRow(
                            title = "Only count 100% days",
                            subtitle = "Require all tasks done to extend streak",
                            checked = uiState.settings.streakOnly100Percent,
                            onCheckedChange = onStreakRuleChange
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Haptic feedback",
                            subtitle = "Soft tick on completion",
                            checked = uiState.settings.hapticsEnabled,
                            onCheckedChange = onHapticsChange
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Bloop sounds",
                            subtitle = "Gentle pop, boop, and chime",
                            checked = uiState.settings.soundsEnabled,
                            onCheckedChange = onSoundsChange
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Reduce motion",
                            subtitle = "Disable waves, bouncing, and particles",
                            checked = uiState.settings.reduceMotion,
                            onCheckedChange = onReduceMotionChange
                        )
                    }
                }
            }

            // Local Notifications (no internet)
            item {
                val n = uiState.settings.notifications
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        AccentSwitchRow(
                            title = "Today's progress in notifications",
                            subtitle = "Silent ongoing progress bar",
                            checked = n.ongoingProgressEnabled,
                            onCheckedChange = {
                                if (it) ensureNotifPermission()
                                onOngoingProgressChange(it)
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Evening nudge",
                            subtitle = "8:00 PM if tasks remain today",
                            checked = n.eveningNudgeEnabled,
                            onCheckedChange = {
                                if (it) ensureNotifPermission()
                                onEveningNudgeChange(it)
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Streak at risk",
                            subtitle = "9:30 PM if 0 tasks done today",
                            checked = n.streakAtRiskEnabled,
                            onCheckedChange = {
                                if (it) ensureNotifPermission()
                                onStreakAtRiskChange(it)
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Morning plan",
                            subtitle = "8:00 AM summary of today's tasks",
                            checked = n.morningPlanEnabled,
                            onCheckedChange = {
                                if (it) ensureNotifPermission()
                                onMorningPlanChange(it)
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Missed tasks",
                            subtitle = "Next morning reminder to reschedule",
                            checked = n.missedTasksEnabled,
                            onCheckedChange = {
                                if (it) ensureNotifPermission()
                                onMissedTasksChange(it)
                            }
                        )
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow(
                            title = "Plan deadlines",
                            subtitle = "7 days, 1 day, and day-of reminders",
                            checked = n.planDeadlinesEnabled,
                            onCheckedChange = {
                                if (it) ensureNotifPermission()
                                onPlanDeadlinesChange(it)
                            }
                        )
                    }
                }
            }

            // Bloop Playground & Backup & Crash Log
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bloop Playground", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Test moods & reactions", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                            Button(
                                onClick = onOpenPlayground,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                            ) {
                                Text("Open")
                            }
                        }

                        HorizontalDivider(color = colors.divider)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { exportLauncher.launch("tikk-backup-${LocalDate.now()}.json") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                            ) {
                                Text("Backup")
                            }
                            OutlinedButton(
                                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Restore")
                            }
                        }

                        OutlinedButton(
                            onClick = { crashLogLauncher.launch("tikk-crash-log-${LocalDate.now()}.txt") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Export crash log")
                        }
                    }
                }
            }

            // About Bloop
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Bloop(
                            controller = aboutBloopController,
                            size = 110.dp,
                            showSpeech = false,
                            reduceMotionOverride = uiState.settings.reduceMotion
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.bloop_origin_story),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.bloop_about_tagline),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentSwitchRow(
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
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent
            )
        )
    }
}
