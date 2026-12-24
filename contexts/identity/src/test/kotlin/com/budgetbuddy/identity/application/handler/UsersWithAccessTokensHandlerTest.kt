package com.budgetbuddy.identity.application.handler

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.InMemoryAccessTokenView
import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.identity.application.query.UsersWithAccessTokensQuery
import com.budgetbuddy.identity.application.query.VerifyAccessTokenQuery
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.QueryHandlerTest

/** Tests of [UsersWithAccessTokensHandler] and of when [VerifyAccessTokenHandler] stops taking a token. */
class UsersWithAccessTokensHandlerTest : QueryHandlerTest() {
    private val view = InMemoryAccessTokenView()
    private val issuedOn = LocalDate.of(2026, 1, 1)

    private suspend fun issue(
        id: String,
        user: String,
    ) = view.add(
        AccessTokenIssued(AccessTokenId(id), UserId(user), "Claude", AccessScope.READ, TokenHash(id), issuedOn),
    )

    @Test
    fun `returns each user with tokens once`() =
        test {
            val handler = UsersWithAccessTokensHandler(view)
            assertEquals(emptyList(), handler.handle(UsersWithAccessTokensQuery))
            issue("a", "ana")
            issue("b", "ana")
            issue("e", "eva")
            assertEquals(setOf("ana", "eva"), handler.handle(UsersWithAccessTokensQuery).map { it.value }.toSet())
            assertEquals(2, handler.handle(UsersWithAccessTokensQuery).size)
        }

    @Test
    fun `a token works until the day it expires`() =
        test {
            issue("a", "ana")

            suspend fun worksOn(day: LocalDate): Boolean {
                val clock = Clock.fixed(day.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
                return VerifyAccessTokenHandler(view, clock).handle(VerifyAccessTokenQuery(TokenHash("a"))) != null
            }
            val expiresOn = issuedOn.plusDays(AccessTokenRecord.VALID_DAYS)
            assertEquals(listOf(true, false), listOf(worksOn(expiresOn.minusDays(1)), worksOn(expiresOn)))
        }
}
