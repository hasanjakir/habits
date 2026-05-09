// app/src/main/java/com/habitflow/app/ui/viewmodel/HomeViewModel.kt
package com.habitflow.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitflow.app.domain.model.*
import com.habitflow.app.domain.repository.HabitRepository
import com.habitflow.app.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: HabitRepository,
    private val prefs: UserPreferencesRepository,
) : ViewModel() {

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    // Full day progress (tasks + completion timestamps)
    val dayProgress: StateFlow<DayProgress?> = _today
        .flatMapLatest { repo.observeDayProgress(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Tasks grouped by their template/category name
    val groupedTasks: StateFlow<Map<String, List<Task>>> = _today
        .flatMapLatest { date ->
            repo.observeTasksForDate(date).map { tasks ->
                tasks.groupBy { task ->
                    // Group key = template name if available, else "Other"
                    task.taskName.split(" ").firstOrNull() ?: "Other"
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // Templates with their grouped tasks (for the category header approach)
    val templateGroups: StateFlow<List<TemplateGroup>> = combine(
        repo.observeTemplates(),
        _today.flatMapLatest { repo.observeTasksForDate(it) },
    ) { templates, tasks ->
        templates.map { template ->
            val templateTasks = tasks.filter { task ->
                template.tasksByDay.values.flatten().any { tt -> tt.id == task.templateTaskId }
            }
            TemplateGroup(
                templateId   = template.id,
                templateName = template.name,
                colorHex     = template.colorHex,
                tasks        = templateTasks,
                doneCount    = templateTasks.count { it.completed },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Streaks & Badges
    val streaks: StateFlow<List<HabitStreak>> = repo.observeStreaks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val badges: StateFlow<List<UserBadge>> = repo.observeBadges()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Daily reminders toggle
    val remindersEnabled: StateFlow<Boolean> = prefs.remindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    // Cumulative completion curve for chart (minuteOfDay → cumulative count)
    val completionCurve: StateFlow<List<Pair<Float, Int>>> = dayProgress
        .map { progress ->
            if (progress == null) return@map emptyList()
            progress.completionTimestamps.mapIndexed { idx, ts ->
                val minuteOfDay = ts.hour * 60f + ts.minute
                Pair(minuteOfDay, idx + 1)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { repo.ensureTodayTasks() }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    fun toggleTask(taskId: Long, completed: Boolean) {
        viewModelScope.launch {
            repo.toggleTask(taskId, completed)
            repo.checkAndAwardBadges(_today.value)
        }
    }

    fun addQuickTask(name: String) {
        viewModelScope.launch { repo.addTaskToDay(_today.value, name) }
    }

    fun setReminders(enabled: Boolean) {
        viewModelScope.launch { prefs.setRemindersEnabled(enabled) }
    }
}

data class TemplateGroup(
    val templateId: Long,
    val templateName: String,
    val colorHex: String,
    val tasks: List<Task>,
    val doneCount: Int,
)
