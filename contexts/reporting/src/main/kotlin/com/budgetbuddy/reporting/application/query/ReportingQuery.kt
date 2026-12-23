package com.budgetbuddy.reporting.application.query

import com.budgetbuddy.sharedkernel.application.Query

/** Every query of the reporting context. Queries outside this hierarchy fail the completeness test. */
sealed interface ReportingQuery<R> : Query<R>
