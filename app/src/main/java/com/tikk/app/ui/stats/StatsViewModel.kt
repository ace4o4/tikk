package com.tikk.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.domain.TaskProgressInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

enum class StatsRange(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

data class DayBarUi(
    val date: LocalDate,
    val percentage: Int,
    val done: Int,
    val total: Int,
    val isToday: Boolean
)

data class CalendarDayCell(
    val date: LocalDate,
    val is100Percent: Boolean,
    val hasCompletedAny: Boolean,
    val isToday: Boolean,
    val isPast: Boolean
)

data class MonthBarUi(
    val month: Int,
    val label: String,
    val done: Int,
    val percentage: Int,
    val isCurrentMonth: Boolean
)

data class YearHeatCell(
    val date: LocalDate,
    val doneCount: Int
)

data class StatsUiState(
    val todayPercentage: Int = 0,
    val todayDone: Int = 0,
    val todayTotal: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompletedAllTime: Int = 0,
    val selectedRange: StatsRange = StatsRange.WEEK,
    val periodOffset: Int = 0,
    val periodLabel: String = "",
    val canGoNext: Boolean = false,
    val rangeCompletedCount: Int = 0,
    // Week view
    val last7Days: List<DayBarUi> = emptyList(),
    val weekPercentage: Int = 0,
    val weekBestDayLabel: String = "—",
    // Month view
    val monthCells: List<CalendarDayCell> = emptyList(),
    val monthLabel: String = "",
    val monthBestStreak: Int = 0,
    val monthDaysLeft: Int = 0,
    val monthPassedFraction: Float = 0f,
    // Year view
    val yearMonthlyBars: List<MonthBarUi> = emptyList(),
    val yearHeatMap: List<YearHeatCell> = emptyList()
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val repository = app.container.repository
    private val calculator = app.container.progressCalculator

    private val selectedRange = MutableStateFlow(StatsRange.WEEK)
    private val periodOffset = MutableStateFlow(0)

    val uiState: StateFlow<StatsUiState> = combine(
        repository.observeAllTasksWithSubtasks(),
        repository.observeAllDailyStatsDesc(),
        repository.observeTotalCompletedCount(),
        selectedRange,
        periodOffset
    ) { allTasks, statsDesc, totalCompleted, range, offset ->
        val today = LocalDate.now()
        val inputs = allTasks.map {
            TaskProgressInput(
                id = it.task.id,
                listId = it.task.listId,
                isDone = it.task.isDone,
                dueDate = it.task.dueDate,
                subtaskDoneStates = it.subtasks.map { s -> s.isDone }
            )
        }
        val todayProgress = calculator.calculateForList(
            allTasks = inputs,
            listId = TikkDatabase.TODAY_LIST_ID,
            todayListId = TikkDatabase.TODAY_LIST_ID,
            today = today
        )

        // Merge DailyStat with live task counts by dueDate so past/current weeks/months/years reflect live DB edits too
        val statsMap = statsDesc.associateBy { it.date }.toMutableMap()
        val tasksByDate = allTasks.groupBy { item ->
            item.task.dueDate ?: java.time.Instant.ofEpochMilli(item.task.createdAt)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        }
        tasksByDate.forEach { (date, list) ->
            val done = list.count { it.task.isDone }
            val total = list.size
            val existing = statsMap[date]
            if (existing == null || total > existing.total || done != existing.done) {
                statsMap[date] = DailyStat(date = date, total = maxOf(total, existing?.total ?: 0), done = maxOf(done, existing?.done ?: 0))
            }
        }
        statsMap[today] = DailyStat(date = today, total = todayProgress.totalCount, done = todayProgress.doneCount)

        // Week view data
        val weekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(offset.toLong())
        val weekDays = (0L..6L).map { d ->
            val date = weekMonday.plusDays(d)
            val stat = statsMap[date]
            val done = stat?.done ?: 0
            val total = stat?.total ?: 0
            val pct = if (total > 0) ((done.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) else 0
            DayBarUi(date = date, percentage = pct, done = done, total = total, isToday = date == today)
        }
        val weekDone = weekDays.sumOf { it.done }
        val weekTotal = weekDays.sumOf { it.total }
        val weekPct = if (weekTotal > 0) ((weekDone.toDouble() / weekTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) else 0
        val bestDay = weekDays.maxByOrNull { it.done }
        val weekBestLabel = if (bestDay != null && bestDay.done > 0) {
            "${bestDay.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} (${bestDay.done})"
        } else "—"

        // Month view data
        val ym = YearMonth.from(today).plusMonths(offset.toLong())
        val monthCells = (1..ym.lengthOfMonth()).map { day ->
            val date = ym.atDay(day)
            val stat = statsMap[date]
            val is100 = stat != null && stat.total > 0 && stat.done >= stat.total
            val anyDone = (stat?.done ?: 0) > 0
            CalendarDayCell(
                date = date,
                is100Percent = is100,
                hasCompletedAny = anyDone,
                isToday = date == today,
                isPast = date.isBefore(today)
            )
        }
        val monthDone = monthCells.sumOf { statsMap[it.date]?.done ?: 0 }
        var monthBestStreak = 0
        var run = 0
        for (cell in monthCells) {
            if (cell.hasCompletedAny) {
                run++
                if (run > monthBestStreak) monthBestStreak = run
            } else {
                run = 0
            }
        }
        val currentYm = YearMonth.from(today)
        val monthDaysLeft = when {
            ym.isBefore(currentYm) -> 0
            ym.isAfter(currentYm) -> ym.lengthOfMonth()
            else -> (ym.lengthOfMonth() - today.dayOfMonth).coerceAtLeast(0)
        }
        val monthPassedFrac = when {
            ym.isBefore(currentYm) -> 1f
            ym.isAfter(currentYm) -> 0f
            else -> today.dayOfMonth.toFloat() / ym.lengthOfMonth().toFloat()
        }

        // Year view data
        val targetYear = today.year + offset
        val monthNames = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
        val yearMonthlyBars = (1..12).map { m ->
            val mYm = YearMonth.of(targetYear, m)
            var mDone = 0
            var mTotal = 0
            for (d in 1..mYm.lengthOfMonth()) {
                val st = statsMap[mYm.atDay(d)]
                mDone += st?.done ?: 0
                mTotal += st?.total ?: 0
            }
            val pct = if (mTotal > 0) ((mDone.toDouble() / mTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) else 0
            MonthBarUi(
                month = m,
                label = monthNames[m - 1],
                done = mDone,
                percentage = pct,
                isCurrentMonth = targetYear == today.year && m == today.monthValue
            )
        }
        val jan1 = LocalDate.of(targetYear, 1, 1)
        val yearDays = jan1.lengthOfYear()
        val yearHeatMap = (0 until yearDays).map { d ->
            val date = jan1.plusDays(d.toLong())
            YearHeatCell(date = date, doneCount = statsMap[date]?.done ?: 0)
        }
        val yearDone = yearMonthlyBars.sumOf { it.done }

        val streak = computeStreak(statsMap, today, todayProgress.totalCount > 0 && todayProgress.percentage == 100)
        val fmtShort = DateTimeFormatter.ofPattern("d MMM")
        val monthLabelStr = "${ym.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ym.year}"
        val periodLabel = when (range) {
            StatsRange.WEEK -> "${weekMonday.format(fmtShort)} – ${weekMonday.plusDays(6).format(fmtShort)}"
            StatsRange.MONTH -> monthLabelStr
            StatsRange.YEAR -> targetYear.toString()
        }
        val rangeDone = when (range) {
            StatsRange.WEEK -> weekDone
            StatsRange.MONTH -> monthDone
            StatsRange.YEAR -> yearDone
        }

        StatsUiState(
            todayPercentage = todayProgress.percentage,
            todayDone = todayProgress.doneCount,
            todayTotal = todayProgress.totalCount,
            currentStreak = streak,
            bestStreak = maxOf(streak, computeBestStreak(statsMap)),
            totalCompletedAllTime = totalCompleted,
            selectedRange = range,
            periodOffset = offset,
            periodLabel = periodLabel,
            canGoNext = offset < 0,
            rangeCompletedCount = rangeDone,
            last7Days = weekDays,
            weekPercentage = weekPct,
            weekBestDayLabel = weekBestLabel,
            monthCells = monthCells,
            monthLabel = monthLabelStr,
            monthBestStreak = monthBestStreak,
            monthDaysLeft = monthDaysLeft,
            monthPassedFraction = monthPassedFrac,
            yearMonthlyBars = yearMonthlyBars,
            yearHeatMap = yearHeatMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState()
    )

    fun setRange(range: StatsRange) {
        selectedRange.value = range
        periodOffset.value = 0
    }

    fun shiftPeriod(delta: Int) {
        val next = (periodOffset.value + delta).coerceAtMost(0)
        periodOffset.value = next
    }

    private fun computeStreak(
        statsMap: Map<LocalDate, DailyStat>,
        today: LocalDate,
        todayComplete: Boolean
    ): Int {
        var streak = if (todayComplete) 1 else 0
        var cursor = today.minusDays(1)
        while (true) {
            val stat = statsMap[cursor]
            if (stat != null && stat.total > 0 && stat.done >= stat.total) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    private fun computeBestStreak(statsMap: Map<LocalDate, DailyStat>): Int {
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        statsMap.values.filter { it.total > 0 && it.done >= it.total }
            .sortedBy { it.date }
            .forEach { stat ->
                run = if (prev != null && prev!!.plusDays(1) == stat.date) run + 1 else 1
                if (run > best) best = run
                prev = stat.date
            }
        return best
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(application) as T
        }
    }
}
