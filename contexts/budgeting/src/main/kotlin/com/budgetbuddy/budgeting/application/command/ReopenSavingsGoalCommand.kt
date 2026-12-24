package com.budgetbuddy.budgeting.application.command

import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.UserId

/** Goes on with a goal that was completed. */
data class ReopenSavingsGoalCommand(
    val savingsGoalId: SavingsGoalId,
    val userId: UserId,
) : BudgetingCommand<SavingsGoalError>
