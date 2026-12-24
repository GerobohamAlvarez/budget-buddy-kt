package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

import io.ktor.http.formUrlEncode
import io.ktor.http.parseQueryString

import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.i18n.daysBetween
import com.budgetbuddy.frontend.i18n.monthsIn
import com.budgetbuddy.frontend.i18n.plusDays

class PeriodTest {
    private val today = "2026-12-23"

    private fun Period.days() = from(today) to to(today)

    @Test
    fun `each period has its days and those it is compared with`() {
        val expected =
            listOf(
                Triple(Period.Month("2026-11"), "2026-11-01" to "2026-11-30", "2026-10-01" to "2026-10-31"),
                Triple(Period.Month("2026-12"), "2026-12-01" to "2026-12-31", "2026-11-01" to "2026-11-23"),
                Triple(Period.YearToDate, "2026-01-01" to today, "2025-01-01" to "2025-12-23"),
                Triple(Period.LastYear, "2026-01-01" to today, "2025-01-01" to "2025-12-23"),
                Triple(Period.yearOf(2025), "2025-01-01" to "2025-12-31", "2024-01-01" to "2024-12-31"),
                Triple(Period.yearOf(2026), "2026-01-01" to "2026-12-31", "2025-01-01" to "2025-12-23"),
                Triple(
                    Period.Between("2024-02-01", "2024-03-31"),
                    "2024-02-01" to "2024-03-31",
                    "2023-12-01" to "2024-01-31",
                ),
                Triple(
                    Period.Between("2024-03-10", "2024-03-19"),
                    "2024-03-10" to "2024-03-19",
                    "2024-02-29" to "2024-03-09",
                ),
                Triple(Period.All, null to today, null),
                Triple(Period.Between("2027-01-01", "2027-01-31"), "2027-01-01" to "2027-01-31", null),
            )
        expected.forEach { (period, days, against) ->
            assertEquals(days, period.days(), "$period")
            assertEquals(against, period.against(today), "$period")
        }
        assertEquals("2023-03-01" to "2024-02-29", Period.LastYear.against("2025-02-28"))
    }

    @Test
    fun `a period goes in the address and comes back`() {
        val periods =
            listOf(
                Period.Month("2024-01"),
                Period.YearToDate,
                Period.LastYear,
                Period.All,
                Period.Between("2024-01-05", today),
            )
        periods.forEach { assertEquals(it, Period.of(parseQueryString(it.parameters().formUrlEncode()), today)) }
        listOf(
            "",
            "month=2026-13",
            "month=x",
            "period=x",
            "from=2024-01-01",
            "from=2024-02-30&to=2024-03-01",
            "from=2024-02-02&to=2024-02-01",
        ).forEach { assertEquals(Period.Month("2026-12"), Period.of(parseQueryString(it), today), it) }
    }

    @Test
    fun `only months and years have one before and one after`() {
        assertEquals(Period.Month("2025-12"), Period.Month("2026-01").step(-1))
        assertEquals(Period.yearOf(2025), Period.yearOf(2024).step(1))
        assertNull(Period.YearToDate.step(1))
        assertNull(Period.Between("2024-01-01", "2024-02-01").step(1))
    }

    @Test
    fun `days are counted over months and leap years`() {
        assertEquals(24.0, monthsIn("2024-01-01", "2025-12-31"))
        assertEquals(1.5, monthsIn("2024-04-16", "2024-05-31"))
        assertEquals(366, daysBetween("2024-01-01", "2025-01-01"))
        assertEquals(-1, daysBetween("2024-03-01", "2024-02-29"))
        assertEquals("2024-02-29", plusDays("2025-03-01", -366))
        assertEquals("2025-01-01", plusDays("2024-12-31", 1))
    }
}
