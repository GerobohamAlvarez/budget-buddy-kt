package com.budgetbuddy.identity.application.query

import com.budgetbuddy.sharedkernel.application.Query

/** Every query of the identity context. Queries outside this hierarchy fail the completeness test. */
sealed interface IdentityQuery<R> : Query<R>
