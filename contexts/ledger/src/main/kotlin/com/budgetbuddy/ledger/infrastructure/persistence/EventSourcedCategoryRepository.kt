package com.budgetbuddy.ledger.infrastructure.persistence

import com.budgetbuddy.ledger.domain.aggregate.Category
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [CategoryRepository] backed by an [EventStore]. Each category is stored as the stream `category-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedCategoryRepository(
    private val eventStore: EventStore,
) : CategoryRepository {
    override suspend fun load(id: CategoryId): Category? {
        val history = eventStore.load(streamId(id)).map { it as CategoryEvent }
        if (history.isEmpty()) return null
        return Category.rebuild(history)
    }

    override suspend fun save(aggregate: Category) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: CategoryId): String = "category-${id.value}"
}
