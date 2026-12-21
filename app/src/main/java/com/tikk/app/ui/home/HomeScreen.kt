package com.tikk.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tikk.app.R
import com.tikk.app.ui.components.BoldDaysList
import com.tikk.app.ui.components.ConfettiOverlay
import com.tikk.app.ui.components.StatusIsland
import com.tikk.app.ui.components.StatusIslandEvent
import com.tikk.app.ui.components.StreakHeroCard
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopMoods
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LavenderBlob
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.PeachTint
import com.tikk.app.util.BloopSoundPlayer
import com.tikk.app.util.NotificationManagerHelper
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    hazeState: HazeState?,
    soundPlayer: BloopSoundPlayer,
    ongoingNotifEnabled: Boolean,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    onScrollChanged: (Int, Int) -> Unit = { _, _ -> },
    onShiftWeek: (Long) -> Unit,
    onJumpToWeek: (LocalDate) -> Unit,
    onToggleExpandedDay: (LocalDate) -> Unit,
    onExpandToday: () -> Unit,
    onAddTaskInline: (LocalDate, String) -> Unit,
    onToggleTaskDone: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    onReorderTasks: (List<Long>) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissConfetti: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalTikkColors.current
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollIndex,
        initialFirstVisibleItemScrollOffset = initialScrollOffset
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showWeekPicker by remember { mutableStateOf(false) }

    var islandEvent by remember { mutableStateOf<StatusIslandEvent?>(null) }
    var eventSeq by remember { mutableLongStateOf(0L) }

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
                    modifier = Modifier.padding(bottom = 92.dp)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Sticky Status Island at the very top
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 8.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    StatusIsland(
                        streakCount = uiState.currentStreak,
                        todayProgress = uiState.todayProgress,
                        weekBubbles = uiState.weekBubbles,
                        latestEvent = islandEvent,
                        hazeState = hazeState,
                        reduceMotion = uiState.reduceMotion
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Minimal Top bar: Black week pill left + glass settings circle right
                    item(key = "top_bar") {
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

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .liquidGlass(
                                        hazeState = hazeState,
                                        shape = CircleShape,
                                        cornerRadius = 21.dp
                                    )
                                    .clickable(onClick = onOpenSettings),
                                contentAlignment = Alignment.Center
                            ) {
                                TikkIcon(
                                    resId = AppIcons.Settings,
                                    contentDescription = "Settings",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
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
                            onBloopTap = { soundPlayer.playBoop(uiState.soundsEnabled) }
                        )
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

                    // Bold Days list (Monday -> Sunday)
                    item(key = "days_list") {
                        BoldDaysList(
                            days = uiState.weekDays,
                            expandedDate = uiState.expandedDate,
                            listColorMap = uiState.listColorMap,
                            hapticsEnabled = uiState.hapticsEnabled,
                            reduceMotion = uiState.reduceMotion,
                            onToggleDay = onToggleExpandedDay,
                            onShiftWeek = onShiftWeek,
                            onAddTaskInline = onAddTaskInline,
                            onToggleTaskDone = { taskId, done ->
                                val taskTitle = uiState.weekDays
                                    .flatMap { it.openTasks + it.completedTasks }
                                    .firstOrNull { it.task.id == taskId }?.task?.title ?: "Task"
                                val wasZeroDoneToday = uiState.todayProgress.doneCount == 0
                                val willBe100 = done && uiState.todayProgress.totalCount > 0 &&
                                    (uiState.todayProgress.doneCount + 1) >= uiState.todayProgress.totalCount

                                onToggleTaskDone(taskId, done)

                                eventSeq += 1L
                                islandEvent = StatusIslandEvent(
                                    id = eventSeq,
                                    title = taskTitle,
                                    isDone = done,
                                    isFirstOfDay = done && wasZeroDoneToday,
                                    is100Percent = willBe100
                                )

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
                            },
                            onOpenTaskDetail = onOpenTaskDetail,
                            onReorderTasks = onReorderTasks
                        )
                    }
                }
            }
        }

        ConfettiOverlay(
            trigger = uiState.shouldTriggerConfetti,
            onFinished = onDismissConfetti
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
