package com.tikk.app.domain

import com.tikk.app.ui.home.DaySectionUi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class WeekSections(
    val today: LocalDate,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val todaySection: DaySectionUi?,
    val upcoming: List<DaySectionUi>,
    val earlierThisWeek: List<DaySectionUi>
) {
    val todayAndUpcoming: List<DaySectionUi>
        get() = listOfNotNull(todaySection) + upcoming
}

/**
 * Pure week partitioning function with built-in sanity guard.
 * - todaySection: date == today
 * - upcoming: today < date <= weekEnd
 * - earlierThisWeek: weekStart <= date < today
 */
fun partitionWeek(
    days: List<DaySectionUi>,
    today: LocalDate,
    weekStartsOn: DayOfWeek,
    isCurrentWeekView: Boolean = true,
    trigger: String = "unknown",
    onDebugLog: ((String) -> Unit)? = null,
    onSanityError: ((String) -> Unit)? = null
): WeekSections {
    val expectedStart = today.with(TemporalAdjusters.previousOrSame(weekStartsOn))
    val expectedEnd = expectedStart.plusDays(6)

    val dayDates = days.map { it.date }
    val actualStart = dayDates.minOrNull() ?: expectedStart
    val actualEnd = dayDates.maxOrNull() ?: expectedEnd

    val weekStart = if (isCurrentWeekView) expectedStart else actualStart
    val weekEnd = if (isCurrentWeekView) expectedEnd else actualEnd

    var todaySection = days.firstOrNull { it.date == today }
    var upcoming = days.filter { it.date.isAfter(today) && !it.date.isAfter(weekEnd) }
    var earlier = days.filter { !it.date.isBefore(weekStart) && it.date.isBefore(today) }

    // Sanity guard: in the current week view, today MUST fall within [weekStart, weekEnd]
    // and must NEVER end up inside earlierThisWeek.
    if (isCurrentWeekView) {
        val todayInRange = !today.isBefore(weekStart) && !today.isAfter(weekEnd)
        val todayLeakedIntoEarlier = earlier.any { it.date == today }
        if (!todayInRange || todayLeakedIntoEarlier) {
            val freshToday = LocalDate.now(ZoneId.systemDefault())
            val freshStart = freshToday.with(TemporalAdjusters.previousOrSame(weekStartsOn))
            val freshEnd = freshStart.plusDays(6)
            onSanityError?.invoke(
                "partitionWeek sanity guard tripped! trigger=$trigger today=$today range=$weekStart..$weekEnd " +
                    "todayLeaked=$todayLeakedIntoEarlier -> recomputing with freshToday=$freshToday"
            )
            todaySection = days.firstOrNull { it.date == freshToday }
            upcoming = days.filter { it.date.isAfter(freshToday) && !it.date.isAfter(freshEnd) }
            earlier = days.filter { !it.date.isBefore(freshStart) && it.date.isBefore(freshToday) }
            return WeekSections(
                today = freshToday,
                weekStart = freshStart,
                weekEnd = freshEnd,
                todaySection = todaySection,
                upcoming = upcoming,
                earlierThisWeek = earlier
            )
        }
    }

    onDebugLog?.invoke(
        "partitionWeek trigger=$trigger today=$today week=$weekStart..$weekEnd " +
            "todaySec=${todaySection?.date} upcoming=${upcoming.map { it.date }} earlier=${earlier.map { it.date }}"
    )

    return WeekSections(
        today = today,
        weekStart = weekStart,
        weekEnd = weekEnd,
        todaySection = todaySection,
        upcoming = upcoming,
        earlierThisWeek = earlier
    )
}

