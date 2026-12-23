package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.OccurrencesGenerated
import com.budgetbuddy.ledger.events.RecurrenceCreated
import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.RecurrenceEvent
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.RecurrenceStopped
import com.budgetbuddy.ledger.events.RecurrenceUpdated
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class RecurrenceTest : AggregateTest<Recurrence, RecurrenceEvent>(Recurrence::rebuild) {
    private val id = RecurrenceId("rent")
    private val ana = UserId("ana")
    private val today = LocalDate.of(2026, 1, 15)
    private val details =
        RecurrenceDetails(
            AccountId("bank"),
            CategoryId("home"),
            TransactionKind.EXPENSE,
            Money(75_000, Currency.EUR),
            "Rent",
            Frequency.MONTHLY,
            LocalDate.of(2025, 10, 31),
        )
    private val created = RecurrenceCreated(id, ana, details, today)

    private fun failure(details: RecurrenceDetails) = Recurrence.create(id, ana, details, today)

    @Test
    fun `needs a positive amount, a description and a period in order`() {
        creating { Recurrence.create(id, ana, details, today).getOrElse { error("$it") } }.thenEvents(created)
        assertEquals(
            Outcome.Failure(RecurrenceError.InvalidAmount),
            failure(details.copy(amount = Money(0, Currency.EUR))),
        )
        assertEquals(Outcome.Failure(RecurrenceError.InvalidDescription), failure(details.copy(description = " ")))
        assertEquals(
            Outcome.Failure(RecurrenceError.InvalidPeriod),
            failure(details.copy(endsOn = details.startsOn.minusDays(1))),
        )
    }

    @Test
    fun `generates each date once, from the day it was created`() {
        val march = LocalDate.of(2026, 3, 1)
        val january = LocalDate.of(2026, 1, 31)
        val february = LocalDate.of(2026, 2, 28)
        val recurrence = Recurrence.rebuild(listOf(created))
        assertEquals(emptyList(), recurrence.generateDue(today))
        assertEquals(listOf(january, february), recurrence.generateDue(march))
        assertEquals(emptyList(), recurrence.generateDue(march))
        assertEquals(listOf(OccurrencesGenerated(id, ana, february)), recurrence.pullEvents())
    }

    @Test
    fun `a stopped one generates and changes nothing`() {
        val stopped = RecurrenceStopped(id, ana)
        given(created).`when` { it.stop() }.thenEvents(stopped)
        given(created, stopped).`when` { it.stop() }.thenNoEvents()
        given(created, stopped).`when` { it.generateDue(today.plusYears(1)) }.thenNoEvents()
        given(created, stopped).`when` { it.update(details) }.thenFailure(RecurrenceError.Stopped)
    }

    @Test
    fun `updates its details`() {
        val weekly = details.copy(frequency = Frequency.WEEKLY)
        given(created).`when` { it.update(weekly) }.thenEvents(RecurrenceUpdated(id, ana, weekly))
        given(created).`when` { it.update(details) }.thenNoEvents()
        given(
            created,
        ).`when` { it.update(details.copy(description = "")) }.thenFailure(RecurrenceError.InvalidDescription)
        val moved = details.copy(categoryId = CategoryId("other"))
        given(created).`when` { it.reassign(moved.categoryId) }.thenEvents(RecurrenceUpdated(id, ana, moved))
    }
}
