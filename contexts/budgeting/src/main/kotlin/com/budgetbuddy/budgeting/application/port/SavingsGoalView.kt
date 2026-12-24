package com.budgetbuddy.budgeting.application.port

import java.time.LocalDate

import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

data class SavingsGoalRecord(
    val savingsGoalId: SavingsGoalId,
    val details: SavingsGoalDetails,
    val completion: GoalCompletion? = null,
)

/** When a goal was completed, and what was saved then. */
data class GoalCompletion(
    val completedOn: LocalDate,
    val saved: Money,
)

/** Read model of the savings goals. */
interface SavingsGoalView {
    /** Adds the goal, or changes it if it is there. */
    suspend fun save(
        userId: UserId,
        goal: SavingsGoalRecord,
    )

    /** Marks the goal as completed; without a [completion], it goes on. */
    suspend fun complete(
        savingsGoalId: SavingsGoalId,
        completion: GoalCompletion?,
    )

    suspend fun remove(savingsGoalId: SavingsGoalId)

    suspend fun clear()

    /** The one with the nearest day first. */
    suspend fun goals(userId: UserId): List<SavingsGoalRecord>
}
