package com.tikk.app.domain

import com.tikk.app.data.entities.RecurrenceException
import com.tikk.app.data.entities.RecurrenceExceptionType
import com.tikk.app.data.entities.RecurrenceFrequency
import com.tikk.app.data.entities.RecurrenceSeries
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RecurrenceEngineTest {

    @Test
    fun dailyInterval2_generatesEveryOtherDay() {
        val series = RecurrenceSeries(
            id = 1,
            listId = 1,
            title = "Water plants",
            frequency = RecurrenceFrequency.DAILY,
            interval = 2,
            startDate = LocalDate.of(2026, 12, 21)
        )
        val dates = RecurrenceEngine.generateOccurrences(
            series,
            windowStart = LocalDate.of(2026, 12, 21),
            windowEnd = LocalDate.of(2026, 12, 27)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 23),
                LocalDate.of(2026, 12, 25),
                LocalDate.of(2026, 12, 27)
            ),
            dates
        )
    }

    @Test
    fun weeklyWeekdaysMask_generatesMonWedFri() {
        val series = RecurrenceSeries(
            id = 2,
            listId = 1,
            title = "Gym",
            frequency = RecurrenceFrequency.WEEKLY,
            weekdaysMask = RecurrenceEngine.dayOfWeekMask(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            startDate = LocalDate.of(2026, 12, 21)
        )
        val dates = RecurrenceEngine.generateOccurrences(
            series,
            windowStart = LocalDate.of(2026, 12, 21),
            windowEnd = LocalDate.of(2026, 12, 27)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 23),
                LocalDate.of(2026, 12, 25)
            ),
            dates
        )
    }

    @Test
    fun monthlyLastDay_handlesFebAnd30DayMonths() {
        val series = RecurrenceSeries(
            id = 3,
            listId = 1,
            title = "Month end review",
            frequency = RecurrenceFrequency.MONTHLY,
            isLastDayOfMonth = true,
            startDate = LocalDate.of(2026, 1, 31)
        )
        val dates = RecurrenceEngine.generateOccurrences(
            series,
            windowStart = LocalDate.of(2026, 1, 1),
            windowEnd = LocalDate.of(2026, 4, 30)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 4, 30)
            ),
            dates
        )
    }

    @Test
    fun afterCompletion_schedulesFromLastCompleted() {
        val series = RecurrenceSeries(
            id = 4,
            listId = 1,
            title = "Change filter",
            frequency = RecurrenceFrequency.DAILY,
            interval = 3,
            afterCompletion = true,
            startDate = LocalDate.of(2026, 12, 18)
        )
        val dates = RecurrenceEngine.generateOccurrences(
            series,
            windowStart = LocalDate.of(2026, 12, 20),
            windowEnd = LocalDate.of(2026, 12, 28),
            lastCompletedDate = LocalDate.of(2026, 12, 21)
        )
        assertEquals(listOf(LocalDate.of(2026, 12, 24)), dates)
    }

    @Test
    fun exceptions_skipAndMove() {
        val series = RecurrenceSeries(
            id = 5,
            listId = 1,
            title = "Standup",
            frequency = RecurrenceFrequency.DAILY,
            startDate = LocalDate.of(2026, 12, 21)
        )
        val ex = listOf(
            RecurrenceException(seriesId = 5, originalDate = LocalDate.of(2026, 12, 22), type = RecurrenceExceptionType.SKIPPED),
            RecurrenceException(seriesId = 5, originalDate = LocalDate.of(2026, 12, 23), type = RecurrenceExceptionType.MOVED, movedToDate = LocalDate.of(2026, 12, 25))
        )
        val dates = RecurrenceEngine.generateOccurrences(
            series,
            windowStart = LocalDate.of(2026, 12, 21),
            windowEnd = LocalDate.of(2026, 12, 25),
            exceptions = ex
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 24),
                LocalDate.of(2026, 12, 25)
            ),
            dates
        )
    }
}

