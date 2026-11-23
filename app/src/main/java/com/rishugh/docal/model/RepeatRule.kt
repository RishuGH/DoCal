package com.rishugh.docal.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class RepeatFrequency { NONE, DAILY, WEEKLY, MONTHLY, YEARLY }

@Immutable
data class RepeatRule(
    val frequency: RepeatFrequency = RepeatFrequency.NONE,
    val interval: Int = 1,
    /** Selected weekdays for a custom weekly repeat. Empty means "same weekday as the task". */
    val daysOfWeek: Set<DayOfWeek> = emptySet()
) {
    val isRepeating: Boolean get() = frequency != RepeatFrequency.NONE

    val isCustomWeekly: Boolean
        get() = frequency == RepeatFrequency.WEEKLY && daysOfWeek.isNotEmpty()

    /**
     * Every occurrence date that falls inside [rangeStart]..[rangeEnd] (inclusive).
     * Occurrences before the task's anchor date or before [until] are never emitted.
     */
    fun occurrenceDates(
        anchor: LocalDate,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        excluded: Set<LocalDate> = emptySet(),
        until: LocalDate? = null
    ): List<LocalDate> {
        val end = if (until != null && until.isBefore(rangeEnd)) until else rangeEnd
        val from = if (rangeStart.isAfter(anchor)) rangeStart else anchor
        if (end.isBefore(from)) return emptyList()
        if (frequency == RepeatFrequency.NONE) {
            return if (anchor in from..end && anchor !in excluded) listOf(anchor) else emptyList()
        }

        val step = interval.coerceAtLeast(1).toLong()
        val result = ArrayList<LocalDate>()

        when (frequency) {
            RepeatFrequency.DAILY -> {
                var k = ceilSteps(ChronoUnit.DAYS.between(anchor, from), step)
                var d = anchor.plusDays(k * step)
                while (!d.isAfter(end)) {
                    if (d >= from && d !in excluded) result += d
                    k++
                    d = anchor.plusDays(k * step)
                }
            }

            RepeatFrequency.WEEKLY -> {
                if (daysOfWeek.isEmpty()) {
                    val weekStep = step * 7
                    var k = ceilSteps(ChronoUnit.DAYS.between(anchor, from), weekStep)
                    var d = anchor.plusDays(k * weekStep)
                    while (!d.isAfter(end)) {
                        if (d >= from && d !in excluded) result += d
                        k++
                        d = anchor.plusDays(k * weekStep)
                    }
                } else {
                    // The day the task was placed on always shows as the first occurrence.
                    if (!anchor.isAfter(end) && anchor >= from && anchor !in excluded) result += anchor

                    val anchorWeek = anchor.with(DayOfWeek.MONDAY)
                    var week = from.with(DayOfWeek.MONDAY)
                    if (week.isBefore(anchorWeek)) week = anchorWeek
                    while (!week.isAfter(end)) {
                        val weeksBetween = ChronoUnit.WEEKS.between(anchorWeek, week)
                        if (weeksBetween % step == 0L) {
                            daysOfWeek.sorted().forEach { dow ->
                                val d = week.with(dow)
                                if (!d.isBefore(from) && !d.isAfter(end) && d !in excluded) result += d
                            }
                        }
                        week = week.plusWeeks(1)
                    }
                }
            }

            RepeatFrequency.MONTHLY, RepeatFrequency.YEARLY -> {
                var k = 0L
                var d = anchor
                while (d.isBefore(from)) {
                    k++
                    d = shift(anchor, k * step)
                }
                while (!d.isAfter(end)) {
                    if (d >= from && d !in excluded) result += d
                    k++
                    d = shift(anchor, k * step)
                }
            }

            RepeatFrequency.NONE -> Unit
        }

        return result.distinct().sorted()
    }

    private fun shift(base: LocalDate, steps: Long): LocalDate =
        if (frequency == RepeatFrequency.MONTHLY) base.plusMonths(steps) else base.plusYears(steps)

    private fun ceilSteps(span: Long, step: Long): Long =
        if (span <= 0L) 0L else (span + step - 1) / step

    /** Full human readable description, e.g. "Weekly on Mon, Wed, Fri". */
    fun label(): String = when (frequency) {
        RepeatFrequency.NONE    -> "Does not repeat"
        RepeatFrequency.DAILY   -> if (interval <= 1) "Every day" else "Every $interval days"
        RepeatFrequency.WEEKLY  -> when {
            daysOfWeek.isNotEmpty() -> "Weekly on ${dayList()}"
            interval <= 1           -> "Every week"
            else                    -> "Every $interval weeks"
        }
        RepeatFrequency.MONTHLY -> if (interval <= 1) "Every month" else "Every $interval months"
        RepeatFrequency.YEARLY  -> if (interval <= 1) "Every year" else "Every $interval years"
    }

    /** Compact description for tight spaces like calendar chips and list rows. */
    fun shortLabel(): String = when (frequency) {
        RepeatFrequency.NONE    -> ""
        RepeatFrequency.DAILY   -> if (interval <= 1) "Daily" else "Every ${interval}d"
        RepeatFrequency.WEEKLY  -> if (daysOfWeek.isNotEmpty()) dayList()
                                   else if (interval <= 1) "Weekly" else "Every ${interval}w"
        RepeatFrequency.MONTHLY -> if (interval <= 1) "Monthly" else "Every ${interval}mo"
        RepeatFrequency.YEARLY  -> if (interval <= 1) "Yearly" else "Every ${interval}y"
    }

    fun dayList(): String = daysOfWeek.sorted().joinToString(", ") { it.shortName() }

    companion object {
        val Never = RepeatRule()
    }
}

private fun DayOfWeek.shortName(): String = when (this) {
    DayOfWeek.MONDAY    -> "Mon"
    DayOfWeek.TUESDAY   -> "Tue"
    DayOfWeek.WEDNESDAY -> "Wed"
    DayOfWeek.THURSDAY  -> "Thu"
    DayOfWeek.FRIDAY    -> "Fri"
    DayOfWeek.SATURDAY  -> "Sat"
    DayOfWeek.SUNDAY    -> "Sun"
}
