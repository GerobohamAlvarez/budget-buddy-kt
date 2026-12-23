package com.budgetbuddy.ledger.infrastructure.persistence

import com.budgetbuddy.ledger.domain.aggregate.Recurrence
import com.budgetbuddy.ledger.domain.repository.RecurrenceRepository
import com.budgetbuddy.ledger.events.RecurrenceEvent
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [RecurrenceRepository] backed by an [EventStore]. Each recurrence is stored as the stream `recurrence-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedRecurrenceRepository(
    private val eventStore: EventStore,
) : RecurrenceRepository {
    override suspend fun load(id: RecurrenceId): Recurrence? {
        val history = eventStore.load(streamId(id)).map { it as RecurrenceEvent }
        if (history.isEmpty()) return null
        return Recurrence.rebuild(history)
    }

    override suspend fun save(aggregate: Recurrence) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: RecurrenceId): String = "recurrence-${id.value}"
}
