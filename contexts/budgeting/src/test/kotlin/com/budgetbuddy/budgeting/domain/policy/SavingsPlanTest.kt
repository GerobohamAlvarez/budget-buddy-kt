package com.budgetbuddy.budgeting.domain.policy

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

class SavingsPlanTest {
    private val today = LocalDate.of(2026, 1, 31)

    private fun plan(
        saved: Long,
        dueOn: LocalDate = LocalDate.of(2026, 4, 1),
    ) = SavingsPlan(1_000, saved, dueOn, today)

    @Test
    fun `divides what is left between the months, rounding up`() {
        assertEquals(334, plan(0).monthlyMinor)
        assertEquals(300, plan(100).monthlyMinor)
        assertEquals(1_000, plan(0, today).monthlyMinor)
        assertEquals(SavingsStatus.IN_PROGRESS, plan(0, today).status)
    }

    @Test
    fun `nothing to save each month when it is reached or its day has passed`() {
        val reached = plan(1_200)
        assertEquals(listOf(0L, 0L, 100L), reached.run { listOf(leftMinor, monthlyMinor, percentage.toLong()) })
        assertEquals(SavingsStatus.REACHED, reached.status)
        val overdue = plan(999, today.minusDays(1))
        assertEquals(listOf(1L, 0L, 99L), overdue.run { listOf(leftMinor, monthlyMinor, percentage.toLong()) })
        assertEquals(SavingsStatus.OVERDUE, overdue.status)
        assertEquals(0, plan(-50).percentage)
    }
}
