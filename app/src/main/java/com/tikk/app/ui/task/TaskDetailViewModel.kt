package com.tikk.app.ui.task

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.domain.ProgressResult
import com.tikk.app.util.ReminderScheduler
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TaskDetailUiState(
    val taskWithSubtasks: TaskWithSubtasks? = null,
    val lists: List<TaskList> = emptyList(),
    val subtaskProgress: ProgressResult = ProgressResult(0, 0, 0, 0f),
    val hapticsEnabled: Boolean = true
)

class TaskDetailViewModel(
    application: Application,
    private val taskId: Long
) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val repository = app.container.repository
    private val calculator = app.container.progressCalculator
    private val preferences = app.container.userPreferences

    val uiState: StateFlow<TaskDetailUiState> = combine(
        repository.observeTaskWithSubtasks(taskId),
        repository.observeLists(),
        preferences.settings
    ) { item, lists, settings ->
        val subProgress = if (item != null) {
            calculator.calculateSubtasks(item.orderedSubtasks.map { it.isDone })
        } else {
            ProgressResult(0, 0, 0, 0f)
        }
        TaskDetailUiState(
            taskWithSubtasks = item,
            lists = lists,
            subtaskProgress = subProgress,
            hapticsEnabled = settings.hapticsEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskDetailUiState()
    )

    fun saveAllChanges(
        task: Task,
        title: String,
        notes: String?,
        dueDate: LocalDate?,
        reminderAt: Long?,
        listId: Long,
        priority: Int,
        subtasks: List<Subtask>,
        onSaved: () -> Unit
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val updated = task.copy(
                title = trimmed,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                dueDate = dueDate,
                reminderAt = reminderAt,
                listId = listId,
                priority = priority
            )
            repository.saveTaskWithSubtasks(updated, subtasks)
            if (reminderAt != null && !updated.isDone) {
                ReminderScheduler.schedule(app, updated.id, updated.title, reminderAt)
            } else {
                ReminderScheduler.cancel(app, updated.id)
            }
            TikkWidgetUpdater.requestUpdate(app)
            onSaved()
        }
    }

    fun updateTaskDetails(
        task: Task,
        title: String,
        notes: String?,
        dueDate: LocalDate?,
        reminderAt: Long?,
        priority: Int
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val updated = task.copy(
                title = trimmed,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                dueDate = dueDate,
                reminderAt = reminderAt,
                priority = priority
            )
            repository.updateTask(updated)
            if (reminderAt != null && !updated.isDone) {
                ReminderScheduler.schedule(app, updated.id, updated.title, reminderAt)
            } else {
                ReminderScheduler.cancel(app, updated.id)
            }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun toggleTaskDone(isDone: Boolean) {
        viewModelScope.launch {
            repository.toggleTaskDone(taskId, isDone)
            if (isDone) ReminderScheduler.cancel(app, taskId)
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun addSubtask(title: String) {
        viewModelScope.launch {
            repository.addSubtask(taskId, title)
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun toggleSubtask(subtask: Subtask) {
        viewModelScope.launch {
            repository.toggleSubtask(subtask)
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun deleteSubtask(subtask: Subtask) {
        viewModelScope.launch {
            repository.deleteSubtask(subtask)
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun deleteTask(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            ReminderScheduler.cancel(app, taskId)
            TikkWidgetUpdater.requestUpdate(app)
            onDeleted()
        }
    }

    class Factory(
        private val application: Application,
        private val taskId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return TaskDetailViewModel(application, taskId) as T
        }
    }
}

