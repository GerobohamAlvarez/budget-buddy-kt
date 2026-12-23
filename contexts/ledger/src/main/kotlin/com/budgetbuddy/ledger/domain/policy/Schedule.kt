package com.budgetbuddy.ledger.domain.policy

import java.time.LocalDate
import java.time.temporal.ChronoUnit

import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.RecurrenceDetails

/**
 * Dates of a recurrence. A monthly one that starts on the 31st falls on the last day of shorter months,
 * and a yearly one of 29 February on the 28th.
 */
object Schedule {
    /** The dates from [from] to [to], both included. */
    fun datesBetween(
        details: RecurrenceDetails,
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> {
        val last = listOfNotNull(details.endsOn, to).min()
        return datesFrom(details, from).takeWhile { it <= last }.toList()
    }

    /** The first date on or after [from], or null if it has already ended. */
    fun nextDate(
        details: RecurrenceDetails,
        from: LocalDate,
    ): LocalDate? = datesFrom(details, from).first().takeIf { details.endsOn == null || it <= details.endsOn }

    private fun datesFrom(
        details: RecurrenceDetails,
        from: LocalDate,
    ): Sequence<LocalDate> {
        val start = details.startsOn
        val unit =
            when (details.frequency) {
                Frequency.WEEKLY -> ChronoUnit.WEEKS
                Frequency.MONTHLY -> ChronoUnit.MONTHS
                Frequency.YEARLY -> ChronoUnit.YEARS
            }
        // Counts always from the start, so the 31st comes back after a shorter month.
        val skipped = (unit.between(start, from) - 1).coerceAtLeast(0)
        return generateSequence(skipped) { it + 1 }.map { start.plus(it, unit) }.dropWhile { it < from }
    }
}
