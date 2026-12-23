package com.tikk.app.domain

import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.PlanWithMilestones
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.util.TikkBackupEngine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

data class WrappedSummary(
    val year: Int,
    val totalCompleted: Int,
    val avgPerWeek: Float,
    val longestStreak: Int,
    val currentStreak: Int,
    val bestMonthName: String,
    val bestMonthCount: Int,
    val monthCounts: List<Pair<String, Int>>,
    val bestWeekdayName: String,
    val powerHour: Int,
    val topListName: String,
    val topRepeatedTasks: List<String>,
    val plansAchievedCount: Int,
    val totalMilestonesDone: Int,
    val perfectDaysCount: Int,
    val perfectWeeksCount: Int,
    val personalityTitle: String,
    val personalitySubtitle: String,
    val hasEnoughData: Boolean
)

object WrappedCalculator {

    fun isWrappedSeason(today: LocalDate = LocalDate.now()): Boolean =
        (today.monthValue == 12 && today.dayOfMonth >= 15) ||
            (today.monthValue == 1 && today.dayOfMonth <= 15)

    fun activeWrappedYear(today: LocalDate = LocalDate.now()): Int =
        if (today.monthValue == 1 && today.dayOfMonth <= 15) today.year - 1 else today.year

    fun compute(
        year: Int,
        tasks: List<TaskWithSubtasks>,
        lists: List<TaskList>,
        stats: List<DailyStat>,
        plans: List<PlanWithMilestones>,
        only100PercentStreak: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WrappedSummary {
        val completedInYear = tasks.map { it.task }.filter { t ->
            if (!t.isDone) return@filter false
            val date = t.completedAt?.let {
                Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
            } ?: t.dueDate ?: return@filter false
            date.year == year
        }

        val totalCompleted = completedInYear.size
        val avgPerWeek = totalCompleted / 52f

        val yearStats = stats.filter { it.date.year == year }
        val streakInfo = TikkBackupEngine.recomputeStreakFromHistory(
            stats = yearStats,
            only100Percent = only100PercentStreak
        )

        val monthMap = completedInYear.groupingBy { t ->
            val d = t.completedAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() } ?: t.dueDate!!
            d.month
        }.eachCount()

        val monthCounts = Month.entries.map { m ->
            m.getDisplayName(TextStyle.SHORT, Locale.getDefault()) to (monthMap[m] ?: 0)
        }
        val bestMonth = monthMap.maxByOrNull { it.value }
        val bestMonthName = bestMonth?.key?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: "December"
        val bestMonthCount = bestMonth?.value ?: 0

        val weekdayMap = completedInYear.groupingBy { t ->
            val d = t.completedAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() } ?: t.dueDate!!
            d.dayOfWeek
        }.eachCount()
        val bestWeekdayName = weekdayMap.maxByOrNull { it.value }?.key
            ?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: "Monday"

        val hourMap = completedInYear.mapNotNull { t ->
            t.completedAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).hour }
        }.groupingBy { it }.eachCount()
        val powerHour = hourMap.maxByOrNull { it.value }?.key ?: 10

        val listNameById = lists.associate { it.id to it.name }
        val topListId = completedInYear.groupingBy { it.listId }.eachCount().maxByOrNull { it.value }?.key
        val topListName = topListId?.let { listNameById[it] } ?: "Today"

        val topRepeatedTasks = completedInYear
            .groupingBy { it.title.trim() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { "${it.key} (${it.value}×)" }

        val plansAchievedCount = plans.count { it.plan.isAchieved }
        val totalMilestonesDone = plans.sumOf { p -> p.milestones.count { it.isDone } }

        val perfectDays = yearStats.filter { it.total > 0 && it.done >= it.total }
        val perfectDaysCount = perfectDays.size

        val wf = WeekFields.ISO
        val perfectWeeksCount = yearStats
            .groupBy { "${it.date.get(wf.weekBasedYear())}-W${it.date.get(wf.weekOfWeekBasedYear())}" }
            .count { (_, days) -> days.size >= 5 && days.all { it.total > 0 && it.done >= it.total } }

        val weekendCount = (weekdayMap[DayOfWeek.SATURDAY] ?: 0) + (weekdayMap[DayOfWeek.SUNDAY] ?: 0)
        val (personalityTitle, personalitySubtitle) = when {
            streakInfo.best >= 14 -> "Steady Streaker" to "Consistency is your superpower."
            totalCompleted > 0 && weekendCount * 2 >= totalCompleted -> "Weekend Warrior" to "You turn weekends into momentum."
            powerHour in 5..10 -> "Early Bird" to "You win the morning before the rush."
            powerHour >= 21 || powerHour <= 3 -> "Night Owl" to "Quiet nights fuel your best focus."
            else -> "Flow Finder" to "Calm, steady progress every single day."
        }

        return WrappedSummary(
            year = year,
            totalCompleted = totalCompleted,
            avgPerWeek = avgPerWeek,
            longestStreak = streakInfo.best,
            currentStreak = streakInfo.current,
            bestMonthName = bestMonthName,
            bestMonthCount = bestMonthCount,
            monthCounts = monthCounts,
            bestWeekdayName = bestWeekdayName,
            powerHour = powerHour,
            topListName = topListName,
            topRepeatedTasks = topRepeatedTasks,
            plansAchievedCount = plansAchievedCount,
            totalMilestonesDone = totalMilestonesDone,
            perfectDaysCount = perfectDaysCount,
            perfectWeeksCount = perfectWeeksCount,
            personalityTitle = personalityTitle,
            personalitySubtitle = personalitySubtitle,
            hasEnoughData = totalCompleted >= 30
        )
    }
}

