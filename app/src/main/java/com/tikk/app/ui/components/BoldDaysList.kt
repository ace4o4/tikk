package com.tikk.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.ui.home.DaySectionUi
import com.tikk.app.ui.theme.LocalTikkColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun BoldDaysList(
    days: List<DaySectionUi>,
    expandedDate: LocalDate?,
    listColorMap: Map<Long, String>,
    hapticsEnabled: Boolean,
    reduceMotion: Boolean,
    onToggleDay: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onAddTaskInline: (LocalDate, String) -> Unit,
    onToggleTaskDone: (Long, Boolean) -> Unit,
    onDeleteTask: (TaskWithSubtasks) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onReorderTasks: (List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    var horizAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { horizAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> horizAccum += dragAmount },
                    onDragEnd = {
                        if (horizAccum > 120f) onShiftWeek(-1L)
                        else if (horizAccum < -120f) onShiftWeek(1L)
                        horizAccum = 0f
                    }
                )
            }
    ) {
        days.forEachIndexed { idx, day ->
            val isExpanded = expandedDate == day.date
            DayAccordionRow(
                day = day,
                isExpanded = isExpanded,
                listColorMap = listColorMap,
                hapticsEnabled = hapticsEnabled,
                reduceMotion = reduceMotion,
                onToggleExpand = { onToggleDay(day.date) },
                onAddTaskInline = { title -> onAddTaskInline(day.date, title) },
                onToggleTaskDone = onToggleTaskDone,
                onDeleteTask = onDeleteTask,
                onOpenTaskDetail = onOpenTaskDetail,
                onReorderTasks = onReorderTasks
            )
            if (idx < days.lastIndex) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.divider
                )
            }
        }
    }
}

@Composable
private fun DayAccordionRow(
    day: DaySectionUi,
    isExpanded: Boolean,
    listColorMap: Map<Long, String>,
    hapticsEnabled: Boolean,
    reduceMotion: Boolean,
    onToggleExpand: () -> Unit,
    onAddTaskInline: (String) -> Unit,
    onToggleTaskDone: (Long, Boolean) -> Unit,
    onDeleteTask: (TaskWithSubtasks) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onReorderTasks: (List<Long>) -> Unit
) {
    val colors = LocalTikkColors.current
    val scope = rememberCoroutineScope()
    var inlineDraft by remember(day.date) { mutableStateOf("") }

    // 600ms glide delay before moving newly ticked task into Done group
    val recentlyTickedIds = remember(day.date) { mutableStateMapOf<Long, Boolean>() }

    val displayOpen = remember(day.openTasks, day.completedTasks, recentlyTickedIds.toMap()) {
        val newlyDone = day.completedTasks.filter { recentlyTickedIds[it.task.id] == true }
        (day.openTasks + newlyDone).sortedBy { it.task.sortOrder }
    }
    val displayDone = remember(day.completedTasks, recentlyTickedIds.toMap()) {
        day.completedTasks.filter { recentlyTickedIds[it.task.id] != true }
    }

    var localOpen by remember(displayOpen) { mutableStateOf(displayOpen) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val progressFraction by animateFloatAsState(
        targetValue = day.progress.fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "dayProgressLine"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = day.dayNameUpper,
                style = if (isExpanded) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displaySmall,
                color = when {
                    day.isToday -> colors.accent
                    day.isPast && day.progress.totalCount == 0 -> colors.textSecondary
                    else -> colors.textPrimary
                }
            )

            if (!isExpanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (day.is100PercentPast) {
                        FlameIcon(size = 18.dp, animateFlicker = false)
                    } else if (day.progress.totalCount > 0) {
                        TinyProgressRing(
                            fraction = day.progress.fraction,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (day.progress.totalCount > 0) {
                        Text(
                            text = "${day.progress.doneCount}/${day.progress.totalCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = if (reduceMotion) fadeIn(tween(150)) else {
                expandVertically(spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(350))
            },
            exit = if (reduceMotion) fadeOut(tween(120)) else {
                shrinkVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(180))
            }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val subText = if (day.isToday) {
                    val timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
                    "${day.dateFormatted} · $timeNow"
                } else {
                    day.dateFormatted
                }
                Text(
                    text = subText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Thin 2dp accent progress line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(colors.divider)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(2.dp)
                            .background(colors.accent)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Open tasks
                localOpen.forEach { item ->
                    val isDragging = draggingId == item.task.id
                    TaskRow(
                        item = item,
                        listColorHex = listColorMap[item.task.listId],
                        hapticsEnabled = hapticsEnabled,
                        reduceMotion = reduceMotion,
                        onToggleDone = { done ->
                            if (done) {
                                recentlyTickedIds[item.task.id] = true
                                onToggleTaskDone(item.task.id, true)
                                scope.launch {
                                    delay(600L)
                                    recentlyTickedIds.remove(item.task.id)
                                }
                            } else {
                                recentlyTickedIds.remove(item.task.id)
                                onToggleTaskDone(item.task.id, false)
                            }
                        },
                        onDelete = { onDeleteTask(item) },
                        onClick = { onOpenTaskDetail(item.task.id) },
                        onDragStart = {
                            draggingId = item.task.id
                            dragOffsetY = 0f
                        },
                        onDragDelta = { dy ->
                            dragOffsetY += dy
                            val threshold = 110f
                            val idx = localOpen.indexOfFirst { it.task.id == item.task.id }
                            if (idx != -1) {
                                if (dragOffsetY > threshold && idx < localOpen.lastIndex) {
                                    val mutable = localOpen.toMutableList()
                                    val moved = mutable.removeAt(idx)
                                    mutable.add(idx + 1, moved)
                                    localOpen = mutable
                                    dragOffsetY -= threshold
                                } else if (dragOffsetY < -threshold && idx > 0) {
                                    val mutable = localOpen.toMutableList()
                                    val moved = mutable.removeAt(idx)
                                    mutable.add(idx - 1, moved)
                                    localOpen = mutable
                                    dragOffsetY += threshold
                                }
                            }
                        },
                        onDragEnd = {
                            draggingId = null
                            dragOffsetY = 0f
                            onReorderTasks(localOpen.map { it.task.id })
                        },
                        modifier = Modifier
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                            }
                    )
                }

                // Inline "Add a new task…"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (inlineDraft.isEmpty()) {
                            Text(
                                text = "Add a new task…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary.copy(alpha = 0.7f)
                            )
                        }
                        BasicTextField(
                            value = inlineDraft,
                            onValueChange = { inlineDraft = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (inlineDraft.isNotBlank()) {
                                    onAddTaskInline(inlineDraft.trim())
                                    inlineDraft = ""
                                }
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Done group
                if (displayDone.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Done (${displayDone.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                    )
                    displayDone.forEach { item ->
                        TaskRow(
                            item = item,
                            listColorHex = listColorMap[item.task.listId],
                            hapticsEnabled = hapticsEnabled,
                            reduceMotion = reduceMotion,
                            onToggleDone = { done -> onToggleTaskDone(item.task.id, done) },
                            onDelete = { onDeleteTask(item) },
                            onClick = { onOpenTaskDetail(item.task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TinyProgressRing(
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    Canvas(modifier = modifier) {
        val stroke = 2.2.dp.toPx()
        drawCircle(
            color = colors.divider,
            style = Stroke(width = stroke)
        )
        val sweep = 360f * fraction.coerceIn(0f, 1f)
        if (sweep > 0.5f) {
            drawArc(
                color = colors.accent,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

