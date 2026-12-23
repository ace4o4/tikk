package com.tikk.app.domain

import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.RecurrenceException
import com.tikk.app.data.entities.RecurrenceExceptionType
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskWithSubtasks
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class RolloverPlan(
    val statsToUpsert: List<DailyStat>,
    val tasksToUpdate: List<Task>,
    val recurringExceptionsToInsert: List<RecurrenceException>,
    val staleRecurringTaskIdsToDelete: List<Long>
)

/**
 * Pure Kotlin rollover planner using an injectable [Clock] and local time zone.
 * - Never deletes user tasks (only removes uncompleted past recurring instances after marking them missed).
 * - Snapshots yesterday's DailyStat BEFORE carrying unfinished tasks forward.
 */
object RolloverProcessor {

    fun todayLocal(clock: Clock = Clock.systemDefaultZone()): LocalDate =
        LocalDate.now(clock)

    fun completedLocalDate(task: Task, zoneId: ZoneId): LocalDate? {
        val ms = task.completedAt ?: return task.dueDate
        return Instant.ofEpochMilli(ms).atZone(zoneId).toLocalDate()
    }

    fun formatCarryOverLabel(originalDate: LocalDate?, today: LocalDate): String? {
        if (originalDate == null || !originalDate.isBefore(today)) return null
        val days = ChronoUnit.DAYS.between(originalDate, today).toInt()
        return when {
            days <= 0 -> null
            days == 1 -> "From yesterday"
            else -> "Carried over $days days"
        }
    }

    fun computeRollover(
        allTasks: List<TaskWithSubtasks>,
        existingStats: List<DailyStat>,
        clock: Clock,
        carryOverEnabled: Boolean,
        calculator: ProgressCalculator = ProgressCalculator()
    ): RolloverPlan {
        val today = LocalDate.now(clock)
        val zoneId = clock.zone
        val nowMillis = clock.millis()

        // 1. Snapshot DailyStat for all past dates (< today) that have tasks BEFORE moving anything
        val existingStatByDate = existingStats.associateBy { it.date }
        val pastDatesWithTasks = allTasks
            .mapNotNull { item ->
                val t = item.task
                if (t.isDone) completedLocalDate(t, zoneId) else t.dueDate
            }
            .filter { it.isBefore(today) }
            .distinct()

        val statsToUpsert = mutableListOf<DailyStat>()
        for (pastDate in pastDatesWithTasks) {
            val dayTasks = allTasks.filter { item ->
                val t = item.task
                if (t.isDone) {
                    completedLocalDate(t, zoneId) == pastDate
                } else {
                    t.dueDate == pastDate
                }
            }
            if (dayTasks.isEmpty()) continue
            val inputs = dayTasks.map {
                TaskProgressInput(
                    id = it.task.id,
                    listId = it.task.listId,
                    isDone = it.task.isDone,
                    dueDate = it.task.dueDate,
                    subtaskDoneStates = it.subtasks.map { s -> s.isDone }
                )
            }
            val result = calculator.calculate(inputs)
            val prev = existingStatByDate[pastDate]
            // Preserve higher historical total if tasks were already carried over earlier
            if (prev == null) {
                statsToUpsert.add(
                    DailyStat(
                        date = pastDate,
                        total = result.totalCount,
                        done = result.doneCount,
                        updatedAt = nowMillis
                    )
                )
            }
        }

        // 2. Carry over unfinished non-recurring tasks with dueDate < today
        val tasksToUpdate = mutableListOf<Task>()
        if (carryOverEnabled) {
            for (item in allTasks) {
                val t = item.task
                if (!t.isDone && t.recurrenceSeriesId == null && t.dueDate != null && t.dueDate.isBefore(today)) {
                    tasksToUpdate.add(
                        t.copy(
                            originalDate = t.originalDate ?: t.dueDate,
                            dueDate = today,
                            updatedAt = nowMillis
                        )
                    )
                }
            }
        }

        // 3. Recurring tasks: missed past occurrences don't pile up; mark missed and clear stale instance
        val recurringExceptions = mutableListOf<RecurrenceException>()
        val staleRecurringIds = mutableListOf<Long>()
        for (item in allTasks) {
            val t = item.task
            val seriesId = t.recurrenceSeriesId ?: continue
            val occDate = t.occurrenceDate ?: t.dueDate ?: continue
            if (!t.isDone && occDate.isBefore(today)) {
                recurringExceptions.add(
                    RecurrenceException(
                        seriesId = seriesId,
                        originalDate = occDate,
                        type = RecurrenceExceptionType.SKIPPED,
                        updatedAt = nowMillis
                    )
                )
                staleRecurringIds.add(t.id)
            }
        }

        return RolloverPlan(
            statsToUpsert = statsToUpsert,
            tasksToUpdate = tasksToUpdate,
            recurringExceptionsToInsert = recurringExceptions,
            staleRecurringTaskIdsToDelete = staleRecurringIds
        )
    }
}

