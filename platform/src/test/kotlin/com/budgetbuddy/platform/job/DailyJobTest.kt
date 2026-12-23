package com.budgetbuddy.platform.job

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

import org.junit.jupiter.api.Test

class DailyJobTest {
    private var now = Instant.parse("2026-01-01T10:00:00Z")
    private val clock =
        object : Clock() {
            override fun instant() = now

            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId) = this
        }

    @Test
    fun `runs at start, once a day, and tries again after a failure`() =
        runTest {
            var runs = 0
            var fails = true
            val job =
                DailyJob("test", clock, Duration.ofMinutes(1)) {
                    runs++
                    check(!fails) { "expected in this test" }
                }.start(backgroundScope)
            advanceTimeBy(1)
            assertEquals(1, runs)
            fails = false
            advanceTimeBy(60_000)
            assertEquals(2, runs)
            advanceTimeBy(600_000)
            assertEquals(2, runs)
            now += Duration.ofDays(1)
            advanceTimeBy(60_000)
            assertEquals(3, runs)
            job.cancel()
        }
}
