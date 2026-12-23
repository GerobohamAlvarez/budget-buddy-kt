package com.budgetbuddy.ledger.infrastructure.persistence

import com.budgetbuddy.ledger.domain.aggregate.Transfer
import com.budgetbuddy.ledger.domain.repository.TransferRepository
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [TransferRepository] backed by an [EventStore]. Each transfer is stored as the stream `transfer-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedTransferRepository(
    private val eventStore: EventStore,
) : TransferRepository {
    override suspend fun load(id: TransferId): Transfer? {
        val history = eventStore.load(streamId(id)).map { it as TransferEvent }
        if (history.isEmpty()) return null
        return Transfer.rebuild(history)
    }

    override suspend fun save(aggregate: Transfer) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: TransferId): String = "transfer-${id.value}"
}
