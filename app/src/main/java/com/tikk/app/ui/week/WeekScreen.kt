package com.tikk.app.ui.week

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.components.BoldDaysList
import com.tikk.app.ui.home.HomeUiState
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun WeekScreen(
    uiState: HomeUiState,
    onShiftWeek: (Long) -> Unit,
    onToggleExpandedDay: (LocalDate) -> Unit,
    onAddTaskInline: (LocalDate, String) -> Unit,
    onToggleTaskDone: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onReorderTasks: (List<Long>) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val totalTasksInWeek = uiState.weekDays.sumOf { it.progress.totalCount }
    val doneTasksInWeek = uiState.weekDays.sumOf { it.progress.doneCount }
    val weekPct = if (totalTasksInWeek == 0) 0 else ((doneTasksInWeek.toFloat() / totalTasksInWeek) * 100f).roundToInt()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "week_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onShiftWeek(-1L) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous week")
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.pillBlack
                    ) {
                        Text(
                            text = uiState.weekLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.pillText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    IconButton(onClick = { onShiftWeek(1L) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next week")
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "$weekPct% this week",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (totalTasksInWeek == 0) {
            item(key = "empty_week") {
                val emptyController = rememberBloopController(BloopMood.Empty)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Bloop(
                        controller = emptyController,
                        size = 140.dp,
                        showSpeech = false,
                        reduceMotionOverride = uiState.reduceMotion
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Plan your week, one tick at a time",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item(key = "week_days") {
            BoldDaysList(
                days = uiState.weekDays,
                expandedDate = uiState.expandedDate,
                listColorMap = uiState.listColorMap,
                hapticsEnabled = uiState.hapticsEnabled,
                reduceMotion = uiState.reduceMotion,
                onToggleDay = onToggleExpandedDay,
                onShiftWeek = onShiftWeek,
                onAddTaskInline = onAddTaskInline,
                onToggleTaskDone = onToggleTaskDone,
                onDeleteTask = { onDeleteTask(it.task.id) },
                onOpenTaskDetail = onOpenTaskDetail,
                onReorderTasks = onReorderTasks
            )
        }
    }
}

