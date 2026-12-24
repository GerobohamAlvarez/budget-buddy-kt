package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.AccessTokenError
import com.budgetbuddy.sharedkernel.domain.UserId

/** Revokes every token of [userId]. It is no error if there is none. */
data class RevokeAllAccessTokensCommand(
    val userId: UserId,
) : IdentityCommand<AccessTokenError>
