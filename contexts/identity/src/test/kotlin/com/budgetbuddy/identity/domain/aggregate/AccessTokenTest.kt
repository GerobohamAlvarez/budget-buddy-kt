package com.budgetbuddy.identity.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenEvent
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.AccessTokenRevoked
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class AccessTokenTest : AggregateTest<AccessToken, AccessTokenEvent>(AccessToken::rebuild) {
    private val id = AccessTokenId("token")
    private val ana = UserId("ana")
    private val hash = TokenHash("hash")
    private val today = LocalDate.of(2026, 1, 1)
    private val issued = AccessTokenIssued(id, ana, "Claude", AccessScope.READ, hash, today)

    private fun issue(name: String) = AccessToken.issue(id, ana, name, AccessScope.READ, hash, today)

    @Test
    fun `needs a name`() {
        creating { issue(" Claude ").getOrElse { error("$it") } }.thenEvents(issued)
        for (name in listOf(" ", "x".repeat(81))) {
            assertEquals(Outcome.Failure(AccessTokenError.InvalidName), issue(name))
        }
    }

    @Test
    fun `is revoked once`() {
        val revoked = AccessTokenRevoked(id, ana)
        given(issued).`when` { it.revoke() }.thenEvents(revoked)
        given(issued, revoked).`when` { it.revoke() }.thenFailure(AccessTokenError.NotFound)
    }
}
