package com.budgetbuddy.ledger.domain.aggregate

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.domain.policy.Descriptions
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionRestored
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/** An expense or an income. A deleted one stays in the history and accepts no changes unless it is restored. */
class Transaction private constructor() : AggregateRoot<TransactionId, TransactionEvent>() {
    override lateinit var id: TransactionId
        private set
    lateinit var userId: UserId
        private set
    lateinit var details: TransactionDetails
        private set

    /** Where it was imported from, if it was. */
    var statementLine: StatementLine? = null
        private set
    private lateinit var origin: TransactionOrigin
    private var splitFrom: TransactionId? = null
    private var deleted = false
    private var wasPending = false

    companion object {
        fun record(
            id: TransactionId,
            userId: UserId,
            details: TransactionDetails,
            origin: TransactionOrigin = TransactionOrigin.MANUAL,
            recurrenceId: RecurrenceId? = null,
            splitFrom: TransactionId? = null,
            statementLine: StatementLine? = null,
            replaced: TransferId? = null,
        ): Outcome<TransactionError, Transaction> =
            valid(details).map { validDetails ->
                val transaction = Transaction()
                transaction.record(
                    TransactionRecorded(
                        id,
                        userId,
                        validDetails,
                        origin,
                        recurrenceId,
                        splitFrom,
                        statementLine,
                        replaced,
                    ),
                )
                transaction
            }

        fun rebuild(history: List<TransactionEvent>): Transaction {
            val transaction = Transaction()
            transaction.loadFromHistory(history)
            return transaction
        }

        private fun valid(details: TransactionDetails): Outcome<TransactionError, TransactionDetails> {
            val description = Descriptions.valid(details.description)
            return when {
                !Amounts.isValidAmount(details.amount) -> Outcome.Failure(TransactionError.InvalidAmount)
                description == null -> Outcome.Failure(TransactionError.InvalidDescription)
                else -> Outcome.Success(details.copy(description = description))
            }
        }
    }

    /** Changes everything but the status. */
    fun update(newDetails: TransactionDetails): Outcome<TransactionError, Unit> {
        if (deleted) return Outcome.Failure(TransactionError.NotFound)
        return valid(newDetails.copy(status = details.status)).map { validDetails ->
            if (validDetails != details) record(TransactionUpdated(id, userId, details, validDetails))
        }
    }

    /** Moves it to another category of the same kind, whatever its status. */
    fun reassign(categoryId: CategoryId): Outcome<TransactionError, Unit> =
        update(details.copy(categoryId = categoryId))

    /** Another part of the same purchase, that waits for confirmation if this one does. */
    fun splitOff(
        partId: TransactionId,
        partDetails: TransactionDetails,
    ): Outcome<TransactionError, Transaction> =
        if (deleted) {
            Outcome.Failure(TransactionError.NotFound)
        } else {
            record(partId, userId, partDetails.copy(status = details.status), origin, splitFrom = splitFrom ?: id)
        }

    /** It was money between two accounts: it goes away, and a transfer takes its place. */
    fun giveWay(): Outcome<TransactionError, Unit> =
        if (!deleted && details.status == TransactionStatus.PENDING) {
            Outcome.Failure(TransactionError.StillPending)
        } else {
            delete()
        }

    /** From now on it counts in balances and reports. */
    fun markPaid(): Outcome<TransactionError, Unit> {
        if (deleted) return Outcome.Failure(TransactionError.NotFound)
        if (details.status == TransactionStatus.PENDING) {
            record(TransactionUpdated(id, userId, details, details.copy(status = TransactionStatus.PAID)))
        }
        return Outcome.Success(Unit)
    }

    /** This time the recurring transaction does not happen. */
    fun skip(): Outcome<TransactionError, Unit> =
        if (!deleted && details.status != TransactionStatus.PENDING) {
            Outcome.Failure(TransactionError.NotPending)
        } else {
            delete()
        }

    fun delete(): Outcome<TransactionError, Unit> {
        if (deleted) return Outcome.Failure(TransactionError.NotFound)
        record(TransactionDeleted(id, userId, details))
        return Outcome.Success(Unit)
    }

    /** Undoes [delete] or [skip]; it does nothing to one that is not deleted. */
    fun restore(): Outcome<TransactionError, Unit> {
        if (deleted) record(TransactionRestored(id, userId, details, origin, splitFrom))
        return Outcome.Success(Unit)
    }

    /** Undoes [markPaid]: it waits for confirmation again. */
    fun reopen(): Outcome<TransactionError, Unit> {
        if (deleted) return Outcome.Failure(TransactionError.NotFound)
        if (!wasPending) return Outcome.Failure(TransactionError.NotPending)
        if (details.status == TransactionStatus.PAID) {
            record(TransactionUpdated(id, userId, details, details.copy(status = TransactionStatus.PENDING)))
        }
        return Outcome.Success(Unit)
    }

    override fun apply(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                id = event.transactionId
                userId = event.userId
                details = event.details
                origin = event.origin
                splitFrom = event.splitFrom
                statementLine = event.statementLine
                wasPending = event.details.status == TransactionStatus.PENDING
            }

            is TransactionUpdated -> {
                details = event.details
            }

            is TransactionDeleted -> {
                deleted = true
            }

            is TransactionRestored -> {
                deleted = false
            }
            // kordon:apply
        }
    }
}
