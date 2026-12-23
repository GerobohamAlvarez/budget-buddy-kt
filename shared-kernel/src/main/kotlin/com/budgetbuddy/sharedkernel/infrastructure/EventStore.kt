package com.budgetbuddy.sharedkernel.infrastructure

import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * Stores the events of every aggregate. The events of one aggregate form its stream, identified
 * by a `streamId` with the aggregate type as prefix (`order-3f2a…`).
 *
 * Contract every implementation must fulfil:
 *
 * - [append] throws [ConcurrencyConflict] if the current version of the stream (its number of
 *   events) is not [expectedVersion]. The history of an aggregate is always a strict sequence.
 * - After a successful [append], the events are delivered to the subscribers of the `EventBus`
 *   (synchronously, with an outbox table or through a broker). Repositories never publish.
 */
interface EventStore {
    /** Every event of the stream, in order; empty if the stream does not exist. */
    suspend fun load(streamId: String): List<DomainEvent>

    /** Adds [events] at the end of the stream if it is at [expectedVersion]. */
    suspend fun append(
        streamId: String,
        expectedVersion: Long,
        events: List<DomainEvent>,
    )
}
