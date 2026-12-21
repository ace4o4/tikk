package com.tikk.app.domain

import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Pure Kotlin representation of a task's progress state.
 */
data class TaskProgressInput(
    val id: Long,
    val listId: Long,
    val isDone: Boolean,
    val dueDate: LocalDate?,
    val subtaskDoneStates: List<Boolean>
)

data class ProgressResult(
    val percentage: Int,
    val doneCount: Int,
    val totalCount: Int,
    val fraction: Float
)

/**
 * Pure Kotlin progress calculator implementing Section 4 of the PRD:
 * - Each top-level task counts as 1 unit.
 * - Task WITHOUT subtasks: contributes 1.0 if done, else 0.0.
 * - Task WITH subtasks: contributes (doneSubtasks / totalSubtasks).
 * - List progress % = round(sum(contributions) / numberOfTasks * 100).
 * - "Today" progress = tasks in Today list + tasks from any list with dueDate == today (deduplicated).
 * - 0 tasks -> 0%.
 */
class ProgressCalculator {

    fun calculateForList(
        allTasks: List<TaskProgressInput>,
        listId: Long,
        todayListId: Long,
        today: LocalDate = LocalDate.now()
    ): ProgressResult {
        val relevantTasks = if (listId == todayListId) {
            allTasks.filter { it.listId == todayListId || it.dueDate == today }
                .distinctBy { it.id }
        } else {
            allTasks.filter { it.listId == listId }
        }
        return calculate(relevantTasks)
    }

    fun calculate(tasks: List<TaskProgressInput>): ProgressResult {
        if (tasks.isEmpty()) {
            return ProgressResult(
                percentage = 0,
                doneCount = 0,
                totalCount = 0,
                fraction = 0f
            )
        }

        val totalContribution = tasks.sumOf { taskContribution(it) }
        val rawFraction = (totalContribution / tasks.size.toDouble()).coerceIn(0.0, 1.0)
        val percentage = (rawFraction * 100.0).roundToInt().coerceIn(0, 100)
        val doneCount = tasks.count { isEffectivelyDone(it) }

        return ProgressResult(
            percentage = percentage,
            doneCount = doneCount,
            totalCount = tasks.size,
            fraction = rawFraction.toFloat()
        )
    }

    fun calculateSubtasks(subtaskDoneStates: List<Boolean>): ProgressResult {
        if (subtaskDoneStates.isEmpty()) {
            return ProgressResult(percentage = 0, doneCount = 0, totalCount = 0, fraction = 0f)
        }
        val done = subtaskDoneStates.count { it }
        val total = subtaskDoneStates.size
        val fraction = done.toFloat() / total.toFloat()
        return ProgressResult(
            percentage = (fraction * 100f).roundToInt().coerceIn(0, 100),
            doneCount = done,
            totalCount = total,
            fraction = fraction
        )
    }

    fun taskContribution(task: TaskProgressInput): Double {
        return if (task.subtaskDoneStates.isEmpty()) {
            if (task.isDone) 1.0 else 0.0
        } else {
            val doneSubtasks = task.subtaskDoneStates.count { it }
            doneSubtasks.toDouble() / task.subtaskDoneStates.size.toDouble()
        }
    }

    private fun isEffectivelyDone(task: TaskProgressInput): Boolean {
        return if (task.subtaskDoneStates.isEmpty()) {
            task.isDone
        } else {
            task.subtaskDoneStates.all { it } || task.isDone
        }
    }
}

