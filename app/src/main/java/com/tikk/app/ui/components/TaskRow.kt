package com.tikk.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.LocalTikkColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MinimalSquareCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val haptics = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (checked) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sqCheckScale"
    )
    val checkDraw by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "sqCheckDraw"
    )
    val fill by animateColorAsState(
        targetValue = if (checked) colors.accent else Color.Transparent,
        animationSpec = tween(180),
        label = "sqCheckFill"
    )
    val border by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.textSecondary.copy(alpha = 0.6f),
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
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(20.dp)
                .scale(scale)
        ) {
            val r = 7.dp.toPx()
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
    onToggleDone: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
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
                .clickable(onClick = onClick)
                .pointerInput(task.id) {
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
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinimalSquareCheckbox(
                checked = task.isDone,
                onCheckedChange = onToggleDone,
                hapticsEnabled = hapticsEnabled,
                contentDescriptionText = if (task.isDone) "Mark ${task.title} incomplete" else "Mark ${task.title} complete"
            )

            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary.copy(alpha = textAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .drawWithContent {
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

            // Optional single-line metadata on right: subtasks "2/5", time "6 PM", or list dot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 8.dp, end = 4.dp)
            ) {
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
