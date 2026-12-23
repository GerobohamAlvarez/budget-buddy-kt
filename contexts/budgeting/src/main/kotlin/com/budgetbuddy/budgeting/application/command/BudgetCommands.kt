package com.budgetbuddy.budgeting.application.command

import com.budgetbuddy.budgeting.domain.aggregate.BudgetError
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** From this month on, until it changes. */
data class SetBudgetCommand(
    val userId: UserId,
    val categoryId: CategoryId,
    val limit: Money,
) : BudgetingCommand<BudgetError>

data class RemoveBudgetCommand(
    val userId: UserId,
    val categoryId: CategoryId,
) : BudgetingCommand<BudgetError>
