package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.command.RevokeAllAccessTokensCommand
import com.budgetbuddy.identity.application.port.AccessTokenView
import com.budgetbuddy.identity.domain.aggregate.AccessTokenError
import com.budgetbuddy.identity.domain.repository.AccessTokenRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

/** Handles [RevokeAllAccessTokensCommand] on the tokens of the user that are not revoked. */
class RevokeAllAccessTokensHandler(
    private val accessTokenRepository: AccessTokenRepository,
    private val view: AccessTokenView,
) : CommandHandler<RevokeAllAccessTokensCommand, AccessTokenError> {
    override val commandType = RevokeAllAccessTokensCommand::class

    override suspend fun handle(command: RevokeAllAccessTokensCommand): Outcome<AccessTokenError, Unit> {
        view.of(command.userId).mapNotNull { accessTokenRepository.load(it.tokenId) }.forEach { token ->
            val outcome = token.revoke().map { accessTokenRepository.save(token) }
            if (outcome is Outcome.Failure) return outcome
        }
        return Outcome.Success(Unit)
    }
}
