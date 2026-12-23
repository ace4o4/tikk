package com.tikk.app.domain

import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskWithSubtasks
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CompletedTaskStaysOnDayTest {

    @Test
    fun completingTaskOnAnyDay_keepsItOnItsScheduledDate() {
        val zone = ZoneId.of("Asia/Kolkata")
        val lastWeek = LocalDate.of(2026, 12, 16)
        val earlierThisWeek = LocalDate.of(2026, 12, 21)
        val today = LocalDate.of(2026, 12, 23)
        val nextWeek = LocalDate.of(2026, 12, 30)

        val completedNowMs = LocalDateTime.of(2026, 12, 23, 20, 40).atZone(zone).toInstant().toEpochMilli()

        val tasks = listOf(lastWeek, earlierThisWeek, today, nextWeek).mapIndexed { i, d ->
            TaskWithSubtasks(
                Task(
                    id = (i + 1).toLong(),
                    listId = 1L,
                    title = "Task $d",
                    dueDate = d,
                    isDone = true,
                    completedAt = completedNowMs
                ),
                emptyList()
            )
        }

        // Grouping by scheduled dueDate keeps every task on its own day
        val grouped = tasks.groupBy { it.task.dueDate }
        assertEquals(1, grouped[lastWeek]?.size)
        assertEquals(1, grouped[earlierThisWeek]?.size)
        assertEquals(1, grouped[today]?.size)
        assertEquals(1, grouped[nextWeek]?.size)

        // Rollover with carryOver=false over +1 and +8 days preserves all 4 tasks on their original dates
        val plus1 = Clock.fixed(LocalDateTime.of(2026, 12, 24, 9, 0).atZone(zone).toInstant(), zone)
        val plus8 = Clock.fixed(LocalDateTime.of(2026, 12, 31, 9, 0).atZone(zone).toInstant(), zone)
        assertEquals(0, RolloverProcessor.computeRollover(tasks, emptyList(), plus1, false).tasksToUpdate.size)
        assertEquals(0, RolloverProcessor.computeRollover(tasks, emptyList(), plus8, false).tasksToUpdate.size)
    }
}

