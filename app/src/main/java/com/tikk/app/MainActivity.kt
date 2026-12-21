package com.tikk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.AppSettings
import com.tikk.app.ui.components.AddTaskSheet
import com.tikk.app.ui.components.GlassBackgroundBlobs
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.home.HomeScreen
import com.tikk.app.ui.home.HomeViewModel
import com.tikk.app.ui.mascot.BloopPlaygroundScreen
import com.tikk.app.ui.onboarding.OnboardingScreen
import com.tikk.app.ui.settings.SettingsScreen
import com.tikk.app.ui.settings.SettingsViewModel
import com.tikk.app.ui.splash.BloopSplashOverlay
import com.tikk.app.ui.stats.StatsScreen
import com.tikk.app.ui.stats.StatsViewModel
import com.tikk.app.ui.task.TaskDetailScreen
import com.tikk.app.ui.task.TaskDetailViewModel
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.ui.theme.TikkTheme
import com.tikk.app.ui.week.WeekScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch
import java.time.LocalDate

private sealed class TabRoute(val route: String, val label: String, val icon: ImageVector) {
    data object Home : TabRoute("home", "Home", Icons.Rounded.Home)
    data object Week : TabRoute("week", "Week", Icons.Rounded.DateRange)
    data object Stats : TabRoute("stats", "Stats", Icons.Rounded.Info)
    data object Settings : TabRoute("settings", "Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as TikkApplication

        setContent {
            val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(themeMode = ThemeMode.LIGHT)
            )
            var showSplash by remember { mutableStateOf(true) }
            val scope = rememberCoroutineScope()

            TikkTheme(themeMode = settings.themeMode) {
                val rootHazeState = remember { HazeState() }
                Box(modifier = Modifier.fillMaxSize()) {
                    GlassBackgroundBlobs(
                        reduceMotion = settings.reduceMotion,
                        modifier = Modifier.haze(state = rootHazeState)
                    )

                    if (!settings.hasCompletedOnboarding) {
                        OnboardingScreen(
                            reduceMotion = settings.reduceMotion,
                            onFinish = {
                                scope.launch {
                                    app.container.userPreferences.setOnboardingCompleted(true)
                                }
                            }
                        )
                    } else {
                        TikkRoot(app = app, settings = settings, hazeState = rootHazeState)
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

@Composable
private fun TikkRoot(app: TikkApplication, settings: AppSettings, hazeState: HazeState) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app))
    val statsViewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory(app))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(app))

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }

    val tabs = listOf(TabRoute.Home, TabRoute.Week, TabRoute.Stats, TabRoute.Settings)
    val showBottomBar = currentRoute in tabs.map { it.route }

    Box(modifier = Modifier.fillMaxSize()) {
        // Content layer (sibling of GlassBackgroundBlobs so hazeChild cards never nest inside haze)
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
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
                        onShiftWeek = homeViewModel::shiftWeek,
                        onJumpToWeek = homeViewModel::jumpToWeek,
                        onToggleExpandedDay = homeViewModel::toggleExpandedDay,
                        onExpandToday = homeViewModel::expandToday,
                        onAddTaskInline = homeViewModel::addTaskInline,
                        onToggleTaskDone = homeViewModel::toggleTaskDone,
                        onDeleteTask = homeViewModel::deleteTask,
                        onUndoDelete = homeViewModel::undoDelete,
                        onReorderTasks = homeViewModel::reorderTasks,
                        onOpenTaskDetail = { taskId -> navController.navigate("task/$taskId") },
                        onOpenSettings = {
                            navController.navigate(TabRoute.Settings.route) {
                                popUpTo(TabRoute.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onDismissConfetti = homeViewModel::dismissConfetti
                    )
                }

                composable(TabRoute.Week.route) {
                    WeekScreen(
                        uiState = homeState,
                        onShiftWeek = homeViewModel::shiftWeek,
                        onToggleExpandedDay = homeViewModel::toggleExpandedDay,
                        onAddTaskInline = homeViewModel::addTaskInline,
                        onToggleTaskDone = homeViewModel::toggleTaskDone,
                        onDeleteTask = homeViewModel::deleteTask,
                        onReorderTasks = homeViewModel::reorderTasks,
                        onOpenTaskDetail = { taskId -> navController.navigate("task/$taskId") }
                    )
                }

                composable(TabRoute.Stats.route) {
                    val statsState by statsViewModel.uiState.collectAsStateWithLifecycle()
                    StatsScreen(
                        uiState = statsState,
                        hazeState = hazeState,
                        reduceMotion = settings.reduceMotion
                    )
                }

                composable(TabRoute.Settings.route) {
                    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        uiState = settingsState,
                        onUserNameChange = settingsViewModel::setUserName,
                        onThemeModeChange = settingsViewModel::setThemeMode,
                        onStreakRuleChange = settingsViewModel::setStreakOnly100Percent,
                        onHapticsChange = settingsViewModel::setHapticsEnabled,
                        onSoundsChange = settingsViewModel::setSoundsEnabled,
                        onReduceMotionChange = settingsViewModel::setReduceMotion,
                        onOpenPlayground = { navController.navigate("bloop_playground") },
                        onExportBackup = settingsViewModel::exportBackup,
                        onRestoreBackup = settingsViewModel::restoreBackup,
                        onClearStatus = settingsViewModel::clearStatusMessage
                    )
                }

                composable("bloop_playground") {
                    BloopPlaygroundScreen(onBack = { navController.popBackStack() })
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
                        onBack = { navController.popBackStack() },
                        onUpdateTask = detailViewModel::updateTaskDetails,
                        onToggleTaskDone = detailViewModel::toggleTaskDone,
                        onAddSubtask = detailViewModel::addSubtask,
                        onToggleSubtask = detailViewModel::toggleSubtask,
                        onDeleteSubtask = detailViewModel::deleteSubtask,
                        onDeleteTask = {
                            detailViewModel.deleteTask {
                                navController.popBackStack()
                            }
                        }
                    )
                }
            }
        }

        // 3.6 Floating Glass Bottom Bar + Separate Floating Glass "+" Circle
        if (showBottomBar) {
            FloatingGlassNavRow(
                tabs = tabs,
                currentRoute = currentRoute,
                hazeState = hazeState,
                reduceMotion = settings.reduceMotion,
                onSelectTab = { tab ->
                    if (currentRoute != tab.route) {
                        navController.navigate(tab.route) {
                            popUpTo(TabRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                onAddClick = { showAddSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            )
        }
    }

    if (showAddSheet) {
        AddTaskSheet(
            lists = homeState.lists,
            initialListId = TikkDatabase.TODAY_LIST_ID,
            initialDueDate = homeState.expandedDate ?: LocalDate.now(),
            reduceMotion = settings.reduceMotion,
            onDismiss = { showAddSheet = false },
            onAddTask = homeViewModel::addTask
        )
    }
}

@Composable
private fun FloatingGlassNavRow(
    tabs: List<TabRoute>,
    currentRoute: String?,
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

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Floating glass capsule
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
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

            // Sliding inner glass pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.14f))
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val tint = if (selected) colors.accent else colors.textSecondary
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
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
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

        // Separate floating glass "+" circle (morphs circle -> squircle on press)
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
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add task",
                tint = colors.accent,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
