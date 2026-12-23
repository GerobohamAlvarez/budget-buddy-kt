package com.budgetbuddy.ledger.domain.aggregate

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/** An expense or an income. A deleted one stays in the history and accepts no more changes. */
class Transaction private constructor() : AggregateRoot<TransactionId, TransactionEvent>() {
    override lateinit var id: TransactionId
        private set
    lateinit var userId: UserId
        private set
    private lateinit var details: TransactionDetails
    private var deleted = false

    companion object {
        const val MAX_DESCRIPTION_LENGTH = 200

        fun record(
            id: TransactionId,
            userId: UserId,
            details: TransactionDetails,
        ): Outcome<TransactionError, Transaction> =
            valid(details).map { validDetails ->
                val transaction = Transaction()
                transaction.record(TransactionRecorded(id, userId, validDetails))
                transaction
            }

        fun rebuild(history: List<TransactionEvent>): Transaction {
            val transaction = Transaction()
            transaction.loadFromHistory(history)
            return transaction
        }

        private fun valid(details: TransactionDetails): Outcome<TransactionError, TransactionDetails> {
            val description = details.description.trim()
            return when {
                !details.amount.isPositive ||
                    !Amounts.isWithinLimits(
                        details.amount,
                    )
                -> Outcome.Failure(TransactionError.InvalidAmount)

                description.length > MAX_DESCRIPTION_LENGTH -> Outcome.Failure(TransactionError.InvalidDescription)

                else -> Outcome.Success(details.copy(description = description))
            }
        }
    }

    fun update(newDetails: TransactionDetails): Outcome<TransactionError, Unit> {
        if (deleted) return Outcome.Failure(TransactionError.NotFound)
        return valid(newDetails).map { validDetails ->
            if (validDetails != details) record(TransactionUpdated(id, userId, details, validDetails))
        }
    }

    fun delete(): Outcome<TransactionError, Unit> {
        if (deleted) return Outcome.Failure(TransactionError.NotFound)
        record(TransactionDeleted(id, userId, details))
        return Outcome.Success(Unit)
    }

    override fun apply(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                id = event.transactionId
                userId = event.userId
                details = event.details
            }

            is TransactionUpdated -> {
                details = event.details
            }

            is TransactionDeleted -> {
                deleted = true
            }
            // kordon:apply
        }
    }
}
