package com.budgetbuddy.budgeting.application.command

import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** Closes a goal with what is [saved] now, that may be the balance of an account. */
data class CompleteSavingsGoalCommand(
    val savingsGoalId: SavingsGoalId,
    val userId: UserId,
    val saved: Money,
) : BudgetingCommand<SavingsGoalError>
