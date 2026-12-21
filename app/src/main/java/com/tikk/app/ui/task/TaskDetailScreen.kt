package com.tikk.app.ui.task

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tikk.app.ui.components.TikkCheckbox
import com.tikk.app.ui.theme.DangerRed
import com.tikk.app.ui.theme.SuccessGreen
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    uiState: TaskDetailUiState,
    onBack: () -> Unit,
    onUpdateTask: (com.tikk.app.data.entities.Task, String, String?, LocalDate?, Long?, Int) -> Unit,
    onToggleTaskDone: (Boolean) -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (com.tikk.app.data.entities.Subtask) -> Unit,
    onDeleteSubtask: (com.tikk.app.data.entities.Subtask) -> Unit,
    onDeleteTask: () -> Unit
) {
    val item = uiState.taskWithSubtasks
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Task Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (item != null) {
                        IconButton(onClick = onDeleteTask) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = DangerRed)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Task not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        val task = item.task
        var title by remember(task.id, task.title) { mutableStateOf(task.title) }
        var notes by remember(task.id, task.notes) { mutableStateOf(task.notes ?: "") }
        var dueDate by remember(task.id, task.dueDate) { mutableStateOf(task.dueDate) }
        var reminderAt by remember(task.id, task.reminderAt) { mutableStateOf(task.reminderAt) }
        var priority by remember(task.id, task.priority) { mutableIntStateOf(task.priority) }
        var newSubtask by remember { mutableStateOf("") }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TikkCheckbox(
                                checked = task.isDone,
                                onCheckedChange = onToggleTaskDone,
                                hapticsEnabled = uiState.hapticsEnabled,
                                contentDescriptionText = "Toggle task complete"
                            )
                            OutlinedTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    onUpdateTask(task, it, notes, dueDate, reminderAt, priority)
                                },
                                label = { Text("Title") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = notes,
                            onValueChange = {
                                notes = it
                                onUpdateTask(task, title, it, dueDate, reminderAt, priority)
                            },
                            label = { Text("Notes") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = dueDate != null,
                                onClick = {
                                    if (dueDate == null) {
                                        val base = LocalDate.now()
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d ->
                                                val picked = LocalDate.of(y, m + 1, d)
                                                dueDate = picked
                                                onUpdateTask(task, title, notes, picked, reminderAt, priority)
                                            },
                                            base.year,
                                            base.monthValue - 1,
                                            base.dayOfMonth
                                        ).show()
                                    } else {
                                        dueDate = null
                                        onUpdateTask(task, title, notes, null, reminderAt, priority)
                                    }
                                },
                                label = {
                                    Text(
                                        dueDate?.format(DateTimeFormatter.ofPattern("MMM d")) ?: "Due date"
                                    )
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
                                                onUpdateTask(task, title, notes, d, millis, priority)
                                            },
                                            now.hour,
                                            now.minute,
                                            false
                                        ).show()
                                    } else {
                                        reminderAt = null
                                        onUpdateTask(task, title, notes, dueDate, null, priority)
                                    }
                                },
                                label = {
                                    Text(
                                        reminderAt?.let {
                                            val t = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
                                            t.format(DateTimeFormatter.ofPattern("h:mm a"))
                                        } ?: "Reminder"
                                    )
                                }
                            )
                            FilterChip(
                                selected = priority > 0,
                                onClick = {
                                    val next = (priority + 1) % 4
                                    priority = next
                                    onUpdateTask(task, title, notes, dueDate, reminderAt, next)
                                },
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

            // Subtasks section with its own progress bar
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subtasks", style = MaterialTheme.typography.titleMedium)
                            if (item.orderedSubtasks.isNotEmpty()) {
                                Text(
                                    text = "${uiState.subtaskProgress.doneCount}/${uiState.subtaskProgress.totalCount} · ${uiState.subtaskProgress.percentage}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.subtaskProgress.percentage == 100) SuccessGreen else MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (item.orderedSubtasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { uiState.subtaskProgress.fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (uiState.subtaskProgress.percentage == 100) SuccessGreen else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newSubtask,
                                onValueChange = { newSubtask = it },
                                placeholder = { Text("Add subtask") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (newSubtask.isNotBlank()) {
                                        onAddSubtask(newSubtask)
                                        newSubtask = ""
                                    }
                                }),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            IconButton(onClick = {
                                if (newSubtask.isNotBlank()) {
                                    onAddSubtask(newSubtask)
                                    newSubtask = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                            }
                        }
                    }
                }
            }

            items(item.orderedSubtasks, key = { it.id }) { sub ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TikkCheckbox(
                            checked = sub.isDone,
                            onCheckedChange = { onToggleSubtask(sub) },
                            hapticsEnabled = uiState.hapticsEnabled,
                            contentDescriptionText = "Toggle subtask ${sub.title}"
                        )
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteSubtask(sub) }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Delete subtask ${sub.title}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

