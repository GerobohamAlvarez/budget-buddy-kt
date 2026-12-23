package com.budgetbuddy.identity.infrastructure.persistence

import com.budgetbuddy.identity.domain.aggregate.AccessToken
import com.budgetbuddy.identity.domain.repository.AccessTokenRepository
import com.budgetbuddy.identity.events.AccessTokenEvent
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [AccessTokenRepository] backed by an [EventStore]. Each access token is stored as the stream `access-token-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedAccessTokenRepository(
    private val eventStore: EventStore,
) : AccessTokenRepository {
    override suspend fun load(id: AccessTokenId): AccessToken? {
        val history = eventStore.load(streamId(id)).map { it as AccessTokenEvent }
        if (history.isEmpty()) return null
        return AccessToken.rebuild(history)
    }

    override suspend fun save(aggregate: AccessToken) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: AccessTokenId): String = "access-token-${id.value}"
}
