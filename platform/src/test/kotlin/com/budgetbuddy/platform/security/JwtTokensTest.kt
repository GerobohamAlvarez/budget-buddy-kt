package com.budgetbuddy.platform.security

import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

import com.auth0.jwt.exceptions.JWTVerificationException
import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.FixedClock

class JwtTokensTest {
    private val start = Instant.parse("2026-01-01T00:00:00Z")
    private val secret = "a".repeat(32)

    private fun at(instant: Instant) = JwtTokens(secret, FixedClock(instant))

    @Test
    fun `token carries the user until it expires`() {
        val token = at(start).issue(UserId("ana"), "v1")
        assertEquals("ana", at(start + Duration.ofMinutes(59)).verifier.verify(token).subject)
        assertFailsWith<JWTVerificationException> { at(start + Duration.ofMinutes(61)).verifier.verify(token) }
    }

    @Test
    fun `rejects a token signed with another secret`() {
        val token = JwtTokens("b".repeat(32), FixedClock(start)).issue(UserId("ana"), "v1")
        assertFailsWith<JWTVerificationException> { at(start).verifier.verify(token) }
    }

    @Test
    fun `rejects a short secret`() {
        assertFailsWith<IllegalArgumentException> { JwtTokens("short", FixedClock(start)) }
    }
}
