package com.budgetbuddy.budgeting.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.budgeting.events.BudgetEvent
import com.budgetbuddy.budgeting.events.BudgetId
import com.budgetbuddy.budgeting.events.BudgetRemoved
import com.budgetbuddy.budgeting.events.BudgetSet
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class BudgetTest : AggregateTest<Budget, BudgetEvent>(Budget::rebuild) {
    private val ana = UserId("ana")
    private val food = CategoryId("food")
    private val id = BudgetId("food")
    private val january = LocalDate.of(2026, 1, 1)
    private val limit = Money(50_000, Currency.EUR)
    private val set = BudgetSet(id, ana, food, limit, january)

    @Test
    fun `applies from the first day of the month`() =
        creating { Budget.create(ana, food, limit, LocalDate.of(2026, 1, 20)).getOrElse { error("$it") } }
            .thenEvents(set)

    @Test
    fun `needs a positive limit`() {
        val zero = Money(0, Currency.EUR)
        assertEquals(Outcome.Failure(BudgetError.InvalidAmount), Budget.create(ana, food, zero, january))
        given(set).`when` { it.change(zero, january) }.thenFailure(BudgetError.InvalidAmount)
    }

    @Test
    fun `changes, is removed once and may be set again`() {
        val march = LocalDate.of(2026, 3, 9)
        val from = LocalDate.of(2026, 3, 1)
        val more = Money(60_000, Currency.EUR)
        val removed = BudgetRemoved(id, ana, food, from)
        given(set).`when` { it.change(more, march) }.thenEvents(BudgetSet(id, ana, food, more, from))
        given(set).`when` { it.change(limit, march) }.thenNoEvents()
        given(set).`when` { it.remove(march) }.thenEvents(removed)
        given(set, removed).`when` { it.remove(march) }.thenFailure(BudgetError.NotFound)
        given(set, removed).`when` { it.change(limit, march) }.thenEvents(set.copy(from = from))
    }
}
