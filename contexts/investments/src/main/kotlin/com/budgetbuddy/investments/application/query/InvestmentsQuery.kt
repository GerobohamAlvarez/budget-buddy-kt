package com.budgetbuddy.investments.application.query

import com.budgetbuddy.sharedkernel.application.Query

/** Every query of the investments context. Queries outside this hierarchy fail the completeness test. */
sealed interface InvestmentsQuery<R> : Query<R>
