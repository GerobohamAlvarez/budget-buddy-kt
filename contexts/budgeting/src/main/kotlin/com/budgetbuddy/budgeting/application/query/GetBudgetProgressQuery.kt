package com.budgetbuddy.budgeting.application.query

import java.time.YearMonth

import com.budgetbuddy.budgeting.application.port.BudgetProgress
import com.budgetbuddy.sharedkernel.domain.UserId

/** The budgets that apply in [month], with what was spent. */
data class GetBudgetProgressQuery(
    val userId: UserId,
    val month: YearMonth,
) : BudgetingQuery<List<BudgetProgress>>
