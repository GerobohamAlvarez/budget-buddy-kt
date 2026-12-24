package com.budgetbuddy.ledger

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.UserRegistered
import com.budgetbuddy.investments.events.FundCreated
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderCorrected
import com.budgetbuddy.investments.events.OrderDeleted
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderRecorded
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.ledger.application.command.ApplyRuleCommand
import com.budgetbuddy.ledger.application.command.ArchiveAccountCommand
import com.budgetbuddy.ledger.application.command.ChangeCategoryColorCommand
import com.budgetbuddy.ledger.application.command.ChangeOpeningBalanceCommand
import com.budgetbuddy.ledger.application.command.ChangeRuleCategoryCommand
import com.budgetbuddy.ledger.application.command.ConvertTransactionCommand
import com.budgetbuddy.ledger.application.command.ConvertTransferCommand
import com.budgetbuddy.ledger.application.command.CreateCategoryCommand
import com.budgetbuddy.ledger.application.command.CreateRecurrenceCommand
import com.budgetbuddy.ledger.application.command.CreateRuleCommand
import com.budgetbuddy.ledger.application.command.DeleteCategoryCommand
import com.budgetbuddy.ledger.application.command.DeleteRuleCommand
import com.budgetbuddy.ledger.application.command.DeleteTransactionCommand
import com.budgetbuddy.ledger.application.command.DeleteTransferCommand
import com.budgetbuddy.ledger.application.command.GenerateDueOccurrencesCommand
import com.budgetbuddy.ledger.application.command.ImportTarget
import com.budgetbuddy.ledger.application.command.ImportTransactionsCommand
import com.budgetbuddy.ledger.application.command.ImportedLine
import com.budgetbuddy.ledger.application.command.LedgerCommand
import com.budgetbuddy.ledger.application.command.MarkTransactionPaidCommand
import com.budgetbuddy.ledger.application.command.OpenAccountCommand
import com.budgetbuddy.ledger.application.command.ReassignTransactionsCommand
import com.budgetbuddy.ledger.application.command.RecordSplitCommand
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.RecordTransferCommand
import com.budgetbuddy.ledger.application.command.RecurrenceData
import com.budgetbuddy.ledger.application.command.RenameAccountCommand
import com.budgetbuddy.ledger.application.command.RenameCategoryCommand
import com.budgetbuddy.ledger.application.command.ReopenTransactionCommand
import com.budgetbuddy.ledger.application.command.RestoreAccountCommand
import com.budgetbuddy.ledger.application.command.RestoreTransactionCommand
import com.budgetbuddy.ledger.application.command.RestoreTransferCommand
import com.budgetbuddy.ledger.application.command.SkipOccurrenceCommand
import com.budgetbuddy.ledger.application.command.SplitTransactionCommand
import com.budgetbuddy.ledger.application.command.StopRecurrenceCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateRecurrenceCommand
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.application.command.UpdateTransferCommand
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.query.CountRuleMatchesQuery
import com.budgetbuddy.ledger.application.query.CountTransactionsQuery
import com.budgetbuddy.ledger.application.query.FindTransferQuery
import com.budgetbuddy.ledger.application.query.LedgerQuery
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListMovementsQuery
import com.budgetbuddy.ledger.application.query.ListRecurrencesQuery
import com.budgetbuddy.ledger.application.query.ListRulesQuery
import com.budgetbuddy.ledger.application.query.ReviewStatementQuery
import com.budgetbuddy.ledger.application.query.StatementRow
import com.budgetbuddy.ledger.application.query.UsersWithDueOccurrencesQuery
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.domain.aggregate.RecurrenceError
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.aggregate.TransferError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.RecurrenceCreated
import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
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
        module = { infra ->
            LedgerModule(
                infra.eventStore,
                infra.clock,
                InMemoryLedgerView(),
                InMemoryRecurrenceView(),
                InMemoryRuleView(),
            )
        },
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
            val page = ask(ListMovementsQuery(ana, MovementFilter(month = YearMonth.of(2026, 1)), limit = 1))
            assertEquals(2, page.total)
            assertEquals("t2", page.items.single().id)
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
            assertEquals(0, ask(ListMovementsQuery(eva)).total)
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

    private val savings = AccountId("savings")
    private val home = CategoryId("home")
    private val rent = RecurrenceId("rent")

    private fun rentFrom(date: LocalDate) =
        RecurrenceData(bank, food, Money(2_000, Currency.EUR), "Rent", Frequency.WEEKLY, date, null)

    private suspend fun pending() =
        ask(ListMovementsQuery(ana, MovementFilter(status = TransactionStatus.PENDING))).items.map { it.id }

    @Test
    fun `a transfer changes both balances and is neither income nor expense`() =
        test {
            setUp()
            assertSuccess(dispatch(openAccount(savings)))
            val details = TransferDetails(bank, savings, Money(4_000, Currency.EUR), today, "")
            val id = TransferId("t")
            assertSuccess(dispatch(RecordTransferCommand(id, ana, details)))
            assertEquals(listOf(6_000L, 14_000L), ask(ListAccountsQuery(ana)).map { it.balanceMinor }.sorted())
            val page = ask(ListMovementsQuery(ana, MovementFilter(accountId = savings)))
            assertEquals(listOf(1L, 0L, 0L), listOf(page.total.toLong(), page.incomeMinor, page.expenseMinor))
            assertSuccess(dispatch(UpdateTransferCommand(id, ana, details.copy(amount = Money(1, Currency.EUR)))))
            assertFailure(TransferError.AlreadyExists, dispatch(RecordTransferCommand(id, ana, details)))
            assertFailure(TransferError.NotFound, dispatch(UpdateTransferCommand(id, eva, details)))
            assertFailure(TransferError.NotFound, dispatch(DeleteTransferCommand(id, eva)))
            assertFailure(
                TransferError.AccountNotFound,
                dispatch(RecordTransferCommand(TransferId("x"), eva, details)),
            )
            assertSuccess(dispatch(DeleteTransferCommand(id, ana)))
            assertEquals(listOf(10_000L, 10_000L), ask(ListAccountsQuery(ana)).map { it.balanceMinor })
            assertFailure(TransferError.NotFound, dispatch(RestoreTransferCommand(id, eva)))
            assertSuccess(dispatch(RestoreTransferCommand(id, ana)))
            assertEquals(listOf(9_999L, 10_001L), ask(ListAccountsQuery(ana)).map { it.balanceMinor }.sorted())
        }

    @Test
    fun `only an empty account that nothing uses is archived, and then it does not change`() =
        test {
            setUp()
            val lunch = TransactionId("lunch")
            assertFailure(AccountError.BalanceNotZero, dispatch(ArchiveAccountCommand(bank, ana)))
            assertFailure(AccountError.NotFound, dispatch(ArchiveAccountCommand(bank, eva)))
            assertSuccess(dispatch(RecordTransactionCommand(lunch, ana, data(food, 10_000))))
            assertSuccess(dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(today.plusYears(5)))))
            assertFailure(AccountError.InUse, dispatch(ArchiveAccountCommand(bank, ana)))
            assertSuccess(dispatch(StopRecurrenceCommand(rent, ana)))
            assertSuccess(dispatch(ArchiveAccountCommand(bank, ana)))
            assertEquals(true, ask(ListAccountsQuery(ana)).single().archived)
            assertFailure(TransactionError.AccountArchived, dispatch(DeleteTransactionCommand(lunch, ana)))
            assertFailure(
                TransactionError.AccountArchived,
                dispatch(UpdateTransactionCommand(lunch, ana, data(food, 1))),
            )
            assertFailure(
                TransactionError.AccountArchived,
                dispatch(RecordTransactionCommand(TransactionId("x"), ana, data(food, 1))),
            )
            assertFailure(
                RecurrenceError.AccountArchived,
                dispatch(CreateRecurrenceCommand(RecurrenceId("x"), ana, rentFrom(today))),
            )
            assertFailure(AccountError.NotFound, dispatch(RestoreAccountCommand(bank, eva)))
            assertSuccess(dispatch(RestoreAccountCommand(bank, ana)))
            assertSuccess(dispatch(DeleteTransactionCommand(lunch, ana)))
        }

    @Test
    fun `deleting a category moves what it has to another of the same kind`() =
        test {
            setUp()
            assertSuccess(dispatch(createCategory(home, "Home")))
            val lunch = TransactionId("lunch")
            assertSuccess(dispatch(RecordTransactionCommand(lunch, ana, data(food, 100))))
            assertSuccess(dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(today.plusYears(5)))))
            assertSuccess(dispatch(CreateRuleCommand(CategorizationRuleId("r"), ana, "market", food)))
            assertEquals(mapOf(food to 1), ask(CountTransactionsQuery(ana)))
            assertFailure(CategoryError.InUse, dispatch(DeleteCategoryCommand(food, ana, null)))
            for (wrong in listOf(salary, food, CategoryId("none"))) {
                assertFailure(CategoryError.InvalidReplacement, dispatch(DeleteCategoryCommand(food, ana, wrong)))
            }
            assertFailure(CategoryError.NotFound, dispatch(DeleteCategoryCommand(food, eva, null)))
            assertSuccess(dispatch(DeleteCategoryCommand(food, ana, home)))
            assertEquals(mapOf(home to 1), ask(CountTransactionsQuery(ana)))
            assertEquals(home, ask(ListRecurrencesQuery(ana)).single().details.categoryId)
            assertEquals(home, ask(ListRulesQuery(ana)).single().categoryId)
            assertFailure(CategoryError.NotFound, dispatch(DeleteCategoryCommand(food, ana, home)))
            assertSuccess(dispatch(DeleteCategoryCommand(salary, ana, null)))
        }

    @Test
    fun `occurrences stay out of the balance until they are paid`() =
        test {
            setUp()
            val now = LocalDate.now(infra.clock)
            assertSuccess(dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(now))))
            assertEquals(now.plusWeeks(1), ask(ListRecurrencesQuery(ana)).single().nextDate)
            assertEquals(10_000, balance())
            val occurrence = TransactionId(pending().single())
            assertFailure(TransactionError.NotFound, dispatch(MarkTransactionPaidCommand(occurrence, eva)))
            assertFailure(TransactionError.NotFound, dispatch(SkipOccurrenceCommand(occurrence, eva)))
            assertSuccess(dispatch(MarkTransactionPaidCommand(occurrence, ana)))
            assertEquals(8_000, balance())
            assertFailure(TransactionError.NotPending, dispatch(SkipOccurrenceCommand(occurrence, ana)))
            assertFailure(RecurrenceError.AlreadyExists, dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(now))))
        }

    @Test
    fun `what is confirmed, skipped or deleted by mistake goes back as it was`() =
        test {
            setUp()
            assertSuccess(dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(LocalDate.now(infra.clock)))))
            val occurrence = TransactionId(pending().single())
            assertSuccess(dispatch(MarkTransactionPaidCommand(occurrence, ana)))
            assertFailure(TransactionError.NotFound, dispatch(ReopenTransactionCommand(occurrence, eva)))
            assertSuccess(dispatch(ReopenTransactionCommand(occurrence, ana)))
            assertEquals(10_000, balance())
            assertSuccess(dispatch(SkipOccurrenceCommand(occurrence, ana)))
            assertEquals(emptyList(), pending())
            assertFailure(TransactionError.NotFound, dispatch(RestoreTransactionCommand(occurrence, eva)))
            assertSuccess(dispatch(RestoreTransactionCommand(occurrence, ana)))
            assertEquals(listOf(occurrence.value), pending())
        }

    @Test
    fun `a transaction is restored only if its account and its category are still there`() =
        test {
            setUp()
            val lunch = TransactionId("lunch")
            assertSuccess(dispatch(RecordTransactionCommand(lunch, ana, data(food, 1_000))))
            assertSuccess(dispatch(DeleteTransactionCommand(lunch, ana)))
            assertSuccess(dispatch(RecordTransactionCommand(TransactionId("all"), ana, data(food, 10_000))))
            assertSuccess(dispatch(ArchiveAccountCommand(bank, ana)))
            assertFailure(TransactionError.AccountArchived, dispatch(RestoreTransactionCommand(lunch, ana)))
            assertFailure(TransactionError.AccountArchived, dispatch(ReopenTransactionCommand(lunch, ana)))
            assertSuccess(dispatch(RestoreAccountCommand(bank, ana)))
            assertSuccess(dispatch(createCategory(home, "Home")))
            assertSuccess(dispatch(DeleteCategoryCommand(food, ana, home)))
            assertFailure(TransactionError.CategoryNotFound, dispatch(RestoreTransactionCommand(lunch, ana)))
        }

    @Test
    fun `the job generates what is due, once`() =
        test {
            setUp()
            val now = LocalDate.now(infra.clock)
            assertSuccess(dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(now.plusDays(1)))))
            assertSuccess(dispatch(GenerateDueOccurrencesCommand(ana)))
            assertEquals(emptyList(), pending())
            infra.eventBus.publish(
                listOf(
                    RecurrenceCreated(
                        rent,
                        ana,
                        RecurrenceDetails(
                            bank,
                            food,
                            TransactionKind.EXPENSE,
                            Money(2_000, Currency.EUR),
                            "Rent",
                            Frequency.WEEKLY,
                            now,
                        ),
                        now,
                    ),
                ),
            )
            assertEquals(listOf(ana), ask(UsersWithDueOccurrencesQuery))
            assertSuccess(dispatch(UpdateRecurrenceCommand(rent, ana, rentFrom(now))))
            assertSuccess(dispatch(GenerateDueOccurrencesCommand(ana)))
            assertEquals(1, pending().size)
            assertFailure(RecurrenceError.NotFound, dispatch(UpdateRecurrenceCommand(rent, eva, rentFrom(now))))
            assertFailure(RecurrenceError.NotFound, dispatch(StopRecurrenceCommand(rent, eva)))
        }

    @Test
    fun `imports every transaction or none`() =
        test {
            setUp()
            val good = spent("1", -100)
            assertFailure(TransactionError.InvalidAmount, import(good, spent("2", 0, category = salary)))
            assertFailure(TransactionError.CategoryNotFound, import(good, spent("2", 100)))
            assertEquals(0, ask(ListMovementsQuery(ana)).total)
            assertSuccess(import())
            assertSuccess(import(good))
            assertEquals(TransactionOrigin.IMPORTED, ask(ListMovementsQuery(ana)).items.single().origin)
            assertFailure(TransactionError.AlreadyExists, import(good))
        }

    private fun line(
        minor: Long,
        date: LocalDate = today,
        account: AccountId = bank,
    ) = StatementLine(account, date, minor, "Coffee")

    private fun spent(
        id: String,
        minor: Long,
        occurrence: Int = 1,
        category: CategoryId = food,
    ) = ImportedLine(line(minor), ImportTarget.Categorized(TransactionId(id), category), occurrence)

    private suspend fun import(vararg lines: ImportedLine) =
        dispatch(ImportTransactionsCommand(ana, Currency.EUR, lines.toList()))

    private suspend fun review(vararg lines: StatementLine) =
        ask(
            ReviewStatementQuery(
                ana,
                lines.first().accountId,
                lines.map { StatementRow(it.date, it.signedMinor, it.description) },
            ),
        )!!

    @Test
    fun `an imported line is known whatever happens to its movement`() =
        test {
            setUp()
            val coffee = line(-150)
            assertSuccess(import(spent("a", -150), spent("b", -150, occurrence = 2)))
            assertSuccess(dispatch(DeleteTransactionCommand(TransactionId("a"), ana)))
            val later = data(food, 999, today.plusDays(1))
            assertSuccess(dispatch(UpdateTransactionCommand(TransactionId("b"), ana, later)))
            val reviewed = review(coffee, coffee, coffee)
            assertEquals(listOf(true, true, false), reviewed.map { it.isDuplicated })
            assertEquals(listOf(1, 2, 3), reviewed.map { it.occurrence })
            // What came from a statement is not taken for another line of it, even if now they look alike.
            assertEquals(listOf(false), review(line(-999, today.plusDays(1))).map { it.isDuplicated })

            assertFailure(TransactionError.AlreadyImported, import(spent("c", -150, occurrence = 2)))
            assertEquals(1, ask(ListMovementsQuery(ana)).total)
            assertSuccess(import(spent("c", -150, occurrence = 3)))
            assertSuccess(import(spent("d", -150).copy(repeated = true)))
            assertEquals(3, ask(ListMovementsQuery(ana)).total)
        }

    @Test
    fun `a divided purchase is still the line it came from`() =
        test {
            setUp()
            assertSuccess(import(spent("a", -900)))
            val parts = mapOf(TransactionId("b") to data(food, 300))
            assertSuccess(dispatch(SplitTransactionCommand(TransactionId("a"), ana, data(food, 600), parts)))
            assertEquals(listOf(true, false), review(line(-900), line(-900)).map { it.isDuplicated })
        }

    @Test
    fun `a movement of a few days away may be the same`() =
        test {
            setUp()
            val typed = today.minusDays(3)
            assertSuccess(dispatch(RecordTransactionCommand(TransactionId("typed"), ana, data(food, 150, typed))))
            assertEquals(
                listOf(typed, null, null),
                review(line(-150), line(-150), line(-151)).map { it.similarOn },
            )
            assertEquals(listOf(null), review(line(-150, today.plusDays(1))).map { it.similarOn })
            // The row of that very day takes it, though it comes later.
            val both = review(line(-150), line(-150, typed))
            assertEquals(listOf(false to null, true to null), both.map { it.isDuplicated to it.similarOn })
        }

    @Test
    fun `a line can be a transfer in both directions`() =
        test {
            setUp()
            val broker = AccountId("broker")
            assertSuccess(dispatch(openAccount(broker)))
            assertSuccess(dispatch(openAccount(AccountId("eva"), eva)))

            fun moved(
                id: String,
                minor: Long,
                other: AccountId = broker,
            ) = ImportedLine(line(minor), ImportTarget.Transferred(TransferId(id), other))
            assertFailure(TransactionError.AccountNotFound, import(moved("x", -100, AccountId("eva"))))
            assertFailure(TransactionError.SameAccount, import(moved("x", -100, bank)))
            assertFailure(TransactionError.InvalidAmount, import(moved("x", 0)))
            assertSuccess(import(moved("out", -3_000), moved("back", 500)))
            assertFailure(TransactionError.AlreadyExists, import(moved("out", -3_000)))
            assertEquals(
                mapOf(bank to 7_500L, broker to 12_500L),
                ask(ListAccountsQuery(ana)).associate { it.accountId to it.balanceMinor },
            )
            val page = ask(ListMovementsQuery(ana))
            assertEquals(listOf(0L, 0L), listOf(page.incomeMinor, page.expenseMinor))
            assertEquals(setOf(TransactionOrigin.IMPORTED), page.items.map { it.origin }.toSet())
            assertEquals(listOf(true, true), review(line(-3_000), line(500)).map { it.isDuplicated })
            // The other account has them too, though they came from the statement of the first one.
            assertEquals(
                listOf(true, false),
                review(line(3_000, account = broker), line(3_000, account = broker)).map { it.isDuplicated },
            )
        }

    @Test
    fun `a statement is reviewed with the stored movements and the rules`() =
        test {
            setUp()
            assertSuccess(dispatch(createCategory(home, "Home")))
            assertSuccess(dispatch(RecordTransactionCommand(TransactionId("coffee"), ana, data(food, 150))))
            assertSuccess(dispatch(CreateRuleCommand(CategorizationRuleId("short"), ana, "MARKET", food)))
            assertSuccess(dispatch(CreateRuleCommand(CategorizationRuleId("long"), ana, "market home", home)))
            assertFailure(
                CategorizationRuleError.DuplicatedText,
                dispatch(CreateRuleCommand(CategorizationRuleId("x"), ana, " market ", home)),
            )
            val rows =
                listOf(
                    StatementRow(today, -150, "Coffee"),
                    StatementRow(today, -150, "Coffee"),
                    StatementRow(today, -900, "SuperMarket Home 12"),
                    StatementRow(today, 900, "Market refund"),
                )
            val reviewed = ask(ReviewStatementQuery(ana, bank, rows))!!
            assertEquals(listOf(true, false, false, false), reviewed.map { it.isDuplicated })
            assertEquals(listOf(null, null, home, null), reviewed.map { it.rule?.categoryId })
            assertEquals(null, ask(ReviewStatementQuery(eva, bank, rows)))
            assertFailure(
                CategorizationRuleError.NotFound,
                dispatch(DeleteRuleCommand(CategorizationRuleId("short"), eva)),
            )
            assertSuccess(dispatch(DeleteRuleCommand(CategorizationRuleId("short"), ana)))
            assertEquals(1, ask(ListRulesQuery(ana)).size)
        }

    @Test
    fun `several transactions change their category together, or none does`() =
        test {
            setUp()
            assertSuccess(dispatch(createCategory(home, "Home")))
            val ids = listOf("a", "b", "pay").map { TransactionId(it) }
            assertSuccess(dispatch(RecordTransactionCommand(ids[0], ana, data(food, 1))))
            assertSuccess(dispatch(RecordTransactionCommand(ids[1], ana, data(food, 2))))
            assertSuccess(dispatch(RecordTransactionCommand(ids[2], ana, data(salary, 3))))

            suspend fun move(
                moved: List<TransactionId>,
                to: CategoryId = home,
                user: UserId = ana,
            ) = dispatch(ReassignTransactionsCommand(moved.toSet(), user, to))
            assertFailure(TransactionError.WrongKind, move(ids))
            assertFailure(TransactionError.NotFound, move(ids.take(2) + TransactionId("none")))
            assertFailure(TransactionError.CategoryNotFound, move(ids, CategoryId("none")))
            assertFailure(TransactionError.CategoryNotFound, move(ids.take(2), user = eva))
            assertEquals(mapOf(food to 2, salary to 1), ask(CountTransactionsQuery(ana)))
            assertSuccess(move(ids.take(2)))
            assertEquals(mapOf(home to 2, salary to 1), ask(CountTransactionsQuery(ana)))
        }

    @Test
    fun `a purchase is divided between categories of one kind`() =
        test {
            setUp()
            assertSuccess(dispatch(createCategory(home, "Home")))
            val ids = listOf("a", "b", "c", "d").map { TransactionId(it) }
            val whole = RecordSplitCommand(ana, mapOf(ids[0] to data(food, 6_000), ids[1] to data(home, 3_000)))
            assertFailure(TransactionError.InvalidSplit, dispatch(RecordSplitCommand(ana, emptyMap())))
            assertFailure(TransactionError.InvalidSplit, dispatch(whole.copy(parts = whole.parts - ids[1])))
            assertFailure(
                TransactionError.WrongKind,
                dispatch(whole.copy(parts = whole.parts + (ids[2] to data(salary, 1)))),
            )
            assertEquals(10_000, balance())
            assertSuccess(dispatch(whole))
            assertFailure(TransactionError.AlreadyExists, dispatch(whole))
            assertEquals(1_000, balance())
            assertEquals(mapOf(food to 1, home to 1), ask(CountTransactionsQuery(ana)))

            // The bank has only one movement, whatever its parts.
            suspend fun duplicated(minor: Long) =
                ask(ReviewStatementQuery(ana, bank, listOf(StatementRow(today, minor, ""))))!!.single().isDuplicated
            assertEquals(listOf(true, false), listOf(duplicated(-9_000), duplicated(-6_000)))
            // A part can be divided again.
            val again = SplitTransactionCommand(ids[1], ana, data(home, 2_000), mapOf(ids[2] to data(food, 1_000)))
            assertFailure(TransactionError.NotFound, dispatch(again.copy(userId = eva)))
            assertFailure(TransactionError.InvalidSplit, dispatch(again.copy(others = emptyMap())))
            assertSuccess(dispatch(again))
            assertEquals(true, duplicated(-9_000))
            assertEquals(true, ask(ListMovementsQuery(ana)).items.all { it.isPart })
            assertSuccess(dispatch(DeleteTransactionCommand(ids[2], ana)))
            assertSuccess(dispatch(RestoreTransactionCommand(ids[2], ana)))
            assertEquals(true, duplicated(-9_000))
        }

    @Test
    fun `a new rule reaches what was recorded before it`() =
        test {
            setUp()
            assertSuccess(dispatch(createCategory(home, "Home")))

            suspend fun record(
                id: String,
                description: String,
                category: CategoryId = food,
            ) = assertSuccess(
                dispatch(
                    RecordTransactionCommand(
                        TransactionId(id),
                        ana,
                        data(category, 100).copy(description = description),
                    ),
                ),
            )
            record("fits", "IKEA Madrid")
            record("already", "Ikea", home)
            record("income", "Ikea refund", salary)
            record("precise", "Ikea restaurant")
            val rule = CategorizationRuleId("ikea")
            assertSuccess(dispatch(CreateRuleCommand(CategorizationRuleId("r"), ana, "ikea restaurant", food)))
            assertSuccess(dispatch(CreateRuleCommand(rule, ana, "ikea", home)))
            assertEquals(1, ask(CountRuleMatchesQuery(ana, rule)))
            assertEquals(0, ask(CountRuleMatchesQuery(eva, rule)))
            assertFailure(CategorizationRuleError.NotFound, dispatch(ApplyRuleCommand(rule, eva)))
            assertSuccess(dispatch(ApplyRuleCommand(rule, ana)))
            assertEquals(mapOf(home to 2, food to 1, salary to 1), ask(CountTransactionsQuery(ana)))
            assertEquals(0, ask(CountRuleMatchesQuery(ana, rule)))
        }

    @Test
    fun `the orders of a fund move the money of their account, and do not count as expenses`() =
        test {
            setUp()
            val before = balance()
            val fund = FundId("world")

            fun order(
                side: OrderSide,
                minor: Long,
            ) = OrderDetails(side, today, Money(minor, Currency.EUR), Units(BigDecimal("1.5")))

            suspend fun publish(vararg events: FundEvent) = infra.eventBus.publish(events.toList())
            publish(FundCreated(fund, ana, FundDetails("World", "IE000ZYRH0Q7", bank)))
            val bought = OrderRecorded(fund, ana, OrderId("buy"), bank, order(OrderSide.BUY, 300))
            publish(bought, bought, OrderRecorded(fund, ana, OrderId("sell"), bank, order(OrderSide.SELL, 100)))
            assertEquals(before - 200, balance())
            val page = ask(ListMovementsQuery(ana, MovementFilter()))
            assertEquals(listOf(MovementKind.SELL, MovementKind.BUY), page.items.map { it.kind })
            assertEquals(listOf(0L, 0L, 0L), listOf(page.incomeMinor, page.expenseMinor, page.days.single().netMinor))
            publish(OrderCorrected(fund, ana, OrderId("buy"), bank, order(OrderSide.BUY, 500)))
            assertEquals(before - 400, balance())
            publish(OrderDeleted(fund, ana, OrderId("buy")), OrderDeleted(fund, ana, OrderId("sell")))
            assertEquals(before, balance())
        }

    @Test
    fun `a new user gets categories in their language`() =
        test {
            val spanish = Preferences(Language.SPANISH, Currency.EUR)
            infra.eventBus.publish(listOf(UserRegistered(ana, Email("ana@example.com"), "Ana", spanish)))
            infra.eventBus.publish(
                listOf(UserRegistered(eva, Email("eva@example.com"), "Eva", spanish.copy(language = Language.ENGLISH))),
            )
            assertEquals(14, ask(ListCategoriesQuery(ana)).size)
            assertEquals(true, ask(ListCategoriesQuery(ana)).any { it.name == "Vivienda" })
            assertEquals(true, ask(ListCategoriesQuery(eva)).any { it.name == "Housing" })
        }

    @Test
    fun `the opening balance is corrected and moves the balance`() =
        test {
            setUp()
            assertSuccess(dispatch(RecordTransactionCommand(TransactionId("t"), ana, data(food, 1_000))))
            assertSuccess(dispatch(ChangeOpeningBalanceCommand(bank, ana, Money(-2_000, Currency.EUR))))
            val account = ask(ListAccountsQuery(ana)).single()
            assertEquals(listOf(-3_000L, -2_000L), listOf(account.balanceMinor, account.openingBalanceMinor))
        }

    @Test
    fun `an imported expense becomes a transfer and back, and its line is still known once`() =
        test {
            setUp()
            assertSuccess(dispatch(openAccount(savings)))
            assertSuccess(import(spent("a", -900)))
            val euros = Money(900, Currency.EUR)
            val details = TransferDetails(bank, savings, euros, today, "Coffee")
            val transfer = TransferId("b")
            val convert = ConvertTransactionCommand(TransactionId("a"), ana, transfer, details)
            assertFailure(TransactionError.NotFound, dispatch(convert.copy(userId = eva)))
            val same = details.copy(toAccountId = bank)
            assertFailure(TransactionError.SameAccount, dispatch(convert.copy(details = same)))
            assertSuccess(dispatch(convert))
            assertFailure(TransactionError.AlreadyExists, dispatch(convert))
            val converted = ask(ListMovementsQuery(ana)).items.single()
            assertEquals(MovementKind.TRANSFER to TransactionOrigin.IMPORTED, converted.kind to converted.origin)
            assertEquals("b", ask(FindTransferQuery(ana, transfer))?.id)
            assertNull(ask(FindTransferQuery(eva, transfer)))
            assertEquals(listOf(9_100L, 10_900L), ask(ListAccountsQuery(ana)).map { it.balanceMinor }.sorted())
            assertEquals(listOf(true, false), review(line(-900), line(-900)).map { it.isDuplicated })

            val back = ConvertTransferCommand(transfer, ana, TransactionId("c"), data(food, 900))
            assertFailure(TransactionError.NotFound, dispatch(back.copy(userId = eva)))
            assertFailure(TransactionError.InvalidAmount, dispatch(back.copy(data = data(food, 0))))
            assertSuccess(dispatch(back))
            val again = ask(ListMovementsQuery(ana)).items.single()
            assertEquals(MovementKind.EXPENSE to TransactionOrigin.IMPORTED, again.kind to again.origin)
            assertEquals(listOf(true, false), review(line(-900), line(-900)).map { it.isDuplicated })
        }

    @Test
    fun `what is pending does not become a transfer`() =
        test {
            setUp()
            assertSuccess(dispatch(openAccount(savings)))
            assertSuccess(dispatch(CreateRecurrenceCommand(rent, ana, rentFrom(LocalDate.now(infra.clock)))))
            val details = TransferDetails(bank, savings, Money(2_000, Currency.EUR), today, "")
            val id = TransactionId(pending().single())
            assertFailure(
                TransactionError.StillPending,
                dispatch(ConvertTransactionCommand(id, ana, TransferId("t"), details)),
            )
        }

    @Test
    fun `a rule changes its category`() =
        test {
            setUp()
            assertSuccess(dispatch(createCategory(home, "Home")))
            val rule = CategorizationRuleId("r")
            assertSuccess(dispatch(CreateRuleCommand(rule, ana, "ikea", food)))
            assertFailure(CategorizationRuleError.NotFound, dispatch(ChangeRuleCategoryCommand(rule, eva, home)))
            assertFailure(
                CategorizationRuleError.CategoryNotFound,
                dispatch(ChangeRuleCategoryCommand(rule, ana, CategoryId("none"))),
            )
            assertSuccess(dispatch(ChangeRuleCategoryCommand(rule, ana, home)))
            assertEquals(home, ask(ListRulesQuery(ana)).single().categoryId)
        }

    @Test
    fun `filters by days, both included`() =
        test {
            setUp()
            (0L..3L).forEach {
                val command = RecordTransactionCommand(TransactionId("t$it"), ana, data(food, 100, today.plusDays(it)))
                assertSuccess(dispatch(command))
            }
            val filter = MovementFilter(from = today.plusDays(1), to = today.plusDays(2))
            assertEquals(listOf("t2", "t1"), ask(ListMovementsQuery(ana, filter)).items.map { it.id })
        }
}
