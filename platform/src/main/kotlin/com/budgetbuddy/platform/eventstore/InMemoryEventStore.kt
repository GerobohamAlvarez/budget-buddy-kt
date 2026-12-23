package com.budgetbuddy.platform.eventstore

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import com.budgetbuddy.sharedkernel.application.EventBus
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.infrastructure.ConcurrencyConflict
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [EventStore] in memory, safe for concurrent use. Events are published outside the lock, so an event
 * handler may append to the store.
 */
class InMemoryEventStore(
    private val eventBus: EventBus,
) : EventStore {
    private val mutex = Mutex()
    private val streams = mutableMapOf<String, List<DomainEvent>>()

    override suspend fun load(streamId: String): List<DomainEvent> = mutex.withLock { streams[streamId].orEmpty() }

    override suspend fun append(
        streamId: String,
        expectedVersion: Long,
        events: List<DomainEvent>,
    ) {
        mutex.withLock {
            val stream = streams[streamId].orEmpty()
            val actualVersion = stream.size.toLong()
            if (actualVersion != expectedVersion) {
                throw ConcurrencyConflict(streamId, expectedVersion, actualVersion)
            }
            streams[streamId] = stream + events
        }
        eventBus.publish(events)
    }
}
