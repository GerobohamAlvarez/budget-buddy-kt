package com.budgetbuddy.reporting.application.handler

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.reporting.InMemoryReportView
import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.query.GetMoneyHabitsQuery
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.QueryHandlerTest

/** Tests of [GetMoneyHabitsHandler]. */
class GetMoneyHabitsHandlerTest : QueryHandlerTest() {
    private val view = InMemoryReportView()
    private val handler = GetMoneyHabitsHandler(view, clock)
    private val ana = UserId("ana")
    private val food = CategoryId("food")
    private val current = YearMonth.now(clock)

    private suspend fun add(
        kind: TransactionKind,
        amountMinor: Long,
        date: LocalDate,
    ) = view.add(ana, TransactionDetails(AccountId("bank"), food, kind, Money(amountMinor, Currency.EUR), date, ""), 1)

    @Test
    fun `averages the closed months, also those without anything`() =
        test {
            add(TransactionKind.EXPENSE, 90_000, current.minusMonths(3).atDay(5))
            add(TransactionKind.EXPENSE, 30_000, current.minusMonths(1).atDay(5))
            add(TransactionKind.INCOME, 300_000, current.minusMonths(1).atDay(1))
            add(TransactionKind.EXPENSE, 999_999, current.atDay(1))
            val habits = handler.handle(GetMoneyHabitsQuery(ana, 100_000))!!
            assertEquals(current.minusMonths(3) to current.minusMonths(1), habits.from to habits.to)
            assertEquals(100_000L to 40_000L, habits.incomeMinor to habits.expenseMinor)
            assertEquals(listOf(CategoryTotal(food, 40_000)), habits.spending)
            assertEquals(current.minusMonths(3), habits.dearest.month)
            assertEquals(25, habits.cushionTenths)
        }

    @Test
    fun `uses the current month if there is no other, and nothing without transactions`() =
        test {
            assertNull(handler.handle(GetMoneyHabitsQuery(ana, 100_000)))
            add(TransactionKind.INCOME, 5_000, current.atDay(1))
            val habits = handler.handle(GetMoneyHabitsQuery(ana, 100_000))!!
            assertEquals(5_000, habits.incomeMinor)
            assertNull(habits.cushionTenths)
        }
}
