package com.budgetbuddy.app.http

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LoginThrottleTest {
    private var now = Instant.parse("2026-12-24T10:00:00Z")
    private val throttle =
        LoginThrottle(
            object : Clock() {
                override fun instant() = now

                override fun getZone(): ZoneId = ZoneOffset.UTC

                override fun withZone(zone: ZoneId) = this
            },
        )

    private fun fail(times: Int) = repeat(times) { assertNull(throttle.attempt("ana@example.com")) }

    @Test
    fun `waits longer after each wrong attempt, up to a limit`() {
        fail(LoginThrottle.FREE_ATTEMPTS)
        val waits =
            List(7) {
                val wait = assertNotNull(throttle.attempt(" ANA@example.com "))
                now += wait
                fail(1)
                wait.toMinutes()
            }
        assertEquals(listOf<Long>(1, 2, 4, 8, 15, 15, 15), waits)
    }

    @Test
    fun `other emails, a right password and time do not wait`() {
        fail(LoginThrottle.FREE_ATTEMPTS)
        assertNull(throttle.attempt("eva@example.com"))
        throttle.succeeded("ana@example.com")
        fail(LoginThrottle.FREE_ATTEMPTS)
        assertNotNull(throttle.attempt("ana@example.com"))
        now += Duration.ofHours(1)
        fail(LoginThrottle.FREE_ATTEMPTS)
    }
}
