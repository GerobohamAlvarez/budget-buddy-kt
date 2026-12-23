package com.budgetbuddy.identity.application.query

import com.budgetbuddy.sharedkernel.domain.UserId

/** The user with this email and password, or null: it never says which of the two is wrong. */
class VerifyCredentialsQuery(
    val email: String,
    val password: String,
) : IdentityQuery<UserId?>
