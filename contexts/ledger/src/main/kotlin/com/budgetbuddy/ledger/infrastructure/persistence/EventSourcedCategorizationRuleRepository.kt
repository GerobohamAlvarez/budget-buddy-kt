package com.budgetbuddy.ledger.infrastructure.persistence

import com.budgetbuddy.ledger.domain.aggregate.CategorizationRule
import com.budgetbuddy.ledger.domain.repository.CategorizationRuleRepository
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [CategorizationRuleRepository] backed by an [EventStore]. Each categorization rule is stored as the stream `categorization-rule-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedCategorizationRuleRepository(
    private val eventStore: EventStore,
) : CategorizationRuleRepository {
    override suspend fun load(id: CategorizationRuleId): CategorizationRule? {
        val history = eventStore.load(streamId(id)).map { it as CategorizationRuleEvent }
        if (history.isEmpty()) return null
        return CategorizationRule.rebuild(history)
    }

    override suspend fun save(aggregate: CategorizationRule) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: CategorizationRuleId): String = "categorization-rule-${id.value}"
}
