package com.budgetbuddy.budgeting.application.query

import com.budgetbuddy.sharedkernel.application.Query

/** Every query of the budgeting context. Queries outside this hierarchy fail the completeness test. */
sealed interface BudgetingQuery<R> : Query<R>
