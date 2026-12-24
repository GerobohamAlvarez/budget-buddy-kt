package com.budgetbuddy.identity.application.query

import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.UserId

data class ListAccessTokensQuery(
    val userId: UserId,
) : IdentityQuery<List<AccessTokenRecord>>

/** The token with this hash, or null if there is none, it was revoked or it expired. */
data class VerifyAccessTokenQuery(
    val hash: TokenHash,
) : IdentityQuery<AccessTokenRecord?>

/** Changes with the password. Sessions carry it, so a new password ends the old ones. Null if the user does not exist. */
data class GetCredentialsVersionQuery(
    val userId: UserId,
) : IdentityQuery<String?>
