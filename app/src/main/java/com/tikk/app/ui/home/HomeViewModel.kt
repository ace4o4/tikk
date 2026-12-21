package com.tikk.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.data.preferences.AppSettings
import com.tikk.app.domain.ProgressResult
import com.tikk.app.domain.TaskProgressInput
import com.tikk.app.ui.components.IslandEvent
import com.tikk.app.ui.components.WeekCircleState
import com.tikk.app.ui.components.WeekDayBubble
import com.tikk.app.util.ReminderScheduler
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class DaySectionUi(
    val date: LocalDate,
    val dayNameUpper: String,
    val dateFormatted: String,
    val isToday: Boolean,
    val isPast: Boolean,
    val isFuture: Boolean,
    val openTasks: List<TaskWithSubtasks>,
    val completedTasks: List<TaskWithSubtasks>,
    val progress: ProgressResult,
    val is100PercentPast: Boolean
)

data class DayCompleteInfo(
    val date: LocalDate,
    val tasksDone: Int,
    val streak: Int
)

data class WeekCompleteInfo(
    val weekKey: String,
    val tasksDone: Int,
    val streak: Int
)

/**
 * Splits a 7-day week list into:
 * - first: Today (if present) followed by upcoming days of this week
 * - second: Earlier days of this week that have already passed
 */
fun splitCurrentWeekDays(weekDays: List<DaySectionUi>): Pair<List<DaySectionUi>, List<DaySectionUi>> {
    val upcomingAndToday = weekDays.filter { !it.isPast }
    val earlierThisWeek = weekDays.filter { it.isPast }
    return upcomingAndToday to earlierThisWeek
}

data class HomeUiState(
    val userName: String = "",
    val weekStart: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
    val weekLabel: String = "",
    val expandedDate: LocalDate? = LocalDate.now(),
    val weekDays: List<DaySectionUi> = emptyList(),
    val rollingDays: List<DaySectionUi> = emptyList(),
    val pastDays: List<DaySectionUi> = emptyList(),
    val weekBubbles: List<WeekDayBubble> = emptyList(),
    val todayProgress: ProgressResult = ProgressResult(0, 0, 0, 0f),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val doneThisMonth: Int = 0,
    val totalAllTime: Int = 0,
    val streakOnly100Percent: Boolean = false,
    val lists: List<TaskList> = emptyList(),
    val listColorMap: Map<Long, String> = emptyMap(),
    val hasOverdue: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val shouldTriggerConfetti: Boolean = false,
    val selectedTaskIds: Set<Long> = emptySet(),
    val dayCompleteCelebration: DayCompleteInfo? = null,
    val weekCompleteCelebration: WeekCompleteInfo? = null,
    val hungryBloopTaskId: Long? = null
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TikkApplication
    private val repository = app.container.repository
    private val calculator = app.container.progressCalculator
    private val preferences = app.container.userPreferences

    private val selectedWeekStart = MutableStateFlow(
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    )
    private val expandedDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    private val confettiTrigger = MutableStateFlow(false)
    private val todayTicker = MutableStateFlow(LocalDate.now())
    private val selectedTaskIdsFlow = MutableStateFlow<Set<Long>>(emptySet())
    private val dayCelebrationFlow = MutableStateFlow<DayCompleteInfo?>(null)
    private val weekCelebrationFlow = MutableStateFlow<WeekCompleteInfo?>(null)
    private val hungryBloopTaskIdFlow = MutableStateFlow<Long?>(null)

    private var lastDeletedSnapshot: TaskWithSubtasks? = null
    private var lastDeletedBatch: List<TaskWithSubtasks> = emptyList()

    init {
        viewModelScope.launch {
            repository.ensureDefaultLists()
            repository.recordTodaySnapshot()
        }
    }

    private data class UiControlFlags(
        val expanded: LocalDate?,
        val showConfetti: Boolean,
        val today: LocalDate,
        val selectedIds: Set<Long>,
        val dayCeleb: DayCompleteInfo?,
        val weekCeleb: WeekCompleteInfo?,
        val hungryTaskId: Long?
    )

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeLists(),
        repository.observeAllTasksWithSubtasks(),
        preferences.settings,
        selectedWeekStart,
        combine(
            expandedDate,
            confettiTrigger,
            todayTicker,
            selectedTaskIdsFlow,
            combine(dayCelebrationFlow, weekCelebrationFlow, hungryBloopTaskIdFlow) { d, w, h -> Triple(d, w, h) }
        ) { exp, conf, td, sel, celebs ->
            UiControlFlags(exp, conf, td, sel, celebs.first, celebs.second, celebs.third)
        }
    ) { lists, allTasks, settings, rawWeekStart, flags ->
        val (expanded, showConfetti, today, selectedIds, dayCeleb, weekCeleb, hungryTaskId) = flags
        val firstDayOfWeek = if (settings.weekStartsSunday) DayOfWeek.SUNDAY else DayOfWeek.MONDAY
        val weekStart = rawWeekStart.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))

        val listColorMap = lists.associate { it.id to it.colorHex }

        // Group tasks by effective date (dueDate ?: today for Today list, else dueDate ?: createdDate)
        fun effectiveDate(item: TaskWithSubtasks): LocalDate {
            return item.task.dueDate ?: if (item.task.listId == TikkDatabase.TODAY_LIST_ID) {
                today
            } else {
                java.time.Instant.ofEpochMilli(item.task.createdAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
            }
        }

        val tasksByDate = allTasks.groupBy { effectiveDate(it) }

        fun buildDaySection(date: LocalDate): DaySectionUi {
            val dayTasks = tasksByDate[date].orEmpty()
            val inputs = dayTasks.map {
                TaskProgressInput(
                    id = it.task.id,
                    listId = it.task.listId,
                    isDone = it.task.isDone,
                    dueDate = it.task.dueDate,
                    subtaskDoneStates = it.subtasks.map { s -> s.isDone }
                )
            }
            val progress = calculator.calculate(inputs)
            val open = dayTasks.filter { !it.task.isDone }.sortedBy { it.task.sortOrder }
            val completed = dayTasks.filter { it.task.isDone }.sortedByDescending { it.task.completedAt ?: 0L }

            return DaySectionUi(
                date = date,
                dayNameUpper = date.dayOfWeek.name,
                dateFormatted = date.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                isToday = date == today,
                isPast = date.isBefore(today),
                isFuture = date.isAfter(today),
                openTasks = open,
                completedTasks = completed,
                progress = progress,
                is100PercentPast = date.isBefore(today) && progress.totalCount > 0 && progress.percentage == 100
            )
        }

        val weekDays = (0L..6L).map { offset -> buildDaySection(weekStart.plusDays(offset)) }
        // Current week ONLY: Today + upcoming days on top, passed days of this week under hairline divider
        val (rollingDays, pastDays) = splitCurrentWeekDays(weekDays)

        val todayInputs = tasksByDate[today].orEmpty().map {
            TaskProgressInput(
                id = it.task.id,
                listId = it.task.listId,
                isDone = it.task.isDone,
                dueDate = it.task.dueDate,
                subtaskDoneStates = it.subtasks.map { s -> s.isDone }
            )
        }
        val todayProgress = calculator.calculate(todayInputs)

        // Streak calculation from completed tasks per date
        fun dayQualifies(date: LocalDate): Boolean {
            val dayTasks = tasksByDate[date].orEmpty()
            if (dayTasks.isEmpty()) return false
            return if (settings.streakOnly100Percent) {
                dayTasks.all { it.task.isDone }
            } else {
                dayTasks.any { it.task.isDone }
            }
        }

        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val letters = if (settings.weekStartsSunday) {
            listOf("S", "M", "T", "W", "T", "F", "S")
        } else {
            listOf("M", "T", "W", "T", "F", "S", "S")
        }
        val weekBubbles = (0L..6L).map { idx ->
            val date = currentWeekStart.plusDays(idx)
            val qualified = dayQualifies(date)
            val state = when {
                date == today && qualified -> WeekCircleState.TODAY_DONE
                date == today -> WeekCircleState.TODAY_PENDING
                date.isAfter(today) -> WeekCircleState.FUTURE
                qualified -> WeekCircleState.COMPLETED
                else -> WeekCircleState.MISSED
            }
            WeekDayBubble(date = date, letter = letters[idx.toInt()], state = state)
        }

        var currentStreak = 0
        var cursor = if (dayQualifies(today)) {
            currentStreak = 1
            today.minusDays(1)
        } else {
            today.minusDays(1)
        }
        while (dayQualifies(cursor)) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        // Best streak across all dates with tasks
        val allDates = tasksByDate.keys.filter { dayQualifies(it) }.sorted()
        var bestStreak = currentStreak
        var run = 0
        var prev: LocalDate? = null
        for (d in allDates) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > bestStreak) bestStreak = run
            prev = d
        }

        val doneThisMonth = allTasks.count { item ->
            if (!item.task.isDone) return@count false
            val d = item.task.completedAt?.let {
                java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            } ?: effectiveDate(item)
            d.year == today.year && d.month == today.month
        }
        val totalAllTime = allTasks.count { it.task.isDone }
        val hasOverdue = allTasks.any { !it.task.isDone && it.task.dueDate != null && it.task.dueDate.isBefore(today) }

        val weekOfYear = weekStart.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
        val monthYear = weekStart.format(DateTimeFormatter.ofPattern("MMM yyyy")).uppercase(Locale.getDefault())
        val weekLabel = "WEEK $weekOfYear · $monthYear"

        HomeUiState(
            userName = settings.userName,
            weekStart = weekStart,
            weekLabel = weekLabel,
            expandedDate = expanded,
            weekDays = weekDays,
            rollingDays = rollingDays,
            pastDays = pastDays,
            weekBubbles = weekBubbles,
            todayProgress = todayProgress,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            doneThisMonth = doneThisMonth,
            totalAllTime = totalAllTime,
            streakOnly100Percent = settings.streakOnly100Percent,
            lists = lists,
            listColorMap = listColorMap,
            hasOverdue = hasOverdue,
            hapticsEnabled = settings.hapticsEnabled,
            confettiEnabled = settings.confettiEnabled,
            soundsEnabled = settings.soundsEnabled,
            reduceMotion = settings.reduceMotion,
            shouldTriggerConfetti = showConfetti,
            selectedTaskIds = selectedIds,
            dayCompleteCelebration = dayCeleb,
            weekCompleteCelebration = weekCeleb,
            hungryBloopTaskId = hungryTaskId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun shiftWeek(deltaWeeks: Long) {
        val next = selectedWeekStart.value.plusWeeks(deltaWeeks)
        selectedWeekStart.value = next
        val today = LocalDate.now()
        expandedDate.value = if (!today.isBefore(next) && !today.isAfter(next.plusDays(6))) {
            today
        } else {
            next
        }
    }

    fun jumpToWeek(monday: LocalDate) {
        selectedWeekStart.value = monday
        val today = LocalDate.now()
        expandedDate.value = if (!today.isBefore(monday) && !today.isAfter(monday.plusDays(6))) {
            today
        } else {
            monday
        }
    }

    fun toggleExpandedDay(date: LocalDate) {
        expandedDate.value = if (expandedDate.value == date) null else date
    }

    fun expandToday() {
        val today = LocalDate.now()
        selectedWeekStart.value = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        expandedDate.value = today
    }

    fun addTask(
        listId: Long,
        title: String,
        notes: String?,
        dueDate: LocalDate?,
        reminderAt: Long?,
        priority: Int,
        subtasks: List<String>
    ) {
        val targetDate = dueDate ?: expandedDate.value ?: LocalDate.now()
        viewModelScope.launch {
            val newId = repository.addTask(
                listId = listId,
                title = title,
                notes = notes,
                dueDate = targetDate,
                reminderAt = reminderAt,
                priority = priority,
                subtaskTitles = subtasks
            )
            if (reminderAt != null) {
                ReminderScheduler.schedule(app, newId, title, reminderAt)
            }
            if (title.trim().equals("bloop", ignoreCase = true)) {
                preferences.unlockSecret("hungry_bloop")
                hungryBloopTaskIdFlow.value = newId
            }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun finishHungryBloop(taskId: Long) {
        viewModelScope.launch {
            val existing = repository.getTaskById(taskId)
            if (existing != null && existing.title.trim().equals("bloop", ignoreCase = true)) {
                repository.updateTask(existing.copy(title = "Feed Bloop a real task"))
            }
            hungryBloopTaskIdFlow.value = null
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun addTaskInline(date: LocalDate, title: String) {
        if (title.isBlank()) return
        addTask(
            listId = TikkDatabase.TODAY_LIST_ID,
            title = title,
            notes = null,
            dueDate = date,
            reminderAt = null,
            priority = 0,
            subtasks = emptyList()
        )
    }

    fun toggleTaskDone(taskId: Long, isDone: Boolean) {
        val today = LocalDate.now()
        val todaySection = uiState.value.weekDays.firstOrNull { it.date == today }
        val todayAllTasks = todaySection?.let { it.openTasks + it.completedTasks }.orEmpty()
        val targetItem = todayAllTasks.firstOrNull { it.task.id == taskId }
        if (targetItem != null && todayAllTasks.isNotEmpty()) {
            val beforeInputs = todayAllTasks.map {
                TaskProgressInput(
                    id = it.task.id,
                    listId = it.task.listId,
                    isDone = it.task.isDone,
                    dueDate = it.task.dueDate,
                    subtaskDoneStates = it.subtasks.map { s -> s.isDone }
                )
            }
            val afterInputs = todayAllTasks.map {
                val effectiveDone = if (it.task.id == taskId) isDone else it.task.isDone
                TaskProgressInput(
                    id = it.task.id,
                    listId = it.task.listId,
                    isDone = effectiveDone,
                    dueDate = it.task.dueDate,
                    subtaskDoneStates = if (it.task.id == taskId) it.subtasks.map { effectiveDone } else it.subtasks.map { s -> s.isDone }
                )
            }
            val before = calculator.calculate(beforeInputs).fraction
            val after = calculator.calculate(afterInputs).fraction
            app.container.islandController.show(
                IslandEvent(
                    title = targetItem.task.title,
                    fromProgress = before,
                    toProgress = after,
                    done = isDone
                )
            )
        }

        viewModelScope.launch {
            repository.toggleTaskDone(taskId, isDone)
            if (isDone) {
                ReminderScheduler.cancel(app, taskId)
                androidx.core.app.NotificationManagerCompat.from(app).cancel(taskId.toInt())
                checkCelebration()
            } else {
                val task = repository.getTaskById(taskId)
                val rem = task?.reminderAt
                if (rem != null && rem > System.currentTimeMillis()) {
                    ReminderScheduler.schedule(app, task.id, task.title, rem)
                }
            }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun toggleTaskSelection(taskId: Long) {
        val current = selectedTaskIdsFlow.value
        selectedTaskIdsFlow.value = if (taskId in current) current - taskId else current + taskId
    }

    fun selectTasks(ids: Set<Long>) {
        selectedTaskIdsFlow.value = ids
    }

    fun clearSelection() {
        selectedTaskIdsFlow.value = emptySet()
    }

    private suspend fun checkCelebration() {
        val today = LocalDate.now()
        val state = uiState.value
        val settings = preferences.settings.first()
        val todayDay = state.weekDays.firstOrNull { it.date == today }
        val progress = todayDay?.progress
        if (progress != null && progress.totalCount > 0 && progress.percentage == 100) {
            val dayKey = "day:$today"
            if (settings.confettiEnabled && dayKey !in settings.celebratedKeys) {
                confettiTrigger.value = true
                preferences.markCelebrated(TikkDatabase.TODAY_LIST_ID, today)
                preferences.markDayCelebrated(today)
                dayCelebrationFlow.value = DayCompleteInfo(
                    date = today,
                    tasksDone = progress.doneCount,
                    streak = state.currentStreak
                )
            }
        }
        // Week complete check: every task Mon..Sun (or Sun..Sat) is done and week has >= 5 tasks
        val weekTotal = state.weekDays.sumOf { it.progress.totalCount }
        val weekDone = state.weekDays.sumOf { it.progress.doneCount }
        val allWeekDone = weekTotal >= 5 && state.weekDays.all { d ->
            d.openTasks.isEmpty()
        }
        val weekKey = state.weekStart.toString()
        if (allWeekDone && settings.confettiEnabled && weekKey !in settings.celebratedWeeks) {
            preferences.markWeekCelebrated(weekKey)
            weekCelebrationFlow.value = WeekCompleteInfo(
                weekKey = weekKey,
                tasksDone = weekDone,
                streak = state.currentStreak
            )
        }
    }

    fun dismissDayCelebration() {
        dayCelebrationFlow.value = null
    }

    fun dismissWeekCelebration() {
        weekCelebrationFlow.value = null
    }

    fun dismissConfetti() {
        confettiTrigger.value = false
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            lastDeletedSnapshot = repository.deleteTask(taskId)
            ReminderScheduler.cancel(app, taskId)
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun undoDelete() {
        val snapshot = lastDeletedSnapshot ?: return
        lastDeletedSnapshot = null
        viewModelScope.launch {
            repository.restoreTask(snapshot)
            snapshot.task.reminderAt?.let {
                if (!snapshot.task.isDone) {
                    ReminderScheduler.schedule(app, snapshot.task.id, snapshot.task.title, it)
                }
            }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun reorderTasks(orderedIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderTasks(orderedIds)
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun moveTaskToDate(taskId: Long, targetDate: LocalDate) {
        viewModelScope.launch {
            val task = repository.getTaskById(taskId) ?: return@launch
            repository.updateTask(task.copy(dueDate = targetDate))
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun onDateRollover(newToday: LocalDate = LocalDate.now()) {
        todayTicker.value = newToday
        expandedDate.value = newToday
        selectedWeekStart.value = newToday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun markTasksDone(ids: Set<Long>) {
        viewModelScope.launch {
            ids.forEach { id ->
                repository.toggleTaskDone(id, true)
                ReminderScheduler.cancel(app, id)
                androidx.core.app.NotificationManagerCompat.from(app).cancel(id.toInt())
            }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun moveTasksToDate(ids: Set<Long>, targetDate: LocalDate) {
        viewModelScope.launch {
            ids.forEach { id ->
                val t = repository.getTaskById(id) ?: return@forEach
                repository.updateTask(t.copy(dueDate = targetDate))
            }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun deleteTasksBatch(ids: Set<Long>) {
        viewModelScope.launch {
            val deleted = mutableListOf<TaskWithSubtasks>()
            ids.forEach { id ->
                repository.deleteTask(id)?.let { deleted.add(it) }
                ReminderScheduler.cancel(app, id)
                androidx.core.app.NotificationManagerCompat.from(app).cancel(id.toInt())
            }
            lastDeletedBatch = deleted
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    fun undoBatchDelete() {
        val batch = lastDeletedBatch
        if (batch.isEmpty()) return
        lastDeletedBatch = emptyList()
        viewModelScope.launch {
            batch.forEach { repository.restoreTask(it) }
            TikkWidgetUpdater.requestUpdate(app)
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(application) as T
        }
    }
}
