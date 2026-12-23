package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.AccessTokenError
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.UserId

/** The caller creates the token, shows it once and only gives its [hash]. */
data class IssueAccessTokenCommand(
    val tokenId: AccessTokenId,
    val userId: UserId,
    val name: String,
    val scope: AccessScope,
    val hash: TokenHash,
) : IdentityCommand<AccessTokenError>

data class RevokeAccessTokenCommand(
    val tokenId: AccessTokenId,
    val userId: UserId,
) : IdentityCommand<AccessTokenError>
