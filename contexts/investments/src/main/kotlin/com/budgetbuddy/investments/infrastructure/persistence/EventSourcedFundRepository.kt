package com.budgetbuddy.investments.infrastructure.persistence

import com.budgetbuddy.investments.domain.aggregate.Fund
import com.budgetbuddy.investments.domain.repository.FundRepository
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [FundRepository] backed by an [EventStore]. Each fund is stored as the stream `fund-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedFundRepository(
    private val eventStore: EventStore,
) : FundRepository {
    override suspend fun load(id: FundId): Fund? {
        val history = eventStore.load(streamId(id)).map { it as FundEvent }
        if (history.isEmpty()) return null
        return Fund.rebuild(history)
    }

    override suspend fun save(aggregate: Fund) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: FundId): String = "fund-${id.value}"
}
