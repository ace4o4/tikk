package com.tikk.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.LocalTikkColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinimalSquareCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    isSelected: Boolean = false
) {
    val colors = LocalTikkColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val burstProgress = remember { Animatable(0f) }

    val activeChecked = if (selectionMode) isSelected else checked
    val outlineColor = if (colors.isDark) Color(0xFF48484A) else Color(0xFFC7C7CC)

    val scale by animateFloatAsState(
        targetValue = if (activeChecked) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sqCheckScale"
    )
    val checkDraw by animateFloatAsState(
        targetValue = if (activeChecked) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sqCheckDraw"
    )
    val fill by animateColorAsState(
        targetValue = if (activeChecked) colors.accent else Color.Transparent,
        animationSpec = tween(180),
        label = "sqCheckFill"
    )
    val border by animateColorAsState(
        targetValue = if (activeChecked) colors.accent else outlineColor,
        animationSpec = tween(180),
        label = "sqCheckBorder"
    )

    Box(
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox
            ) {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                if (!selectionMode && !checked) {
                    scope.launch {
                        burstProgress.snapTo(0.01f)
                        burstProgress.animateTo(1f, tween(340))
                        burstProgress.snapTo(0f)
                    }
                }
                onCheckedChange(!activeChecked)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(22.dp)
                .scale(scale)
        ) {
            val r = if (selectionMode) size.minDimension / 2f else 7.dp.toPx()
            if (fill.alpha > 0f) {
                drawRoundRect(
                    color = fill,
                    cornerRadius = CornerRadius(r, r)
                )
            }
            drawRoundRect(
                color = border,
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 1.5.dp.toPx())
            )
            if (checkDraw > 0.01f) {
                val path = Path().apply {
                    moveTo(size.width * 0.25f, size.height * 0.52f)
                    lineTo(size.width * 0.43f, size.height * 0.70f)
                    lineTo(size.width * 0.76f, size.height * 0.32f)
                }
                val pm = PathMeasure()
                pm.setPath(path, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * checkDraw, seg, true)
                drawPath(
                    path = seg,
                    color = Color.White,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 6-dot accent particle burst
            val bp = burstProgress.value
            if (bp > 0.01f) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val dist = (size.minDimension * 0.65f) + bp * 10.dp.toPx()
                val alpha = (1f - bp).coerceIn(0f, 1f)
                for (i in 0 until 6) {
                    val angle = (i * 60f) * (PI.toFloat() / 180f)
                    drawCircle(
                        color = colors.accent.copy(alpha = alpha),
                        radius = 2.dp.toPx() * (1f - bp * 0.5f),
                        center = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(
    item: TaskWithSubtasks,
    listColorHex: String?,
    hapticsEnabled: Boolean,
    reduceMotion: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onEnterSelection: () -> Unit = {},
    onToggleDone: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val haptics = LocalHapticFeedback.current
    val task = item.task
    val subtasks = item.orderedSubtasks
    val doneSubtasks = subtasks.count { it.isDone }

    val strikeProgress by animateFloatAsState(
        targetValue = if (task.isDone) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250, easing = FastOutSlowInEasing),
        label = "strikeProgress"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (task.isDone) 0.40f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 250),
        label = "taskTextAlpha"
    )

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (selectionMode) return@rememberSwipeToDismissBoxState false
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleDone(!task.isDone)
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !selectionMode,
        enableDismissFromEndToStart = !selectionMode,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> colors.accent.copy(alpha = 0.16f)
                    SwipeToDismissBoxValue.EndToStart -> DangerRed.copy(alpha = 0.16f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipeBg"
            )
            val alignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                Alignment.CenterStart
            } else {
                Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(horizontal = 16.dp),
                contentAlignment = alignment
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Icon(Icons.Rounded.Check, contentDescription = "Complete", tint = colors.accent)
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed)
                }
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (selectionMode && isSelected) colors.accent.copy(alpha = 0.08f) else Color.Transparent)
                .pointerInput(task.id, selectionMode) {
                    detectTapGestures(
                        onTap = {
                            if (selectionMode) onToggleSelect() else onClick()
                        },
                        onLongPress = {
                            if (!selectionMode) {
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onEnterSelection()
                            }
                        }
                    )
                }
                .pointerInput(task.id, selectionMode) {
                    if (!selectionMode) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onDragStart() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.y)
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() }
                        )
                    }
                }
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinimalSquareCheckbox(
                checked = task.isDone,
                onCheckedChange = {
                    if (selectionMode) onToggleSelect() else onToggleDone(it)
                },
                hapticsEnabled = hapticsEnabled,
                contentDescriptionText = if (task.isDone) "Mark ${task.title} incomplete" else "Mark ${task.title} complete",
                selectionMode = selectionMode,
                isSelected = isSelected
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary.copy(alpha = textAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        if (strikeProgress > 0.01f) {
                            val y = size.height * 0.52f
                            drawLine(
                                color = colors.doneStrike,
                                start = Offset(0f, y),
                                end = Offset(size.width * strikeProgress, y),
                                strokeWidth = 1.75.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                )
                if (!task.isDone) {
                    val carryLabel = com.tikk.app.domain.RolloverProcessor.formatCarryOverLabel(
                        originalDate = task.originalDate,
                        today = java.time.LocalDate.now()
                    )
                    if (carryLabel != null) {
                        Text(
                            text = carryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 8.dp, end = 4.dp)
            ) {
                if (task.recurrenceSeriesId != null) {
                    TikkIcon(
                        resId = AppIcons.Repeat,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp),
                        contentDescription = "Recurring task"
                    )
                }
                if (subtasks.isNotEmpty()) {
                    Text(
                        text = "$doneSubtasks/${subtasks.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
                task.reminderAt?.let { millis ->
                    val timeStr = Instant.ofEpochMilli(millis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalTime()
                        .format(DateTimeFormatter.ofPattern("h a"))
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
                if (listColorHex != null) {
                    val dotColor = runCatching {
                        Color(android.graphics.Color.parseColor(listColorHex))
                    }.getOrDefault(colors.accent)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}
