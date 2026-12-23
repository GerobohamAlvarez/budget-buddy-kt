package com.budgetbuddy.ledger.infrastructure.persistence

import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [TransactionRepository] backed by an [EventStore]. Each transaction is stored as the stream `transaction-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedTransactionRepository(
    private val eventStore: EventStore,
) : TransactionRepository {
    override suspend fun load(id: TransactionId): Transaction? {
        val history = eventStore.load(streamId(id)).map { it as TransactionEvent }
        if (history.isEmpty()) return null
        return Transaction.rebuild(history)
    }

    override suspend fun save(aggregate: Transaction) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: TransactionId): String = "transaction-${id.value}"
}
