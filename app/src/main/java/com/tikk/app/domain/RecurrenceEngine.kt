package com.tikk.app.domain

import com.tikk.app.data.entities.RecurrenceException
import com.tikk.app.data.entities.RecurrenceExceptionType
import com.tikk.app.data.entities.RecurrenceFrequency
import com.tikk.app.data.entities.RecurrenceSeries
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object RecurrenceEngine {

    fun dayOfWeekMask(days: Set<DayOfWeek>): Int {
        var mask = 0
        for (d in days) {
            mask = mask or (1 shl (d.value - 1))
        }
        return mask
    }

    fun daysFromMask(mask: Int): Set<DayOfWeek> {
        val result = mutableSetOf<DayOfWeek>()
        for (d in DayOfWeek.entries) {
            if ((mask and (1 shl (d.value - 1))) != 0) {
                result.add(d)
            }
        }
        return result
    }

    fun fromNlpSpec(
        spec: NlpRecurrenceSpec,
        startDate: LocalDate,
        listId: Long,
        title: String,
        notes: String? = null,
        priority: Int = 0,
        reminderMinutesOfDay: Int? = null
    ): RecurrenceSeries {
        val freq = when (spec.kind) {
            NlpRecurrenceKind.DAILY -> RecurrenceFrequency.DAILY
            NlpRecurrenceKind.WEEKDAYS, NlpRecurrenceKind.WEEKLY -> RecurrenceFrequency.WEEKLY
            NlpRecurrenceKind.MONTHLY -> RecurrenceFrequency.MONTHLY
            NlpRecurrenceKind.YEARLY -> RecurrenceFrequency.YEARLY
        }
        val mask = if (spec.daysOfWeek.isNotEmpty()) {
            dayOfWeekMask(spec.daysOfWeek)
        } else if (freq == RecurrenceFrequency.WEEKLY) {
            dayOfWeekMask(setOf(startDate.dayOfWeek))
        } else 0
        return RecurrenceSeries(
            listId = listId,
            title = title,
            notes = notes,
            priority = priority,
            reminderMinutesOfDay = reminderMinutesOfDay,
            frequency = freq,
            interval = spec.interval.coerceAtLeast(1),
            weekdaysMask = mask,
            dayOfMonth = if (freq == RecurrenceFrequency.MONTHLY) startDate.dayOfMonth else null,
            startDate = startDate
        )
    }

    /**
     * Lazily generates occurrence dates for [series] within [windowStart]..[windowEnd] inclusive.
     */
    fun generateOccurrences(
        series: RecurrenceSeries,
        windowStart: LocalDate,
        windowEnd: LocalDate,
        exceptions: List<RecurrenceException> = emptyList(),
        lastCompletedDate: LocalDate? = null
    ): List<LocalDate> {
        if (!series.isActive || windowEnd.isBefore(series.startDate) || windowEnd.isBefore(windowStart)) {
            return emptyList()
        }
        val effectiveEnd = listOfNotNull(windowEnd, series.endDate).minOrNull() ?: windowEnd
        if (effectiveEnd.isBefore(series.startDate)) return emptyList()

        val interval = series.interval.coerceAtLeast(1)
        val exceptionByOriginal = exceptions.associateBy { it.originalDate }
        val rawDates = mutableListOf<LocalDate>()

        if (series.afterCompletion) {
            val anchor = lastCompletedDate ?: series.startDate
            val nextDate = if (lastCompletedDate == null) {
                anchor
            } else {
                advanceByRule(anchor, series, interval)
            }
            if (!nextDate.isBefore(windowStart) && !nextDate.isAfter(effectiveEnd)) {
                rawDates.add(nextDate)
            }
        } else {
            when (series.frequency) {
                RecurrenceFrequency.DAILY -> {
                    var cursor = series.startDate
                    if (cursor.isBefore(windowStart)) {
                        val daysBetween = ChronoUnit.DAYS.between(cursor, windowStart)
                        val steps = (daysBetween / interval) * interval
                        cursor = cursor.plusDays(steps)
                        while (cursor.isBefore(windowStart)) cursor = cursor.plusDays(interval.toLong())
                    }
                    var totalCount = ChronoUnit.DAYS.between(series.startDate, cursor).toInt() / interval
                    while (!cursor.isAfter(effectiveEnd)) {
                        if (series.maxOccurrences != null && totalCount >= series.maxOccurrences) break
                        rawDates.add(cursor)
                        cursor = cursor.plusDays(interval.toLong())
                        totalCount++
                    }
                }

                RecurrenceFrequency.WEEKLY -> {
                    val activeDays = daysFromMask(series.weekdaysMask).ifEmpty { setOf(series.startDate.dayOfWeek) }
                    val startWeekMonday = series.startDate.minusDays((series.startDate.dayOfWeek.value - 1).toLong())
                    var weekCursor = startWeekMonday
                    var countBeforeWindow = 0
                    if (weekCursor.plusDays(6).isBefore(windowStart)) {
                        val weeksBetween = ChronoUnit.WEEKS.between(weekCursor, windowStart)
                        val skippedCycles = weeksBetween / interval
                        if (series.maxOccurrences != null) {
                            // Count exact occurrences before window if maxOccurrences is bounded
                            var scan = startWeekMonday
                            while (scan.plusDays(6).isBefore(windowStart)) {
                                for (d in 0L..6L) {
                                    val cand = scan.plusDays(d)
                                    if (!cand.isBefore(series.startDate) && cand.dayOfWeek in activeDays) countBeforeWindow++
                                }
                                scan = scan.plusWeeks(interval.toLong())
                            }
                            weekCursor = scan
                        } else {
                            weekCursor = weekCursor.plusWeeks(skippedCycles * interval)
                        }
                    }
                    var totalCount = countBeforeWindow
                    while (!weekCursor.isAfter(effectiveEnd)) {
                        for (d in 0L..6L) {
                            val cand = weekCursor.plusDays(d)
                            if (cand.isBefore(series.startDate)) continue
                            if (cand.isAfter(effectiveEnd)) break
                            if (cand.dayOfWeek in activeDays) {
                                if (series.maxOccurrences != null && totalCount >= series.maxOccurrences) {
                                    return applyExceptions(rawDates, exceptionByOriginal, windowStart, effectiveEnd)
                                }
                                if (!cand.isBefore(windowStart)) rawDates.add(cand)
                                totalCount++
                            }
                        }
                        weekCursor = weekCursor.plusWeeks(interval.toLong())
                    }
                }

                RecurrenceFrequency.MONTHLY -> {
                    val targetDom = series.dayOfMonth ?: series.startDate.dayOfMonth
                    var ym = YearMonth.from(series.startDate)
                    var count = 0
                    while (!ym.atDay(1).isAfter(effectiveEnd)) {
                        val day = if (series.isLastDayOfMonth) ym.lengthOfMonth() else targetDom.coerceAtMost(ym.lengthOfMonth())
                        val cand = ym.atDay(day)
                        if (!cand.isBefore(series.startDate) && !cand.isAfter(effectiveEnd)) {
                            if (series.maxOccurrences != null && count >= series.maxOccurrences) break
                            if (!cand.isBefore(windowStart)) rawDates.add(cand)
                            count++
                        }
                        ym = ym.plusMonths(interval.toLong())
                    }
                }

                RecurrenceFrequency.YEARLY -> {
                    val targetMonth = series.startDate.month
                    val targetDom = series.startDate.dayOfMonth
                    var year = series.startDate.year
                    var count = 0
                    while (LocalDate.of(year, 1, 1) <= effectiveEnd) {
                        val ym = YearMonth.of(year, targetMonth)
                        val cand = ym.atDay(targetDom.coerceAtMost(ym.lengthOfMonth()))
                        if (!cand.isBefore(series.startDate) && !cand.isAfter(effectiveEnd)) {
                            if (series.maxOccurrences != null && count >= series.maxOccurrences) break
                            if (!cand.isBefore(windowStart)) rawDates.add(cand)
                            count++
                        }
                        year += interval
                    }
                }
            }
        }

        return applyExceptions(rawDates, exceptionByOriginal, windowStart, effectiveEnd)
    }

    private fun applyExceptions(
        rawDates: List<LocalDate>,
        exceptionByOriginal: Map<LocalDate, RecurrenceException>,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): List<LocalDate> {
        val result = linkedSetOf<LocalDate>()
        for (date in rawDates) {
            val ex = exceptionByOriginal[date]
            when (ex?.type) {
                RecurrenceExceptionType.SKIPPED -> Unit
                RecurrenceExceptionType.MOVED -> {
                    val moved = ex.movedToDate
                    if (moved != null && !moved.isBefore(windowStart) && !moved.isAfter(windowEnd)) {
                        result.add(moved)
                    }
                }
                else -> result.add(date)
            }
        }
        // Also include occurrences from outside rawDates that were moved INTO this window
        for ((orig, ex) in exceptionByOriginal) {
            if (ex.type == RecurrenceExceptionType.MOVED) {
                val moved = ex.movedToDate
                if (moved != null && !moved.isBefore(windowStart) && !moved.isAfter(windowEnd) && orig !in rawDates) {
                    result.add(moved)
                }
            }
        }
        return result.sorted()
    }

    private fun advanceByRule(anchor: LocalDate, series: RecurrenceSeries, interval: Int): LocalDate =
        when (series.frequency) {
            RecurrenceFrequency.DAILY -> anchor.plusDays(interval.toLong())
            RecurrenceFrequency.WEEKLY -> anchor.plusWeeks(interval.toLong())
            RecurrenceFrequency.MONTHLY -> {
                val nextYm = YearMonth.from(anchor).plusMonths(interval.toLong())
                val dom = if (series.isLastDayOfMonth) nextYm.lengthOfMonth() else (series.dayOfMonth ?: anchor.dayOfMonth).coerceAtMost(nextYm.lengthOfMonth())
                nextYm.atDay(dom)
            }
            RecurrenceFrequency.YEARLY -> {
                val nextYear = anchor.year + interval
                val ym = YearMonth.of(nextYear, anchor.month)
                ym.atDay(anchor.dayOfMonth.coerceAtMost(ym.lengthOfMonth()))
            }
        }
}

