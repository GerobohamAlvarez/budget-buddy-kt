package com.budgetbuddy.ledger.application.port

import java.time.LocalDate

import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.sharedkernel.domain.UserId

/** [nextDate] is the next one without a transaction, or null if it has ended. */
data class RecurrenceRecord(
    val recurrenceId: RecurrenceId,
    val userId: UserId,
    val details: RecurrenceDetails,
    val generatedThrough: LocalDate,
    val nextDate: LocalDate?,
)

/** Read model of the recurrences, without the stopped ones. */
interface RecurrenceView {
    /** Adds the recurrence, or replaces the one with the same id. */
    suspend fun save(recurrence: RecurrenceRecord)

    suspend fun remove(id: RecurrenceId)

    suspend fun find(id: RecurrenceId): RecurrenceRecord?

    suspend fun clear()

    /** By next date; the ended ones, last. */
    suspend fun of(userId: UserId): List<RecurrenceRecord>

    /** Users with some date on or before [today] without its transaction. */
    suspend fun usersWithDue(today: LocalDate): List<UserId>
}
