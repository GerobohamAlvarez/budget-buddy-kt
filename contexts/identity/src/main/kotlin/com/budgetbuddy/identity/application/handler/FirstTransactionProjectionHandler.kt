package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.sharedkernel.application.Projection

/** Remembers who has recorded transactions: their base currency can no longer change. */
class FirstTransactionProjectionHandler(
    private val users: UserDirectory,
) : Projection<TransactionRecorded> {
    override val name = "identity.users-with-transactions"
    override val eventType = TransactionRecorded::class

    override suspend fun reset() = users.clearMarks()

    override suspend fun handle(event: TransactionRecorded) = users.markWithTransactions(event.userId)
}
