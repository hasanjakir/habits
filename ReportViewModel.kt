// app/src/main/java/com/habitflow/app/ui/viewmodel/ReportViewModel.kt
package com.habitflow.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitflow.app.data.local.dao.TaskDao
import com.habitflow.app.domain.repository.HabitRepository
import com.habitflow.app.ui.screen.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import androidx.compose.ui.graphics.Color

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val repo: HabitRepository,
) : ViewModel() {

    private val wf = WeekFields.ISO
    private val today = LocalDate.now()

    // Current period cursors
    private val _year  = MutableStateFlow(today.year)
    private val _month = MutableStateFlow(today.monthValue)
    private val _week  = MutableStateFlow(today.get(wf.weekOfYear()))

    private val _uiState = MutableStateFlow(ReportUiState(isLoading = true))
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    // Keep track of which tab is active so navigation knows what to bump
    private val _activeTab = MutableStateFlow(com.habitflow.app.ui.screen.ReportTab.WEEK)
    fun setActiveTab(tab: com.habitflow.app.ui.screen.ReportTab) {
        _activeTab.value = tab
        refresh()
    }

    init { refresh() }

    // ── Period navigation ─────────────────────────────────────────────────────

    fun navigatePrev() {
        when (_activeTab.value) {
            ReportTab.WEEK  -> _week.update { w -> if (w > 1) w - 1 else { _year.update { it - 1 }; 52 } }
            ReportTab.MONTH -> _month.update { m -> if (m > 1) m - 1 else { _year.update { it - 1 }; 12 } }
            ReportTab.YEAR  -> _year.update { it - 1 }
        }
        refresh()
    }

    fun navigateNext() {
        when (_activeTab.value) {
            ReportTab.WEEK  -> _week.update { w -> if (w < 52) w + 1 else { _year.update { it + 1 }; 1 } }
            ReportTab.MONTH -> _month.update { m -> if (m < 12) m + 1 else { _year.update { it + 1 }; 1 } }
            ReportTab.YEAR  -> _year.update { it + 1 }
        }
        refresh()
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val year  = _year.value
                val month = _month.value
                val week  = _week.value

                // Build period label
                val periodLabel = buildPeriodLabel(year, month, week)

                // Build week dates (Mon–Sun)
                val monday = LocalDate.ofYearDay(year, 1)
                    .with(wf.weekOfYear(), week.toLong())
                    .with(wf.dayOfWeek(), 1)
                val weekDates = (0..6).map { monday.plusDays(it.toLong()) }

                // Fetch all templates (= habit categories)
                val templates = repo.observeTemplates().first()

                // ── Habit summaries (top strip) ───────────────────────────────
                val habitSummaries = templates.take(3).mapIndexed { i, tmpl ->
                    val periodDone = countDoneInPeriod(tmpl.id, weekDates)
                    HabitSummary(
                        name  = tmpl.name,
                        emoji = listOf("🏛️","✨","📖")[i % 3],
                        done  = periodDone,
                        total = weekDates.size,
                    )
                }

                // ── Week grid rows ────────────────────────────────────────────
                val weekGridRows = templates.flatMap { tmpl ->
                    tmpl.tasksByDay.values.flatten().distinctBy { it.taskName }.take(1).map { tt ->
                        val cells = weekDates.map { date ->
                            val tasks = repo.observeTasksForDate(date).first()
                            val match = tasks.firstOrNull { t -> t.templateTaskId == tt.id }
                            when {
                                date.isAfter(today) -> CellState.FUTURE
                                match == null       -> CellState.EMPTY
                                match.completed     -> CellState.DONE
                                else                -> CellState.MISSED
                            }
                        }
                        WeekGridRow(
                            habitName = tt.taskName,
                            emoji     = "🌟",
                            cells     = cells,
                        )
                    }
                }

                // Simple week stats
                val totalDone = weekGridRows.sumOf { r -> r.cells.count { it == CellState.DONE } }
                val totalPossible = weekGridRows.sumOf { 7 }.coerceAtLeast(1)
                val weekRate = totalDone.toFloat() / totalPossible * 100f

                // ── Month cards ───────────────────────────────────────────────
                val habitColors = listOf(
                    Color(0xFFF5C842), Color(0xFF2DB87A), Color(0xFF4A90D9),
                    Color(0xFFE06B4C), Color(0xFF9B59B6),
                )
                val monthCards = templates.flatMap { tmpl ->
                    tmpl.tasksByDay.values.flatten().distinctBy { it.taskName }.take(1).mapIndexed { i, tt ->
                        val completedDays = mutableSetOf<Int>()
                        val daysInMonth   = java.time.YearMonth.of(year, month).lengthOfMonth()
                        (1..daysInMonth).forEach { day ->
                            val date = LocalDate.of(year, month, day)
                            val tasks = repo.observeTasksForDate(date).first()
                            if (tasks.any { t -> t.templateTaskId == tt.id && t.completed }) {
                                completedDays.add(day)
                            }
                        }
                        HabitMonthCard(
                            habitName      = tt.taskName,
                            emoji          = "🌟",
                            completedDates = completedDays,
                            completionRate = completedDays.size.toFloat() / daysInMonth * 100f,
                            currentStreak  = computeStreak(completedDays, daysInMonth, year, month),
                            habitColor     = habitColors[i % habitColors.size],
                        )
                    }
                }

                // ── Year cards ────────────────────────────────────────────────
                val yearCards = templates.flatMap { tmpl ->
                    tmpl.tasksByDay.values.flatten().distinctBy { it.taskName }.take(1).mapIndexed { i, tt ->
                        val completedDates = mutableSetOf<LocalDate>()
                        val jan1 = LocalDate.of(year, 1, 1)
                        val end  = minOf(LocalDate.of(year, 12, 31), today)
                        var cursor = jan1
                        while (!cursor.isAfter(end)) {
                            val tasks = repo.observeTasksForDate(cursor).first()
                            if (tasks.any { t -> t.templateTaskId == tt.id && t.completed }) {
                                completedDates.add(cursor)
                            }
                            cursor = cursor.plusDays(1)
                        }
                        val totalDays = java.time.temporal.ChronoUnit.DAYS.between(jan1, end).toInt() + 1
                        HabitYearCard(
                            habitName      = tt.taskName,
                            emoji          = "🌟",
                            completedDates = completedDates,
                            completionRate = if (totalDays > 0) completedDates.size.toFloat() / totalDays * 100f else 0f,
                            currentStreak  = 0,   // simplified
                            habitColor     = habitColors[i % habitColors.size],
                        )
                    }
                }

                _uiState.update {
                    ReportUiState(
                        periodLabel          = periodLabel,
                        year                 = year,
                        month                = month,
                        weekDates            = weekDates,
                        habitSummaries       = habitSummaries,
                        weekGridRows         = weekGridRows,
                        weekCompletionRate   = weekRate,
                        bestDayTaskCount     = weekGridRows.maxOfOrNull { r -> r.cells.count { it == CellState.DONE } } ?: 0,
                        totalDoneThisPeriod  = totalDone,
                        bestStreak           = 1,
                        habitMonthCards      = monthCards,
                        habitYearCards       = yearCards,
                        isLoading            = false,
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private suspend fun countDoneInPeriod(templateId: Long, dates: List<LocalDate>): Int {
        var count = 0
        dates.forEach { date ->
            val tasks = repo.observeTasksForDate(date).first()
            if (tasks.any { it.completed }) count++
        }
        return count
    }

    private fun computeStreak(completedDays: Set<Int>, daysInMonth: Int, year: Int, month: Int): Int {
        val today = LocalDate.now()
        val endDay = if (today.year == year && today.monthValue == month) today.dayOfMonth else daysInMonth
        var streak = 0
        var day = endDay
        while (day >= 1 && day in completedDays) {
            streak++
            day--
        }
        return streak
    }

    private fun buildPeriodLabel(year: Int, month: Int, week: Int): String {
        return when (_activeTab.value) {
            ReportTab.WEEK -> {
                val monday = LocalDate.ofYearDay(year, 1)
                    .with(wf.weekOfYear(), week.toLong())
                    .with(wf.dayOfWeek(), 1)
                val sunday = monday.plusDays(6)
                val fmt = DateTimeFormatter.ofPattern("MMM d")
                val fmtYear = DateTimeFormatter.ofPattern("MMM d, yyyy")
                "${monday.format(fmt)} – ${sunday.format(fmtYear)}"
            }
            ReportTab.MONTH -> {
                val date = LocalDate.of(year, month, 1)
                date.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
            }
            ReportTab.YEAR -> year.toString()
        }
    }
}
