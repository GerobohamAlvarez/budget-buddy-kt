package com.budgetbuddy.sharedkernel.testing

import com.budgetbuddy.sharedkernel.application.EventBus
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.infrastructure.ConcurrencyConflict
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [EventStore] in memory that fulfils its contract: [append] throws [ConcurrencyConflict] on a
 * version mismatch and otherwise publishes the events to [eventBus].
 */
class InMemoryEventStore(
    private val eventBus: EventBus,
) : EventStore {
    private val streams = mutableMapOf<String, MutableList<DomainEvent>>()

    override suspend fun load(streamId: String): List<DomainEvent> {
        val stream = streams[streamId] ?: return emptyList()
        return stream.toList()
    }

    override suspend fun append(
        streamId: String,
        expectedVersion: Long,
        events: List<DomainEvent>,
    ) {
        val stream = streams.getOrPut(streamId) { mutableListOf() }
        val actualVersion = stream.size.toLong()
        if (actualVersion != expectedVersion) {
            throw ConcurrencyConflict(streamId, expectedVersion, actualVersion)
        }
        stream += events
        eventBus.publish(events)
    }

    /** Adds [events] to the stream without publishing them: the history a test starts from. */
    fun store(
        streamId: String,
        events: List<DomainEvent>,
    ) {
        val stream = streams.getOrPut(streamId) { mutableListOf() }
        stream += events
    }
}
