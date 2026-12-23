package com.budgetbuddy.ledger

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.application.command.ChangeCategoryColorCommand
import com.budgetbuddy.ledger.application.command.CreateCategoryCommand
import com.budgetbuddy.ledger.application.command.DeleteTransactionCommand
import com.budgetbuddy.ledger.application.command.LedgerCommand
import com.budgetbuddy.ledger.application.command.OpenAccountCommand
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.RenameAccountCommand
import com.budgetbuddy.ledger.application.command.RenameCategoryCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.application.port.TransactionFilter
import com.budgetbuddy.ledger.application.query.LedgerQuery
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListTransactionsQuery
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.module.LedgerModule
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.ContextTest

/** Tests of the whole ledger context: the real module on in-memory infrastructure. */
class LedgerContextTest :
    ContextTest<LedgerModule>(
        commands = LedgerCommand::class,
        queries = LedgerQuery::class,
        module = { infra -> LedgerModule(infra.eventStore, infra.clock, InMemoryLedgerView()) },
    ) {
    private val ana = UserId("ana")
    private val eva = UserId("eva")
    private val bank = AccountId("bank")
    private val food = CategoryId("food")
    private val salary = CategoryId("salary")
    private val today = LocalDate.of(2026, 1, 15)

    private suspend fun setUp() {
        assertSuccess(dispatch(openAccount(bank)))
        assertSuccess(dispatch(createCategory(food, "Food")))
        assertSuccess(dispatch(createCategory(salary, "Salary", TransactionKind.INCOME)))
    }

    private fun openAccount(
        id: AccountId,
        user: UserId = ana,
    ) = OpenAccountCommand(id, user, "Bank", AccountType.BANK, Money(10_000, Currency.EUR), today)

    private fun createCategory(
        id: CategoryId,
        name: String,
        kind: TransactionKind = TransactionKind.EXPENSE,
        user: UserId = ana,
    ) = CreateCategoryCommand(id, user, name, kind, "#1F5AA6")

    private fun data(
        category: CategoryId,
        minor: Long,
        date: LocalDate = today,
    ) = TransactionData(bank, category, Money(minor, Currency.EUR), date, "Something")

    private suspend fun balance() = ask(ListAccountsQuery(ana)).single().balanceMinor

    @Test
    fun `the balance follows every change of the transactions`() =
        test {
            setUp()
            val lunch = TransactionId("lunch")
            assertSuccess(dispatch(RecordTransactionCommand(lunch, ana, data(food, 1_000))))
            assertSuccess(dispatch(RecordTransactionCommand(TransactionId("pay"), ana, data(salary, 5_000))))
            assertEquals(14_000, balance())
            assertSuccess(dispatch(UpdateTransactionCommand(lunch, ana, data(food, 3_000))))
            assertEquals(12_000, balance())
            assertSuccess(dispatch(DeleteTransactionCommand(lunch, ana)))
            assertEquals(15_000, balance())
        }

    @Test
    fun `lists by month, newest first`() =
        test {
            setUp()
            val dates = listOf(today, today.plusMonths(1), today.plusDays(3))
            dates.forEachIndexed { index, date ->
                assertSuccess(dispatch(RecordTransactionCommand(TransactionId("t$index"), ana, data(food, 100, date))))
            }
            val page = ask(ListTransactionsQuery(ana, TransactionFilter(month = YearMonth.of(2026, 1)), limit = 1))
            assertEquals(2, page.total)
            assertEquals(TransactionId("t2"), page.items.single().transactionId)
        }

    @Test
    fun `names of categories are unique for each user and kind`() =
        test {
            setUp()
            val other = CategoryId("other")
            assertFailure(CategoryError.DuplicatedName, dispatch(createCategory(other, " FOOD")))
            assertSuccess(dispatch(createCategory(other, "Food", TransactionKind.INCOME)))
            assertSuccess(dispatch(createCategory(CategoryId("eva-food"), "Food", user = eva)))
            assertFailure(CategoryError.DuplicatedName, dispatch(RenameCategoryCommand(other, ana, "salary")))
            assertSuccess(dispatch(RenameCategoryCommand(food, ana, "FOOD")))
            assertEquals(listOf("FOOD"), ask(ListCategoriesQuery(ana, TransactionKind.EXPENSE)).map { it.name })
        }

    @Test
    fun `nobody uses what belongs to another user`() =
        test {
            setUp()
            val lunch = TransactionId("lunch")
            assertSuccess(dispatch(RecordTransactionCommand(lunch, ana, data(food, 1_000))))
            assertFailure(AccountError.NotFound, dispatch(RenameAccountCommand(bank, eva, "Mine")))
            assertFailure(CategoryError.NotFound, dispatch(RenameCategoryCommand(food, eva, "Mine")))
            assertFailure(CategoryError.NotFound, dispatch(ChangeCategoryColorCommand(food, eva, "#000000")))
            assertFailure(TransactionError.NotFound, dispatch(UpdateTransactionCommand(lunch, eva, data(food, 1))))
            assertFailure(TransactionError.NotFound, dispatch(DeleteTransactionCommand(lunch, eva)))
            assertFailure(
                TransactionError.AccountNotFound,
                dispatch(RecordTransactionCommand(TransactionId("x"), eva, data(food, 1))),
            )
            assertEquals(emptyList(), ask(ListAccountsQuery(eva)))
            assertEquals(0, ask(ListTransactionsQuery(eva)).total)
        }

    @Test
    fun `an id is used only once, and the category must exist`() =
        test {
            setUp()
            val lunch = RecordTransactionCommand(TransactionId("lunch"), ana, data(food, 1_000))
            assertSuccess(dispatch(lunch))
            assertFailure(TransactionError.AlreadyExists, dispatch(lunch))
            assertFailure(AccountError.AlreadyExists, dispatch(openAccount(bank)))
            assertFailure(CategoryError.AlreadyExists, dispatch(createCategory(food, "Else")))
            assertFailure(
                TransactionError.CategoryNotFound,
                dispatch(RecordTransactionCommand(TransactionId("x"), ana, data(CategoryId("none"), 1))),
            )
        }
}
