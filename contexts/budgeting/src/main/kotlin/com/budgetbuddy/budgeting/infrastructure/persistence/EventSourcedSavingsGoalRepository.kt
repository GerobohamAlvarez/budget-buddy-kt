package com.budgetbuddy.budgeting.infrastructure.persistence

import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoal
import com.budgetbuddy.budgeting.domain.repository.SavingsGoalRepository
import com.budgetbuddy.budgeting.events.SavingsGoalEvent
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [SavingsGoalRepository] backed by an [EventStore]. Each savings goal is stored as the stream `savings-goal-<id>`.
 * Publishing saved events is the event store's job, not this repository's.
 */
class EventSourcedSavingsGoalRepository(
    private val eventStore: EventStore,
) : SavingsGoalRepository {
    override suspend fun load(id: SavingsGoalId): SavingsGoal? {
        val history = eventStore.load(streamId(id)).map { it as SavingsGoalEvent }
        if (history.isEmpty()) return null
        return SavingsGoal.rebuild(history)
    }

    override suspend fun save(aggregate: SavingsGoal) {
        val expectedVersion = aggregate.version
        val events = aggregate.pullEvents()
        if (events.isEmpty()) return
        eventStore.append(streamId(aggregate.id), expectedVersion, events)
    }

    private fun streamId(id: SavingsGoalId): String = "savings-goal-${id.value}"
}
