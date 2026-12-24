package com.budgetbuddy.app.http

import java.time.Clock
import java.time.LocalDate
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import io.ktor.http.HttpStatusCode
import org.junit.jupiter.api.Test

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.DayTotalDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.ImportRowDto
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.ReassignRequest
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.SplitPartDto
import com.budgetbuddy.api.SplitRequest
import com.budgetbuddy.api.StatementRequest
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.app.ApiTest
import com.budgetbuddy.app.Backend

class LedgerApiTest : ApiTest() {
    private class Ledger(
        val user: BudgetBuddyClient,
        val bank: String,
        val food: String,
        val salary: String,
    ) {
        fun request(
            minor: Long,
            date: String = "2026-01-15",
            category: String = food,
            description: String = "",
        ) = TransactionRequest(bank, category, minor, date, description)
    }

    private suspend fun BudgetBuddyClient.ledger() =
        Ledger(
            this,
            openAccount(NewAccountRequest("Bank", "bank", 10_000)),
            createCategory(NewCategoryRequest("Food", "expense", "#1F5AA6")),
            createCategory(NewCategoryRequest("Salary", "income", "#2E7D32")),
        )

    @Test
    fun `everything needs a session`() =
        api {
            assertPrivate(
                "GET /accounts",
                "POST /accounts",
                "PUT /accounts/x/name",
                "GET /categories",
                "POST /categories",
                "PUT /categories/x/name",
                "PUT /categories/x/color",
                "GET /transactions",
                "POST /transactions",
                "PUT /transactions/x",
                "DELETE /transactions/x",
            )
        }

    @Test
    fun `balances and lists follow the transactions`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            val lunch = ana.recordTransaction(ledger.request(1_250, description = "Lunch 100%"))
            ana.recordTransaction(ledger.request(5_000, "2026-02-01", ledger.salary))
            assertEquals(13_750, ana.accounts().single().balanceMinor)
            ana.updateTransaction(lunch, ledger.request(2_000, "2026-01-16", description = "Dinner 100%"))
            val january = ana.transactions(TransactionFilterDto(month = "2026-01")).items.single()
            assertEquals(
                listOf("Dinner 100%", "2026-01-16", "Bank"),
                january.run { listOf(description, date, accountName) },
            )
            assertEquals("Food", january.category?.name)
            ana.deleteTransaction(lunch)
            assertEquals(15_000, ana.accounts().single().balanceMinor)
            assertEquals(1, ana.transactions().total)
        }

    @Test
    fun `what is undone counts again in balances, budgets and reports`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            ana.setBudget(ledger.food, 10_000)
            val today = LocalDate.now(Clock.systemUTC()).toString()
            val lunch = ana.recordTransaction(ledger.request(1_250, today))
            ana.deleteTransaction(lunch)
            assertEquals(listOf(10_000L, 0L), listOf(ana.accounts().single().balanceMinor, ana.spent()))
            ana.restoreTransaction(lunch)
            assertEquals(listOf(8_750L, 1_250L), listOf(ana.accounts().single().balanceMinor, ana.spent()))
            assertEquals(1_250, ana.monthlySummary().current.expenseMinor)
            assertError(HttpStatusCode.Conflict, ErrorCodes.NOT_PENDING) { ana.reopenTransaction(lunch) }
            val savings = ana.openAccount(NewAccountRequest("Savings", "savings", 0))
            val transfer = ana.recordTransfer(TransferRequest(ledger.bank, savings, 750, today, ""))
            ana.deleteTransfer(transfer)
            ana.restoreTransfer(transfer)
            assertEquals(listOf(750L, 8_000L), ana.accounts().map { it.balanceMinor }.sorted())
        }

    private suspend fun BudgetBuddyClient.spent() = budgets().single().spentMinor

    @Test
    fun `several transactions change their category, by hand or with a rule`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            val home = ana.createCategory(NewCategoryRequest("Home 2", "expense", "#1F5AA6"))
            val lamp = ana.recordTransaction(ledger.request(1_000, description = "IKEA lamp"))
            val lunch = ana.recordTransaction(ledger.request(2_000, description = "Lunch"))
            val pay = ana.recordTransaction(ledger.request(3_000, category = ledger.salary))
            val rule = ana.createRule(RuleRequest("ikea", home))
            assertEquals(1, ana.ruleMatches(rule))
            ana.applyRule(rule)
            assertEquals(0, ana.ruleMatches(rule))
            assertEquals(1, ana.transactions(TransactionFilterDto(categoryId = home)).total)
            ana.reassignTransactions(ReassignRequest(listOf(lamp, lunch), ledger.food))
            assertEquals(
                3_000,
                ana
                    .monthlySummary("2026-01")
                    .spending
                    .single()
                    .amountMinor,
            )
            assertError(HttpStatusCode.UnprocessableEntity, ErrorCodes.WRONG_KIND) {
                ana.reassignTransactions(ReassignRequest(listOf(lunch, pay), home))
            }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.reassignTransactions(ReassignRequest(List(201) { "$it" }, home))
            }
            val eva = signedIn("eva")
            assertEquals(0, eva.ruleMatches(rule))
            assertError(HttpStatusCode.NotFound, ErrorCodes.NOT_FOUND) { eva.applyRule(rule) }
        }

    @Test
    fun `a purchase is divided, and an import knows it is only one`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            val home = ana.createCategory(NewCategoryRequest("Home 2", "expense", "#1F5AA6"))
            val parts = listOf(SplitPartDto(ledger.food, 6_000), SplitPartDto(home, 3_000))
            val request = SplitRequest(ledger.bank, "2026-01-15", "Ikea", parts)
            val ids = ana.recordSplit(request)
            assertEquals(2, ana.transactions().items.count { it.isPart && it.id in ids })
            assertEquals(listOf(6_000L, 3_000L), ana.monthlySummary("2026-01").spending.map { it.amountMinor })
            val bus = ana.recordTransaction(ledger.request(500, "2026-01-16"))
            assertEquals(bus, ana.splitTransaction(bus, request.copy(date = "2026-01-16")).first())
            val csv = "date;description;amount\n2026-01-15;IKEA;-90,00\n2026-01-16;IKEA;-60,00\n"
            val file = Base64.getEncoder().encodeToString(csv.toByteArray())
            assertEquals(
                listOf(true, false),
                ana.previewStatement(StatementRequest(ledger.bank, file)).rows.map { it.duplicated },
            )
            assertError(HttpStatusCode.UnprocessableEntity, ErrorCodes.INVALID_SPLIT) {
                ana.recordSplit(request.copy(parts = parts.take(1)))
            }
        }

    @Test
    fun `filters and pages`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            (1..5).forEach { ana.recordTransaction(ledger.request(it * 100L, description = "Shop $it")) }
            ana.recordTransaction(ledger.request(1, "2026-01-31", ledger.salary, "Pay_day"))
            val page = ana.transactions(limit = 2, offset = 1)
            assertEquals(Triple(6, 1L, 1_500L), Triple(page.total, page.incomeMinor, page.expenseMinor))
            assertEquals(listOf("Shop 5", "Shop 4"), page.items.map { it.description })
            assertEquals(5, ana.transactions(TransactionFilterDto(categoryId = ledger.food)).total)
            assertEquals(1, ana.transactions(TransactionFilterDto(kind = "income")).total)
            assertEquals(1, ana.transactions(TransactionFilterDto(text = "PAY_")).total)
            assertEquals(0, ana.transactions(TransactionFilterDto(text = "%")).total)
            assertEquals(6, ana.transactions(TransactionFilterDto(accountId = ledger.bank)).total)
            assertTrue(ana.categories("income").all { it.kind == "income" })
        }

    @Test
    fun `each day has its total, even if it goes on in another page`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            ana.recordTransaction(ledger.request(700, "2026-01-14"))
            ana.recordTransaction(ledger.request(1_000, "2026-01-15"))
            ana.recordTransaction(ledger.request(250, "2026-01-15"))
            ana.recordTransaction(ledger.request(5_000, "2026-01-15", ledger.salary))
            assertEquals(listOf(DayTotalDto("2026-01-15", 3_750)), ana.transactions(limit = 1).days)
            assertEquals(
                listOf(-1_250L, -700L),
                ana.transactions(TransactionFilterDto(kind = "expense")).days.map { it.netMinor },
            )
            assertEquals(emptyList(), ana.transactions(offset = 4).days)
        }

    @Test
    fun `a category has the icon its user chooses`() =
        api {
            val ana = signedIn("ana")
            assertEquals("home", ana.categories().first { it.name in listOf("Housing", "Vivienda") }.icon)
            val pets = ana.createCategory(NewCategoryRequest("Pets", "expense", "#1F5AA6", "gift"))
            assertEquals("gift", ana.categories().first { it.id == pets }.icon)
            ana.changeCategoryIcon(pets, "other")
            assertEquals("other", ana.categories().first { it.id == pets }.icon)
            assertError(
                HttpStatusCode.BadRequest,
                ErrorCodes.INVALID_REQUEST,
            ) { ana.changeCategoryIcon(pets, "unicorn") }
        }

    @Test
    fun `each business error has its code`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            val invalid = HttpStatusCode.UnprocessableEntity
            assertError(invalid, ErrorCodes.INVALID_NAME) { ana.openAccount(NewAccountRequest(" ", "bank")) }
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) {
                ana.openAccount(NewAccountRequest("Big", "bank", Long.MAX_VALUE))
            }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.openAccount(NewAccountRequest("Bank", "piggy"))
            }
            assertError(invalid, ErrorCodes.INVALID_NAME) { ana.renameCategory(ledger.food, "") }
            assertError(invalid, ErrorCodes.INVALID_COLOR) { ana.changeCategoryColor(ledger.food, "red") }
            assertError(HttpStatusCode.Conflict, ErrorCodes.CATEGORY_NAME_TAKEN) {
                ana.createCategory(NewCategoryRequest("food", "expense", "#000000"))
            }
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) { ana.recordTransaction(ledger.request(0)) }
            assertError(invalid, ErrorCodes.INVALID_DESCRIPTION) {
                ana.recordTransaction(ledger.request(1, description = "x".repeat(201)))
            }
            assertError(invalid, ErrorCodes.CATEGORY_NOT_FOUND) {
                ana.recordTransaction(ledger.request(1, category = "none"))
            }
            assertError(invalid, ErrorCodes.ACCOUNT_NOT_FOUND) {
                ana.recordTransaction(ledger.request(1).copy(accountId = ""))
            }
            for (date in listOf("15/01/2026", "2026-02-30", "+99999-01-01")) {
                assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                    ana.recordTransaction(ledger.request(1, date))
                }
            }
        }

    @Test
    fun `what belongs to another user does not exist`() =
        api {
            val ledger = signedIn("ana").ledger()
            val eva = signedIn("eva")
            val lunch = ledger.user.recordTransaction(ledger.request(100))
            val missing = HttpStatusCode.NotFound
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.renameAccount(ledger.bank, "Mine") }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.renameCategory(ledger.food, "Mine") }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.changeCategoryColor(ledger.food, "#000000") }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.updateTransaction(lunch, ledger.request(1)) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.deleteTransaction(lunch) }
            assertEquals(0, eva.transactions(TransactionFilterDto(accountId = ledger.bank)).total)
            assertEquals(emptyList(), eva.accounts())
            assertEquals(1, ledger.user.transactions().total)
        }

    @Test
    fun `the first transaction locks the base currency`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            ana.changePreferences(ana.profile().preferences.copy(baseCurrency = "USD"))
            ana.recordTransaction(ledger.request(100))
            assertTrue(ana.profile().baseCurrencyLocked)
            assertError(HttpStatusCode.Conflict, ErrorCodes.BASE_CURRENCY_LOCKED) {
                ana.changePreferences(ana.profile().preferences.copy(baseCurrency = "EUR"))
            }
        }

    @Test
    fun `read models are rebuilt from the events`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            ana.recordTransaction(ledger.request(100))
            ana.renameAccount(ledger.bank, "Main")
            val savings = ana.openAccount(NewAccountRequest("Savings", "savings"))
            ana.recordTransfer(TransferRequest(ledger.bank, savings, 50, "2026-01-15"))
            ana.setBudget(ledger.food, 1_000)
            ana.createRule(RuleRequest("shop", ledger.food))
            ana.issueAccessToken(NewTokenRequest("Claude", "read"))
            ana.createRecurrence(
                RecurrenceRequest(ledger.bank, ledger.food, 100, "Rent", "monthly", LocalDate.now().toString()),
            )

            suspend fun everything() =
                listOf(
                    ana.accounts(),
                    ana.categories(),
                    ana.transactions(),
                    ana.profile(),
                    ana.budgets(),
                    ana.rules(),
                    ana.recurrences(),
                    ana.accessTokens(),
                    ana.monthlySummary("2026-01"),
                    ana.evolution("2026-01"),
                )
            val before = everything()
            database.execute(
                "TRUNCATE accounts, categories, transactions, transfers, recurrences, categorization_rules, " +
                    "savings_goals, budget_limits, budget_categories, " +
                    "budget_spending, report_totals, report_openings, " +
                    "access_tokens, users, users_with_transactions, projections",
            )
            Backend(backend.config, database, Clock.systemUTC()).start()
            assertEquals(before, everything())
        }

    @Test
    fun `the opening balance is corrected in the balance and in the net worth`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            ana.changeOpeningBalance(ledger.bank, -2_500)
            assertEquals(
                listOf(-2_500L, -2_500L),
                ana.accounts().single().run { listOf(balanceMinor, openingBalanceMinor) },
            )
            assertEquals(-2_500, ana.evolution().last().netWorthMinor)
            assertError(HttpStatusCode.UnprocessableEntity, ErrorCodes.INVALID_AMOUNT) {
                ana.changeOpeningBalance(ledger.bank, Long.MAX_VALUE)
            }
            ana.changeOpeningBalance(ledger.bank, 0)
            ana.archiveAccount(ledger.bank)
            assertError(HttpStatusCode.Conflict, ErrorCodes.ACCOUNT_ARCHIVED) {
                ana.changeOpeningBalance(ledger.bank, 1)
            }
        }

    @Test
    fun `what was imported as an expense becomes a transfer and back, and is not imported again`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            val savings = ana.openAccount(NewAccountRequest("Savings", "savings", 0))
            val row = ImportRowDto("2026-01-15", "To savings", -4_000, ledger.food)
            ana.importTransactions(ImportRequest(ledger.bank, listOf(row)))
            val csv = "Date,Description,Amount\n15/01/2026,To savings,\"-40.00\"\n15/01/2026,To savings,\"-40.00\"\n"
            val statement = StatementRequest(ledger.bank, Base64.getEncoder().encodeToString(csv.toByteArray()))

            suspend fun duplicated() = ana.previewStatement(statement).rows.map { it.duplicated }
            assertEquals(listOf(true, false), duplicated())
            val expense =
                ana
                    .transactions()
                    .items
                    .single()
                    .id
            val details = TransferRequest(ledger.bank, savings, 4_000, "2026-01-15", "To savings")
            val transfer = ana.convertToTransfer(expense, details)
            assertEquals(
                listOf("transfer", "imported"),
                ana
                    .transactions()
                    .items
                    .single()
                    .run { listOf(kind, origin) },
            )
            assertEquals(listOf(6_000L, 4_000L), ana.accounts().map { it.balanceMinor })
            assertEquals(listOf(true, false), duplicated())
            assertError(HttpStatusCode.NotFound, ErrorCodes.NOT_FOUND) { ana.convertToTransfer(expense, details) }
            val eva = signedIn("eva").ledger()
            assertError(HttpStatusCode.NotFound, ErrorCodes.NOT_FOUND) {
                eva.user.convertToTransaction(transfer, eva.request(4_000))
            }
            ana.convertToTransaction(transfer, ledger.request(4_000, description = "To savings"))
            assertEquals(
                listOf("expense", "imported"),
                ana
                    .transactions()
                    .items
                    .single()
                    .run { listOf(kind, origin) },
            )
            assertEquals(listOf(6_000L, 0L), ana.accounts().map { it.balanceMinor })
            assertEquals(listOf(true, false), duplicated())
        }

    @Test
    fun `a rule changes its category without changing what is there`() =
        api {
            val ledger = signedIn("ana").ledger()
            val ana = ledger.user
            val home = ana.createCategory(NewCategoryRequest("Home", "expense", "#1F5AA6"))
            ana.recordTransaction(ledger.request(100, description = "Ikea"))
            val rule = ana.createRule(RuleRequest("ikea", ledger.food))
            ana.changeRuleCategory(rule, home)
            assertEquals(home, ana.rules().single().categoryId)
            assertEquals(1, ana.ruleMatches(rule))
            assertError(HttpStatusCode.UnprocessableEntity, ErrorCodes.CATEGORY_NOT_FOUND) {
                ana.changeRuleCategory(rule, "none")
            }
        }
}
