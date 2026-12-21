package com.tikk.app.ui.task

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.ui.components.InputWithConfirm
import com.tikk.app.ui.components.TikkCheckbox
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskDetailScreen(
    uiState: TaskDetailUiState,
    hazeState: HazeState? = null,
    onBack: () -> Unit,
    onUpdateTask: (Task, String, String?, LocalDate?, Long?, Int) -> Unit = { _, _, _, _, _, _ -> },
    onToggleTaskDone: (Boolean) -> Unit,
    onAddSubtask: (String) -> Unit = {},
    onToggleSubtask: (Subtask) -> Unit = {},
    onDeleteSubtask: (Subtask) -> Unit = {},
    onSaveAll: (Task, String, String?, LocalDate?, Long?, Long, Int, List<Subtask>, () -> Unit) -> Unit = { t, title, notes, due, rem, _, prio, _, done ->
        onUpdateTask(t, title, notes, due, rem, prio)
        done()
    },
    onDeleteTask: () -> Unit
) {
    val item = uiState.taskWithSubtasks
    val colors = LocalTikkColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    if (item == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Task not found", color = colors.textSecondary)
        }
        return
    }

    val task = item.task
    var title by remember(task.id, task.title) { mutableStateOf(task.title) }
    var notes by remember(task.id, task.notes) { mutableStateOf(task.notes ?: "") }
    var dueDate by remember(task.id, task.dueDate) { mutableStateOf(task.dueDate) }
    var reminderAt by remember(task.id, task.reminderAt) { mutableStateOf(task.reminderAt) }
    var listId by remember(task.id, task.listId) { mutableLongStateOf(task.listId) }
    var priority by remember(task.id, task.priority) { mutableIntStateOf(task.priority) }
    var draftSubtasks by remember(task.id, item.orderedSubtasks) {
        mutableStateOf(item.orderedSubtasks)
    }
    var newSubtask by remember { mutableStateOf("") }
    var tempIdCounter by remember { mutableLongStateOf(-1L) }
    var showListMenu by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isSavingAnim by remember { mutableStateOf(false) }

    val initialNotes = task.notes ?: ""
    val hasChanges = remember(
        title, notes, dueDate, reminderAt, listId, priority, draftSubtasks, task, item.orderedSubtasks
    ) {
        title != task.title ||
            notes != initialNotes ||
            dueDate != task.dueDate ||
            reminderAt != task.reminderAt ||
            listId != task.listId ||
            priority != task.priority ||
            draftSubtasks.map { Triple(it.id, it.title, it.isDone) } !=
            item.orderedSubtasks.map { Triple(it.id, it.title, it.isDone) }
    }

    val attemptClose: () -> Unit = {
        if (hasChanges) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = hasChanges) {
        showDiscardDialog = true
    }

    val doneSubCount = draftSubtasks.count { it.isDone }
    val totalSubCount = draftSubtasks.size
    val subFraction = if (totalSubCount > 0) doneSubCount.toFloat() / totalSubCount.toFloat() else 0f

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                val canSave = hasChanges && title.isNotBlank() && !isSavingAnim
                Button(
                    onClick = {
                        if (!canSave) return@Button
                        isSavingAnim = true
                        if (uiState.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onSaveAll(
                            task,
                            title,
                            notes,
                            dueDate,
                            reminderAt,
                            listId,
                            priority,
                            draftSubtasks
                        ) {
                            scope.launch {
                                delay(220L)
                                isSavingAnim = false
                                onBack()
                            }
                        }
                    },
                    enabled = canSave || isSavingAnim,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color.White,
                        disabledContainerColor = colors.accent.copy(alpha = 0.40f),
                        disabledContentColor = Color.White.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .alpha(if (canSave || isSavingAnim) 1f else 0.40f)
                ) {
                    AnimatedContent(targetState = isSavingAnim, label = "saveBtnAnim") { saved ->
                        if (saved) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TikkIcon(resId = AppIcons.Check, tint = Color.White, modifier = Modifier.size(20.dp))
                                Text("Saved", style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            Text("Save", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = attemptClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textPrimary)
                    }
                    Text(
                        text = "Edit task",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                    IconButton(onClick = onDeleteTask) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = DangerRed)
                    }
                }
            }

            // Title & Notes glass card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(hazeState = hazeState, shape = RoundedCornerShape(24.dp), cornerRadius = 24.dp)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TikkCheckbox(
                                checked = task.isDone,
                                onCheckedChange = onToggleTaskDone,
                                hapticsEnabled = uiState.hapticsEnabled,
                                contentDescriptionText = "Toggle task complete"
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                BasicTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    ),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { inner ->
                                        if (title.isEmpty()) {
                                            Text(
                                                text = "Task title",
                                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                                                color = colors.textSecondary.copy(alpha = 0.6f)
                                            )
                                        }
                                        inner()
                                    }
                                )
                                if (title.isBlank()) {
                                    Text(
                                        text = "Title cannot be empty",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DangerRed,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            placeholder = { Text("Add notes…") },
                            minLines = 2,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = dueDate != null,
                                onClick = {
                                    if (dueDate == null) {
                                        val base = LocalDate.now()
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d -> dueDate = LocalDate.of(y, m + 1, d) },
                                            base.year, base.monthValue - 1, base.dayOfMonth
                                        ).show()
                                    } else {
                                        dueDate = null
                                    }
                                },
                                label = {
                                    Text(dueDate?.format(DateTimeFormatter.ofPattern("MMM d")) ?: "Day")
                                }
                            )

                            FilterChip(
                                selected = reminderAt != null,
                                onClick = {
                                    if (reminderAt == null) {
                                        val now = LocalTime.now().plusHours(1)
                                        TimePickerDialog(
                                            context,
                                            { _, hour, minute ->
                                                val d = dueDate ?: LocalDate.now()
                                                dueDate = d
                                                val millis = LocalDateTime.of(d, LocalTime.of(hour, minute))
                                                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                                reminderAt = millis
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (!granted) {
                                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                }
                                            },
                                            now.hour, now.minute, false
                                        ).show()
                                    } else {
                                        reminderAt = null
                                    }
                                },
                                label = {
                                    Text(
                                        reminderAt?.let {
                                            val t = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
                                            t.format(DateTimeFormatter.ofPattern("h:mm a"))
                                        } ?: "Time"
                                    )
                                }
                            )

                            Box {
                                val currentList = uiState.lists.firstOrNull { it.id == listId }
                                FilterChip(
                                    selected = currentList != null,
                                    onClick = { showListMenu = true },
                                    label = { Text(currentList?.name ?: "List") }
                                )
                                DropdownMenu(
                                    expanded = showListMenu,
                                    onDismissRequest = { showListMenu = false }
                                ) {
                                    uiState.lists.forEach { l ->
                                        DropdownMenuItem(
                                            text = { Text(l.name) },
                                            onClick = {
                                                listId = l.id
                                                showListMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            FilterChip(
                                selected = priority > 0,
                                onClick = { priority = (priority + 1) % 4 },
                                label = {
                                    Text(
                                        when (priority) {
                                            3 -> "High"
                                            2 -> "Med"
                                            1 -> "Low"
                                            else -> "Priority"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Subtasks section
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceFlat
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subtasks", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            if (totalSubCount > 0) {
                                Text(
                                    text = "$doneSubCount/$totalSubCount",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        if (totalSubCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(colors.divider)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(subFraction)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.70f))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        InputWithConfirm(
                            value = newSubtask,
                            onValueChange = { newSubtask = it },
                            placeholder = "Add subtask…",
                            onConfirm = { subTitle ->
                                val nextId = tempIdCounter
                                tempIdCounter -= 1L
                                draftSubtasks = draftSubtasks + Subtask(
                                    id = nextId,
                                    taskId = task.id,
                                    title = subTitle,
                                    isDone = false,
                                    sortOrder = draftSubtasks.size
                                )
                                newSubtask = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.divider.copy(alpha = 0.30f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            itemsIndexed(draftSubtasks, key = { _, sub -> sub.id }) { index, sub ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceFlat
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TikkCheckbox(
                            checked = sub.isDone,
                            onCheckedChange = { checked ->
                                draftSubtasks = draftSubtasks.mapIndexed { i, s ->
                                    if (i == index) s.copy(isDone = checked) else s
                                }
                            },
                            hapticsEnabled = uiState.hapticsEnabled,
                            contentDescriptionText = "Toggle subtask ${sub.title}"
                        )
                        BasicTextField(
                            value = sub.title,
                            onValueChange = { edited ->
                                draftSubtasks = draftSubtasks.mapIndexed { i, s ->
                                    if (i == index) s.copy(title = edited) else s
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.weight(1f)
                        )
                        if (index > 0) {
                            IconButton(
                                onClick = {
                                    val mutable = draftSubtasks.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index - 1, moved)
                                    draftSubtasks = mutable
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (index < draftSubtasks.lastIndex) {
                            IconButton(
                                onClick = {
                                    val mutable = draftSubtasks.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index + 1, moved)
                                    draftSubtasks = mutable
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                draftSubtasks = draftSubtasks.filterIndexed { i, _ -> i != index }
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete subtask", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved edits on this task.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) {
                    Text("Discard", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }
}
