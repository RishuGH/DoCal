package com.rishugh.docal.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Immutable
data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val color: Long = 0xFF4F46E5L
)

@Immutable
data class Task(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val durationMinutes: Int = 15,
    val color: Long = 0xFF64748BL,  // Slate Gray default for unorganised tasks
    val goalId: String? = null,
    val isCompleted: Boolean = false,
    val repeat: RepeatRule = RepeatRule.Never,
    /** Last date (inclusive) on which this series repeats. Null means it never ends. */
    val repeatUntil: LocalDate? = null,
    /** Individual occurrence dates removed from the series ("this task only" deletes). */
    val excludedDates: List<LocalDate> = emptyList(),
    /** Completed occurrence dates for a repeating series. */
    val completedDates: List<LocalDate> = emptyList()
) {
    fun isCompletedOn(date: LocalDate): Boolean =
        if (repeat.isRepeating) date in completedDates else isCompleted
}
