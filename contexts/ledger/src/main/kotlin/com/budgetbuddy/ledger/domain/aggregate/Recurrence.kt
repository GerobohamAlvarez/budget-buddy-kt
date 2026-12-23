package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.domain.policy.Descriptions
import com.budgetbuddy.ledger.domain.policy.Schedule
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.OccurrencesGenerated
import com.budgetbuddy.ledger.events.RecurrenceCreated
import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.RecurrenceEvent
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.RecurrenceStopped
import com.budgetbuddy.ledger.events.RecurrenceUpdated
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/** A transaction that repeats. On each of its dates it generates a pending transaction. */
class Recurrence private constructor() : AggregateRoot<RecurrenceId, RecurrenceEvent>() {
    override lateinit var id: RecurrenceId
        private set
    lateinit var userId: UserId
        private set
    lateinit var details: RecurrenceDetails
        private set
    private lateinit var generatedThrough: LocalDate
    private var stopped = false

    companion object {
        fun create(
            id: RecurrenceId,
            userId: UserId,
            details: RecurrenceDetails,
            today: LocalDate,
        ): Outcome<RecurrenceError, Recurrence> =
            valid(details).map { validDetails ->
                val recurrence = Recurrence()
                recurrence.record(RecurrenceCreated(id, userId, validDetails, today))
                recurrence
            }

        fun rebuild(history: List<RecurrenceEvent>): Recurrence {
            val recurrence = Recurrence()
            recurrence.loadFromHistory(history)
            return recurrence
        }

        private fun valid(details: RecurrenceDetails): Outcome<RecurrenceError, RecurrenceDetails> {
            val endsOn = details.endsOn
            val description = Descriptions.valid(details.description)
            return when {
                !Amounts.isValidAmount(details.amount) -> Outcome.Failure(RecurrenceError.InvalidAmount)
                description.isNullOrEmpty() -> Outcome.Failure(RecurrenceError.InvalidDescription)
                endsOn != null && endsOn < details.startsOn -> Outcome.Failure(RecurrenceError.InvalidPeriod)
                else -> Outcome.Success(details.copy(description = description))
            }
        }
    }

    /** Changes the occurrences not generated yet; the others stay as they are. */
    fun update(newDetails: RecurrenceDetails): Outcome<RecurrenceError, Unit> {
        if (stopped) return Outcome.Failure(RecurrenceError.Stopped)
        return valid(newDetails).map { validDetails ->
            if (validDetails != details) record(RecurrenceUpdated(id, userId, validDetails))
        }
    }

    fun reassign(categoryId: CategoryId): Outcome<RecurrenceError, Unit> = update(details.copy(categoryId = categoryId))

    fun stop() {
        if (!stopped) record(RecurrenceStopped(id, userId))
    }

    /** The dates up to [today] that still have no transaction. The caller must create them all. */
    fun generateDue(today: LocalDate): List<LocalDate> {
        if (stopped) return emptyList()
        val dates = Schedule.datesBetween(details, generatedThrough.plusDays(1), today)
        if (dates.isNotEmpty()) record(OccurrencesGenerated(id, userId, dates.last()))
        return dates
    }

    override fun apply(event: RecurrenceEvent) {
        when (event) {
            is RecurrenceCreated -> {
                id = event.recurrenceId
                userId = event.userId
                details = event.details
                generatedThrough = event.createdOn.minusDays(1)
            }

            is RecurrenceUpdated -> {
                details = event.details
            }

            is OccurrencesGenerated -> {
                generatedThrough = event.through
            }

            is RecurrenceStopped -> {
                stopped = true
            }
            // kordon:apply
        }
    }
}
