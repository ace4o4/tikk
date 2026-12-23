package com.tikk.app.domain

import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskWithSubtasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TaskRolloverTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun clockAt(year: Int, month: Int, day: Int, hour: Int, minute: Int, zone: ZoneId = istZone): Clock {
        val instant = LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant()
        return Clock.fixed(instant, zone)
    }

    @Test
    fun add3TasksDec23_complete1_advanceToDec24_carriesOver2AndSnapshots1Of3() {
        val dec23 = LocalDate.of(2026, 12, 23)
        val dec23CompletedMs = LocalDateTime.of(2026, 12, 23, 18, 0).atZone(istZone).toInstant().toEpochMilli()

        val initial = listOf(
            TaskWithSubtasks(Task(id = 1, listId = 1, title = "Task A", dueDate = dec23, isDone = true, completedAt = dec23CompletedMs), emptyList()),
            TaskWithSubtasks(Task(id = 2, listId = 1, title = "Task B", dueDate = dec23, isDone = false), emptyList()),
            TaskWithSubtasks(Task(id = 3, listId = 1, title = "Task C", dueDate = dec23, isDone = false), emptyList())
        )

        val dec24Clock = clockAt(2026, 12, 24, 0, 5)
        val plan = RolloverProcessor.computeRollover(
            allTasks = initial,
            existingStats = emptyList(),
            clock = dec24Clock,
            carryOverEnabled = true
        )

        // DailyStat for Dec 23 = 1/3
        assertEquals(1, plan.statsToUpsert.size)
        assertEquals(dec23, plan.statsToUpsert[0].date)
        assertEquals(3, plan.statsToUpsert[0].total)
        assertEquals(1, plan.statsToUpsert[0].done)

        // 2 unfinished tasks carried over to Dec 24 with originalDate = Dec 23 ("From yesterday")
        assertEquals(2, plan.tasksToUpdate.size)
        plan.tasksToUpdate.forEach { t ->
            assertEquals(LocalDate.of(2026, 12, 24), t.dueDate)
            assertEquals(dec23, t.originalDate)
            assertEquals("From yesterday", RolloverProcessor.formatCarryOverLabel(t.originalDate, LocalDate.of(2026, 12, 24)))
        }
        // Completed task stays on Dec 23
        assertEquals(dec23, RolloverProcessor.completedLocalDate(initial[0].task, istZone))
    }

    @Test
    fun advanceAcrossWeekBoundary_sunToMon_nothingDeleted() {
        val sunDec27 = LocalDate.of(2026, 12, 27)
        val tasks = listOf(
            TaskWithSubtasks(Task(id = 1, listId = 1, title = "Sunday task", dueDate = sunDec27, isDone = false), emptyList()),
            TaskWithSubtasks(
                Task(
                    id = 2,
                    listId = 1,
                    title = "Done Sunday",
                    dueDate = sunDec27,
                    isDone = true,
                    completedAt = LocalDateTime.of(2026, 12, 27, 15, 0).atZone(istZone).toInstant().toEpochMilli()
                ),
                emptyList()
            )
        )
        val monClock = clockAt(2026, 12, 28, 9, 0)
        val plan = RolloverProcessor.computeRollover(tasks, emptyList(), monClock, carryOverEnabled = true)

        assertTrue(plan.staleRecurringTaskIdsToDelete.isEmpty())
        assertEquals(1, plan.tasksToUpdate.size)
        assertEquals(LocalDate.of(2026, 12, 28), plan.tasksToUpdate[0].dueDate)
        assertEquals(sunDec27, plan.tasksToUpdate[0].originalDate)
    }

    @Test
    fun notOpenedFor5Days_carriesOverWith5DaysLabelAndIntactHistory() {
        val dec20 = LocalDate.of(2026, 12, 20)
        val dec25 = LocalDate.of(2026, 12, 25)
        val tasks = listOf(
            TaskWithSubtasks(Task(id = 1, listId = 1, title = "Old task", dueDate = dec20, isDone = false), emptyList())
        )
        val dec25Clock = clockAt(2026, 12, 25, 10, 0)
        val plan = RolloverProcessor.computeRollover(tasks, emptyList(), dec25Clock, carryOverEnabled = true)

        assertEquals(1, plan.tasksToUpdate.size)
        val updated = plan.tasksToUpdate[0]
        assertEquals(dec25, updated.dueDate)
        assertEquals(dec20, updated.originalDate)
        assertEquals("Carried over 5 days", RolloverProcessor.formatCarryOverLabel(updated.originalDate, dec25))
        assertEquals(1, plan.statsToUpsert.size)
        assertEquals(dec20, plan.statsToUpsert[0].date)
    }

    @Test
    fun istBoundaries_0030And2330_landOnCorrectLocalDate() {
        // 00:30 IST on Dec 24 (which is 19:00 UTC Dec 23!) must be Dec 24 in IST
        val ist0030 = clockAt(2026, 12, 24, 0, 30, istZone)
        assertEquals(LocalDate.of(2026, 12, 24), RolloverProcessor.todayLocal(ist0030))

        // 23:30 IST on Dec 24 (18:00 UTC Dec 24) must be Dec 24 in IST
        val ist2330 = clockAt(2026, 12, 24, 23, 30, istZone)
        assertEquals(LocalDate.of(2026, 12, 24), RolloverProcessor.todayLocal(ist2330))

        val completedAt0030 = Task(
            id = 10,
            listId = 1,
            title = "Late night",
            isDone = true,
            completedAt = Instant.now(ist0030).toEpochMilli()
        )
        assertEquals(LocalDate.of(2026, 12, 24), RolloverProcessor.completedLocalDate(completedAt0030, istZone))
    }

    @Test
    fun totalTaskCountNeverDecreasesAcrossRollover() {
        val dec21 = LocalDate.of(2026, 12, 21)
        val tasks = (1..5).map { i ->
            TaskWithSubtasks(
                Task(id = i.toLong(), listId = 1, title = "T$i", dueDate = dec21, isDone = i <= 2),
                emptyList()
            )
        }
        val dec26Clock = clockAt(2026, 12, 26, 8, 0)
        val plan = RolloverProcessor.computeRollover(tasks, emptyList(), dec26Clock, carryOverEnabled = true)

        assertTrue(plan.staleRecurringTaskIdsToDelete.isEmpty())
        assertEquals(3, plan.tasksToUpdate.size) // 3 unfinished moved, 2 done untouched -> total still 5
    }
}

