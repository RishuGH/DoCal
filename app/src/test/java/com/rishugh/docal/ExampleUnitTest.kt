package com.rishugh.docal

import com.rishugh.docal.model.RepeatFrequency
import com.rishugh.docal.model.RepeatRule
import com.rishugh.docal.viewmodel.TaskViewModel
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class ExampleUnitTest {
    @Test
    fun taskViewModel_reorderAndResize_worksCorrectly() {
        val vm = TaskViewModel(null)
        val initialUnscheduled = vm.tasks.value.filter { it.date == null }
        assertTrue(initialUnscheduled.size >= 2)

        val firstId = initialUnscheduled[0].id
        val secondId = initialUnscheduled[1].id

        // Reorder task in right taskbar
        vm.reorderTask(firstId, 1)
        val afterReorder = vm.tasks.value.filter { it.date == null }
        assertEquals(secondId, afterReorder[0].id)
        assertEquals(firstId, afterReorder[1].id)

        // Resize task duration and time (top/bottom handle resize)
        val scheduledTask = vm.tasks.value.first { it.date != null }
        val newTime = LocalTime.of(10, 15)
        vm.updateTaskTimeAndDuration(scheduledTask.id, scheduledTask.date, newTime, 90)

        val updatedScheduled = vm.tasks.value.first { it.id == scheduledTask.id }
        assertEquals(newTime, updatedScheduled.time)
        assertEquals(90, updatedScheduled.durationMinutes)
    }

    @Test
    fun repeatRule_customWeeklyDays_generatesOccurrences() {
        val anchor = LocalDate.of(2026, 3, 2) // Monday
        val rule = RepeatRule(
            frequency = RepeatFrequency.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        )

        val dates = rule.occurrenceDates(anchor, anchor, anchor.plusDays(13))

        assertEquals(
            listOf(
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 4), LocalDate.of(2026, 3, 6),
                LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 13)
            ),
            dates
        )

        // The placement day is always kept as the first occurrence, even when its
        // weekday is not one of the selected repeat days.
        val tuesday = LocalDate.of(2026, 3, 3)
        val withAnchor = rule.occurrenceDates(tuesday, tuesday, tuesday.plusDays(7))
        assertEquals(tuesday, withAnchor.first())
    }

    @Test
    fun repeatRule_respectsExclusionsAndUntil() {
        val anchor = LocalDate.of(2026, 3, 2)
        val rule = RepeatRule(RepeatFrequency.DAILY)

        val dates = rule.occurrenceDates(
            anchor = anchor,
            rangeStart = anchor,
            rangeEnd = anchor.plusDays(5),
            excluded = setOf(anchor.plusDays(2)),
            until = anchor.plusDays(4)
        )

        assertEquals(
            listOf(anchor, anchor.plusDays(1), anchor.plusDays(3), anchor.plusDays(4)),
            dates
        )
    }

    @Test
    fun viewModel_moveOccurrenceOnly_detachesSingleOccurrence() {
        val vm = TaskViewModel(null)
        val date = LocalDate.of(2026, 1, 5)

        vm.addTask("Weekly Sync", repeat = RepeatRule(RepeatFrequency.WEEKLY))
        val task = vm.tasks.value.first { it.title == "Weekly Sync" }
        vm.updateTaskTime(task.id, date, LocalTime.of(9, 0))

        vm.moveOccurrenceOnly(task.id, date, date.plusDays(1), LocalTime.of(11, 0))

        val series = vm.tasks.value.first { it.id == task.id }
        assertTrue(date in series.excludedDates)

        val detached = vm.tasks.value.first { it.id != task.id && it.title == "Weekly Sync" }
        assertEquals(date.plusDays(1), detached.date)
        assertEquals(LocalTime.of(11, 0), detached.time)
        assertEquals(RepeatFrequency.NONE, detached.repeat.frequency)
        assertEquals(15, detached.durationMinutes)
    }

    @Test
    fun viewModel_moveOccurrenceAndFollowing_splitsSeries() {
        val vm = TaskViewModel(null)
        val date = LocalDate.of(2026, 1, 5)

        vm.addTask("Weekly Sync", repeat = RepeatRule(RepeatFrequency.WEEKLY))
        val task = vm.tasks.value.first { it.title == "Weekly Sync" }
        vm.updateTaskTime(task.id, date, LocalTime.of(9, 0))

        val movedFrom = date.plusWeeks(2)
        vm.moveOccurrenceAndFollowing(task.id, movedFrom, movedFrom, LocalTime.of(11, 0))

        val original = vm.tasks.value.first { it.id == task.id }
        assertEquals(movedFrom.minusDays(1), original.repeatUntil)

        val continuation = vm.tasks.value.first { it.id != task.id && it.title == "Weekly Sync" }
        assertEquals(movedFrom, continuation.date)
        assertEquals(LocalTime.of(11, 0), continuation.time)
        assertEquals(RepeatFrequency.WEEKLY, continuation.repeat.frequency)
    }

    @Test
    fun viewModel_newTasks_defaultToFifteenMinutes() {
        val vm = TaskViewModel(null)
        vm.addTask("Quick Check")
        val created = vm.tasks.value.first { it.title == "Quick Check" }
        assertEquals(15, created.durationMinutes)
    }

    @Test
    fun viewModel_duplicateTask_createsIndependentCopy() {
        val vm = TaskViewModel(null)
        val date = LocalDate.of(2026, 1, 5)

        vm.addTask("Design Review", repeat = RepeatRule(RepeatFrequency.WEEKLY))
        val task = vm.tasks.value.first { it.title == "Design Review" }
        vm.updateTaskTime(task.id, date, LocalTime.of(9, 0))

        vm.duplicateTask(task.id, date)

        val copies = vm.tasks.value.filter { it.title == "Design Review" }
        assertEquals(2, copies.size)
        val duplicate = copies.first { it.id != task.id }
        assertEquals(date, duplicate.date)
        assertEquals(LocalTime.of(9, 0), duplicate.time)
        assertEquals(RepeatFrequency.NONE, duplicate.repeat.frequency)
        assertEquals(15, duplicate.durationMinutes)
    }

    @Test
    fun viewModel_occurrenceCompletionAndDeletion_workCorrectly() {
        val vm = TaskViewModel(null)
        val date = LocalDate.of(2026, 1, 5)

        vm.addTask(title = "Daily Standup", repeat = RepeatRule(RepeatFrequency.DAILY))
        val task = vm.tasks.value.first { it.title == "Daily Standup" }
        vm.updateTaskTime(task.id, date, LocalTime.of(9, 0))

        // Completing one occurrence must not affect the others.
        vm.toggleOccurrenceComplete(task.id, date)
        val completed = vm.tasks.value.first { it.id == task.id }
        assertTrue(completed.isCompletedOn(date))
        assertFalse(completed.isCompletedOn(date.plusDays(1)))

        // Removing a single occurrence excludes only that date.
        vm.deleteOccurrence(task.id, date.plusDays(1))
        val singleDelete = vm.tasks.value.first { it.id == task.id }
        assertTrue(date.plusDays(1) in singleDelete.excludedDates)

        // "This and following" truncates the series just before the chosen date.
        vm.deleteOccurrenceAndFollowing(task.id, date.plusDays(3))
        val truncated = vm.tasks.value.first { it.id == task.id }
        assertEquals(date.plusDays(2), truncated.repeatUntil)
        assertEquals(
            listOf(date, date.plusDays(2)),
            truncated.repeat.occurrenceDates(
                anchor = date,
                rangeStart = date,
                rangeEnd = date.plusDays(10),
                excluded = truncated.excludedDates.toSet(),
                until = truncated.repeatUntil
            )
        )
    }

    @Test
    fun viewModel_goalsAndTaskAssignment_updatesGoalIdAndColor() {
        val vm = TaskViewModel(null)

        // Quick-add task defaults to Unorganised (goalId == null)
        vm.addTask(title = "Unorganised Task", color = 0xFF4F46E5L)
        val unorgTask = vm.tasks.value.first { it.title == "Unorganised Task" }
        assertNull(unorgTask.goalId)

        // Add two goals with distinct titles and colors
        val fitnessGoal = vm.addGoal(title = "Fitness", color = 0xFF10B981L)
        val studyGoal = vm.addGoal(title = "Study", color = 0xFFF59E0BL)
        assertNotNull(fitnessGoal)
        assertNotNull(studyGoal)
        assertEquals(2, vm.goals.value.size)

        // Drag/assign unorganised task into Fitness goal -> goalId and color update to Fitness goal
        vm.assignTaskToGoal(unorgTask.id, fitnessGoal!!.id)
        val movedToFitness = vm.tasks.value.first { it.id == unorgTask.id }
        assertEquals(fitnessGoal.id, movedToFitness.goalId)
        assertEquals(0xFF10B981L, movedToFitness.color)

        // Drag/assign task from Fitness goal into Study goal -> goalId and color update to Study goal
        vm.assignTaskToGoal(unorgTask.id, studyGoal!!.id)
        val movedToStudy = vm.tasks.value.first { it.id == unorgTask.id }
        assertEquals(studyGoal.id, movedToStudy.goalId)
        assertEquals(0xFFF59E0BL, movedToStudy.color)

        // Drag/assign task back to Unorganised section -> goalId becomes null
        vm.assignTaskToGoal(unorgTask.id, null)
        val movedBackToUnorg = vm.tasks.value.first { it.id == unorgTask.id }
        assertNull(movedBackToUnorg.goalId)

        // Add a task directly to Fitness goal via its + button
        vm.addTask(title = "Morning Run", color = fitnessGoal.color, goalId = fitnessGoal.id)
        val directGoalTask = vm.tasks.value.first { it.title == "Morning Run" }
        assertEquals(fitnessGoal.id, directGoalTask.goalId)
        assertEquals(fitnessGoal.color, directGoalTask.color)
    }

    @Test
    fun viewModel_updateTask_withGoalId_updatesTaskGoal() {
        val vm = TaskViewModel(null)
        val goal = vm.addGoal(title = "Health", color = 0xFF10B981L)!!

        vm.addTask(title = "Hydrate")
        val task = vm.tasks.value.first { it.title == "Hydrate" }
        assertNull(task.goalId)

        // Update task with goalId
        vm.updateTask(
            taskId = task.id,
            title = task.title,
            description = task.description,
            color = goal.color,
            durationMinutes = task.durationMinutes,
            repeat = task.repeat,
            goalId = goal.id
        )

        val updated = vm.tasks.value.first { it.id == task.id }
        assertEquals(goal.id, updated.goalId)
        assertEquals(goal.color, updated.color)
    }

    @Test
    fun viewModel_updateTask_withoutGoalId_preservesExistingGoal() {
        val vm = TaskViewModel(null)
        val goal = vm.addGoal(title = "Work", color = 0xFF4F46E5L)!!

        vm.addTask(title = "Code Review", goalId = goal.id)
        val task = vm.tasks.value.first { it.title == "Code Review" }
        assertEquals(goal.id, task.goalId)

        // Update task without passing goalId
        vm.updateTask(
            taskId = task.id,
            title = "Code Review Updated",
            description = task.description,
            color = task.color,
            durationMinutes = task.durationMinutes,
            repeat = task.repeat
        )

        val updated = vm.tasks.value.first { it.id == task.id }
        assertEquals("Code Review Updated", updated.title)
        assertEquals(goal.id, updated.goalId) // Must NOT be reset to null!
    }
}
