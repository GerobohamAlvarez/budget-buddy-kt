package com.budgetbuddy.app.http

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

import io.ktor.http.HttpStatusCode
import org.junit.jupiter.api.Test

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.ImportRowDto
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.PasswordRequest
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.SavingsGoalRequest
import com.budgetbuddy.api.StatementRequest
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.app.ApiTest
import com.budgetbuddy.app.Backend

/** Accounts and categories that end, transfers, recurrences, budgets, reports, statements and access. */
class PlanningApiTest : ApiTest() {
    private val today = LocalDate.now(java.time.ZoneOffset.UTC)
    private val month = YearMonth.from(today).toString()
    private val invalid = HttpStatusCode.UnprocessableEntity
    private val missing = HttpStatusCode.NotFound
    private val conflict = HttpStatusCode.Conflict

    private inner class Home(
        val user: BudgetBuddyClient,
        val bank: String,
        val savings: String,
        val food: String,
        val salary: String,
    ) {
        suspend fun spend(
            minor: Long,
            description: String = "",
            date: LocalDate = today,
        ) = user.recordTransaction(TransactionRequest(bank, food, minor, date.toString(), description))

        fun transfer(minor: Long) = TransferRequest(bank, savings, minor, today.toString())

        fun rent(
            minor: Long = 700,
            from: LocalDate = today,
        ) = RecurrenceRequest(bank, food, minor, "Rent", "monthly", from.toString())

        suspend fun balances() = user.accounts().associate { it.id to it.balanceMinor }
    }

    private suspend fun BudgetBuddyClient.home() =
        Home(
            this,
            openAccount(NewAccountRequest("Bank", "bank", 10_000)),
            openAccount(NewAccountRequest("Savings", "savings")),
            createCategory(NewCategoryRequest("Food", "expense", "#1F5AA6")),
            createCategory(NewCategoryRequest("Pay", "income", "#2E7D32")),
        )

    @Test
    fun `everything needs a session`() =
        api {
            assertPrivate(
                "PUT /me/password",
                "GET /me/tokens",
                "POST /me/tokens",
                "DELETE /me/tokens",
                "DELETE /me/tokens/x",
                "GET /me/mcp-calls",
                "POST /accounts/x/archive",
                "PUT /accounts/x/opening-balance",
                "POST /transactions/x/transfer",
                "POST /transfers/x/transaction",
                "PUT /rules/x/category",
                "POST /accounts/x/restore",
                "DELETE /categories/x",
                "POST /transactions/x/pay",
                "POST /transactions/x/skip",
                "GET /transactions/export",
                "POST /transfers",
                "PUT /transfers/x",
                "DELETE /transfers/x",
                "GET /recurrences",
                "POST /recurrences",
                "POST /recurrences/generate",
                "PUT /recurrences/x",
                "DELETE /recurrences/x",
                "GET /budgets",
                "PUT /budgets/x",
                "DELETE /budgets/x",
                "GET /goals",
                "POST /goals",
                "PUT /goals/x",
                "DELETE /goals/x",
                "POST /goals/x/complete",
                "POST /goals/x/reopen",
                "GET /reports/summary",
                "GET /reports/evolution",
                "GET /reports/period",
                "GET /reports/comparison",
                "GET /reports/forecast",
                "GET /rules",
                "POST /rules",
                "DELETE /rules/x",
                "POST /imports/preview",
                "POST /imports",
            )
        }

    @Test
    fun `transfers move money and stay out of income and expenses`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val eva = signedIn("eva")
            val id = ana.recordTransfer(home.transfer(4_000))
            assertEquals(mapOf(home.bank to 6_000L, home.savings to 4_000L), home.balances())
            val listed = ana.transactions(TransactionFilterDto(accountId = home.savings)).items.single()
            assertEquals(listOf("transfer", "Bank", "Savings"), listed.run { listOf(kind, accountName, toAccountName) })
            assertNull(listed.category)
            assertEquals(0, ana.monthlySummary().current.expenseMinor)
            ana.updateTransfer(id, home.transfer(1_000))
            assertEquals(9_000, home.balances()[home.bank])
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.updateTransfer(id, home.transfer(1)) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.deleteTransfer(id) }
            assertError(invalid, ErrorCodes.ACCOUNT_NOT_FOUND) { eva.recordTransfer(home.transfer(1)) }
            assertError(invalid, ErrorCodes.SAME_ACCOUNT) {
                ana.recordTransfer(home.transfer(1).copy(toAccountId = home.bank))
            }
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) { ana.recordTransfer(home.transfer(0)) }
            assertError(invalid, ErrorCodes.INVALID_DESCRIPTION) {
                ana.recordTransfer(home.transfer(1).copy(description = "x".repeat(201)))
            }
            ana.deleteTransfer(id)
            assertEquals(10_000, home.balances()[home.bank])
        }

    @Test
    fun `an account is archived empty, takes nothing and is restored`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val eva = signedIn("eva")
            assertError(conflict, ErrorCodes.ACCOUNT_BALANCE_NOT_ZERO) { ana.archiveAccount(home.bank) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.archiveAccount(home.savings) }
            val rent = ana.createRecurrence(home.rent().copy(accountId = home.savings))
            assertError(conflict, ErrorCodes.ACCOUNT_IN_USE) { ana.archiveAccount(home.savings) }
            ana.stopRecurrence(rent)
            ana.skipTransaction(
                ana
                    .transactions(TransactionFilterDto(status = "pending"))
                    .items
                    .single()
                    .id,
            )
            ana.archiveAccount(home.savings)
            assertEquals(listOf(false, true), ana.accounts().map { it.archived })
            assertError(conflict, ErrorCodes.ACCOUNT_ARCHIVED) { ana.recordTransfer(home.transfer(1)) }
            assertError(conflict, ErrorCodes.ACCOUNT_ARCHIVED) {
                ana.recordTransaction(TransactionRequest(home.savings, home.food, 1, "2026-01-01"))
            }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.restoreAccount(home.savings) }
            ana.restoreAccount(home.savings)
            ana.recordTransfer(home.transfer(1))
        }

    @Test
    fun `a deleted category leaves its transactions to another and its budget disappears`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            home.spend(500)
            ana.setBudget(home.food, 1_000)
            val other = ana.createCategory(NewCategoryRequest("Other", "expense", "#000000"))
            assertEquals(1, ana.categories().single { it.id == home.food }.transactionCount)
            assertError(conflict, ErrorCodes.CATEGORY_IN_USE) { ana.deleteCategory(home.food) }
            assertError(invalid, ErrorCodes.INVALID_REPLACEMENT) { ana.deleteCategory(home.food, home.salary) }
            assertError(missing, ErrorCodes.NOT_FOUND) { signedIn("eva").deleteCategory(home.food) }
            ana.deleteCategory(home.food, other)
            assertEquals(listOf("Other"), ana.monthlySummary().spending.map { it.category.name })
            assertEquals(emptyList(), ana.budgets())
            assertTrue(ana.categories().none { it.id == home.food })
        }

    @Test
    fun `a pending occurrence counts only when it is paid`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val eva = signedIn("eva")
            val rent = ana.createRecurrence(home.rent())
            ana.generateOccurrences()
            val pending = ana.transactions(TransactionFilterDto(status = "pending")).items.single()
            assertEquals("recurring", pending.origin)
            assertEquals(10_000, home.balances()[home.bank])
            assertEquals(1 to 700L, ana.monthlySummary().pending.run { count to expenseMinor })
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.payTransaction(pending.id) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.skipTransaction(pending.id) }
            ana.payTransaction(pending.id)
            assertEquals(9_300, home.balances()[home.bank])
            assertEquals(700, ana.monthlySummary().current.expenseMinor)
            assertError(conflict, ErrorCodes.NOT_PENDING) { ana.skipTransaction(pending.id) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.updateRecurrence(rent, home.rent()) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.stopRecurrence(rent) }
            assertError(invalid, ErrorCodes.INVALID_PERIOD) {
                ana.updateRecurrence(rent, home.rent().copy(endsOn = today.minusDays(1).toString()))
            }
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) { ana.createRecurrence(home.rent(0)) }
            assertError(invalid, ErrorCodes.INVALID_DESCRIPTION) {
                ana.createRecurrence(home.rent().copy(description = " "))
            }
            assertError(invalid, ErrorCodes.CATEGORY_NOT_FOUND) {
                ana.createRecurrence(home.rent().copy(categoryId = "none"))
            }
            assertError(invalid, ErrorCodes.ACCOUNT_NOT_FOUND) { eva.createRecurrence(home.rent()) }
            ana.updateRecurrence(rent, home.rent(800))
            assertEquals(800, ana.recurrences().single().amountMinor)
            ana.stopRecurrence(rent)
            assertEquals(emptyList(), ana.recurrences())
            assertError(conflict, ErrorCodes.RECURRENCE_STOPPED) { ana.updateRecurrence(rent, home.rent(900)) }
        }

    @Test
    fun `the daily job reaches every user`() =
        api {
            val homes = listOf("ana", "eva").map { signedIn(it).home() }
            homes.forEach { it.user.createRecurrence(it.rent()) }
            val later = Clock.offset(Clock.systemUTC(), Duration.ofDays(40))
            Backend(backend.config, database, later).generateDueOccurrences()
            homes.forEach { assertEquals(2, it.user.transactions(TransactionFilterDto(status = "pending")).total) }
        }

    @Test
    fun `budgets warn from 80 percent`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            home.spend(800)
            ana.setBudget(home.food, 1_000)
            assertEquals(80 to "warning", ana.budgets().single().run { percentage to level })
            ana.setBudget(home.food, 799)
            assertEquals("exceeded", ana.budgets(month).single().level)
            assertEquals(emptyList(), ana.budgets(YearMonth.parse(month).minusMonths(1).toString()))
            assertError(invalid, ErrorCodes.NOT_AN_EXPENSE) { ana.setBudget(home.salary, 1) }
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) { ana.setBudget(home.food, 0) }
            assertError(missing, ErrorCodes.NOT_FOUND) { signedIn("eva").setBudget(home.food, 1) }
            assertError(missing, ErrorCodes.NOT_FOUND) { signedIn("eva2").removeBudget(home.food) }
            ana.removeBudget(home.food)
            assertEquals(emptyList(), ana.budgets())
        }

    @Test
    fun `a savings goal says what to save each month, by hand or with an account`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val eva = signedIn("eva")
            val request = SavingsGoalRequest("Trip", 90_000, today.plusMonths(4).toString(), 10_000)
            val id = ana.createSavingsGoal(request)
            val goal = ana.savingsGoals().single()
            assertEquals(
                listOf(10_000L, 20_000L, 11L),
                goal.run { listOf(savedMinor, monthlyMinor, percentage.toLong()) },
            )
            assertEquals("in_progress", goal.status)
            ana.changeSavingsGoal(id, request.copy(accountId = home.bank))
            ana.recordTransfer(home.transfer(4_000))
            assertEquals(6_000 to home.bank, ana.savingsGoals().single().run { savedMinor.toInt() to accountId })
            ana.changeSavingsGoal(id, request.copy(targetMinor = 5_000, accountId = home.bank))
            assertEquals("reached", ana.savingsGoals().single().status)
            assertEquals(emptyList(), eva.savingsGoals())
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.changeSavingsGoal(id, request) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.deleteSavingsGoal(id) }
            assertError(invalid, ErrorCodes.ACCOUNT_NOT_FOUND) {
                eva.createSavingsGoal(request.copy(accountId = home.bank))
            }
            assertError(invalid, ErrorCodes.INVALID_NAME) { ana.createSavingsGoal(request.copy(name = " ")) }
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) { ana.createSavingsGoal(request.copy(targetMinor = 0)) }
            assertError(invalid, ErrorCodes.PAST_DATE) { ana.createSavingsGoal(request.copy(dueOn = "2020-01-01")) }
            ana.deleteSavingsGoal(id)
            assertEquals(emptyList(), ana.savingsGoals())
        }

    @Test
    fun `a savings goal has its icon and colour, and keeps what was saved when it is completed`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val eva = signedIn("eva")
            val request =
                SavingsGoalRequest("Trip", 90_000, today.plusMonths(4).toString(), 0, home.bank, "travel", "#be185d")
            val id = ana.createSavingsGoal(request)
            assertEquals("travel" to "#BE185D", ana.savingsGoals().single().run { icon to color })
            assertError(invalid, ErrorCodes.INVALID_COLOR) { ana.createSavingsGoal(request.copy(color = "red")) }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.createSavingsGoal(request.copy(icon = "unicorn"))
            }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.completeSavingsGoal(id) }
            ana.completeSavingsGoal(id)
            home.spend(3_000)
            val done = ana.savingsGoals().single()
            assertEquals(listOf(10_000L, 0L), done.run { listOf(savedMinor, monthlyMinor) })
            assertEquals("completed" to today.toString(), done.run { status to completedOn })
            assertError(conflict, ErrorCodes.CONFLICT) { ana.completeSavingsGoal(id) }
            assertError(conflict, ErrorCodes.CONFLICT) { ana.changeSavingsGoal(id, request) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.reopenSavingsGoal(id) }
            ana.reopenSavingsGoal(id)
            assertEquals(7_000L to null, ana.savingsGoals().single().run { savedMinor to completedOn })
            assertError(conflict, ErrorCodes.CONFLICT) { ana.reopenSavingsGoal(id) }
        }

    @Test
    fun `reports follow the history`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            assertNull(ana.forecast())
            (1L..4L).forEach { home.spend(100, date = today.withDayOfMonth(1).minusMonths(it)) }
            val evolution = ana.evolution()
            assertEquals(12, evolution.size)
            assertEquals(9_600, evolution.last().netWorthMinor)
            assertEquals(-400, evolution.last().savedMinor)
            val forecast = ana.forecast()!!
            assertEquals(-100 to 9_600L, forecast.monthlySavingMinor.toInt() to forecast.todayMinor)
            assertEquals(100, ana.monthlySummary().previous.expenseMinor)
            assertNull(signedIn("eva").forecast())
            val food = ana.comparison().categories.single()
            assertEquals(
                listOf(0L, 100L, 4L),
                food.run { listOf(amountMinor, averageMinor, earlierMinor.size.toLong()) },
            )
            assertEquals(emptyList(), ana.comparison("2020-01").categories)
        }

    @Test
    fun `a statement is previewed, imported and then all is a duplicate`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            ana.createRule(RuleRequest("mercadona", home.food))
            val csv =
                "Extracto de cuenta\nFecha;Concepto;Importe;Saldo\n" +
                    "03/12/2025;MERCADONA 1234;-52,10;1.000,00\n04/12/2025;N\u00f3mina;1.250,00;2.250,00\n" +
                    "mal;Roto;x;0\n"
            val file = Base64.getEncoder().encodeToString(csv.toByteArray(charset("windows-1252")))
            val preview = ana.previewStatement(StatementRequest(home.bank, file))
            assertEquals(listOf("Fecha", "Concepto", "Importe", "Saldo"), preview.columns)
            assertEquals(listOf(0, 1, 2), preview.run { listOf(dateColumn, descriptionColumn, amountColumn) })
            val (food, pay, broken) = preview.rows
            assertEquals(
                listOf("2025-12-03", -5_210L, "mercadona", home.food),
                food.run {
                    listOf(date, amountMinor, ruleText, categoryId)
                },
            )
            assertEquals(
                listOf("N\u00f3mina", 125_000L, null),
                pay.run { listOf(description, amountMinor, categoryId) },
            )
            assertNull(broken.date)

            fun rows(payCategory: String) =
                listOf(
                    ImportRowDto(food.date!!, food.description, food.amountMinor!!, home.food),
                    ImportRowDto(pay.date!!, pay.description, pay.amountMinor!!, payCategory),
                )
            assertError(invalid, ErrorCodes.CATEGORY_NOT_FOUND) {
                ana.importTransactions(ImportRequest(home.bank, rows(home.food)))
            }
            assertEquals(0, ana.transactions().total)
            ana.importTransactions(ImportRequest(home.bank, rows(home.salary)))
            assertEquals(10_000 + 125_000 - 5_210L, home.balances()[home.bank])
            assertEquals(2, ana.transactions(TransactionFilterDto(origin = "imported")).total)
            val again = ana.previewStatement(StatementRequest(home.bank, file))
            assertEquals(listOf(true, true, false), again.rows.map { it.duplicated })
            assertError(conflict, ErrorCodes.ALREADY_IMPORTED) {
                ana.importTransactions(ImportRequest(home.bank, rows(home.salary)))
            }
        }

    @Test
    fun `a row sent to another account is not an expense, and is known after it is deleted`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val broker = ana.openAccount(NewAccountRequest("Broker", "investment", 0))
            home.spend(3_500, "Gym")
            val typed = ana.transactions().items.single()
            val nextDay = LocalDate.parse(typed.date).plusDays(1).toString()
            val csv = "date;description;amount\n$nextDay;To broker;-300,00\n$nextDay;Gym;-35,00\n"
            val request = StatementRequest(home.bank, Base64.getEncoder().encodeToString(csv.toByteArray()))
            val (sent, gym) = ana.previewStatement(request).rows
            assertEquals(listOf(null, typed.date), listOf(sent.similarOn, gym.similarOn))
            val row = ImportRowDto(sent.date!!, sent.description, sent.amountMinor!!, transferAccountId = broker)
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.importTransactions(ImportRequest(home.bank, listOf(row.copy(categoryId = home.food))))
            }
            assertError(invalid, ErrorCodes.SAME_ACCOUNT) {
                ana.importTransactions(ImportRequest(home.bank, listOf(row.copy(transferAccountId = home.bank))))
            }
            ana.importTransactions(ImportRequest(home.bank, listOf(row)))
            assertEquals(30_000L, home.balances()[broker])
            assertEquals(3_500, ana.transactions().expenseMinor)
            val transfer = ana.transactions(TransactionFilterDto(origin = "imported")).items.single()
            assertEquals("transfer" to broker, transfer.kind to transfer.toAccountId)
            ana.deleteTransfer(transfer.id)
            assertEquals(listOf(true, false), ana.previewStatement(request).rows.map { it.duplicated })
        }

    @Test
    fun `bad statements and rules have their code`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            val eva = signedIn("eva")
            val file = Base64.getEncoder().encodeToString("a;b;c\n1/1/2026;x;1,00".toByteArray())
            assertError(invalid, ErrorCodes.UNREADABLE_FILE) { ana.previewStatement(StatementRequest(home.bank, "%")) }
            assertError(invalid, ErrorCodes.UNREADABLE_FILE) { ana.previewStatement(StatementRequest(home.bank, "")) }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.previewStatement(StatementRequest(home.bank, file, dateColumn = 9))
            }
            assertError(
                invalid,
                ErrorCodes.ACCOUNT_NOT_FOUND,
            ) { eva.previewStatement(StatementRequest(home.bank, file)) }
            val many = List(5_001) { ImportRowDto("2026-01-01", "", 1, home.salary) }
            assertError(invalid, ErrorCodes.TOO_MANY_ROWS) { ana.importTransactions(ImportRequest(home.bank, many)) }
            val rule = ana.createRule(RuleRequest("shop", home.food))
            assertError(conflict, ErrorCodes.RULE_TEXT_TAKEN) { ana.createRule(RuleRequest("SHOP", home.food)) }
            assertError(invalid, ErrorCodes.INVALID_RULE_TEXT) { ana.createRule(RuleRequest("x", home.food)) }
            assertError(invalid, ErrorCodes.CATEGORY_NOT_FOUND) { eva.createRule(RuleRequest("shop", home.food)) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.deleteRule(rule) }
            ana.deleteRule(rule)
            assertEquals(emptyList(), ana.rules())
        }

    @Test
    fun `exports what the filters accept, without formulas`() =
        api {
            val home = signedIn("ana").home()
            home.spend(1_250, "=1+1, \"x\"")
            home.spend(300, "Bus")
            val csv = home.user.exportTransactions(TransactionFilterDto(text = "1+1"))
            assertEquals(
                "$today,expense,Bank,,Food,\"'=1+1, \"\"x\"\"\",-12.50,EUR,paid,manual",
                csv.trim().lines().last(),
            )
            assertEquals(2, csv.trim().lines().size)
            assertEquals(
                1,
                signedIn("eva")
                    .exportTransactions()
                    .trim()
                    .lines()
                    .size,
            )
        }

    @Test
    fun `a new password ends the other sessions`() =
        api {
            val login = LoginRequest("ana@example.com", PASSWORD)
            var token = anonymous().register(RegisterRequest(login.email, PASSWORD, "Ana")).token
            val ana = BudgetBuddyClient(client, token = { token })
            val other = anonymous().login(login).token.let { BudgetBuddyClient(client, token = { it }) }
            assertError(
                invalid,
                ErrorCodes.WRONG_PASSWORD,
            ) { ana.changePassword(PasswordRequest("no", "battery staple")) }
            assertError(invalid, ErrorCodes.WEAK_PASSWORD) { ana.changePassword(PasswordRequest(PASSWORD, "short")) }
            other.profile()
            token = ana.changePassword(PasswordRequest(PASSWORD, "battery staple")).token
            ana.profile()
            assertError(HttpStatusCode.Unauthorized, ErrorCodes.UNAUTHORIZED) { other.profile() }
            assertError(HttpStatusCode.Unauthorized, ErrorCodes.INVALID_CREDENTIALS) { anonymous().login(login) }
        }

    @Test
    fun `each user sees and revokes only their tokens`() =
        api {
            val ana = signedIn("ana")
            val eva = signedIn("eva")
            val issued = ana.issueAccessToken(NewTokenRequest("Claude", "read_write"))
            assertTrue(issued.token.startsWith("bb_"))
            assertEquals(listOf("Claude" to "read_write"), ana.accessTokens().map { it.name to it.scope })
            assertEquals(emptyList(), eva.accessTokens())
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.revokeAccessToken(issued.id) }
            assertError(invalid, ErrorCodes.INVALID_NAME) { ana.issueAccessToken(NewTokenRequest(" ", "read")) }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.issueAccessToken(NewTokenRequest("x", "admin"))
            }
            ana.revokeAccessToken(issued.id)
            assertEquals(emptyList(), ana.accessTokens())
        }

    @Test
    fun `a user revokes all of their tokens at once, and only theirs`() =
        api {
            val ana = signedIn("ana")
            val eva = signedIn("eva")
            for (user in listOf(ana, ana, eva)) user.issueAccessToken(NewTokenRequest("Claude", "read"))
            val token = eva.accessTokens().single()
            assertEquals(LocalDate.parse(token.issuedOn).plusDays(180), LocalDate.parse(token.expiresOn))
            ana.revokeAccessTokens()
            assertEquals(listOf(0, 1), listOf(ana, eva).map { it.accessTokens().size })
        }

    @Test
    fun `a period adds up its days, and only those`() =
        api {
            val home = signedIn("ana").home()
            val ana = home.user
            listOf("2024-02-10" to 100L, "2024-02-20" to 200L, "2025-02-15" to 400L).forEach { (date, minor) ->
                home.spend(minor, date = LocalDate.parse(date))
            }
            val report = ana.periodReport("2025-02-01", "2025-02-28", "2024-02-01" to "2024-02-15")
            assertEquals(400L to 100L, report.current.expenseMinor to report.previous?.expenseMinor)
            assertEquals(listOf(400L to 100L), report.spending.map { it.amountMinor to it.previousMinor })
            assertEquals(listOf(9_700L, 9_300L), report.worth.run { listOf(first(), last()) }.map { it.netWorthMinor })
            assertEquals("2024-02-10", ana.periodReport(null, today.toString()).from)
            assertEquals(listOf(300L), ana.periodReport("2024-01-01", "2024-02-29").months.map { it.expenseMinor })
            val listed = ana.transactions(TransactionFilterDto(from = "2024-02-20", to = "2025-02-14"))
            assertEquals(listOf("2024-02-20"), listed.items.map { it.date })
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.periodReport("2025-02-02", "2025-02-01")
            }
            assertEquals(0, signedIn("eva").periodReport(null, today.toString()).current.expenseMinor)
        }
}
