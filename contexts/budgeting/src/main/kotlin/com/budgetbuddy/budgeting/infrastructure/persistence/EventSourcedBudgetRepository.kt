package com.budgetbuddy.budgeting.infrastructure.persistence

import com.budgetbuddy.budgeting.domain.aggregate.Budget
import com.budgetbuddy.budgeting.domain.repository.BudgetRepository
import com.budgetbuddy.budgeting.events.BudgetEvent
import com.budgetbuddy.budgeting.events.BudgetId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [BudgetRepository] backed by an [EventStore]. Each budget is stored as the stream `budget-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedBudgetRepository(
    private val eventStore: EventStore,
) : BudgetRepository {
    override suspend fun load(id: BudgetId): Budget? {
        val history = eventStore.load(streamId(id)).map { it as BudgetEvent }
        if (history.isEmpty()) return null
        return Budget.rebuild(history)
    }

    override suspend fun save(aggregate: Budget) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: BudgetId): String = "budget-${id.value}"
}
