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
import java.time.LocalDate
import java.time.YearMonth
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
    val isToday: Boolean
)

data class StatsUiState(
    val todayPercentage: Int = 0,
    val todayDone: Int = 0,
    val todayTotal: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompletedAllTime: Int = 0,
    val last7Days: List<DayBarUi> = emptyList(),
    val monthCells: List<CalendarDayCell> = emptyList(),
    val monthLabel: String = "",
    val selectedRange: StatsRange = StatsRange.WEEK,
    val rangeCompletedCount: Int = 0
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val repository = app.container.repository
    private val calculator = app.container.progressCalculator

    private val selectedRange = MutableStateFlow(StatsRange.WEEK)

    val uiState: StateFlow<StatsUiState> = combine(
        repository.observeAllTasksWithSubtasks(),
        repository.observeAllDailyStatsDesc(),
        repository.observeTotalCompletedCount(),
        selectedRange
    ) { allTasks, statsDesc, totalCompleted, range ->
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

        val statsMap = statsDesc.associateBy { it.date }
        val last7Days = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            if (date == today) {
                DayBarUi(
                    date = date,
                    percentage = todayProgress.percentage,
                    done = todayProgress.doneCount,
                    total = todayProgress.totalCount,
                    isToday = true
                )
            } else {
                val stat = statsMap[date]
                val pct = if (stat != null && stat.total > 0) {
                    ((stat.done.toDouble() / stat.total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                } else {
                    0
                }
                DayBarUi(
                    date = date,
                    percentage = pct,
                    done = stat?.done ?: 0,
                    total = stat?.total ?: 0,
                    isToday = false
                )
            }
        }

        val streak = computeStreak(statsMap, today, todayProgress.totalCount > 0 && todayProgress.percentage == 100)
        val ym = YearMonth.from(today)
        val monthCells = (1..ym.lengthOfMonth()).map { day ->
            val date = ym.atDay(day)
            val stat = statsMap[date]
            val is100 = if (date == today) {
                todayProgress.totalCount > 0 && todayProgress.percentage == 100
            } else {
                stat != null && stat.total > 0 && stat.done >= stat.total
            }
            val anyDone = if (date == today) todayProgress.doneCount > 0 else (stat?.done ?: 0) > 0
            CalendarDayCell(
                date = date,
                is100Percent = is100,
                hasCompletedAny = anyDone,
                isToday = date == today
            )
        }

        val rangeStart = when (range) {
            StatsRange.WEEK -> today.minusDays(6)
            StatsRange.MONTH -> today.withDayOfMonth(1)
            StatsRange.YEAR -> today.withDayOfYear(1)
        }
        val rangeDone = statsDesc.filter { !it.date.isBefore(rangeStart) && !it.date.isAfter(today) }.sumOf { it.done }

        StatsUiState(
            todayPercentage = todayProgress.percentage,
            todayDone = todayProgress.doneCount,
            todayTotal = todayProgress.totalCount,
            currentStreak = streak,
            bestStreak = maxOf(streak, computeBestStreak(statsMap)),
            totalCompletedAllTime = totalCompleted,
            last7Days = last7Days,
            monthCells = monthCells,
            monthLabel = "${ym.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ym.year}",
            selectedRange = range,
            rangeCompletedCount = maxOf(rangeDone, todayProgress.doneCount)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState()
    )

    fun setRange(range: StatsRange) {
        selectedRange.value = range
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
