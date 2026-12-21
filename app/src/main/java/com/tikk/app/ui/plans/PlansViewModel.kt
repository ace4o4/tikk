package com.tikk.app.ui.plans

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
import com.tikk.app.data.entities.TaskWithSubtasks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@Immutable
data class PlanCardUi(
    val plan: Plan,
    val milestones: List<PlanMilestone>,
    val doneCount: Int,
    val totalCount: Int,
    val fraction: Float,
    val percentage: Int,
    val countdownLabel: String?,
    val nextMilestoneTitle: String?
)

@Immutable
data class FutureTimelineSection(
    val titleUpper: String,
    val tasks: List<TaskWithSubtasks>,
    val planDeadlines: List<Plan>
)

@Immutable
data class PlansUiState(
    val activePlans: List<PlanCardUi> = emptyList(),
    val achievedPlans: List<PlanCardUi> = emptyList(),
    val futureSections: List<FutureTimelineSection> = emptyList(),
    val achievedExpanded: Boolean = false,
    val celebratePlanTitle: String? = null
)

class PlansViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val repository = app.container.repository

    private val achievedExpanded = MutableStateFlow(false)
    private val celebratePlanTitle = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlansUiState> = combine(
        repository.observeAllPlansWithMilestones(),
        repository.observeAllTasksWithSubtasks(),
        achievedExpanded,
        celebratePlanTitle
    ) { plansWithMilestones, allTasks, isAchievedOpen, celebrateTitle ->
        val today = LocalDate.now()
        val cards = plansWithMilestones.map { item ->
            val ms = item.orderedMilestones
            val done = ms.count { it.isDone }
            val total = ms.size
            val frac = if (total == 0) 0f else done.toFloat() / total.toFloat()
            val pct = (frac * 100f).roundToInt().coerceIn(0, 100)
            val countdown = item.plan.targetDate?.let { target ->
                val days = ChronoUnit.DAYS.between(today, target)
                when {
                    days < 0L -> "${-days}d overdue"
                    days == 0L -> "Today"
                    days == 1L -> "Tomorrow"
                    else -> "in $days days"
                }
            }
            val nextMs = ms.firstOrNull { !it.isDone }?.title
            PlanCardUi(
                plan = item.plan,
                milestones = ms,
                doneCount = done,
                totalCount = total,
                fraction = frac,
                percentage = pct,
                countdownLabel = countdown,
                nextMilestoneTitle = nextMs
            )
        }

        val active = cards.filter { !it.plan.isAchieved }
        val achieved = cards.filter { it.plan.isAchieved }

        // Build Future Timeline: Next week · Later this month · Next month · Later · Someday
        val thisSunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val nextWeekStart = thisSunday.plusDays(1)
        val nextWeekEnd = nextWeekStart.plusDays(6)
        val endOfThisMonth = today.withDayOfMonth(today.lengthOfMonth())
        val nextMonth = today.plusMonths(1)
        val endOfNextMonth = nextMonth.withDayOfMonth(nextMonth.lengthOfMonth())

        val openTasks = allTasks.filter { !it.task.isDone }
        val activePlanObjects = active.map { it.plan }

        fun bucketFor(date: LocalDate?): String = when {
            date == null -> "SOMEDAY"
            !date.isAfter(thisSunday) -> "THIS_WEEK"
            !date.isAfter(nextWeekEnd) -> "NEXT WEEK"
            !date.isAfter(endOfThisMonth) -> "LATER THIS MONTH"
            !date.isAfter(endOfNextMonth) -> "NEXT MONTH"
            else -> "LATER"
        }

        val order = listOf("NEXT WEEK", "LATER THIS MONTH", "NEXT MONTH", "LATER", "SOMEDAY")
        val tasksByBucket = openTasks.groupBy { bucketFor(it.task.dueDate) }
        val plansByBucket = activePlanObjects.filter { it.targetDate != null }.groupBy { bucketFor(it.targetDate) }

        val sections = order.mapNotNull { label ->
            val t = tasksByBucket[label].orEmpty()
            val p = plansByBucket[label].orEmpty()
            if (t.isEmpty() && p.isEmpty()) null
            else FutureTimelineSection(titleUpper = label, tasks = t, planDeadlines = p)
        }

        PlansUiState(
            activePlans = active,
            achievedPlans = achieved,
            futureSections = sections,
            achievedExpanded = isAchievedOpen,
            celebratePlanTitle = celebrateTitle
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlansUiState()
    )

    fun toggleAchievedExpanded() {
        achievedExpanded.value = !achievedExpanded.value
    }

    fun addPlan(
        title: String,
        iconKey: String,
        colorHex: String,
        targetDate: LocalDate?,
        notes: String?,
        milestones: List<String>
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addPlan(title, iconKey, colorHex, targetDate, notes, milestones)
        }
    }

    fun addMilestone(planId: Long, title: String) {
        viewModelScope.launch {
            repository.addMilestone(planId, title)
        }
    }

    fun toggleMilestone(planTitle: String, milestone: PlanMilestone) {
        viewModelScope.launch {
            val achievedNow = repository.toggleMilestone(milestone)
            if (achievedNow) {
                celebratePlanTitle.value = planTitle
            }
        }
    }

    fun dismissCelebration() {
        celebratePlanTitle.value = null
    }

    fun scheduleMilestone(milestone: PlanMilestone, date: LocalDate) {
        viewModelScope.launch {
            repository.scheduleMilestoneToDate(milestone, date)
        }
    }

    fun scheduleTaskToDate(taskItem: TaskWithSubtasks, date: LocalDate) {
        viewModelScope.launch {
            repository.updateTask(taskItem.task.copy(dueDate = date))
        }
    }

    fun deletePlan(plan: Plan) {
        viewModelScope.launch {
            repository.deletePlan(plan)
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return PlansViewModel(application) as T
        }
    }
}

