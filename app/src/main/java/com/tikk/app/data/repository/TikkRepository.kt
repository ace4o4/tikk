package com.tikk.app.data.repository

import androidx.room.withTransaction
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.domain.ProgressCalculator
import com.tikk.app.domain.TaskProgressInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TikkRepository(
    private val db: TikkDatabase,
    private val progressCalculator: ProgressCalculator
) {
    private val listDao = db.taskListDao()
    private val taskDao = db.taskDao()
    private val subtaskDao = db.subtaskDao()
    private val dailyStatDao = db.dailyStatDao()

    fun observeLists(): Flow<List<TaskList>> = listDao.observeAll()

    fun observeAllTasksWithSubtasks(): Flow<List<TaskWithSubtasks>> =
        taskDao.observeAllWithSubtasks()

    fun observeTaskWithSubtasks(taskId: Long): Flow<TaskWithSubtasks?> =
        taskDao.observeByIdWithSubtasks(taskId)

    fun observeDailyStatsFrom(fromDate: LocalDate): Flow<List<DailyStat>> =
        dailyStatDao.observeFrom(fromDate)

    fun observeAllDailyStatsDesc(): Flow<List<DailyStat>> =
        dailyStatDao.observeAllDesc()

    fun observeTotalCompletedCount(): Flow<Int> =
        taskDao.observeTotalCompletedCount()

    suspend fun ensureDefaultLists() {
        val existing = listDao.getAll()
        if (existing.isEmpty()) {
            listDao.insert(
                TaskList(
                    id = TikkDatabase.TODAY_LIST_ID,
                    name = "Today",
                    emoji = "☀️",
                    colorHex = "#A55EFF",
                    sortOrder = 0
                )
            )
            listDao.insert(
                TaskList(
                    id = TikkDatabase.PERSONAL_LIST_ID,
                    name = "Personal",
                    emoji = "🏠",
                    colorHex = "#2ECC71",
                    sortOrder = 1
                )
            )
        }
    }

    suspend fun addTask(
        listId: Long,
        title: String,
        notes: String? = null,
        dueDate: LocalDate? = null,
        reminderAt: Long? = null,
        priority: Int = 0,
        subtaskTitles: List<String> = emptyList()
    ): Long {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Task title cannot be empty" }

        val taskId = db.withTransaction {
            val nextOrder = (taskDao.getMaxSortOrder(listId) ?: -1) + 1
            val insertedId = taskDao.insert(
                Task(
                    listId = listId,
                    title = trimmedTitle,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                    dueDate = dueDate,
                    reminderAt = reminderAt,
                    priority = priority,
                    sortOrder = nextOrder
                )
            )
            subtaskTitles
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEachIndexed { index, subTitle ->
                    subtaskDao.insert(
                        Subtask(
                            taskId = insertedId,
                            title = subTitle,
                            isDone = false,
                            sortOrder = index
                        )
                    )
                }
            insertedId
        }
        recordTodaySnapshot()
        return taskId
    }

    suspend fun updateTask(task: Task) {
        taskDao.update(task)
        recordTodaySnapshot()
    }

    suspend fun toggleTaskDone(taskId: Long, isDone: Boolean) {
        db.withTransaction {
            val current = taskDao.getById(taskId) ?: return@withTransaction
            val now = if (isDone) System.currentTimeMillis() else null
            taskDao.update(current.copy(isDone = isDone, completedAt = now))
            // Per PRD Section 4: If parent is ticked manually -> all subtasks become done (or undone when unticked)
            val subtasks = subtaskDao.getForTask(taskId)
            if (subtasks.isNotEmpty()) {
                subtaskDao.setAllDoneForTask(taskId, isDone)
            }
        }
        recordTodaySnapshot()
    }

    suspend fun deleteTask(taskId: Long): TaskWithSubtasks? {
        val existing = taskDao.getByIdWithSubtasks(taskId) ?: return null
        taskDao.deleteById(taskId)
        recordTodaySnapshot()
        return existing
    }

    suspend fun restoreTask(snapshot: TaskWithSubtasks) {
        db.withTransaction {
            taskDao.insert(snapshot.task)
            if (snapshot.subtasks.isNotEmpty()) {
                subtaskDao.insertAll(snapshot.subtasks)
            }
        }
        recordTodaySnapshot()
    }

    suspend fun reorderTasks(orderedTaskIds: List<Long>) {
        db.withTransaction {
            val all = taskDao.getAllWithSubtasks().associateBy { it.task.id }
            val updated = orderedTaskIds.mapIndexedNotNull { index, id ->
                all[id]?.task?.copy(sortOrder = index)
            }
            if (updated.isNotEmpty()) {
                taskDao.updateAll(updated)
            }
        }
    }

    suspend fun addSubtask(taskId: Long, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        db.withTransaction {
            val nextOrder = (subtaskDao.getMaxSortOrder(taskId) ?: -1) + 1
            subtaskDao.insert(
                Subtask(
                    taskId = taskId,
                    title = trimmed,
                    isDone = false,
                    sortOrder = nextOrder
                )
            )
            // Adding an undone subtask un-completes the parent if it was marked done
            val parent = taskDao.getById(taskId)
            if (parent != null && parent.isDone) {
                taskDao.update(parent.copy(isDone = false, completedAt = null))
            }
        }
        recordTodaySnapshot()
    }

    suspend fun toggleSubtask(subtask: Subtask) {
        db.withTransaction {
            val newDone = !subtask.isDone
            subtaskDao.update(subtask.copy(isDone = newDone))
            val siblings = subtaskDao.getForTask(subtask.taskId)
            val allDone = siblings.isNotEmpty() && siblings.all { it.isDone }
            val parent = taskDao.getById(subtask.taskId) ?: return@withTransaction
            if (allDone && !parent.isDone) {
                taskDao.update(parent.copy(isDone = true, completedAt = System.currentTimeMillis()))
            } else if (!allDone && parent.isDone) {
                taskDao.update(parent.copy(isDone = false, completedAt = null))
            }
        }
        recordTodaySnapshot()
    }

    suspend fun deleteSubtask(subtask: Subtask) {
        db.withTransaction {
            subtaskDao.delete(subtask)
            val remaining = subtaskDao.getForTask(subtask.taskId)
            if (remaining.isNotEmpty()) {
                val allDone = remaining.all { it.isDone }
                val parent = taskDao.getById(subtask.taskId)
                if (parent != null && allDone != parent.isDone) {
                    taskDao.update(
                        parent.copy(
                            isDone = allDone,
                            completedAt = if (allDone) System.currentTimeMillis() else null
                        )
                    )
                }
            }
        }
        recordTodaySnapshot()
    }

    suspend fun clearCompleted(listId: Long) {
        if (listId == TikkDatabase.TODAY_LIST_ID) {
            taskDao.deleteCompletedInToday(TikkDatabase.TODAY_LIST_ID, LocalDate.now())
        } else {
            taskDao.deleteCompletedInList(listId)
        }
        recordTodaySnapshot()
    }

    suspend fun addList(name: String, emoji: String, colorHex: String): Long {
        val nextOrder = (listDao.getMaxSortOrder() ?: 0) + 1
        return listDao.insert(
            TaskList(
                name = name.trim(),
                emoji = emoji.ifBlank { "📝" },
                colorHex = colorHex,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun updateList(list: TaskList) {
        listDao.update(list)
    }

    suspend fun deleteList(list: TaskList) {
        if (list.id == TikkDatabase.TODAY_LIST_ID) return
        listDao.delete(list)
        recordTodaySnapshot()
    }

    suspend fun getPendingReminders(now: Long): List<Task> =
        taskDao.getPendingReminders(now)

    suspend fun getTaskById(taskId: Long): Task? = taskDao.getById(taskId)

    suspend fun getAllLists(): List<TaskList> = listDao.getAll()

    suspend fun getAllTasksWithSubtasks(): List<TaskWithSubtasks> = taskDao.getAllWithSubtasks()

    suspend fun getAllDailyStats(): List<DailyStat> = dailyStatDao.getAll()

    suspend fun replaceAllData(
        lists: List<TaskList>,
        tasks: List<Task>,
        subtasks: List<Subtask>,
        stats: List<DailyStat>
    ) {
        db.withTransaction {
            subtaskDao.deleteAll()
            taskDao.deleteAll()
            listDao.deleteAll()
            dailyStatDao.deleteAll()

            listDao.insertAll(lists)
            taskDao.insertAll(tasks)
            subtaskDao.insertAll(subtasks)
            dailyStatDao.insertAll(stats)
        }
        ensureDefaultLists()
        recordTodaySnapshot()
    }

    suspend fun recordTodaySnapshot(today: LocalDate = LocalDate.now()) {
        val all = taskDao.getAllWithSubtasks()
        val inputs = all.map {
            TaskProgressInput(
                id = it.task.id,
                listId = it.task.listId,
                isDone = it.task.isDone,
                dueDate = it.task.dueDate,
                subtaskDoneStates = it.subtasks.map { s -> s.isDone }
            )
        }
        val todayResult = progressCalculator.calculateForList(
            allTasks = inputs,
            listId = TikkDatabase.TODAY_LIST_ID,
            todayListId = TikkDatabase.TODAY_LIST_ID,
            today = today
        )
        dailyStatDao.upsert(
            DailyStat(
                date = today,
                total = todayResult.totalCount,
                done = todayResult.doneCount
            )
        )
    }
}

