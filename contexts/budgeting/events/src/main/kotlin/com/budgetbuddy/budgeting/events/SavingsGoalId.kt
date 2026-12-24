package com.budgetbuddy.budgeting.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `SavingsGoal`. `SavingsGoalId()` creates a new one; `SavingsGoalId(value)` restores a stored one. */
class SavingsGoalId(
    value: String = Identity.generate(),
) : Identity(value)
