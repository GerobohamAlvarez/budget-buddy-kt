package com.budgetbuddy.ledger.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `Recurrence`: a transaction that repeats, such as a rent or a salary. */
@Serializable
sealed interface RecurrenceEvent : DomainEvent {
    val recurrenceId: RecurrenceId
    val userId: UserId
}

/** Dates before [createdOn] generate nothing. */
@Serializable
@SerialName("ledger.RecurrenceCreated.v1")
data class RecurrenceCreated(
    @Contextual override val recurrenceId: RecurrenceId,
    @Contextual override val userId: UserId,
    val details: RecurrenceDetails,
    @Contextual val createdOn: LocalDate,
) : RecurrenceEvent

/** Only changes the occurrences not yet generated. */
@Serializable
@SerialName("ledger.RecurrenceUpdated.v1")
data class RecurrenceUpdated(
    @Contextual override val recurrenceId: RecurrenceId,
    @Contextual override val userId: UserId,
    val details: RecurrenceDetails,
) : RecurrenceEvent

/** The transactions of every date up to [through] exist. */
@Serializable
@SerialName("ledger.OccurrencesGenerated.v1")
data class OccurrencesGenerated(
    @Contextual override val recurrenceId: RecurrenceId,
    @Contextual override val userId: UserId,
    @Contextual val through: LocalDate,
) : RecurrenceEvent

@Serializable
@SerialName("ledger.RecurrenceStopped.v1")
data class RecurrenceStopped(
    @Contextual override val recurrenceId: RecurrenceId,
    @Contextual override val userId: UserId,
) : RecurrenceEvent

@Serializable
data class RecurrenceDetails(
    @Contextual val accountId: AccountId,
    @Contextual val categoryId: CategoryId,
    val kind: TransactionKind,
    @Contextual val amount: Money,
    val description: String,
    val frequency: Frequency,
    @Contextual val startsOn: LocalDate,
    @Contextual val endsOn: LocalDate? = null,
) : ValueObject

enum class Frequency : ValueObject {
    WEEKLY,
    MONTHLY,
    YEARLY,
}
