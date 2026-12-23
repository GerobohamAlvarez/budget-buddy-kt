package com.budgetbuddy.budgeting.domain.repository

import com.budgetbuddy.budgeting.domain.aggregate.Budget
import com.budgetbuddy.budgeting.events.BudgetId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Budget] aggregates. */
interface BudgetRepository : Repository<Budget, BudgetId>
