package com.budgetbuddy.identity.application.query

import com.budgetbuddy.sharedkernel.domain.UserId

/** The users that have some token that is not revoked. */
data object UsersWithAccessTokensQuery : IdentityQuery<List<UserId>>
