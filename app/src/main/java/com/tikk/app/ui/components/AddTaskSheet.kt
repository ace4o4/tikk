package com.tikk.app.ui.components

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tikk.app.data.entities.TaskList
import com.tikk.app.domain.NlpRecurrenceKind
import com.tikk.app.domain.NlpRecurrenceSpec
import com.tikk.app.domain.NlpTaskParser
import com.tikk.app.domain.NlpTimeDefaults
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    lists: List<TaskList>,
    initialListId: Long,
    initialDueDate: LocalDate = LocalDate.now(),
    initialTitle: String = "",
    initialNotes: String? = null,
    timeDefaults: NlpTimeDefaults = NlpTimeDefaults(),
    onTitleDraftChange: (String) -> Unit = {},
    reduceMotion: Boolean = false,
    onDismiss: () -> Unit,
    onAddTask: (
        listId: Long,
        title: String,
        notes: String?,
        dueDate: LocalDate?,
        reminderAt: Long?,
        priority: Int,
        subtasks: List<String>,
        recurrence: NlpRecurrenceSpec?
    ) -> Unit
) {
    val colors = LocalTikkColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val bloopController = rememberBloopController(BloopMood.Waking)

    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var notesDraft by remember(initialNotes) { mutableStateOf(initialNotes ?: "") }
    var ignoredTokenIds by remember { mutableStateOf(emptySet<String>()) }
    var showSubtasks by remember { mutableStateOf(false) }
    var subtaskDraft by remember { mutableStateOf("") }
    val subtasks = remember { mutableStateListOf<String>() }

    var selectedListId by remember(initialListId) { mutableStateOf(initialListId) }
    var selectedDueDate by remember(initialDueDate) { mutableStateOf<LocalDate?>(initialDueDate) }
    var selectedReminderAt by remember { mutableStateOf<Long?>(null) }
    var selectedPriority by remember { mutableIntStateOf(0) }
    var selectedRecurrenceKind by remember { mutableStateOf<NlpRecurrenceKind?>(null) }
    var showListPicker by remember { mutableStateOf(false) }
    var showRepeatPicker by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    fun pickReminderTime() {
        val now = LocalTime.now().plusHours(1)
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val date = selectedDueDate ?: LocalDate.now()
                selectedDueDate = date
                val ldt = LocalDateTime.of(date, LocalTime.of(hour, minute))
                selectedReminderAt = ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
            now.hour,
            now.minute,
            false
        ).show()
    }

    fun pickDueDate() {
        val base = selectedDueDate ?: LocalDate.now()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                selectedDueDate = LocalDate.of(year, month + 1, day)
            },
            base.year,
            base.monthValue - 1,
            base.dayOfMonth
        ).show()
    }

    val nlpResult = remember(title, timeDefaults, ignoredTokenIds) {
        NlpTaskParser.parse(title, timeDefaults = timeDefaults, ignoredTokenIds = ignoredTokenIds)
    }

    fun submit(keepOpen: Boolean) {
        val trimmed = nlpResult.cleanTitle.ifBlank { title.trim() }
        if (trimmed.isEmpty()) return
        val allSubtasks = subtasks.toMutableList()
        if (subtaskDraft.isNotBlank()) allSubtasks.add(subtaskDraft.trim())

        val finalDate = nlpResult.dueDate ?: selectedDueDate ?: LocalDate.now()
        val finalReminder = if (selectedReminderAt != null) {
            selectedReminderAt
        } else if (nlpResult.dueTime != null) {
            LocalDateTime.of(finalDate, nlpResult.dueTime)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } else {
            null
        }
        val finalPriority = nlpResult.priority ?: selectedPriority
        val finalListId = nlpResult.tag?.let { tag ->
            lists.firstOrNull { it.name.equals(tag, ignoreCase = true) }?.id
        } ?: selectedListId
        val finalRecurrence = nlpResult.recurrence ?: selectedRecurrenceKind?.let { kind ->
            val days = if (kind == NlpRecurrenceKind.WEEKDAYS) {
                setOf(
                    java.time.DayOfWeek.MONDAY,
                    java.time.DayOfWeek.TUESDAY,
                    java.time.DayOfWeek.WEDNESDAY,
                    java.time.DayOfWeek.THURSDAY,
                    java.time.DayOfWeek.FRIDAY
                )
            } else emptySet()
            NlpRecurrenceSpec(kind = kind, daysOfWeek = days)
        }

        onAddTask(
            finalListId,
            trimmed,
            notesDraft.trim().takeIf { it.isNotEmpty() },
            finalDate,
            finalReminder,
            finalPriority,
            allSubtasks,
            finalRecurrence
        )
        if (keepOpen) {
            title = ""
            notesDraft = ""
            ignoredTokenIds = emptySet()
            subtasks.clear()
            subtaskDraft = ""
            selectedReminderAt = null
            selectedPriority = 0
            selectedRecurrenceKind = null
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.surfaceFlat
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Bloop peeking over the top edge
            Bloop(
                controller = bloopController,
                size = 56.dp,
                showSpeech = false,
                reduceMotionOverride = reduceMotion,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 24.dp)
                    .offset(y = (-12).dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 24.dp)
                    .imePadding()
            ) {
                // Big 22sp title field + shared InputWithConfirm
                InputWithConfirm(
                    value = title,
                    onValueChange = {
                        title = it
                        onTitleDraftChange(it)
                        val lookX = ((it.length.coerceAtMost(24) / 24f) * 2f - 1f)
                        bloopController.setLookTarget(Offset(lookX, 0.7f))
                    },
                    placeholder = "Add a new task…",
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                    focusRequester = focusRequester,
                    buttonSize = 34.dp,
                    onConfirm = {
                        submit(keepOpen = true)
                        focusRequester.requestFocus()
                    },
                    modifier = Modifier.padding(end = 64.dp)
                )

                if (nlpResult.tokens.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        nlpResult.tokens.forEach { token ->
                            FilterChip(
                                selected = true,
                                onClick = { ignoredTokenIds = ignoredTokenIds + token.id },
                                label = {
                                    Text(
                                        text = "${token.displayLabel} ×",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                }

                if (notesDraft.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        placeholder = { Text("Notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                if (showSubtasks) {
                    Spacer(modifier = Modifier.height(12.dp))
                    subtasks.forEachIndexed { idx, sub ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("• $sub", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { subtasks.removeAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = subtaskDraft,
                            onValueChange = { subtaskDraft = it },
                            placeholder = { Text("Subtask") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (subtaskDraft.isNotBlank()) {
                                    subtasks.add(subtaskDraft.trim())
                                    subtaskDraft = ""
                                }
                            }),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        IconButton(onClick = {
                            if (subtaskDraft.isNotBlank()) {
                                subtasks.add(subtaskDraft.trim())
                                subtaskDraft = ""
                            }
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // One row of small chips: Day · Time · List · Subtasks · Priority
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDueDate != null,
                        onClick = { pickDueDate() },
                        label = {
                            val d = selectedDueDate ?: LocalDate.now()
                            Text(
                                when (d) {
                                    LocalDate.now() -> "Today"
                                    LocalDate.now().plusDays(1) -> "Tomorrow"
                                    else -> d.format(DateTimeFormatter.ofPattern("EEE d"))
                                }
                            )
                        }
                    )
                    FilterChip(
                        selected = selectedReminderAt != null,
                        onClick = {
                            if (selectedReminderAt == null) pickReminderTime() else selectedReminderAt = null
                        },
                        label = {
                            Text(
                                selectedReminderAt?.let {
                                    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                                        .toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a"))
                                } ?: "Time"
                            )
                        }
                    )
                    val selectedList = lists.firstOrNull { it.id == selectedListId }
                    FilterChip(
                        selected = showListPicker,
                        onClick = { showListPicker = !showListPicker },
                        label = { Text(selectedList?.name ?: "List") }
                    )
                    FilterChip(
                        selected = showSubtasks || subtasks.isNotEmpty(),
                        onClick = { showSubtasks = !showSubtasks },
                        label = { Text(if (subtasks.isEmpty()) "Subtasks" else "Subtasks (${subtasks.size})") }
                    )
                    FilterChip(
                        selected = selectedPriority > 0,
                        onClick = { selectedPriority = (selectedPriority + 1) % 4 },
                        label = {
                            Text(
                                when (selectedPriority) {
                                    3 -> "High"
                                    2 -> "Med"
                                    1 -> "Low"
                                    else -> "Priority"
                                }
                            )
                        }
                    )
                    val activeRec = nlpResult.recurrence?.kind ?: selectedRecurrenceKind
                    FilterChip(
                        selected = activeRec != null || showRepeatPicker,
                        onClick = { showRepeatPicker = !showRepeatPicker },
                        label = {
                            Text(
                                when (activeRec) {
                                    NlpRecurrenceKind.DAILY -> "Daily"
                                    NlpRecurrenceKind.WEEKDAYS -> "Weekdays"
                                    NlpRecurrenceKind.WEEKLY -> "Weekly"
                                    NlpRecurrenceKind.MONTHLY -> "Monthly"
                                    NlpRecurrenceKind.YEARLY -> "Yearly"
                                    null -> "Repeat"
                                }
                            )
                        }
                    )
                }

                if (showRepeatPicker) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedRecurrenceKind == null,
                            onClick = { selectedRecurrenceKind = null; showRepeatPicker = false },
                            label = { Text("None") }
                        )
                        NlpRecurrenceKind.entries.forEach { kind ->
                            FilterChip(
                                selected = selectedRecurrenceKind == kind,
                                onClick = { selectedRecurrenceKind = kind; showRepeatPicker = false },
                                label = {
                                    Text(kind.name.lowercase().replaceFirstChar { it.uppercase() })
                                }
                            )
                        }
                    }
                }

                if (showListPicker && lists.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lists.forEach { list ->
                            FilterChip(
                                selected = selectedListId == list.id,
                                onClick = {
                                    selectedListId = list.id
                                    showListPicker = false
                                },
                                leadingIcon = {
                                    TikkIcon(AppIcons.byKey(list.emoji), modifier = Modifier.size(16.dp))
                                },
                                label = { Text(list.name) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                    Button(
                        onClick = { submit(keepOpen = false) },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}
