package com.budgetbuddy.budgeting.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Budget`. `BudgetId()` creates a new one; `BudgetId(value)` restores a stored one. */
class BudgetId(
    value: String = Identity.generate(),
) : Identity(value)
