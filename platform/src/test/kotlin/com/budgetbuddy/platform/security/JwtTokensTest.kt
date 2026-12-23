package com.budgetbuddy.platform.security

import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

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
    fun `a session is renewed while it is used, up to a month`() {
        var now = start
        var token = at(now).issue(UserId("ana"), "v1")
        while (now < start + Duration.ofDays(30)) {
            val valid = at(now).verifier.verify(token)
            assertEquals("ana" to "v1", valid.subject to valid.getClaim(JwtTokens.CREDENTIALS_CLAIM).asString())
            token = checkNotNull(at(now).renew(valid))
            now += Duration.ofMinutes(50)
        }
        assertNull(at(now).renew(at(now).verifier.verify(token)))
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
