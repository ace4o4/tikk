package com.tikk.app.data.repository

import androidx.room.withTransaction
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
import com.tikk.app.data.entities.PlanWithMilestones
import com.tikk.app.data.entities.RecurrenceException
import com.tikk.app.data.entities.RecurrenceExceptionType
import com.tikk.app.data.entities.RecurrenceFrequency
import com.tikk.app.data.entities.RecurrenceScope
import com.tikk.app.data.entities.RecurrenceSeries
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.domain.ProgressCalculator
import com.tikk.app.domain.RecurrenceEngine
import com.tikk.app.domain.TaskProgressInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class TikkRepository(
    private val db: TikkDatabase,
    private val progressCalculator: ProgressCalculator
) {
    private val listDao = db.taskListDao()
    private val taskDao = db.taskDao()
    private val subtaskDao = db.subtaskDao()
    private val dailyStatDao = db.dailyStatDao()
    private val planDao = db.planDao()
    private val recurrenceDao = db.recurrenceDao()

    fun observeLists(): Flow<List<TaskList>> = listDao.observeAll()

    fun observeAllTasksWithSubtasks(): Flow<List<TaskWithSubtasks>> =
        taskDao.observeAllWithSubtasks()

    fun observeTaskWithSubtasks(taskId: Long): Flow<TaskWithSubtasks?> =
        taskDao.observeByIdWithSubtasks(taskId)

    fun observeAllDailyStatsDesc(): Flow<List<DailyStat>> =
        dailyStatDao.observeAllDesc()

    fun observeTotalCompletedCount(): Flow<Int> =
        taskDao.observeTotalCompletedCount()

    fun observeAllPlansWithMilestones(): Flow<List<PlanWithMilestones>> =
        planDao.observeAllPlansWithMilestones()

    suspend fun ensureDefaultLists() = withContext(Dispatchers.IO) {
        val existing = listDao.getAll()
        if (existing.isEmpty()) {
            listDao.insert(
                TaskList(
                    id = TikkDatabase.TODAY_LIST_ID,
                    name = "Today",
                    emoji = "sun",
                    colorHex = "#5B7CFF",
                    sortOrder = 0
                )
            )
            listDao.insert(
                TaskList(
                    id = TikkDatabase.PERSONAL_LIST_ID,
                    name = "Personal",
                    emoji = "home",
                    colorHex = "#5B7CFF",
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
        subtaskTitles: List<String> = emptyList(),
        planId: Long? = null,
        milestoneId: Long? = null
    ): Long = withContext(Dispatchers.IO) {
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
                    sortOrder = nextOrder,
                    planId = planId,
                    milestoneId = milestoneId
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
        taskId
    }

    suspend fun updateTask(task: Task) = withContext(Dispatchers.IO) {
        taskDao.update(task.copy(updatedAt = System.currentTimeMillis()))
        recordTodaySnapshot()
    }

    suspend fun saveTaskWithSubtasks(task: Task, subtasks: List<Subtask>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            taskDao.update(task.copy(updatedAt = now))
            val existing = subtaskDao.getForTask(task.id)
            val keptIds = subtasks.map { it.id }.filter { it > 0L }.toSet()
            existing.filter { it.id !in keptIds }.forEach { removed ->
                subtaskDao.delete(removed)
            }
            subtasks.forEachIndexed { index, sub ->
                val cleanTitle = sub.title.trim()
                if (cleanTitle.isNotEmpty()) {
                    if (sub.id <= 0L) {
                        subtaskDao.insert(
                            Subtask(
                                taskId = task.id,
                                title = cleanTitle,
                                isDone = sub.isDone,
                                sortOrder = index,
                                updatedAt = now
                            )
                        )
                    } else {
                        subtaskDao.update(
                            sub.copy(
                                title = cleanTitle,
                                sortOrder = index,
                                updatedAt = now
                            )
                        )
                    }
                }
            }
        }
        recordTodaySnapshot()
    }

    suspend fun toggleTaskDone(taskId: Long, isDone: Boolean) = withContext(Dispatchers.IO) {
        var seriesIdToRefresh: Long? = null
        db.withTransaction {
            val current = taskDao.getById(taskId) ?: return@withTransaction
            val now = if (isDone) System.currentTimeMillis() else null
            taskDao.update(current.copy(isDone = isDone, completedAt = now, updatedAt = System.currentTimeMillis()))
            if (isDone && current.recurrenceSeriesId != null) {
                seriesIdToRefresh = current.recurrenceSeriesId
            }
            val subtasks = subtaskDao.getForTask(taskId)
            if (subtasks.isNotEmpty()) {
                subtaskDao.setAllDoneForTask(taskId, isDone)
            }
            // If task is linked to a Plan milestone and ticked done, mark milestone done
            if (isDone && current.milestoneId != null) {
                val milestone = planDao.getMilestoneById(current.milestoneId)
                if (milestone != null && !milestone.isDone) {
                    planDao.updateMilestone(milestone.copy(isDone = true))
                    checkPlanAchieved(milestone.planId)
                }
            }
        }
        if (seriesIdToRefresh != null) {
            val today = LocalDate.now()
            materializeRecurrences(today.minusDays(7), today.plusDays(14))
        }
        recordTodaySnapshot()
    }

    suspend fun deleteTask(taskId: Long): TaskWithSubtasks? = withContext(Dispatchers.IO) {
        val existing = taskDao.getByIdWithSubtasks(taskId) ?: return@withContext null
        taskDao.deleteById(taskId)
        recordTodaySnapshot()
        existing
    }

    suspend fun restoreTask(snapshot: TaskWithSubtasks) = withContext(Dispatchers.IO) {
        db.withTransaction {
            taskDao.insert(snapshot.task)
            if (snapshot.subtasks.isNotEmpty()) {
                subtaskDao.insertAll(snapshot.subtasks)
            }
        }
        recordTodaySnapshot()
    }

    suspend fun reorderTasks(orderedTaskIds: List<Long>) = withContext(Dispatchers.IO) {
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

    suspend fun moveAllTasksToToday(fromDates: List<LocalDate>, today: LocalDate = LocalDate.now()) =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val all = taskDao.getAllWithSubtasks()
                val toMove = all
                    .map { it.task }
                    .filter { !it.isDone && it.dueDate != null && it.dueDate in fromDates }
                    .map { it.copy(dueDate = today) }
                if (toMove.isNotEmpty()) {
                    taskDao.updateAll(toMove)
                }
            }
            recordTodaySnapshot(today)
        }

    suspend fun moveRemainingTodayToTomorrow(today: LocalDate = LocalDate.now()) =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val tomorrow = today.plusDays(1)
                val all = taskDao.getAllWithSubtasks()
                val toMove = all
                    .map { it.task }
                    .filter { !it.isDone && (it.dueDate == today || (it.dueDate == null && it.listId == TikkDatabase.TODAY_LIST_ID)) }
                    .map { it.copy(dueDate = tomorrow) }
                if (toMove.isNotEmpty()) {
                    taskDao.updateAll(toMove)
                }
            }
            recordTodaySnapshot(today)
        }

    suspend fun addSubtask(taskId: Long, title: String) = withContext(Dispatchers.IO) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return@withContext
        db.withTransaction {
            val nextOrder = (subtaskDao.getMaxSortOrder(taskId) ?: -1) + 1
            subtaskDao.insert(
                Subtask(taskId = taskId, title = trimmed, isDone = false, sortOrder = nextOrder)
            )
            val parent = taskDao.getById(taskId)
            if (parent != null && parent.isDone) {
                taskDao.update(parent.copy(isDone = false, completedAt = null))
            }
        }
        recordTodaySnapshot()
    }

    suspend fun toggleSubtask(subtask: Subtask) = withContext(Dispatchers.IO) {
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

    suspend fun deleteSubtask(subtask: Subtask) = withContext(Dispatchers.IO) {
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

    // Plans & Milestones
    suspend fun addPlan(
        title: String,
        iconKey: String,
        colorHex: String,
        targetDate: LocalDate?,
        notes: String?,
        milestones: List<String>
    ): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            val planId = planDao.insertPlan(
                Plan(
                    title = title.trim(),
                    iconKey = iconKey,
                    colorHex = colorHex,
                    targetDate = targetDate,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            milestones.map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, m ->
                planDao.insertMilestone(
                    PlanMilestone(planId = planId, title = m, isDone = false, sortOrder = idx)
                )
            }
            planId
        }
    }

    suspend fun addMilestone(planId: Long, title: String) = withContext(Dispatchers.IO) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return@withContext
        db.withTransaction {
            val next = (planDao.getMaxMilestoneOrder(planId) ?: -1) + 1
            planDao.insertMilestone(PlanMilestone(planId = planId, title = trimmed, sortOrder = next))
            val plan = planDao.getPlanById(planId)
            if (plan != null && plan.isAchieved) {
                planDao.updatePlan(plan.copy(isAchieved = false, achievedAt = null))
            }
        }
    }

    suspend fun toggleMilestone(milestone: PlanMilestone): Boolean = withContext(Dispatchers.IO) {
        var achievedPlanNow = false
        db.withTransaction {
            planDao.updateMilestone(milestone.copy(isDone = !milestone.isDone))
            achievedPlanNow = checkPlanAchieved(milestone.planId)
        }
        achievedPlanNow
    }

    private suspend fun checkPlanAchieved(planId: Long): Boolean {
        val plan = planDao.getPlanById(planId) ?: return false
        val milestones = planDao.getMilestonesForPlan(planId)
        val allDone = milestones.isNotEmpty() && milestones.all { it.isDone }
        if (allDone && !plan.isAchieved) {
            planDao.updatePlan(plan.copy(isAchieved = true, achievedAt = System.currentTimeMillis()))
            return true
        } else if (!allDone && plan.isAchieved) {
            planDao.updatePlan(plan.copy(isAchieved = false, achievedAt = null))
        }
        return false
    }

    suspend fun deletePlan(plan: Plan) = withContext(Dispatchers.IO) {
        planDao.deletePlan(plan)
    }

    suspend fun clearAllCompletedTasks() = withContext(Dispatchers.IO) {
        db.withTransaction {
            val completed = taskDao.getAllWithSubtasks().filter { it.task.isDone }
            completed.forEach { taskDao.deleteById(it.task.id) }
        }
        recordTodaySnapshot()
    }

    suspend fun deleteAllPlans() = withContext(Dispatchers.IO) {
        db.withTransaction {
            planDao.deleteAllMilestones()
            planDao.deleteAllPlans()
        }
    }

    suspend fun resetAllData() = withContext(Dispatchers.IO) {
        db.withTransaction {
            subtaskDao.deleteAll()
            taskDao.deleteAll()
            listDao.deleteAll()
            dailyStatDao.deleteAll()
            planDao.deleteAllMilestones()
            planDao.deleteAllPlans()
        }
        ensureDefaultLists()
    }

    suspend fun scheduleMilestoneToDate(milestone: PlanMilestone, date: LocalDate) {
        addTask(
            listId = TikkDatabase.TODAY_LIST_ID,
            title = milestone.title,
            dueDate = date,
            planId = milestone.planId,
            milestoneId = milestone.id
        )
    }

    suspend fun getAllPlansWithMilestones(): List<PlanWithMilestones> =
        withContext(Dispatchers.IO) { planDao.getAllPlansWithMilestones() }

    suspend fun addList(name: String, iconKey: String, colorHex: String): Long =
        withContext(Dispatchers.IO) {
            val nextOrder = (listDao.getMaxSortOrder() ?: 0) + 1
            listDao.insert(
                TaskList(
                    name = name.trim(),
                    emoji = iconKey.ifBlank { "folder" },
                    colorHex = colorHex,
                    sortOrder = nextOrder
                )
            )
        }

    suspend fun updateList(list: TaskList) = withContext(Dispatchers.IO) {
        listDao.update(list)
    }

    suspend fun deleteList(list: TaskList) = withContext(Dispatchers.IO) {
        if (list.id == TikkDatabase.TODAY_LIST_ID) return@withContext
        listDao.delete(list)
        recordTodaySnapshot()
    }

    suspend fun getPendingReminders(now: Long): List<Task> =
        withContext(Dispatchers.IO) { taskDao.getPendingReminders(now) }

    suspend fun getTaskById(taskId: Long): Task? =
        withContext(Dispatchers.IO) { taskDao.getById(taskId) }

    suspend fun getAllLists(): List<TaskList> =
        withContext(Dispatchers.IO) { listDao.getAll() }

    suspend fun getAllTasksWithSubtasks(): List<TaskWithSubtasks> =
        withContext(Dispatchers.IO) { taskDao.getAllWithSubtasks() }

    suspend fun getAllDailyStats(): List<DailyStat> =
        withContext(Dispatchers.IO) { dailyStatDao.getAll() }

    suspend fun getAllRecurrenceSeries(): List<RecurrenceSeries> =
        withContext(Dispatchers.IO) { recurrenceDao.getAllSeries() }

    suspend fun getAllRecurrenceExceptions(): List<RecurrenceException> =
        withContext(Dispatchers.IO) { recurrenceDao.getAllExceptions() }

    suspend fun createRecurringSeries(
        series: RecurrenceSeries,
        windowStart: LocalDate = LocalDate.now().minusDays(7),
        windowEnd: LocalDate = LocalDate.now().plusDays(14)
    ): Long = withContext(Dispatchers.IO) {
        val id = recurrenceDao.insertSeries(series)
        materializeRecurrences(windowStart, windowEnd)
        id
    }

    suspend fun materializeRecurrences(
        windowStart: LocalDate,
        windowEnd: LocalDate
    ) = withContext(Dispatchers.IO) {
        val activeSeries = recurrenceDao.getActiveSeries()
        if (activeSeries.isEmpty()) return@withContext
        val allTasks = taskDao.getAllWithSubtasks().map { it.task }
        val allExceptions = recurrenceDao.getAllExceptions().groupBy { it.seriesId }

        db.withTransaction {
            for (series in activeSeries) {
                val seriesTasks = allTasks.filter { it.recurrenceSeriesId == series.id }
                val existingDates = seriesTasks.mapNotNull { it.occurrenceDate ?: it.dueDate }.toSet()
                val lastCompletedDate = seriesTasks
                    .filter { it.isDone }
                    .mapNotNull { it.occurrenceDate ?: it.dueDate }
                    .maxOrNull()
                val dates = RecurrenceEngine.generateOccurrences(
                    series = series,
                    windowStart = windowStart,
                    windowEnd = windowEnd,
                    exceptions = allExceptions[series.id].orEmpty(),
                    lastCompletedDate = lastCompletedDate
                )
                for (date in dates) {
                    if (date !in existingDates) {
                        val reminderAt = series.reminderMinutesOfDay?.let { mins ->
                            date.atTime(mins / 60, mins % 60)
                                .atZone(java.time.ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                        }
                        val nextOrder = (taskDao.getMaxSortOrder(series.listId) ?: -1) + 1
                        taskDao.insert(
                            Task(
                                listId = series.listId,
                                title = series.title,
                                notes = series.notes,
                                dueDate = date,
                                reminderAt = reminderAt,
                                priority = series.priority,
                                sortOrder = nextOrder,
                                recurrenceSeriesId = series.id,
                                occurrenceDate = date
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun deleteRecurringTask(task: Task, scope: RecurrenceScope) = withContext(Dispatchers.IO) {
        val seriesId = task.recurrenceSeriesId
        if (seriesId == null || scope == RecurrenceScope.THIS_ONLY) {
            db.withTransaction {
                if (seriesId != null) {
                    val orig = task.occurrenceDate ?: task.dueDate
                    if (orig != null) {
                        recurrenceDao.insertException(
                            RecurrenceException(
                                seriesId = seriesId,
                                originalDate = orig,
                                type = RecurrenceExceptionType.SKIPPED
                            )
                        )
                    }
                }
                taskDao.deleteById(task.id)
            }
        } else if (scope == RecurrenceScope.THIS_AND_FUTURE) {
            val pivot = task.occurrenceDate ?: task.dueDate ?: LocalDate.now()
            db.withTransaction {
                val series = recurrenceDao.getSeriesById(seriesId)
                if (series != null) {
                    recurrenceDao.updateSeries(
                        series.copy(
                            endDate = pivot.minusDays(1),
                            isActive = !pivot.minusDays(1).isBefore(series.startDate),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
                val toDelete = taskDao.getAllWithSubtasks()
                    .map { it.task }
                    .filter { t ->
                        t.recurrenceSeriesId == seriesId &&
                            !t.isDone &&
                            (t.occurrenceDate ?: t.dueDate)?.let { !it.isBefore(pivot) } == true
                    }
                toDelete.forEach { taskDao.deleteById(it.id) }
            }
        } else {
            db.withTransaction {
                val toDelete = taskDao.getAllWithSubtasks()
                    .map { it.task }
                    .filter { it.recurrenceSeriesId == seriesId && !it.isDone }
                toDelete.forEach { taskDao.deleteById(it.id) }
                recurrenceDao.deleteSeriesById(seriesId)
            }
        }
        recordTodaySnapshot()
    }

    suspend fun replaceAllData(
        lists: List<TaskList>,
        tasks: List<Task>,
        subtasks: List<Subtask>,
        stats: List<DailyStat>,
        plans: List<Plan> = emptyList(),
        milestones: List<PlanMilestone> = emptyList(),
        recurrenceSeries: List<RecurrenceSeries> = emptyList(),
        recurrenceExceptions: List<RecurrenceException> = emptyList()
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            recurrenceDao.deleteAllExceptions()
            recurrenceDao.deleteAllSeries()
            subtaskDao.deleteAll()
            taskDao.deleteAll()
            listDao.deleteAll()
            dailyStatDao.deleteAll()
            planDao.deleteAllMilestones()
            planDao.deleteAllPlans()

            listDao.insertAll(lists)
            if (recurrenceSeries.isNotEmpty()) recurrenceDao.insertAllSeries(recurrenceSeries)
            if (recurrenceExceptions.isNotEmpty()) recurrenceDao.insertAllExceptions(recurrenceExceptions)
            taskDao.insertAll(tasks)
            subtaskDao.insertAll(subtasks)
            dailyStatDao.insertAll(stats)
            if (plans.isNotEmpty()) planDao.insertPlans(plans)
            if (milestones.isNotEmpty()) planDao.insertMilestones(milestones)
        }
        ensureDefaultLists()
        recordTodaySnapshot()
    }

    suspend fun mergeAllData(
        incomingLists: List<TaskList>,
        incomingTasks: List<Task>,
        incomingSubtasks: List<Subtask>,
        incomingStats: List<DailyStat>,
        incomingPlans: List<Plan>,
        incomingMilestones: List<PlanMilestone>,
        incomingSeries: List<RecurrenceSeries> = emptyList(),
        incomingExceptions: List<RecurrenceException> = emptyList()
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            if (incomingSeries.isNotEmpty()) recurrenceDao.insertAllSeries(incomingSeries)
            if (incomingExceptions.isNotEmpty()) recurrenceDao.insertAllExceptions(incomingExceptions)
            // Merge lists by uuid (newer updatedAt wins)
            val existingLists = listDao.getAll().associateBy { it.uuid }.toMutableMap()
            val listIdMap = mutableMapOf<Long, Long>()
            for (inc in incomingLists) {
                val cur = existingLists[inc.uuid]
                if (cur == null) {
                    val newId = listDao.insert(inc.copy(id = 0))
                    listIdMap[inc.id] = newId
                    existingLists[inc.uuid] = inc.copy(id = newId)
                } else {
                    listIdMap[inc.id] = cur.id
                    if (inc.updatedAt > cur.updatedAt) {
                        listDao.update(inc.copy(id = cur.id))
                    }
                }
            }

            // Merge plans by uuid
            val existingPlans = planDao.getAllPlansWithMilestones().map { it.plan }.associateBy { it.uuid }.toMutableMap()
            val planIdMap = mutableMapOf<Long, Long>()
            for (inc in incomingPlans) {
                val cur = existingPlans[inc.uuid]
                if (cur == null) {
                    val newId = planDao.insertPlan(inc.copy(id = 0))
                    planIdMap[inc.id] = newId
                } else {
                    planIdMap[inc.id] = cur.id
                    if (inc.updatedAt > cur.updatedAt) {
                        planDao.updatePlan(inc.copy(id = cur.id))
                    }
                }
            }

            // Merge milestones by uuid
            val existingMs = planDao.getAllPlansWithMilestones().flatMap { it.milestones }.associateBy { it.uuid }
            val msIdMap = mutableMapOf<Long, Long>()
            for (inc in incomingMilestones) {
                val targetPlanId = planIdMap[inc.planId] ?: inc.planId
                val cur = existingMs[inc.uuid]
                if (cur == null) {
                    val newId = planDao.insertMilestone(inc.copy(id = 0, planId = targetPlanId))
                    msIdMap[inc.id] = newId
                } else {
                    msIdMap[inc.id] = cur.id
                    if (inc.updatedAt > cur.updatedAt) {
                        planDao.updateMilestone(inc.copy(id = cur.id, planId = targetPlanId))
                    }
                }
            }

            // Merge tasks by uuid
            val existingTasks = taskDao.getAllWithSubtasks().map { it.task }.associateBy { it.uuid }
            val taskIdMap = mutableMapOf<Long, Long>()
            for (inc in incomingTasks) {
                val targetListId = listIdMap[inc.listId] ?: TikkDatabase.TODAY_LIST_ID
                val targetPlanId = inc.planId?.let { planIdMap[it] ?: it }
                val targetMsId = inc.milestoneId?.let { msIdMap[it] ?: it }
                val cur = existingTasks[inc.uuid]
                if (cur == null) {
                    val newId = taskDao.insert(
                        inc.copy(id = 0, listId = targetListId, planId = targetPlanId, milestoneId = targetMsId)
                    )
                    taskIdMap[inc.id] = newId
                } else {
                    taskIdMap[inc.id] = cur.id
                    if (inc.updatedAt > cur.updatedAt) {
                        taskDao.update(
                            inc.copy(id = cur.id, listId = targetListId, planId = targetPlanId, milestoneId = targetMsId)
                        )
                    }
                }
            }

            // Merge subtasks by uuid
            val existingSubs = subtaskDao.getAll().associateBy { it.uuid }
            for (inc in incomingSubtasks) {
                val targetTaskId = taskIdMap[inc.taskId] ?: continue
                val cur = existingSubs[inc.uuid]
                if (cur == null) {
                    subtaskDao.insert(inc.copy(id = 0, taskId = targetTaskId))
                } else if (inc.updatedAt > cur.updatedAt) {
                    subtaskDao.update(inc.copy(id = cur.id, taskId = targetTaskId))
                }
            }

            // Merge daily stats by date
            val existingStats = dailyStatDao.getAll().associateBy { it.date }
            for (inc in incomingStats) {
                val cur = existingStats[inc.date]
                if (cur == null || inc.updatedAt > cur.updatedAt) {
                    dailyStatDao.upsert(inc)
                }
            }
        }
        ensureDefaultLists()
        recordTodaySnapshot()
    }

    suspend fun hasUserTasks(): Boolean = withContext(Dispatchers.IO) {
        taskDao.getAllWithSubtasks().isNotEmpty()
    }

    suspend fun performDayRollover(
        clock: java.time.Clock = java.time.Clock.systemDefaultZone(),
        carryOverEnabled: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val allTasks = taskDao.getAllWithSubtasks()
        val existingStats = dailyStatDao.getAll()
        val plan = com.tikk.app.domain.RolloverProcessor.computeRollover(
            allTasks = allTasks,
            existingStats = existingStats,
            clock = clock,
            carryOverEnabled = carryOverEnabled,
            calculator = progressCalculator
        )
        if (plan.statsToUpsert.isEmpty() &&
            plan.tasksToUpdate.isEmpty() &&
            plan.recurringExceptionsToInsert.isEmpty() &&
            plan.staleRecurringTaskIdsToDelete.isEmpty()
        ) {
            return@withContext
        }
        db.withTransaction {
            plan.statsToUpsert.forEach { dailyStatDao.upsert(it) }
            if (plan.tasksToUpdate.isNotEmpty()) {
                taskDao.updateAll(plan.tasksToUpdate)
            }
            if (plan.recurringExceptionsToInsert.isNotEmpty()) {
                recurrenceDao.insertAllExceptions(plan.recurringExceptionsToInsert)
            }
            plan.staleRecurringTaskIdsToDelete.forEach { taskDao.deleteById(it) }
        }
    }

    suspend fun recordTodaySnapshot(today: LocalDate = LocalDate.now()) = withContext(Dispatchers.IO) {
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
