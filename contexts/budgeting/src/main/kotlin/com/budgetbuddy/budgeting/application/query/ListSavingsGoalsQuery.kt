package com.budgetbuddy.budgeting.application.query

import com.budgetbuddy.budgeting.application.port.SavingsGoalRecord
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.UserId

/** The one with the nearest day first. The [balances] of the accounts belong to the ledger: who asks brings them. */
data class ListSavingsGoalsQuery(
    val userId: UserId,
    val balances: Map<AccountId, Long> = emptyMap(),
) : BudgetingQuery<List<SavingsGoalProgress>>

/**
 * How a goal goes. [savedMinor] is what there is now or, once completed, what there was that day. [monthlyMinor] is
 * what to save each month to be on time.
 */
data class SavingsGoalProgress(
    val goal: SavingsGoalRecord,
    val savedMinor: Long,
    val percentage: Int,
    val monthlyMinor: Long,
    val status: GoalStatus,
)

enum class GoalStatus {
    IN_PROGRESS,
    REACHED,
    OVERDUE,
    COMPLETED,
}
