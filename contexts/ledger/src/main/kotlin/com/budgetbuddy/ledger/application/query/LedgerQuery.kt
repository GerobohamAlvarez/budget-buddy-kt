package com.budgetbuddy.ledger.application.query

import com.budgetbuddy.sharedkernel.application.Query

/** Every query of the ledger context. Queries outside this hierarchy fail the completeness test. */
sealed interface LedgerQuery<R> : Query<R>
