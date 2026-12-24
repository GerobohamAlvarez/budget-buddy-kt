package com.budgetbuddy.identity.application.handler

import java.time.LocalDate

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.InMemoryAccessTokenView
import com.budgetbuddy.identity.application.command.RevokeAllAccessTokensCommand
import com.budgetbuddy.identity.domain.aggregate.AccessToken
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.AccessTokenRevoked
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.identity.infrastructure.persistence.EventSourcedAccessTokenRepository
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.CommandHandlerTest

/** Tests of [RevokeAllAccessTokensHandler] on the in-memory event store. */
class RevokeAllAccessTokensHandlerTest : CommandHandlerTest() {
    private val repository = EventSourcedAccessTokenRepository(eventStore)
    private val view = InMemoryAccessTokenView()
    private val handler = RevokeAllAccessTokensHandler(repository, view)
    private val today = LocalDate.of(2026, 1, 1)

    private suspend fun issue(
        id: String,
        user: String,
    ): AccessTokenIssued {
        val event =
            AccessTokenIssued(AccessTokenId(id), UserId(user), "Claude", AccessScope.READ, TokenHash(id), today)
        repository.save(
            AccessToken
                .issue(event.accessTokenId, event.userId, event.name, event.scope, event.hash, today)
                .getOrElse { error("$it") },
        )
        view.add(event)
        return event
    }

    @Test
    fun `revokes the tokens of the user and no others`() =
        test {
            val ana = UserId("ana")
            val issued = listOf(issue("a", "ana"), issue("e", "eva"), issue("b", "ana"))
            assertSuccess(handler.handle(RevokeAllAccessTokensCommand(ana)))
            assertPublishedExactly(
                *issued.toTypedArray(),
                AccessTokenRevoked(AccessTokenId("b"), ana),
                AccessTokenRevoked(AccessTokenId("a"), ana),
            )
        }

    @Test
    fun `having none is no error`() =
        test {
            assertSuccess(handler.handle(RevokeAllAccessTokensCommand(UserId("ana"))))
            assertNothingPublished()
        }
}
