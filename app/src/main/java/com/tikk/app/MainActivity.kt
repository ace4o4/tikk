package com.tikk.app

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.AppSettings
import com.tikk.app.data.preferences.ResumeSnapshot
import com.tikk.app.ui.components.AddTaskSheet
import com.tikk.app.ui.components.GlassBackgroundBlobs
import com.tikk.app.ui.components.StatusIslandHost
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.components.snowSurface
import com.tikk.app.ui.home.HomeScreen
import com.tikk.app.ui.home.HomeViewModel
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopPlaygroundScreen
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.LocalBloopStyle
import com.tikk.app.ui.mascot.LocalOnDizzyUnlock
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.onboarding.OnboardingScreen
import com.tikk.app.ui.plans.PlansScreen
import com.tikk.app.ui.plans.PlansViewModel
import com.tikk.app.ui.settings.BackupRestoreScreen
import com.tikk.app.ui.settings.BackupRestoreViewModel
import com.tikk.app.ui.settings.SettingsScreen
import com.tikk.app.ui.settings.SettingsViewModel
import com.tikk.app.ui.splash.BloopSplashOverlay
import com.tikk.app.ui.splash.ColdStartTracker
import com.tikk.app.ui.stats.StatsScreen
import com.tikk.app.ui.stats.StatsViewModel
import com.tikk.app.ui.task.TaskDetailScreen
import com.tikk.app.ui.task.TaskDetailViewModel
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.ui.theme.TikkTheme
import com.tikk.app.util.DailyNotificationWorker
import com.tikk.app.util.DisplayRefreshCapability
import com.tikk.app.util.LocalAdaptiveQuality
import com.tikk.app.util.LocalRefreshRateBoost
import com.tikk.app.util.RefreshRateController
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private sealed class TabRoute(val route: String, val label: String, @DrawableRes val iconRes: Int) {
    data object Home : TabRoute("home", "Home", AppIcons.Home)
    data object Plans : TabRoute("plans", "Plans", AppIcons.Target)
    data object Stats : TabRoute("stats", "Stats", AppIcons.Chart)
    data object Settings : TabRoute("settings", "Settings", AppIcons.Settings)
}

class MainActivity : ComponentActivity() {
    private var refreshCapability by mutableStateOf(DisplayRefreshCapability(60, 0, 60f))
    private var currentRefreshMode = com.tikk.app.data.preferences.RefreshRateMode.AUTO
    private var incomingShareTitle by mutableStateOf<String?>(null)
    private var incomingShareNotes by mutableStateOf<String?>(null)
    private var incomingShortcutAction by mutableStateOf<String?>(null)

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val raw = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                    if (raw.isNotEmpty()) {
                        val lines = raw.lines()
                        val firstLine = lines.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                        val rest = lines.dropWhile { it.isBlank() }.drop(1).joinToString("\n").trim()
                        incomingShareTitle = firstLine
                        incomingShareNotes = rest.takeIf { it.isNotEmpty() }
                    }
                }
            }
            "com.tikk.app.ACTION_SHORTCUT_TODAY",
            "com.tikk.app.ACTION_SHORTCUT_START_PLAN" -> {
                incomingShortcutAction = intent.action
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshCapability = RefreshRateController.detectCapability(this)
        RefreshRateController.applyRefreshRate(this, currentRefreshMode, refreshCapability, isActiveMotion = true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        refreshCapability = RefreshRateController.detectCapability(this)
        val app = application as TikkApplication
        if (!com.tikk.app.util.CrashLogger.isSafeMode) {
            DailyNotificationWorker.schedule(this)
        }

        setContent {
            val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(themeMode = ThemeMode.LIGHT)
            )
            val themeSettings by app.container.themeRepository.settings.collectAsStateWithLifecycle()
            val adaptiveTier by app.container.adaptiveQualityMonitor.effectiveTier.collectAsStateWithLifecycle()

            androidx.compose.runtime.DisposableEffect(Unit) {
                app.container.adaptiveQualityMonitor.attach(this@MainActivity)
                onDispose { app.container.adaptiveQualityMonitor.detach() }
            }
            LaunchedEffect(settings.effectsQuality) {
                app.container.adaptiveQualityMonitor.setUserPreference(settings.effectsQuality)
            }
            currentRefreshMode = settings.refreshRateMode
            var lastMotionBoostMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var isMotionActive by remember { mutableStateOf(true) }
            val boostRefresh: () -> Unit = remember {
                {
                    lastMotionBoostMs = System.currentTimeMillis()
                    if (!isMotionActive) isMotionActive = true
                }
            }

            LaunchedEffect(settings.refreshRateMode, refreshCapability, isMotionActive) {
                RefreshRateController.applyRefreshRate(
                    activity = this@MainActivity,
                    mode = settings.refreshRateMode,
                    capability = refreshCapability,
                    isActiveMotion = isMotionActive
                )
            }

            LaunchedEffect(lastMotionBoostMs, settings.refreshRateMode) {
                if (settings.refreshRateMode == com.tikk.app.data.preferences.RefreshRateMode.AUTO) {
                    isMotionActive = true
                    delay(2000L)
                    if (System.currentTimeMillis() - lastMotionBoostMs >= 1950L) {
                        isMotionActive = false
                    }
                }
            }

            var showSplash by remember { mutableStateOf(!ColdStartTracker.hasPlayedIntro) }
            var secretToast by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(secretToast) {
                if (secretToast != null) {
                    delay(3000L)
                    secretToast = null
                }
            }

            // K.9: If Android system backup already restored user tasks, skip onboarding
            LaunchedEffect(settings.hasCompletedOnboarding) {
                if (!settings.hasCompletedOnboarding && app.container.repository.hasUserTasks()) {
                    app.container.userPreferences.setOnboardingCompleted(true)
                }
            }

            val effectsProfile = remember(settings.effectsQuality, app.container.deviceCapabilities) {
                com.tikk.app.util.EffectsProfile.resolve(
                    capabilities = app.container.deviceCapabilities,
                    userQuality = settings.effectsQuality,
                    safeMode = com.tikk.app.util.CrashLogger.isSafeMode
                )
            }
            CompositionLocalProvider(
                LocalRefreshRateBoost provides boostRefresh,
                LocalAdaptiveQuality provides adaptiveTier,
                com.tikk.app.util.LocalEffects provides effectsProfile,
                LocalBloopStyle provides settings.bloopStyle,
                LocalOnDizzyUnlock provides {
                    scope.launch {
                        val newly = app.container.userPreferences.unlockSecret("crown_bloop")
                        if (newly) {
                            secretToast = "Secret unlocked: Crown Bloop"
                        }
                    }
                }
            ) {
            TikkTheme(themeMode = themeSettings.darkMode, palette = themeSettings.selectedTheme) {
                val rootHazeState = remember { HazeState() }
                val density = androidx.compose.ui.platform.LocalDensity.current
                val snowState = remember(density) { com.tikk.app.ui.components.SnowState(density.density) }
                val isWinterSnow = themeSettings.selectedTheme == com.tikk.app.ui.theme.AppThemePalette.WINTER
                val snowFlakes = themeSettings.snowIntensity.flakeCount.coerceAtMost(effectsProfile.maxSnowFlakes)
                androidx.compose.runtime.CompositionLocalProvider(
                    com.tikk.app.ui.components.LocalSnowState provides (if (isWinterSnow) snowState else null)
                ) {
                com.tikk.app.ui.components.SnowLayer(
                    state = snowState,
                    enabled = isWinterSnow,
                    snowOnCards = themeSettings.snowOnCards,
                    tiltEffects = themeSettings.tiltEffects && effectsProfile.snowTiltEnabled,
                    reduceMotion = settings.reduceMotion,
                    flakeCount = snowFlakes,
                    secondsToFull = themeSettings.snowIntensity.secondsToFull,
                    onPointerReadOnly = boostRefresh
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    GlassBackgroundBlobs(
                        reduceMotion = settings.reduceMotion,
                        modifier = Modifier.haze(state = rootHazeState)
                    )

                    if (!settings.hasCompletedOnboarding) {
                        val backupVm: BackupRestoreViewModel = viewModel(factory = BackupRestoreViewModel.Factory(app))
                        val backupState by backupVm.uiState.collectAsStateWithLifecycle()
                        OnboardingScreen(
                            reduceMotion = settings.reduceMotion,
                            onSaveName = { name ->
                                scope.launch { app.container.userPreferences.setUserName(name) }
                            },
                            onRestoreBackupUri = { uri -> backupVm.inspectBackupUri(uri) },
                            onFinish = {
                                scope.launch {
                                    app.container.userPreferences.setOnboardingCompleted(true)
                                }
                            }
                        )
                        if (backupState.preview != null || backupState.pendingEncryptedBytes != null) {
                            BackupRestoreScreen(
                                uiState = backupState,
                                hazeState = rootHazeState,
                                reduceMotion = settings.reduceMotion,
                                onBack = { backupVm.dismissPreview(); backupVm.cancelPasswordPrompt() },
                                onRefreshFolder = backupVm::refreshFolderList,
                                onFolderPicked = backupVm::onFolderPicked,
                                onAutoBackupChange = backupVm::setAutoBackup,
                                onPasswordProtectedChange = backupVm::setPasswordProtected,
                                onRestoreGapChange = backupVm::setRestoreGapProtection,
                                onExportBackup = backupVm::exportBackupToUri,
                                onExportCsv = backupVm::exportCsvToUri,
                                onInspectBackupUri = backupVm::inspectBackupUri,
                                onSubmitPassword = backupVm::submitDecryptionPassword,
                                onCancelPassword = backupVm::cancelPasswordPrompt,
                                onConfirmRestore = backupVm::confirmRestore,
                                onDismissPreview = backupVm::dismissPreview,
                                onDismissOutcome = {
                                    backupVm.dismissRestoreOutcome()
                                    scope.launch { app.container.userPreferences.setOnboardingCompleted(true) }
                                },
                                onClearMessage = backupVm::clearMessage
                            )
                        }
                    } else {
                        TikkRoot(
                            app = app,
                            settings = settings,
                            hazeState = rootHazeState,
                            maxRefreshRateHz = refreshCapability.maxRefreshRateHz,
                            incomingShareTitle = incomingShareTitle,
                            incomingShareNotes = incomingShareNotes,
                            incomingShortcutAction = incomingShortcutAction,
                            onConsumeIncoming = {
                                incomingShareTitle = null
                                incomingShareNotes = null
                                incomingShortcutAction = null
                            }
                        )
                    }

                    secretToast?.let { toastText ->
                        androidx.compose.material3.Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 56.dp)
                        ) {
                            Text(
                                text = toastText,
                                style = MaterialTheme.typography.labelLarge,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (showSplash) {
                        BloopSplashOverlay(
                            reduceMotion = settings.reduceMotion,
                            onFinished = { showSplash = false }
                        )
                    }
                }
                }
                }
            }
            }
        }
    }
}

@Composable
private fun TikkRoot(
    app: TikkApplication,
    settings: AppSettings,
    hazeState: HazeState,
    maxRefreshRateHz: Int,
    incomingShareTitle: String?,
    incomingShareNotes: String?,
    incomingShortcutAction: String?,
    onConsumeIncoming: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    com.tikk.app.ui.components.LocalSnowState.current?.currentRoute = currentRoute ?: "home"

    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app))
    val plansViewModel: PlansViewModel = viewModel(factory = PlansViewModel.Factory(app))
    val statsViewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory(app))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(app))

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val plansState by plansViewModel.uiState.collectAsStateWithLifecycle()
    val isSnowstormActive by homeViewModel.snowstormActive.collectAsStateWithLifecycle()
    val isWish1111 by homeViewModel.wish1111Active.collectAsStateWithLifecycle()
    var showDvdBloop by remember { mutableStateOf(false) }

    // On resume, check if the local date changed and trigger rollover
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val nowToday = LocalDate.now(app.container.clock)
                homeViewModel.onDateRollover(nowToday)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Birthday check
    LaunchedEffect(settings.birthdayMonthDay) {
        val mmDd = settings.birthdayMonthDay ?: return@LaunchedEffect
        val todayMmDd = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM-dd"))
        if (mmDd == todayMmDd) {
            app.container.userPreferences.unlockSecret("birthday_bloop")
        }
    }

    // Shake 3x on Home -> DVD Bloop
    val contextForSensor = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.DisposableEffect(currentRoute) {
        if (currentRoute != TabRoute.Home.route) return@DisposableEffect onDispose {}
        val sm = contextForSensor.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager
        val accel = sm?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
        if (sm == null || accel == null) return@DisposableEffect onDispose {}
        var shakeCount = 0
        var lastShakeMs = 0L
        val listener = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(event: android.hardware.SensorEvent) {
                val mag = kotlin.math.sqrt(
                    event.values[0] * event.values[0] +
                        event.values[1] * event.values[1] +
                        event.values[2] * event.values[2]
                )
                if (mag > 22f) {
                    val now = System.currentTimeMillis()
                    if (now - lastShakeMs > 300L) {
                        if (now - lastShakeMs > 2000L) shakeCount = 0
                        shakeCount++
                        lastShakeMs = now
                        if (shakeCount >= 3) {
                            shakeCount = 0
                            showDvdBloop = true
                        }
                    }
                }
            }
            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, accel, android.hardware.SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    var showAddSheet by rememberSaveable { mutableStateOf(settings.resume.isAddSheetOpen) }
    var draftTitle by rememberSaveable { mutableStateOf(settings.resume.draftTitle) }
    var scrollIdx by rememberSaveable { mutableIntStateOf(settings.resume.scrollIndex) }
    var scrollOff by rememberSaveable { mutableIntStateOf(settings.resume.scrollOffset) }
    var restoredOnce by rememberSaveable { mutableStateOf(false) }

    // Restore exact screen/week/day on cold start if opened within 12 hours
    LaunchedEffect(settings.resume.lastActiveMillis) {
        if (restoredOnce || settings.resume.lastActiveMillis == 0L) return@LaunchedEffect
        restoredOnce = true
        val elapsedMs = System.currentTimeMillis() - settings.resume.lastActiveMillis
        val within12Hours = elapsedMs <= 12L * 3_600_000L
        if (within12Hours) {
            settings.resume.weekStartEpochDay?.let {
                homeViewModel.jumpToWeek(LocalDate.ofEpochDay(it))
            }
            val savedRoute = settings.resume.route
            if (savedRoute.isNotBlank() && savedRoute != TabRoute.Home.route) {
                runCatching { navController.navigate(savedRoute) }
            }
        } else {
            homeViewModel.expandToday()
        }
    }

    // Debounced (300ms) resume snapshot persistence
    LaunchedEffect(
        currentRoute,
        homeState.weekStart,
        homeState.expandedDate,
        scrollIdx,
        scrollOff,
        draftTitle,
        showAddSheet
    ) {
        delay(300L)
        app.container.userPreferences.saveResumeSnapshot(
            ResumeSnapshot(
                route = currentRoute ?: TabRoute.Home.route,
                weekStartEpochDay = homeState.weekStart.toEpochDay(),
                expandedDateEpochDay = homeState.expandedDate?.toEpochDay(),
                scrollIndex = scrollIdx,
                scrollOffset = scrollOff,
                draftTitle = draftTitle,
                isAddSheetOpen = showAddSheet
            )
        )
    }

    val tabs = listOf(TabRoute.Home, TabRoute.Plans, TabRoute.Stats, TabRoute.Settings)
    val isSelectionMode = currentRoute == TabRoute.Home.route && homeState.selectedTaskIds.isNotEmpty()
    val showBottomBar = currentRoute in tabs.map { it.route } && !isSelectionMode
    val isDark = LocalTikkColors.current.isDark
    val dbIntegrityAlert by app.container.databaseIntegrityAlert.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        if (dbIntegrityAlert) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { app.container.dismissDatabaseIntegrityAlert() },
                title = { Text("Database check") },
                text = {
                    Text("Tikk noticed a storage issue on startup. You can restore from your latest automatic backup to keep your tasks safe.")
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            app.container.dismissDatabaseIntegrityAlert()
                            navController.navigate("backup_restore")
                        }
                    ) {
                        Text("Open Backup & Restore")
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { app.container.dismissDatabaseIntegrityAlert() }
                    ) {
                        Text("Dismiss")
                    }
                }
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = TabRoute.Home.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(TabRoute.Home.route) {
                    HomeScreen(
                        uiState = homeState,
                        hazeState = hazeState,
                        soundPlayer = app.container.soundPlayer,
                        ongoingNotifEnabled = settings.notifications.ongoingProgressEnabled,
                        themeMode = settings.themeMode,
                        onThemeModeChange = settingsViewModel::setThemeMode,
                        initialScrollIndex = scrollIdx,
                        initialScrollOffset = scrollOff,
                        onScrollChanged = { i, o ->
                            scrollIdx = i
                            scrollOff = o
                        },
                        onDateRollover = homeViewModel::onDateRollover,
                        onShiftWeek = homeViewModel::shiftWeek,
                        onJumpToWeek = homeViewModel::jumpToWeek,
                        onToggleExpandedDay = homeViewModel::toggleExpandedDay,
                        onExpandToday = homeViewModel::expandToday,
                        onAddTaskInline = homeViewModel::addTaskInline,
                        onToggleTaskDone = homeViewModel::toggleTaskDone,
                        onDeleteTask = homeViewModel::deleteTask,
                        onDeleteRecurringTask = homeViewModel::deleteRecurringTask,
                        onUndoDelete = homeViewModel::undoDelete,
                        onToggleTaskSelection = homeViewModel::toggleTaskSelection,
                        onSelectTasks = homeViewModel::selectTasks,
                        onClearSelection = homeViewModel::clearSelection,
                        onMarkTasksDoneBatch = homeViewModel::markTasksDone,
                        onMoveTasksBatch = homeViewModel::moveTasksToDate,
                        onDeleteTasksBatch = homeViewModel::deleteTasksBatch,
                        onUndoBatchDelete = homeViewModel::undoBatchDelete,
                        onReorderTasks = homeViewModel::reorderTasks,
                        onOpenTaskDetail = { taskId -> navController.navigate("task/$taskId") },
                        onDismissConfetti = homeViewModel::dismissConfetti,
                        onDismissDayCelebration = homeViewModel::dismissDayCelebration,
                        onDismissWeekCelebration = homeViewModel::dismissWeekCelebration,
                        onFinishHungryBloop = homeViewModel::finishHungryBloop,
                        isCoolFlame = settings.coolFlameDate == LocalDate.now().toString(),
                        onCoolFlameTrigger = homeViewModel::triggerCoolFlame,
                        onOpenWrapped = { yr -> navController.navigate("wrapped/$yr") },
                        onMoveTaskToToday = homeViewModel::moveTaskToToday,
                    )
                }

                composable(TabRoute.Plans.route) {
                    PlansScreen(
                        uiState = plansState,
                        hazeState = hazeState,
                        hapticsEnabled = settings.hapticsEnabled,
                        reduceMotion = settings.reduceMotion,
                        onAddPlan = plansViewModel::addPlan,
                        onAddMilestone = plansViewModel::addMilestone,
                        onToggleMilestone = plansViewModel::toggleMilestone,
                        onScheduleMilestone = plansViewModel::scheduleMilestone,
                        onScheduleTask = plansViewModel::scheduleTaskToDate,
                        onDeletePlan = plansViewModel::deletePlan,
                        onToggleAchievedExpanded = plansViewModel::toggleAchievedExpanded,
                        onDismissCelebration = plansViewModel::dismissCelebration
                    )
                }

                composable(TabRoute.Stats.route) {
                    val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
                    StatsScreen(
                        uiState = statsState,
                        hazeState = hazeState,
                        reduceMotion = settings.reduceMotion,
                        onRangeChange = statsViewModel::setRange,
                        onShiftPeriod = statsViewModel::shiftPeriod,
                        onOpenWrapped = { yr -> navController.navigate("wrapped/$yr") }
                    )
                }

                composable(TabRoute.Settings.route) {
                    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        uiState = settingsState,
                        onUserNameChange = settingsViewModel::setUserName,
                        onThemeModeChange = app.container.themeRepository::setDarkMode,
                        onStreakRuleChange = settingsViewModel::setStreakOnly100Percent,
                        onHapticsChange = settingsViewModel::setHapticsEnabled,
                        onSoundsChange = settingsViewModel::setSoundsEnabled,
                        onReduceMotionChange = settingsViewModel::setReduceMotion,
                        onOngoingProgressChange = settingsViewModel::setOngoingProgressEnabled,
                        onEveningNudgeChange = settingsViewModel::setEveningNudgeEnabled,
                        onStreakAtRiskChange = settingsViewModel::setStreakAtRiskEnabled,
                        onMorningPlanChange = settingsViewModel::setMorningPlanEnabled,
                        onMissedTasksChange = settingsViewModel::setMissedTasksEnabled,
                        onPlanDeadlinesChange = settingsViewModel::setPlanDeadlinesEnabled,
                        onWeekStartsSundayChange = settingsViewModel::setWeekStartsSunday,
                        onEndOfDayAlertChange = settingsViewModel::setEndOfDayAlertEnabled,
                        onEndOfDayTimeChange = settingsViewModel::setEndOfDayTime,
                        onAutoCheckUpdatesChange = settingsViewModel::setAutoCheckUpdates,
                        onCheckForUpdates = settingsViewModel::checkForUpdates,
                        onDownloadUpdate = settingsViewModel::downloadAndInstallUpdate,
                        onDismissUpdate = settingsViewModel::dismissUpdateDialog,
                        maxRefreshRateHz = maxRefreshRateHz,
                        onRefreshRateModeChange = settingsViewModel::setRefreshRateMode,
                        onEffectsQualityChange = settingsViewModel::setEffectsQuality,
                        onThemePaletteChange = app.container.themeRepository::setTheme,
                        onWinterSnowIntensityChange = app.container.themeRepository::setSnowIntensity,
                        onWinterSnowOnCardsChange = app.container.themeRepository::setSnowOnCards,
                        onWinterTiltEffectsChange = app.container.themeRepository::setTiltEffects,
                        onNlpTimeDefaultsChange = settingsViewModel::setNlpTimeDefaults,
                        onCarryOverChange = settingsViewModel::setCarryOverUnfinishedTasks,
                        onOpenDebugTasks = { navController.navigate("debug_tasks") },
                        onBirthdayChange = settingsViewModel::setBirthdayMonthDay,
                        onBloopStyleChange = settingsViewModel::setBloopStyle,
                        onUnlockHarishSecret = settingsViewModel::unlockHarishSecret,
                        onOpenPlayground = { navController.navigate("bloop_playground") },
                        onOpenBackupRestore = { navController.navigate("backup_restore") },
                        onExportCrashLog = settingsViewModel::exportCrashLog,
                        onClearCompleted = settingsViewModel::clearCompletedTasks,
                        onDeleteAllPlans = settingsViewModel::deleteAllPlans,
                        onResetApp = {
                            settingsViewModel.resetApp {
                                navController.navigate(TabRoute.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        },
                        onClearStatus = settingsViewModel::clearStatusMessage
                    )
                }

                composable("backup_restore") {
                    val backupVm: BackupRestoreViewModel = viewModel(factory = BackupRestoreViewModel.Factory(app))
                    val backupState by backupVm.uiState.collectAsStateWithLifecycle()
                    BackupRestoreScreen(
                        uiState = backupState,
                        hazeState = hazeState,
                        reduceMotion = settings.reduceMotion,
                        onBack = { navController.popBackStack() },
                        onRefreshFolder = backupVm::refreshFolderList,
                        onFolderPicked = backupVm::onFolderPicked,
                        onAutoBackupChange = backupVm::setAutoBackup,
                        onPasswordProtectedChange = backupVm::setPasswordProtected,
                        onRestoreGapChange = backupVm::setRestoreGapProtection,
                        onExportBackup = backupVm::exportBackupToUri,
                        onExportCsv = backupVm::exportCsvToUri,
                        onInspectBackupUri = backupVm::inspectBackupUri,
                        onSubmitPassword = backupVm::submitDecryptionPassword,
                        onCancelPassword = backupVm::cancelPasswordPrompt,
                        onConfirmRestore = backupVm::confirmRestore,
                        onDismissPreview = backupVm::dismissPreview,
                        onDismissOutcome = backupVm::dismissRestoreOutcome,
                        onClearMessage = backupVm::clearMessage
                    )
                }

                composable("bloop_playground") {
                    val scopeForEgg = rememberCoroutineScope()
                    BloopPlaygroundScreen(
                        onBack = { navController.popBackStack() },
                        onUnlockPixelBloop = {
                            scopeForEgg.launch {
                                app.container.userPreferences.unlockSecret("pixel_bloop")
                            }
                        }
                    )
                }

                composable("debug_tasks") {
                    com.tikk.app.ui.settings.DebugTasksScreen(
                        repository = app.container.repository,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "wrapped/{year}",
                    arguments = listOf(navArgument("year") { type = NavType.IntType })
                ) { entry ->
                    val year = entry.arguments?.getInt("year") ?: LocalDate.now().year
                    var summary by remember(year) { mutableStateOf<com.tikk.app.domain.WrappedSummary?>(null) }
                    LaunchedEffect(year) {
                        val tasks = app.container.repository.getAllTasksWithSubtasks()
                        val lists = app.container.repository.getAllLists()
                        val stats = app.container.repository.getAllDailyStats()
                        val plans = app.container.repository.getAllPlansWithMilestones()
                        summary = com.tikk.app.domain.WrappedCalculator.compute(
                            year = year,
                            tasks = tasks,
                            lists = lists,
                            stats = stats,
                            plans = plans,
                            only100PercentStreak = settings.streakOnly100Percent
                        )
                    }
                    summary?.let { s ->
                        com.tikk.app.ui.wrapped.WrappedScreen(
                            summary = s,
                            hazeState = hazeState,
                            reduceMotion = settings.reduceMotion,
                            onClose = { navController.popBackStack() }
                        )
                    }
                }

                composable(
                    route = "task/{taskId}",
                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                ) { entry ->
                    val taskId = entry.arguments?.getLong("taskId") ?: return@composable
                    val detailViewModel: TaskDetailViewModel = viewModel(
                        factory = TaskDetailViewModel.Factory(app, taskId)
                    )
                    val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
                    TaskDetailScreen(
                        uiState = detailState,
                        hazeState = hazeState,
                        onBack = { navController.popBackStack() },
                        onUpdateTask = detailViewModel::updateTaskDetails,
                        onToggleTaskDone = detailViewModel::toggleTaskDone,
                        onAddSubtask = detailViewModel::addSubtask,
                        onToggleSubtask = detailViewModel::toggleSubtask,
                        onDeleteSubtask = detailViewModel::deleteSubtask,
                        onSaveAll = detailViewModel::saveAllChanges,
                        onDeleteTask = {
                            detailViewModel.deleteTask {
                                navController.popBackStack()
                            }
                        }
                    )
                }
            }
        }

        if (showDvdBloop) {
            LaunchedEffect(Unit) {
                app.container.userPreferences.unlockSecret("dvd_bloop")
            }
            com.tikk.app.ui.components.DvdBloopOverlay(
                visible = true,
                reduceMotion = settings.reduceMotion,
                onFinished = { showDvdBloop = false }
            )
        }

        if (isSnowstormActive) {
            val stormDensity = androidx.compose.ui.platform.LocalDensity.current
            val stormState = remember(stormDensity) { com.tikk.app.ui.components.SnowState(stormDensity.density) }
            com.tikk.app.ui.components.SnowLayer(
                state = stormState,
                enabled = true,
                snowOnCards = false,
                tiltEffects = true,
                reduceMotion = settings.reduceMotion,
                flakeCount = 70
            ) {}
        }

        if (isWish1111) {
            androidx.compose.material3.Surface(
                shape = CircleShape,
                color = LocalTikkColors.current.accent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
                    .zIndex(6f)
            ) {
                Text(
                    text = "Make a wish",
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        StatusIslandHost(
            controller = app.container.islandController,
            darkTheme = isDark,
            reduceMotion = settings.reduceMotion,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f),
            bloop = { done ->
                val miniController = rememberBloopController(if (done) BloopMood.Cheering else BloopMood.Waking)
                LaunchedEffect(done) {
                    if (done) {
                        miniController.setMood(BloopMood.Cheering)
                        miniController.react(BloopReaction.HappyPop)
                    } else {
                        miniController.setMood(BloopMood.Waking)
                    }
                }
                Bloop(
                    controller = miniController,
                    size = 36.dp,
                    showSpeech = false,
                    reduceMotionOverride = settings.reduceMotion
                )
            }
        )

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
            ) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
            ) { it } + fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            FloatingGlassNavRow(
                tabs = tabs,
                currentRoute = currentRoute,
                isSheetOpen = showAddSheet,
                hazeState = hazeState,
                reduceMotion = settings.reduceMotion,
                onSelectTab = { tab ->
                    if (currentRoute != tab.route) {
                        if (tab == TabRoute.Home) {
                            val popped = navController.popBackStack(TabRoute.Home.route, inclusive = false)
                            if (!popped) {
                                navController.navigate(TabRoute.Home.route) {
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                },
                onAddClick = { showAddSheet = !showAddSheet }
            )
        }
    }

    var shareNotesDraft by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(incomingShareTitle, incomingShareNotes, incomingShortcutAction) {
        if (incomingShareTitle != null) {
            draftTitle = incomingShareTitle
            shareNotesDraft = incomingShareNotes
            showAddSheet = true
            onConsumeIncoming()
        } else if (incomingShortcutAction != null) {
            when (incomingShortcutAction) {
                "com.tikk.app.ACTION_SHORTCUT_TODAY" -> {
                    navController.navigate(TabRoute.Home.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                    homeViewModel.expandToday()
                }
                "com.tikk.app.ACTION_SHORTCUT_START_PLAN" -> {
                    navController.navigate(TabRoute.Plans.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
            }
            onConsumeIncoming()
        }
    }

    if (showAddSheet) {
        AddTaskSheet(
            lists = homeState.lists,
            initialListId = TikkDatabase.TODAY_LIST_ID,
            initialDueDate = homeState.expandedDate ?: LocalDate.now(),
            initialTitle = draftTitle,
            initialNotes = shareNotesDraft,
            timeDefaults = com.tikk.app.domain.NlpTimeDefaults(
                morningHour = settings.nlpMorningHour,
                afternoonHour = settings.nlpAfternoonHour,
                eveningHour = settings.nlpEveningHour,
                nightHour = settings.nlpNightHour
            ),
            onTitleDraftChange = { draftTitle = it },
            reduceMotion = settings.reduceMotion,
            onDismiss = {
                showAddSheet = false
                shareNotesDraft = null
            },
            onAddTask = { listId, title, notes, due, rem, prio, subs, rec ->
                draftTitle = ""
                shareNotesDraft = null
                homeViewModel.addTask(listId, title, notes, due, rem, prio, subs, rec)
            }
        )
    }
}

@Composable
private fun FloatingGlassNavRow(
    tabs: List<TabRoute>,
    currentRoute: String?,
    isSheetOpen: Boolean,
    hazeState: HazeState,
    reduceMotion: Boolean,
    onSelectTab: (TabRoute) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    val addInteraction = remember { MutableInteractionSource() }
    val isAddPressed by addInteraction.collectIsPressedAsState()
    val addCornerRadius by animateDpAsState(
        targetValue = if (isAddPressed) 16.dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "addMorph"
    )
    val plusRotation by animateFloatAsState(
        targetValue = if (isSheetOpen) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "plusRotate"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .snowSurface(com.tikk.app.ui.components.LocalSnowState.current, "global/nav_bar", 30.dp)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    cornerRadius = 30.dp
                )
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = if (reduceMotion) {
                    spring(stiffness = Spring.StiffnessHigh)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                },
                label = "pillSlide"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        cornerRadius = 26.dp,
                        stronger = false
                    )
                    .background(colors.accent.copy(alpha = 0.12f))
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val tint = if (selected) colors.accent else colors.textSecondary
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected && !reduceMotion) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                        label = "tabIconMagnify"
                    )
                    val gearRotation by animateFloatAsState(
                        targetValue = if (selected && tab == TabRoute.Settings && !reduceMotion) 45f else 0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                        label = "gearRotate"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        TikkIcon(
                            resId = tab.iconRes,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    rotationZ = gearRotation
                                }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.sp
                            ),
                            color = tint
                        )
                    }
                }
            }
        }

        val addShape = RoundedCornerShape(addCornerRadius)
        Box(
            modifier = Modifier
                .size(56.dp)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = addShape,
                    cornerRadius = addCornerRadius
                )
                .clickable(
                    interactionSource = addInteraction,
                    indication = null,
                    onClick = onAddClick
                ),
            contentAlignment = Alignment.Center
        ) {
            TikkIcon(
                resId = AppIcons.Plus,
                contentDescription = if (isSheetOpen) "Close" else "Add task",
                tint = colors.accent,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = plusRotation }
            )
        }
    }
}
