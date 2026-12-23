package com.budgetbuddy.ledger.infrastructure.persistence

import com.budgetbuddy.ledger.domain.aggregate.Account
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [AccountRepository] backed by an [EventStore]. Each account is stored as the stream `account-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedAccountRepository(
    private val eventStore: EventStore,
) : AccountRepository {
    override suspend fun load(id: AccountId): Account? {
        val history = eventStore.load(streamId(id)).map { it as AccountEvent }
        if (history.isEmpty()) return null
        return Account.rebuild(history)
    }

    override suspend fun save(aggregate: Account) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: AccountId): String = "account-${id.value}"
}
