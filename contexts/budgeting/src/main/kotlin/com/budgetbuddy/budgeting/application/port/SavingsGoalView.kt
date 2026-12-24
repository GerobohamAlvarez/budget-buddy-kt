package com.budgetbuddy.budgeting.application.port

import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.UserId

data class SavingsGoalRecord(
    val savingsGoalId: SavingsGoalId,
    val details: SavingsGoalDetails,
)

/** Read model of the savings goals. */
interface SavingsGoalView {
    /** Adds the goal, or changes it if it is there. */
    suspend fun save(
        userId: UserId,
        goal: SavingsGoalRecord,
    )

    suspend fun remove(savingsGoalId: SavingsGoalId)

    suspend fun clear()

    /** The one with the nearest day first. */
    suspend fun goals(userId: UserId): List<SavingsGoalRecord>
}
