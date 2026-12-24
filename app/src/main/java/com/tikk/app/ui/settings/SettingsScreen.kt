package com.tikk.app.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.tikk.app.BuildConfig
import com.tikk.app.R
import com.tikk.app.data.preferences.BloopStyle
import com.tikk.app.data.preferences.EffectsQuality
import com.tikk.app.data.preferences.RefreshRateMode
import com.tikk.app.data.preferences.WinterSnowIntensity
import com.tikk.app.ui.theme.AppThemePalette
import com.tikk.app.ui.components.HarishSignatureOverlay
import com.tikk.app.ui.components.WaterProgressBar
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.util.AppUpdateManager
import com.tikk.app.util.NotificationChannels
import com.tikk.app.util.NotificationManagerHelper
import kotlinx.coroutines.delay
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
    onWeekStartsSundayChange: (Boolean) -> Unit = {},
    onEndOfDayAlertChange: (Boolean) -> Unit = {},
    onEndOfDayTimeChange: (Int, Int) -> Unit = { _, _ -> },
    onAutoCheckUpdatesChange: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    maxRefreshRateHz: Int = 60,
    onRefreshRateModeChange: (RefreshRateMode) -> Unit = {},
    onEffectsQualityChange: (EffectsQuality) -> Unit = {},
    onThemePaletteChange: (AppThemePalette) -> Unit = {},
    onWinterSnowIntensityChange: (WinterSnowIntensity) -> Unit = {},
    onWinterSnowOnCardsChange: (Boolean) -> Unit = {},
    onWinterTiltEffectsChange: (Boolean) -> Unit = {},
    onNlpTimeDefaultsChange: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onCarryOverChange: (Boolean) -> Unit = {},
    onOpenDebugTasks: () -> Unit = {},
    onBirthdayChange: (String?) -> Unit = {},
    onBloopStyleChange: (BloopStyle) -> Unit = {},
    onUnlockHarishSecret: () -> Unit = {},
    onOpenPlayground: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onExportCrashLog: (android.net.Uri) -> Unit,
    onClearCompleted: () -> Unit = {},
    onDeleteAllPlans: () -> Unit = {},
    onResetApp: () -> Unit = {},
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val colors = LocalTikkColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    var nameDraft by remember(uiState.settings.userName) { mutableStateOf(uiState.settings.userName) }
    var nameSavedCheck by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var showHarishSignature by remember { mutableStateOf(false) }

    val aboutBloopController = rememberBloopController(BloopMood.Waking)

    LaunchedEffect(Unit) {
        aboutBloopController.react(BloopReaction.Wave)
    }

    LaunchedEffect(nameSavedCheck) {
        if (nameSavedCheck) {
            delay(1500L)
            nameSavedCheck = false
        }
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
                .statusBarsPadding()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text("SETTINGS", style = MaterialTheme.typography.displayMedium, color = colors.textPrimary)
            }

            // Profile: Your name + Done button
            item {
                SectionLabel("Profile")
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val changed = nameDraft.trim() != uiState.settings.userName && nameDraft.isNotBlank()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                label = { Text("Your name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = {
                                    onUserNameChange(nameDraft.trim())
                                    if (uiState.settings.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    nameSavedCheck = true
                                },
                                enabled = changed,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                            ) {
                                AnimatedVisibility(visible = nameSavedCheck, enter = fadeIn(), exit = fadeOut()) {
                                    TikkIcon(AppIcons.Check, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                if (!nameSavedCheck) Text("Done")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.settings.birthdayMonthDay != null,
                                onClick = {
                                    val today = java.time.LocalDate.now()
                                    android.app.DatePickerDialog(
                                        context,
                                        { _, _, month, day ->
                                            val mmDd = String.format("%02d-%02d", month + 1, day)
                                            onBirthdayChange(mmDd)
                                        },
                                        today.year,
                                        today.monthValue - 1,
                                        today.dayOfMonth
                                    ).show()
                                },
                                label = {
                                    Text(
                                        uiState.settings.birthdayMonthDay?.let { "Birthday: $it" }
                                            ?: "Set birthday (optional)"
                                    )
                                }
                            )
                            if (uiState.settings.birthdayMonthDay != null) {
                                TextButton(onClick = { onBirthdayChange(null) }) {
                                    Text("Clear")
                                }
                            }
                        }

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

                        HorizontalDivider(color = colors.divider)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Refresh rate", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RefreshRateMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.settings.refreshRateMode == mode,
                                        onClick = { onRefreshRateModeChange(mode) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                            Text(
                                text = "Your display supports up to $maxRefreshRateHz Hz",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        HorizontalDivider(color = colors.divider)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Themes", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(AppThemePalette.entries.size) { idx ->
                                    val palette = AppThemePalette.entries[idx]
                                    val selected = uiState.settings.themePalette == palette
                                    val previewColors = com.tikk.app.ui.theme.paletteColorsFor(palette, colors.isDark)
                                    val interaction = remember { MutableInteractionSource() }
                                    val pressed by interaction.collectIsPressedAsState()
                                    val cardScale by animateFloatAsState(
                                        targetValue = if (pressed) 0.94f else 1f,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
                                        label = "themeCardScale"
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(88.dp)
                                            .graphicsLayer {
                                                scaleX = cardScale
                                                scaleY = cardScale
                                            }
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(previewColors.background)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) previewColors.accent else previewColors.divider,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .selectable(
                                                selected = selected,
                                                interactionSource = interaction,
                                                indication = null,
                                                role = Role.RadioButton,
                                                onClick = { onThemePaletteChange(palette) }
                                            )
                                            .padding(8.dp)
                                    ) {
                                        // Draw-only mini preview: glass card + accent + mini Bloop
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(previewColors.surfaceFlat)
                                                .border(1.dp, previewColors.divider, RoundedCornerShape(12.dp))
                                                .padding(6.dp)
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                // Mini Bloop silhouette
                                                drawCircle(
                                                    color = previewColors.accent.copy(alpha = 0.85f),
                                                    radius = size.minDimension * 0.28f,
                                                    center = androidx.compose.ui.geometry.Offset(size.width * 0.3f, size.height * 0.52f)
                                                )
                                                // Mini accent pill bar
                                                drawRoundRect(
                                                    color = previewColors.accent,
                                                    topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.56f, size.height * 0.36f),
                                                    size = androidx.compose.ui.geometry.Size(size.width * 0.34f, size.height * 0.24f),
                                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                                )
                                            }
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(previewColors.accent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    TikkIcon(AppIcons.Check, tint = Color.White, modifier = Modifier.size(10.dp))
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = palette.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = previewColors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (uiState.settings.themePalette == AppThemePalette.WINTER) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Snow build-up", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WinterSnowIntensity.entries.forEach { level ->
                                        FilterChip(
                                            selected = uiState.settings.winterSnowIntensity == level,
                                            onClick = { onWinterSnowIntensityChange(level) },
                                            label = { Text(level.label) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Snow on cards", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Switch(
                                        checked = uiState.settings.winterSnowOnCards,
                                        onCheckedChange = onWinterSnowOnCardsChange
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Tilt effects", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Switch(
                                        checked = uiState.settings.winterTiltEffects,
                                        onCheckedChange = onWinterTiltEffectsChange
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.divider)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Effects quality", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EffectsQuality.entries.forEach { quality ->
                                    FilterChip(
                                        selected = uiState.settings.effectsQuality == quality,
                                        onClick = { onEffectsQualityChange(quality) },
                                        label = { Text(quality.label) }
                                    )
                                }
                            }
                            Text(
                                text = "Auto lowers snow and wave detail if frame times drop",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        HorizontalDivider(color = colors.divider)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Smart input times", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                text = "Defaults for \"morning\", \"afternoon\", \"evening\", \"night\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val next = if (uiState.settings.nlpMorningHour >= 10) 7 else uiState.settings.nlpMorningHour + 1
                                        onNlpTimeDefaultsChange(next, uiState.settings.nlpAfternoonHour, uiState.settings.nlpEveningHour, uiState.settings.nlpNightHour)
                                    },
                                    label = { Text("Morning ${uiState.settings.nlpMorningHour}:00") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val next = if (uiState.settings.nlpAfternoonHour >= 16) 12 else uiState.settings.nlpAfternoonHour + 1
                                        onNlpTimeDefaultsChange(uiState.settings.nlpMorningHour, next, uiState.settings.nlpEveningHour, uiState.settings.nlpNightHour)
                                    },
                                    label = { Text("Afternoon ${uiState.settings.nlpAfternoonHour}:00") }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val next = if (uiState.settings.nlpEveningHour >= 20) 17 else uiState.settings.nlpEveningHour + 1
                                        onNlpTimeDefaultsChange(uiState.settings.nlpMorningHour, uiState.settings.nlpAfternoonHour, next, uiState.settings.nlpNightHour)
                                    },
                                    label = { Text("Evening ${uiState.settings.nlpEveningHour}:00") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val next = if (uiState.settings.nlpNightHour >= 23) 20 else uiState.settings.nlpNightHour + 1
                                        onNlpTimeDefaultsChange(uiState.settings.nlpMorningHour, uiState.settings.nlpAfternoonHour, uiState.settings.nlpEveningHour, next)
                                    },
                                    label = { Text("Night ${uiState.settings.nlpNightHour}:00") }
                                )
                            }
                        }

                        if ("crown_bloop" in uiState.settings.unlockedSecrets) {
                            HorizontalDivider(color = colors.divider)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Bloop style", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BloopStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = uiState.settings.bloopStyle == style,
                                            onClick = { onBloopStyleChange(style) },
                                            label = { Text(style.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Behaviour, Streak & Bloop
            item {
                SectionLabel("Tasks, Streak & Motion")
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        AccentSwitchRow("Carry over unfinished tasks", "Automatically move past unfinished tasks to today", uiState.settings.carryOverUnfinishedTasks, onCarryOverChange)
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Only count 100% days", "Require all tasks done to extend streak", uiState.settings.streakOnly100Percent, onStreakRuleChange)
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Haptic feedback", "Soft tick on completion", uiState.settings.hapticsEnabled, onHapticsChange)
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Bloop sounds", "Gentle pop, boop, and chime", uiState.settings.soundsEnabled, onSoundsChange)
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Reduce motion", "Disable waves, bouncing, and particles", uiState.settings.reduceMotion, onReduceMotionChange)
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                item {
                    OutlinedButton(
                        onClick = onOpenDebugTasks,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Debug: Task DB Inspector")
                    }
                }
            }

            // Notifications + Preview
            item {
                SectionLabel("Notifications")
                val n = uiState.settings.notifications
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Reminders not arriving?", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            text = "On Xiaomi/MIUI, Oppo, Realme, or Vivo, allow Autostart and set Battery to Unrestricted so reminders fire on time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        TextButton(onClick = {
                            val intent = android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            if (intent.resolveActivity(context.packageManager) != null) {
                                context.startActivity(intent)
                            }
                        }) {
                            Text("Open App Battery Settings", color = colors.accent)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        AccentSwitchRow("Today's progress in notifications", "Silent ongoing progress bar", n.ongoingProgressEnabled) {
                            if (it) ensureNotifPermission(); onOngoingProgressChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Evening nudge", "8:00 PM if tasks remain today", n.eveningNudgeEnabled) {
                            if (it) ensureNotifPermission(); onEveningNudgeChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Streak at risk", "9:30 PM if 0 tasks done today", n.streakAtRiskEnabled) {
                            if (it) ensureNotifPermission(); onStreakAtRiskChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Morning plan", "8:00 AM summary of today's tasks", n.morningPlanEnabled) {
                            if (it) ensureNotifPermission(); onMorningPlanChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Missed tasks", "Next morning reminder to reschedule", n.missedTasksEnabled) {
                            if (it) ensureNotifPermission(); onMissedTasksChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Plan deadlines", "7 days, 1 day, and day-of reminders", n.planDeadlinesEnabled) {
                            if (it) ensureNotifPermission(); onPlanDeadlinesChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Day-ending alert", "Alert if today's tasks remain", n.endOfDayAlertEnabled) {
                            if (it) ensureNotifPermission(); onEndOfDayAlertChange(it)
                        }
                        if (n.endOfDayAlertEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Alert time", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                val timeFormatted = String.format("%02d:%02d", n.endOfDayHour, n.endOfDayMinute)
                                TextButton(onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m -> onEndOfDayTimeChange(h, m) },
                                        n.endOfDayHour,
                                        n.endOfDayMinute,
                                        false
                                    ).show()
                                }) {
                                    Text(timeFormatted, color = colors.accent)
                                }
                            }
                        }
                        HorizontalDivider(color = colors.divider)
                        AccentSwitchRow("Week starts on Sunday", "Default is Monday", uiState.settings.weekStartsSunday) {
                            onWeekStartsSundayChange(it)
                        }
                        HorizontalDivider(color = colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Preview notification", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            TextButton(onClick = {
                                ensureNotifPermission()
                                NotificationManagerHelper.sendPreviewNotification(
                                    context,
                                    "Evening check-in",
                                    "2 tasks left today — Bloop believes in you",
                                    NotificationChannels.EVENING_NUDGE
                                )
                            }) {
                                Text("Preview", color = colors.accent)
                            }
                        }
                    }
                }
            }

            // Bloop Playground, Backup & Data
            item {
                SectionLabel("Data & Backup")
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            ) { Text("Open") }
                        }

                        HorizontalDivider(color = colors.divider)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Backup & Restore", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Encrypted .tikk backups, auto-backup, CSV", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                            Button(
                                onClick = onOpenBackupRestore,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                            ) { Text("Manage") }
                        }

                        HorizontalDivider(color = colors.divider)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearCompleted,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Clear completed") }
                            OutlinedButton(
                                onClick = onDeleteAllPlans,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Delete plans") }
                        }

                        OutlinedButton(
                            onClick = { crashLogLauncher.launch("tikk-crash-log-${LocalDate.now()}.txt") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Export crash log") }

                        TextButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reset app (delete everything)", color = DangerRed)
                        }
                    }
                }
            }

            // About Bloop
            item {
                SectionLabel("About")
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
                            text = "Internet is used only to check for updates. No ads, no tracking, no data collected.",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                        if (!BuildConfig.DEBUG) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AccentSwitchRow(
                                title = "Auto-check weekly",
                                subtitle = "Check GitHub Releases once a week",
                                checked = uiState.settings.autoCheckUpdates,
                                onCheckedChange = onAutoCheckUpdatesChange
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onCheckForUpdates,
                                enabled = !uiState.isCheckingUpdate,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                            ) {
                                Text(if (uiState.isCheckingUpdate) "Checking…" else "Check for updates")
                            }
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Dev build — GitHub updates disabled",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val versionName = remember { AppUpdateManager.getCurrentVersionName(context) }
                        val versionCode = remember { AppUpdateManager.getCurrentVersionCode(context) }
                        val latestLabel = uiState.updateDebugInfo?.tag ?: "—"
                        Text(
                            text = "Installed: $versionName ($versionCode) · Latest: $latestLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.clickable {
                                versionTapCount += 1
                                if (versionTapCount >= 7) {
                                    versionTapCount = 0
                                    showHarishSignature = true
                                    onUnlockHarishSecret()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Cyber Soulz · Developers: ace4o4 (Harish) & rao sam (Satyam Yadav)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        uiState.updateDebugInfo?.let { dbg ->
                            val clipboard = LocalClipboardManager.current
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(dbg.formatForClipboard()))
                            }) {
                                Text("Copy debug info", color = colors.accent)
                            }
                        }
                        if (uiState.settings.unlockedSecrets.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Secrets found: ${minOf(uiState.settings.unlockedSecrets.size, 10)}/10",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }
    }

    HarishSignatureOverlay(
        visible = showHarishSignature,
        hazeState = null,
        reduceMotion = uiState.settings.reduceMotion,
        onDismiss = { showHarishSignature = false }
    )

    uiState.availableUpdate?.let { rel ->
        AlertDialog(
            onDismissRequest = onDismissUpdate,
            title = { Text("Update available: v${rel.versionName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val mb = String.format("%.1f MB", rel.apkSizeBytes / (1024f * 1024f))
                    Text("Size: $mb\n\n${rel.releaseNotes}", style = MaterialTheme.typography.bodyMedium)
                    uiState.downloadProgress?.let { prog ->
                        WaterProgressBar(
                            level = { prog },
                            velocity = { 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDownloadUpdate,
                    enabled = uiState.downloadProgress == null,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                ) {
                    Text(if (uiState.downloadProgress == null) "Update now" else "Downloading…")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissUpdate) { Text("Later") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset app?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This deletes all tasks, plans, streaks, and settings. Type DELETE to confirm.")
                    OutlinedTextField(
                        value = resetConfirmText,
                        onValueChange = { resetConfirmText = it },
                        placeholder = { Text("DELETE") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        resetConfirmText = ""
                        onResetApp()
                    },
                    enabled = resetConfirmText.trim() == "DELETE"
                ) {
                    Text("Reset", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = LocalTikkColors.current.textSecondary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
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
