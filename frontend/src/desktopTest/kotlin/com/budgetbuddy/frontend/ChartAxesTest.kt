package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.ui.amountTicks
import com.budgetbuddy.frontend.ui.monthsAfter
import com.budgetbuddy.frontend.ui.timeMarks

class ChartAxesTest {
    private val year = listOf("2025-11", "2025-12") + monthsAfter("2025-12", 11)

    private fun marks(
        dates: List<String>,
        apart: Int,
    ) = timeMarks(dates, Formats()) { one, next -> next - one >= apart }.map { it.text }

    @Test
    fun `the amounts are round and go around every value`() {
        assertEquals(listOf(0L, 50_000, 100_000, 150_000), amountTicks(0, 134_000))
        assertEquals(listOf(-10_000L, 0, 10_000, 20_000, 30_000), amountTicks(-5_000, 30_000))
        assertEquals(listOf(123_400L, 123_500), amountTicks(123_450, 123_450))
        assertEquals(listOf(0L, 100), amountTicks(0, 0))
    }

    @Test
    fun `each month is named, and January by its year`() {
        assertEquals(
            listOf("nov", "dic", "2026", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov"),
            marks(year, 1),
        )
        assertEquals(listOf("2026", "abr", "jul", "oct"), marks(year, 3))
        assertEquals(listOf("2026", "2027", "2028"), marks(listOf("2025-12") + monthsAfter("2025-12", 30), 8))
    }

    @Test
    fun `the days of a month are named by some of them`() {
        val days = (1..20).map { "2026-12-${it.toString().padStart(2, '0')}" }
        assertEquals(listOf("1 dic", "6 dic", "11 dic", "16 dic"), marks(days, 5))
    }
}
