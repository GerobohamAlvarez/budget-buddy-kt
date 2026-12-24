package com.budgetbuddy.budgeting.application.query

import com.budgetbuddy.budgeting.application.port.SavingsGoalRecord
import com.budgetbuddy.sharedkernel.domain.UserId

/** The one with the nearest day first. */
data class ListSavingsGoalsQuery(
    val userId: UserId,
) : BudgetingQuery<List<SavingsGoalRecord>>
