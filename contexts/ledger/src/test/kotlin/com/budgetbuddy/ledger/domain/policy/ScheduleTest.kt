package com.budgetbuddy.ledger.domain.policy

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money

class ScheduleTest {
    private fun starting(
        date: String,
        frequency: Frequency,
        endsOn: String? = null,
    ) = RecurrenceDetails(
        AccountId("bank"),
        CategoryId("home"),
        TransactionKind.EXPENSE,
        Money(100, Currency.EUR),
        "Rent",
        frequency,
        LocalDate.parse(date),
        endsOn?.let(LocalDate::parse),
    )

    private fun dates(
        details: RecurrenceDetails,
        from: String,
        to: String,
    ) = Schedule.datesBetween(details, LocalDate.parse(from), LocalDate.parse(to)).map { it.toString() }

    @Test
    fun `monthly on the 31st falls on the last day of shorter months and then comes back`() =
        assertEquals(
            listOf("2026-01-31", "2026-02-28", "2026-03-31", "2026-04-30"),
            dates(starting("2025-12-31", Frequency.MONTHLY), "2026-01-01", "2026-04-30"),
        )

    @Test
    fun `monthly on the 30th does not skip February`() =
        assertEquals(
            listOf("2026-02-28", "2026-03-30"),
            dates(starting("2026-01-30", Frequency.MONTHLY), "2026-02-28", "2026-03-30"),
        )

    @Test
    fun `yearly on 29 February falls on the 28th of common years`() =
        assertEquals(
            listOf("2025-02-28", "2026-02-28", "2027-02-28", "2028-02-29"),
            dates(starting("2024-02-29", Frequency.YEARLY), "2025-01-01", "2028-12-31"),
        )

    @Test
    fun `weekly keeps the day of the week and respects the end`() =
        assertEquals(
            listOf("2026-01-05", "2026-01-12"),
            dates(starting("2025-12-29", Frequency.WEEKLY, "2026-01-18"), "2026-01-01", "2026-12-31"),
        )

    @Test
    fun `never before it starts, and no next date after it ends`() {
        val details = starting("2026-05-10", Frequency.MONTHLY, "2026-06-09")
        assertEquals(LocalDate.of(2026, 5, 10), Schedule.nextDate(details, LocalDate.of(2020, 1, 1)))
        assertNull(Schedule.nextDate(details, LocalDate.of(2026, 5, 11)))
    }
}
