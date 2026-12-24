package com.budgetbuddy.identity.application.handler

import java.time.Clock
import java.time.LocalDate

import com.budgetbuddy.identity.application.command.IssueAccessTokenCommand
import com.budgetbuddy.identity.application.command.RevokeAccessTokenCommand
import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.identity.application.port.AccessTokenView
import com.budgetbuddy.identity.application.query.ListAccessTokensQuery
import com.budgetbuddy.identity.application.query.VerifyAccessTokenQuery
import com.budgetbuddy.identity.domain.aggregate.AccessToken
import com.budgetbuddy.identity.domain.aggregate.AccessTokenError
import com.budgetbuddy.identity.domain.repository.AccessTokenRepository
import com.budgetbuddy.identity.events.AccessTokenEvent
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.AccessTokenRevoked
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class IssueAccessTokenHandler(
    private val tokens: AccessTokenRepository,
    private val clock: Clock,
) : CommandHandler<IssueAccessTokenCommand, AccessTokenError> {
    override val commandType = IssueAccessTokenCommand::class

    override suspend fun handle(command: IssueAccessTokenCommand): Outcome<AccessTokenError, Unit> {
        if (tokens.load(command.tokenId) != null) return Outcome.Failure(AccessTokenError.AlreadyExists)
        return AccessToken
            .issue(
                command.tokenId,
                command.userId,
                command.name,
                command.scope,
                command.hash,
                LocalDate.now(clock),
            ).map { tokens.save(it) }
    }
}

class RevokeAccessTokenHandler(
    private val tokens: AccessTokenRepository,
) : CommandHandler<RevokeAccessTokenCommand, AccessTokenError> {
    override val commandType = RevokeAccessTokenCommand::class

    override suspend fun handle(command: RevokeAccessTokenCommand): Outcome<AccessTokenError, Unit> {
        val token =
            tokens.load(command.tokenId)?.takeIf { it.userId == command.userId }
                ?: return Outcome.Failure(AccessTokenError.NotFound)
        return token.revoke().map { tokens.save(token) }
    }
}

class AccessTokenProjectionHandler(
    private val view: AccessTokenView,
) : Projection<AccessTokenEvent> {
    override val name = "identity.access-tokens"
    override val eventType = AccessTokenEvent::class

    override suspend fun reset() = view.clear()

    override suspend fun handle(event: AccessTokenEvent) {
        when (event) {
            is AccessTokenIssued -> view.add(event)
            is AccessTokenRevoked -> view.remove(event.accessTokenId)
        }
    }
}

class ListAccessTokensHandler(
    private val view: AccessTokenView,
) : QueryHandler<ListAccessTokensQuery, List<AccessTokenRecord>> {
    override val queryType = ListAccessTokensQuery::class

    override suspend fun handle(query: ListAccessTokensQuery) = view.of(query.userId)
}

class VerifyAccessTokenHandler(
    private val view: AccessTokenView,
    private val clock: Clock,
) : QueryHandler<VerifyAccessTokenQuery, AccessTokenRecord?> {
    override val queryType = VerifyAccessTokenQuery::class

    override suspend fun handle(query: VerifyAccessTokenQuery) =
        view.findByHash(query.hash)?.takeIf { LocalDate.now(clock) < it.expiresOn }
}
