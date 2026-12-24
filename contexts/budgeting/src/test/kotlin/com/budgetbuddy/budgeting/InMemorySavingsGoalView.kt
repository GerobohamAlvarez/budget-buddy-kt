package com.budgetbuddy.budgeting

import com.budgetbuddy.budgeting.application.port.GoalCompletion
import com.budgetbuddy.budgeting.application.port.SavingsGoalRecord
import com.budgetbuddy.budgeting.application.port.SavingsGoalView
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.UserId

/** [SavingsGoalView] in memory, to test the context without a database. */
class InMemorySavingsGoalView : SavingsGoalView {
    private val goals = mutableMapOf<SavingsGoalId, Pair<UserId, SavingsGoalRecord>>()

    override suspend fun save(
        userId: UserId,
        goal: SavingsGoalRecord,
    ) {
        goals[goal.savingsGoalId] = userId to goal
    }

    override suspend fun complete(
        savingsGoalId: SavingsGoalId,
        completion: GoalCompletion?,
    ) {
        goals.computeIfPresent(savingsGoalId) { _, (user, goal) -> user to goal.copy(completion = completion) }
    }

    override suspend fun remove(savingsGoalId: SavingsGoalId) {
        goals -= savingsGoalId
    }

    override suspend fun clear() = goals.clear()

    override suspend fun goals(userId: UserId) =
        goals.values
            .filter { it.first == userId }
            .map { it.second }
            .sortedBy { it.details.dueOn }
}
