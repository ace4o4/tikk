package com.tikk.app.ui.home

import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.domain.RolloverProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class WeekNavigationTest {

    @Test
    fun relativeWeekLabels_matchSpec() {
        assertEquals("THIS WEEK", relativeWeekLabel(0L))
        assertEquals("Last week", relativeWeekLabel(-1L))
        assertEquals("Next week", relativeWeekLabel(1L))
        assertEquals("2 weeks ago", relativeWeekLabel(-2L))
        assertEquals("In 3 weeks", relativeWeekLabel(3L))
    }

    @Test
    fun withCarryOverOff_tasksInLastThisNextWeek_neverMoveAfter1Or8Days() {
        val zone = ZoneId.of("Asia/Kolkata")
        val lastWeekTask = Task(id = 1, listId = 1, title = "Last week", dueDate = LocalDate.of(2026, 12, 16))
        val thisWeekTask = Task(id = 2, listId = 1, title = "This week", dueDate = LocalDate.of(2026, 12, 23))
        val nextWeekTask = Task(id = 3, listId = 1, title = "Next week", dueDate = LocalDate.of(2026, 12, 30))
        val tasks = listOf(
            TaskWithSubtasks(lastWeekTask, emptyList()),
            TaskWithSubtasks(thisWeekTask, emptyList()),
            TaskWithSubtasks(nextWeekTask, emptyList())
        )

        // Advance clock by 1 day
        val clockPlus1 = Clock.fixed(LocalDateTime.of(2026, 12, 24, 9, 0).atZone(zone).toInstant(), zone)
        val plan1 = RolloverProcessor.computeRollover(tasks, emptyList(), clockPlus1, carryOverEnabled = false)
        assertTrue(plan1.tasksToUpdate.isEmpty())
        assertTrue(plan1.staleRecurringTaskIdsToDelete.isEmpty())

        // Advance clock by 8 days
        val clockPlus8 = Clock.fixed(LocalDateTime.of(2026, 12, 31, 9, 0).atZone(zone).toInstant(), zone)
        val plan8 = RolloverProcessor.computeRollover(tasks, emptyList(), clockPlus8, carryOverEnabled = false)
        assertTrue(plan8.tasksToUpdate.isEmpty())
        assertTrue(plan8.staleRecurringTaskIdsToDelete.isEmpty())
    }
}

