package com.budgetbuddy.ledger.application.handler

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.InMemoryLedgerView
import com.budgetbuddy.ledger.application.query.ListSpendingToReviewQuery
import com.budgetbuddy.ledger.application.query.ReviewReason
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Color
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.QueryHandlerTest

/** Tests of [ListSpendingToReviewHandler]. */
class ListSpendingToReviewHandlerTest : QueryHandlerTest() {
    private val view = InMemoryLedgerView()
    private val handler = ListSpendingToReviewHandler(view, clock)
    private val ana = UserId("ana")
    private val bank = AccountId("bank")
    private val home = CategoryId("home")
    private val today = LocalDate.now(clock)

    private suspend fun setUp() {
        val nothing = Money(0, Currency.EUR)
        view.apply(AccountOpened(bank, ana, "Bank", AccountType.BANK, nothing, today.minusYears(2)))
        view.apply(CategoryCreated(home, ana, "Home", TransactionKind.EXPENSE, Color("#000000")))
    }

    private suspend fun spend(
        amountMinor: Long,
        date: LocalDate,
        description: String,
        userId: UserId = ana,
        splitFrom: TransactionId? = null,
    ) = TransactionId().also {
        val amount = Money(amountMinor, Currency.EUR)
        val details = TransactionDetails(bank, home, TransactionKind.EXPENSE, amount, date, description)
        view.apply(TransactionRecorded(it, userId, details, splitFrom = splitFrom))
    }

    private suspend fun found() =
        handler.handle(ListSpendingToReviewQuery(ana)).items.map { Triple(it.reason, it.description, it.yearlyMinor) }

    @Test
    fun `finds what repeats every month, whatever the bank adds to its name`() =
        test {
            setUp()
            (0L..3L).forEach { spend(1_299, today.minusMonths(it), "COMPRA TARJ 48$it NETFLIX.COM") }
            // Once a week, or not lately, is not a subscription.
            (0L..12L).forEach { spend(5_000 + it, today.minusWeeks(it), "Mercadona") }
            (4L..8L).forEach { spend(3_000, today.minusMonths(it), "Old gym") }
            spend(1_299, today, "NETFLIX.COM", UserId("eva"))
            assertEquals(listOf(Triple(ReviewReason.REPEATED, "COMPRA TARJ 480 NETFLIX.COM", 15_588L)), found())
            assertEquals(1_299, handler.handle(ListSpendingToReviewQuery(ana)).repeatedMonthlyMinor)
        }

    @Test
    fun `a price that goes up is not a bill that changes every month`() =
        test {
            setUp()
            listOf(1_499L, 1_499, 1_299, 1_299).forEachIndexed { months, amount ->
                spend(amount, today.minusMonths(months.toLong()), "Spotify")
            }
            listOf(6_000L, 5_500, 5_800, 5_100).forEachIndexed { months, amount ->
                spend(amount, today.minusMonths(months.toLong()), "Electricity")
            }
            val items = handler.handle(ListSpendingToReviewQuery(ana)).items
            assertEquals(listOf(ReviewReason.REPEATED, ReviewReason.PRICE_RISE), items.map { it.reason })
            assertEquals(1_299, items.last().previousMinor)
        }

    @Test
    fun `finds fees and possible duplicates, but not the parts of a purchase`() =
        test {
            setUp()
            spend(500, today.minusMonths(5), "Comisión mantenimiento")
            spend(700, today.minusMonths(1), "Comisión mantenimiento")
            spend(4_500, today.minusDays(3), "Restaurante 123")
            spend(4_500, today.minusDays(2), "Restaurante 456")
            val first = spend(2_000, today.minusDays(9), "Ikea")
            spend(2_000, today.minusDays(9), "Ikea", splitFrom = first)
            assertEquals(
                listOf(
                    Triple(ReviewReason.DUPLICATED, "Restaurante 456", 4_500L),
                    Triple(ReviewReason.FEE, "Comisión mantenimiento", 1_200L),
                ),
                found(),
            )
        }
}
