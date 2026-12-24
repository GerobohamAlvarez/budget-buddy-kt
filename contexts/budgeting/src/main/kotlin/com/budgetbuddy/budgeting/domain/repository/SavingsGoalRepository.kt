package com.budgetbuddy.budgeting.domain.repository

import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoal
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [SavingsGoal] aggregates. */
interface SavingsGoalRepository : Repository<SavingsGoal, SavingsGoalId>
