package com.budgetbuddy.ledger.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `Transfer`: money between two accounts of a user, neither income nor expense. */
@Serializable
sealed interface TransferEvent : DomainEvent {
    val transferId: TransferId
    val userId: UserId
}

@Serializable
@SerialName("ledger.TransferRecorded.v1")
data class TransferRecorded(
    @Contextual override val transferId: TransferId,
    @Contextual override val userId: UserId,
    val details: TransferDetails,
    /** Where it was imported from, if it was. */
    val statementLine: StatementLine? = null,
    /** The transaction that it was before, if the user converted it. */
    @Contextual val replaced: TransactionId? = null,
) : TransferEvent

@Serializable
@SerialName("ledger.TransferUpdated.v1")
data class TransferUpdated(
    @Contextual override val transferId: TransferId,
    @Contextual override val userId: UserId,
    val previous: TransferDetails,
    val details: TransferDetails,
) : TransferEvent

@Serializable
@SerialName("ledger.TransferDeleted.v1")
data class TransferDeleted(
    @Contextual override val transferId: TransferId,
    @Contextual override val userId: UserId,
    val details: TransferDetails,
) : TransferEvent

/** A deleted transfer that is back, as it was. */
@Serializable
@SerialName("ledger.TransferRestored.v1")
data class TransferRestored(
    @Contextual override val transferId: TransferId,
    @Contextual override val userId: UserId,
    val details: TransferDetails,
) : TransferEvent

@Serializable
data class TransferDetails(
    @Contextual val fromAccountId: AccountId,
    @Contextual val toAccountId: AccountId,
    @Contextual val amount: Money,
    @Contextual val date: LocalDate,
    val description: String,
) : ValueObject
