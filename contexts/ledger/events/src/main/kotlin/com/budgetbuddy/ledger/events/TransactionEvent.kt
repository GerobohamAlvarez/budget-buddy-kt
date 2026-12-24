package com.budgetbuddy.ledger.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/**
 * Events of `Transaction`. Each one carries the data before and after the change, so whoever adds up
 * amounts needs no other source.
 */
@Serializable
sealed interface TransactionEvent : DomainEvent {
    val transactionId: TransactionId
    val userId: UserId
}

@Serializable
@SerialName("ledger.TransactionRecorded.v1")
data class TransactionRecorded(
    @Contextual override val transactionId: TransactionId,
    @Contextual override val userId: UserId,
    val details: TransactionDetails,
    val origin: TransactionOrigin = TransactionOrigin.MANUAL,
    /** The recurrence that generated it. */
    @Contextual val recurrenceId: RecurrenceId? = null,
    /** The first part, if this is another part of a purchase divided between categories. */
    @Contextual val splitFrom: TransactionId? = null,
    /** Where it was imported from; null if it was not, or before this was kept. */
    val statementLine: StatementLine? = null,
    /** The transfer that it was before, if the user converted it. */
    @Contextual val replaced: TransferId? = null,
) : TransactionEvent

@Serializable
@SerialName("ledger.TransactionUpdated.v1")
data class TransactionUpdated(
    @Contextual override val transactionId: TransactionId,
    @Contextual override val userId: UserId,
    val previous: TransactionDetails,
    val details: TransactionDetails,
) : TransactionEvent

@Serializable
@SerialName("ledger.TransactionDeleted.v1")
data class TransactionDeleted(
    @Contextual override val transactionId: TransactionId,
    @Contextual override val userId: UserId,
    val details: TransactionDetails,
) : TransactionEvent

/** A deleted or skipped transaction that is back, as it was. */
@Serializable
@SerialName("ledger.TransactionRestored.v1")
data class TransactionRestored(
    @Contextual override val transactionId: TransactionId,
    @Contextual override val userId: UserId,
    val details: TransactionDetails,
    val origin: TransactionOrigin,
    @Contextual val splitFrom: TransactionId? = null,
) : TransactionEvent

/** What a transaction is. [amount] is always positive; [kind] says if it adds or subtracts. */
@Serializable
data class TransactionDetails(
    @Contextual val accountId: AccountId,
    @Contextual val categoryId: CategoryId,
    val kind: TransactionKind,
    @Contextual val amount: Money,
    @Contextual val date: LocalDate,
    val description: String,
    val status: TransactionStatus = TransactionStatus.PAID,
) : ValueObject

/** A pending transaction does not count yet in balances, reports or budgets. */
enum class TransactionStatus : ValueObject {
    PAID,
    PENDING,
}

enum class TransactionOrigin : ValueObject {
    MANUAL,
    RECURRING,
    IMPORTED,
}
