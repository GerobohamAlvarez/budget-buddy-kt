package com.budgetbuddy.budgeting.domain.aggregate

/** Business errors of [Budget]. */
sealed interface BudgetError {
    /** The category has no budget now. */
    data object NotFound : BudgetError

    data object CategoryNotFound : BudgetError

    /** Only expense categories have a budget. */
    data object NotAnExpense : BudgetError

    data object InvalidAmount : BudgetError
}
