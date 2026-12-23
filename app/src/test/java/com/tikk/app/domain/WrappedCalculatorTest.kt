package com.tikk.app.domain

import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.entities.TaskWithSubtasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class WrappedCalculatorTest {

    @Test
    fun below30Tasks_marksHasEnoughDataFalse() {
        val tasks = (1..10).map { i ->
            TaskWithSubtasks(
                task = Task(
                    id = i.toLong(),
                    listId = 1L,
                    title = "Task $i",
                    isDone = true,
                    dueDate = LocalDate.of(2026, 6, i)
                ),
                subtasks = emptyList()
            )
        }
        val summary = WrappedCalculator.compute(
            year = 2026,
            tasks = tasks,
            lists = listOf(TaskList(id = 1L, name = "Today", emoji = "sun", colorHex = "#5B7CFF")),
            stats = emptyList(),
            plans = emptyList()
        )
        assertFalse(summary.hasEnoughData)
        assertEquals(10, summary.totalCompleted)
    }

    @Test
    fun above30Tasks_computesTopMonthPowerHourAndPersonality() {
        val zone = ZoneId.of("UTC")
        val completedMillis = LocalDateTime.of(2026, 8, 10, 7, 30).atZone(zone).toInstant().toEpochMilli()
        val tasks = (1..35).map { i ->
            TaskWithSubtasks(
                task = Task(
                    id = i.toLong(),
                    listId = 1L,
                    title = if (i <= 5) "Drink water" else "Task $i",
                    isDone = true,
                    completedAt = completedMillis,
                    dueDate = LocalDate.of(2026, 8, 10)
                ),
                subtasks = emptyList()
            )
        }
        val stats = listOf(
            DailyStat(date = LocalDate.of(2026, 8, 10), total = 5, done = 5)
        )
        val summary = WrappedCalculator.compute(
            year = 2026,
            tasks = tasks,
            lists = listOf(TaskList(id = 1L, name = "Today", emoji = "sun", colorHex = "#5B7CFF")),
            stats = stats,
            plans = emptyList(),
            zoneId = zone
        )
        assertTrue(summary.hasEnoughData)
        assertEquals(35, summary.totalCompleted)
        assertEquals(7, summary.powerHour)
        assertEquals("Early Bird", summary.personalityTitle)
        assertTrue(summary.topRepeatedTasks.first().startsWith("Drink water (5"))
    }
}

