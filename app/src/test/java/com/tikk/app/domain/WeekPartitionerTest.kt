package com.tikk.app.domain

import com.tikk.app.ui.home.DaySectionUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class WeekPartitionerTest {

    private fun makeDay(date: LocalDate, today: LocalDate): DaySectionUi = DaySectionUi(
        date = date,
        dayNameUpper = date.dayOfWeek.name,
        dateFormatted = date.toString(),
        isToday = date == today,
        isPast = date.isBefore(today),
        isFuture = date.isAfter(today),
        openTasks = emptyList(),
        completedTasks = emptyList(),
        progress = ProgressResult(0, 0, 0, 0f),
        is100PercentPast = false
    )

    @Test
    fun everyWeekdayAsToday_mondayAndSundayStart_neverPutsTodayInEarlier() {
        val baseMonday = LocalDate.of(2026, 12, 21)
        for (weekStartDay in listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)) {
            for (offset in 0L..6L) {
                val today = baseMonday.plusDays(offset)
                val weekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
                val days = (0L..6L).map { makeDay(weekStart.plusDays(it), today) }

                val result = partitionWeek(
                    days = days,
                    today = today,
                    weekStartsOn = weekStartDay,
                    isCurrentWeekView = true
                )
                assertNotNull("todaySection missing for today=$today start=$weekStartDay", result.todaySection)
                assertEquals(today, result.todaySection?.date)
                assertTrue(result.earlierThisWeek.none { it.date == today || it.date.isAfter(today) })
                assertTrue(result.upcoming.all { it.date.isAfter(today) })
                assertEquals(7, result.earlierThisWeek.size + 1 + result.upcoming.size)
            }
        }
    }

    @Test
    fun yearBoundary_dec31ToJan1_partitionsCorrectly() {
        val dec31 = LocalDate.of(2026, 12, 31) // Thursday
        val jan1 = LocalDate.of(2027, 1, 1)    // Friday
        for (today in listOf(dec31, jan1)) {
            val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val days = (0L..6L).map { makeDay(start.plusDays(it), today) }
            val result = partitionWeek(days, today, DayOfWeek.MONDAY, isCurrentWeekView = true)
            assertEquals(today, result.todaySection?.date)
            assertTrue(result.earlierThisWeek.all { it.date.isBefore(today) })
            assertTrue(result.upcoming.all { it.date.isAfter(today) })
        }
    }

    @Test
    fun istBoundaries_0005And2355_andTimezoneChange() {
        val ist = ZoneId.of("Asia/Kolkata")
        var currentClock = Clock.fixed(LocalDateTime.of(2026, 12, 23, 0, 5).atZone(ist).toInstant(), ist)
        var currentZone = ist
        val provider = TodayProvider(clockProvider = { currentClock }, zoneProvider = { currentZone })
        assertEquals(LocalDate.of(2026, 12, 23), provider.current())

        // 23:55 IST same day
        currentClock = Clock.fixed(LocalDateTime.of(2026, 12, 23, 23, 55).atZone(ist).toInstant(), ist)
        assertEquals(LocalDate.of(2026, 12, 23), provider.refresh("2355"))

        // Time-zone switches to Tokyo (+9) -> 23:55 IST is 03:25 Dec 24 JST!
        currentZone = ZoneId.of("Asia/Tokyo")
        assertEquals(LocalDate.of(2026, 12, 24), provider.refresh("tz_change"))
    }
}

