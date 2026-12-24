package com.budgetbuddy.ledger.domain.aggregate

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.domain.policy.Descriptions
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferDeleted
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.ledger.events.TransferRecorded
import com.budgetbuddy.ledger.events.TransferRestored
import com.budgetbuddy.ledger.events.TransferUpdated
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/** Money moved between two accounts of a user. */
class Transfer private constructor() : AggregateRoot<TransferId, TransferEvent>() {
    override lateinit var id: TransferId
        private set
    lateinit var userId: UserId
        private set
    lateinit var details: TransferDetails
        private set

    /** Where it was imported from, if it was. */
    var statementLine: StatementLine? = null
        private set
    private var deleted = false

    companion object {
        fun record(
            id: TransferId,
            userId: UserId,
            details: TransferDetails,
            statementLine: StatementLine? = null,
            replaced: TransactionId? = null,
        ): Outcome<TransferError, Transfer> =
            valid(details).map { validDetails ->
                val transfer = Transfer()
                transfer.record(TransferRecorded(id, userId, validDetails, statementLine, replaced))
                transfer
            }

        fun rebuild(history: List<TransferEvent>): Transfer {
            val transfer = Transfer()
            transfer.loadFromHistory(history)
            return transfer
        }

        private fun valid(details: TransferDetails): Outcome<TransferError, TransferDetails> {
            if (details.fromAccountId == details.toAccountId) return Outcome.Failure(TransferError.SameAccount)
            if (!Amounts.isValidAmount(details.amount)) return Outcome.Failure(TransferError.InvalidAmount)
            val description =
                Descriptions.valid(details.description) ?: return Outcome.Failure(TransferError.InvalidDescription)
            return Outcome.Success(details.copy(description = description))
        }
    }

    fun update(newDetails: TransferDetails): Outcome<TransferError, Unit> {
        if (deleted) return Outcome.Failure(TransferError.NotFound)
        return valid(newDetails).map { validDetails ->
            if (validDetails != details) record(TransferUpdated(id, userId, details, validDetails))
        }
    }

    fun delete(): Outcome<TransferError, Unit> {
        if (deleted) return Outcome.Failure(TransferError.NotFound)
        record(TransferDeleted(id, userId, details))
        return Outcome.Success(Unit)
    }

    /** Undoes [delete]; it does nothing to one that is not deleted. */
    fun restore(): Outcome<TransferError, Unit> {
        if (deleted) record(TransferRestored(id, userId, details))
        return Outcome.Success(Unit)
    }

    override fun apply(event: TransferEvent) {
        when (event) {
            is TransferRecorded -> {
                id = event.transferId
                userId = event.userId
                details = event.details
                statementLine = event.statementLine
            }

            is TransferUpdated -> {
                details = event.details
            }

            is TransferDeleted -> {
                deleted = true
            }

            is TransferRestored -> {
                deleted = false
            }
            // kordon:apply
        }
    }
}
