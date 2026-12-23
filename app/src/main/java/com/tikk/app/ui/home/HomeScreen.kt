package com.tikk.app.ui.home

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tikk.app.R
import com.tikk.app.ui.components.BoldDaysList
import com.tikk.app.ui.components.ConfettiOverlay
import com.tikk.app.ui.components.DayCompleteOverlay
import com.tikk.app.ui.components.HungryBloopOverlay
import com.tikk.app.ui.components.StreakHeroCard
import com.tikk.app.ui.components.SunMoonThemeButton
import com.tikk.app.ui.components.WeekCompleteOverlay
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopMoods
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.LavenderBlob
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.PeachTint
import com.tikk.app.ui.theme.ThemeMode
import com.tikk.app.util.BloopSoundPlayer
import com.tikk.app.util.NotificationManagerHelper
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    hazeState: HazeState?,
    soundPlayer: BloopSoundPlayer,
    ongoingNotifEnabled: Boolean,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    onScrollChanged: (Int, Int) -> Unit = { _, _ -> },
    onDateRollover: (LocalDate) -> Unit = {},
    onShiftWeek: (Long) -> Unit,
    onJumpToWeek: (LocalDate) -> Unit,
    onToggleExpandedDay: (LocalDate) -> Unit,
    onExpandToday: () -> Unit,
    onAddTaskInline: (LocalDate, String) -> Unit,
    onToggleTaskDone: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onDeleteRecurringTask: (com.tikk.app.data.entities.Task, com.tikk.app.data.entities.RecurrenceScope) -> Unit = { _, _ -> },
    onUndoDelete: () -> Unit,
    onToggleTaskSelection: (Long) -> Unit = {},
    onSelectTasks: (Set<Long>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onMarkTasksDoneBatch: (Set<Long>) -> Unit = {},
    onMoveTasksBatch: (Set<Long>, LocalDate) -> Unit = { _, _ -> },
    onDeleteTasksBatch: (Set<Long>) -> Unit = {},
    onUndoBatchDelete: () -> Unit = {},
    onReorderTasks: (List<Long>) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onDismissConfetti: () -> Unit,
    onDismissDayCelebration: () -> Unit = {},
    onDismissWeekCelebration: () -> Unit = {},
    onFinishHungryBloop: (Long) -> Unit = {},
    isCoolFlame: Boolean = false,
    onCoolFlameTrigger: () -> Unit = {},
    onOpenWrapped: (Int) -> Unit = {},
    onMoveTaskToToday: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var pendingRecurringDelete by remember { mutableStateOf<com.tikk.app.data.entities.Task?>(null) }
    var pendingExpanded by remember { mutableStateOf(true) }

    pendingRecurringDelete?.let { recTask ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingRecurringDelete = null },
            title = { Text("Delete recurring task") },
            text = { Text("Do you want to delete only this occurrence, this and future ones, or the entire series?") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    onDeleteRecurringTask(recTask, com.tikk.app.data.entities.RecurrenceScope.THIS_ONLY)
                    pendingRecurringDelete = null
                }) { Text("Only this one") }
            },
            dismissButton = {
                Row {
                    androidx.compose.material3.TextButton(onClick = {
                        onDeleteRecurringTask(recTask, com.tikk.app.data.entities.RecurrenceScope.THIS_AND_FUTURE)
                        pendingRecurringDelete = null
                    }) { Text("This & future") }
                    androidx.compose.material3.TextButton(onClick = {
                        onDeleteRecurringTask(recTask, com.tikk.app.data.entities.RecurrenceScope.ALL)
                        pendingRecurringDelete = null
                    }) { Text("All") }
                }
            }
        )
    }

    val colors = LocalTikkColors.current
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollIndex,
        initialFirstVisibleItemScrollOffset = initialScrollOffset
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showWeekPicker by remember { mutableStateOf(false) }
    var expandedEarlierDate by remember { mutableStateOf<LocalDate?>(null) }

    // Lifted multi-select state (hides bottom nav bar when active)
    val selectedTaskIds = uiState.selectedTaskIds
    val selectionMode = selectedTaskIds.isNotEmpty()
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = selectionMode) {
        onClearSelection()
    }

    // Midnight rollover watcher
    LaunchedEffect(Unit) {
        var lastKnownDate = LocalDate.now()
        while (true) {
            delay(30_000L)
            val nowDate = LocalDate.now()
            if (nowDate != lastKnownDate) {
                lastKnownDate = nowDate
                onDateRollover(nowDate)
            }
        }
    }

    val bloopController = rememberBloopController(BloopMood.Waking)
    val tickPhrases = stringArrayResource(R.array.bloop_tick_phrases)

    val speechEmpty = stringResource(R.string.bloop_speech_empty)
    val speechZero = stringResource(R.string.bloop_speech_zero)
    val speechLow = stringResource(R.string.bloop_speech_low)
    val speechMid = stringResource(R.string.bloop_speech_mid)
    val speechHigh = stringResource(R.string.bloop_speech_high)
    val speechDone = stringResource(R.string.bloop_speech_done)
    val speechOverdue = stringResource(R.string.bloop_speech_overdue)
    val speechNight = stringResource(R.string.bloop_speech_night)

    val currentMood = BloopMoods.determineMood(
        totalTasks = uiState.todayProgress.totalCount,
        percentage = uiState.todayProgress.percentage,
        hasOverdue = uiState.hasOverdue
    )

    val defaultSpeech = when {
        uiState.currentStreak >= 2 -> "${uiState.currentStreak} days in a row! Keep going"
        currentMood == BloopMood.Empty -> speechEmpty
        currentMood == BloopMood.Sleepy -> speechZero
        currentMood == BloopMood.Waking -> speechLow
        currentMood == BloopMood.Focused -> speechMid
        currentMood == BloopMood.Cheering -> speechHigh
        currentMood == BloopMood.Celebrating -> speechDone
        currentMood == BloopMood.Worried -> speechOverdue
        else -> speechNight
    }

    LaunchedEffect(currentMood) {
        bloopController.setMood(currentMood)
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collectLatest { (idx, off) -> onScrollChanged(idx, off) }
    }

    LaunchedEffect(uiState.todayProgress, ongoingNotifEnabled) {
        NotificationManagerHelper.updateOngoingProgress(
            context = context,
            done = uiState.todayProgress.doneCount,
            total = uiState.todayProgress.totalCount,
            pct = uiState.todayProgress.percentage,
            enabled = ongoingNotifEnabled
        )
    }

    LaunchedEffect(uiState.shouldTriggerConfetti) {
        if (uiState.shouldTriggerConfetti) {
            bloopController.react(BloopReaction.Celebrate)
            soundPlayer.playChime(uiState.soundsEnabled)
        }
    }

    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
        }
    }
    val scrollCollapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 240f).coerceIn(0f, 1f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 96.dp)
                ) { data ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .liquidGlass(
                                hazeState = hazeState,
                                shape = RoundedCornerShape(24.dp),
                                cornerRadius = 24.dp
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = data.visuals.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            data.visuals.actionLabel?.let { label ->
                                TextButton(onClick = { data.performAction() }) {
                                    Text(label, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Top bar: Selection bar OR normal Week pill + Settings button
                item(key = "top_bar") {
                    if (selectionMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedTaskIds.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    val allIds = uiState.rollingDays.flatMap { it.openTasks + it.completedTasks }
                                        .map { it.task.id }.toSet()
                                    onSelectTasks(allIds)
                                }) {
                                    Text("Select all", color = colors.accent)
                                }
                                TextButton(onClick = onClearSelection) {
                                    Text("Cancel", color = colors.textSecondary)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CalmHomeGreeting(userName = uiState.userName)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.pillBlack,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { showWeekPicker = true }
                                ) {
                                    Text(
                                        text = uiState.weekLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.pillText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }

                                SunMoonThemeButton(
                                    currentMode = themeMode,
                                    hazeState = hazeState,
                                    reduceMotion = uiState.reduceMotion,
                                    onSelectMode = onThemeModeChange
                                )
                            }
                        }
                    }
                }

                // Streak Hero (glass card)
                item(key = "streak_hero") {
                    StreakHeroCard(
                        streakCount = uiState.currentStreak,
                        bestStreak = uiState.bestStreak,
                        streakOnly100Percent = uiState.streakOnly100Percent,
                        weekBubbles = uiState.weekBubbles,
                        todayProgress = uiState.todayProgress,
                        bloopController = bloopController,
                        speechText = defaultSpeech,
                        reduceMotion = uiState.reduceMotion,
                        hazeState = hazeState,
                        scrollCollapseFraction = scrollCollapseFraction,
                        onOrbClick = {
                            onExpandToday()
                            scope.launch { listState.animateScrollToItem(3) }
                        },
                        onBloopTap = { soundPlayer.playBoop(uiState.soundsEnabled) },
                        isCoolFlame = isCoolFlame,
                        onCoolFlameTrigger = onCoolFlameTrigger
                    )
                }

                // Tikk Wrapped seasonal card (Dec 15 - Jan 15)
                if (com.tikk.app.domain.WrappedCalculator.isWrappedSeason()) {
                    val wrappedYear = com.tikk.app.domain.WrappedCalculator.activeWrappedYear()
                    item(key = "wrapped_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .liquidGlass(hazeState = hazeState, cornerRadius = 24.dp, stronger = true)
                                .clickable { onOpenWrapped(wrappedYear) }
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Your $wrappedYear in Tikk",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Tap to see your year in review",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Text(
                                    text = "Wrapped →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }

                // Mini stats row (3 soft flat tiles, collapses on scroll)
                item(key = "mini_stats") {
                    AnimatedVisibility(
                        visible = !isScrolled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniStatTile(
                                iconRes = AppIcons.Calendar,
                                number = uiState.doneThisMonth.toString(),
                                caption = "this month",
                                tintColor = colors.accent.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatTile(
                                iconRes = AppIcons.Check,
                                number = uiState.totalAllTime.toString(),
                                caption = "all time",
                                tintColor = PeachTint.copy(alpha = 0.06f),
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatTile(
                                iconRes = AppIcons.Trophy,
                                number = uiState.bestStreak.toString(),
                                caption = "best streak",
                                tintColor = LavenderBlob.copy(alpha = 0.08f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Week header with arrows (replaces horizontal swipe navigation)
                item(key = "week_header") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .liquidGlass(hazeState = hazeState, shape = CircleShape, cornerRadius = 22.dp)
                                    .clickable(enabled = uiState.canGoPrevWeek) {
                                        if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onShiftWeek(-1L)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "‹",
                                    fontSize = 24.sp,
                                    color = if (uiState.canGoPrevWeek) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showWeekPicker = true }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = uiState.weekLabel,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = colors.textPrimary
                                )
                                if (uiState.weekDateRangeLabel.isNotBlank()) {
                                    Text(
                                        text = uiState.weekDateRangeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .liquidGlass(hazeState = hazeState, shape = CircleShape, cornerRadius = 22.dp)
                                    .clickable(enabled = uiState.canGoNextWeek) {
                                        if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onShiftWeek(1L)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "›",
                                    fontSize = 24.sp,
                                    color = if (uiState.canGoNextWeek) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f)
                                )
                            }
                        }

                        if (uiState.isCurrentWeek) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                                Text(
                                    text = "THIS WEEK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accent
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = uiState.weekRelativeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = "Back to this week",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.accent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.12f))
                                        .clickable { onExpandToday() }
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Pending from earlier (linked, NOT moved) — collapsible, hidden when empty
                if (uiState.isCurrentWeek && uiState.overdueTasks.isNotEmpty()) {
                    item(key = "pending_from_earlier") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(hazeState = hazeState, cornerRadius = 22.dp)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { pendingExpanded = !pendingExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pending from earlier (${uiState.overdueTasks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = if (pendingExpanded) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                            }
                            if (pendingExpanded) {
                                uiState.overdueTasks.forEach { item ->
                                    val origLabel = item.task.dueDate?.format(DateTimeFormatter.ofPattern("EEE d MMM")) ?: ""
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onOpenTaskDetail(item.task.id) }
                                        ) {
                                            Text(
                                                text = item.task.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textPrimary,
                                                maxLines = 1
                                            )
                                            if (origLabel.isNotBlank()) {
                                                Text(
                                                    text = origLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Done",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.accent,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.accent.copy(alpha = 0.12f))
                                                    .clickable { onToggleTaskDone(item.task.id, true) }
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                            Text(
                                                text = "Move to today",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceFlat)
                                                    .clickable { onMoveTaskToToday(item.task.id) }
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Rolling days: TODAY first, then next 7 days (animated slide on week change)
                item(key = "rolling_days") {
                    AnimatedContent(
                        targetState = uiState.weekStart to uiState.rollingDays,
                        transitionSpec = {
                            val dir = if (targetState.first.isAfter(initialState.first)) 1 else -1
                            if (uiState.reduceMotion) {
                                fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                            } else {
                                (slideInHorizontally(tween(350)) { it * dir / 2 } + fadeIn(tween(260))) togetherWith
                                    (slideOutHorizontally(tween(350)) { -it * dir / 2 } + fadeOut(tween(220)))
                            }
                        },
                        label = "weekSlide"
                    ) { (_, days) ->
                        BoldDaysList(
                            days = days,
                        expandedDate = uiState.expandedDate,
                        listColorMap = uiState.listColorMap,
                        hapticsEnabled = uiState.hapticsEnabled,
                        reduceMotion = uiState.reduceMotion,
                        hazeState = hazeState,
                        selectionMode = selectionMode,
                        selectedTaskIds = selectedTaskIds,
                        onToggleSelect = onToggleTaskSelection,
                        onEnterSelection = { id -> onSelectTasks(setOf(id)) },
                        onToggleDay = onToggleExpandedDay,
                        onShiftWeek = onShiftWeek,
                        onAddTaskInline = onAddTaskInline,
                        onToggleTaskDone = { taskId, done ->
                            onToggleTaskDone(taskId, done)

                            if (done) {
                                bloopController.react(BloopReaction.HappyPop)
                                soundPlayer.playPop(uiState.soundsEnabled)
                                if (tickPhrases.isNotEmpty()) {
                                    bloopController.showSpeech(
                                        tickPhrases[Random.nextInt(tickPhrases.size)],
                                        force = true
                                    )
                                }
                            }
                        },
                        onDeleteTask = { item ->
                            if (item.task.recurrenceSeriesId != null) {
                                pendingRecurringDelete = item.task
                            } else {
                                onDeleteTask(item.task.id)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val dismissJob = launch {
                                    delay(5000L)
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                }
                                val res = snackbarHostState.showSnackbar(
                                    message = "Deleted \"${item.task.title}\"",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Indefinite
                                )
                                dismissJob.cancel()
                                if (res == SnackbarResult.ActionPerformed) onUndoDelete()
                            }
                            }
                        },
                        onOpenTaskDetail = onOpenTaskDetail,
                        onReorderTasks = onReorderTasks
                    )
                    }
                }

                // Anytime section (tasks with no date — never vanish)
                if (uiState.anytimeTasks.isNotEmpty()) {
                    item(key = "anytime_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(hazeState = hazeState, cornerRadius = 22.dp)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ANYTIME",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                            uiState.anytimeTasks.forEach { item ->
                                com.tikk.app.ui.components.TaskRow(
                                    item = item,
                                    listColorHex = uiState.listColorMap[item.task.listId],
                                    hapticsEnabled = uiState.hapticsEnabled,
                                    reduceMotion = uiState.reduceMotion,
                                    selectionMode = selectionMode,
                                    isSelected = item.task.id in selectedTaskIds,
                                    onToggleSelect = { onToggleTaskSelection(item.task.id) },
                                    onEnterSelection = { onSelectTasks(setOf(item.task.id)) },
                                    onToggleDone = { done -> onToggleTaskDone(item.task.id, done) },
                                    onClick = { onOpenTaskDetail(item.task.id) },
                                    onDelete = { onDeleteTask(item.task.id) }
                                )
                            }
                        }
                    }
                }

                // Earlier this week: passed days of the current week, greyed (35%) under a 0.5dp hairline divider
                if (uiState.pastDays.isNotEmpty()) {
                    item(key = "earlier_this_week_divider") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Earlier this week",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                                if (uiState.rollingDays.isEmpty()) {
                                    Text(
                                        text = "Back to Today →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onExpandToday() }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "earlier_this_week_list") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(0.35f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            uiState.pastDays.forEach { past ->
                                val isExpanded = expandedEarlierDate == past.date
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceFlat,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            expandedEarlierDate = if (isExpanded) null else past.date
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${past.dayNameUpper} · ${past.dateFormatted}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "${past.progress.percentage}% · ${past.openTasks.size} left",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textSecondary
                                            )
                                        }
                                        if (isExpanded) {
                                            if (past.openTasks.isEmpty() && past.completedTasks.isEmpty()) {
                                                Text(
                                                    text = "No tasks",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    modifier = Modifier.padding(top = 6.dp)
                                                )
                                            }
                                            past.openTasks.forEach { openItem ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = openItem.task.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.textPrimary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    TextButton(onClick = {
                                                        onMoveTasksBatch(setOf(openItem.task.id), LocalDate.now())
                                                    }) {
                                                        Text("Move to today", color = colors.accent)
                                                    }
                                                }
                                            }
                                            past.completedTasks.forEach { doneItem ->
                                                Text(
                                                    text = "✓ ${doneItem.task.title}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textSecondary,
                                                    modifier = Modifier.padding(top = 4.dp)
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
        }

        // Multi-select liquid-glass action bar at bottom (replaces bottom nav bar)
        AnimatedVisibility(
            visible = selectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(hazeState = hazeState, shape = CircleShape, cornerRadius = 28.dp, stronger = true)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        onMarkTasksDoneBatch(selectedTaskIds)
                        onClearSelection()
                    }) {
                        Text("Mark done", color = colors.accent)
                    }
                    TextButton(onClick = {
                        val today = LocalDate.now()
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                onMoveTasksBatch(selectedTaskIds, LocalDate.of(y, m + 1, d))
                                onClearSelection()
                            },
                            today.year, today.monthValue - 1, today.dayOfMonth
                        ).show()
                    }) {
                        Text("Move to day", color = colors.textPrimary)
                    }
                    TextButton(onClick = {
                        if (selectedTaskIds.size > 10) {
                            showBulkDeleteConfirm = true
                        } else {
                            val ids = selectedTaskIds
                            onDeleteTasksBatch(ids)
                            onClearSelection()
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = "Deleted ${ids.size} tasks",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) onUndoBatchDelete()
                            }
                        }
                    }) {
                        Text("Delete", color = DangerRed)
                    }
                }
            }
        }

        ConfettiOverlay(
            trigger = uiState.shouldTriggerConfetti,
            onFinished = onDismissConfetti
        )

        DayCompleteOverlay(
            info = uiState.dayCompleteCelebration,
            hazeState = hazeState,
            reduceMotion = uiState.reduceMotion,
            hapticsEnabled = uiState.hapticsEnabled,
            onDismiss = onDismissDayCelebration
        )

        WeekCompleteOverlay(
            info = uiState.weekCompleteCelebration,
            hazeState = hazeState,
            reduceMotion = uiState.reduceMotion,
            hapticsEnabled = uiState.hapticsEnabled,
            onDismiss = onDismissWeekCelebration
        )

        HungryBloopOverlay(
            taskId = uiState.hungryBloopTaskId,
            hazeState = hazeState,
            reduceMotion = uiState.reduceMotion,
            onFinished = onFinishHungryBloop
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Delete ${selectedTaskIds.size} tasks?") },
            text = { Text("You can undo this right after from the snackbar.") },
            confirmButton = {
                TextButton(onClick = {
                    showBulkDeleteConfirm = false
                    val ids = selectedTaskIds
                    onDeleteTasksBatch(ids)
                    onClearSelection()
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Deleted ${ids.size} tasks",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (res == SnackbarResult.ActionPerformed) onUndoBatchDelete()
                    }
                }) { Text("Delete", color = DangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showWeekPicker) {
        val thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        AlertDialog(
            onDismissRequest = { showWeekPicker = false },
            title = { Text("Jump to Week") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Last Week" to thisMonday.minusWeeks(1),
                        "This Week" to thisMonday,
                        "Next Week" to thisMonday.plusWeeks(1)
                    ).forEach { (label, monday) ->
                        TextButton(
                            onClick = {
                                onJumpToWeek(monday)
                                showWeekPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWeekPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CalmHomeGreeting(userName: String) {
    val colors = LocalTikkColors.current
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var nowDate by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTime = LocalTime.now()
            nowDate = LocalDate.now()
        }
    }

    val phrase = when (nowTime.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val cleanName = userName.trim()
    val dateLabel = remember(nowDate) {
        nowDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal)) {
                    append(if (cleanName.isNotEmpty()) "$phrase, " else phrase)
                }
                if (cleanName.isNotEmpty()) {
                    withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Medium)) {
                        append(cleanName)
                    }
                }
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp)
        )
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary
        )
    }
}

@Composable
private fun MiniStatTile(
    iconRes: Int,
    number: String,
    caption: String,
    tintColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceFlat)
            .background(tintColor)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TikkIcon(
            resId = iconRes,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = number,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
    }
}
