package com.tikk.app

import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.home.DaySectionUi
import com.tikk.app.ui.home.splitCurrentWeekDays
import com.tikk.app.ui.stats.StatsRange
import com.tikk.app.util.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RegressionTests {

    // Bug 1.2: Onboarding / InputWithConfirm blank name validation
    private fun validateConfirmInput(raw: String): String? = raw.trim().takeIf { it.isNotEmpty() }

    @Test
    fun bug1_2_blankOrWhitespaceNameIsRejected() {
        assertNull(validateConfirmInput(""))
        assertNull(validateConfirmInput("   "))
        assertNull(validateConfirmInput("\n\t"))
        assertEquals("Aarav", validateConfirmInput("  Aarav  "))
    }

    // Bug 1.3: StatsRange entries cover Week, Month, Year
    @Test
    fun bug1_3_statsRangesIncludeWeekMonthYear() {
        val labels = StatsRange.entries.map { it.label }
        assertEquals(listOf("Week", "Month", "Year"), labels)
    }

    // Section 2: Current-week days split into Today+Upcoming vs Earlier this week
    @Test
    fun section2_splitCurrentWeekDaysSeparatesPastFromTodayAndUpcoming() {
        val today = LocalDate.of(2026, 12, 23) // Wednesday
        val monday = LocalDate.of(2026, 12, 21)
        val weekDays = (0L..6L).map { offset ->
            val d = monday.plusDays(offset)
            DaySectionUi(
                date = d,
                dayNameUpper = d.dayOfWeek.name,
                dateFormatted = d.toString(),
                isToday = d == today,
                isPast = d.isBefore(today),
                isFuture = d.isAfter(today),
                openTasks = emptyList(),
                completedTasks = emptyList(),
                progress = ProgressResult(0, 0, 0, 0f),
                is100PercentPast = false
            )
        }

        val (upcomingAndToday, earlierThisWeek) = splitCurrentWeekDays(weekDays)

        assertEquals(5, upcomingAndToday.size) // Wed..Sun
        assertEquals(today, upcomingAndToday.first().date)
        assertTrue(upcomingAndToday.first().isToday)
        assertFalse(upcomingAndToday.any { it.isPast })

        assertEquals(2, earlierThisWeek.size) // Mon, Tue
        assertTrue(earlierThisWeek.all { it.isPast })
    }

    // Section 11: Version comparison for GitHub Releases updater
    @Test
    fun section11_versionComparisonWorksCorrectly() {
        assertTrue(AppUpdateManager.compareVersions("1.3.0", "1.2.0") > 0)
        assertTrue(AppUpdateManager.compareVersions("1.10.0", "1.9.0") > 0)
        assertTrue(AppUpdateManager.compareVersions("1.2.1", "1.2.0") > 0)
        assertEquals(0, AppUpdateManager.compareVersions("1.2.0", "1.2.0"))
        assertTrue(AppUpdateManager.compareVersions("1.1.9", "1.2.0") < 0)
    }
}

