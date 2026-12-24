package com.budgetbuddy.budgeting.application.command

import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.UserId

data class CreateSavingsGoalCommand(
    val savingsGoalId: SavingsGoalId,
    val userId: UserId,
    val details: SavingsGoalDetails,
) : BudgetingCommand<SavingsGoalError>

data class ChangeSavingsGoalCommand(
    val savingsGoalId: SavingsGoalId,
    val userId: UserId,
    val details: SavingsGoalDetails,
) : BudgetingCommand<SavingsGoalError>

data class DeleteSavingsGoalCommand(
    val savingsGoalId: SavingsGoalId,
    val userId: UserId,
) : BudgetingCommand<SavingsGoalError>
