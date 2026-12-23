package com.budgetbuddy.identity.infrastructure.persistence

import com.budgetbuddy.identity.domain.aggregate.User
import com.budgetbuddy.identity.domain.repository.UserRepository
import com.budgetbuddy.identity.events.UserEvent
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [UserRepository] backed by an [EventStore]. Each user is stored as the stream `user-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedUserRepository(
    private val eventStore: EventStore,
) : UserRepository {
    override suspend fun load(id: UserId): User? {
        val history = eventStore.load(streamId(id)).map { it as UserEvent }
        if (history.isEmpty()) return null
        return User.rebuild(history)
    }

    override suspend fun save(aggregate: User) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: UserId): String = "user-${id.value}"
}
