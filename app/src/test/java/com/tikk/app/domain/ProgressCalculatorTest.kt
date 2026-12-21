package com.tikk.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ProgressCalculatorTest {

    private val calculator = ProgressCalculator()
    private val todayListId = 1L
    private val today = LocalDate.of(2026, 12, 21)

    @Test
    fun `empty task list returns 0 percent and 0 of 0`() {
        val result = calculator.calculate(emptyList())
        assertEquals(0, result.percentage)
        assertEquals(0, result.doneCount)
        assertEquals(0, result.totalCount)
        assertEquals(0f, result.fraction, 0.0001f)
    }

    @Test
    fun `10 tasks with 7 done returns exactly 70 percent and 7 of 10`() {
        val tasks = (1L..10L).map { id ->
            TaskProgressInput(
                id = id,
                listId = todayListId,
                isDone = id <= 7L,
                dueDate = null,
                subtaskDoneStates = emptyList()
            )
        }
        val result = calculator.calculate(tasks)
        assertEquals(70, result.percentage)
        assertEquals(7, result.doneCount)
        assertEquals(10, result.totalCount)
        assertEquals(0.7f, result.fraction, 0.0001f)
    }

    @Test
    fun `task with 5 subtasks and 2 done plus 1 undone task returns 20 percent`() {
        val tasks = listOf(
            TaskProgressInput(
                id = 1L,
                listId = todayListId,
                isDone = false,
                dueDate = null,
                subtaskDoneStates = listOf(true, true, false, false, false)
            ),
            TaskProgressInput(
                id = 2L,
                listId = todayListId,
                isDone = false,
                dueDate = null,
                subtaskDoneStates = emptyList()
            )
        )
        val result = calculator.calculate(tasks)
        assertEquals(20, result.percentage)
        assertEquals(0, result.doneCount)
        assertEquals(2, result.totalCount)
    }

    @Test
    fun `task with all subtasks done contributes 1 and counts as done`() {
        val tasks = listOf(
            TaskProgressInput(
                id = 1L,
                listId = todayListId,
                isDone = true,
                dueDate = null,
                subtaskDoneStates = listOf(true, true, true)
            )
        )
        val result = calculator.calculate(tasks)
        assertEquals(100, result.percentage)
        assertEquals(1, result.doneCount)
        assertEquals(1, result.totalCount)
    }

    @Test
    fun `today list includes tasks in today list plus tasks from other lists due today without duplicates`() {
        val tasks = listOf(
            TaskProgressInput(1L, listId = todayListId, isDone = true, dueDate = null, subtaskDoneStates = emptyList()),
            TaskProgressInput(2L, listId = todayListId, isDone = false, dueDate = today, subtaskDoneStates = emptyList()),
            TaskProgressInput(3L, listId = 2L, isDone = true, dueDate = today, subtaskDoneStates = emptyList()),
            TaskProgressInput(4L, listId = 2L, isDone = false, dueDate = today.plusDays(1), subtaskDoneStates = emptyList()),
            TaskProgressInput(5L, listId = 2L, isDone = true, dueDate = null, subtaskDoneStates = emptyList())
        )
        // Relevant for Today: id 1 (done), id 2 (undone), id 3 (done) -> 2 of 3 = 67%
        val result = calculator.calculateForList(
            allTasks = tasks,
            listId = todayListId,
            todayListId = todayListId,
            today = today
        )
        assertEquals(67, result.percentage)
        assertEquals(2, result.doneCount)
        assertEquals(3, result.totalCount)
    }

    @Test
    fun `non-today list only includes tasks in that list`() {
        val tasks = listOf(
            TaskProgressInput(1L, listId = todayListId, isDone = true, dueDate = null, subtaskDoneStates = emptyList()),
            TaskProgressInput(2L, listId = 2L, isDone = true, dueDate = today, subtaskDoneStates = emptyList()),
            TaskProgressInput(3L, listId = 2L, isDone = false, dueDate = null, subtaskDoneStates = emptyList())
        )
        val result = calculator.calculateForList(
            allTasks = tasks,
            listId = 2L,
            todayListId = todayListId,
            today = today
        )
        assertEquals(50, result.percentage)
        assertEquals(1, result.doneCount)
        assertEquals(2, result.totalCount)
    }

    @Test
    fun `calculateSubtasks computes exact fraction and percentage`() {
        val result = calculator.calculateSubtasks(listOf(true, false, true, false))
        assertEquals(50, result.percentage)
        assertEquals(2, result.doneCount)
        assertEquals(4, result.totalCount)
        assertEquals(0.5f, result.fraction, 0.0001f)
    }
}

