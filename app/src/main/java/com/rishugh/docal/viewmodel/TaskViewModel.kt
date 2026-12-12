package com.rishugh.docal.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rishugh.docal.data.TaskRepository
import com.rishugh.docal.model.Goal
import com.rishugh.docal.model.RepeatRule
import com.rishugh.docal.model.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

class TaskViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {
    private val repository = TaskRepository(application)

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _goals = MutableStateFlow<List<Goal>>(emptyList())
    val goals: StateFlow<List<Goal>> = _goals.asStateFlow()

    val currentWeekStart = MutableStateFlow(LocalDate.now().with(DayOfWeek.MONDAY))
    val isDrawerOpen = MutableStateFlow(false)
    val selectedTaskId = MutableStateFlow<String?>(null)

    init {
        if (application == null) {
            _tasks.value = repository.getTasks()
            _goals.value = repository.getGoals()
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                val loadedTasks = repository.getTasks()
                val loadedGoals = repository.getGoals()
                _tasks.value = loadedTasks
                _goals.value = loadedGoals
            }
        }
    }

    fun selectTask(taskId: String?) {
        selectedTaskId.value = taskId
    }

    fun addGoal(title: String, color: Long): Goal? {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return null
        val goal = Goal(title = trimmed, color = color)
        val updated = _goals.value + goal
        _goals.value = updated
        repository.saveGoals(updated)
        return goal
    }

    fun updateGoal(goalId: String, title: String, color: Long) {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        val updatedGoals = _goals.value.map {
            if (it.id == goalId) it.copy(title = trimmed, color = color) else it
        }
        _goals.value = updatedGoals
        repository.saveGoals(updatedGoals)
        val updatedTasks = _tasks.value.map {
            if (it.goalId == goalId) it.copy(color = color) else it
        }
        _tasks.value = updatedTasks
        repository.saveTasks(updatedTasks)
    }

    fun reorderGoal(goalId: String, toIndex: Int) {
        val currentGoals = _goals.value.toMutableList()
        val fromIndex = currentGoals.indexOfFirst { it.id == goalId }
        if (fromIndex < 0) return
        val safeToIndex = toIndex.coerceIn(0, (currentGoals.size - 1).coerceAtLeast(0))
        if (fromIndex == safeToIndex) return
        val moved = currentGoals.removeAt(fromIndex)
        currentGoals.add(safeToIndex, moved)
        _goals.value = currentGoals
        repository.saveGoals(currentGoals)
    }

    fun deleteGoal(goalId: String) {
        val updatedGoals = _goals.value.filterNot { it.id == goalId }
        _goals.value = updatedGoals
        repository.saveGoals(updatedGoals)
        val updatedTasks = _tasks.value.filterNot { it.goalId == goalId }
        _tasks.value = updatedTasks
        repository.saveTasks(updatedTasks)
    }

    fun addTask(
        title: String,
        description: String = "",
        color: Long = 0xFF64748BL,
        durationMinutes: Int = 15,
        repeat: RepeatRule = RepeatRule.Never,
        goalId: String? = null
    ) {
        if (title.isBlank()) return
        val resolvedColor = if (goalId != null) {
            _goals.value.find { it.id == goalId }?.color ?: color
        } else {
            color
        }
        val updated = _tasks.value + Task(
            title = title.trim(),
            description = description,
            color = resolvedColor,
            goalId = goalId,
            durationMinutes = durationMinutes,
            repeat = repeat
        )
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun updateTask(
        taskId: String,
        title: String,
        description: String,
        color: Long,
        durationMinutes: Int,
        repeat: RepeatRule = RepeatRule.Never
    ) {
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(
                title = title,
                description = description,
                color = color,
                durationMinutes = durationMinutes,
                repeat = repeat,
                // Editing the repeat rule renews a previously truncated series.
                repeatUntil = if (repeat == it.repeat) it.repeatUntil else null
            ) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun updateTask(
        taskId: String,
        title: String,
        description: String,
        color: Long,
        durationMinutes: Int,
        repeat: RepeatRule,
        goalId: String?
    ) {
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(
                title = title,
                description = description,
                color = color,
                durationMinutes = durationMinutes,
                repeat = repeat,
                goalId = goalId,
                // Editing the repeat rule renews a previously truncated series.
                repeatUntil = if (repeat == it.repeat) it.repeatUntil else null
            ) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun updateTaskTime(taskId: String, date: LocalDate?, time: LocalTime?) {
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(date = date, time = time) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun updateTaskDuration(taskId: String, newDuration: Int) {
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(durationMinutes = newDuration.coerceAtLeast(15)) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun updateTaskTimeAndDuration(taskId: String, date: LocalDate?, time: LocalTime?, durationMinutes: Int) {
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(date = date, time = time, durationMinutes = durationMinutes.coerceAtLeast(15)) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun toggleTaskComplete(taskId: String) {
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(isCompleted = !it.isCompleted) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun toggleOccurrenceComplete(taskId: String, occurrenceDate: LocalDate) {
        val updated = _tasks.value.map { task ->
            if (task.id != taskId) task else {
                val completed = task.completedDates.toMutableSet()
                if (!completed.add(occurrenceDate)) completed.remove(occurrenceDate)
                task.copy(completedDates = completed.sorted())
            }
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    /** Removes a single occurrence from a repeating series without touching the rest. */
    fun deleteOccurrence(taskId: String, occurrenceDate: LocalDate) {
        val updated = _tasks.value.map { task ->
            if (task.id != taskId) task else task.copy(
                excludedDates = (task.excludedDates + occurrenceDate).distinct().sorted(),
                completedDates = task.completedDates - occurrenceDate
            )
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    /** Deletes an occurrence and every occurrence after it in the series. */
    fun deleteOccurrenceAndFollowing(taskId: String, occurrenceDate: LocalDate) {
        val task = _tasks.value.find { it.id == taskId } ?: return
        val anchor = task.date
        if (anchor == null || occurrenceDate <= anchor) {
            deleteTask(taskId)
            return
        }
        val updated = _tasks.value.map {
            if (it.id == taskId) it.copy(repeatUntil = occurrenceDate.minusDays(1)) else it
        }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    /**
     * Moves only one occurrence of a repeating series: the date is removed from the
     * series and a detached, non-repeating copy is placed at the new slot.
     */
    fun moveOccurrenceOnly(
        taskId: String,
        occurrenceDate: LocalDate,
        newDate: LocalDate,
        newTime: LocalTime
    ) {
        val task = _tasks.value.find { it.id == taskId } ?: return
        val updatedTask = task.copy(
            excludedDates = (task.excludedDates + occurrenceDate).distinct().sorted(),
            completedDates = task.completedDates - occurrenceDate
        )
        val detached = task.copy(
            id = UUID.randomUUID().toString(),
            date = newDate,
            time = newTime,
            isCompleted = task.isCompletedOn(occurrenceDate),
            repeat = RepeatRule.Never,
            repeatUntil = null,
            excludedDates = emptyList(),
            completedDates = emptyList()
        )
        val updated = _tasks.value.map { if (it.id == taskId) updatedTask else it } + detached
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    /**
     * Moves an occurrence and all following occurrences. The original series is
     * truncated before [occurrenceDate] and a new series continues from the new slot.
     */
    fun moveOccurrenceAndFollowing(
        taskId: String,
        occurrenceDate: LocalDate,
        newDate: LocalDate,
        newTime: LocalTime
    ) {
        val task = _tasks.value.find { it.id == taskId } ?: return
        val anchor = task.date ?: return

        if (occurrenceDate <= anchor) {
            val updated = _tasks.value.map {
                if (it.id == taskId) it.copy(date = newDate, time = newTime) else it
            }
            _tasks.value = updated
            repository.saveTasks(updated)
            return
        }

        val lastKeptDate = listOfNotNull(occurrenceDate.minusDays(1), task.repeatUntil).minOrNull()
        val truncated = task.copy(repeatUntil = lastKeptDate)
        val continuation = task.copy(
            id = UUID.randomUUID().toString(),
            date = newDate,
            time = newTime,
            repeatUntil = task.repeatUntil,
            excludedDates = task.excludedDates.filter { it < occurrenceDate },
            completedDates = task.completedDates.filter { it < occurrenceDate }
        )
        val updated = _tasks.value.map { if (it.id == taskId) truncated else it } + continuation
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun assignTaskToGoal(taskId: String, goalId: String?, targetIndexInSection: Int? = null) {
        val currentTasks = _tasks.value
        val task = currentTasks.find { it.id == taskId } ?: return
        val goalColor = if (goalId != null) {
            _goals.value.find { it.id == goalId }?.color
        } else null
        val updatedTask = task.copy(
            date = null,
            time = null,
            goalId = goalId,
            color = goalColor ?: task.color
        )
        if (targetIndexInSection == null) {
            val withoutTask = currentTasks.filterNot { it.id == taskId }
            val updated = withoutTask + updatedTask
            _tasks.value = updated
            repository.saveTasks(updated)
        } else {
            val sectionTasks = currentTasks.filter { it.date == null && it.goalId == goalId && it.id != taskId }.toMutableList()
            val safeIdx = targetIndexInSection.coerceIn(0, sectionTasks.size)
            sectionTasks.add(safeIdx, updatedTask)
            val result = ArrayList<Task>(currentTasks.size)
            var insertedSection = false
            for (t in currentTasks) {
                if (t.id == taskId) continue
                if (t.date == null && t.goalId == goalId) {
                    if (!insertedSection) {
                        result.addAll(sectionTasks)
                        insertedSection = true
                    }
                } else {
                    result.add(t)
                }
            }
            if (!insertedSection) {
                result.addAll(sectionTasks)
            }
            _tasks.value = result
            repository.saveTasks(result)
        }
    }

    fun reorderTask(taskId: String, toIndex: Int) {
        val currentTasks = _tasks.value.toMutableList()
        val task = currentTasks.find { it.id == taskId } ?: return

        val unscheduled = currentTasks.filter { it.date == null }.toMutableList()
        if (task.date != null) {
            val unscheduledTask = task.copy(date = null, time = null)
            val safeIdx = toIndex.coerceIn(0, unscheduled.size)
            unscheduled.add(safeIdx, unscheduledTask)
            val scheduled = currentTasks.filter { it.date != null && it.id != taskId }
            val updated = scheduled + unscheduled
            _tasks.value = updated
            repository.saveTasks(updated)
            return
        }

        val fromIndex = unscheduled.indexOfFirst { it.id == taskId }
        val safeToIndex = toIndex.coerceIn(0, (unscheduled.size - 1).coerceAtLeast(0))
        if (fromIndex < 0 || fromIndex == safeToIndex) return

        val moved = unscheduled.removeAt(fromIndex)
        unscheduled.add(safeToIndex, moved)

        val scheduled = currentTasks.filter { it.date != null }
        val updated = scheduled + unscheduled
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun deleteTask(taskId: String) {
        if (selectedTaskId.value == taskId) selectedTaskId.value = null
        val updated = _tasks.value.filterNot { it.id == taskId }
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    /**
     * Creates an independent copy of the shown occurrence at the same slot.
     * Repeating chains are intentionally flattened so no duplicate series is created.
     */
    fun duplicateTask(taskId: String, occurrenceDate: LocalDate? = null) {
        val task = _tasks.value.find { it.id == taskId } ?: return
        val copy = task.copy(
            id = UUID.randomUUID().toString(),
            date = occurrenceDate ?: task.date,
            isCompleted = if (occurrenceDate != null) task.isCompletedOn(occurrenceDate) else task.isCompleted,
            repeat = RepeatRule.Never,
            repeatUntil = null,
            excludedDates = emptyList(),
            completedDates = emptyList()
        )
        val updated = _tasks.value + copy
        _tasks.value = updated
        repository.saveTasks(updated)
    }

    fun toggleDrawer() { isDrawerOpen.value = !isDrawerOpen.value }
    fun closeDrawer() { isDrawerOpen.value = false }
    fun openDrawer() { isDrawerOpen.value = true }

    fun previousWeek() { currentWeekStart.update { it.minusWeeks(1) } }
    fun nextWeek() { currentWeekStart.update { it.plusWeeks(1) } }
    fun goToToday() { currentWeekStart.value = LocalDate.now().with(DayOfWeek.MONDAY) }
    fun setWeekStart(date: LocalDate) { currentWeekStart.value = date.with(DayOfWeek.MONDAY) }
}
