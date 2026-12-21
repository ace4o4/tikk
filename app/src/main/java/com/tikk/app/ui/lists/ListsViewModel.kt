package com.tikk.app.ui.lists

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.entities.TaskList
import com.tikk.app.domain.ProgressResult
import com.tikk.app.domain.TaskProgressInput
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ListCardUi(
    val list: TaskList,
    val progress: ProgressResult
)

class ListsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val repository = app.container.repository
    private val calculator = app.container.progressCalculator

    val listsState: StateFlow<List<ListCardUi>> = combine(
        repository.observeLists(),
        repository.observeAllTasksWithSubtasks()
    ) { lists, allTasks ->
        val today = LocalDate.now()
        val inputs = allTasks.map {
            TaskProgressInput(
                id = it.task.id,
                listId = it.task.listId,
                isDone = it.task.isDone,
                dueDate = it.task.dueDate,
                subtaskDoneStates = it.subtasks.map { s -> s.isDone }
            )
        }
        lists.map { list ->
            ListCardUi(
                list = list,
                progress = calculator.calculateForList(
                    allTasks = inputs,
                    listId = list.id,
                    todayListId = TikkDatabase.TODAY_LIST_ID,
                    today = today
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun createList(name: String, emoji: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addList(name, emoji, colorHex)
        }
    }

    fun updateList(list: TaskList, name: String, emoji: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateList(list.copy(name = name.trim(), emoji = emoji, colorHex = colorHex))
        }
    }

    fun deleteList(list: TaskList) {
        viewModelScope.launch {
            repository.deleteList(list)
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return ListsViewModel(application) as T
        }
    }
}

